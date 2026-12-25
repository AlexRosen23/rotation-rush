package rotationrush;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Writes the title and closing stills for the demo video, in the game's own palette. */
public final class Cards {

    private static final int W = 1000, H = 720;

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("cannot make " + dir);

        write(new File(dir, "title.jpg"), new String[][] {
            {"big",  "ROTATION RUSH"},
            {"sub",  "A sixty-second macro game for a booth"},
            {"gap",  ""},
            {"line", "Three objectives. One squad."},
            {"line", "A rotation takes 2.6 seconds and cannot be cancelled."},
            {"gap",  ""},
            {"dim",  "Cloud9 x JetBrains  \u00b7  Category 3: Event Mini Game"},
        });

        write(new File(dir, "end.jpg"), new String[][] {
            {"big",  "ROTATION RUSH"},
            {"sub",  "github.com/AlexRosen23/rotation-rush"},
            {"gap",  ""},
            {"line", "Java 21 and Swing. No third-party libraries."},
            {"line", "Fourteen tests. Balance measured over 300 headless rounds."},
            {"line", "Built with IntelliJ IDEA Community Edition."},
            {"gap",  ""},
            {"dim",  "Written by an AI agent under direction \u00b7 see AI_SHOWCASE.md"},
        });
        System.out.println("wrote title.jpg and end.jpg");
    }

    private static void write(File out, String[][] lines) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Board.BG);
        g.fillRect(0, 0, W, H);

        int total = 0;
        for (String[] l : lines) total += height(l[0]);
        int y = (H - total) / 2 + 30;

        for (String[] l : lines) {
            switch (l[0]) {
                case "big" -> { g.setColor(Board.MINE); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 54)); }
                case "sub" -> { g.setColor(Board.TEXT); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24)); }
                case "dim" -> { g.setColor(Board.DIM); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17)); }
                default -> { g.setColor(new Color(0xb7c2da)); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20)); }
            }
            if (!l[1].isEmpty()) {
                g.drawString(l[1], (W - g.getFontMetrics().stringWidth(l[1])) / 2, y);
            }
            y += height(l[0]);
        }
        g.dispose();
        ImageIO.write(img, "jpg", out);
    }

    private static int height(String kind) {
        return switch (kind) { case "big" -> 78; case "sub" -> 44; case "gap" -> 26; default -> 32; };
    }
}
