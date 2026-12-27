import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class KeyboardPanel extends JPanel {
    public interface LetterDragListener {
        void dragMoved(char letter, Point screenPoint);
        void dragEnded(char letter, Point screenPoint);
    }

    private static final Color COLOR_KEY_DEFAULT = new Color(129, 131, 132);
    private static final Color COLOR_GREEN = new Color(83, 141, 78);
    private static final Color COLOR_YELLOW = new Color(181, 159, 59);
    private static final Color COLOR_GRAY = new Color(58, 58, 60);
    private static final int DRAG_THRESHOLD = 6;

    private final Map<Character, JButton> keyButtons = new HashMap<>();
    private final Map<Character, GameEngine.LetterStatus> keyStatus = new HashMap<>();
    private final Consumer<String> onKeyPress;
    private LetterDragListener dragListener;
    private boolean dragHappened = false;

    public KeyboardPanel(Consumer<String> onKeyPress) {
        this.onKeyPress = onKeyPress;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(new Color(18, 18, 19));
        setBorder(BorderFactory.createEmptyBorder(8, 6, 14, 6));

        String[] row1 = {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"};
        String[] row2 = {"A", "S", "D", "F", "G", "H", "J", "K", "L"};
        String[] row3 = {"ENTER", "Z", "X", "C", "V", "B", "N", "M", "\u232B"};

        add(createRow(row1));
        add(Box.createRigidArea(new Dimension(0, 6)));
        add(createRow(row2));
        add(Box.createRigidArea(new Dimension(0, 6)));
        add(createRow(row3));
    }

    public void setLetterDragListener(LetterDragListener listener) {
        this.dragListener = listener;
    }

    private JPanel createRow(String[] keys) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        row.setOpaque(false);

        for (String k : keys) {
            JButton btn = new JButton(k);
            btn.setFocusable(false);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
            btn.setBackground(COLOR_KEY_DEFAULT);
            btn.setForeground(Color.WHITE);
            btn.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

            btn.setOpaque(true);
            btn.setBorderPainted(false);

            if (k.equals("ENTER") || k.equals("\u232B")) {
                btn.setPreferredSize(new Dimension(68, 46));
                btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
            } else {
                btn.setPreferredSize(new Dimension(42, 46));
                btn.setToolTipText("Click to type, or drag into the scratchpad");
                keyButtons.put(WordManager.normalizeChar(k.charAt(0)), btn);
                installDrag(btn, WordManager.normalizeChar(k.charAt(0)));
            }

            btn.addActionListener(e -> {
                if (dragHappened) return;
                onKeyPress.accept(k);
            });
            row.add(btn);
        }
        return row;
    }

    private void installDrag(JButton btn, char letter) {
        MouseAdapter drag = new MouseAdapter() {
            private Point start;
            private DragGhost ghost;

            @Override
            public void mousePressed(MouseEvent e) {
                start = e.getLocationOnScreen();
                dragHappened = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragListener == null || start == null || !btn.isEnabled()) return;
                Point p = e.getLocationOnScreen();
                JRootPane root = SwingUtilities.getRootPane(btn);
                if (root == null) return;
                JLayeredPane layer = root.getLayeredPane();

                if (ghost == null) {
                    if (p.distance(start) < DRAG_THRESHOLD) return;
                    ghost = new DragGhost(letter, btn.getBackground());
                    layer.add(ghost, JLayeredPane.DRAG_LAYER);
                    dragHappened = true;
                }

                Point local = new Point(p);
                SwingUtilities.convertPointFromScreen(local, layer);
                ghost.setLocation(local.x - ghost.getWidth() / 2, local.y - ghost.getHeight() / 2);
                layer.repaint();

                dragListener.dragMoved(letter, p);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (ghost != null) {
                    Container parent = ghost.getParent();
                    if (parent != null) {
                        parent.remove(ghost);
                        parent.repaint();
                    }
                    ghost = null;
                    if (dragListener != null) {
                        dragListener.dragEnded(letter, e.getLocationOnScreen());
                    }
                }
                start = null;
            }
        };
        btn.addMouseListener(drag);
        btn.addMouseMotionListener(drag);
    }

    private static final class DragGhost extends JComponent {
        private final char letter;
        private final Color color;

        DragGhost(char letter, Color color) {
            this.letter = letter;
            this.color = color;
            setSize(44, 50);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));

            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            g2.setColor(new Color(99, 102, 241));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(WordManager.displayChar(letter));
            g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    public void updateKeyColor(char c, GameEngine.LetterStatus status) {
        JButton btn = keyButtons.get(c);
        if (btn == null) return;

        GameEngine.LetterStatus current = keyStatus.get(c);
        if (current != null && rank(current) >= rank(status)) return;

        keyStatus.put(c, status);
        switch (status) {
            case ADJACENT -> {
                btn.setBackground(COLOR_GREEN);
                btn.setForeground(Color.WHITE);
            }
            case PRESENT -> {
                btn.setBackground(COLOR_YELLOW);
                btn.setForeground(Color.WHITE);
            }
            case ABSENT -> {
                btn.setBackground(COLOR_GRAY);
                btn.setForeground(new Color(150, 150, 150));
            }
        }
    }

    private static int rank(GameEngine.LetterStatus s) {
        return switch (s) {
            case ABSENT -> 1;
            case PRESENT -> 2;
            case ADJACENT -> 3;
        };
    }

    public void setKeysEnabled(boolean enabled) {
        for (Component rowComp : getComponents()) {
            if (rowComp instanceof JPanel row) {
                for (Component c : row.getComponents()) {
                    c.setEnabled(enabled);
                }
            }
        }
    }

    public void resetKeys() {
        keyStatus.clear();
        for (JButton btn : keyButtons.values()) {
            btn.setBackground(COLOR_KEY_DEFAULT);
            btn.setForeground(Color.WHITE);
        }
        setKeysEnabled(true);
    }
}