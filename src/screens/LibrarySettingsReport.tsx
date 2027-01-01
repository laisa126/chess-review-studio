import { useMemo, useState } from 'react';
import type { AiCoachSettings, AppSettings, Classification, GameRecord, GameReport, QuotaState } from '../types';
import { CLASSIFICATION_META } from '../chess/classification';
import { summarizeRecord } from '../chess/report';
import { ENGINE_PRESETS } from '../engine/analysisService';
import { APP_VERSION, DEFAULT_AI_COACH } from '../config';
import { Icon } from '../components/Icon';
import { ClassificationIcon } from '../components/ClassificationIcon';

interface LibraryScreenProps {
  games: GameRecord[];
  onOpen: (game: GameRecord) => void;
  onDelete: (game: GameRecord) => void;
  onExportOriginal: (game: GameRecord) => void;
  onExportAnalysis: (game: GameRecord) => void;
  onImport: () => void;
}

type ResultFilter = 'all' | 'win' | 'loss' | 'draw';
type QualityFilter = 'all' | 'critical' | 'reviewed' | 'unreviewed';

export function LibraryScreen({ games, onOpen, onDelete, onExportOriginal, onExportAnalysis, onImport }: LibraryScreenProps) {
  const [search, setSearch] = useState('');
  const [resultFilter, setResultFilter] = useState<ResultFilter>('all');
  const [qualityFilter, setQualityFilter] = useState<QualityFilter>('all');
  const [menu, setMenu] = useState<string | null>(null);

  const filtered = useMemo(() => games.filter((game) => {
    const haystack = `${game.meta.white} ${game.meta.black} ${game.meta.opening} ${game.meta.event} ${game.meta.date}`.toLowerCase();
    if (search && !haystack.includes(search.toLowerCase())) return false;
    const draw = game.meta.result === '1/2-1/2';
    if (resultFilter === 'draw' && !draw) return false;
    if (resultFilter === 'win' && game.meta.result !== '1-0') return false;
    if (resultFilter === 'loss' && game.meta.result !== '0-1') return false;
    const critical = Object.values(game.nodes).some((node) => ['mistake', 'miss', 'blunder'].includes(node.classification));
    if (qualityFilter === 'critical' && !critical) return false;
    if (qualityFilter === 'reviewed' && !game.reviewed) return false;
    if (qualityFilter === 'unreviewed' && game.reviewed) return false;
    return true;
  }), [games, qualityFilter, resultFilter, search]);

  const summaries = useMemo(
    () => new Map(games.map((game) => [game.id, summarizeRecord(game)])),
    [games],
  );

  return (
    <main className="library-screen screen-scroll">
      <header className="screen-header-row"><div><span className="eyebrow">LOCAL GAME LIBRARY</span><h1>Saved games</h1><p>Original PGNs, reviews, and variation trees are stored independently in IndexedDB.</p></div><button type="button" className="primary-button" onClick={onImport}><Icon name="plus" /> Import game</button></header>
      <section className="library-controls glass-panel">
        <label className="search-field"><Icon name="search" /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search player, opponent, date, opening…" /></label>
        <div className="filter-group"><Icon name="filter" size={16} /><select value={resultFilter} onChange={(event) => setResultFilter(event.target.value as ResultFilter)} aria-label="Filter by result"><option value="all">All results</option><option value="win">1–0</option><option value="loss">0–1</option><option value="draw">Draws</option></select><select value={qualityFilter} onChange={(event) => setQualityFilter(event.target.value as QualityFilter)} aria-label="Filter by review quality"><option value="all">All analysis</option><option value="critical">Has mistakes / blunders</option><option value="reviewed">Reviewed</option><option value="unreviewed">Not reviewed</option></select></div>
        <span className="library-count">{filtered.length} / {games.length}</span>
      </section>

      {filtered.length ? (
        <section className="library-table glass-panel">
          <div className="library-table-head"><span>Players</span><span>Game</span><span>Review</span><span>Saved</span><span /></div>
          {filtered.map((game) => {
            const critical = Object.values(game.nodes).filter((node) => ['mistake', 'miss', 'blunder'].includes(node.classification)).length;
            const summary = summaries.get(game.id) ?? null;
            return (
              <article className="library-row" key={game.id} onDoubleClick={() => onOpen(game)}>
                <button type="button" className="library-players" onClick={() => onOpen(game)}><span><i className="white-piece">♟</i><b>{game.meta.white}</b><small>{game.meta.whiteRating ?? '—'}</small></span><span><i>♟</i><b>{game.meta.black}</b><small>{game.meta.blackRating ?? '—'}</small></span></button>
                <div className="library-game-detail"><strong>{game.meta.result} · {game.meta.opening}</strong><small>{game.meta.date || 'Unknown date'} · {game.meta.timeControl || 'No time control'}</small></div>
                <div className="library-review-status">{game.reviewed ? <span className="reviewed"><Icon name="check" size={13} /> Reviewed</span> : <span>Not reviewed</span>}<small>{summary ? `Accuracy ${summary.whiteAccuracy.toFixed(1)} – ${summary.blackAccuracy.toFixed(1)} · ${summary.criticalCount} critical` : critical ? `${critical} critical moment${critical === 1 ? '' : 's'}` : 'No critical moves tagged'}</small></div>
                <time>{new Date(game.updatedAt).toLocaleDateString()}</time>
                <div className="row-menu-wrap"><button type="button" className="icon-button" onClick={() => setMenu(menu === game.id ? null : game.id)} aria-label="Game actions"><Icon name="more" /></button>{menu === game.id && <div className="context-menu glass"><button type="button" onClick={() => onOpen(game)}><Icon name="review" /> Open review</button><button type="button" onClick={() => onExportOriginal(game)}><Icon name="download" /> Original PGN</button><button type="button" onClick={() => onExportAnalysis(game)}><Icon name="tree" /> Analysis PGN</button><button type="button" className="danger" onClick={() => onDelete(game)}><Icon name="trash" /> Delete game</button></div>}</div>
              </article>
            );
          })}
        </section>
      ) : (
        <section className="library-empty"><span>♞</span><h2>{games.length ? 'No games match those filters' : 'Your library is empty'}</h2><p>{games.length ? 'Try a broader search or clear a filter.' : 'Import a PGN to save the original game and every branch locally.'}</p>{!games.length && <button type="button" className="primary-button" onClick={onImport}>Import your first game</button>}</section>
      )}
    </main>
  );
}

interface SettingsScreenProps {
  settings: AppSettings;
  quota: QuotaState;
  onChange: (settings: AppSettings) => void;
  onClearCache: () => void;
  onExportLibrary: () => void;
  onImportLibrary: (file: File) => void;
}

export function SettingsScreen({ settings, quota, onChange, onClearCache, onExportLibrary, onImportLibrary }: SettingsScreenProps) {
  const [cacheCleared, setCacheCleared] = useState(false);
  const patch = (next: Partial<AppSettings>) => onChange({ ...settings, ...next });
  const patchEngine = (next: Partial<AppSettings['engine']>) => patch({ engine: { ...settings.engine, ...next } });
  const patchBoard = (next: Partial<AppSettings['board']>) => patch({ board: { ...settings.board, ...next } });
  const aiCoach = settings.aiCoach ?? DEFAULT_AI_COACH;
  const patchAi = (next: Partial<AiCoachSettings>) => patch({ aiCoach: { ...aiCoach, ...next } });
  const aiProvider = aiCoach.provider ?? 'openai-compatible';
  const patchAiProvider = (provider: 'pollinations' | 'openai-compatible') => {
    if (provider === 'pollinations') {
      patchAi({ provider, baseUrl: 'https://text.pollinations.ai/openai', model: 'openai-fast' });
    } else {
      patchAi({
        provider,
        baseUrl: aiCoach.baseUrl.includes('pollinations.ai') ? 'https://api.openai.com/v1' : aiCoach.baseUrl,
        model: aiCoach.model === 'openai-fast' ? 'gpt-4o-mini' : aiCoach.model,
      });
    }
  };

  return (
    <main className="settings-screen screen-scroll">
      <header className="screen-header-row"><div><span className="eyebrow">PREFERENCES</span><h1>Studio settings</h1><p>Analysis strength, board behavior, appearance, and local review allowance.</p></div><span className="version-pill">v{APP_VERSION}</span></header>
      <div className="settings-layout">
        <section className="settings-card glass-panel">
          <header><span className="settings-icon"><Icon name="engine" /></span><div><h2>Engine analysis</h2><p>Real Stockfish 18 WASM · all search happens locally.</p></div></header>
          <div className="preset-grid">
            {(Object.keys(ENGINE_PRESETS) as Array<keyof typeof ENGINE_PRESETS>).map((preset) => { const config = ENGINE_PRESETS[preset]; const active = settings.engine.depth === config.depth && settings.engine.timeMs === config.timeMs && settings.engine.multiPv === config.multiPv; return <button type="button" key={preset} className={active ? 'active' : ''} onClick={() => patch({ engine: { ...config } })}><strong>{preset[0].toUpperCase() + preset.slice(1)}</strong><small>Depth {config.depth} · {config.multiPv} lines</small></button>; })}
          </div>
          <div className="limit-mode" role="group" aria-label="Engine search limit">
            <button type="button" className={settings.engine.depth > 0 ? 'active' : ''} onClick={() => patchEngine({ depth: settings.engine.depth || 15, timeMs: 0 })}>Depth limit</button>
            <button type="button" className={settings.engine.depth === 0 ? 'active' : ''} onClick={() => patchEngine({ depth: 0, timeMs: settings.engine.timeMs || 1000 })}>Time limit</button>
          </div>
          <div className="setting-grid">
            {settings.engine.depth > 0 ? <label><span>Search depth <b>{settings.engine.depth}</b></span><input type="range" min="8" max="24" value={settings.engine.depth} onChange={(event) => patchEngine({ depth: Number(event.target.value), timeMs: 0 })} /></label> : <label><span>Time per position <b>{(settings.engine.timeMs / 1000).toFixed(1)} s</b></span><input type="range" min="250" max="5000" step="250" value={settings.engine.timeMs} onChange={(event) => patchEngine({ depth: 0, timeMs: Number(event.target.value) })} /></label>}
            <label><span>MultiPV lines <b>{settings.engine.multiPv}</b></span><input type="range" min="1" max="5" value={settings.engine.multiPv} onChange={(event) => patchEngine({ multiPv: Number(event.target.value) })} /></label>
            <label><span>Hash memory</span><select value={settings.engine.hashMb} onChange={(event) => patchEngine({ hashMb: Number(event.target.value) })}><option value="16">16 MB · low memory</option><option value="32">32 MB</option><option value="64">64 MB</option><option value="128">128 MB</option></select></label>
            <label><span>Scan workers</span><select value={settings.engine.threads} onChange={(event) => patchEngine({ threads: Number(event.target.value) })}><option value={0}>Auto (recommended)</option><option value={1}>1 worker</option><option value={2}>2 workers</option><option value={4}>4 workers</option></select><small>Positions are analysed in parallel across CPU cores — the biggest scan-speed lever. Auto uses up to 6 workers (2 on mobile); choose 1 on low-memory devices.</small></label>
          </div>
          <div className="settings-note"><Icon name="info" /><span>Displayed search depth and node counts always come directly from Stockfish. Higher depth can take substantially longer on mobile.</span></div>
        </section>

        <section className="settings-card glass-panel">
          <header><span className="settings-icon"><Icon name="evaluation" /></span><div><h2>Board & appearance</h2><p>Keep the board opaque and readable; glass is reserved for controls.</p></div></header>
          <div className="theme-toggle"><button type="button" className={settings.theme === 'dark' ? 'active' : ''} onClick={() => patch({ theme: 'dark' })}><Icon name="moon" /> Dark</button><button type="button" className={settings.theme === 'light' ? 'active' : ''} onClick={() => patch({ theme: 'light' })}><Icon name="sun" /> Light</button></div>
          <div className="board-theme-grid">{(['green', 'brown', 'blue', 'dark'] as const).map((theme) => <button type="button" key={theme} className={settings.board.theme === theme ? 'active' : ''} onClick={() => patchBoard({ theme })}><i className={`theme-swatch ${theme}`} /><span>{theme[0].toUpperCase() + theme.slice(1)}</span></button>)}</div>
          <div className="piece-set-control"><span>Piece rendering</span><div><button type="button" className={settings.board.pieceSet === 'staunton' ? 'active' : ''} onClick={() => patchBoard({ pieceSet: 'staunton' })}><b>♞</b> Staunton</button><button type="button" className={settings.board.pieceSet === 'modern' ? 'active' : ''} onClick={() => patchBoard({ pieceSet: 'modern' })}><b>♞</b> Modern</button></div></div>
          <div className="toggle-list">
            {[['showCoordinates', 'Board coordinates'], ['showArrows', 'Engine & tactic arrows'], ['showEvalBar', 'Evaluation bar'], ['showLegalMoves', 'Legal move indicators'], ['showLastMove', 'Last-move highlight']] .map(([key, label]) => <label key={key}><span>{label}</span><input type="checkbox" checked={Boolean(settings.board[key as keyof typeof settings.board])} onChange={(event) => patchBoard({ [key]: event.target.checked })} /></label>)}
          </div>
          <label className="range-setting"><span>Animation speed <b>{settings.board.animationMs} ms</b></span><input type="range" min="0" max="400" step="20" value={settings.board.animationMs} onChange={(event) => patchBoard({ animationMs: Number(event.target.value) })} /></label>
        </section>

        <section className="settings-card glass-panel">
          <header><span className="settings-icon"><Icon name="clock" /></span><div><h2>Review allowance</h2><p>Local configuration for the optional free-tier experience.</p></div></header>
          <label className="quota-setting"><span>Full game reviews per day</span><input type="number" min="-1" max="99" value={settings.dailyReviewLimit} onChange={(event) => patch({ dailyReviewLimit: Math.max(-1, Math.min(99, Number(event.target.value))) })} /><small>Use −1 for unlimited. Today: {quota.reviewsUsed} used.</small></label>
          <ul className="plain-list"><li><Icon name="check" /> Reopening a completed review costs nothing</li><li><Icon name="check" /> Cached positions cost nothing</li><li><Icon name="check" /> Manual variation analysis remains available</li></ul>
        </section>

        <section className="settings-card glass-panel">
          <header><span className="settings-icon"><Icon name="sparkles" /></span><div><h2>AI coach (optional)</h2><p>Free-form chat answers, grounded in the Stockfish analysis context.</p></div></header>
          <label className="quota-setting"><span>Use AI answers in coach chat</span><input type="checkbox" checked={aiCoach.enabled} onChange={(event) => patchAi({ enabled: event.target.checked })} /><small>The built-in coach works fully offline without any key. Enable this to let a language model answer your chat questions from the same engine facts.</small></label>
          <div className="ai-fields">
            <label><span>AI provider</span>
              <select value={aiProvider} onChange={(event) => patchAiProvider(event.target.value as 'pollinations' | 'openai-compatible')}>
                <option value="pollinations">Free Pollinations — no key needed</option>
                <option value="openai-compatible">My own API key (OpenAI-compatible)</option>
              </select>
            </label>
            <label><span>Endpoint URL</span><input type="url" value={aiCoach.baseUrl} onChange={(event) => patchAi({ baseUrl: event.target.value })} placeholder={aiProvider === 'pollinations' ? 'https://text.pollinations.ai/openai' : 'https://api.openai.com/v1'} /></label>
            <label><span>Model</span><input type="text" value={aiCoach.model} onChange={(event) => patchAi({ model: event.target.value })} placeholder={aiProvider === 'pollinations' ? 'openai-fast' : 'gpt-4o-mini'} /></label>
            {aiProvider === 'openai-compatible' && (
              <label><span>API key</span><input type="password" value={aiCoach.apiKey} onChange={(event) => patchAi({ apiKey: event.target.value })} placeholder="sk-…" autoComplete="off" /></label>
            )}
          </div>
          {aiProvider === 'pollinations' ? (
            <p className="storage-copy">Free community API at pollinations.ai — no account or API key needed, just flip the switch above. Anonymous use is rate-limited (about one reply every 45 seconds); whenever Pollinations is busy or unreachable, the built-in offline coach answers instantly instead. Your question and the local analysis context are sent to pollinations.ai.</p>
          ) : (
            <p className="storage-copy">Your key stays in this browser's local database and is sent only to the endpoint above. Use your own key — free tiers exist at OpenAI, OpenRouter, Groq and DeepSeek — or a local server such as Ollama/LM Studio (http://localhost:11434/v1). Never paste someone else's key.</p>
          )}
        </section>

        <section className="settings-card glass-panel">
          <header><span className="settings-icon"><Icon name="save" /></span><div><h2>Storage & privacy</h2><p>Games and cache live in your browser’s IndexedDB.</p></div></header>
          <button type="button" className="secondary-button" onClick={() => { onClearCache(); setCacheCleared(true); }}><Icon name="trash" /> {cacheCleared ? 'Analysis cache cleared' : 'Clear position cache'}</button>
          <div className="library-backup-actions">
            <button type="button" className="secondary-button" onClick={onExportLibrary}><Icon name="download" /> Export library backup</button>
            <label className="secondary-button library-import-button">
              <Icon name="upload" /> Import library backup
              <input type="file" accept=".json,application/json" hidden onChange={(event) => { const file = event.target.files?.[0]; event.target.value = ''; if (file) onImportLibrary(file); }} />
            </label>
          </div>
          <p className="storage-copy">Clearing the position cache does not delete saved games, original PGNs, reviews, or variations.</p>
        </section>

        <section className="settings-card about-card glass-panel">
          <header><span className="settings-icon brand">♞</span><div><h2>About this build</h2><p>Chess Review Studio {APP_VERSION}</p></div></header>
          <p>Independent, open-source analysis software. No Chess.com code, brand assets, or proprietary formulas are included. Stockfish.js and Stockfish are distributed under GPLv3; chess.js is BSD-2-Clause.</p>
          <div><span>Engine</span><b>Stockfish.js 18 lite</b></div><div><span>Interface</span><b>React + TypeScript</b></div><div><span>License</span><b>GPL-3.0-or-later</b></div>
        </section>
      </div>
    </main>
  );
}

interface ReportScreenProps {
  game: GameRecord;
  report: GameReport;
  onBack: () => void;
  onSelectPly: (ply: number) => void;
  onExport: () => void;
}

const REPORT_CLASSES: Classification[] = ['brilliant', 'great', 'tricky', 'best', 'excellent', 'good', 'book', 'inaccuracy', 'mistake', 'miss', 'blunder'];

export function ReportScreen({ game, report, onBack, onSelectPly, onExport }: ReportScreenProps) {
  return (
    <main className="report-screen screen-scroll">
      <header className="report-hero">
        <button type="button" className="back-button" onClick={onBack}><Icon name="back" /> Review</button>
        <div className="report-title"><span className="eyebrow">GAME REPORT</span><h1>{game.meta.white} <i>vs</i> {game.meta.black}</h1><p>{report.opening} · {report.totalMoves} moves · {report.result}{game.meta.timeControl ? ` · ${game.meta.timeControl}` : ''}{report.duration ? ` · ${report.duration}` : ''}</p></div>
        <button type="button" className="secondary-button" onClick={onExport}><Icon name="download" /> Export analysis</button>
      </header>

      <section className="accuracy-showcase glass-panel">
        <AccuracyDial name={game.meta.white} color="white" accuracy={report.white.accuracy} estimate={report.white.performanceEstimate} />
        <div className="report-result"><span>FINAL</span><b>{report.result.replace('1/2-1/2', '½–½').replace('-', '–')}</b><small>Studio performance estimates are educational</small></div>
        <AccuracyDial name={game.meta.black} color="black" accuracy={report.black.accuracy} estimate={report.black.performanceEstimate} />
      </section>

      <section className="report-grid">
        <article className="report-card glass-panel move-stats-card"><div className="section-title-row"><div><span className="eyebrow">MOVE QUALITY</span><h2>Classification breakdown</h2></div></div><div className="classification-table"><div className="classification-head"><span /><b>{game.meta.white}</b><b>{game.meta.black}</b></div>{REPORT_CLASSES.map((classification) => { const meta = CLASSIFICATION_META[classification]; return <div key={classification} className="classification-row"><span><ClassificationIcon classification={classification} size={26} />{meta.label}</span><b>{report.white.counts[classification]}</b><b>{report.black.counts[classification]}</b></div>; })}</div></article>
        <article className="report-card glass-panel moments-card"><span className="eyebrow">KEY MOMENTS</span><h2>Best & worst</h2>{report.white.bestMoment && <MomentButton label={`${game.meta.white}'s best`} moment={report.white.bestMoment} onSelect={onSelectPly} />}{report.white.worstMoment && <MomentButton label={`${game.meta.white}'s turning point`} moment={report.white.worstMoment} onSelect={onSelectPly} />}{report.black.bestMoment && <MomentButton label={`${game.meta.black}'s best`} moment={report.black.bestMoment} onSelect={onSelectPly} />}{report.black.worstMoment && <MomentButton label={`${game.meta.black}'s turning point`} moment={report.black.worstMoment} onSelect={onSelectPly} />}</article>
      </section>

      <section className="phase-section"><div className="section-title-row"><div><span className="eyebrow">GAME PHASES</span><h2>Where the game changed</h2></div></div><div className="phase-grid">{report.phases.map((phase) => <article className="phase-card glass-panel" key={phase.phase}><header><span>{phase.phase === 'opening' ? 'Ⅰ' : phase.phase === 'middlegame' ? 'Ⅱ' : 'Ⅲ'}</span><div><h3>{phase.phase[0].toUpperCase() + phase.phase.slice(1)}</h3><small>{phase.tacticalOpportunities} critical tactical marker{phase.tacticalOpportunities === 1 ? '' : 's'}</small></div></header><div className="phase-accuracy"><span>White <b>{phase.white.accuracy.toFixed(1)}</b></span><i><em style={{ width: `${phase.white.accuracy}%` }} /></i><span>Black <b>{phase.black.accuracy.toFixed(1)}</b></span><i><em style={{ width: `${phase.black.accuracy}%` }} /></i></div><p>{phase.summary}</p><div className="phase-moments"><span>White <b>best {phase.white.bestMoment?.san || '—'}</b><em>worst {phase.white.worstMoment?.san || '—'}</em></span><span>Black <b>best {phase.black.bestMoment?.san || '—'}</b><em>worst {phase.black.worstMoment?.san || '—'}</em></span></div><small className="phase-improvement">{phase.improvement}</small></article>)}</div></section>

      {report.insights && (
        <section className="report-card glass-panel insights-report-card">
          <span className="eyebrow">GAME STORY</span>
          <h2>How the game was decided</h2>
          <p className="insights-story">{report.insights.story}</p>
          {report.insights.turningPoints.length > 0 && (
            <div className="turning-list">
              <h3>Turning points</h3>
              {report.insights.turningPoints.map((point) => (
                <button type="button" key={point.ply} className="turning-point" onClick={() => onSelectPly(point.ply)}>
                  <span>{point.san}</span><p>{point.description}</p><Icon name="next" />
                </button>
              ))}
            </div>
          )}
          {report.insights.patterns.length > 0 && (
            <div className="pattern-list">
              <h3>Recurring patterns to train</h3>
              <ul>{report.insights.patterns.map((pattern) => (
                <li key={`${pattern.color}-${pattern.key}`}><b>{pattern.color === 'w' ? 'White' : 'Black'}</b> — {pattern.label} ×{pattern.count}{pattern.exampleSan ? ` (e.g. ${pattern.exampleSan})` : ''}</li>
              ))}</ul>
            </div>
          )}
          {report.insights.bestStreak.color && report.insights.bestStreak.length >= 3 && (
            <p className="insights-streak">Longest hot streak: {report.insights.bestStreak.color === 'w' ? 'White' : 'Black'} played {report.insights.bestStreak.length} strong moves in a row.</p>
          )}
        </section>
      )}

      <details className="methodology-card glass-panel"><summary><Icon name="info" /> How Studio accuracy is calculated <Icon name="chevron" /></summary><p>{report.methodology}</p></details>
    </main>
  );
}

function AccuracyDial({ name, color, accuracy, estimate }: { name: string; color: 'white' | 'black'; accuracy: number; estimate: number }) {
  return <div className={`accuracy-player ${color}`}><div className="accuracy-ring" style={{ '--accuracy': `${accuracy * 3.6}deg` } as React.CSSProperties}><span><b>{accuracy.toFixed(1)}</b><small>ACCURACY</small></span></div><div><strong>{name}</strong><small>Studio estimate · {estimate}</small></div></div>;
}

function MomentButton({ label, moment, onSelect }: { label: string; moment: { ply: number; san: string; classification: Classification }; onSelect: (ply: number) => void }) {
  const meta = CLASSIFICATION_META[moment.classification];
  return <button type="button" className="moment-button" onClick={() => onSelect(moment.ply)}><ClassificationIcon classification={moment.classification} size={33} /><span><small>{label}</small><strong>{Math.ceil(moment.ply / 2)}{moment.ply % 2 ? '.' : '…'} {moment.san}</strong></span><em>{meta.label}</em><Icon name="next" size={16} /></button>;
}
