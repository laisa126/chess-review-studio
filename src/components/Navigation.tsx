import type { BoardSettings, QuotaState } from '../types';
import { Icon, type IconName } from './Icon';

export type AppTab = 'home' | 'review' | 'analyze' | 'games' | 'settings';

const TABS: Array<{ id: AppTab; label: string; icon: IconName }> = [
  { id: 'home', label: 'Home', icon: 'home' },
  { id: 'review', label: 'Review', icon: 'review' },
  { id: 'analyze', label: 'Analyze', icon: 'analyze' },
  { id: 'games', label: 'Games', icon: 'games' },
  { id: 'settings', label: 'Settings', icon: 'settings' },
];

interface AppNavigationProps {
  active: AppTab;
  onChange: (tab: AppTab) => void;
  hasGame: boolean;
  quota: QuotaState;
}

export function AppNavigation({ active, onChange, hasGame, quota }: AppNavigationProps) {
  const remaining = quota.dailyLimit < 0 ? '∞' : Math.max(0, quota.dailyLimit - quota.reviewsUsed);
  return (
    <>
      <nav className="desktop-nav glass" aria-label="Primary navigation">
        <button className="brand-mark" type="button" onClick={() => onChange('home')} aria-label="Chess Review Studio home">
          <span>♞</span><div><strong>CHESS</strong><small>REVIEW STUDIO</small></div>
        </button>
        <div className="desktop-nav-tabs">
          {TABS.map((tab) => (
            <button
              type="button"
              key={tab.id}
              className={active === tab.id ? 'active' : ''}
              onClick={() => onChange(tab.id)}
              aria-current={active === tab.id ? 'page' : undefined}
              title={!hasGame && (tab.id === 'review' || tab.id === 'analyze') ? 'Import a game first' : tab.label}
            >
              <Icon name={tab.icon} size={20} /><span>{tab.label}</span>{active === tab.id && <i />}
            </button>
          ))}
        </div>
        <div className="nav-quota" title="Full reviews remaining today">
          <span>{remaining}</span><small>reviews<br />left today</small>
        </div>
      </nav>

      <nav className="mobile-bottom-nav glass" aria-label="Primary navigation">
        {TABS.map((tab) => (
          <button type="button" key={tab.id} className={active === tab.id ? 'active' : ''} onClick={() => onChange(tab.id)} aria-current={active === tab.id ? 'page' : undefined}>
            <span className="tab-icon"><Icon name={tab.icon} size={21} />{active === tab.id && <i />}</span><small>{tab.label}</small>
          </button>
        ))}
      </nav>
    </>
  );
}

interface MoveControlsProps {
  canPrevious: boolean;
  canNext: boolean;
  playing: boolean;
  position: number;
  total: number;
  onFirst: () => void;
  onPrevious: () => void;
  onTogglePlay: () => void;
  onNext: () => void;
  onLast: () => void;
}

export function MoveControls(props: MoveControlsProps) {
  return (
    <div className="move-controls glass" aria-label="Move navigation controls">
      <button type="button" onClick={props.onFirst} disabled={!props.canPrevious} title="First move (Home)"><Icon name="first" /></button>
      <button type="button" onClick={props.onPrevious} disabled={!props.canPrevious} title="Previous move (Left arrow)"><Icon name="previous" /></button>
      <button type="button" className="play-control" onClick={props.onTogglePlay} title="Autoplay / pause (Space)"><Icon name={props.playing ? 'pause' : 'play'} /></button>
      <button type="button" onClick={props.onNext} disabled={!props.canNext} title="Next move (Right arrow)"><Icon name="next" /></button>
      <button type="button" onClick={props.onLast} disabled={!props.canNext} title="Last move (End)"><Icon name="last" /></button>
      <span className="position-counter"><b>{props.position}</b><i>/</i>{props.total}</span>
    </div>
  );
}

interface BoardToolbarProps {
  settings: BoardSettings;
  onUpdate: (patch: Partial<BoardSettings>) => void;
  onOpenSettings: () => void;
  onShowBest: () => void;
  onShowThreats: () => void;
}

export function BoardToolbar({ settings, onUpdate, onOpenSettings, onShowBest, onShowThreats }: BoardToolbarProps) {
  return (
    <div className="board-toolbar glass" aria-label="Board controls">
      <button type="button" onClick={() => onUpdate({ orientation: settings.orientation === 'w' ? 'b' : 'w' })} title="Flip board"><Icon name="flip" /></button>
      <button type="button" className={settings.showCoordinates ? 'on' : ''} onClick={() => onUpdate({ showCoordinates: !settings.showCoordinates })} title="Toggle coordinates"><Icon name="coordinates" /></button>
      <button type="button" className={settings.showArrows ? 'on' : ''} onClick={() => onUpdate({ showArrows: !settings.showArrows })} title="Toggle arrows"><Icon name="arrows" /></button>
      <button type="button" className={settings.showEvalBar ? 'on' : ''} onClick={() => onUpdate({ showEvalBar: !settings.showEvalBar })} title="Toggle evaluation bar"><Icon name="evaluation" /></button>
      <button type="button" className={settings.showLegalMoves ? 'on' : ''} onClick={() => onUpdate({ showLegalMoves: !settings.showLegalMoves })} title="Toggle legal move indicators"><Icon name="check" /></button>
      <span className="toolbar-divider" />
      <button type="button" onClick={onShowBest} title="Show best move"><Icon name="sparkles" /></button>
      <button type="button" onClick={onShowThreats} title="Show verified threats"><Icon name="target" /></button>
      <button type="button" onClick={onOpenSettings} title="Board settings"><Icon name="settings" /></button>
    </div>
  );
}
