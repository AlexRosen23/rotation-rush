package rotationrush;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Records a round to numbered PNG frames, using the game's own Sim and Board so
 * the footage is the real thing rather than a mock-up. A small greedy bot plays,
 * so the recording shows competent play without a human at the keyboard.
 *
 * Usage: java rotationrush.Film <seed> <outDir>
 */
public final class Film {

    private static final int W = 1000, H = 720, FPS = 30;
    private static final double DT = 1000.0 / FPS;

    /** Captions, shown from the given second of the round. */
    private static final String[][] CAPTIONS = {
        {"0",  "Three objectives. One squad. You cannot be in two places at once."},
        {"7",  "A rotation takes 2.6 seconds and cannot be cancelled."},
        {"15", "A new threat flashes once. After that the node shows only '?'."},
        {"21", "You know it is contested. You no longer know how long you have."},
        {"28", "Arrive with time to spare and the clear is worth double."},
        {"38", "Scrape in at the last instant and it is worth face value."},
        {"46", "Concede a node and you lose a life, and the combo resets."},
        {"54", "Sixty seconds. Then the booth leaderboard."},
    };

    public static void main(String[] args) throws Exception {
        long seed = Long.parseLong(args[0]);
        File dir = new File(args[1]);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("cannot make " + dir);

        Sim[] holder = {new Sim(seed)};
        Board board = new Board(holder);
        board.setSize(W, H - 80);

        Bot bot = new Bot();
        int frame = 0;
        while (!holder[0].over && frame < FPS * 75) {
            Sim s = holder[0];
            bot.play(s);

            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Board.BG);
            g.fillRect(0, 0, W, H);

            g.setColor(Board.MINE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            g.drawString("ROTATION RUSH", 24, 32);
            g.setColor(Board.DIM);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
            String hud = String.format("SCORE %,d     COMBO x%d     LIVES %s",
                    s.score, s.combo, "\u25cf".repeat(Math.max(0, s.lives)));
            g.drawString(hud, W - 24 - g.getFontMetrics().stringWidth(hud), 32);

            Graphics2D bg = (Graphics2D) g.create(0, 48, W, H - 128);
            board.paint(bg);
            bg.dispose();

            String cap = captionAt(s.t);
            if (cap != null) {
                g.setColor(new Color(0xb7c2da));
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 19));
                g.drawString(cap, (W - g.getFontMetrics().stringWidth(cap)) / 2, H - 28);
            }
            g.dispose();

            // JPEG, not PNG: these frames exist for a few seconds on their way into
            // ffmpeg, and PNG compression made recording a 60-second round take
            // ten minutes. The video codec is lossy regardless.
            ImageIO.write(img, "jpg", new File(dir, String.format("f%05d.jpg", frame++)));
            s.step(DT);
        }
        Sim s = holder[0];
        System.out.printf("%d frames  final score=%d cleared=%d conceded=%d lives=%d%n",
                frame, s.score, s.cleared, s.conceded, s.lives);
    }

    private static String captionAt(double t) {
        String cap = null;
        for (String[] c : CAPTIONS) {
            if (t >= Double.parseDouble(c[0]) * 1000) cap = c[1];
        }
        return cap;
    }

}
