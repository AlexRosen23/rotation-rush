/** Booth leaderboard. Local to the machine, which is the point: the queue at
 *  the stand plays against the people who played before them. */
export interface Entry { name: string; score: number; at: number; }
const KEY = 'rotation-rush.scores.v1';

export function load(): Entry[] {
  try {
    const raw = JSON.parse(localStorage.getItem(KEY) ?? '[]');
    if (!Array.isArray(raw)) return [];
    return raw
      .filter((e): e is Entry => e && typeof e.name === 'string' && typeof e.score === 'number')
      .sort((a, b) => b.score - a.score)
      .slice(0, 10);
  } catch { return []; }
}

export function save(name: string, score: number): Entry[] {
  const clean = (name || 'ANON').toUpperCase().replace(/[^A-Z0-9 ]/g, '').slice(0, 10) || 'ANON';
  const next = [...load(), { name: clean, score, at: Date.now() }]
    .sort((a, b) => b.score - a.score).slice(0, 10);
  try { localStorage.setItem(KEY, JSON.stringify(next)); } catch { /* private mode: play on */ }
  return next;
}
