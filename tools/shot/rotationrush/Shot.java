package rotationrush;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Renders the board to a PNG without opening a window, so the look can be
 * checked in a terminal and the README's screenshots are reproducible.
 *
 * Usage: java -Djava.awt.headless=true rotationrush.Shot <seed> <ms> <out.png> [orders]
 * where orders is like "3000:1,9000:2" - at 3000ms rotate to node 1, and so on.
 */
public final class Shot {
    public static void main(String[] args) throws Exception {
        long seed = Long.parseLong(args[0]);
        double ms = Double.parseDouble(args[1]);
        File out = new File(args[2]);

        Sim[] holder = {new Sim(seed)};
        double now = 0;
        if (args.length > 3 && !args[3].isBlank()) {
            for (String pair : args[3].split(",")) {
                String[] kv = pair.split(":");
                double at = Double.parseDouble(kv[0]);
                if (at > ms) break;
                holder[0].step(at - now);
                now = at;
                holder[0].order(Integer.parseInt(kv[1]));
            }
        }
        holder[0].step(ms - now);

        Board board = new Board(holder);
        board.setSize(1000, 640);
        BufferedImage img = new BufferedImage(1000, 640, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        board.paint(g);
        g.dispose();
        ImageIO.write(img, "png", out);
        Sim s = holder[0];
        System.out.printf("%s  t=%.0fms score=%d combo=%d lives=%d live-threats=%d%n",
                out.getName(), s.t, s.score, s.combo, s.lives, s.live().size());
    }
}
