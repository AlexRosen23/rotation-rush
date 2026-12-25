package rotationrush;

import java.util.ArrayList;
import java.util.List;

/** A greedy reference player, used to record footage and to measure balance. */
public final class Bot {

    /** What the player has seen. A ping is information you keep, not a state you read. */
    private final List<Sim.Threat> seen = new ArrayList<>();

    /** Call once per frame before stepping the simulation. */
    public void play(Sim s) {
        for (Sim.Threat th : s.live()) {
            if (s.isRevealed(th) && !containsSame(th)) seen.add(th);
        }
        if (s.travel != null) return;
        List<Sim.Threat> live = s.live();
        for (Sim.Threat th : live) {
            if (th.node == s.at && s.isRevealed(th)) return;   // hold what you have
        }
        Sim.Threat best = null;
        for (Sim.Threat th : live) {
            if (th.node == s.at || !containsSame(th)) continue;
            if (th.resolveT - s.t < Sim.TRAVEL_MS + 60) continue;   // unreachable
            if (best == null || th.resolveT < best.resolveT
                    || (th.resolveT == best.resolveT && th.value > best.value)) {
                best = th;
            }
        }
        if (best != null) s.order(best.node);
    }

    private boolean containsSame(Sim.Threat th) {
        for (Sim.Threat k : seen) {
            if (k == th) return true;
        }
        return false;
    }
}
