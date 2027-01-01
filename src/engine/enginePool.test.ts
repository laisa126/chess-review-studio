import { beforeEach, describe, expect, it } from 'vitest';
import { planWorkerCount, StockfishPool, type StockfishClient } from './engineClient';
import type { PositionAnalysis } from '../types';

class FakeClient {
  static created = 0;
  static destroyedCount = 0;
  static active = 0;
  static maxConcurrent = 0;

  destroyed = false;

  constructor() {
    FakeClient.created += 1;
  }

  async analyzePosition(): Promise<PositionAnalysis> {
    FakeClient.active += 1;
    FakeClient.maxConcurrent = Math.max(FakeClient.maxConcurrent, FakeClient.active);
    await new Promise((resolve) => setTimeout(resolve, 20));
    FakeClient.active -= 1;
    return { depth: 12 } as PositionAnalysis;
  }

  newGame(): void {}
  async stop(): Promise<void> {}
  workerCount(): number {
    return 1;
  }
  destroy(): void {
    this.destroyed = true;
    FakeClient.destroyedCount += 1;
  }
}

function makePool(size: number): StockfishPool {
  return new StockfishPool(() => new FakeClient() as unknown as StockfishClient, size);
}

const config = { preset: 'standard', depth: 15, timeMs: 0, multiPv: 3, hashMb: 32, threads: 0 } as const;

describe('planWorkerCount', () => {
  it('honours explicit choices and clamps them to 1..6', () => {
    expect(planWorkerCount(1, 8, false)).toBe(1);
    expect(planWorkerCount(2, 8, false)).toBe(2);
    expect(planWorkerCount(99, 8, false)).toBe(6);
  });

  it('auto-scales with cores and stays gentler on touch devices', () => {
    expect(planWorkerCount(0, 8, false)).toBe(6);
    expect(planWorkerCount(0, 3, false)).toBe(3);
    expect(planWorkerCount(0, 2, false)).toBe(2);
    expect(planWorkerCount(0, 8, true)).toBe(2);
    expect(planWorkerCount(0, 0, false)).toBe(2);
  });
});

describe('StockfishPool', () => {
  beforeEach(() => {
    FakeClient.created = 0;
    FakeClient.destroyedCount = 0;
    FakeClient.active = 0;
    FakeClient.maxConcurrent = 0;
  });

  it('never exceeds its worker count under concurrent load', async () => {
    const pool = makePool(2);
    const results = await Promise.all(
      Array.from({ length: 6 }, () => pool.analyzePosition('fen', config)),
    );
    expect(results).toHaveLength(6);
    expect(FakeClient.maxConcurrent).toBeLessThanOrEqual(2);
    expect(FakeClient.created).toBeLessThanOrEqual(2);
    pool.destroy();
  });

  it('reuses a single client for sequential work', async () => {
    const pool = makePool(4);
    await pool.analyzePosition('fen', config);
    await pool.analyzePosition('fen', config);
    await pool.analyzePosition('fen', config);
    expect(FakeClient.created).toBe(1);
    pool.destroy();
  });

  it('destroys idle extras when shrunk', async () => {
    const pool = makePool(3);
    await Promise.all([
      pool.analyzePosition('fen', config),
      pool.analyzePosition('fen', config),
      pool.analyzePosition('fen', config),
    ]);
    expect(FakeClient.created).toBe(3);
    pool.setSize(1);
    expect(FakeClient.destroyedCount).toBe(2);
    await pool.analyzePosition('fen', config);
    expect(FakeClient.created).toBe(3);
    pool.destroy();
  });

  it('reports its configured worker count for scan budgeting', () => {
    expect(makePool(4).workerCount()).toBe(4);
    const pool = makePool(4);
    pool.setSize(2);
    expect(pool.workerCount()).toBe(2);
  });
});
