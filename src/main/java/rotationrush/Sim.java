package rotationrush;

import java.util.ArrayList;
import java.util.List;

/**
 * Rotation Rush: the whole game, with no reference to Swing or any clock.
 *
 * <p>Keeping the rules free of the UI is what makes them testable. Every check in
 * {@code SimTest} drives this class directly, with no window on screen.
 */
public final class Sim {

    public static final int NODES = 3;
    public static final String[] NODE_NAMES = {"ALPHA", "BRAVO", "CARRIER"};

    /** Travel time between any two nodes. Rotating is the cost you budget for. */
    public static final double TRAVEL_MS = 2600;
    public static final double ROUND_MS = 60_000;
    public static final int START_LIVES = 3;

    /** A threat resolves at {@link #resolveT}. Be standing there by then, or concede it. */
    public static final class Threat {
        public final int node;
        public final double bornT;
        public final double resolveT;
        public final int value;
        public boolean cleared;
        public boolean conceded;

        Threat(int node, double bornT, double resolveT, int value) {
            this.node = node;
            this.bornT = bornT;
            this.resolveT = resolveT;
            this.value = value;
        }

        public boolean live() {
            return !cleared && !conceded;
        }
    }

    public static final class Travel {
        public final int from, to;
        public final double startT, arriveT;

        Travel(int from, int to, double startT, double arriveT) {
            this.from = from;
            this.to = to;
            this.startT = startT;
            this.arriveT = arriveT;
        }
    }

    public double t;
    public int at;
    public Travel travel;
    public final List<Threat> threats = new ArrayList<>();
    public long score;
    public int combo = 1;
    public int lives = START_LIVES;
    public int cleared;
    public int conceded;
    public boolean over;

    private double nextSpawnT = 1200;
    private final Rng rng;

    public Sim(long seed) {
        this.rng = new Rng(seed);
    }

    public List<Threat> live() {
        List<Threat> out = new ArrayList<>();
        for (Threat th : threats) {
            if (th.live()) out.add(th);
        }
        return out;
    }

    /**
     * Vision: you see threats where you stand and where you are heading. Anywhere else
     * is a guess until it is nearly too late, which is the read the game is about.
     */
    public boolean isRevealed(Threat th) {
        if (th.node == at && travel == null) return true;
        if (travel != null && (th.node == travel.to || th.node == travel.from)) return true;
        return th.resolveT - t <= 1500;
    }

    /** Order a rotation. Refused mid-flight: committing is the point. */
    public boolean order(int to) {
        if (over || travel != null || to == at || to < 0 || to >= NODES) return false;
        travel = new Travel(at, to, t, t + TRAVEL_MS);
        return true;
    }

    private void spawn() {
        boolean[] taken = new boolean[NODES];
        for (Threat th : live()) taken[th.node] = true;
        List<Integer> free = new ArrayList<>();
        for (int n = 0; n < NODES; n++) {
            if (!taken[n]) free.add(n);
        }
        if (free.isEmpty()) return;
        int node = free.get((int) (rng.next() * free.size()));
        // Later threats arrive faster, so the round builds towards the horn.
        double urgency = 1 - Math.min(t / ROUND_MS, 1) * 0.35;
        double window = (3600 + rng.next() * 2600) * urgency;
        threats.add(new Threat(node, t, t + window, 100 + (int) (rng.next() * 3) * 50));
    }

    private void arrive() {
        at = travel.to;
        travel = null;
        for (Threat th : live()) {
            if (th.node != at) continue;
            th.cleared = true;
            cleared++;
            // Arriving with time to spare pays double: anticipation over reaction.
            int bonus = (th.resolveT - t) > 1500 ? 2 : 1;
            score += (long) th.value * combo * bonus;
            combo++;
        }
    }

    /**
     * Advance the game by {@code dtMs}.
     *
     * <p>This steps to the next event rather than in fixed slices, so one long frame
     * scores exactly as many short ones would. Ticking in slices could step straight
     * over a threat and silently fail to charge a life for it.
     */
    public Sim step(double dtMs) {
        if (over) return this;
        double end = t + dtMs;

        while (t < end) {
            double next = end;
            // The horn is an event in its own right. Without it the clock can jump
            // past the end of the round to a threat resolving later, and a life is
            // lost after time has expired.
            if (ROUND_MS > t) next = Math.min(next, ROUND_MS);
            if (travel != null && travel.arriveT > t) next = Math.min(next, travel.arriveT);
            if (nextSpawnT > t) next = Math.min(next, nextSpawnT);
            for (Threat th : live()) {
                if (th.resolveT > t) next = Math.min(next, th.resolveT);
            }
            t = Math.min(next, end);

            if (travel != null && t >= travel.arriveT) arrive();

            for (Threat th : live()) {
                if (t < th.resolveT) continue;
                if (th.node == at && travel == null) {
                    th.cleared = true;
                    cleared++;
                    score += (long) th.value * combo;
                    combo++;
                } else {
                    th.conceded = true;
                    conceded++;
                    lives--;
                    combo = 1;
                }
            }

            if (t >= nextSpawnT && t < ROUND_MS) {
                spawn();
                nextSpawnT = t + 2200 + rng.next() * 2200;
            }

            if (lives <= 0 || t >= ROUND_MS) {
                over = true;
                return this;
            }
        }
        return this;
    }

    /** Deterministic RNG, so a seed replays exactly and a test can assert a round. */
    static final class Rng {
        private long a;

        Rng(long seed) {
            this.a = seed & 0xffffffffL;
        }

        double next() {
            a = (a + 0x6d2b79f5L) & 0xffffffffL;
            long t = a;
            t = ((t ^ (t >>> 15)) * (1L | t)) & 0xffffffffL;
            t = (t + (((t ^ (t >>> 7)) * (61L | t)) & 0xffffffffL)) & 0xffffffffL;
            t ^= t >>> 14;
            return (t & 0xffffffffL) / 4294967296.0;
        }
    }
}
