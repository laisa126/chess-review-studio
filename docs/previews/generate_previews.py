#!/usr/bin/env python3
"""Generate GitHub screenshot previews of the Chess Review Studio app.

The three screens mirror the reference Game Review design used by the app:
  * android-summary.png         - summary top (coach bubble, eval card,
                                  players, accuracy, classification counts)
  * android-review.png          - move-by-move review (flipped board,
                                  c4 last-book-move coach bubble)
  * android-summary-details.png - scrolled summary (Game Rating,
                                  Advanced Stats, Share / New Game)

Layout, colours, copy and board positions are recreated in HTML/CSS from
the reference screens. The coach and player avatar illustrations are
original drawings made for this project (no copied artwork/assets).
Chess piece SVGs are the cburnett set by Colin M. L. Burnett
(https://github.com/lichess-org/lila/tree/master/public/piece/cburnett,
GFDL/BSD licences), stored in ./pieces/; black pieces are recoloured
from pure black to the grey fill used by the reference board. The
review screen's board layer (board-review.png) is rendered with the
renderer from GiorgioMegrelli/chess.com-boards-and-pieces (Green
board, ejgfv pieces, black perspective) plus last-move highlight and
coordinates; the SVG board above is the fallback when it is absent.

Run:  python3 docs/previews/generate_previews.py
Requires Playwright + Chromium (pip install playwright &&
python3 -m playwright install chromium). Renders at 412x915 CSS px,
deviceScaleFactor 2, Roboto (variable) from ./fonts/roboto-var.woff2.
"""

import json
import pathlib

BASE = pathlib.Path(__file__).resolve().parent
PIECES_DIR = BASE / "pieces"

W, H = 412, 915


def piece_inner(name: str) -> str:
    """Return a ready-to-embed <svg> for a piece (grey-filled if black)."""
    import re as _re
    text = (PIECES_DIR / f"{name}.svg").read_text(encoding="utf-8")
    m = _re.search(r'viewBox="([^"]+)"', text)
    vb = m.group(1) if m else "0 0 45 45"
    start = text.index(">") + 1
    end = text.rindex("</svg>")
    inner = text[start:end]
    if name.startswith("b"):
        # reference black pieces: grey fill, dark outline/details
        inner = inner.replace('fill="#000"', 'fill="#4d4d4d"')
        inner = inner.replace('fill="#1f1a17"', 'fill="#4d4d4d"')
        inner = inner.replace('stroke="#ececec"', 'stroke="#333333"')
        inner = inner.replace('stroke-width="1.5"', 'stroke-width="2.4"')
        inner = inner.replace('fill="#ececec"', 'fill="#333333"')
        inner = _re.sub(r'<path(?![^>]*\bfill=)', '<path fill="#4d4d4d"', inner)
    return f'<svg viewBox="{vb}">{inner}</svg>' 


PIECE_MAP = {name: piece_inner(name)
             for name in ("wK wQ wR wB wN wP bK bQ bR bB bN bP").split()}


# ---------------------------------------------------------------- icons
def svg_wrap(view_box, inner, size=None, cls=""):
    wh = f' width="{size}" height="{size}"' if size else ""
    return (f'<svg class="{cls}" viewBox="{view_box}"{wh} '
            f'fill="none" xmlns="http://www.w3.org/2000/svg">{inner}</svg>')


ICON_BACK = svg_wrap("0 0 24 24",
                     '<path d="M20 12H5M10.5 5.5L4 12l6.5 6.5" stroke="currentColor" '
                     'stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/>', 26)
ICON_GEAR = svg_wrap(
    "0 0 24 24",
    '<circle cx="12" cy="12" r="3.2" stroke="currentColor" stroke-width="2.1"/>'
    '<path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z" '
    'fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"/>', 26)
ICON_COACH_SEARCH = svg_wrap(
    "0 0 24 24",
    '<circle cx="10.5" cy="10.5" r="6.3" stroke="currentColor" stroke-width="2.1"/>'
    '<path d="M15.3 15.3L20.5 20.5" stroke="currentColor" stroke-width="2.3" stroke-linecap="round"/>'
    '<circle cx="10.5" cy="8.6" r="2.3" fill="currentColor"/>'
    '<path d="M6.6 14.9a4.4 4.4 0 0 1 7.8 0Z" fill="currentColor"/>', 27)
ICON_BULB = svg_wrap(
    "0 0 24 24",
    '<path d="M12 2.8a6.2 6.2 0 0 0-3.7 11.2c.6.5 1 1.2 1.1 2h5.2c.1-.8.5-1.5 1.1-2A6.2 6.2 0 0 0 12 2.8Z" fill="currentColor"/>'
    '<rect x="9.3" y="17.2" width="5.4" height="1.9" rx=".9" fill="currentColor"/>'
    '<rect x="9.8" y="20.1" width="4.4" height="1.8" rx=".9" fill="currentColor"/>', 29)
ICON_BEST = svg_wrap(
    "0 0 24 24",
    '<circle cx="10.5" cy="10.5" r="6.3" stroke="currentColor" stroke-width="2"/>'
    '<path d="M15.3 15.3L20.5 20.5" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/>'
    '<path d="M10.5 7.4l.85 1.8 2 .3-1.45 1.4.35 2-1.75-.95-1.75.95.35-2-1.45-1.4 2-.3Z" fill="currentColor"/>', 30)
ICON_STAR = svg_wrap(
    "0 0 24 24",
    '<path d="M12 3.2l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.5l-5.2 2.8 1-5.8-4.3-4.1 5.9-.9Z" fill="currentColor"/>', 29)
ICON_CHEV_L = svg_wrap("0 0 24 24",
                       '<path d="M14.5 4.5L7 12l7.5 7.5" stroke="currentColor" stroke-width="2.6" '
                       'fill="none" stroke-linecap="round" stroke-linejoin="round"/>', 28)
ICON_CHEV_R = svg_wrap("0 0 24 24",
                       '<path d="M9.5 4.5L17 12l-7.5 7.5" stroke="currentColor" stroke-width="2.6" '
                       'fill="none" stroke-linecap="round" stroke-linejoin="round"/>', 28)
ICON_CHEV_D = svg_wrap("0 0 24 24",
                       '<path d="M4.5 9.5L12 17l7.5-7.5" stroke="currentColor" stroke-width="2.6" '
                       'fill="none" stroke-linecap="round" stroke-linejoin="round"/>', 32)
ICON_BOOK = svg_wrap(
    "0 0 24 24",
    '<path d="M12 5.2C9.8 3.6 6.9 3.2 4 4v15c2.9-.8 5.8-.4 8 1.2 2.2-1.6 5.1-2 8-1.2V4c-2.9-.8-5.8-.4-8 1.2Z" fill="#FFFFFF"/>'
    '<path d="M12 5.4v14.4" stroke="#D9B48C" stroke-width="1.4"/>', 20)
ICON_BOOKS = svg_wrap(
    "0 0 34 28",
    '<ellipse cx="17" cy="25.5" rx="13" ry="2" fill="#000000" opacity=".25"/>'
    '<g transform="rotate(-11 10 16)"><rect x="5.5" y="7" width="8.5" height="18" rx="1.6" fill="#D64541" stroke="#8F2622" stroke-width="1.1"/><rect x="8" y="9.5" width="3.2" height="13" fill="#F6ECD4"/></g>'
    '<rect x="13" y="4" width="8.5" height="21" rx="1.6" fill="#4A7FD4" stroke="#2F549C" stroke-width="1.1"/><rect x="15.5" y="6.5" width="3.2" height="16" fill="#F6ECD4"/>'
    '<g transform="rotate(11 26 16)"><rect x="21.5" y="8" width="8.5" height="17" rx="1.6" fill="#E8B93B" stroke="#A87F16" stroke-width="1.1"/><rect x="24" y="10.5" width="3.2" height="12" fill="#F6ECD4"/></g>', 40)
ICON_CHECK = svg_wrap("0 0 24 24",
                      '<path d="M4.5 12.8l4.7 4.7L19.5 6.8" stroke="#FFFFFF" stroke-width="3.2" '
                      'fill="none" stroke-linecap="round" stroke-linejoin="round"/>', 20)
ICON_THUMB = svg_wrap(
    "0 0 24 24",
    '<path d="M7 11v9H4.5v-9H7Zm0 0l3.8-6.6c1.7.1 2.7 1.2 2.6 2.8L12.8 10h6.9c1 0 1.7.9 1.5 1.9l-1.1 6.2c-.2 1.1-1.1 1.9-2.2 1.9H7" '
    'fill="#FFFFFF"/>', 19)
ICON_LOCK = svg_wrap(
    "0 0 24 24",
    '<rect x="5" y="10.5" width="14" height="9.5" rx="2" fill="#9A9A9A"/>'
    '<path d="M8 10.5V7.8a4 4 0 0 1 8 0v2.7" stroke="#9A9A9A" stroke-width="2.4" fill="none"/>'
    '<circle cx="12" cy="15" r="1.8" fill="#2B2926"/>', 29)
ICON_SHARE = svg_wrap(
    "0 0 24 24",
    '<path d="M7.5 12.5l8-4M7.5 11.5l8 4" stroke="#FFFFFF" stroke-width="2"/>'
    '<circle cx="6" cy="12" r="2.8" fill="#FFFFFF"/><circle cx="17.5" cy="5.5" r="2.8" fill="#FFFFFF"/>'
    '<circle cx="17.5" cy="18.5" r="2.8" fill="#FFFFFF"/>', 26)
ICON_PLUS = svg_wrap("0 0 24 24",
                     '<path d="M12 5v14M5 12h14" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"/>', 26)
ICON_BARS = svg_wrap(
    "0 0 24 24",
    '<rect x="4" y="12" width="3.4" height="7" rx="1" fill="currentColor"/>'
    '<rect x="10.3" y="8" width="3.4" height="11" rx="1" fill="currentColor"/>'
    '<rect x="16.6" y="4" width="3.4" height="15" rx="1" fill="currentColor"/>', 22)


# ------------------------------------------------------------- avatars
# Original flat illustrations drawn for this project (same layout slots
# and border treatments as the reference screens).
COACH_AVATAR = svg_wrap(
    "0 0 120 132",
    '<path d="M2 132C6 102 26 90 60 90c34 0 54 12 58 42Z" fill="#42569F"/>'
    '<rect x="50" y="72" width="20" height="26" rx="7" fill="#7C4A28"/>'
    '<path d="M44 88l16 30 16-30-8-4-8 16-8-16Z" fill="#F5F5F5"/>'
    '<circle cx="29" cy="56" r="7.5" fill="#8A5830"/><circle cx="91" cy="56" r="7.5" fill="#8A5830"/>'
    '<circle cx="29" cy="56" r="3.5" fill="#7A4C26"/><circle cx="91" cy="56" r="3.5" fill="#7A4C26"/>'
    '<ellipse cx="60" cy="50" rx="31" ry="36" fill="#935F36"/>'
    '<path d="M29 52C26 18 42 8 60 8c18 0 34 10 31 44-1-13-5-23-14-28-11-6-27-4-36 4-6 5-10 13-12 24Z" fill="#1F150F"/>'
    '<path d="M29 52c0 6 1 10 3 13l3-8v-6c-2 1-4 1-6 1Z" fill="#1F150F"/>'
    '<path d="M91 52c0 6-1 10-3 13l-3-8v-6c2 1 4 1 6 1Z" fill="#1F150F"/>'
    '<path d="M40 48q8-5 16-1M64 47q8-4 16 1" stroke="#20130C" stroke-width="3.2" fill="none" stroke-linecap="round"/>'
    '<path d="M44 26q6 4 12 3M60 21q7 2 11 7" stroke="#3A2A1E" stroke-width="2" fill="none" stroke-linecap="round"/>'
    '<ellipse cx="48" cy="56" rx="4.6" ry="3.2" fill="#FFFFFF"/><ellipse cx="72" cy="56" rx="4.6" ry="3.2" fill="#FFFFFF"/>'
    '<circle cx="48.5" cy="56" r="2.3" fill="#20130C"/><circle cx="72.5" cy="56" r="2.3" fill="#20130C"/>'
    '<circle cx="49.3" cy="55.2" r=".8" fill="#FFFFFF"/><circle cx="73.3" cy="55.2" r=".8" fill="#FFFFFF"/>'
    '<path d="M60 56l-3.5 12q3.5 3.5 8 0" stroke="#6E4525" stroke-width="2.2" fill="none" stroke-linecap="round"/>'
    '<ellipse cx="41" cy="65" rx="6" ry="3.5" fill="#E89A7A" opacity=".28"/><ellipse cx="79" cy="65" rx="6" ry="3.5" fill="#E89A7A" opacity=".28"/>'
    '<path d="M45 70q15 16 30 0-15 7-30 0Z" fill="#FFFFFF" stroke="#5A3820" stroke-width="1.5" stroke-linejoin="round"/>'
    '<path d="M53 78.5q7 4 14 0-7 2.5-14 0Z" fill="#D98A7A"/>'
    '<path d="M45 70q15 16 30 0" stroke="#5A3820" stroke-width="1.8" fill="none" stroke-linecap="round"/>')
DUCK_AVATAR = svg_wrap(
    "0 0 100 100",
    '<defs><linearGradient id="duckg" x1="0" y1="0" x2="1" y2="1">'
    '<stop offset="0" stop-color="#F6D743"/><stop offset="1" stop-color="#E9B83A"/></linearGradient></defs>'
    '<rect width="100" height="100" fill="url(#duckg)"/>'
    '<circle cx="50" cy="54" r="37" stroke="#B98A24" stroke-width="1.2" fill="none"/>'
    '<rect x="19" y="23" width="62" height="62" stroke="#B98A24" stroke-width="1" fill="none" opacity=".65"/>'
    '<path d="M38 56C24 50 13 40 11 25c12 6 24 18 29 27Z" fill="#FCFCF6" stroke="#9A9A9A" stroke-width="1.2" stroke-linejoin="round"/>'
    '<path d="M62 56c14-6 25-16 27-31-12 6-24 18-29 27Z" fill="#FCFCF6" stroke="#9A9A9A" stroke-width="1.2" stroke-linejoin="round"/>'
    '<path d="M35 52L22 34M31 57L18 44" stroke="#C9C9C9" stroke-width="1.3"/>'
    '<path d="M65 52l13-18M69 57l13-13" stroke="#C9C9C9" stroke-width="1.3"/>'
    '<path d="M37 83l-8 9 8-1 4 5 5-6-3-8Z" fill="#E8891C" stroke="#B96A10" stroke-width=".8" stroke-linejoin="round"/>'
    '<path d="M63 83l8 9-8-1-4 5-5-6 3-8Z" fill="#E8891C" stroke="#B96A10" stroke-width=".8" stroke-linejoin="round"/>'
    '<path d="M41 72h7v12h-7Z" fill="#FCFCF6" stroke="#B9B9B9"/><path d="M52 72h7v12h-7Z" fill="#FCFCF6" stroke="#B9B9B9"/>'
    '<ellipse cx="50" cy="61" rx="16" ry="22" fill="#FCFCF6" stroke="#9A9A9A" stroke-width="1.2"/>'
    '<ellipse cx="50" cy="67" rx="10" ry="14" fill="#F1EFE4"/>'
    '<circle cx="50" cy="32" r="12.5" fill="#FCFCF6" stroke="#9A9A9A" stroke-width="1.2"/>'
    '<path d="M46 21q3-6 7-4" stroke="#9A9A9A" stroke-width="1.4" fill="none" stroke-linecap="round"/>'
    '<ellipse cx="50" cy="35.5" rx="8" ry="3.4" fill="#F5A623" stroke="#C97614" stroke-width=".8"/>'
    '<circle cx="45.5" cy="29" r="1.6" fill="#222222"/><circle cx="54.5" cy="29" r="1.6" fill="#222222"/>'
    '<circle cx="46" cy="28.4" r=".6" fill="#FFFFFF"/><circle cx="55" cy="28.4" r=".6" fill="#FFFFFF"/>')
HERO_AVATAR = svg_wrap(
    "0 0 100 100",
    '<defs><linearGradient id="herog" x1="0" y1="0" x2="0" y2="1">'
    '<stop offset="0" stop-color="#B9BFC4"/><stop offset="1" stop-color="#8E959B"/></linearGradient></defs>'
    '<rect width="100" height="100" fill="url(#herog)"/>'
    '<ellipse cx="20" cy="14" rx="24" ry="7" fill="#FFFFFF" opacity=".22"/>'
    '<ellipse cx="82" cy="20" rx="26" ry="8" fill="#FFFFFF" opacity=".18"/>'
    '<path d="M12 100c4-22 18-32 38-32s34 10 38 32Z" fill="#DFB62E"/>'
    '<path d="M33 70l9 30h11l-6-28c-5-2-9-2-14-2Z" fill="#2F4E7E"/>'
    '<path d="M67 70l-9 30H47l6-28c5-2 9-2 14-2Z" fill="#2F4E7E"/>'
    '<path d="M41 66l9 12 9-12-6-3-3 6-3-6Z" fill="#B98F1E"/>'
    '<rect x="43" y="52" width="14" height="18" rx="5" fill="#B97F57"/>'
    '<ellipse cx="50" cy="39" rx="17" ry="20" fill="#C6885F"/>'
    '<path d="M35 43c1 13 7 22 15 22s14-9 15-22c-5 9-25 9-30 0Z" fill="#463322"/>'
    '<path d="M33 38c-1-18 11-23 17-23s18 5 17 23c-3-10-9-14-17-14s-14 4-17 14Z" fill="#33241A"/>'
    '<path d="M40 38q4-3 8 0M52 38q4-3 8 0" stroke="#2A1C12" stroke-width="2.2" fill="none" stroke-linecap="round"/>'
    '<circle cx="44" cy="42" r="1.8" fill="#241811"/><circle cx="56" cy="42" r="1.8" fill="#241811"/>'
    '<path d="M50 42l-2 7q2 2 5 0" stroke="#9A6A44" stroke-width="1.8" fill="none" stroke-linecap="round"/>'
    '<path d="M45 57q5 3 10 0" stroke="#7A4A2A" stroke-width="2" fill="none" stroke-linecap="round"/>')


# ------------------------------------------------------------------ CSS
CSS = """
* { margin:0; padding:0; box-sizing:border-box; }
html,body { width:412px; height:915px; overflow:hidden; }
body { font-family:'Roboto',sans-serif; color:#F2F2F2;
       background:linear-gradient(180deg,#33302B 0%,#292622 45%,#26231F 100%); }
.screen { height:915px; display:flex; flex-direction:column; }
.statusbar { height:32px; padding:2px 20px 0; display:flex; align-items:center;
             justify-content:space-between; font-size:15px; font-weight:700; color:#FFFFFF; }
.statusbar .right { display:flex; align-items:center; gap:7px; font-size:13px; font-weight:700; }
.header { height:56px; display:flex; align-items:center; padding:0 16px; gap:8px;
          color:#A9A9A9; position:relative; }
.header .title { flex:1; text-align:center; font-size:21px; font-weight:900; color:#F5F5F5; letter-spacing:.2px; }
.header .ricons { display:flex; align-items:center; gap:22px; }
.header.bordered { box-shadow:inset 0 -1px 0 rgba(255,255,255,.07); }

/* coach bubble */
.coachrow { display:flex; align-items:stretch; padding:12px 10px 0 4px; }
.coach { width:90px; display:flex; align-items:flex-end; overflow:hidden; }
.coach svg { width:90px; height:auto; margin-bottom:-4px; }
.bubble { flex:1; background:#FFFFFF; border-radius:16px; padding:13px 15px 14px;
          margin-left:-4px; position:relative; box-shadow:0 3px 10px rgba(0,0,0,.35); }
.bubble::before { content:''; position:absolute; left:-16px; top:42px; width:0; height:0;
          border-top:13px solid transparent; border-bottom:13px solid transparent;
          border-right:17px solid #FFFFFF; }
.bubble-head { display:flex; align-items:center; gap:11px; }
.bookdot { width:34px; height:34px; border-radius:50%; background:#D9B48C;
           display:grid; place-items:center; flex:none; }
.bubble-title { flex:1; font-size:15.5px; font-weight:800; color:#232323; line-height:1.2; letter-spacing:-.3px; font-stretch:82%; }
.evalchip { background:#ECECEC; border-radius:8px; padding:4px 9px; font-size:14px;
            font-weight:800; color:#333333; }
.bubble-body { margin-top:6px; font-size:13.5px; font-weight:600; color:#262626; line-height:1.28; letter-spacing:-.35px; font-stretch:82%; }
.bubble-body.plain { margin-top:0; font-size:14.5px; font-weight:700; line-height:1.32; letter-spacing:-.2px; font-stretch:82%; }

/* board */
.board { position:relative; display:grid; margin-top:10px;
         grid-template-columns:repeat(8,1fr); grid-template-rows:repeat(8,1fr); width:412px; height:412px; }
.sq { position:relative; display:flex; align-items:center; justify-content:center; }
.sq.light { background:#EBECD0; } .sq.dark { background:#739552; }
.sq.last { box-shadow:inset 0 0 0 200px rgba(242,201,92,.46); }
.coord { position:absolute; font-size:13px; font-weight:700; line-height:1; z-index:2; }
.coord.rank { top:4px; left:5px; } .coord.file { bottom:4px; right:5px; }
.piece { width:94%; height:94%; display:flex; }
.piece svg { width:100%; height:100%; filter:drop-shadow(0 2px 1px rgba(0,0,0,.20)); }
.badge { position:absolute; top:-10px; right:-10px; width:31px; height:31px; border-radius:50%;
         background:#D9B48C; border:2px solid rgba(255,255,255,.9); display:grid;
         place-items:center; z-index:4; box-shadow:0 1px 3px rgba(0,0,0,.35); }

.boardwrap { position:relative; margin-top:10px; width:412px; height:412px; }
.boardimg { width:412px; height:412px; display:block; }
.boardbadge { position:absolute; width:31px; height:31px; border-radius:50%;
         background:#D9B48C; border:2px solid rgba(255,255,255,.9); display:grid;
         place-items:center; z-index:4; box-shadow:0 1px 3px rgba(0,0,0,.35); }

/* move strip + bottom bar */
.movestrip { height:64px; display:flex; align-items:center; padding:0 20px; gap:13px;
             font-size:19px; font-weight:700; color:#EDEDED; }
.movestrip .chev { color:#9A9A9A; display:flex; }
.mnum { color:#DCDCDC; }
.mmove { color:#F2F2F2; padding:2px; }
.mmove.dim { color:#7E7E7E; }
.mmove.current { background:#383430; border-radius:7px; padding:5px 9px;
                 box-shadow:inset 0 -3px 0 #AFA98F; }
.bookdot.sm { width:25px; height:25px; }
.bottombar { margin-top:auto; padding:12px 20px 28px; display:flex; align-items:flex-end; gap:6px; }
.bbtn { width:66px; flex:none; display:flex; flex-direction:column; align-items:center; gap:6px;
        color:#E6E6E6; font-size:14px; font-weight:600; }
.bbtn.dim { opacity:.42; }
.nextbtn { flex:1; height:70px; margin-left:8px; border-radius:14px; display:grid; place-items:center;
           background:linear-gradient(180deg,#93C65F 0%,#74B33E 55%,#6AA838 100%);
           box-shadow:0 5px 0 #4C7A26, 0 10px 16px rgba(0,0,0,.45);
           color:#FFFFFF; font-size:27px; font-weight:800; letter-spacing:.3px; }

/* summary shared */
.grid3 { display:grid; grid-template-columns:94px 1fr 1fr; padding:0 22px; align-items:center; }
.grid4 { display:grid; grid-template-columns:112px 1fr 54px 1fr; padding:0 22px; align-items:center; }
.pname { text-align:center; font-size:15px; font-weight:700; color:#F5F5F5; padding-top:16px; white-space:nowrap; letter-spacing:-.3px; }
.avatars { margin-top:9px; }
.plabel { font-size:18px; font-weight:700; color:#F0F0F0; }
.avatar { width:98px; height:98px; border-radius:14px; overflow:hidden; justify-self:center; }
.avatar svg { width:100%; height:100%; display:block; }
.avatar.white { border:4px solid #86C94C; } .avatar.black { border:4px solid #141414; }
.accrow { margin-top:16px; }
.accbox { height:60px; border-radius:10px; display:grid; place-items:center;
          font-size:22px; font-weight:800; }
.accbox.white { background:#F4F4F4; color:#222222; margin-right:7px; }
.accbox.black { background:#4C4C4C; color:#FFFFFF; margin-left:7px; }
.divider { height:1px; background:rgba(255,255,255,.13); margin:18px 22px 0; }
.classrow { height:46px; }
.classlabel { font-size:17.5px; font-weight:700; color:#F0F0F0; }
.count { text-align:center; font-size:20px; font-weight:800; }
.classicon { width:37px; height:37px; border-radius:50%; justify-self:center; display:grid;
             place-items:center; color:#FFFFFF; font-size:17px; font-weight:800; }
.chevrond { display:flex; justify-content:center; margin-top:6px; color:#8E8E8E; }
.startbtn { margin:auto 22px 22px; height:80px; border-radius:14px; display:grid; place-items:center;
            background:linear-gradient(180deg,#93C65F 0%,#74B33E 55%,#6AA838 100%);
            box-shadow:0 5px 0 #4C7A26, 0 10px 16px rgba(0,0,0,.45);
            color:#FFFFFF; font-size:27px; font-weight:800; letter-spacing:.3px; }

/* eval card (summary top) */
.evalcard { margin:16px 22px 0; height:106px; border-radius:18px; position:relative; overflow:hidden;
            background:linear-gradient(180deg,#403D39 0%,#403D39 46%,#F3F3F3 46%,#F3F3F3 100%); }
.evalcard .line { position:absolute; left:0; right:0; top:46%; height:2px; background:#9A9A9A; }
.evalcard .dot { position:absolute; right:4px; top:46%; transform:translateY(-50%);
                 width:11px; height:11px; border-radius:50%; background:#E8A15C;
                 border:2px solid #FFFFFF; }

/* details screen */
.ratingbox { height:62px; border-radius:9px; display:grid; place-items:center;
             font-size:22px; font-weight:800; }
.ratingbox.white { background:#F4F4F4; color:#222222; margin-right:7px; }
.ratingbox.black { background:#4C4C4C; color:#FFFFFF; margin-left:7px; }
.advtitle { text-align:center; font-size:24px; font-weight:800; color:#F5F5F5; padding:12px 0 6px; }
.advrow { height:45px; }
.advicon { width:38px; height:38px; border-radius:50%; background:#82BC46; justify-self:center;
           display:grid; place-items:center; }
.lockicon { justify-self:center; display:flex; color:#9A9A9A; }
.viewstats { display:flex; align-items:center; justify-content:center; gap:9px; padding:10px 0 2px;
             font-size:16.5px; font-weight:700; color:#C9C9C9; }
.actionrow { display:grid; grid-template-columns:1fr 1fr; gap:16px; padding:14px 22px 0; }
.actionbtn { height:59px; border-radius:13px; background:#3B3834; display:flex; align-items:center;
             justify-content:center; gap:11px; font-size:19px; font-weight:800; color:#FFFFFF;
             box-shadow:0 4px 0 rgba(0,0,0,.4); }
"""

BOARD_JS = """
const PIECES = __PIECES_JSON__;
function buildBoard(elId, fen, highlights, badgeSquare, flipped) {
  const el = document.getElementById(elId);
  const ranks = fen.split(' ')[0].split('/').map(row => {
    const cells = [];
    for (const ch of row) {
      if (/[1-8]/.test(ch)) { for (let i = 0; i < +ch; i++) cells.push(null); }
      else cells.push(ch);
    }
    return cells;
  });
  for (let dr = 0; dr < 8; dr++) {
    const rank = flipped ? dr + 1 : 8 - dr;
    for (let dc = 0; dc < 8; dc++) {
      const file = flipped ? 7 - dc : dc;
      const ch = ranks[8 - rank][file];
      const isLight = (file + rank) % 2 === 0;
      const sq = 'abcdefgh'[file] + rank;
      const d = document.createElement('div');
      d.className = 'sq ' + (isLight ? 'light' : 'dark');
      if (highlights.includes(sq)) d.classList.add('last');
      const coordColor = isLight ? '#739552' : '#EBECD0';
      if (dc === 0) {
        const c = document.createElement('span'); c.className = 'coord rank';
        c.textContent = rank; c.style.color = coordColor; d.appendChild(c);
      }
      if (dr === 7) {
        const c = document.createElement('span'); c.className = 'coord file';
        c.textContent = 'abcdefgh'[file]; c.style.color = coordColor; d.appendChild(c);
      }
      if (ch !== null) {
        const s = document.createElement('span'); s.className = 'piece';
        const key = (ch === ch.toUpperCase() ? 'w' : 'b') + ch.toUpperCase();
        s.innerHTML = PIECES[key];
        d.appendChild(s);
      }
      if (badgeSquare && sq === badgeSquare) {
        const b = document.createElement('div'); b.className = 'badge';
        b.innerHTML = __BOOK_SVG__; d.appendChild(b);
      }
      el.appendChild(d);
    }
  }
}
""".replace("__PIECES_JSON__", json.dumps(PIECE_MAP)).replace("__BOOK_SVG__", json.dumps(ICON_BOOK))


def statusbar() -> str:
    signal = ('<svg width="19" height="13" viewBox="0 0 19 13">'
              + "".join(f'<rect x="{i * 5}" y="{9 - i * 3}" width="3" height="{4 + i * 3}" rx="1" fill="#FFFFFF"/>'
                        for i in range(4)) + '</svg>')
    battery = ('<svg width="27" height="14" viewBox="0 0 27 14">'
               '<rect x="1" y="1.5" width="21" height="11" rx="3.5" fill="none" stroke="#FFFFFF" stroke-opacity=".55" stroke-width="1.2"/>'
               '<rect x="3" y="3.5" width="12" height="7" rx="2" fill="#FFFFFF"/>'
               '<path d="M24 4.5v5a2.2 2.2 0 0 0 0-5Z" fill="#FFFFFF" fill-opacity=".55"/></svg>')
    return (f'<div class="statusbar"><span>15:06</span>'
            f'<span class="right">{signal}<span>4.5G</span>{battery}</span></div>')


def header(bordered: bool = False) -> str:
    cls = "header bordered" if bordered else "header"
    return (f'<div class="{cls}"><span style="display:flex;color:#B8B8B8">{ICON_BACK}</span>'
            f'<span class="title">Game Review</span>'
            f'<span class="ricons"><span style="display:flex">{ICON_COACH_SEARCH}</span>'
            f'<span style="display:flex">{ICON_GEAR}</span></span></div>')


def coach_bubble(title=None, eval_chip=None, body="", plain=False) -> str:
    body_cls = "bubble-body plain" if plain else "bubble-body"
    head = ""
    if title is not None:
        chip = f'<span class="evalchip">{eval_chip}</span>' if eval_chip else ""
        head = (f'<div class="bubble-head"><span class="bookdot">{ICON_BOOK}</span>'
                f'<span class="bubble-title">{title}</span>{chip}</div>')
    return (f'<div class="coachrow"><div class="coach">{COACH_AVATAR}</div>'
            f'<div class="bubble">{head}<div class="{body_cls}">{body}</div></div></div>')


CLASS_ROWS = [
    # label, left, icon html, right, colour
    ("Brilliant", "0", '<span>!!</span>', "0", "#2BD9C4", "#25B7A5"),
    ("Great", "0", '<span>!</span>', "0", "#7FA8DC", "#84A9D6"),
    ("Book", "2", ICON_BOOK, "1", "#DDB98E", "#D3A97E"),
    ("Mistake", "0", '<span>?</span>', "0", "#F6A95C", "#EE9B4B"),
    ("Miss", "0", '<span>&#10005;</span>', "0", "#F57F72", "#EE6F63"),
    ("Blunder", "0", '<span>??</span>', "0", "#F5503F", "#F23E33"),
]


def class_rows() -> str:
    out = []
    for label, left, icon, right, colour, bg in CLASS_ROWS:
        out.append(
            f'<div class="grid4 classrow"><span class="classlabel">{label}</span>'
            f'<span class="count" style="color:{colour}">{left}</span>'
            f'<span class="classicon" style="background:{bg}">{icon}</span>'
            f'<span class="count" style="color:{colour}">{right}</span></div>')
    return "".join(out)


def players_block() -> str:
    return (
        '<div class="grid3"><span></span>'
        '<span class="pname">SeymourButz6969</span>'
        '<span class="pname">Laiser_unrated</span></div>'
        '<div class="grid3 avatars"><span class="plabel">Players</span>'
        f'<span class="avatar white">{DUCK_AVATAR}</span>'
        f'<span class="avatar black">{HERO_AVATAR}</span></div>'
        '<div class="grid3 accrow"><span class="plabel">Accuracy</span>'
        '<span class="accbox white">100.0</span>'
        '<span class="accbox black">100.0</span></div>')


def summary_page() -> str:
    bubble = coach_bubble(
        body="There are some great moves to review in an otherwise tough game. Let&#8217;s take a look!",
        plain=True)
    return (
        '<div class="screen">' + statusbar() + header() + bubble
        + '<div class="evalcard"><div class="line"></div><div class="dot"></div></div>'
        + players_block()
        + '<div class="divider"></div>'
        + '<div style="padding-top:12px">' + class_rows() + '</div>'
        + f'<div class="chevrond">{ICON_CHEV_D}</div>'
        + '<div class="startbtn">Start Review</div>'
        + '</div>')


def details_page() -> str:
    adv = [
        ("Opening", ICON_THUMB),
        ("Tactics", ICON_CHECK),
        ("Strategy", ICON_CHECK),
    ]
    adv_rows = "".join(
        f'<div class="grid4 advrow"><span class="classlabel">{label}</span><span></span>'
        f'<span class="advicon">{icon}</span>'
        f'<span class="lockicon">{ICON_LOCK}</span></div>' for label, icon in adv)
    return (
        '<div class="screen">' + statusbar() + header(bordered=True)
        + '<div style="padding-top:10px">' + class_rows() + '</div>'
        + f'<div class="chevrond">{ICON_CHEV_D}</div>'
        + '<div class="divider"></div>'
        + '<div class="grid4" style="margin-top:22px"><span class="classlabel">Game Rating</span>'
          '<span class="ratingbox white">1650</span><span></span>'
          '<span class="ratingbox black">1650</span></div>'
        + '<div class="advtitle">Advanced Stats</div>'
        + adv_rows
        + f'<div class="viewstats">{ICON_BARS}<span>View All Stats</span></div>'
        + f'<div class="actionrow"><span class="actionbtn">{ICON_SHARE}Share</span>'
          f'<span class="actionbtn">{ICON_PLUS}New Game</span></div>'
        + '<div class="startbtn">Start Review</div>'
        + '</div>')


def review_page() -> str:
    bubble = coach_bubble(
        title="c4 is the last book move", eval_chip="+0.31",
        body="Immediately pressuring you with a wing pawn.")
    movestrip = (
        '<div class="movestrip">'
        f'<span class="chev">{ICON_CHEV_L}</span>'
        '<span class="mmove dim">d4</span>'
        '<span class="mmove">d5</span>'
        '<span class="mnum">2.</span>'
        f'<span class="bookdot sm">{ICON_BOOK}</span>'
        '<span class="mmove current">c4</span>'
        f'<span style="display:flex">{ICON_BOOKS}</span>'
        '<span class="chev" style="margin-left:auto">'
        + ICON_CHEV_R + '</span></div>')
    bottom = (
        '<div class="bottombar">'
        f'<span class="bbtn">{ICON_BULB}<span>Explain</span></span>'
        f'<span class="bbtn dim">{ICON_BEST}<span>Best</span></span>'
        f'<span class="bbtn">{ICON_STAR}<span>Skills</span></span>'
        '<span class="nextbtn">Next</span></div>')
    if (BASE / "board-review.png").exists():
        # Board layer rendered with the chess.com-boards-and-pieces
        # renderer (Green board + ejgfv pieces, black perspective);
        # see README. Fallback below uses SVG pieces.
        board_html = ('<div class="boardwrap"><img class="boardimg" src="board-review.png" alt="">'
                      f'<div class="boardbadge" style="left:288px;top:145px">{ICON_BOOK}</div></div>')
        script = ""
    else:
        board_html = '<div class="board" id="board"></div>'
        script = ("<script>buildBoard('board',"
                  "'rnbqkbnr/ppp1pppp/8/3p4/2P5/8/PP1PPPPP/RNBQKBNR b KQkq - 0 2',"
                  "['c2','c4'],'c4',true);</script>")
    return (
        '<div class="screen">' + statusbar() + header() + bubble
        + board_html
        + movestrip + bottom
        + '</div>' + script)


def page(body: str) -> str:
    return ("<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
            "<style>@font-face{font-family:'Roboto';src:url('fonts/roboto-var.woff2') "
            "format('woff2');font-weight:100 900;}" + CSS + "</style>"
            "<script>" + BOARD_JS + "</script></head><body>"
            + body + "</body></html>")


PAGES = [
    ("android-summary", summary_page()),
    ("android-review", review_page()),
    ("android-summary-details", details_page()),
]


def main() -> None:
    from playwright.sync_api import sync_playwright

    for name, body in PAGES:
        html_path = BASE / f"{name}.html"
        html_path.write_text(page(body), encoding="utf-8")
        print(f"wrote {html_path}")

    with sync_playwright() as pw:
        browser = pw.chromium.launch()
        ctx = browser.new_context(viewport={"width": W, "height": H},
                                  device_scale_factor=2)
        for name, _ in PAGES:
            pg = ctx.new_page()
            pg.goto((BASE / f"{name}.html").as_uri())
            pg.wait_for_timeout(700)
            out = BASE / f"{name}.png"
            pg.screenshot(path=str(out))
            print(f"shot {out}")
            pg.close()
        browser.close()


if __name__ == "__main__":
    main()
