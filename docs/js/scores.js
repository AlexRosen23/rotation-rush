const KEY = 'rotation-rush.scores.v1';
export function load() {
    try {
        const raw = JSON.parse(localStorage.getItem(KEY) ?? '[]');
        if (!Array.isArray(raw))
            return [];
        return raw
            .filter((e) => e && typeof e.name === 'string' && typeof e.score === 'number')
            .sort((a, b) => b.score - a.score)
            .slice(0, 10);
    }
    catch {
        return [];
    }
}
export function save(name, score) {
    const clean = (name || 'ANON').toUpperCase().replace(/[^A-Z0-9 ]/g, '').slice(0, 10) || 'ANON';
    const next = [...load(), { name: clean, score, at: Date.now() }]
        .sort((a, b) => b.score - a.score).slice(0, 10);
    try {
        localStorage.setItem(KEY, JSON.stringify(next));
    }
    catch { /* private mode: play on */ }
    return next;
}
