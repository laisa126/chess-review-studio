#!/usr/bin/env python3
"""Generate GitHub preview screenshots from faithful HTML renders of the
Android (Kotlin/Compose) UI. Requires Python Playwright + Chromium:
    pip install playwright && python3 -m playwright install chromium
    python3 docs/previews/generate_previews.py
Writes android-review.html/png, android-summary.html/png, android-scan.html/png
next to this script. Colours mirror MainActivity's darkColorScheme and the
Compose board colours; layout/content mirror ChessReviewApp.kt.
"""
import pathlib

BASE = pathlib.Path(__file__).resolve().parent

# --------------------------------------------------------------------------
CSS = """
@font-face { font-family: Roboto; src: url(fonts/roboto-var.woff2); font-weight: 100 900; }
* { box-sizing: border-box; margin: 0; padding: 0; }
body { background: #111613; }
.phone {
  width: 412px; height: 915px; overflow: hidden; display: flex; flex-direction: column;
  background: #111613; color: #F2F3D5;
  font-family: Roboto, "Noto Sans", "DejaVu Sans", sans-serif;
}
.statusbar { height: 30px; padding: 7px 16px 0; display: flex; justify-content: space-between; align-items: flex-start; font-size: 13px; font-weight: 700; }
.status-icons { display: flex; align-items: center; gap: 6px; }
.bars { display: flex; align-items: flex-end; gap: 2px; }
.bars i { display: block; width: 3px; background: #F2F3D5; border-radius: 1px; }
.battery { width: 24px; height: 12px; border: 1.5px solid #F2F3D5; border-radius: 3px; position: relative; padding: 1.5px; }
.battery::after { content: ""; position: absolute; right: -5px; top: 3px; width: 2px; height: 5px; background: #F2F3D5; border-radius: 1px; }
.battery i { display: block; height: 100%; width: 55%; background: #F2F3D5; border-radius: 1px; }
.app { padding: 2px 12px 10px; display: flex; flex-direction: column; gap: 8px; flex: 1; min-height: 0; }
.header { height: 48px; display: flex; align-items: center; }
.header .title { flex: 1; text-align: center; font-size: 16px; font-weight: 700; }
.iconbtn { width: 40px; height: 40px; display: flex; align-items: center; justify-content: center; }
.iconbtn svg { width: 24px; height: 24px; fill: #F2F3D5; }
.iconbtn.disabled svg { fill: #5A665C; }
.card { background: #1B211D; border-radius: 12px; }
.avatar { width: 44px; height: 44px; border-radius: 50%; background: #9CCC65; color: #fff; font-family: "DejaVu Sans"; font-size: 24px; display: flex; align-items: center; justify-content: center; flex: none; }
.bubble { background: #fff; border-radius: 14px; padding: 10px 12px; flex: 1; }
.bubble .row1 { display: flex; align-items: center; gap: 8px; }
.bubble .headline { flex: 1; color: #191919; font-size: 16px; font-weight: 700; line-height: 1.25; }
.bubble .body { color: #3A3A3A; font-size: 15px; line-height: 1.35; margin-top: 4px; }
.badge-sm { width: 26px; height: 26px; border-radius: 50%; color: #fff; font-size: 12px; font-weight: 800; display: flex; align-items: center; justify-content: center; flex: none; }
.evalchip { background: #F0F0F0; color: #191919; border-radius: 6px; padding: 3px 8px; font-size: 13px; font-weight: 700; flex: none; }
.strip { padding: 6px 12px; display: flex; flex-direction: column; gap: 4px; }
.strip .row { display: flex; align-items: center; gap: 10px; }
.strip .main { flex: 1; font-size: 14px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.strip .meta { font-size: 11px; color: #B9C4B4; white-space: nowrap; }
.stopbtn { border: 1px solid #B9C4B4; color: #F2F3D5; border-radius: 20px; padding: 5px 12px; font-size: 13px; font-weight: 600; }
.progress { height: 4px; border-radius: 2px; background: #333D36; overflow: hidden; }
.progress i { display: block; height: 100%; background: #9CCC65; }
.scantext { font-size: 12px; color: #B9C4B4; }
.boardrow { display: flex; gap: 8px; }
.evalbar { width: 16px; border-radius: 6px; overflow: hidden; display: flex; flex-direction: column; flex: none; }
.evalbar .black { background: #242424; }
.evalbar .white { background: #F7F7F7; }
.board { position: relative; display: grid; grid-template-columns: repeat(8, 1fr); grid-template-rows: repeat(8, 1fr); width: 364px; height: 364px; border-radius: 8px; overflow: hidden; border: 2px solid #263238; flex: none; }
.sq { position: relative; display: flex; align-items: center; justify-content: center; }
.sq.light { background: #EBECD0; } .sq.dark { background: #739552; } .sq.last { background: #FFF59D; }
.piece { font-family: "DejaVu Sans"; font-size: 33px; line-height: 1; }
.piece.white { color: #FFF8E1; text-shadow: 1.5px 1.5px 2px rgba(0,0,0,.85); }
.piece.black { color: #151515; text-shadow: 1.5px 1.5px 2px rgba(255,255,255,.5); }
.coord { position: absolute; font-size: 10px; font-weight: 700; z-index: 2; }
.coord.rank { top: 2px; left: 3px; } .coord.file { bottom: 2px; right: 3px; }
.badge { position: absolute; top: 1px; right: 1px; width: 20px; height: 20px; border-radius: 50%; border: 1.5px solid #fff; color: #fff; font-size: 11px; font-weight: 800; display: flex; align-items: center; justify-content: center; z-index: 3; }
.arrow { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; }
.movestrip { display: flex; align-items: center; }
.arrowbtn { color: #9CCC65; font-size: 20px; width: 44px; text-align: center; flex: none; }
.chips { flex: 1; display: flex; gap: 6px; overflow: hidden; align-items: center; }
.chip { background: #2B332C; color: #F2F3D5; border-radius: 8px; padding: 7px 9px; font-size: 14px; font-weight: 600; display: flex; align-items: center; gap: 4px; white-space: nowrap; }
.chip.selected { background: #9CCC65; color: #10231A; font-weight: 700; }
.chip .sym { font-weight: 800; }
.tabcontent { flex: 1; min-height: 0; overflow: hidden; display: flex; flex-direction: column; gap: 2px; }
.movecell { background: #2B332C; color: #F2F3D5; border-radius: 8px; padding: 8px; font-size: 14px; font-weight: 600; display: flex; align-items: center; gap: 6px; }
.movecell.selected { background: #9CCC65; color: #10231A; font-weight: 700; }
.movecell .dot { width: 8px; height: 8px; border-radius: 50%; flex: none; }
.moverow { display: flex; gap: 6px; align-items: center; }
.moverow .num { width: 30px; font-size: 12px; color: #B9C4B4; flex: none; }
.bottombar { display: flex; align-items: center; gap: 4px; }
.bbtn { display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 4px 0; color: #B9C4B4; width: 56px; flex: none; }
.bbtn.selected { color: #9CCC65; }
.bbtn svg { width: 24px; height: 24px; flex: none; fill: currentColor; }
.bbtn span { font-size: 11px; white-space: nowrap; }
.bbtn.selected span { font-weight: 700; }
.nextbtn { flex: 1; min-width: 92px; height: 48px; background: #9CCC65; color: #10231A; border-radius: 24px; font-size: 16px; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.nextbtn.disabled { background: #2B332C; color: #77816F; }
.btn { border-radius: 24px; height: 44px; display: flex; align-items: center; justify-content: center; font-size: 15px; font-weight: 600; }
.btn.primary { background: #9CCC65; color: #10231A; }
.btn.variant { background: #2B332C; color: #F2F3D5; }
.btn.outline { border: 1px solid #B9C4B4; color: #F2F3D5; }
.btn.disabled { background: #2B332C; color: #77816F; }
.switch { width: 46px; height: 26px; border-radius: 13px; background: #9CCC65; position: relative; flex: none; }
.switch i { position: absolute; top: 3px; right: 3px; width: 20px; height: 20px; border-radius: 50%; background: #10231A; }
.gesturebar { display: flex; justify-content: center; padding: 4px 0 6px; }
.gesturebar i { width: 130px; height: 4px; border-radius: 2px; background: #8A9484; display: block; }
"""

ICON_BACK = '<svg viewBox="0 0 24 24"><path d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"/></svg>'
ICON_REFRESH = '<svg viewBox="0 0 24 24"><path d="M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/></svg>'
ICON_SETTINGS = '<svg viewBox="0 0 24 24"><path d="M19.14 12.94c.04-.3.06-.61.06-.94s-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.07.63-.07.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32a.49.49 0 0 0-.12-.61l-2.03-1.58zM12 15.6a3.6 3.6 0 1 1 0-7.2 3.6 3.6 0 0 1 0 7.2z"/></svg>'
ICON_LIST = '<svg width="24" height="24" viewBox="0 0 24 24"><path d="M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z"/></svg>'
ICON_INFO = '<svg width="24" height="24" viewBox="0 0 24 24"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"/></svg>'
ICON_SEARCH = '<svg width="24" height="24" viewBox="0 0 24 24"><path d="M15.5 14h-.79l-.28-.27a6.5 6.5 0 1 0-.7.7l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0A4.5 4.5 0 1 1 14 9.5 4.5 4.5 0 0 1 9.5 14z"/></svg>'
ICON_STAR = '<svg width="24" height="24" viewBox="0 0 24 24"><path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg>'

STATUSBAR = """
<div class="phone">
  <div class="statusbar">
    <div>15:06</div>
    <div class="status-icons">
      <span class="bars"><i style="height:4px"></i><i style="height:6px"></i><i style="height:8px"></i><i style="height:10px"></i></span>
      <span style="font-size:11px">4.5G</span>
      <span class="battery"><i></i></span>
    </div>
  </div>
"""

HEADER = f"""
    <div class="header">
      <div class="iconbtn">{ICON_BACK}</div>
      <div class="title">Game Review</div>
      <div class="iconbtn">{ICON_REFRESH}</div>
      <div class="iconbtn">{ICON_SETTINGS}</div>
    </div>
"""

BOARD_JS = """
<script>
function buildBoard(elId, fen, lastFrom, lastTo, badgeSymbol, badgeColor, arrowFrom, arrowTo) {
  const el = document.getElementById(elId);
  const rows = fen.split(' ')[0].split('/');
  const glyph = {K:'\u265A',Q:'\u265B',R:'\u265C',B:'\u265D',N:'\u265E',P:'\u265F'};
  rows.forEach((row, r) => {
    const cells = [];
    for (const ch of row) {
      if (/\d/.test(ch)) { for (let i = 0; i < +ch; i++) cells.push(null); }
      else cells.push(ch);
    }
    cells.forEach((ch, file) => {
      const isLight = (file + r) % 2 === 1;
      const sq = 'abcdefgh'[file] + (8 - r);
      const d = document.createElement('div');
      d.className = 'sq ' + (isLight ? 'light' : 'dark');
      if (sq === lastFrom || sq === lastTo) d.classList.add('last');
      if (file === 0) {
        const c = document.createElement('span'); c.className = 'coord rank';
        c.textContent = 8 - r; c.style.color = isLight ? '#739552' : '#EBECD0'; d.appendChild(c);
      }
      if (r === 7) {
        const c = document.createElement('span'); c.className = 'coord file';
        c.textContent = 'abcdefgh'[file]; c.style.color = isLight ? '#739552' : '#EBECD0'; d.appendChild(c);
      }
      if (ch !== null) {
        const s = document.createElement('span');
        s.className = 'piece ' + (ch === ch.toUpperCase() ? 'white' : 'black');
        s.textContent = glyph[ch.toUpperCase()]; d.appendChild(s);
      }
      if (badgeSymbol && sq === lastTo) {
        const b = document.createElement('div'); b.className = 'badge';
        b.style.background = badgeColor; b.textContent = badgeSymbol; d.appendChild(b);
      }
      el.appendChild(d);
    });
  });
  if (arrowFrom) {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('class', 'arrow'); svg.setAttribute('viewBox', '0 0 800 800');
    const u = (sq) => ['abcdefgh'.indexOf(sq[0]), 8 - +sq[1]].map(v => (v + 0.5) * 100);
    const [x1, y1] = u(arrowFrom), [x2, y2] = u(arrowTo);
    svg.innerHTML = '<line x1="' + x1 + '" y1="' + y1 + '" x2="' + x2 + '" y2="' + y2 + '" stroke="#43A047" stroke-width="13" stroke-linecap="round"/><circle cx="' + x2 + '" cy="' + y2 + '" r="19" fill="#43A047"/>';
    el.appendChild(svg);
  }
}
</script>
"""

BOTTOMBAR = f"""
    <div class="bottombar">
      <div class="bbtn {{sel_moves}}">{ICON_LIST}<span>Moves</span></div>
      <div class="bbtn {{sel_engine}}">{ICON_INFO}<span>Explain</span></div>
      <div class="bbtn">{ICON_SEARCH}<span>Best</span></div>
      <div class="bbtn">{{sel_skills}}{ICON_STAR}<span>Skills</span></div>
      <div class="nextbtn {{next_disabled}}">Next</div>
    </div>
"""

def bottombar(sel_moves="", sel_engine="", sel_skills="", next_disabled=""):
    return BOTTOMBAR.format(sel_moves=sel_moves, sel_engine=sel_engine,
                            sel_skills=sel_skills, next_disabled=next_disabled)

def page(title, body):
    return ("<!DOCTYPE html><html><head><meta charset='utf-8'><title>" + title +
            "</title><style>" + CSS + "</style>" + BOARD_JS + "</head><body>" + body + "</body></html>")

# ------------------------------------------------------------- review screen
review_body = STATUSBAR + """
  <div class="app">
""" + HEADER + """
    <div style="display:flex; gap:8px; align-items:flex-start">
      <div class="avatar">&#9822;</div>
      <div class="bubble">
        <div class="row1">
          <div class="badge-sm" style="background:#43A047">!</div>
          <div class="headline">c4 is the best move</div>
          <div class="evalchip">+0.31</div>
        </div>
        <div class="body">Stockfish's top choice. Line: c4 dxc4 Nf3 Nf6</div>
      </div>
    </div>
    <div class="card strip">
      <div class="row">
        <div class="main">Move 3/24 &bull; Black to move &bull; ongoing</div>
      </div>
    </div>
    <div class="boardrow">
      <div class="evalbar" style="height:364px"><div class="black" style="flex:487"></div><div class="white" style="flex:513"></div></div>
      <div id="board" class="board"></div>
    </div>
    <div class="movestrip">
      <div class="arrowbtn">&lt;</div>
      <div class="chips">
        <div class="chip"><span class="sym" style="color:#43A047">!</span>1. d4</div>
        <div class="chip"><span class="sym" style="color:#26A69A">&#10003;</span>d5</div>
        <div class="chip selected"><span class="sym">!</span>2. c4</div>
        <div class="chip">Nf6</div>
        <div class="chip">3. Nf3</div>
      </div>
      <div class="arrowbtn">&gt;</div>
    </div>
    <div class="tabcontent">
      <div class="movecell">Start position</div>
      <div class="moverow"><div class="num">1.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#43A047"></span>d4 &bull; Best</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#26A69A"></span>d5 &bull; Excellent</div>
      </div>
      <div class="moverow"><div class="num">2.</div>
        <div class="movecell selected" style="flex:1"><span class="dot" style="background:#43A047"></span>c4 &bull; Best</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#B9C4B4"></span>Nf6</div>
      </div>
      <div class="moverow"><div class="num">3.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#B9C4B4"></span>Nf3</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#B9C4B4"></span>e6</div>
      </div>
      <div class="moverow"><div class="num">4.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#B9C4B4"></span>O-O</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#B9C4B4"></span>Be7</div>
      </div>
    </div>
""" + bottombar(sel_moves="selected") + """
  </div>
  <div class="gesturebar"><i></i></div>
</div>
<script>buildBoard('board', 'rnbqkbnr/ppp1pppp/8/3p4/2PP4/8/PP2PPPP/RNBQKBNR b KQkq - 0 2', 'd2', 'c4', '!', '#43A047', 'g8', 'f6');</script>
"""

# ------------------------------------------------------------ summary screen
GRAPH_CP = [15,30,25,40,55,30,70,110,85,60,120,160,140,190,230,210,260,300,280,330,
            380,420,460,500,480,520,560,600,600,600,600,600,600,600]
def graph_svg():
    W, H = 340, 60
    pts = []
    for i, cp in enumerate(GRAPH_CP):
        x = 8 + i / (len(GRAPH_CP) - 1) * (W - 16)
        y = H / 2 - max(-600, min(600, cp)) / 600 * (H / 2 * 0.9)
        pts.append((x, y))
    path = "M" + " L".join(f"{x:.1f} {y:.1f}" for x, y in pts)
    circles = "".join(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="#9CCC65"/>' for x, y in points_or(pts))
    lx, ly = pts[-1]
    return (f'<svg width="100%" height="60" viewBox="0 0 {W} {H}" preserveAspectRatio="none">'
            f'<line x1="4" y1="{H/2}" x2="{W-4}" y2="{H/2}" stroke="#5A665C" stroke-width="1.5"/>'
            f'<path d="{path}" fill="none" stroke="#9CCC65" stroke-width="3" stroke-linejoin="round"/>'
            f'{circles}'
            f'<circle cx="{lx:.1f}" cy="{ly:.1f}" r="6" fill="#fff"/><circle cx="{lx:.1f}" cy="{ly:.1f}" r="3.5" fill="#9CCC65"/>'
            f'</svg>')
def points_or(pts):
    return pts[::4]

def class_row(name, symbol, color, white, black):
    return (f'<div style="display:flex; align-items:center">'
            f'<div style="width:104px; font-size:16px; font-weight:600">{name}</div>'
            f'<div style="flex:1; text-align:center; font-size:18px; font-weight:800; color:{color}">{white}</div>'
            f'<div class="badge-sm" style="width:28px;height:28px;background:{color};font-size:14px">{symbol}</div>'
            f'<div style="flex:1; text-align:center; font-size:18px; font-weight:800; color:{color}">{black}</div></div>')

summary_body = STATUSBAR + """
  <div class="app">
""" + HEADER + """
    <div style="flex:1; min-height:0; overflow:hidden; display:flex; flex-direction:column; gap:6px">
    <div style="display:flex; gap:8px; align-items:flex-start">
      <div class="avatar">&#9822;</div>
      <div class="bubble">
        <div style="color:#191919; font-size:15px; font-weight:600; line-height:1.3">Plenty of great moves to review in a clean game. Let's take a look!</div>
      </div>
    </div>
    <div class="card" style="padding:12px">
      <div style="display:flex; align-items:center">
        <div style="flex:1; font-size:14px; font-weight:700">Evaluation</div>
        <div class="evalchip">M1</div>
      </div>
      <div style="margin-top:6px">__GRAPH__</div>
    </div>
    <div style="display:flex; align-items:flex-start; gap:8px">
      <div style="width:104px; font-size:18px; font-weight:700; padding-top:6px">Players</div>
      <div style="flex:1; display:flex; flex-direction:column; align-items:center; gap:6px">
        <div style="font-size:14px; font-weight:700; white-space:nowrap">Paul Morphy</div>
        <div style="width:48px;height:48px;border-radius:10px;background:#F2F2F2;border:2px solid #263238;color:#263238;font-size:20px;font-weight:800;display:flex;align-items:center;justify-content:center">P</div>
      </div>
      <div style="flex:1; display:flex; flex-direction:column; align-items:center; gap:6px">
        <div style="font-size:14px; font-weight:700; white-space:nowrap">Duke Karl</div>
        <div style="width:48px;height:48px;border-radius:10px;background:#37474F;border:2px solid #000;color:#fff;font-size:20px;font-weight:800;display:flex;align-items:center;justify-content:center">D</div>
      </div>
    </div>
    <div style="display:flex; align-items:center; gap:8px">
      <div style="width:104px; font-size:18px; font-weight:700">Accuracy</div>
      <div style="flex:1; background:#F5F5F5; color:#191919; border-radius:8px; padding:9px 0; text-align:center; font-size:20px; font-weight:800">91.2</div>
      <div style="flex:1; background:#424242; color:#fff; border-radius:8px; padding:9px 0; text-align:center; font-size:20px; font-weight:800">84.7</div>
    </div>
    <div style="display:flex; flex-direction:column; gap:6px">
__ROWS__
      <div style="text-align:center; font-size:22px; color:#B9C4B4">&#8964;</div>
    </div>
    <div style="font-size:18px; font-weight:700">Key moments</div>
    <div class="card" style="padding:9px; display:flex; align-items:center; gap:10px">
      <div class="badge-sm" style="width:28px;height:28px;background:#C0A062;font-size:13px">?!</div>
      <div style="flex:1">
        <div style="font-size:16px; font-weight:700">5. Qxf3 &bull; Inaccuracy</div>
        <div style="font-size:13px; color:#B9C4B4">52 cp lost</div>
      </div>
      <div style="font-size:22px; color:#B9C4B4">&rsaquo;</div>
    </div>
    <div class="card" style="padding:9px; display:flex; align-items:center; gap:10px">
      <div class="badge-sm" style="width:28px;height:28px;background:#C0A062;font-size:13px">?!</div>
      <div style="flex:1">
        <div style="font-size:16px; font-weight:700">13. Rxd7 &bull; Inaccuracy</div>
        <div style="font-size:13px; color:#B9C4B4">44 cp lost</div>
      </div>
      <div style="font-size:22px; color:#B9C4B4">&rsaquo;</div>
    </div>
    </div>
    <div style="display:flex; gap:8px; align-items:center">
      <div class="btn outline" style="flex:1">Copy PGN</div>
      <div class="btn outline" style="padding:0 18px">Import &#9662;</div>
    </div>
    <div class="btn primary" style="height:52px; font-size:18px">Start Review</div>
  </div>
  <div class="gesturebar"><i></i></div>
</div>
"""
rows_html = "\n".join([
    class_row("Great", "!", "#43A047", 7, 6),
    class_row("Excellent", "✓", "#26A69A", 5, 4),
    class_row("Good", "✓", "#5C6BC0", 3, 4),
    class_row("Inaccuracy", "?!", "#C0A062", 2, 2),
    class_row("Mistake", "?", "#EF6C00", 0, 0),
    class_row("Blunder", "??", "#E53935", 0, 0),
])
summary_body = summary_body.replace("__GRAPH__", graph_svg()).replace("__ROWS__", rows_html)

# --------------------------------------------------------------- scan screen
scan_body = STATUSBAR + """
  <div class="app">
""" + HEADER + """
    <div style="display:flex; gap:8px; align-items:flex-start">
      <div class="avatar">&#9822;</div>
      <div class="bubble">
        <div class="row1">
          <div class="badge-sm" style="background:#43A047">!</div>
          <div class="headline">Bxf3 is the best move</div>
          <div class="evalchip">+0.35</div>
        </div>
        <div class="body">Stockfish's top choice. Line: Bxf3 Qxf3 dxe5 Qxe5+</div>
      </div>
    </div>
    <div class="card strip">
      <div class="row">
        <div class="main">Move 8/33 &bull; White to move</div>
        <div class="meta">depth 16 &bull; 512340 nps</div>
        <div class="stopbtn">Stop</div>
      </div>
      <div class="progress"><i style="width:24%"></i></div>
      <div class="scantext">Scanning 8/34 (Balanced)</div>
    </div>
    <div class="boardrow">
      <div class="evalbar" style="height:364px"><div class="black" style="flex:485"></div><div class="white" style="flex:515"></div></div>
      <div id="board" class="board"></div>
    </div>
    <div class="movestrip">
      <div class="arrowbtn">&lt;</div>
      <div class="chips">
        <div class="chip"><span class="sym" style="color:#26A69A">&#10003;</span>Bg4</div>
        <div class="chip">4. dxe5</div>
        <div class="chip selected"><span class="sym">!</span>Bxf3</div>
        <div class="chip">5. Bc4</div>
        <div class="chip">Nf6</div>
      </div>
      <div class="arrowbtn">&gt;</div>
    </div>
    <div class="tabcontent">
      <div class="movecell">Start position</div>
      <div class="moverow"><div class="num">1.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#43A047"></span>e4 &bull; Best</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#26A69A"></span>e5 &bull; Excellent</div>
      </div>
      <div class="moverow"><div class="num">2.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#43A047"></span>Nf3 &bull; Best</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#5C6BC0"></span>d6 &bull; Good</div>
      </div>
      <div class="moverow"><div class="num">3.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#5C6BC0"></span>d4 &bull; Good</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#26A69A"></span>Bg4 &bull; Excellent</div>
      </div>
      <div class="moverow"><div class="num">4.</div>
        <div class="movecell" style="flex:1"><span class="dot" style="background:#5C6BC0"></span>dxe5 &bull; Good</div>
        <div class="movecell selected" style="flex:1"><span class="dot" style="background:#43A047"></span>Bxf3 &bull; Best</div>
      </div>
    </div>
""" + bottombar(sel_moves="selected") + """
  </div>
  <div class="gesturebar"><i></i></div>
</div>
<script>buildBoard('board', 'rnbqkbnr/pppp1ppp/3p4/4P3/6b1/5b2/PPP2PPP/RNBQKB1R w KQkq - 0 5', 'g4', 'f3', '!', '#43A047', 'd1', 'f3');</script>
"""


PAGES = {
    "android-review": page("Review", review_body),
    "android-summary": page("Summary", summary_body),
    "android-scan": page("Scan", scan_body),
}

if __name__ == "__main__":
    for name, html in PAGES.items():
        (BASE / f"{name}.html").write_text(html, encoding="utf-8")
        print("wrote", BASE / f"{name}.html")
    from playwright.sync_api import sync_playwright
    with sync_playwright() as pw:
        browser = pw.chromium.launch()
        for name in PAGES:
            pg = browser.new_page(viewport={"width": 412, "height": 915}, device_scale_factor=2)
            pg.goto((BASE / f"{name}.html").as_uri())
            pg.wait_for_timeout(500)
            pg.screenshot(path=str(BASE / f"{name}.png"))
            pg.close()
            print("shot", BASE / f"{name}.png")
        browser.close()
