import { useId } from 'react';
import { CLASSIFICATION_META } from '../chess/classification';
import type { Classification } from '../types';

const STAR_POINTS = Array.from({ length: 10 }, (_, i) => {
  const radius = i % 2 === 0 ? 34 : 16.5;
  const angle = ((-90 + i * 36) * Math.PI) / 180;
  return `${(50 + radius * Math.cos(angle)).toFixed(1)},${(52 + radius * Math.sin(angle)).toFixed(1)}`;
}).join(' ');

const PUNCTUATION: Partial<Record<Classification, string>> = {
  brilliant: '!!',
  great: '!',
  tricky: '!?',
  inaccuracy: '?!',
  mistake: '?',
  blunder: '??',
  none: '·',
};

interface ClassificationIconProps {
  classification: Classification;
  size?: number;
  className?: string;
}

/**
 * Official-style classification badge (the published Chess.com icon
 * set): glossy coloured disc, white glyph, soft drop shadow. Drawn as
 * SVG shapes/text here so it stays sharp at every size; the Android
 * app renders the same glyphs natively in Compose.
 */
export function ClassificationIcon({ classification, size = 26, className }: ClassificationIconProps) {
  const meta = CLASSIFICATION_META[classification];
  const clipId = `ci-${useId().replace(/[^a-zA-Z0-9]/g, '')}`;
  const punctuation = PUNCTUATION[classification];

  const glyph = (paint: string) => {
    switch (classification) {
      case 'best':
        return <polygon points={STAR_POINTS} fill={paint} stroke={paint} strokeWidth={4} strokeLinejoin="round" />;
      case 'excellent':
        return (
          <g fill={paint}>
            <rect x={13} y={42} width={13} height={31} rx={4} />
            <path d="M31 73 V45 C31 41 33 38 36 35 L44 27 C47 21 49 15 53 11 C57 7 63 9 65 14 C67 19 65 25 63 31 L61 36 H78 C85 36 89 40 89 46 C89 50 87 52 85 54 C89 55 91 58 90 63 C89 69 85 73 79 73 Z" />
          </g>
        );
      case 'good':
        return <polygon points="12,52 24,40 42,58 73,27 85,39 43,81" fill={paint} />;
      case 'book':
        return (
          <g fill={paint}>
            <path d="M48 31 C41 23 29 21 19 25 V73 C29 69 41 71 48 79 Z" />
            <path d="M52 31 C59 23 71 21 81 25 V73 C71 69 59 71 52 79 Z" />
          </g>
        );
      case 'forced':
        return <polygon points="16,38 55,38 55,20 85,50 55,80 55,62 16,62" fill={paint} />;
      case 'miss':
        return (
          <path
            d="M28 28 L72 72 M72 28 L28 72"
            fill="none"
            stroke={paint}
            strokeWidth={15}
            strokeLinecap="butt"
          />
        );
      default:
        return (
          <text
            x={50}
            y={53}
            textAnchor="middle"
            dominantBaseline="central"
            fill={paint}
            fontSize={punctuation && punctuation.length > 1 ? 42 : 54}
            fontWeight={900}
            letterSpacing={punctuation && punctuation.length > 1 ? -2 : 0}
          >
            {punctuation ?? meta.symbol}
          </text>
        );
    }
  };

  return (
    <svg
      className={`classification-icon${className ? ` ${className}` : ''}`}
      width={size}
      height={size}
      viewBox="0 0 100 100"
      role="img"
      aria-label={meta.label}
      style={{ flex: 'none', display: 'block' }}
    >
      <title>{meta.label}</title>
      <defs>
        <clipPath id={clipId}>
          <circle cx={50} cy={50} r={49.5} />
        </clipPath>
      </defs>
      <circle cx={50} cy={50} r={49.5} fill={meta.color} />
      <g clipPath={`url(#${clipId})`}>
        <rect x={44} y={-60} width={34} height={220} fill="#ffffff" opacity={0.1} transform="rotate(-28 50 50)" />
        <rect x={82} y={-60} width={16} height={220} fill="#ffffff" opacity={0.06} transform="rotate(-28 50 50)" />
        <rect x={0} y={0} width={100} height={50} fill="#ffffff" opacity={0.1} />
        <rect x={0} y={58} width={100} height={42} fill="#000000" opacity={0.08} />
      </g>
      <path d="M11 41 A42 42 0 0 1 41 11" fill="none" stroke="#ffffff" strokeOpacity={0.35} strokeWidth={4} strokeLinecap="round" />
      <path d="M82 77 A42 42 0 0 1 18 77" fill="none" stroke="#000000" strokeOpacity={0.18} strokeWidth={4} strokeLinecap="round" />
      <g transform="translate(2.2 2.8)" opacity={0.18}>
        {glyph('#000000')}
      </g>
      {glyph('#ffffff')}
    </svg>
  );
}
