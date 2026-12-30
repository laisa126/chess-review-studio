import type { AiCoachSettings, AppSettings } from './types';

export const DEFAULT_AI_COACH: AiCoachSettings = {
  provider: 'pollinations',
  enabled: false,
  baseUrl: 'https://text.pollinations.ai/openai',
  apiKey: '',
  model: 'openai-fast',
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
