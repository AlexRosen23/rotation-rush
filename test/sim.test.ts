import { test } from 'node:test';
import assert from 'node:assert/strict';
import {
  newGame, step, order, activeThreats, isRevealed,
  TRAVEL_MS, ROUND_MS, START_LIVES, type NodeId,
} from '../src/sim.ts';

test('a seed replays exactly', () => {
  const run = () => { const s = newGame(42); step(s, ROUND_MS); return [s.score, s.conceded, s.t]; };
  assert.deepEqual(run(), run());
});

test('different seeds give different rounds', () => {
  const a = newGame(1); step(a, 20_000);
  const b = newGame(2); step(b, 20_000);
  assert.notDeepEqual(a.threats.map((t) => [t.node, t.resolveT]), b.threats.map((t) => [t.node, t.resolveT]));
});

test('rotating takes the full travel time', () => {
  const s = newGame(7);
  const target: NodeId = 1;
  assert.ok(order(s, target));
  step(s, TRAVEL_MS - 1);
  assert.equal(s.at, 0, 'still in transit just before arrival');
  step(s, 2);
  assert.equal(s.at, target);
  assert.equal(s.travel, null);
});

test('an order is refused while already rotating', () => {
  const s = newGame(7);
  assert.ok(order(s, 1));
  assert.equal(order(s, 2), false, 'cannot change your mind mid-rotation');
});

test('conceding a threat costs a life and resets the combo', () => {
  const s = newGame(3);
  s.combo = 5;
  s.threats.push({ node: 2, bornT: 0, resolveT: 500, value: 100, cleared: false, conceded: false });
  s.at = 0;
  step(s, 600);
  assert.equal(s.lives, START_LIVES - 1);
  assert.equal(s.combo, 1);
  assert.equal(s.conceded, 1);
});

test('arriving early pays double, arriving at the wire does not', () => {
  const early = newGame(5);
  early.threats.push({ node: 1, bornT: 0, resolveT: 9000, value: 100, cleared: false, conceded: false });
  order(early, 1); step(early, TRAVEL_MS + 10);

  const late = newGame(5);
  late.threats.push({ node: 1, bornT: 0, resolveT: TRAVEL_MS + 500, value: 100, cleared: false, conceded: false });
  order(late, 1); step(late, TRAVEL_MS + 10);

  assert.equal(early.score, 200, 'early clear doubles');
  assert.equal(late.score, 100, 'scraping in does not');
});

test('a long frame still resolves every event in order', () => {
  // One 30s step must score the same as many small ones, or a slow frame
  // would silently swallow a concede.
  const big = newGame(11); step(big, 30_000);
  const small = newGame(11); for (let i = 0; i < 1800; i++) step(small, 1000 / 60);
  assert.equal(big.conceded, small.conceded);
  assert.equal(big.score, small.score);
});

test('the round ends on time', () => {
  const s = newGame(9);
  s.lives = 99;
  step(s, ROUND_MS + 5000);
  assert.ok(s.over);
  assert.ok(s.t <= ROUND_MS + 1);
});

test('vision covers where you stand and where you are going', () => {
  const s = newGame(13);
  const far = { node: 2 as NodeId, bornT: 0, resolveT: 30_000, value: 100, cleared: false, conceded: false };
  s.at = 0;
  assert.equal(isRevealed(s, far), false, 'a distant quiet node stays dark');
  order(s, 2);
  assert.equal(isRevealed(s, far), true, 'rotating towards it reveals it');
});

test('a threat you cannot see is still revealed just before it lands', () => {
  const s = newGame(17);
  s.at = 0;
  const soon = { node: 2 as NodeId, bornT: 0, resolveT: 1000, value: 100, cleared: false, conceded: false };
  assert.equal(isRevealed(s, soon), true);
});

test('no two live threats share a node', () => {
  const s = newGame(23);
  for (let i = 0; i < 600; i++) {
    step(s, 100);
    const nodes = activeThreats(s).map((t) => t.node);
    assert.equal(new Set(nodes).size, nodes.length);
    if (s.over) break;
  }
});
