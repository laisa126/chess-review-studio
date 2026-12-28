#!/usr/bin/env python3
"""Generate GitHub screenshot previews of every Chess Review Studio screen.

Renders (412x902 CSS px, deviceScaleFactor 2, Roboto variable font):
  * android-empty.png             - landing/home (import feature cards,
                                    sample-game card, review-option cards)
  * android-import-menu.png       - Game Review summary with the New Game
                                    import menu open
  * android-review.png            - review in the coach-play layout
                                    (move ticker, horizontal eval bar,
                                    played-move caption, coach bubble,
                                    full-bleed board - White perspective
                                    for sample/pasted/file games; Chess.com
                                    picks open from the searched player's
                                    side - move strip, Next button +
                                    Options/Moves/Explain/Best tabs)
  * android-review-scanning.png   - review while the whole-game scan
                                    runs (multi-game chips + status strip
                                    overlaid on the board)
  * android-engine.png            - Settings sheet (top: flip, engine
                                    status, scan presets)
  * android-engine-setup.png      - Settings sheet (lower part: board
                                    toggles, Stockfish card, actions)
  * android-game.png              - Moves sheet (paired move list)
  * android-summary.png           - Game Review summary (top)
  * android-summary-details.png   - summary scrolled: avg cp loss
                                    expanded, Game Rating, Advanced Stats
  * android-summary-stats.png     - summary scrolled: Advanced Stats
                                    details expanded + key moments
  * android-paste-dialog.png      - Paste PGN dialog over the review
  * android-chesscom-dialog.png   - Chess.com username dialog
  * android-chesscom-games.png    - Chess.com games list dialog

Screens are recreated in HTML/CSS from the Android app's current
Compose layout (dp measurements, colours, radii, copy) so the
screenshots match the app exactly. The board layer is composited
with PIL from the app's own ejgfv piece PNGs
(android/app/src/main/res/drawable-nodpi) on the Green board
(#EEEED2/#769655) from White's perspective for the sample game, with last-move highlight,
best-move arrow, coordinates and classification badge - the same
rendering the app's Board composable produces. Coach and player
avatar illustrations are original drawings made for this project.

Run:  python3 docs/previews/generate_previews.py
Requires Playwright + Chromium and Pillow
(pip install playwright pillow &&
python3 -m playwright install chromium).
"""

import json
import pathlib

BASE = pathlib.Path(__file__).resolve().parent
PIECES_DIR = BASE / "pieces"

W, H = 412, 902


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
                     '<path d="M20 12H5.5M11 4.5L4.2 12l6.8 7.5" stroke="currentColor" '
                     'stroke-width="3.0" stroke-linecap="round" stroke-linejoin="round"/>', 26)
ICON_GEAR = svg_wrap(
    "0 0 24 24",
    '<path fill-rule="evenodd" fill="currentColor" d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z '
    'M12 8.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 1 0 0-6.4Z"/>', 26)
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
    "0 0 120 210",
    '<rect x="46" y="128" width="28" height="36" rx="7" fill="#7C4E30"/>'
    '<path d="M2 210C8 176 26 164 44 158C52 164 56 170 60 176C64 170 68 164 76 158C94 164 112 176 118 210Z" fill="#5F6FAE"/>'
    '<path d="M46 158L74 158L60 180Z" fill="#F4F4F2"/>'
    '<circle cx="22" cy="92" r="9" fill="#96684A"/><circle cx="98" cy="92" r="9" fill="#96684A"/>'
    '<ellipse cx="21" cy="92" rx="3.4" ry="5" fill="#7C4E30"/><ellipse cx="99" cy="92" rx="3.4" ry="5" fill="#7C4E30"/>'
    '<path d="M60 30C86 30 100 54 100 80C100 104 92 128 76 138C66 144 54 144 44 138C28 128 20 104 20 80C20 54 34 30 60 30Z" fill="#96684A"/>'
    '<path d="M20 84C18 38 36 14 60 14C84 14 102 38 100 84C99 66 96 54 88 46C80 38 70 34 60 36C50 34 40 38 32 46C24 54 21 66 20 84Z" fill="#1A1410"/>'
    '<path d="M36 70Q47 65 58 69M62 69Q73 65 84 70" stroke="#1E130C" stroke-width="6.5" fill="none" stroke-linecap="round"/>'
    '<path d="M38 84Q47 76 56 84Q47 90.5 38 84Z" fill="#FFFFFF"/><path d="M64 84Q73 76 82 84Q73 90.5 64 84Z" fill="#FFFFFF"/>'
    '<path d="M38 84Q47 76 56 84M64 84Q73 76 82 84" stroke="#1E130C" stroke-width="2.2" fill="none" stroke-linecap="round"/>'
    '<circle cx="49.5" cy="84" r="4.2" fill="#241407"/><circle cx="75.5" cy="84" r="4.2" fill="#241407"/>'
    '<circle cx="51" cy="82.4" r="1.1" fill="#FFFFFF"/><circle cx="77" cy="82.4" r="1.1" fill="#FFFFFF"/>'
    '<path d="M60 90L56 102Q60 107 64 102" stroke="#7A4C2A" stroke-width="2.2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>'
    '<ellipse cx="55" cy="103.5" rx="3" ry="2" fill="#633C22"/><ellipse cx="65" cy="103.5" rx="3" ry="2" fill="#633C22"/>'
    '<path d="M40 118Q60 134 80 118Q60 126 40 118Z" fill="#FFFFFF"/>'
    '<path d="M40 118Q60 134 80 118M40 118Q37.5 113 37.5 109M80 118Q82.5 113 82.5 109" stroke="#4E3018" stroke-width="2.4" fill="none" stroke-linecap="round"/>'
    '<path d="M50 146Q60 152 70 146L70 156Q60 160 50 156Z" fill="#000000" opacity=".16"/>'
    '<path d="M38 154L58 162L49 186L34 166Z" fill="#F4F4F2"/>'
    '<path d="M82 154L62 162L71 186L86 166Z" fill="#F4F4F2"/>')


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
html,body { width:412px; height:902px; overflow:hidden; }
body { font-family:'Roboto',sans-serif; color:#F1F1F1;
       background:#22211F; }
.screen { height:902px; display:flex; flex-direction:column; position:relative; }
.homeind { position:absolute; left:50%; transform:translateX(-50%); bottom:6px; width:136px; height:4px;
           border-radius:2px; background:rgba(241,241,241,.6); flex:none; }
.statusbar { height:48px; flex:none; padding:2px 20px 0; display:flex; align-items:center;
             justify-content:space-between; font-size:15px; font-weight:700; color:#FFFFFF; }
.statusbar .right { display:flex; align-items:center; gap:7px; font-size:13px; font-weight:700; }

/* headers */
.hdr { height:50px; flex:none; display:flex; align-items:center; padding:0 1px; gap:2px; position:relative; }
.hdr.sum { padding:0 16px; }
.hchip { width:48px; height:48px; display:grid;
         place-items:center; color:#969592; flex:none; }
.hchip.dis { opacity:.45; }
.hchip svg { width:23px; height:23px; display:block; }
.hchip.back svg { width:28px; height:28px; }
.hchip.srch svg { width:30px; height:30px; }
.hchip.gear svg { width:24px; height:24px; }
.hchip.flip svg { width:26px; height:26px; }
.hdr.sum .hchip.gear svg { width:26px; height:26px; }
.htitle { position:absolute; left:50%; top:50%; transform:translate(-50%,-56%); font-size:17.5px; font-weight:800; letter-spacing:-0.4px; color:#F1F1F1; white-space:nowrap; }
.wordmark { position:absolute; left:50%; top:50%; transform:translate(-50%,-54%); display:flex; align-items:center; gap:6px; font-size:16px; font-weight:800; letter-spacing:-.3px; color:#F1F1F1; white-space:nowrap; }
.wordmark svg { width:24px; height:29px; display:block; flex:none; }
.hmed { width:40px; height:40px; margin-left:12px; border-radius:10px; background:#37332F; border:1px solid #45413B; display:grid; place-items:center; flex:none; font-size:25px; color:#81B64C; line-height:1; }
.apptitle { flex:1; font-size:17px; font-weight:800; color:#F1F1F1; white-space:nowrap; }
.importbtn { border:1px solid #4C4847; border-radius:12px; padding:8px 16px; font-size:14px; background:#3E3B38;
             font-weight:600; color:#F1F1F1; flex:none; }

/* generic buttons (chess.com language: 12px radii, flat dark secondaries) */
.btn { display:grid; place-items:center; font-size:15px; font-weight:600; border-radius:12px; }
.btn.primary { background:linear-gradient(180deg,#85B950,#5E9947); box-shadow:0 2px 0 rgba(70,110,45,.8),0 5px 8px rgba(0,0,0,.25); color:#FFFFFF; font-weight:700; }
.btn.outline { border:1px solid #4C4847; color:#F1F1F1; background:#3E3B38; }
.btn.dis { opacity:.38; }
.card { background:linear-gradient(180deg,#3A3733,#343231); border-radius:14px; padding:12px; flex:none; }

/* coach bubble */
.coachwrap { padding:0 9px; flex:none; }
.coachrow { display:flex; align-items:flex-start; margin-top:-13px; }
.coachava { width:76px; height:104px; flex:none; position:relative; }
.coachava img { position:absolute; left:21px; top:25px; width:54px; height:79px; object-fit:cover; display:block; }
.coachava.sum { width:76px; height:74px; }
.coachava.sum img { position:absolute; left:2px; top:-8px; width:84px; height:92px; object-fit:cover; }
.bubble { flex:1; min-height:62px; background:#FFFFFF; border-radius:12px;
          padding:10px 14px; position:relative;
          display:flex; flex-direction:column; justify-content:center; }
.bubble.sum::before { content:''; position:absolute; left:-9px; top:65%; margin-top:-9px;
          width:19px; height:19px; background:#FFFFFF; border-bottom-left-radius:7px; transform:rotate(25deg); }
.btail { position:absolute; left:-15px; top:11px; width:26px; height:26px; }
.bubble.sum { padding:13px 14px; justify-content:flex-start; min-height:66px; }
.bubble.sum .stext { font-size:15px; font-weight:500; color:#191919; line-height:20px; }
.coachstack { display:flex; flex-direction:column; gap:9px; margin-top:-29px; flex:1; }
.coachstack .bubble { flex:none; }
.btext { font-size:15px; font-weight:500; color:#191919; line-height:20px; }
.caption { padding:5px 0 3px 8px; font-size:15px; line-height:20px; }
.caption .cnum { color:#969592; font-weight:500; }
.caption .csan { color:#F1F1F1; font-weight:700; }
.caption .clab { font-weight:600; }

/* scanning status strip overlaid on the board's bottom edge */
.slot { position:absolute; left:8px; right:8px; bottom:8px; z-index:5; }
.strip { background:#37332F; border-radius:12px; padding:8px 12px; box-shadow:0 6px 16px rgba(0,0,0,.35); }
.slotline { font-size:14px; font-weight:600; color:#969592; white-space:nowrap;
            overflow:hidden; text-overflow:ellipsis; }
.strip-row { display:flex; align-items:center; gap:10px; }
.strip-label { flex:1; min-width:0; font-size:14px; font-weight:600; color:#F1F1F1; white-space:nowrap;
               overflow:hidden; text-overflow:ellipsis; }
.strip-meta { font-size:12px; color:#969592; white-space:nowrap; flex:none; }
.stopbtn { border:1px solid #4C4847; color:#F1F1F1; background:#3E3B38; border-radius:12px; padding:5px 12px;
           font-size:14px; font-weight:600; flex:none; }
.strip-bar { height:4px; border-radius:2px; background:#45413B; margin-top:5px; overflow:hidden; }
.strip-bar i { display:block; height:100%; background:#81B64C; }

/* multi-game chips */
.gamechips { display:flex; gap:8px; padding:0 12px 8px; flex:none; overflow:hidden; }
.gchip { border:1px solid #4C4847; border-radius:999px; padding:6px 12px; font-size:13px; font-weight:600;
         background:#3E3B38; color:#F1F1F1; white-space:nowrap; }
.gchip.sel { background:linear-gradient(180deg,#85B950,#5E9947); border:1px solid transparent; color:#FFFFFF; }

/* board: full-bleed, horizontal eval bar above it */
.boardwrap { flex:none; position:relative; margin-top:9px; }
.boardimg { width:412px; height:412px; display:block; }
.selhint { position:absolute; top:8px; left:50%; transform:translateX(-50%); z-index:5;
           background:rgba(34,33,31,.88); color:#81B64C; border-radius:999px;
           padding:5px 12px; font-size:12px; font-weight:600; white-space:nowrap; }
.evalbar-h { flex:none; height:21px; margin:7px 17px 0; border-radius:4px; background:#4C4847;
             position:relative; overflow:hidden; display:flex; align-items:center; }
.evalbar-h .ew { position:absolute; left:0; top:0; bottom:0; background:#F1F1F1; }
.evalbar-h .et { position:relative; padding-left:9px; font-size:13px; font-weight:800; color:#191919; }
.ticker { height:28px; flex:none; position:relative; overflow:hidden; display:flex; align-items:center; margin-top:2px; }
.ticker-in { display:flex; align-items:baseline; white-space:nowrap; padding-left:12px; }
.tk-item { display:flex; align-items:baseline; gap:3px; margin-right:15px; }
.tk-num { font-size:15px; font-weight:600; color:#C9C9C9; }
.tk-san { font-size:15px; font-weight:600; color:#F1F1F1; }
.tk-san.cur { font-weight:800; border-bottom:2px solid #F1F1F1; padding-bottom:1px; }
.ticker::before { content:''; position:absolute; left:0; top:0; bottom:0; width:30px; z-index:2;
                  background:linear-gradient(90deg,#22211F,transparent); }
.ticker::after { content:''; position:absolute; right:0; top:0; bottom:0; width:44px; z-index:2;
                 background:linear-gradient(270deg,#22211F,transparent); }
.clocks { flex:none; display:flex; justify-content:space-between; padding:9px 8px 0; }
.clock { width:82px; height:33px; border-radius:6px; display:flex; align-items:center; padding:0 11px 0 10px; }
.clock .ct { margin-left:auto; font-size:17px; font-weight:700; }
.clock.w { background:#FFFFFF; color:#191919; }
.clock.b { background:#161513; color:#969592; }
.clock svg { width:18px; height:18px; flex:none; display:block; }

/* move strip */
.movestrip { display:flex; align-items:center; padding:0 12px; flex:none; height:44px; }
.ms-arrow { width:44px; display:grid; place-items:center; color:#969592; font-size:44px; flex:none; }
.ms-list { flex:1; display:flex; align-items:center; justify-content:flex-start; padding-left:125px; gap:27.5px; overflow:hidden; }
.ms-item { display:flex; align-items:center; gap:3px; flex:none; }
.ms-num { font-size:15px; font-weight:600; color:#969592; }
.ms-chip { display:flex; align-items:center; gap:3px; border-radius:4px; padding:3px 4.5px 3px 2px; position:relative; }
.ms-chip { border-radius:6px; }
.ms-chip.sel { background:#3A3633; }
.ms-chip.sel::after { content:''; position:absolute; left:2px; right:2px; bottom:1px; height:2.5px; border-radius:2px; background:#C9C4BC; }
.ms-sym { font-size:14px; font-weight:800; }
.ms-san { font-size:16px; font-weight:800; color:#FFFFFF; }
.ms-san.sel { color:#FFFFFF; }
.ms-book { width:14px; height:14px; border-radius:50%; background:#D5A47D; color:#FFFFFF;
           display:grid; place-items:center; flex:none; margin-left:1.5px; margin-right:-3.5px; }
.ms-book svg { width:14px; height:14px; display:block; }
.ms-list { -webkit-mask-image:linear-gradient(90deg,transparent,#000 18px,#000 97%,transparent 100%);
           mask-image:linear-gradient(90deg,transparent,#000 18px,#000 97%,transparent 100%); }

/* tab content area */
.tabarea { flex:1; overflow:hidden; padding:0 12px; display:flex; flex-direction:column; }
.mlist { display:flex; flex-direction:column; gap:2px; padding-top:2px; }
.mrow { display:flex; align-items:center; gap:6px; height:36px; flex:none; }
.mnum2 { width:30px; font-size:12px; font-weight:600; color:#969592; flex:none; }
.mcell { flex:1; border-radius:10px; background:#2B2825; padding:7px 8px; display:flex; align-items:center; gap:6px;
         height:36px; overflow:hidden; }
.mdot { width:8px; height:8px; border-radius:50%; flex:none; }
.mtext { font-size:14px; font-weight:600; color:#F1F1F1; white-space:nowrap;
         overflow:hidden; text-overflow:ellipsis; }
.mcell.sel { background:#3A3633; }
.mcell.sel .mtext { color:#FFFFFF; font-weight:700; }

/* engine tab */
.eng-title { font-size:14px; font-weight:700; letter-spacing:.4px; color:#F1F1F1; margin:14px 0 8px; flex:none; }
.presetrow { display:flex; gap:8px; flex:none; }
.preset { flex:1; height:44px; border-radius:12px; display:grid; place-items:center;
          font-size:14px; font-weight:500; background:#3E3B38; color:#F1F1F1; }
.preset.sel { background:linear-gradient(180deg,#85B950,#5E9947); color:#FFFFFF; font-weight:700; }
.switchrow { display:flex; align-items:center; justify-content:space-between; margin-top:22px;
             font-size:15px; color:#F1F1F1; flex:none; }
.switch { width:52px; height:32px; border-radius:999px; background:#81B64C; position:relative; flex:none; }
.switch .knob { position:absolute; right:4px; top:4px; width:24px; height:24px;
                border-radius:50%; background:#FFFFFF; }
.switch.off { background:#45413B; }
.switch.off .knob { right:auto; left:4px; background:#B8B2A7; }
.engbtnrow { display:flex; gap:8px; margin-top:14px; flex:none; }
.engbtnrow .btn { height:40px; padding:0 12px; white-space:nowrap; font-size:14px; }
.panel-eval { font-size:24px; font-weight:800; color:#F1F1F1; line-height:32px; }
.panel-line { font-size:14px; line-height:20px; color:#F1F1F1; margin-top:6px; }
.panel-meta { font-size:12px; color:#969592; margin-top:6px; }
.tip { font-size:12px; color:#969592; line-height:16px; margin-top:12px; }
.st-status { font-size:14px; font-weight:600; color:#F1F1F1; }
.st-line { font-size:14px; line-height:20px; color:#F1F1F1; margin-top:4px; }
.st-msg { font-size:14px; line-height:20px; color:#969592; margin-top:4px; }

/* game tab */
.gametop { display:flex; gap:8px; flex:none; }
.gametop .btn { height:40px; padding:0 14px; }
.card-title { font-size:14px; font-weight:700; letter-spacing:-0.2px; color:#F1F1F1; margin-bottom:6px; }
.card-line { font-size:14px; line-height:20px; color:#F1F1F1; }
.card-line.mut { color:#969592; }
.mt12 { margin-top:12px; }
.copybtn { height:40px; border-radius:12px; border:1px solid #4C4847; color:#F1F1F1; background:#3E3B38;
           display:grid; place-items:center; font-size:14px; font-weight:500; flex:none; }

/* bottom chrome: full-width Next button + four-tab action bar */
.nextrow { flex:none; padding:8px 12px 0; }
.nextbtn { height:52px; border-radius:12px; background:linear-gradient(180deg,#85B950,#5E9947);
           box-shadow:0 2px 0 rgba(70,110,45,.8),0 5px 8px rgba(0,0,0,.25),inset 0 0 0 1px #5D9948;
           color:#FFFFFF; display:grid; place-items:center;
           font-size:20px; font-weight:800; letter-spacing:1.2px; }
.nextbtn.dis { opacity:.45; }
.tabrow { flex:none; display:flex; padding:5px 4px 12px; }
.btab { flex:1; height:56px; display:flex; flex-direction:column; align-items:center;
        justify-content:center; gap:3px; color:#8F8C88; }
.btab.sel { color:#F1F1F1; }
.btab svg { width:24px; height:24px; display:block; }
.btab .tl { font-size:11px; font-weight:600; line-height:14px; }

/* summary screen */
.sumscroll { flex:1; overflow:hidden; padding:8px 12px 0; display:flex; flex-direction:column; gap:14px; }
.evalcard { border-radius:14px; background:#F1F1F1; overflow:hidden; flex:none; }
.evalcard svg { display:block; }
.sumrow { display:flex; align-items:center; flex:none; }
.sumlab { width:148px; flex:none; }
.databox { width:92px; flex:none; }
.databox.second { margin-left:46px; }
.plabel { font-size:17px; font-weight:800; color:#F1F1F1; }
.sumcard { background:linear-gradient(180deg,#3A3733,#343231); border-radius:14px; padding:8px 12px; display:flex; flex-direction:column; flex:none; }
.pcol { display:flex; flex-direction:column; align-items:center; gap:4px; width:92px; flex:none; }
.pname { font-size:13px; font-weight:700; color:#F1F1F1; white-space:nowrap; overflow:hidden;
         text-overflow:ellipsis; max-width:100%; text-align:center; line-height:17px; }
.pava { width:84px; height:84px; border-radius:12px; display:grid; place-items:center;
        font-size:32px; font-weight:800; }
.pava.w { background:#F1F1F1; border:1px solid #45413B; color:#191919; }
.pava.b { background:#3E3B38; border:1px solid #45413B; color:#FFFFFF; }
.accbox { border-radius:12px; text-align:center; padding:9px 0; font-size:26px; font-weight:800; }
.accbox.w { background:#F1F1F1; color:#191919; }
.accbox.b { background:#4C4847; color:#FFFFFF; }
.divider { height:1px; background:#45413B; flex:none; }
.classrow { height:42px; display:flex; align-items:center; flex:none; }
.classlabel { width:148px; flex:none; font-size:14px; font-weight:700; color:#F1F1F1; }
.count { width:92px; flex:none; text-align:center; font-size:20px; font-weight:800; }
.discslot { width:46px; flex:none; display:grid; place-items:center; }
.classicon { width:27px; height:27px; border-radius:50%; display:grid; place-items:center;
             color:#FFFFFF; font-size:12px; font-weight:800; }
.chevbtn { display:grid; place-items:center; height:36px; color:#969592; font-size:22px; flex:none; }
.chevbtn .rot { transform:rotate(180deg); display:block; }
.avgnum { text-align:center; font-size:15px; font-weight:700; color:#F1F1F1; }
.advtitle { font-size:22px; font-weight:800; color:#F1F1F1; text-align:center; padding:10px 0 8px; flex:none; }
.advrow { height:38px; }
.advicon { width:25px; height:25px; border-radius:50%; background:#81B64C; display:grid;
           place-items:center; color:#FFFFFF; }
.advicon svg { width:14px; height:14px; }
.lockicon { color:#969592; display:grid; place-items:center; }
.lockicon svg { width:28px; height:28px; }
.advdetail { font-size:13px; line-height:18px; color:#969592; padding:0 8px 6px 80px; flex:none; }
.viewstats { display:flex; align-items:center; justify-content:center; gap:6px; padding-top:12px;
             color:#969592; font-size:14px; flex:none; }
.viewstats svg { width:20px; height:20px; }
.viewstats .rot { transform:rotate(180deg); display:block; }
.sumactions { display:flex; gap:12px; flex:none; }
.sumact { flex:1; height:52px; border-radius:12px; background:#3E3B38; border:1px solid #4C4847;
          color:#EDF4F8; display:flex; align-items:center; justify-content:center; gap:8px;
          font-size:16px; font-weight:700; }
.sumact svg { width:20px; height:20px; }
.keyhead { font-size:16px; font-weight:700; color:#F1F1F1; flex:none; }
.keycard { background:linear-gradient(180deg,#3A3733,#343231); border-radius:14px; padding:12px; display:flex; align-items:center;
           gap:10px; flex:none; }
.keybadge { width:34px; height:34px; border-radius:50%; display:grid; place-items:center;
            color:#FFFFFF; font-size:13px; font-weight:800; flex:none;
            }
.keymid { flex:1; min-width:0; }
.keyt { font-size:16px; font-weight:700; color:#F1F1F1; white-space:nowrap; overflow:hidden;
        text-overflow:ellipsis; }
.keys { font-size:12px; color:#969592; margin-top:2px; }
.keychev { font-size:22px; color:#969592; flex:none; }
.cta { flex:none; margin:0 12px 35px; height:57px; border-radius:12px;
       background:linear-gradient(180deg,#85B950,#5E9947);
       box-shadow:0 2px 0 rgba(70,110,45,.8),0 5px 8px rgba(0,0,0,.25); color:#FFFFFF; display:grid; place-items:center;
       font-size:20px; font-weight:800; }

/* empty state */
.empty { flex:1; display:flex; align-items:center; justify-content:center; padding:0 28px; }
.empty-col { display:flex; flex-direction:column; align-items:center; gap:14px; width:100%; }
.medallion { width:88px; height:88px; border-radius:50%; background:#332F2B; border:1px solid #45413B;
             display:grid; place-items:center;
             font-size:44px; color:#81B64C; }
.empty-title { font-size:22px; font-weight:700; color:#F1F1F1; text-align:center; }
.empty-sub { font-size:14px; color:#969592; text-align:center; line-height:20px; }
.btnrow2 { display:flex; gap:8px; width:100%; }
.btnrow2 .btn { flex:1; }
.optcard { width:100%; text-align:left; padding:14px; }
.empty .btn { width:100%; height:52px; border-radius:12px; font-size:14px; font-weight:600; }

/* import dropdown menu */
.menu { position:absolute; top:92px; right:12px; width:232px; background:#37332F; border-radius:12px;
        box-shadow:0 10px 24px rgba(0,0,0,.50); padding:6px 0; z-index:30; }
.menu-item { padding:12px 16px; font-size:14px; color:#F1F1F1; }

/* dialogs */
.scrim { position:absolute; inset:0; background:rgba(0,0,0,.55); z-index:40; }
.dialog { position:absolute; left:24px; right:24px; background:#37332F; border-radius:16px;
          padding:20px; z-index:41; box-shadow:0 12px 32px rgba(0,0,0,.50);
          display:flex; flex-direction:column; gap:14px; }
.dlg-title { font-size:20px; font-weight:800; color:#F1F1F1; }
.dlg-text { font-size:14px; line-height:20px; color:#969592; }
.field { background:#211E1B; border:1px solid #4C4847; border-radius:10px;
          padding:12px 14px; position:relative; }
.field .fval { font-size:15px; color:#F1F1F1; }
.field .fph { font-size:15px; color:#969592; }
.dlg-row { display:flex; gap:10px; }
.dlg-btn { flex:1; height:48px; border-radius:12px; background:#3E3B38;
           border:1px solid #4C4847; color:#F1F1F1; font-size:15px; font-weight:700;
           display:flex; align-items:center; justify-content:center; }
.dlg-btn.pri { flex:1.2; background:linear-gradient(180deg,#85B950,#5E9947); border:none;
               color:#FFFFFF; box-shadow:0 3px 0 #4C7A26; }
.dlg-btn.dis { opacity:.38; }
.gameitem { padding:10px 0; }
.gameitem .gt { font-size:16px; font-weight:700; color:#F1F1F1; white-space:nowrap;
                overflow:hidden; text-overflow:ellipsis; }
.gameitem .gs { font-size:12px; color:#969592; margin-top:2px; }
.gdivider { height:1px; background:#4C4847; }
.spin { width:18px; height:18px; border-radius:50%; border:2px solid #45413B;
        border-top-color:#81B64C; display:inline-block; vertical-align:-3px; margin-right:8px; }

/* landing (Chess.com home language) */
.landscroll { flex:1; overflow:hidden; display:flex; flex-direction:column; padding-bottom:52px; }
.featrow { display:flex; gap:12px; padding:6px 12px 0; overflow:hidden; flex:none; }
.featcard { width:150px; height:84px; flex:none; border-radius:14px;
            background:linear-gradient(180deg,#3A3733,#343231);
            display:flex; flex-direction:column; align-items:center; justify-content:center; gap:3px; padding:6px 8px; }
.featcard svg { width:34px; height:34px; display:block; }
.featcard .fi { width:34px; height:34px; display:block; }
.featcard .fi svg { width:34px; height:34px; display:block; }
.ft { font-size:15px; font-weight:700; color:#F1F1F1; white-space:nowrap; }
.fs { font-size:12px; color:#969592; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; max-width:134px; }
.sechead { font-size:15px; font-weight:800; color:#F1F1F1; padding:20px 12px 10px; flex:none; }
.samplecard { margin:0 12px; height:84px; border-radius:14px;
              background:linear-gradient(180deg,#3A3733,#343231);
              display:flex; align-items:stretch; overflow:hidden; flex:none; }
.samplethumb { width:84px; flex:none; position:relative;
               background:repeating-conic-gradient(#EEEED2 0% 25%, #769655 0% 50%) 50% / 28px 28px; }
.samplethumb .fi { position:absolute; left:50%; top:50%; transform:translate(-50%,-50%); width:44px; height:44px; }
.samplethumb .fi svg { width:44px; height:44px; display:block; }
.samplemid { flex:1; display:flex; flex-direction:column; justify-content:center; padding-left:14px; min-width:0; gap:3px; }
.st1 { font-size:16px; font-weight:700; color:#F1F1F1; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.st2 { font-size:13px; color:#969592; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.samplebtn { width:52px; height:52px; margin:auto 12px auto 8px; border-radius:12px; flex:none;
             background:linear-gradient(180deg,#85B950,#5E9947);
             box-shadow:0 2px 0 rgba(70,110,45,.8), inset 0 0 0 1px #5D9948;
             display:grid; place-items:center; color:#FFFFFF; }
.samplebtn svg { width:24px; height:24px; display:block; }
.presetrow2 { display:flex; gap:12px; padding:0 12px; flex:none; }
.presetcard { flex:1; height:112px; border-radius:14px;
              background:linear-gradient(180deg,#3A3733,#343231);
              display:flex; flex-direction:column; align-items:center; justify-content:center; gap:4px; }
.presetcard.sel { box-shadow:inset 0 0 0 2px #81B64C; }
.presetcard svg { width:40px; height:40px; display:block; }
.pt { font-size:17px; font-weight:800; color:#F1F1F1; }
.ps { font-size:12px; color:#969592; }
.togglecard { margin:12px 12px 0; border-radius:14px;
              background:linear-gradient(180deg,#3A3733,#343231); padding:2px 14px 12px; flex:none; }
.togglecard .switchrow:first-child { margin-top:12px; }
.playcta { margin:40px 12px 0; height:58px; border-radius:12px; flex:none;
           background:linear-gradient(180deg,#85B950,#5E9947);
           box-shadow:0 3px 0 #4C7A26, 0 6px 10px rgba(0,0,0,.25), inset 0 0 0 1px #5D9948;
           display:grid; place-items:center; font-size:20px; font-weight:800; color:#FFFFFF; }
.credit { margin-top:16px; text-align:center; font-size:12px; color:#969592; flex:none; }
.bottomnav { flex:none; height:42px; display:flex; align-items:stretch; }
.bntab { flex:1; display:flex; flex-direction:column; align-items:center;
        justify-content:center; gap:2px; }
.bntab .bnicon svg { width:24px; height:24px; display:block; color:#C3C2C0; }
.bntab .bnlabel { font-size:10px; font-weight:600; color:#A09E9C; }
.bntab.active .bnicon svg { color:#FFFFFF; }
.bntab.active .bnlabel { color:#FFFFFF; }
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
      const coordColor = isLight ? '#769655' : '#EEEED2';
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


ICON_FLIP = svg_wrap(
    "0 0 24 24",
    '<path d="M17.65 6.35A8 8 0 1 0 19.73 14h-2.08a6 6 0 1 1-1.41-6.24L13 11h7V4l-2.35 2.35Z" fill="currentColor"/>', 24)
ICON_SEARCH = svg_wrap(
    "0 0 24 24",
    '<circle cx="10.5" cy="10.5" r="6.3" stroke="currentColor" stroke-width="2.1" fill="none"/>'
    '<path d="M15.3 15.3L20.5 20.5" stroke="currentColor" stroke-width="2.3" stroke-linecap="round"/>', 24)
ICON_BULB = svg_wrap(
    "0 0 24 24",
    '<path d="M12 2.4a7.1 7.1 0 0 0-4.3 12.7c.7.6 1.2 1.3 1.2 2.2h6.2c0-.9.5-1.6 1.2-2.2A7.1 7.1 0 0 0 12 2.4Z" fill="currentColor"/>'
    '<rect x="9.7" y="18.3" width="4.6" height="1.7" rx="0.85" fill="currentColor"/>', 27)
ICON_SEARCHSTAR = svg_wrap(
    "0 0 24 24",
    '<circle cx="10.3" cy="10.3" r="6.4" stroke="currentColor" stroke-width="2.5" fill="none"/>'
    '<path d="M15.2 15.2L20.6 20.6" stroke="currentColor" stroke-width="2.7" stroke-linecap="round"/>'
    '<path d="M10.3 6.8l1.1 2.4 2.6.3-1.9 1.8.5 2.6-2.3-1.3-2.3 1.3.5-2.6L6.6 9.5l2.6-.3Z" fill="currentColor"/>', 24)
ICON_STAR = svg_wrap(
    "0 0 24 24",
    '<path d="M12 2.6l2.9 6.1 6.7.8-4.9 4.6 1.3 6.6L12 17.5l-6 3.2 1.3-6.6L2.4 9.5l6.7-.8Z" fill="currentColor"/>', 26)
ICON_BOOK = svg_wrap(
    "0 0 24 24",
    '<path d="M12 5.4c-1.7-1.6-4.1-2.3-7-2.1v13.6c2.9-.2 5.3.5 7 2.1 1.7-1.6 4.1-2.3 7-2.1V3.3c-2.9-.2-5.3.5-7 2.1Z" fill="currentColor"/>'
    '<path d="M12 5.6v13.2" stroke="#D9B48C" stroke-width="1.4"/>', 15)
ICON_LISTTAB = svg_wrap(
    "0 0 24 24",
    '<path d="M4 6.2h2.6v2.6H4zM9.5 6.2H20M4 10.7h2.6v2.6H4zM9.5 10.7H20M4 15.2h2.6v2.6H4zM9.5 15.2H20" '
    'stroke="currentColor" stroke-width="2.1" stroke-linecap="round" fill="none"/>', 24)
ICON_INFO = svg_wrap(
    "0 0 24 24",
    '<circle cx="12" cy="12" r="8.6" stroke="currentColor" stroke-width="2" fill="none"/>'
    '<circle cx="12" cy="8.1" r="1.5" fill="currentColor"/>'
    '<path d="M12 11.2v4.8" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/>', 24)


ICON_PAWN = ('<svg viewBox="0 0 18 22"><circle cx="9" cy="4.6" r="3.9" fill="#81B64C"/>'
             '<rect x="4.4" y="9.2" width="9.2" height="2.2" rx="1.1" fill="#81B64C"/>'
             '<path d="M5.6 12.6h6.8c.5 2.8 1.4 5 2.8 6.7H2.8c1.4-1.7 2.3-3.9 2.8-6.7Z" fill="#81B64C"/>'
             '<rect x="2.4" y="19.9" width="13.2" height="2" rx="1" fill="#81B64C"/></svg>')
ICON_OPTIONS_GLYPH = svg_wrap(
    "0 0 24 24",
    '<path d="M3 6.5h13M20.5 6.5H21M3 12h4M11.5 12H21M3 17.5h11M18.5 17.5H21" stroke="currentColor" '
    'stroke-width="2.1" stroke-linecap="round" fill="none"/>'
    '<circle cx="18" cy="6.5" r="2.6" fill="#22211F" stroke="currentColor" stroke-width="2"/>'
    '<circle cx="9" cy="12" r="2.6" fill="#22211F" stroke="currentColor" stroke-width="2"/>'
    '<circle cx="16" cy="17.5" r="2.6" fill="#22211F" stroke="currentColor" stroke-width="2"/>', 24)
ICON_PLAY = svg_wrap("0 0 24 24", '<path d="M7.5 4.8v14.4L19 12Z" fill="#FFFFFF"/>', 24)
ICON_MINUS_CIRCLE = svg_wrap(
    "0 0 24 24",
    '<circle cx="12" cy="12" r="8.6" stroke="currentColor" stroke-width="2.1" fill="none"/>'
    '<path d="M7.8 12h8.4" stroke="currentColor" stroke-width="2.3" stroke-linecap="round"/>', 18)


def wordmark_html() -> str:
    return (f'<span class="wordmark">{ICON_PAWN}'
            f'<span>Chess Review Studio</span></span>')


def header(back_enabled: bool = True, summary: bool = False) -> str:
    """App header: back arrow, centred wordmark, gear (summary adds flip)."""
    cls = "hdr sum" if summary else "hdr"
    dis = "" if back_enabled else " dis"
    right = (f'<span class="hchip flip">{ICON_FLIP}</span>' if summary else "")
    return (f'<div class="{cls}">'
            f'<span class="hchip back{dis}">{ICON_BACK}</span>'
            + wordmark_html() +
            '<span style="flex:1"></span>'
            + right +
            f'<span class="hchip gear">{ICON_GEAR}</span>'
            f'</div>')



# --- bottom navigation icons (Chess.com-style filled glyphs) ---
ICON_NAV_HOME = svg_wrap("0 0 24 24",
    '<path fill="currentColor" d="M12 3l9 8h-2v9h-5v-6h-4v6H5v-9H3z"/>', 24)
ICON_NAV_REVIEW = svg_wrap("0 0 24 24",
    '<path fill="currentColor" d="M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"/>', 24)
ICON_NAV_SUMMARY = svg_wrap("0 0 24 24",
    '<path fill="currentColor" d="M3 5h18v3.2H3zM3 10.4h18v3.2H3zM3 15.8h12v3.2H3z"/>', 24)


def empty_header() -> str:
    """Landing header: knight medallion, centred wordmark, gear."""
    return ('<div class="hdr">'
            '<span class="hmed">\u265e</span>'
            + wordmark_html() +
            '<span style="flex:1"></span>'
            f'<span class="hchip gear">{ICON_GEAR}</span>'
            '</div>')


# ---------------------------------------------------------------- board
# Board layer composited with PIL from the app's own piece PNGs
# (android/app/src/main/res/drawable-nodpi) on the Green board, from
# White's perspective (sample/pasted/file games open from White; a
# Chess.com pick opens from the searched username's side): last-move
# highlight on d2->d4, coordinates and the Book badge - mirroring
# Board() in ChessReviewApp.kt (position after 1.d4 d5).
_REPO = BASE.parent.parent
_PIECE_PNG = _REPO / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
_FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/TTF/DejaVuSans-Bold.ttf",
]


def _pil_font(px: int):
    from PIL import ImageFont

    for path in _FONT_CANDIDATES:
        try:
            return ImageFont.truetype(path, px)
        except Exception:
            continue
    return ImageFont.load_default()


def _board_uri() -> str:
    import base64
    import io
    import math

    from PIL import Image, ImageDraw

    fen = "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR"
    light, dark = (238, 238, 210), (118, 150, 85)
    S, sq = 824, 103
    img = Image.new("RGB", (S, S), dark)
    d = ImageDraw.Draw(img)

    def blend(base, over, a):
        return tuple(int(base[i] * (1 - a) + over[i] * a) for i in range(3))

    # squares (White perspective: display col c -> file c,
    # display row r -> rank 7-r, with rank 0 = rank 1);
    # last-move squares take the solid lime highlight (#BBCB46)
    for r in range(8):
        for c in range(8):
            file, rank = c, 7 - r
            base = light if (file + rank) % 2 == 1 else dark
            if "abcdefgh"[file] + str(rank + 1) in ("d2", "d4"):
                base = (187, 203, 70)
            d.rectangle([c * sq, r * sq, (c + 1) * sq - 1, (r + 1) * sq - 1], fill=base)

    # pieces
    pos = {}
    for ri, row in enumerate(fen.split(" ")[0].split("/")):
        rank, file = 7 - ri, 0
        for ch in row:
            if ch.isdigit():
                file += int(ch)
            else:
                pos[(file, rank)] = ch
                file += 1
    for (file, rank), ch in pos.items():
        c, r = file, 7 - rank
        name = ("w" if ch.isupper() else "b") + ch.upper().lower()
        p = Image.open(_PIECE_PNG / f"piece_{name}.png").convert("RGBA")
        size = int(sq * 0.91)
        p = p.resize((size, size), Image.LANCZOS)
        img.paste(p, (c * sq + (sq - size) // 2, r * sq + (sq - size) // 2), p)

    def center(file, rank):
        return ((file + 0.5) * sq, (7 - rank + 0.5) * sq)


    # coordinates (0.18 * square, opposite colour, bold)
    font = _pil_font(int(sq * 0.18))
    for r in range(8):  # rank labels, left column (ranks 8 down to 1)
        rank = 7 - r
        col = dark if rank % 2 == 1 else light
        d.text((6, r * sq + 4), str(rank + 1), font=font, fill=col)
    for c in range(8):  # file labels, bottom row (rank 1)
        file = c
        col = dark if (file + 0) % 2 == 1 else light
        txt = "abcdefgh"[file]
        tw = d.textlength(txt, font=font)
        d.text(((c + 1) * sq - 6 - tw, S - 4 - int(sq * 0.18)), txt, font=font, fill=col)

    # Book badge on d4: tan disc + white open-book glyph, corner offset
    bc, br, bd = 3, 4, int(sq * 0.56)
    bx, by = (bc + 1) * sq - bd + int(sq * 0.23), br * sq - int(sq * 0.23)
    d.ellipse([bx, by, bx + bd, by + bd], fill=(213, 164, 125))
    cx, cy = bx + bd / 2, by + bd / 2
    bw, bh = bd * 0.55, bd * 0.44
    d.polygon([(cx, cy - bh * 0.34), (cx - bw / 2, cy - bh * 0.50),
               (cx - bw / 2, cy + bh * 0.42), (cx, cy + bh * 0.28)], fill=(255, 255, 255))
    d.polygon([(cx, cy - bh * 0.34), (cx + bw / 2, cy - bh * 0.50),
               (cx + bw / 2, cy + bh * 0.42), (cx, cy + bh * 0.28)], fill=(255, 255, 255))
    d.line([(cx, cy - bh * 0.36), (cx, cy + bh * 0.24)], fill=(213, 164, 125), width=4)

    buf = io.BytesIO()
    img.save(buf, "PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()


BOARD_URI = _board_uri()

# ------------------------------------------------------- sample game data
# Opera Game (Paul Morphy vs Duke Karl / Count Isouard, Paris 1858) -
# the app's built-in sample game, shown after a full scan at ply 12
# (…Nf6, labelled Mistake). Labels/colours mirror labelColor() +
# shortLabel() (full label word) in the app.
LABEL_COLORS = {
    "Brilliant": "#26C2A3", "Great": "#749BBF", "Best": "#79B64C",
    "Excellent": "#81B64C", "Good": "#95B776", "Book": "#D5A47D",
    "Inaccuracy": "#F7C631", "Mistake": "#FFA459", "Miss": "#FF7769",
    "Blunder": "#FA412D",
}
LABEL_SYMBOLS = {
    "Brilliant": "!!", "Great": "!", "Best": "★", "Excellent": "!",
    "Good": "✓", "Book": "📖", "Inaccuracy": "?!", "Mistake": "?",
    "Miss": "✕", "Blunder": "??",
}
# ply (1-based) -> (san, label)
MOVE_LABELS = {
    1: ("e4", "Book"), 2: ("e5", "Book"), 3: ("Nf3", "Book"), 4: ("d6", "Book"),
    5: ("d4", "Best"), 6: ("Bg4", "Inaccuracy"), 7: ("dxe5", "Good"), 8: ("Bxf3", "Inaccuracy"),
    9: ("Qxf3", "Best"), 10: ("dxe5", "Book"), 11: ("Bc4", "Good"), 12: ("Nf6", "Mistake"),
    13: ("Qb3", "Great"), 14: ("Qe7", "Excellent"), 15: ("Nc3", "Excellent"), 16: ("c6", "Book"),
    17: ("Bg5", "Great"), 18: ("b5", "Inaccuracy"), 19: ("Nxb5", "Great"), 20: ("cxb5", "Inaccuracy"),
    21: ("Bxb5+", "Great"), 22: ("Nbd7", "Best"), 23: ("O-O-O", "Great"), 24: ("Rd8", "Best"),
    25: ("Rxd7", "Brilliant"), 26: ("Rxd7", "Excellent"), 27: ("Rd1", "Great"), 28: ("Qe6", "Excellent"),
    29: ("Bxd7+", "Best"), 30: ("Nxd7", "Excellent"), 31: ("Qb8+", "Brilliant"), 32: ("Nxb8", "Best"),
    33: ("Rd8#", "Brilliant"),
}
CURRENT_PLY = 12
SUMMARY_TEXT = ("Brilliant 3 • Great 6 • Best 6 • Excellent 5 • Good 2 • Book 6 • Inaccuracy 4 • Mistake 1 • Miss 0 • Blunder 0\n"
                "White avg loss 6 cp • Black avg loss 112 cp")


FIGURINE_W = {"K": "\u2654", "Q": "\u2655", "R": "\u2656", "B": "\u2657", "N": "\u2658", "P": "\u2659"}
FIGURINE_B = {"K": "\u265a", "Q": "\u265b", "R": "\u265c", "B": "\u265d", "N": "\u265e", "P": "\u265f"}


def figurine(san: str, is_white: bool) -> str:
    if san.startswith("O-O") or not san:
        return san
    table = FIGURINE_W if is_white else FIGURINE_B
    first = san[0]
    if first in "NBRQK":
        return table[first] + san[1:]
    return san


def caption_html() -> str:
    return ('<div class="caption"><span class="cnum">1.</span> '
            '<span class="csan">d4</span> '
            '<span class="clab" style="color:#D5A47D">Book Move</span></div>')


def coach_html() -> str:
    return (
        '<div class="coachwrap" style="margin-top:3px">'
        + caption_html() +
        '<div class="coachrow">'
        f'<div class="coachava"><img src="coach.png" alt=""></div>'
        '<div class="coachstack">'
        '<div class="bubble"><span class="btext">d4 is a book move.</span></div>'
        '<div class="bubble"><svg class="btail" viewBox="0 0 24 24"><path d="M24 0C16 1 8 7 0 14.5 0.5 16.5 4 20 24 24Z" fill="#FFFFFF"/></svg>'
        '<span class="btext">This is the second-most popular starting move.</span>'
        '</div></div></div></div>')


# Illustrative d4 line for the ticker (the strip/board preview position
# is after 1.d4 d5); numbers on White plies, figurines for pieces.
TICKER_MOVES = [("d4", True), ("d5", False), ("c4", True), ("e6", False),
                ("Nf3", True), ("Nf6", False), ("e3", True), ("Be7", False),
                ("Bd3", True), ("O-O", False), ("O-O", True), ("dxc4", False),
                ("Bxc4", True), ("b6", False), ("Nc3", True)]


def ticker_html() -> str:
    items = []
    number = 1
    for i, (san, is_white) in enumerate(TICKER_MOVES):
        ply = i + 1
        num = f'<span class="tk-num">{number}.</span>' if is_white else ""
        cur = ' cur' if ply == 1 else ""
        items.append(f'<span class="tk-item">{num}<span class="tk-san{cur}">{figurine(san, is_white)}</span></span>')
        if not is_white:
            number += 1
    return f'<div class="ticker"><div class="ticker-in">{"".join(items)}</div></div>'


def evalbar_html() -> str:
    # +0.21 -> sigmoid share mapped 0.04..0.96 (evalWhiteShare in the app)
    return ('<div class="evalbar-h"><span class="ew" style="width:52.8%"></span>'
            '<span class="et">+0.21</span></div>')


def slot_html(scanning: bool) -> str:
    if scanning:
        return (
            '<div class="slot"><div class="strip">'
            '<div class="strip-row">'
            '<span class="strip-label">Move 1/33 • White to move • Scanning 1/34</span>'
            '<span class="stopbtn">Stop</span></div>'
            '<div class="strip-bar"><i style="width:35%"></i></div>'
            '</div></div>')
    return "" 


def chips_html() -> str:
    return ('<div class="gamechips" style="margin-top:6px;padding-bottom:0">'
            '<span class="gchip sel">Game 1: Paul Morphy vs Duke Karl / Count Isouard • Opera Game</span>'
            '<span class="gchip">Game 2: Paul Morphy vs Adolf Anderssen • London 1858</span>'
            '</div>')


def board_html(scanning: bool = False) -> str:
    return (f'<div class="boardwrap">'
            f'<img class="boardimg" src="{BOARD_URI}" alt="">'
            + slot_html(scanning) + '</div>')


def movestrip_html() -> str:
    items = [
        ("1.", "d4", False, True, 1),
        ("", "d5", False, False, 1),
        ("2.", "c4", True, False, 0.2),
    ]
    out = []
    for num, san, book, sel, alpha in items:
        num_html = f'<span class="ms-num">{num}</span>' if num else ""
        book_html = f'<span class="ms-book">{ICON_BOOK}</span>' if book else ""
        cls = "ms-chip sel" if sel else "ms-chip"
        san_cls = "ms-san sel" if sel else "ms-san"
        astyle = "" if alpha >= 1 else f' style="opacity:{alpha}"'
        out.append(
            f'<span class="ms-item">{num_html}{book_html}<span class="{cls}">'
            f'<span class="{san_cls}"{astyle}>{san}</span></span></span>')
    return ('<div class="movestrip" style="margin-top:6px">'
            '<span class="ms-arrow"><svg viewBox="0 0 24 24" width="25" height="25" style="transform:translateX(-8px)" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 3.5L6.5 12l8 8.5"/></svg></span>'
            f'<div class="ms-list">{"".join(out)}</div>'
            '<span class="ms-arrow"><svg viewBox="0 0 24 24" width="25" height="25" style="transform:translateX(8px)" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.5 3.5L17.5 12l-8 8.5"/></svg></span></div>')

def move_cell(san: str, label: str) -> str:
    color = LABEL_COLORS[label]
    return (f'<span class="mcell">'
            f'<span class="mdot" style="background:{color}"></span>'
            f'<span class="mtext">{san} • {label}</span></span>')


def movelist_html() -> str:
    # List auto-scrolled to the current move (rows 7-10 visible).
    rows = []
    for number in (7, 8, 9, 10):
        w_san, w_lab = MOVE_LABELS[2 * number - 1]
        b_san, b_lab = MOVE_LABELS[2 * number]
        rows.append(
            f'<div class="mrow"><span class="mnum2">{number}.</span>'
            f'{move_cell(w_san, w_lab)}{move_cell(b_san, b_lab)}</div>')
    return f'<div class="mlist">{"".join(rows)}</div>'


def settings_dialog_html(lower: bool = False) -> str:
    shift = 'transform:translateY(-300px)' if lower else ''
    return (
        f'<div class="dialog" style="top:16px;{shift}">'
        '<div class="dlg-title">Settings</div>'
        '<div class="switchrow" style="margin-top:0"><span>Flip board</span>'
        '<span class="btn outline" style="height:40px;padding:0 18px">Flip</span></div>'
        '<div class="card"><div class="st-status">Stockfish sf_18 ready</div>'
        '<div class="st-line">34/34 positions scanned \u00b7 Balanced</div></div>'
        '<div class="eng-title" style="margin-top:2px">Scan preset</div>'
        '<div class="presetrow"><span class="preset">Quick</span>'
        '<span class="preset sel">Balanced</span><span class="preset">Deep</span></div>'
        '<div class="switchrow"><span>Auto-analyze position</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="eng-title">Board</div>'
        '<div class="switchrow" style="margin-top:2px"><span>Move sounds</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="switchrow"><span>Best-move arrow</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="switchrow"><span>Piece animation</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="engbtnrow">'
        '<span class="btn primary" style="flex:1.25;height:48px">Analyze game</span>'
        '<span class="btn outline" style="flex:1;height:48px">This position</span>'
        '<span class="btn outline dis" style="flex:.85;height:48px">Stop</span></div>'
        '<div class="card"><div class="card-title">Stockfish</div>'
        '<div class="panel-eval">+0.31</div>'
        '<div class="panel-line">Best: Qb3</div>'
        '<div class="panel-line">Qb3 Qe7 Nc3 c6</div>'
        '<div class="panel-meta">depth 16 \u00b7 nodes 412207 \u00b7 388120 nps</div></div>'
        '<div class="tip" style="margin-top:0">Tip: while a scan runs, the board, evaluation, best '
        'move, move counter, navigation and Stop stay pinned above.</div>'
        '<div class="credit" style="margin-top:0">Built by Laiser with love \u00a9 2026</div>'
        '<div class="dlg-row"><span class="dlg-btn">Close</span></div></div>')


def moves_dialog_html() -> str:
    return ('<div class="dialog" style="top:280px">'
            '<div class="dlg-title">Moves</div>'
            f'<div style="height:196px;overflow:hidden">{movelist_html()}</div>'
            '<div class="dlg-row"><span class="dlg-btn">Close</span></div></div>')


def engine_tab_html() -> str:
    return (
        '<div class="engbtnrow">'
        '<span class="btn primary" style="flex:1.25">Analyze game</span>'
        '<span class="btn outline" style="flex:1">This position</span>'
        '<span class="btn outline dis" style="flex:.85">Stop</span></div>'
        '<div class="card mt12"><div class="card-title">Stockfish</div>'
        '<div class="panel-eval">+0.31</div>'
        '<div class="panel-line">Best: Qb3</div>'
        '<div class="panel-line">Qb3 Qe7 Nc3 c6</div>'
        '<div class="panel-meta">depth 16 • nodes 412207 • 388120 nps</div></div>'
        '<div class="tip">Tip: while a scan runs, the board, evaluation, best move, '
        'move counter, navigation and Stop stay pinned above. The Moves tab follows '
        'the scan automatically.</div>')


def engine_tab_top_html() -> str:
    return (
        '<div class="card"><div class="st-status">Stockfish sf_18 ready</div>'
        '<div class="st-line">34/34 positions scanned · Balanced</div></div>'
        '<div class="eng-title">Scan preset</div>'
        '<div class="presetrow"><span class="preset">Quick</span>'
        '<span class="preset sel">Balanced</span><span class="preset">Deep</span></div>'
        '<div class="switchrow"><span>Auto-analyze position</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="eng-title">Board</div>'
        '<div class="switchrow"><span>Move sounds</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="switchrow"><span>Best-move arrow</span>'
        '<span class="switch"><span class="knob"></span></span></div>'
        '<div class="switchrow"><span>Piece animation</span>'
        '<span class="switch"><span class="knob"></span></span></div>')


def game_tab_html() -> str:
    summary = SUMMARY_TEXT.replace("\n", "<br>")
    return (
        '<div class="gametop"><span class="btn primary" style="flex:1">Review summary</span>'
        '<span class="btn outline">Import \u25be</span></div>'
        '<div class="card mt12"><div class="card-title">Review summary</div>'
        f'<div class="card-line">{summary}</div></div>'
        '<div class="card mt12"><div class="card-title">Game</div>'
        '<div class="card-line">Paul Morphy vs Duke Karl / Count Isouard • Opera Game</div>'
        '<div class="card-line">Result 1-0 • 33 moves</div>'
        '<div class="card-line">Move 12/33</div></div>'
        '<div class="copybtn mt12">Copy PGN</div>'
        '<div class="tip">Native Kotlin app · Stockfish sf_18 runs on-device. '
        'Move labels appear in the Moves tab after a scan.</div>')


def bottom_chrome_html() -> str:
    def item(icon, label, sel=False):
        cls = "btab sel" if sel else "btab"
        return f'<span class="{cls}">{icon}<span class="tl">{label}</span></span>'

    return (
        '<div class="nextrow"><div class="nextbtn">Next</div></div>'
        '<div class="tabrow">'
        f'{item(ICON_OPTIONS_GLYPH, "Options")}'
        f'{item(ICON_LISTTAB, "Moves")}'
        f'{item(ICON_BULB, "Explain", sel=True)}'
        f'{item(ICON_SEARCHSTAR, "Best")}'
        '</div>')

def review_screen(tab="moves", scanning=False, chips=False, dialog="", lower=False) -> str:
    parts = [statusbar(), header(back_enabled=not scanning)]
    if chips:
        parts.append(chips_html())
    parts.append(ticker_html())
    parts.append(evalbar_html())
    parts.append(coach_html())
    parts.append(board_html(scanning=scanning))
    parts.append('<div style="flex:1;min-height:14px"></div>')
    parts.append(movestrip_html())
    parts.append(bottom_chrome_html())
    if tab == "moves" and not scanning and not dialog:
        parts.append('<div class="homeind"></div>')
    if tab == "engine":
        parts.append('<div class="scrim"></div>' + settings_dialog_html(lower=lower))
    elif tab == "game":
        parts.append('<div class="scrim"></div>' + moves_dialog_html())
    if dialog:
        parts.append('<div class="scrim"></div>' + dialog)
    return '<div class="screen">' + "".join(parts) + "</div>"


def _board_plus_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><rect x="4" y="8" width="16" height="16" fill="#769655"/>'
            '<rect x="20" y="8" width="16" height="16" fill="#EEEED2"/>'
            '<rect x="4" y="24" width="16" height="16" fill="#EEEED2"/>'
            '<rect x="20" y="24" width="16" height="16" fill="#769655"/>'
            '<circle cx="37" cy="37" r="9.5" fill="#81B64C"/>'
            '<path d="M37 32v10M32 37h10" stroke="#FFFFFF" stroke-width="2.8" stroke-linecap="round"/></svg>')


def _doc_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><path d="M14 4h15l10 10v30H14Z" fill="#D5A47D"/>'
            '<path d="M29 4v10h10" fill="#B98A5F"/>'
            '<path d="M19.5 22h14M19.5 28h14M19.5 34h9" stroke="#5B4632" stroke-width="2.6" stroke-linecap="round"/></svg>')


def _folder_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><path d="M6 15a3 3 0 0 1 3-3h10l5 6h15a3 3 0 0 1 3 3v16a3 3 0 0 1-3 3H9a3 3 0 0 1-3-3Z" fill="#749BBF"/></svg>')


def _bolt_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><path d="M27 3L10 28h11l-3 17L37 20H26Z" fill="#F7C631"/></svg>')


def _stopwatch_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><rect x="19.5" y="3" width="9" height="5.5" rx="2.2" fill="#B9B9B9"/>'
            '<path d="M24 8.5V13" stroke="#B9B9B9" stroke-width="3.4" stroke-linecap="round"/>'
            '<circle cx="24" cy="28" r="15" fill="none" stroke="#81B64C" stroke-width="4.2"/>'
            '<path d="M24 19v9l7 4" stroke="#F1F1F1" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/></svg>')


def _rocket_icon() -> str:
    return ('<svg viewBox="0 0 48 48"><path d="M24 3c6.5 5.5 10 13 10 21l-10 7-10-7c0-8 3.5-15.5 10-21Z" fill="#B9B9B9"/>'
            '<circle cx="24" cy="16" r="4.4" fill="#22211F"/>'
            '<path d="M14.5 25L8 37l8.5-3.5ZM33.5 25L40 37l-8.5-3.5Z" fill="#8E959B"/>'
            '<path d="M20.5 30.5h7L24 42Z" fill="#E8B93B"/></svg>')


def empty_body_html() -> str:
    def feat(icon, title, sub):
        return (f'<div class="featcard">{icon}'
                f'<span class="ft">{title}</span><span class="fs">{sub}</span></div>')

    knight = f'<span class="fi">{PIECE_MAP["wN"]}</span>'
    feats = "".join([
        feat(_board_plus_icon(), "Import Chess.com", "Fetch recent games"),
        feat(_doc_icon(), "Paste PGN", "Paste any PGN text"),
        feat(_folder_icon(), "Open file", "From your device"),
        feat(knight, "Sample game", "Opera Game, 1858"),
    ])
    def preset(icon, title, sub, sel=False):
        cls = "presetcard sel" if sel else "presetcard"
        return (f'<div class="{cls}">{icon}'
                f'<span class="pt">{title}</span><span class="ps">{sub}</span></div>')

    def toggle(label):
        return (f'<div class="switchrow"><span>{label}</span>'
                f'<span class="switch"><span class="knob"></span></span></div>')

    return (
        '<div class="landscroll">'
        f'<div class="featrow">{feats}</div>'
        '<div class="sechead">Sample game</div>'
        '<div class="samplecard">'
        f'<div class="samplethumb"><span class="fi">{PIECE_MAP["wN"]}</span></div>'
        '<div class="samplemid"><span class="st1">Opera Game</span>'
        '<span class="st2">Morphy vs Duke Karl \u00b7 Paris 1858</span></div>'
        f'<div class="samplebtn">{ICON_PLAY}</div>'
        '</div>'
        '<div class="sechead">Review options</div>'
        '<div class="presetrow2">'
        + preset(_bolt_icon(), "Quick", "depth 12")
        + preset(_stopwatch_icon(), "Balanced", "depth 16", sel=True)
        + preset(_rocket_icon(), "Deep", "depth 20")
        + '</div>'
        '<div class="togglecard">'
        + toggle("Auto-analyze on import")
        + toggle("Move sounds")
        + toggle("Best-move arrow")
        + toggle("Piece animation")
        + '</div>'
        '<div class="playcta">Import a game</div>'
        '<div class="credit">Built by Laiser with love \u00a9 2026</div>'
        '</div>')



def bottomnav_html(active: str) -> str:
    """Chess.com-style bottom navigation: blended bar, icon + label.
    3 top-level destinations: Home, Review, Summary."""
    tabs = [
        ("home", "Home", ICON_NAV_HOME),
        ("review", "Review", ICON_NAV_REVIEW),
        ("summary", "Summary", ICON_NAV_SUMMARY),
    ]
    cells = []
    for key, label, icon in tabs:
        cls = "bntab active" if key == active else "bntab"
        cells.append(
            f'<div class="{cls}"><span class="bnicon">{icon}</span>'
            f'<span class="bnlabel">{label}</span></div>')
    return '<div class="bottomnav">' + "".join(cells) + '</div>'


def empty_screen(menu_open=False, dialog="") -> str:
    parts = [statusbar(), empty_header(), empty_body_html(), bottomnav_html("home")]
    if dialog:
        parts.append('<div class="scrim"></div>' + dialog)
    return '<div class="screen">' + "".join(parts) + "</div>"


def paste_dialog_html() -> str:
    return (
        '<div class="dialog" style="top:318px">'
        '<div class="dlg-title">Paste PGN</div>'
        '<div class="dlg-text">Paste a PGN from Chess.com, Lichess, or a file.</div>'
        '<div class="field" style="min-height:168px">'
        '<div class="fval" style="line-height:22px">1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 '
        '5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6</div></div>'
        '<div class="dlg-row"><span class="dlg-btn">Cancel</span>'
        '<span class="dlg-btn pri">Load game</span></div></div>')


def chesscom_user_dialog_html() -> str:
    return (
        '<div class="dialog" style="top:340px">'
        '<div class="dlg-title">Import from Chess.com</div>'
        '<div class="dlg-text">Enter a Chess.com username to load their most recent games.</div>'
        '<div class="field"><div class="fval">magnuscarlsen</div></div>'
        '<div class="dlg-row"><span class="dlg-btn">Cancel</span>'
        '<span class="dlg-btn pri">Fetch games</span></div></div>')


def chesscom_games_dialog_html() -> str:
    games = [
        ("MagnusCarlsen vs HansNiemann", "2830 vs 2740 • 1-0 • rapid • rated"),
        ("GukeshD vs MagnusCarlsen", "2780 vs 2835 • 1/2-1/2 • blitz • rated"),
        ("MagnusCarlsen vs Firouzja2003", "2830 vs 2800 • 0-1 • bullet • rated"),
        ("Nakamura vs MagnusCarlsen", "2810 vs 2830 • 1/2-1/2 • rapid • casual"),
    ]
    items = '<div class="gdivider"></div>'.join(
        f'<div class="gameitem"><div class="gt">{t}</div><div class="gs">{s}</div></div>'
        for t, s in games)
    return (
        '<div class="dialog" style="top:322px">'
        '<div class="dlg-title">Games by magnuscarlsen</div>'
        f'<div style="max-height:240px;overflow:hidden">{items}</div>'
        '<div class="dlg-row"><span class="dlg-btn">Close</span></div></div>')


def eval_graph_svg() -> str:
    cps = [10, 25, 40, -15, 35, 55, 80, 30, 110, 150, 120, 70, 130, 95, 160, 190,
           230, 210, 280, 330, 290, 360, 410, 380, 440, 460, 420, 470, 490, 500, 495, 500, 500]
    pts = []
    for i, cp in enumerate(cps):
        x = i / (len(cps) - 1) * 388
        y = 36.5 - max(-600, min(600, cp)) / 600 * 33
        pts.append(f"{x:.1f},{y:.1f}")
    last = pts[-1].split(",")
    return (
        '<svg width="388" height="73" viewBox="0 0 388 73">'
        '<line x1="0" y1="36.5" x2="388" y2="36.5" stroke="#D8D3C8" stroke-width="1.5"/>'
        f'<polyline points="{" ".join(pts)}" fill="none" stroke="#312E2B" stroke-width="3" '
        'stroke-linejoin="round" stroke-linecap="round"/>'
        f'<circle cx="{last[0]}" cy="{last[1]}" r="4" fill="#FFFFFF"/>'
        f'<circle cx="{last[0]}" cy="{last[1]}" r="2.2" fill="#312E2B"/></svg>')


CLASS_COUNTS = [
    ("Brilliant", "3", "!!", "0"),
    ("Great", "6", "!", "0"),
    ("Best", "3", "★", "3"),
    ("Excellent", "1", "!", "4"),
    ("Good", "2", "✓", "0"),
    ("Book", "2", "📖", "4"),
    ("Inaccuracy", "0", "?!", "4"),
    ("Mistake", "0", "?", "1"),
    ("Miss", "0", "✕", "0"),
    ("Blunder", "0", "??", "0"),
]


def class_rows_html(collapsed: bool = False) -> str:
    rows = CLASS_COUNTS
    if collapsed:
        keep = ("Brilliant", "Great", "Book", "Mistake", "Miss", "Blunder")
        rows = [r for r in CLASS_COUNTS if r[0] in keep]
    out = []
    for label, w, sym, b in rows:
        color = LABEL_COLORS[label]
        out.append(
            f'<div class="classrow"><span class="classlabel">{label}</span>'
            f'<span class="count" style="color:{color}">{w}</span>'
            f'<span class="discslot"><span class="classicon" style="background:{color}">{sym}</span></span>'
            f'<span class="count" style="color:{color}">{b}</span></div>')
    return "".join(out)


def summary_inner_html(avg_expanded: bool, stats_open: bool) -> str:
    adv = [
        ("Opening", ICON_THUMB, "Book moves — White 2 • Black 4 • Book until 8… c6"),
        ("Tactics", ICON_CHECK, "6… Nf6 • Mistake (121 cp lost)"),
        ("Strategy", ICON_CHECK, "Avg cp loss — White 6 • Black 112"),
    ]
    adv_html = []
    for label, icon, detail in adv:
        adv_html.append(
            f'<div class="advrow sumrow"><span class="classlabel sumlab">{label}</span><span style="width:23px;flex:none"></span>'
            f'<span class="discslot"><span class="advicon">{icon}</span></span>'
            f'<span class="lockicon" style="width:92px;flex:none">{ICON_LOCK}</span></div>')
        if stats_open:
            adv_html.append(f'<div class="advdetail">{detail}</div>')
    chev_rot = ' class="rot"' if avg_expanded else ""
    stats_chev_rot = ' class="rot"' if stats_open else ""
    avg_html = ""
    if avg_expanded:
        avg_html = (
            '<div class="sumrow" style="height:36px">'
            '<span class="classlabel sumlab" style="font-size:15px;font-weight:700">Avg cp loss</span>'
            '<span class="count" style="font-size:16px;color:#F1F1F1">6</span><span style="width:46px;flex:none"></span><span class="count" style="font-size:16px;color:#F1F1F1">112</span></div>')
    key_cards = [
        ("6… Nf6 • Mistake", "121 cp lost", "?", "#FFA459"),
        ("3… Bg4 • Inaccuracy", "58 cp lost", "?!", "#F7C631"),
        ("9… b5 • Inaccuracy", "102 cp lost", "?!", "#F7C631"),
    ]
    keys_html = "".join(
        f'<div class="keycard"><span class="keybadge" style="background:{c}">{s}</span>'
        f'<span class="keymid"><div class="keyt">{t}</div>'
        f'<div class="keys">{sub}</div></span>'
        f'<span class="keychev">›</span></div>'
        for t, sub, s, c in key_cards)
    return (
        # coach row (summary variant: 90x99 avatar, plain bold sentence)
        '<div class="coachrow" style="margin-top:29px">'
        f'<div class="coachava sum"><img src="coach.png" alt=""></div>'
        '<div class="bubble sum"><span class="stext">There are a few tough moments '
        'to review in this game. Let&#8217;s take a look!</span></div></div>'
        # eval card
        f'<div class="evalcard" style="margin-top:-2px">{eval_graph_svg()}</div>'
        # players
        '<div class="sumrow"><span class="plabel sumlab">Players</span>'
        '<div class="pcol"><span class="pname">Paul Morphy</span><span class="pava w">P</span></div>'
        '<div class="pcol" style="margin-left:46px"><span class="pname">Duke Karl / Count Isouard</span>'
        '<span class="pava b">D</span></div></div>'
        '<div class="sumrow"><span class="plabel sumlab">Accuracy</span>'
        '<span class="accbox w databox">95.5</span><span class="accbox b databox second">81.7</span></div>'
        + '<div class="divider" style="margin-top:2px"></div>'
        + '<div>'
        + class_rows_html(collapsed=not avg_expanded)
        + f'<div class="chevbtn"><span{chev_rot}>⌄</span></div>'
        + avg_html
        + '</div>'
        + '<div class="sumrow"><span class="classlabel sumlab" style="font-size:15px;font-weight:700">Game Rating</span>'
          '<span class="accbox w databox">1455</span><span class="accbox b databox second">1217</span></div>'
        + '<div><div class="advtitle">Advanced Stats</div>'
        + "".join(adv_html)
        + f'<div class="viewstats">{ICON_BARS}<span>View All Stats</span>'
          f'<span{stats_chev_rot}>⌄</span></div></div>'
        + f'<div class="sumactions"><span class="sumact">{ICON_SHARE}Share</span>'
          f'<span class="sumact">{ICON_PLUS}New Game</span></div>'
        + '<div class="keyhead">Key moments</div>'
        + keys_html)


def summary_screen(scroll_px=0, avg_expanded=False, stats_open=False, menu_open=False) -> str:
    inner = summary_inner_html(avg_expanded, stats_open)
    style = f"transform:translateY(-{scroll_px}px)" if scroll_px else ""
    menu = ""
    if menu_open:
        items = "".join(
            f'<div class="menu-item">{label}</div>'
            for label in ("Paste PGN", "Import from Chess.com", "Open file", "Load sample game"))
        menu = f'<div class="menu" style="top:auto;bottom:172px;right:16px">{items}</div>'
    return (
        '<div class="screen">'
        + statusbar() + header(summary=True) + menu
        + f'<div class="sumscroll"><div style="{style};display:flex;flex-direction:column;gap:14px">'
        + inner
        + '</div></div>'
        + '<div class="cta">Start Review</div>'
        + bottomnav_html("summary") + '</div>')




def page(body: str, height: int = 902) -> str:
    return ("<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
            "<style>@font-face{font-family:'Roboto';src:url('fonts/roboto-var.woff2') "
            "format('woff2');font-weight:100 900;}" + CSS.replace("902px", f"{height}px") + "</style>"
            "<script>" + BOARD_JS + "</script></head><body>"
            + body + "</body></html>")


PAGES = [
    ("android-empty", empty_screen()),
    ("android-import-menu", summary_screen(scroll_px=760, avg_expanded=True, menu_open=True)),
    ("android-review", review_screen(tab="moves")),
    ("android-review-scanning", review_screen(tab="moves", scanning=True, chips=True)),
    ("android-engine", review_screen(tab="engine")),
    ("android-engine-setup", review_screen(tab="engine", lower=True)),
    ("android-game", review_screen(tab="game")),
    ("android-summary", summary_screen()),
    ("android-summary-details", summary_screen(scroll_px=640, avg_expanded=True)),
    ("android-summary-stats", summary_screen(scroll_px=720, avg_expanded=True, stats_open=True)),
    ("android-paste-dialog", review_screen(tab="moves", dialog=paste_dialog_html())),
    ("android-chesscom-dialog", empty_screen(dialog=chesscom_user_dialog_html())),
    ("android-chesscom-games", empty_screen(dialog=chesscom_games_dialog_html())),
]


# All screens render on the 412x902 canvas.
PAGE_HEIGHTS = {}


def main() -> None:
    from playwright.sync_api import sync_playwright

    for name, body in PAGES:
        html_path = BASE / f"{name}.html"
        html_path.write_text(page(body, PAGE_HEIGHTS.get(name, H)), encoding="utf-8")
        print(f"wrote {html_path}")

    with sync_playwright() as pw:
        browser = pw.chromium.launch(
            args=["--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu"])
        ctx = browser.new_context(viewport={"width": W, "height": H},
                                  device_scale_factor=2)
        for name, _ in PAGES:
            pg = ctx.new_page()
            pg.set_viewport_size({"width": W, "height": PAGE_HEIGHTS.get(name, H)})
            pg.goto((BASE / f"{name}.html").as_uri())
            pg.wait_for_timeout(700)
            out = BASE / f"{name}.png"
            pg.screenshot(path=str(out))
            print(f"shot {out}")
            pg.close()
        browser.close()


if __name__ == "__main__":
    main()
