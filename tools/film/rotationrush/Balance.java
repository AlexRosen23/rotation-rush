package rotationrush;

import java.util.Arrays;

/**
 * Plays many rounds headlessly to check the game is winnable by a competent
 * player and not winnable by doing nothing. Balance should be measured, not
 * guessed at from one playthrough.
 */
public final class Balance {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        run("greedy", runs, true);
        run("idle", runs, false);
    }

    private static void run(String name, int runs, boolean active) {
        int survived = 0;
        long[] scores = new long[runs];
        double[] ends = new double[runs];
        for (int i = 0; i < runs; i++) {
            Sim s = new Sim(i * 7919L + 13);
            Bot bot = new Bot();
            while (!s.over) {
                if (active) bot.play(s);
                s.step(1000.0 / 60);
            }
            if (s.lives > 0) survived++;
            scores[i] = s.score;
            ends[i] = s.t / 1000;
        }
        Arrays.sort(scores);
        Arrays.sort(ends);
        System.out.printf("%-7s reached the horn %3d%% | median score %,6d (p10 %,d, p90 %,d) | median end %.0fs%n",
                name, survived * 100 / runs, scores[runs / 2], scores[runs / 10],
                scores[runs * 9 / 10], ends[runs / 2]);
    }
}
