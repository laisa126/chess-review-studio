#!/usr/bin/env python3
"""Generate the Chess Review Studio launcher icons.

Design: cream knight silhouette (lime eye, mane groove knocked out) with a
soft shadow on a deep green-charcoal gradient with faint checker squares —
the app's board colours (#EBECD0 / #739552 family) on a near-black green.
The knight stays inside the adaptive-icon safe zone and remains legible
down to 48dp in square, circle and squircle masks.

The knight outline was traced from the original mascot artwork and
simplified to the polygons below. Outputs:
  - android adaptive-icon foreground/background (1024 PNG, drawable-nodpi)
  - legacy mipmap densities (ic_launcher + ic_launcher_round)
  - public/icons/app-icon.svg (matching web/PWA icon)
  - docs/previews/launcher-icon-contact-sheet.png

Run: python3 scripts/make-launcher-icon.py
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
S = 1024

KNIGHT = [(281,377),(265,404),(259,427),(262,462),(282,512),(279,546),(269,580),(276,594),(291,593),(285,586),(298,573),(308,579),(347,534),(422,479),(490,410),(488,467),(473,523),(446,567),(387,627),(363,659),(351,686),(344,734),(749,734),(745,574),(721,441),(703,390),(681,348),(657,314),(623,281),(554,243),(504,230),(503,225),(468,225),(467,229),(440,238),(403,297),(383,316),(312,350)]
MANE = [(648,323),(674,385),(690,467),(691,576),(676,668),(645,661),(658,582),(658,475),(646,406),(620,336)]
EYE_SRC = (425, 385)
SRC_CX, SRC_CY = 504.5, 479.5
SCALE = 575 / 510.0
TX, TY = 512, 498


def xf(p):
    x, y = p
    return ((x - SRC_CX) * SCALE + TX), ((y - SRC_CY) * SCALE + TY)


def build_foreground() -> Image.Image:
    ss = 2
    mask2 = Image.new("L", (S * ss, S * ss), 0)
    md = ImageDraw.Draw(mask2)
    md.polygon([(x * ss, y * ss) for x, y in (xf(p) for p in KNIGHT)], fill=255)
    mcx = sum(p[0] for p in MANE) / len(MANE)
    mcy = sum(p[1] for p in MANE) / len(MANE)
    mane_big = [(mcx + (x - mcx) * 1.18, mcy + (y - mcy) * 1.05) for x, y in MANE]
    md.polygon([(x * ss, y * ss) for x, y in (xf(p) for p in mane_big)], fill=0)
    mask = mask2.resize((S, S), Image.LANCZOS)
    mask_np = np.array(mask)

    top = np.array([255, 255, 252], dtype=np.float32)
    mid = np.array([244, 239, 220], dtype=np.float32)
    bot = np.array([228, 221, 192], dtype=np.float32)
    t = (np.arange(S, dtype=np.float32) / S)[:, None]
    grad = np.where(t < 0.55, top + (mid - top) * (t / 0.55), mid + (bot - mid) * ((t - 0.55) / 0.45)).astype(np.uint8)
    knight_rgb = np.repeat(grad[:, None, :], S, axis=1)
    knight = Image.fromarray(np.dstack([knight_rgb, mask_np]), "RGBA")

    sh_alpha = mask.filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * 0.5))
    sh_rgb = Image.new("RGBA", (S, S), (8, 12, 4, 0))
    sh_rgb.putalpha(sh_alpha)
    shadow = sh_rgb.transform((S, S), Image.AFFINE, (1, 0, -16, 0, 1, -22))

    ed = ImageDraw.Draw(knight)
    ex, ey = xf(EYE_SRC)
    ed.ellipse([ex - 23, ey - 23, ex + 23, ey + 23], fill=(134, 190, 76, 255))
    ed.ellipse([ex - 15, ey - 15, ex - 3, ey - 3], fill=(255, 255, 255, 200))
    return Image.alpha_composite(shadow, knight)


def build_background() -> Image.Image:
    bg_top = np.array([45, 64, 35], dtype=np.float32)   # #2D4023
    bg_bot = np.array([21, 28, 15], dtype=np.float32)   # #151C0F
    tt = (np.arange(S, dtype=np.float32) / S)[:, None, None]
    bgf = (bg_top[None, None, :] + (bg_bot - bg_top)[None, None, :] * tt).repeat(S, axis=1)
    xs = (np.arange(S, dtype=np.float32) - 512) ** 2
    ys2 = (np.arange(S, dtype=np.float32) - 460) ** 2
    glow = np.exp(-((ys2[:, None] + xs[None, :]) / (2 * 300.0 ** 2))).astype(np.float32)
    bgf += glow[:, :, None] * np.array([46, 64, 26], dtype=np.float32)[None, None, :] * 0.55
    cream = np.array([235, 236, 208], dtype=np.float32)
    for (x0, y0, x1, y1, a) in [(0, 768, 256, 1024, 0.10), (512, 768, 768, 1024, 0.07), (768, 0, 1024, 256, 0.06)]:
        bgf[y0:y1, x0:x1] = bgf[y0:y1, x0:x1] * (1 - a) + cream * a
    return Image.fromarray(np.clip(bgf, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def masked(img: Image.Image, kind: str) -> Image.Image:
    m = Image.new("L", img.size, 0)
    d = ImageDraw.Draw(m)
    w, h = img.size
    if kind == "circle":
        d.ellipse([0, 0, w - 1, h - 1], fill=255)
    else:
        d.rounded_rectangle([0, 0, w - 1, h - 1], radius=w * 0.24, fill=255)
    out = img.copy()
    out.putalpha(m)
    return out


def svg_path(points) -> str:
    pts = [(xf(p)[0] / 2, xf(p)[1] / 2) for p in points]
    return "M" + "L".join(f"{x:.1f} {y:.1f}" for x, y in pts) + "Z"


def build_svg() -> str:
    ex, ey = xf(EYE_SRC)
    ex, ey = ex / 2, ey / 2
    mane_pts = [( (sum(p[0] for p in MANE)/len(MANE)) + (x - (sum(p[0] for p in MANE)/len(MANE))) * 1.18,
                  (sum(p[1] for p in MANE)/len(MANE)) + (y - (sum(p[1] for p in MANE)/len(MANE))) * 1.05) for x, y in MANE]
    knight_d = svg_path(KNIGHT)
    mane_d = svg_path(mane_pts)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="0.25" y2="1">
      <stop offset="0" stop-color="#2D4023"/>
      <stop offset="1" stop-color="#151C0F"/>
    </linearGradient>
    <radialGradient id="glow" cx="0.5" cy="0.45" r="0.55">
      <stop offset="0" stop-color="#BE9A5A" stop-opacity="0"/>
      <stop offset="0.6" stop-color="#8CBE5A" stop-opacity="0.14"/>
      <stop offset="1" stop-color="#8CBE5A" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="knight" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#FFFFFF"/>
      <stop offset="0.55" stop-color="#F4EFDC"/>
      <stop offset="1" stop-color="#E4DDC0"/>
    </linearGradient>
    <clipPath id="clip"><rect width="512" height="512" rx="112"/></clipPath>
    <filter id="soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="5"/></filter>
  </defs>
  <g clip-path="url(#clip)">
    <rect width="512" height="512" fill="url(#bg)"/>
    <rect x="0" y="384" width="128" height="128" fill="#EBECD0" opacity="0.10"/>
    <rect x="256" y="384" width="128" height="128" fill="#EBECD0" opacity="0.07"/>
    <rect x="384" y="0" width="128" height="128" fill="#EBECD0" opacity="0.06"/>
    <rect width="512" height="512" fill="url(#glow)"/>
    <path d="{knight_d}" fill="#080C04" opacity="0.35" transform="translate(8 11)" filter="url(#soft)"/>
    <path d="{knight_d} {mane_d}" fill="url(#knight)" fill-rule="evenodd"/>
    <circle cx="{ex:.1f}" cy="{ey:.1f}" r="11.5" fill="#86BE4C"/>
    <circle cx="{ex - 4:.1f}" cy="{ey - 4:.1f}" r="3.5" fill="#FFFFFF" opacity="0.8"/>
  </g>
</svg>
"""


def main() -> None:
    res = ROOT / "android/app/src/main/res"
    foreground = build_foreground()
    background = build_background()
    flat = Image.alpha_composite(background, foreground)

    nodpi = res / "drawable-nodpi"
    foreground.save(nodpi / "ic_launcher_foreground.png")
    background.save(nodpi / "ic_launcher_background.png")

    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, size in densities.items():
        folder = res / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        flat.resize((size, size), Image.LANCZOS).save(folder / "ic_launcher.png")
        masked(flat.resize((size, size), Image.LANCZOS), "circle").save(folder / "ic_launcher_round.png")

    (ROOT / "public/icons/app-icon.svg").write_text(build_svg())

    sheet = Image.new("RGB", (1024, 760), (24, 24, 22))
    for i, kind in enumerate(["square", "circle", "squircle"]):
        timg = flat.resize((320, 320), Image.LANCZOS)
        if kind != "square":
            timg = masked(timg, kind)
        sheet.paste(timg, (24 + i * 340, 24), timg if kind != "square" else None)
    for row in (400, 620):
        if row == 620:
            sheet.paste(Image.new("RGB", (1024, 200), (238, 238, 232)), (0, 560))
        x = 24
        for s in [96, 64, 48, 32]:
            timg = masked(flat.resize((s, s), Image.LANCZOS), "squircle")
            sheet.paste(timg, (x, row), timg)
            x += s + 28
    preview = ROOT / "docs/previews/launcher-icon-contact-sheet.png"
    preview.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(preview)
    print("launcher icons generated")


if __name__ == "__main__":
    main()
