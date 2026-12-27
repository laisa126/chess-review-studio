import { useRef, useState, type DragEvent } from 'react';
import type { GameRecord, QuotaState } from '../types';
import { parsePgnCollection, type PgnParseResult } from '../chess/gameModel';
import { SAMPLE_PGN } from '../chess/sampleGames';
import { Icon } from '../components/Icon';

interface HomeScreenProps {
  recentGames: GameRecord[];
  quota: QuotaState;
  onImport: () => void;
  onOpenGame: (game: GameRecord) => void;
  onLoadSample: () => void;
  onOpenLibrary: () => void;
}

export function HomeScreen({ recentGames, quota, onImport, onOpenGame, onLoadSample, onOpenLibrary }: HomeScreenProps) {
  const remaining = quota.dailyLimit < 0 ? 'Unlimited' : Math.max(0, quota.dailyLimit - quota.reviewsUsed);
  return (
    <main className="home-screen screen-scroll">
      <header className="home-topbar">
        <div><span className="eyebrow">LOCAL-FIRST CHESS INTELLIGENCE</span><h1>Review deeper.<br /><em>Play the position.</em></h1></div>
        <div className="home-engine-status glass"><span className="status-orb" /><div><b>Stockfish 18</b><small>WASM · runs on your device</small></div></div>
      </header>

      <section className="hero-review-card">
        <div className="hero-copy">
          <span className="hero-kicker"><Icon name="sparkles" size={16} /> NEW GAME REVIEW</span>
          <h2>Turn your last game<br />into your next win.</h2>
          <p>Import any PGN. Every score, line, and classification comes from real Stockfish analysis in your browser.</p>
          <div className="hero-actions">
            <button type="button" className="primary-button" onClick={onImport}><Icon name="upload" /> Import a game</button>
            <button type="button" className="secondary-button" onClick={onLoadSample}><Icon name="play" /> Try the Opera Game</button>
          </div>
          <div className="privacy-note"><Icon name="check" size={14} /> Your games never leave this device</div>
        </div>
        <div className="hero-board-art" aria-hidden="true">
          <div className="mini-board">
            {Array.from({ length: 64 }, (_, index) => <i key={index} className={(Math.floor(index / 8) + index) % 2 ? 'dark' : 'light'} />)}
            <span className="art-piece queen">♛</span><span className="art-piece knight">♞</span><span className="art-piece king">♚</span>
            <svg viewBox="0 0 100 100"><defs><marker id="hero-arrow" markerWidth="5" markerHeight="5" refX="4" refY="2.5" orient="auto"><path d="M0 0 5 2.5 0 5Z" /></marker></defs><line x1="28" y1="69" x2="61" y2="37" markerEnd="url(#hero-arrow)" /></svg>
          </div>
          <div className="floating-eval glass"><span>BEST</span><b>Rxd7!!</b><i>+M4</i></div>
          <div className="floating-classification"><b>!!</b><span>Brilliant</span></div>
        </div>
      </section>

      <section className="home-grid">
        <article className="quota-card glass-panel">
          <div className="section-title-row"><div><span className="eyebrow">TODAY</span><h3>Review allowance</h3></div><span className="quota-ring">{remaining}<small>{quota.dailyLimit < 0 ? '' : ` / ${quota.dailyLimit}`}</small></span></div>
          <p>Reopening completed reviews and exploring saved variations never uses another review.</p>
          <div className="quota-track"><span style={{ width: quota.dailyLimit > 0 ? `${Math.min(100, (quota.reviewsUsed / quota.dailyLimit) * 100)}%` : '0%' }} /></div>
          <small>Configurable under Settings · local counter</small>
        </article>
        <article className="feature-card glass-panel"><span className="feature-icon teal"><Icon name="tree" /></span><div><span className="eyebrow">ANALYSIS LAB</span><h3>What if you played differently?</h3><p>Branch from any move, play both sides, and let the engine reassess the new position.</p></div></article>
        <article className="feature-card glass-panel"><span className="feature-icon gold"><Icon name="retry" /></span><div><span className="eyebrow">TRAINING</span><h3>Retry critical moments</h3><p>Progressive, position-aware hints help you find the resource yourself.</p></div></article>
      </section>

      <section className="recent-section">
        <div className="section-title-row"><div><span className="eyebrow">YOUR LIBRARY</span><h2>Recent games</h2></div><button type="button" className="text-button" onClick={onOpenLibrary}>View all <Icon name="next" size={15} /></button></div>
        {recentGames.length ? (
          <div className="recent-games-grid">
            {recentGames.slice(0, 4).map((game) => (
              <button type="button" className="recent-game-card glass-panel" key={game.id} onClick={() => onOpenGame(game)}>
                <div className="game-result-badge">{game.meta.result}</div>
                <div className="game-players"><span><i className="white-piece">♟</i><b>{game.meta.white}</b><small>{game.meta.whiteRating ?? '—'}</small></span><span><i>♟</i><b>{game.meta.black}</b><small>{game.meta.blackRating ?? '—'}</small></span></div>
                <div className="game-card-meta"><span>{game.meta.opening}</span><span>{game.reviewed ? 'Reviewed' : 'Not reviewed'}</span></div>
              </button>
            ))}
          </div>
        ) : (
          <button type="button" className="empty-library-card" onClick={onImport}><Icon name="upload" size={28} /><strong>Your board is ready</strong><span>Import a PGN to create your private local library.</span></button>
        )}
      </section>
    </main>
  );
}

interface ImportScreenProps {
  onBack: () => void;
  onChooseGame: (game: GameRecord) => void;
}

type ImportTab = 'upload' | 'paste' | 'sample';

export function ImportScreen({ onBack, onChooseGame }: ImportScreenProps) {
  const [tab, setTab] = useState<ImportTab>('upload');
  const [pgn, setPgn] = useState('');
  const [result, setResult] = useState<PgnParseResult | null>(null);
  const [dragging, setDragging] = useState(false);
  const [fileName, setFileName] = useState('');
  const fileInput = useRef<HTMLInputElement>(null);

  const process = (content: string, name = '') => {
    setFileName(name);
    setPgn(content);
    setResult(parsePgnCollection(content));
  };
  const readFiles = async (files: FileList | File[]) => {
    const list = [...files];
    const invalid = list.find((file) => !file.name.toLowerCase().endsWith('.pgn'));
    if (invalid) {
      setResult({ games: [], errors: [{ index: 0, message: `${invalid.name} is not a .pgn file.`, excerpt: '' }] });
      return;
    }
    try {
      const contents = await Promise.all(list.map((file) => file.text()));
      process(contents.join('\n\n'), list.map((file) => file.name).join(', '));
    } catch (error) {
      setResult({ games: [], errors: [{ index: 0, message: `Could not read the file: ${String(error)}`, excerpt: '' }] });
    }
  };
  const onDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setDragging(false);
    void readFiles(event.dataTransfer.files);
  };

  return (
    <main className="import-screen screen-scroll">
      <header className="import-header">
        <button type="button" className="back-button" onClick={onBack}><Icon name="back" /> Back</button>
        <div><span className="eyebrow">NEW REVIEW</span><h1>Bring your game in.</h1><p>Standard PGN, Chess.com exports, comments, and multi-game files are supported.</p></div>
        <div className="privacy-seal"><Icon name="check" /><span><b>100% local</b><small>No upload to a server</small></span></div>
      </header>

      <section className="import-workspace glass-panel">
        <div className="import-tabs" role="tablist">
          <button type="button" role="tab" aria-selected={tab === 'upload'} className={tab === 'upload' ? 'active' : ''} onClick={() => setTab('upload')}><Icon name="upload" /> Upload PGN</button>
          <button type="button" role="tab" aria-selected={tab === 'paste'} className={tab === 'paste' ? 'active' : ''} onClick={() => setTab('paste')}><Icon name="paste" /> Paste notation</button>
          <button type="button" role="tab" aria-selected={tab === 'sample'} className={tab === 'sample' ? 'active' : ''} onClick={() => setTab('sample')}><Icon name="sparkles" /> Sample game</button>
        </div>

        {tab === 'upload' && (
          <div className={`drop-zone ${dragging ? 'dragging' : ''}`} onDragOver={(event) => { event.preventDefault(); setDragging(true); }} onDragLeave={() => setDragging(false)} onDrop={onDrop}>
            <input ref={fileInput} type="file" accept=".pgn,application/x-chess-pgn,text/plain" multiple hidden onChange={(event) => event.target.files && void readFiles(event.target.files)} />
            <span className="drop-icon"><Icon name="upload" size={30} /></span>
            <h2>Drop your PGN here</h2><p>or choose one or more files from your device</p>
            <button type="button" className="primary-button" onClick={() => fileInput.current?.click()}>Choose PGN file</button>
            <small>.pgn · multiple games accepted · parsed on this device</small>
          </div>
        )}
        {tab === 'paste' && (
          <div className="pgn-editor">
            <label htmlFor="pgn-text">PGN notation</label>
            <textarea id="pgn-text" value={pgn} onChange={(event) => { setPgn(event.target.value); setResult(null); }} spellCheck={false} placeholder={'[Event "Live Chess"]\n[White "You"]\n[Black "Opponent"]\n\n1. e4 e5 2. Nf3 …'} />
            <div><small>{pgn.length.toLocaleString()} characters</small><button type="button" className="primary-button" disabled={!pgn.trim()} onClick={() => process(pgn)}>Parse game{pgn.includes('[Event') ? 's' : ''} <Icon name="next" /></button></div>
          </div>
        )}
        {tab === 'sample' && (
          <div className="sample-import-card">
            <div className="sample-visual"><span>♔</span><span>♜</span><span>♛</span><i>17. Rd8#</i></div>
            <div><span className="eyebrow">PARIS · 1858</span><h2>The Opera Game</h2><p>Paul Morphy’s classic miniature is ideal for testing sacrifices, forcing lines, checkmate, Retry, and the variation explorer.</p><dl><div><dt>White</dt><dd>Paul Morphy</dd></div><div><dt>Black</dt><dd>Duke Karl / Count Isouard</dd></div><div><dt>Opening</dt><dd>Philidor Defense</dd></div><div><dt>Result</dt><dd>1–0</dd></div></dl><button type="button" className="primary-button" onClick={() => process(SAMPLE_PGN, 'opera-game.pgn')}><Icon name="sparkles" /> Load sample game</button></div>
          </div>
        )}
      </section>

      {result && (
        <section className="parse-results">
          <div className="section-title-row"><div><span className="eyebrow">PGN RESULT</span><h2>{result.games.length} valid game{result.games.length === 1 ? '' : 's'} found</h2></div>{fileName && <span className="file-pill"><Icon name="book" size={14} /> {fileName}</span>}</div>
          {result.errors.map((error) => <div className="parse-error" key={`${error.index}-${error.message}`}><Icon name="warning" /><span><b>Game {error.index + 1} could not be imported</b><small>{error.message}</small>{error.excerpt && <code>{error.excerpt}</code>}</span></div>)}
          <div className="game-choice-list">
            {result.games.map((choice, index) => (
              <article key={choice.record.id} className="game-choice-card glass-panel">
                <span className="choice-number">{String(index + 1).padStart(2, '0')}</span>
                <div className="choice-players"><h3>{choice.meta.white} <i>vs</i> {choice.meta.black}</h3><p>{choice.meta.event} · {choice.meta.date || 'Unknown date'}</p></div>
                <div className="choice-detail"><span>{choice.meta.opening}</span><small>{Math.ceil(choice.plyCount / 2)} moves · {choice.meta.result}</small></div>
                <button type="button" className="primary-button compact" onClick={() => onChooseGame(choice.record)}>Open game <Icon name="next" size={16} /></button>
              </article>
            ))}
          </div>
        </section>
      )}
    </main>
  );
}
