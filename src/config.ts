import type { AppSettings } from './types';
import { ENGINE_PRESETS } from './engine/analysisService';

export const DEFAULT_SETTINGS: AppSettings = {
  engine: { ...ENGINE_PRESETS.standard },
  board: {
    orientation: 'w',
    showCoordinates: true,
    showArrows: true,
    showEvalBar: true,
    showLegalMoves: true,
    showLastMove: true,
    theme: 'green',
    pieceSet: 'staunton',
    animationMs: 180,
  },
  theme: 'dark',
  dailyReviewLimit: 3,
};

export const APP_VERSION = import.meta.env.VITE_RELEASE_VERSION || '1.0.0';
