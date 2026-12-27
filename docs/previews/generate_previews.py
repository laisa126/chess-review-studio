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
from pure black to the grey fill used by the reference board.
Preview panel/card/badge/button styling is adapted for mobile from
the popup and move-review card UI of n5za/chess-mate (popup.css
design tokens and content.js review card/badges), credited in the
README; board and piece rendering above is unchanged. The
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
                      '<path d="M4.5 12.8l4.7 4.7L19.5 6.8" stroke="#101822" stroke-width="3.2" '
                      'fill="none" stroke-linecap="round" stroke-linejoin="round"/>', 20)
ICON_THUMB = svg_wrap(
    "0 0 24 24",
    '<path d="M7 11v9H4.5v-9H7Zm0 0l3.8-6.6c1.7.1 2.7 1.2 2.6 2.8L12.8 10h6.9c1 0 1.7.9 1.5 1.9l-1.1 6.2c-.2 1.1-1.1 1.9-2.2 1.9H7" '
    'fill="#101822"/>', 19)
ICON_LOCK = svg_wrap(
    "0 0 24 24",
    '<rect x="5" y="10.5" width="14" height="9.5" rx="2" fill="#AFC0CE"/>'
    '<path d="M8 10.5V7.8a4 4 0 0 1 8 0v2.7" stroke="#AFC0CE" stroke-width="2.4" fill="none"/>'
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
:root { color-scheme:dark; --bg:#101822; --surface:#172330; --border:#304454;
  --text:#e4edf5; --muted:#afc0ce; --accent:#9be5c3; --control-border:#496174; }
* { margin:0; padding:0; box-sizing:border-box; }
html,body { width:412px; height:915px; overflow:hidden; }
body { font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif; color:var(--text);
       background:linear-gradient(180deg,#101822 0%,#0d141e 100%); }
.screen { height:915px; display:flex; flex-direction:column; }
.statusbar { height:32px; padding:2px 20px 0; display:flex; align-items:center;
             justify-content:space-between; font-size:15px; font-weight:700; color:#e4edf5; }
.statusbar .right { display:flex; align-items:center; gap:7px; font-size:13px; font-weight:700; color:#afc0ce; }
.header { height:58px; display:flex; align-items:center; padding:0 16px; gap:8px; color:#afc0ce; position:relative; }
.header .title { flex:1; text-align:center; font-size:18px; font-weight:750; color:#e4edf5; letter-spacing:-.3px; }
.header .ricons { display:flex; align-items:center; gap:20px; }
.header.bordered { box-shadow:inset 0 -1px 0 #304454; }
.coachrow { display:flex; align-items:stretch; padding:12px 16px 0 8px; }
.coach { width:90px; display:flex; align-items:flex-end; overflow:hidden; }
.coach svg { width:90px; height:auto; margin-bottom:-4px; }
.bubble { flex:1; background:linear-gradient(135deg,#17342f,#14202b); border:1px solid #36515e;
          border-radius:14px; padding:14px 16px 12px; margin-left:-4px; position:relative; color:#edf4f8; }
.bubble::before { content:''; position:absolute; left:-14px; top:40px; width:0; height:0;
          border-top:11px solid transparent; border-bottom:11px solid transparent;
          border-right:15px solid #1d3a34; }
.brandline { display:flex; align-items:center; justify-content:space-between; gap:8px; margin-bottom:8px; }
.brandeyebrow { color:#a5e7c5; font-size:10px; font-weight:800; letter-spacing:1.5px; }
.pill2 { padding:3px 9px; border:1px solid #4a665f; border-radius:20px; color:#b6edd0;
         font-size:11px; font-weight:700; font-variant-numeric:tabular-nums; }
.bubble-head { display:flex; align-items:center; gap:10px; }
.bookdot { width:34px; height:34px; border-radius:7px; background:#14212b; border:1px solid #d9b48c;
           display:grid; place-items:center; flex:none; }
.bubble-title { flex:1; font-size:18px; font-weight:750; color:#edf4f8; line-height:1.25; letter-spacing:-.2px; }
.evalchip { padding:3px 9px; border:1px solid #4a665f; border-radius:20px; color:#b6edd0;
            font-size:12px; font-weight:700; font-variant-numeric:tabular-nums; }
.bubble-body { margin-top:7px; font-size:14px; font-weight:500; color:#bacbd6; line-height:1.45; }
.bubble-body.plain { margin-top:2px; font-size:16px; font-weight:650; color:#edf4f8; line-height:1.35; }
.metrics3 { display:flex; gap:8px; margin-top:12px; }
.metric { flex:1; padding:8px 10px; background:#101c25; border:1px solid #324956; border-radius:8px; }
.metric span { display:block; font-size:10.5px; color:#bacbd6; margin-bottom:2px; }
.metric strong { font-size:16px; font-weight:700; color:#e4edf5; font-variant-numeric:tabular-nums; }
.track2 { height:4px; background:#344652; border-radius:3px; margin:12px 0 6px; overflow:hidden; }
.trackfill { height:100%; width:9%; background:#9be5c3; }
.trackmeta { font-size:11.5px; color:#a9bdc9; }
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
.boardwrap { position:relative; margin-top:12px; width:412px; height:412px; }
.boardimg { width:412px; height:412px; display:block; }
.boardbadge { position:absolute; width:31px; height:31px; border-radius:50%;
         background:#D9B48C; border:2px solid rgba(255,255,255,.9); display:grid;
         place-items:center; z-index:4; box-shadow:0 1px 3px rgba(0,0,0,.35); }
.movestrip { height:58px; display:flex; align-items:center; padding:0 16px; gap:12px;
             font-size:16px; font-weight:600; color:#e4edf5; margin-top:2px; }
.movestrip .chev { color:#afc0ce; display:flex; }
.mnum { color:#afc0ce; font-variant-numeric:tabular-nums; }
.mmove { color:#e4edf5; padding:2px; }
.mmove.dim { color:#7d8fa0; }
.mmove.current { background:#1b2d3b; border:1px solid #526b7b; border-radius:7px; padding:5px 9px; color:#edf4f8; }
.bookdot.sm { width:26px; height:26px; border-radius:7px; }
.bottombar { margin-top:auto; padding:12px 16px 24px; display:flex; align-items:stretch; gap:8px; }
.bbtn { flex:1; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:4px;
        min-height:58px; border:1px solid #496174; border-radius:9px; background:#101822;
        color:#afc0ce; font-size:12.5px; font-weight:600; }
.bbtn.pressed { border-color:#9be5c3; background:#19352f; color:#9be5c3; }
.bbtn.dim { opacity:.45; }
.nextbtn { flex:1.4; display:grid; place-items:center; border-radius:12px;
           background:linear-gradient(180deg,#2b8f66,#1f6f4e); border:1px solid #35a878;
           box-shadow:0 4px 0 #14532d, 0 8px 14px rgba(0,0,0,.4);
           color:#FFFFFF; font-size:18px; font-weight:750; letter-spacing:.2px; }
.cardbox { margin:12px 16px 0; border:1px solid #304454; border-radius:14px; background:#172330; padding:12px 16px; }
.grid3 { display:grid; grid-template-columns:86px 1fr 1fr; padding:0; align-items:center; }
.grid4 { display:grid; grid-template-columns:104px 1fr 44px 1fr; padding:0 4px; align-items:center; }
.pname { text-align:center; font-size:12px; font-weight:700; color:#e4edf5; padding-top:2px; white-space:nowrap; letter-spacing:-.2px; }
.avatars { margin-top:8px; }
.plabel { font-size:16px; font-weight:650; color:#e4edf5; }
.avatar { width:84px; height:84px; border-radius:12px; overflow:hidden; justify-self:center; }
.avatar svg { width:100%; height:100%; display:block; }
.avatar.white { border:3px solid #86c94c; } .avatar.black { border:3px solid #0b0b0b; }
.accrow { margin-top:10px; }
.accbox { height:50px; border-radius:8px; display:grid; place-items:center; font-size:21px; font-weight:750;
          font-variant-numeric:tabular-nums; background:#101c25; border:1px solid #324956; color:#e4edf5; }
.accbox.white { border-color:#4a665f; margin-right:7px; }
.accbox.black { margin-left:7px; }
.divider { height:1px; background:#304454; margin:10px 2px 0; }
.classrow { min-height:38px; }
.classlabel { font-size:15.5px; font-weight:650; color:#e4edf5; }
.count { text-align:center; font-size:18px; font-weight:750; font-variant-numeric:tabular-nums; }
.classicon { min-width:30px; height:30px; padding:0 5px; border-radius:7px; background:#14212b;
             border:1px solid; display:grid; place-items:center; justify-self:center;
             font-size:12px; font-weight:800; }
.chevrond { display:flex; justify-content:center; margin-top:6px; color:#afc0ce; }
.startbtn { margin:auto 16px 20px; height:60px; border-radius:12px; display:grid; place-items:center;
            background:linear-gradient(180deg,#2b8f66,#1f6f4e); border:1px solid #35a878;
            box-shadow:0 4px 0 #14532d, 0 8px 14px rgba(0,0,0,.4);
            color:#FFFFFF; font-size:19px; font-weight:750; letter-spacing:.2px; }
.evalcard { margin:12px 16px 0; border:1px solid #304454; border-radius:14px;
            background:linear-gradient(135deg,#19352f,#182433); padding:10px 16px; }
.evalhead { display:flex; align-items:center; justify-content:space-between; margin-bottom:6px; }
.ratingbox { height:54px; border-radius:8px; display:grid; place-items:center; font-size:21px; font-weight:750;
             font-variant-numeric:tabular-nums; background:#101c25; border:1px solid #324956; color:#e4edf5; }
.ratingbox.white { border-color:#4a665f; margin-right:7px; }
.ratingbox.black { margin-left:7px; }
.advtitle { text-align:center; font-size:20px; font-weight:700; color:#e4edf5; padding:18px 0 8px; }
.advrow { min-height:44px; }
.advicon { width:36px; height:36px; border-radius:50%; background:#9be5c3; justify-self:center;
           display:grid; place-items:center; }
.lockicon { justify-self:center; display:flex; color:#afc0ce; }
.viewstats { display:flex; align-items:center; justify-content:center; gap:9px; padding:12px 0 2px;
             font-size:14px; font-weight:600; color:#afc0ce; }
.actionrow { display:grid; grid-template-columns:1fr 1fr; gap:12px; padding:16px 16px 0; }
.actionbtn { height:54px; border-radius:12px; background:#1b2d3b; border:1px solid #526b7b;
             display:flex; align-items:center; justify-content:center; gap:10px;
             font-size:15px; font-weight:650; color:#edf4f8; }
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
    return (f'<div class="{cls}"><span style="display:flex;color:#AFC0CE">{ICON_BACK}</span>'
            f'<span class="title">Game Review</span>'
            f'<span class="ricons"><span style="display:flex">{ICON_COACH_SEARCH}</span>'
            f'<span style="display:flex">{ICON_GEAR}</span></span></div>')


def coach_bubble(title=None, eval_chip=None, body="", plain=False, metrics=None) -> str:
    if plain:
        inner = (f'<div class="brandline"><span class="brandeyebrow">GAME REVIEW</span>'
                 f'<span class="pill2">Review complete</span></div>'
                 f'<div class="bubble-body plain">{body}</div>')
    else:
        chip = f'<span class="evalchip">{eval_chip}</span>' if eval_chip else ""
        metrics_html = ""
        if metrics:
            boxes = "".join(
                f'<div class="metric"><span>{k}</span><strong>{v}</strong></div>'
                for k, v in metrics)
            metrics_html = f'<div class="metrics3">{boxes}</div>'
        inner = (f'<div class="brandline"><span class="brandeyebrow">GAME REVIEW / COACH</span>{chip}</div>'
                 f'<div class="bubble-head"><span class="bookdot">{ICON_BOOK}</span>'
                 f'<span class="bubble-title">{title}</span></div>'
                 f'<div class="bubble-body">{body}</div>{metrics_html}'
                 f'<div class="track2"><div class="trackfill"></div></div>'
                 f'<div class="trackmeta">Move 3 of 33 · Black to move</div>')
    return (f'<div class="coachrow"><div class="coach">{COACH_AVATAR}</div>'
            f'<div class="bubble">{inner}</div></div>')
CLASS_ROWS = [
    # label, left, icon html, right, colour (chess-mate review badge palette)
    ("Brilliant", "0", '<span>!!</span>', "0", "#A7E3AD", "#A7E3AD"),
    ("Great", "0", '<span>!</span>', "0", "#9BD8C0", "#9BD8C0"),
    ("Book", "2", ICON_BOOK, "1", "#9BE5C3", "#9BE5C3"),
    ("Mistake", "0", '<span>?</span>', "0", "#F3B17D", "#F3B17D"),
    ("Miss", "0", '<span>&#10005;</span>', "0", "#EAB0F4", "#EAB0F4"),
    ("Blunder", "0", '<span>??</span>', "0", "#FF9999", "#FF9999"),
]


def class_rows() -> str:
    out = []
    for label, left, icon, right, colour, bg in CLASS_ROWS:
        out.append(
            f'<div class="grid4 classrow"><span class="classlabel">{label}</span>'
            f'<span class="count" style="color:{colour}">{left}</span>'
            f'<span class="classicon" style="border-color:{bg};color:{bg}">{icon}</span>'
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


def graph_svg() -> str:
    pts = "0,52 30,50 60,54 90,47 120,49 150,42 180,38 210,41 240,30 270,26 300,20 330,15 338,15"
    return ('<svg viewBox="0 0 340 60" preserveAspectRatio="none" style="width:100%;height:32px;display:block">'
            '<line x1="0" y1="38" x2="340" y2="38" stroke="#304454" stroke-width="1.5"/>'
            f'<polyline points="{pts}" fill="none" stroke="#9BE5C3" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round"/>'
            '<circle cx="338" cy="15" r="4" fill="#9BE5C3"/></svg>')


def summary_page() -> str:
    bubble = coach_bubble(
        body="There are some great moves to review in an otherwise tough game. Let&#8217;s take a look!",
        plain=True)
    evalcard = (f'<div class="evalcard"><div class="evalhead"><span class="brandeyebrow">EVALUATION</span>'
                f'<span class="pill2">M1</span></div>{graph_svg()}</div>')
    return (
        '<div class="screen">' + statusbar() + header() + bubble
        + evalcard
        + '<div class="cardbox">' + players_block() + '<div class="divider"></div>'
        + '<div style="padding-top:8px">' + class_rows() + '</div>'
        + f'<div class="chevrond">{ICON_CHEV_D}</div></div>'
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
        + '<div class="cardbox">' + class_rows()
        + f'<div class="chevrond">{ICON_CHEV_D}</div></div>'
        + '<div class="cardbox">'
        + '<div class="grid4"><span class="classlabel">Game Rating</span>'
          '<span class="ratingbox white">1650</span><span></span>'
          '<span class="ratingbox black">1650</span></div>'
        + '<div class="advtitle">Advanced Stats</div>'
        + adv_rows
        + f'<div class="viewstats">{ICON_BARS}<span>View All Stats</span></div>'
        + '</div>'
        + f'<div class="actionrow"><span class="actionbtn">{ICON_SHARE}Share</span>'
          f'<span class="actionbtn">{ICON_PLUS}New Game</span></div>'
        + '<div class="startbtn">Start Review</div>'
        + '</div>')

def review_page() -> str:
    bubble = coach_bubble(
        title="c4 is the last book move", eval_chip="+0.31",
        body="Immediately pressuring you with a wing pawn.",
        metrics=[("Eval", "+0.31"), ("Best move", "c4"), ("Book", "Last")])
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
        f'<span class="bbtn pressed">{ICON_BULB}<span>Explain</span></span>'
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
            "<style>" + CSS + "</style>"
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
