import type { AiCoachSettings, AppSettings } from './types';

export const DEFAULT_AI_COACH: AiCoachSettings = {
  enabled: false,
  baseUrl: 'https://api.openai.com/v1',
  apiKey: '',
  model: 'gpt-4o-mini',
};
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
  aiCoach: { ...DEFAULT_AI_COACH },
};

export const APP_VERSION = import.meta.env.VITE_RELEASE_VERSION || '1.0.0';
