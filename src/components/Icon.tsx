import type { SVGProps } from 'react';

export type IconName =
  | 'home' | 'review' | 'analyze' | 'games' | 'settings' | 'upload' | 'paste'
  | 'sparkles' | 'first' | 'previous' | 'play' | 'pause' | 'next' | 'last'
  | 'flip' | 'coordinates' | 'arrows' | 'evaluation' | 'close' | 'chevron'
  | 'download' | 'trash' | 'search' | 'filter' | 'moon' | 'sun' | 'engine'
  | 'report' | 'retry' | 'tree' | 'book' | 'stop' | 'save' | 'more'
  | 'check' | 'info' | 'plus' | 'back' | 'copy' | 'edit' | 'target'
  | 'warning' | 'clock' | 'user' | 'menu';

const paths: Record<IconName, React.ReactNode> = {
  home: <><path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5M9 21v-7h6v7"/></>,
  review: <><path d="M4 4h16v16H4z"/><path d="M8 16l3-3 2 2 4-5"/><path d="M8 8h.01"/></>,
  analyze: <><circle cx="11" cy="11" r="7"/><path d="m20 20-4-4M8 13l2-2 2 1 3-4"/></>,
  games: <><path d="M7 3h10l2 4-2 3v11H7V10L5 7l2-4Z"/><path d="M8 10h8M9 3v4m6-4v4"/></>,
  settings: <><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-2.83 2.83-.06-.06A1.7 1.7 0 0 0 15 19.4a1.7 1.7 0 0 0-1 .6 1.7 1.7 0 0 0-.4 1.1V21H9.6v-.1A1.7 1.7 0 0 0 8.5 19.4a1.7 1.7 0 0 0-1.88.34l-.06.06-2.83-2.83.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-.6-1 1.7 1.7 0 0 0-1.1-.4H3V9.6h.1A1.7 1.7 0 0 0 4.6 8.5a1.7 1.7 0 0 0-.34-1.88l-.06-.06 2.83-2.83.06.06A1.7 1.7 0 0 0 9 4.6a1.7 1.7 0 0 0 1-.6 1.7 1.7 0 0 0 .4-1.1V3h4v.1A1.7 1.7 0 0 0 15.5 4.6a1.7 1.7 0 0 0 1.88-.34l.06-.06 2.83 2.83-.06.06A1.7 1.7 0 0 0 19.4 9c.15.37.36.7.6 1 .3.36.7.55 1.1.6h.1v4h-.1A1.7 1.7 0 0 0 19.4 15Z"/></>,
  upload: <><path d="M12 16V4m0 0L7 9m5-5 5 5"/><path d="M4 15v5h16v-5"/></>,
  paste: <><rect x="6" y="4" width="12" height="17" rx="2"/><path d="M9 4.5V3h6v1.5M9 9h6m-6 4h6m-6 4h4"/></>,
  sparkles: <><path d="m12 3 1.2 3.8L17 8l-3.8 1.2L12 13l-1.2-3.8L7 8l3.8-1.2L12 3Z"/><path d="m19 14 .7 2.3L22 17l-2.3.7L19 20l-.7-2.3L16 17l2.3-.7L19 14ZM5 13l.8 2.2L8 16l-2.2.8L5 19l-.8-2.2L2 16l2.2-.8L5 13Z"/></>,
  first: <><path d="M6 5v14M18 6l-8 6 8 6V6Z"/></>, previous: <path d="m15 18-6-6 6-6"/>,
  play: <path d="m8 5 11 7-11 7V5Z"/>, pause: <><path d="M9 5v14M15 5v14"/></>,
  next: <path d="m9 18 6-6-6-6"/>, last: <><path d="M18 5v14M6 6l8 6-8 6V6Z"/></>,
  flip: <><path d="M20 7h-9l3-3m-3 3 3 3M4 17h9l-3 3m3-3-3-3"/><path d="M18 11v4M6 13V9"/></>,
  coordinates: <><path d="M4 4v16h16"/><path d="M8 4v3m4-3v3m4-3v3M17 12h3m-3 4h3"/></>,
  arrows: <><path d="M4 18 18 4m0 0h-6m6 0v6"/><path d="m4 8 4-4 4 4M8 4v8"/></>,
  evaluation: <><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M5 12h14M9 8h6m-6 8h6"/></>,
  close: <path d="m6 6 12 12M18 6 6 18"/>, chevron: <path d="m8 10 4 4 4-4"/>,
  download: <><path d="M12 3v12m0 0 5-5m-5 5-5-5"/><path d="M4 19h16"/></>,
  trash: <><path d="M4 7h16M9 7V4h6v3m3 0-1 14H7L6 7m4 4v6m4-6v6"/></>,
  search: <><circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 5 5"/></>,
  filter: <path d="M3 5h18l-7 8v6l-4 2v-8L3 5Z"/>,
  moon: <path d="M20 15.5A8 8 0 0 1 8.5 4 8.5 8.5 0 1 0 20 15.5Z"/>, sun: <><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></>,
  engine: <><rect x="4" y="6" width="16" height="12" rx="2"/><path d="M9 2v4m6-4v4M9 18v4m6-4v4M8 10h8m-8 4h5"/></>,
  report: <><path d="M6 3h9l3 3v15H6V3Z"/><path d="M14 3v4h4M9 12h6m-6 4h6M9 8h2"/></>,
  retry: <><path d="M20 7v5h-5"/><path d="M19 12a7 7 0 1 0-2 5"/></>,
  tree: <><circle cx="12" cy="5" r="2"/><circle cx="6" cy="19" r="2"/><circle cx="18" cy="19" r="2"/><path d="M12 7v5m0 0H6v5m6-5h6v5"/></>,
  book: <><path d="M4 4h7a3 3 0 0 1 3 3v13a3 3 0 0 0-3-3H4V4Z"/><path d="M20 4h-3a3 3 0 0 0-3 3v13a3 3 0 0 1 3-3h3V4Z"/></>,
  stop: <rect x="6" y="6" width="12" height="12" rx="1"/>, save: <><path d="M5 3h12l2 2v16H5V3Z"/><path d="M8 3v6h8V3M8 21v-7h8v7"/></>,
  more: <><circle cx="5" cy="12" r="1" fill="currentColor"/><circle cx="12" cy="12" r="1" fill="currentColor"/><circle cx="19" cy="12" r="1" fill="currentColor"/></>,
  check: <path d="m4 12 5 5L20 6"/>, info: <><circle cx="12" cy="12" r="9"/><path d="M12 11v6m0-10h.01"/></>,
  plus: <path d="M12 5v14M5 12h14"/>, back: <path d="m15 18-6-6 6-6"/>,
  copy: <><rect x="8" y="8" width="11" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h2"/></>,
  edit: <><path d="m4 20 4.5-1 10-10-3.5-3.5-10 10L4 20Z"/><path d="m13.5 7 3.5 3.5"/></>,
  target: <><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1" fill="currentColor"/></>,
  warning: <><path d="M12 3 2 21h20L12 3Z"/><path d="M12 9v5m0 3h.01"/></>,
  clock: <><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></>,
  user: <><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></>,
  menu: <path d="M4 7h16M4 12h16M4 17h16"/>,
};

interface IconProps extends SVGProps<SVGSVGElement> { name: IconName; size?: number; }

export function Icon({ name, size = 20, ...props }: IconProps) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props}>
      {paths[name]}
    </svg>
  );
}
