import { NODE_NAMES, NODES, ROUND_MS, activeThreats, isRevealed } from "./sim.js";
const BG = '#0a0e17';
const LANE = '#1b2435';
const NODE = '#16203a';
const EDGE = '#2f3d5c';
const MINE = '#49c8ff';
const WARN = '#ffb347';
const HOT = '#ff5864';
const TEXT = '#e8eefc';
const DIM = '#7c89a6';
/** Node centres on a 1000x640 stage, scaled to the canvas. */
const POS = { 0: [250, 190], 1: [750, 190], 2: [500, 520] };
function ring(c, x, y, r, frac, col, w) {
    c.beginPath();
    c.arc(x, y, r, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * Math.min(frac, 1));
    c.strokeStyle = col;
    c.lineWidth = w;
    c.lineCap = 'round';
    c.stroke();
}
export function draw(c, s, w, h) {
    const k = Math.min(w / 1000, h / 640);
    const ox = (w - 1000 * k) / 2;
    const oy = (h - 640 * k) / 2;
    c.save();
    c.fillStyle = BG;
    c.fillRect(0, 0, w, h);
    c.translate(ox, oy);
    c.scale(k, k);
    for (const [a, b] of [[0, 1], [1, 2], [2, 0]]) {
        c.beginPath();
        c.moveTo(...POS[a]);
        c.lineTo(...POS[b]);
        c.strokeStyle = LANE;
        c.lineWidth = 10;
        c.stroke();
    }
    const live = activeThreats(s);
    for (const n of NODES) {
        const [x, y] = POS[n];
        const th = live.find((t) => t.node === n);
        c.beginPath();
        c.arc(x, y, 62, 0, Math.PI * 2);
        c.fillStyle = NODE;
        c.fill();
        c.strokeStyle = EDGE;
        c.lineWidth = 3;
        c.stroke();
        if (th) {
            const seen = isRevealed(s, th);
            const frac = (s.t - th.bornT) / (th.resolveT - th.bornT);
            if (seen) {
                const urgent = th.resolveT - s.t < 1600;
                ring(c, x, y, 78, frac, urgent ? HOT : WARN, 9);
                c.fillStyle = urgent ? HOT : WARN;
                c.font = '600 22px ui-sans-serif, system-ui, sans-serif';
                c.textAlign = 'center';
                c.fillText(`+${th.value}`, x, y + 8);
            }
            else {
                c.fillStyle = DIM;
                c.font = '600 30px ui-sans-serif, system-ui, sans-serif';
                c.textAlign = 'center';
                c.fillText('?', x, y + 11);
            }
        }
        c.fillStyle = th ? TEXT : DIM;
        c.font = '600 17px ui-sans-serif, system-ui, sans-serif';
        c.textAlign = 'center';
        c.fillText(NODE_NAMES[n], x, y + 100);
        c.fillStyle = DIM;
        c.font = '13px ui-monospace, monospace';
        c.fillText(`[${n + 1}]`, x, y + 122);
    }
    // The squad: a single token, because this is about where five people are,
    // not about aiming.
    let sx, sy;
    if (s.travel) {
        const p = (s.t - s.travel.startT) / (s.travel.arriveT - s.travel.startT);
        const [ax, ay] = POS[s.travel.from];
        const [bx, by] = POS[s.travel.to];
        sx = ax + (bx - ax) * p;
        sy = ay + (by - ay) * p;
        c.beginPath();
        c.moveTo(ax, ay);
        c.lineTo(sx, sy);
        c.strokeStyle = MINE;
        c.lineWidth = 5;
        c.setLineDash([12, 10]);
        c.stroke();
        c.setLineDash([]);
    }
    else {
        [sx, sy] = POS[s.at];
    }
    c.beginPath();
    c.arc(sx, sy, 20, 0, Math.PI * 2);
    c.fillStyle = MINE;
    c.fill();
    c.strokeStyle = '#bfe9ff';
    c.lineWidth = 3;
    c.stroke();
    // Clock
    const left = Math.max(0, ROUND_MS - s.t);
    c.fillStyle = TEXT;
    c.font = '700 44px ui-monospace, monospace';
    c.textAlign = 'center';
    c.fillText((left / 1000).toFixed(1), 500, 68);
    ring(c, 500, 54, 0, 0, LANE, 1);
    c.restore();
}
