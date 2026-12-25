import { draw } from "./render.js";
import { newGame, order, step, ROUND_MS } from "./sim.js";
import { load, save } from "./scores.js";
const canvas = document.getElementById('stage');
const ctx = canvas.getContext('2d');
const hud = document.getElementById('hud');
const overlay = document.getElementById('overlay');
let state = newGame(Date.now() >>> 0);
let running = false;
let last = 0;
function fit() {
    const r = canvas.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.round(r.width * dpr);
    canvas.height = Math.round(r.height * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
}
addEventListener('resize', fit);
function board() {
    const rows = load();
    if (rows.length === 0)
        return '';
    return `<table class="board"><tr><th>#</th><th>Player</th><th>Score</th></tr>${rows
        .map((e, i) => `<tr><td>${i + 1}</td><td>${e.name}</td><td>${e.score.toLocaleString()}</td></tr>`)
        .join('')}</table>`;
}
function showStart() {
    running = false;
    overlay.innerHTML = `
    <div class="card">
      <h1>ROTATION RUSH</h1>
      <p class="tag">Sixty seconds. Three objectives. You cannot be in two places at once.</p>
      <ul class="rules">
        <li>Press <b>1</b>, <b>2</b>, <b>3</b> or click a node to rotate your squad there.</li>
        <li>A rotation takes <b>2.6 seconds</b> and cannot be cancelled. Commit.</li>
        <li>Be standing on a contested node before its ring closes.</li>
        <li>Arrive with time to spare and the clear is worth <b>double</b>.</li>
        <li>You only see pressure where you are and where you are heading.</li>
      </ul>
      <button id="go">Start</button>
      ${board()}
    </div>`;
    document.getElementById('go').addEventListener('click', start);
}
function showEnd() {
    running = false;
    const reason = state.lives <= 0 ? 'Map lost' : "Time";
    overlay.innerHTML = `
    <div class="card">
      <h1>${reason}</h1>
      <p class="score">${state.score.toLocaleString()}</p>
      <p class="tag">${state.cleared} held &middot; ${state.conceded} conceded</p>
      <label>Name <input id="nm" maxlength="10" autocomplete="off" placeholder="ANON"></label>
      <button id="again">Save &amp; play again</button>
      ${board()}
    </div>`;
    const input = document.getElementById('nm');
    input.focus();
    const done = () => { save(input.value, state.score); start(); };
    document.getElementById('again').addEventListener('click', done);
    input.addEventListener('keydown', (e) => { if (e.key === 'Enter')
        done(); });
}
function start() {
    state = newGame(Date.now() >>> 0);
    overlay.innerHTML = '';
    running = true;
    last = performance.now();
    requestAnimationFrame(loop);
}
function loop(now) {
    if (!running)
        return;
    // Cap the delta so an alt-tab does not fast-forward the round.
    const dt = Math.min(now - last, 250);
    last = now;
    step(state, dt);
    draw(ctx, state, canvas.clientWidth, canvas.clientHeight);
    hud.innerHTML = `<span>SCORE <b>${state.score.toLocaleString()}</b></span>
    <span>COMBO <b>x${state.combo}</b></span>
    <span>LIVES <b>${'&#9679;'.repeat(Math.max(0, state.lives))}</b></span>`;
    if (state.over) {
        showEnd();
        return;
    }
    requestAnimationFrame(loop);
}
addEventListener('keydown', (e) => {
    if (!running) {
        if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            start();
        }
        return;
    }
    const n = { '1': 0, '2': 1, '3': 2 }[e.key];
    if (n !== undefined)
        order(state, n);
});
canvas.addEventListener('pointerdown', (e) => {
    if (!running)
        return;
    const r = canvas.getBoundingClientRect();
    const k = Math.min(r.width / 1000, r.height / 640);
    const x = (e.clientX - r.left - (r.width - 1000 * k) / 2) / k;
    const y = (e.clientY - r.top - (r.height - 640 * k) / 2) / k;
    const pos = [[250, 190], [750, 190], [500, 520]];
    pos.forEach(([px, py], i) => { if (Math.hypot(px - x, py - y) < 80)
        order(state, i); });
});
fit();
showStart();
export { ROUND_MS };
