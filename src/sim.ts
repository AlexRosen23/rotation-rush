/** Rotation Rush - the whole game, with no reference to a canvas or the DOM.
 *
 *  Keeping the rules pure is what makes them testable: every assertion in
 *  test/sim.test.ts drives this file directly, with no browser involved.
 */
import { mulberry32 } from './rng.ts';

export type NodeId = 0 | 1 | 2;
export const NODES: NodeId[] = [0, 1, 2];
export const NODE_NAMES = ['ALPHA', 'BRAVO', 'CARRIER'] as const;

/** Travel time in ms between any two nodes. Rotating is the cost you budget. */
export const TRAVEL_MS = 2600;
export const ROUND_MS = 60_000;
export const START_LIVES = 3;

/** A threat resolves at resolveT. Be standing there by then, or concede it. */
export interface Threat {
  node: NodeId;
  bornT: number;
  resolveT: number;
  value: number;
  cleared: boolean;
  conceded: boolean;
}

export interface Travel { from: NodeId; to: NodeId; startT: number; arriveT: number; }

export interface State {
  t: number;
  at: NodeId;
  travel: Travel | null;
  threats: Threat[];
  score: number;
  combo: number;
  lives: number;
  cleared: number;
  conceded: number;
  nextSpawnT: number;
  rand: () => number;
  over: boolean;
}

export function newGame(seed = 1): State {
  return {
    t: 0, at: 0, travel: null, threats: [], score: 0, combo: 1,
    lives: START_LIVES, cleared: 0, conceded: 0,
    nextSpawnT: 1200, rand: mulberry32(seed), over: false,
  };
}

/** Vision: you see threats where you stand and where you are heading. Anywhere
 *  else is a guess until it is nearly too late - that is the read the game is
 *  actually about. */
export function isRevealed(s: State, th: Threat): boolean {
  if (th.node === s.at && !s.travel) return true;
  if (s.travel && (th.node === s.travel.to || th.node === s.travel.from)) return true;
  return th.resolveT - s.t <= 1500;
}

export function activeThreats(s: State): Threat[] {
  return s.threats.filter((th) => !th.cleared && !th.conceded);
}

/** Order a rotation. Ignored mid-flight: committing is the point. */
export function order(s: State, to: NodeId): boolean {
  if (s.over || s.travel || to === s.at) return false;
  s.travel = { from: s.at, to, startT: s.t, arriveT: s.t + TRAVEL_MS };
  return true;
}

function spawn(s: State): void {
  const occupied = new Set(activeThreats(s).map((th) => th.node));
  const free = NODES.filter((n) => !occupied.has(n));
  if (free.length === 0) return;
  const node = free[Math.floor(s.rand() * free.length)];
  // Later threats are worth more and arrive faster, so the round builds.
  const urgency = 1 - Math.min(s.t / ROUND_MS, 1) * 0.35;
  const window = (3600 + s.rand() * 2600) * urgency;
  s.threats.push({
    node, bornT: s.t, resolveT: s.t + window,
    value: 100 + Math.floor(s.rand() * 3) * 50,
    cleared: false, conceded: false,
  });
}

function arrive(s: State): void {
  const t = s.travel!;
  s.at = t.to;
  s.travel = null;
  for (const th of activeThreats(s)) {
    if (th.node !== s.at) continue;
    th.cleared = true;
    s.cleared += 1;
    // Arriving with time to spare is worth more: anticipation over reaction.
    const early = Math.max(0, th.resolveT - s.t);
    const bonus = early > 1500 ? 2 : 1;
    s.score += th.value * s.combo * bonus;
    s.combo += 1;
  }
}

export function step(s: State, dtMs: number): State {
  if (s.over) return s;
  const end = s.t + dtMs;

  while (s.t < end) {
    // Advance to the next thing that actually happens, so no event is skipped
    // when a frame runs long - a dropped concede would be a scoring bug.
    // ROUND_MS is an event in its own right: without it the clock can jump
    // past the horn to a threat resolving later, and you lose a life after
    // time has expired.
    const events: number[] = [end];
    if (ROUND_MS > s.t) events.push(ROUND_MS);
    if (s.travel) events.push(s.travel.arriveT);
    if (s.nextSpawnT > s.t) events.push(s.nextSpawnT);
    for (const th of activeThreats(s)) events.push(th.resolveT);
    const next = Math.min(...events.filter((e) => e > s.t));
    s.t = Math.min(next, end);

    if (s.travel && s.t >= s.travel.arriveT) arrive(s);

    for (const th of activeThreats(s)) {
      if (s.t >= th.resolveT) {
        if (th.node === s.at && !s.travel) {
          th.cleared = true; s.cleared += 1;
          s.score += th.value * s.combo; s.combo += 1;
        } else {
          th.conceded = true; s.conceded += 1;
          s.lives -= 1; s.combo = 1;
        }
      }
    }

    if (s.t >= s.nextSpawnT && s.t < ROUND_MS) {
      spawn(s);
      s.nextSpawnT = s.t + 2200 + s.rand() * 2200;
    }

    if (s.lives <= 0 || s.t >= ROUND_MS) { s.over = true; return s; }
  }
  return s;
}
