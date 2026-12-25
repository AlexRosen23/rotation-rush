package rotationrush;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * The booth shell: a window, a sixty-frame-a-second loop, and the two screens
 * either side of a round.
 *
 * <p>Run with {@code java -jar rotation-rush.jar}. Press F for full screen, which
 * is how it would stand at an event.
 */
public final class RotationRush {

    private final Sim[] sim = {new Sim(System.nanoTime())};
    private final JFrame frame = new JFrame("Rotation Rush");
    private final Board board = new Board(sim);
    private final JLabel hud = new JLabel();
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JPanel menu = new JPanel(new GridBagLayout());

    private Timer timer;
    private long lastNanos;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RotationRush().show());
    }

    private static JLabel label(String text, int size, int style, Color c) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(l.getFont().deriveFont(style, size));
        l.setForeground(c);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private void show() {
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(820, 560));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Board.BG);
        top.setBorder(BorderFactory.createEmptyBorder(12, 20, 6, 20));
        JLabel title = new JLabel("ROTATION RUSH");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(Board.MINE);
        hud.setForeground(Board.DIM);
        hud.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        top.add(title, BorderLayout.WEST);
        top.add(hud, BorderLayout.EAST);

        JPanel game = new JPanel(new BorderLayout());
        game.setBackground(Board.BG);
        game.add(top, BorderLayout.NORTH);
        game.add(board, BorderLayout.CENTER);

        menu.setBackground(Board.BG);
        root.add(menu, "menu");
        root.add(game, "game");
        frame.setContentPane(root);

        // One key listener for the whole window, so the booth never needs a mouse.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;
            return onKey(e.getKeyCode());
        });

        board.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (timer != null && timer.isRunning()) sim[0].order(board.nodeAt(e.getPoint()));
            }
        });

        showMenu("ROTATION RUSH", null);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private boolean onKey(int code) {
        if (code == KeyEvent.VK_F) {
            GraphicsDevice d = frame.getGraphicsConfiguration().getDevice();
            d.setFullScreenWindow(d.getFullScreenWindow() == null ? frame : null);
            return true;
        }
        boolean playing = timer != null && timer.isRunning();
        if (!playing) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) { start(); return true; }
            return false;
        }
        int n = switch (code) {
            case KeyEvent.VK_1, KeyEvent.VK_NUMPAD1 -> 0;
            case KeyEvent.VK_2, KeyEvent.VK_NUMPAD2 -> 1;
            case KeyEvent.VK_3, KeyEvent.VK_NUMPAD3 -> 2;
            default -> -1;
        };
        if (n >= 0) { sim[0].order(n); return true; }
        return false;
    }

    private void showMenu(String heading, Sim finished) {
        if (timer != null) timer.stop();
        menu.removeAll();

        Box col = Box.createVerticalBox();
        col.add(label(heading, 30, Font.BOLD, Board.TEXT));
        col.add(Box.createVerticalStrut(8));

        if (finished == null) {
            col.add(label("Sixty seconds. Three objectives.", 15, Font.PLAIN, Board.DIM));
            col.add(label("You cannot be in two places at once.", 15, Font.PLAIN, Board.DIM));
            col.add(Box.createVerticalStrut(18));
            for (String line : new String[] {
                    "1 / 2 / 3 or click a node to rotate your squad there",
                    "A rotation takes 2.6 seconds and cannot be cancelled",
                    "Be standing on a contested node before its ring closes",
                    "Arrive with time to spare and the clear is worth double",
                    "You only see pressure where you are and where you are heading"}) {
                col.add(label(line, 14, Font.PLAIN, new Color(0xb7c2da)));
                col.add(Box.createVerticalStrut(3));
            }
        } else {
            col.add(label(String.format("%,d", finished.score), 48, Font.BOLD, Board.MINE));
            col.add(label(finished.cleared + " held  \u00b7  " + finished.conceded + " conceded",
                    14, Font.PLAIN, Board.DIM));
        }

        col.add(Box.createVerticalStrut(20));
        JButton go = new JButton(finished == null ? "Start  (Enter)" : "Play again  (Enter)");
        go.setAlignmentX(Component.CENTER_ALIGNMENT);
        go.setFocusPainted(false);
        go.addActionListener(e -> start());
        col.add(go);

        List<Scores.Entry> rows = Scores.load();
        if (!rows.isEmpty()) {
            col.add(Box.createVerticalStrut(22));
            col.add(label("BOOTH BEST", 12, Font.BOLD, Board.DIM));
            col.add(Box.createVerticalStrut(6));
            int i = 1;
            for (Scores.Entry e : rows) {
                col.add(label(String.format("%2d.  %-10s  %,8d", i++, e.name(), e.score()),
                        13, Font.PLAIN, new Color(0xb7c2da)));
            }
        }

        menu.add(col);
        cards.show(root, "menu");
        menu.revalidate();
        menu.repaint();
        SwingUtilities.invokeLater(go::requestFocusInWindow);
    }

    private void start() {
        sim[0] = new Sim(System.nanoTime());
        cards.show(root, "game");
        lastNanos = System.nanoTime();
        if (timer != null) timer.stop();
        timer = new Timer(16, e -> tick());
        timer.start();
        board.requestFocusInWindow();
    }

    private void tick() {
        long now = System.nanoTime();
        // Cap the delta so a window drag or a sleeping laptop cannot
        // fast-forward the round while nobody is looking.
        double dt = Math.min((now - lastNanos) / 1_000_000.0, 250);
        lastNanos = now;

        Sim s = sim[0];
        s.step(dt);
        hud.setText(String.format("SCORE %,d     COMBO x%d     LIVES %s",
                s.score, s.combo, "\u25cf".repeat(Math.max(0, s.lives))));
        board.repaint();

        if (s.over) {
            timer.stop();
            String name = JOptionPane.showInputDialog(frame,
                    String.format("%,d points. Name for the board?", s.score),
                    s.lives <= 0 ? "Map lost" : "Time", JOptionPane.PLAIN_MESSAGE);
            if (name != null) Scores.save(name, s.score);
            showMenu(s.lives <= 0 ? "MAP LOST" : "TIME", s);
        }
    }
}
