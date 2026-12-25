package rotationrush;

import java.util.ArrayList;
import java.util.List;

/**
 * Tests for the game rules. Deliberately dependency-free: the whole entry builds
 * and verifies with the JDK alone, so a judge needs nothing but Java to check it.
 */
public final class SimTest {

    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) {
        check("a seed replays exactly", () -> {
            long[] a = play(42);
            long[] b = play(42);
            eq(a[0], b[0], "score");
            eq(a[1], b[1], "conceded");
        });

        check("different seeds give different rounds", () -> {
            Sim a = new Sim(1).step(20_000);
            Sim b = new Sim(2).step(20_000);
            boolean same = a.threats.size() == b.threats.size();
            if (same) {
                for (int i = 0; i < a.threats.size(); i++) {
                    if (a.threats.get(i).node != b.threats.get(i).node
                            || a.threats.get(i).resolveT != b.threats.get(i).resolveT) {
                        same = false;
                        break;
                    }
                }
            }
            yes(!same, "two seeds produced identical rounds");
        });

        check("rotating takes the full travel time", () -> {
            Sim s = new Sim(7);
            yes(s.order(1), "order refused");
            s.step(Sim.TRAVEL_MS - 1);
            eq(s.at, 0, "arrived early");
            s.step(2);
            eq(s.at, 1, "did not arrive");
            yes(s.travel == null, "still travelling");
        });

        check("an order is refused while already rotating", () -> {
            Sim s = new Sim(7);
            yes(s.order(1), "first order refused");
            yes(!s.order(2), "changed its mind mid-rotation");
        });

        check("conceding costs a life and resets the combo", () -> {
            Sim s = new Sim(3);
            s.combo = 5;
            s.threats.add(threat(2, 500, 100));
            s.step(600);
            eq(s.lives, Sim.START_LIVES - 1, "lives");
            eq(s.combo, 1, "combo");
            eq(s.conceded, 1, "conceded");
        });

        check("arriving early pays double, arriving at the wire does not", () -> {
            Sim early = new Sim(5);
            early.threats.add(threat(1, 9000, 100));
            early.order(1);
            early.step(Sim.TRAVEL_MS + 10);
            eq(early.score, 200, "early clear should double");

            Sim late = new Sim(5);
            late.threats.add(threat(1, Sim.TRAVEL_MS + 500, 100));
            late.order(1);
            late.step(Sim.TRAVEL_MS + 10);
            eq(late.score, 100, "scraping in should not double");
        });

        check("a long frame resolves every event in order", () -> {
            Sim big = new Sim(11).step(30_000);
            Sim small = new Sim(11);
            for (int i = 0; i < 1800; i++) small.step(1000.0 / 60);
            eq(big.conceded, small.conceded, "conceded differs between frame rates");
            eq(big.score, small.score, "score differs between frame rates");
        });

        check("the round ends on time and not after it", () -> {
            Sim s = new Sim(9);
            s.lives = 99;
            s.step(Sim.ROUND_MS + 5000);
            yes(s.over, "round did not end");
            yes(s.t <= Sim.ROUND_MS + 1, "clock ran past the horn: " + s.t);
        });

        check("vision covers where you stand and where you are going", () -> {
            Sim s = new Sim(13);
            s.t = 9000;
            Sim.Threat far = born(2, 1000, 30_000, 100);
            yes(!s.isRevealed(far), "a distant quiet node should stay dark");
            s.order(2);
            yes(s.isRevealed(far), "rotating towards it should reveal it");
        });

        check("a new threat pings, then the node goes dark", () -> {
            Sim s = new Sim(13);
            s.t = 1000;
            Sim.Threat far = born(2, 1000, 30_000, 100);
            yes(s.isRevealed(far), "a threat should announce itself when it starts");
            s.t = 1000 + Sim.PING_MS + 1;
            yes(!s.isRevealed(far), "the ping should not last");
        });

        check("a ping leaves time to cross the map", () -> {
            // Without this the game cannot be played, only guessed at.
            Sim s = new Sim(2);
            for (int i = 0; i < 1200 && !s.over; i++) {
                s.step(50);
                for (Sim.Threat th : s.live()) {
                    if (th.bornT != s.t) continue;
                    yes(th.resolveT - th.bornT >= Sim.TRAVEL_MS + Sim.PING_MS,
                            "a threat was unreachable from the moment it appeared");
                }
            }
        });

        check("an unseen threat is revealed just before it lands", () ->
                yes(new Sim(17).isRevealed(threat(2, 1000, 100)), "late reveal failed"));

        check("no two live threats share a node", () -> {
            Sim s = new Sim(23);
            for (int i = 0; i < 600 && !s.over; i++) {
                s.step(100);
                boolean[] seen = new boolean[Sim.NODES];
                for (Sim.Threat th : s.live()) {
                    yes(!seen[th.node], "two threats on one node");
                    seen[th.node] = true;
                }
            }
        });

        check("a dead game ignores further input", () -> {
            Sim s = new Sim(31);
            s.lives = 0;
            s.step(1);
            yes(s.over, "should be over");
            yes(!s.order(1), "accepted an order after the game ended");
        });

        System.out.printf("%n%d passed, %d failed%n", passed, failures.size());
        for (String f : failures) System.out.println("  FAILED: " + f);
        if (!failures.isEmpty()) System.exit(1);
    }

    private static long[] play(long seed) {
        Sim s = new Sim(seed).step(Sim.ROUND_MS);
        return new long[] {s.score, s.conceded};
    }

    private static Sim.Threat threat(int node, double resolveT, int value) {
        return new Sim.Threat(node, 0, resolveT, value);
    }

    private static Sim.Threat born(int node, double bornT, double resolveT, int value) {
        return new Sim.Threat(node, bornT, resolveT, value);
    }

    private interface Case { void run() throws Exception; }

    private static void check(String name, Case c) {
        try {
            c.run();
            passed++;
            System.out.println("  ok  " + name);
        } catch (Throwable e) {
            failures.add(name + " - " + e.getMessage());
            System.out.println("  FAIL " + name + " - " + e.getMessage());
        }
    }

    private static void eq(long a, long b, String what) {
        if (a != b) throw new AssertionError(what + ": " + a + " != " + b);
    }

    private static void yes(boolean b, String what) {
        if (!b) throw new AssertionError(what);
    }
}
