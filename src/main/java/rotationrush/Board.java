package rotationrush;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;

/** Draws a {@link Sim} onto a panel. Reads the game state; never changes it. */
final class Board extends JPanel {

    private static final long serialVersionUID = 1L;

    static final Color BG = new Color(0x0a0e17);
    static final Color LANE = new Color(0x1b2435);
    static final Color NODE = new Color(0x16203a);
    static final Color EDGE = new Color(0x2f3d5c);
    static final Color MINE = new Color(0x49c8ff);
    static final Color WARN = new Color(0xffb347);
    static final Color HOT = new Color(0xff5864);
    static final Color TEXT = new Color(0xe8eefc);
    static final Color DIM = new Color(0x7c89a6);

    /**
     * Node centres on a 1000x640 stage, scaled to whatever the window is. The
     * bottom node sits at 470, not 520: a label is drawn 122px below its centre,
     * and at 520 the third node's key hint fell off the bottom of the stage.
     */
    static final double[][] POS = {{250, 205}, {750, 205}, {500, 470}};
    private static final double STAGE_W = 1000, STAGE_H = 640;

    private final transient Sim[] sim;

    Board(Sim[] sim) {
        this.sim = sim;
        setBackground(BG);
        setPreferredSize(new Dimension(1000, 640));
    }

    /** Maps a point on the window back to stage coordinates, for mouse input. */
    int nodeAt(Point p) {
        double k = Math.min(getWidth() / STAGE_W, getHeight() / STAGE_H);
        double ox = (getWidth() - STAGE_W * k) / 2, oy = (getHeight() - STAGE_H * k) / 2;
        double x = (p.x - ox) / k, y = (p.y - oy) / k;
        for (int i = 0; i < Sim.NODES; i++) {
            if (Math.hypot(POS[i][0] - x, POS[i][1] - y) < 80) return i;
        }
        return -1;
    }

    private static void ring(Graphics2D g, double cx, double cy, double r, double frac, Color c, float w) {
        g.setColor(c);
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 90, -360 * Math.min(frac, 1), Arc2D.OPEN));
    }

    private static void centred(Graphics2D g, String s, double cx, double y) {
        g.drawString(s, (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0), (float) y);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        double k = Math.min(getWidth() / STAGE_W, getHeight() / STAGE_H);
        g.translate((getWidth() - STAGE_W * k) / 2, (getHeight() - STAGE_H * k) / 2);
        g.scale(k, k);

        Sim s = sim[0];

        g.setColor(LANE);
        g.setStroke(new BasicStroke(10));
        int[][] lanes = {{0, 1}, {1, 2}, {2, 0}};
        for (int[] l : lanes) {
            g.draw(new Line2D.Double(POS[l[0]][0], POS[l[0]][1], POS[l[1]][0], POS[l[1]][1]));
        }

        List<Sim.Threat> live = s.live();
        for (int n = 0; n < Sim.NODES; n++) {
            double x = POS[n][0], y = POS[n][1];
            g.setColor(NODE);
            g.fill(new Ellipse2D.Double(x - 62, y - 62, 124, 124));
            g.setColor(EDGE);
            g.setStroke(new BasicStroke(3));
            g.draw(new Ellipse2D.Double(x - 62, y - 62, 124, 124));

            Sim.Threat th = null;
            for (Sim.Threat c : live) {
                if (c.node == n) { th = c; break; }
            }
            if (th != null) {
                if (s.isRevealed(th)) {
                    boolean urgent = th.resolveT - s.t < 1600;
                    ring(g, x, y, 78, (s.t - th.bornT) / (th.resolveT - th.bornT), urgent ? HOT : WARN, 9f);
                    g.setColor(urgent ? HOT : WARN);
                    g.setFont(getFont().deriveFont(Font.BOLD, 22f));
                    centred(g, "+" + th.value, x, y + 8);
                } else {
                    g.setColor(DIM);
                    g.setFont(getFont().deriveFont(Font.BOLD, 30f));
                    centred(g, "?", x, y + 11);
                }
            }

            g.setColor(th != null ? TEXT : DIM);
            g.setFont(getFont().deriveFont(Font.BOLD, 17f));
            centred(g, Sim.NODE_NAMES[n], x, y + 100);
            g.setColor(DIM);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            centred(g, "[" + (n + 1) + "]", x, y + 122);
        }

        // The squad is one token, because the game is about where five people are.
        double sx, sy;
        if (s.travel != null) {
            double p = (s.t - s.travel.startT) / (s.travel.arriveT - s.travel.startT);
            double ax = POS[s.travel.from][0], ay = POS[s.travel.from][1];
            sx = ax + (POS[s.travel.to][0] - ax) * p;
            sy = ay + (POS[s.travel.to][1] - ay) * p;
            g.setColor(MINE);
            g.setStroke(new BasicStroke(5, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] {12f, 10f}, 0f));
            g.draw(new Line2D.Double(ax, ay, sx, sy));
        } else {
            sx = POS[s.at][0];
            sy = POS[s.at][1];
        }
        g.setColor(MINE);
        g.fill(new Ellipse2D.Double(sx - 20, sy - 20, 40, 40));
        g.setColor(new Color(0xbfe9ff));
        g.setStroke(new BasicStroke(3));
        g.draw(new Ellipse2D.Double(sx - 20, sy - 20, 40, 40));

        g.setColor(TEXT);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 44));
        centred(g, String.format("%.1f", Math.max(0, Sim.ROUND_MS - s.t) / 1000), 500, 68);
        g.dispose();
    }
}
