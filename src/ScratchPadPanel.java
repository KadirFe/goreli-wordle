import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ScratchPadPanel extends JPanel implements KeyboardPanel.LetterDragListener {
    static final class Piece {
        final String letters;
        final GameEngine.LetterStatus status;
        final boolean userAdded;
        boolean start;
        boolean end;
        BrokenWord.Piece tray;

        Piece(String letters, GameEngine.LetterStatus status, boolean userAdded) {
            this.letters = letters;
            this.status = status;
            this.userAdded = userAdded;
        }
    }

    private static final Color PANEL_BG = new Color(24, 24, 27);
    private static final Color BOARD_BG = new Color(30, 30, 33);
    private static final Color BOARD_BG_ACTIVE = new Color(34, 34, 44);
    private static final Color BOARD_BORDER = new Color(63, 63, 70);
    private static final Color ACTIVE_BORDER = new Color(99, 102, 241);
    private static final Color COLOR_TRAY = new Color(96, 105, 130);
    private static final Color COLOR_USER = new Color(52, 52, 58);
    private static final Color COLOR_USER_BORDER = new Color(113, 113, 122);
    private static final Color TEXT_MUTED = new Color(113, 113, 122);

    private static final String HINT_IDLE =
            "Click the pad to type into it  \u00B7  drag keys here  \u00B7  drag to reorder  \u00B7  double-click to remove";
    private static final String HINT_ACTIVE =
            "Keyboard types here now  \u00B7  Enter = use as guess  \u00B7  click the word box to switch back";

    private static final float TILE_W = 42f;
    private static final float TILE_H = 48f;
    private static final float GAP = 10f;

    private final List<Piece> pieces = new ArrayList<>();
    private final Supplier<List<List<GameEngine.EvaluatedLetter>>> historySupplier;
    private final Consumer<String> onUseAsGuess;
    private final Board board = new Board();
    private final JLabel titleLabel;
    private final JLabel hintLabel;
    private final JButton collectBtn;
    private List<BrokenWord.Piece> trayPieces;
    private static final String HINT_TRAY =
            "Drag to order  \u00B7  click a grey piece to reorder its letters  \u00B7  cracked = fake";
    private boolean active = false;

    public ScratchPadPanel(Supplier<List<List<GameEngine.EvaluatedLetter>>> historySupplier,
                           Consumer<String> onUseAsGuess) {
        this.historySupplier = historySupplier;
        this.onUseAsGuess = onUseAsGuess;

        setLayout(new BorderLayout(0, 6));
        setBackground(PANEL_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BOARD_BORDER),
                new EmptyBorder(8, 12, 8, 12)));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        titleLabel = new JLabel("SCRATCHPAD");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(new Color(161, 161, 170));
        header.add(titleLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);

        collectBtn = createButton("Collect letters", new Color(79, 70, 229));
        collectBtn.setToolTipText("Bring every yellow letter and green pack you have found into the pad");
        collectBtn.addActionListener(e -> collect());

        JButton useBtn = createButton("Use as guess", new Color(34, 197, 94));
        useBtn.setToolTipText("Copy this arrangement into the word box");
        useBtn.addActionListener(e -> useAsGuess());

        JButton clearBtn = createButton("Clear", new Color(82, 82, 91));
        clearBtn.addActionListener(e -> clear());

        buttons.add(collectBtn);
        buttons.add(useBtn);
        buttons.add(clearBtn);
        header.add(buttons, BorderLayout.EAST);

        hintLabel = new JLabel(HINT_IDLE);
        hintLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hintLabel.setForeground(TEXT_MUTED);
        hintLabel.setHorizontalAlignment(SwingConstants.CENTER);

        add(header, BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(hintLabel, BorderLayout.SOUTH);
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFocusable(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        return btn;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        if (this.active == active) return;
        this.active = active;
        titleLabel.setText(active ? "SCRATCHPAD  \u2022  typing here" : "SCRATCHPAD");
        titleLabel.setForeground(active ? new Color(165, 180, 252) : new Color(161, 161, 170));
        hintLabel.setText(active ? HINT_ACTIVE : (trayPieces != null ? HINT_TRAY : HINT_IDLE));
        board.repaint();
    }

    private void activate() {
        setActive(true);
        board.requestFocusInWindow();
    }

    public void setTray(List<BrokenWord.Piece> tray) {
        this.trayPieces = tray;
        pieces.clear();
        if (tray != null) {
            for (BrokenWord.Piece t : tray) pieces.add(trayPiece(t));
            collectBtn.setText("Reset pieces");
            collectBtn.setToolTipText("Put every piece back on the pad");
        } else {
            collectBtn.setText("Collect letters");
            collectBtn.setToolTipText("Bring every yellow letter and green pack you have found into the pad");
        }
        hintLabel.setText(isActive() ? HINT_ACTIVE : (tray != null ? HINT_TRAY : HINT_IDLE));
        revalidate();
        repaint();
    }

    private Piece trayPiece(BrokenWord.Piece t) {
        Piece p = new Piece(t.text, null, false);
        p.tray = t;
        return p;
    }

    public void refreshTray() {
        board.repaint();
    }

    public void collect() {
        if (trayPieces != null) {
            List<Piece> userPieces = new ArrayList<>();
            for (Piece p : pieces) if (p.userAdded) userPieces.add(p);
            pieces.clear();
            for (BrokenWord.Piece t : trayPieces) pieces.add(trayPiece(t));
            pieces.addAll(userPieces);
            board.repaint();
            return;
        }
        List<Piece> userPieces = new ArrayList<>();
        for (Piece p : pieces) {
            if (p.userAdded) userPieces.add(p);
        }

        List<Piece> collected = collectPieces(historySupplier.get());
        List<Piece> endPieces = new ArrayList<>();

        pieces.clear();
        for (Piece p : collected) {
            if (p.end && !p.start) endPieces.add(p);
            else pieces.add(p);
        }
        pieces.addAll(userPieces);
        pieces.addAll(endPieces);
        board.repaint();
    }

    public void clear() {
        pieces.clear();
        board.repaint();
    }

    public void useAsGuess() {
        onUseAsGuess.accept(currentWord());
    }

    public String currentWord() {
        StringBuilder sb = new StringBuilder();
        for (Piece p : pieces) {
            if (p.tray != null && p.tray.state == BrokenWord.State.FAKE) continue;
            sb.append(p.tray != null ? p.tray.text : p.letters);
        }
        return sb.toString();
    }

    public void addUserLetter(char c) {
        char n = WordManager.normalizeChar(c);
        if (n == 0) return;
        pieces.add(new Piece(String.valueOf(n), null, true));
        board.repaint();
    }

    public void removeLastUserLetter() {
        for (int i = pieces.size() - 1; i >= 0; i--) {
            if (pieces.get(i).userAdded) {
                pieces.remove(i);
                board.repaint();
                return;
            }
        }
    }

    @Override
    public void dragMoved(char letter, Point screenPoint) {
        Point p = toBoard(screenPoint);
        if (board.contains(p)) {
            board.externalLetter = letter;
            board.externalX = p.x;
        } else {
            board.externalLetter = 0;
        }
        board.repaint();
    }

    @Override
    public void dragEnded(char letter, Point screenPoint) {
        Point p = toBoard(screenPoint);
        board.externalLetter = 0;

        char n = WordManager.normalizeChar(letter);
        if (n != 0 && board.contains(p)) {
            Board.Metrics m = board.metrics(1, 1);
            int idx = board.insertionIndex(pieces, m.tw, p.x, m);
            pieces.add(idx, new Piece(String.valueOf(n), null, true));
            activate();
        }
        board.repaint();
    }

    private Point toBoard(Point screenPoint) {
        Point p = new Point(screenPoint);
        SwingUtilities.convertPointFromScreen(p, board);
        return p;
    }

    static List<Piece> collectPieces(List<List<GameEngine.EvaluatedLetter>> history) {
        Map<String, Piece> packs = new LinkedHashMap<>();
        Map<Character, Integer> need = new LinkedHashMap<>();
        Set<Character> yellowStart = new HashSet<>();
        Set<Character> yellowEnd = new HashSet<>();

        for (List<GameEngine.EvaluatedLetter> guess : history) {
            int n = guess.size();

            Map<Character, Integer> counts = new HashMap<>();
            for (GameEngine.EvaluatedLetter el : guess) {
                if (el.status != GameEngine.LetterStatus.ABSENT) {
                    counts.merge(el.letter, 1, Integer::sum);
                }
            }
            for (GameEngine.EvaluatedLetter el : guess) {
                Integer c = counts.get(el.letter);
                if (c != null) need.merge(el.letter, c, Math::max);
            }

            int i = 0;
            while (i < n) {
                GameEngine.EvaluatedLetter el = guess.get(i);
                if (el.status == GameEngine.LetterStatus.ADJACENT) {
                    int j = i;
                    while (j < n - 1 && guess.get(j).glueToNext) j++;

                    StringBuilder sb = new StringBuilder();
                    for (int k = i; k <= j; k++) sb.append(guess.get(k).letter);

                    Piece pack = packs.computeIfAbsent(sb.toString(),
                            s -> new Piece(s, GameEngine.LetterStatus.ADJACENT, false));
                    pack.start |= guess.get(i).isTargetStart;
                    pack.end |= guess.get(j).isTargetEnd;
                    i = j + 1;
                } else {
                    if (el.status == GameEngine.LetterStatus.PRESENT) {
                        if (el.isTargetStart) yellowStart.add(el.letter);
                        if (el.isTargetEnd) yellowEnd.add(el.letter);
                    }
                    i++;
                }
            }
        }

        List<Piece> sorted = new ArrayList<>(packs.values());
        sorted.sort((a, b) -> b.letters.length() - a.letters.length());
        List<Piece> keptPacks = new ArrayList<>();
        for (Piece p : sorted) {
            Piece container = null;
            for (Piece k : keptPacks) {
                if (k.letters.contains(p.letters)) {
                    container = k;
                    break;
                }
            }
            if (container == null) {
                keptPacks.add(p);
            } else {
                if (p.start && container.letters.startsWith(p.letters)) container.start = true;
                if (p.end && container.letters.endsWith(p.letters)) container.end = true;
            }
        }

        List<Piece> orderedPacks = new ArrayList<>();
        for (Piece p : packs.values()) {
            if (keptPacks.contains(p)) orderedPacks.add(p);
        }

        Map<Character, Integer> covered = new HashMap<>();
        boolean startKnown = false;
        boolean endKnown = false;
        for (Piece p : orderedPacks) {
            for (char c : p.letters.toCharArray()) covered.merge(c, 1, Integer::sum);
            startKnown |= p.start;
            endKnown |= p.end;
        }

        List<Piece> singles = new ArrayList<>();
        for (Map.Entry<Character, Integer> e : need.entrySet()) {
            char c = e.getKey();
            int remaining = e.getValue() - covered.getOrDefault(c, 0);
            for (int r = 0; r < remaining; r++) {
                Piece s = new Piece(String.valueOf(c), GameEngine.LetterStatus.PRESENT, false);
                if (!startKnown && yellowStart.contains(c)) {
                    s.start = true;
                    startKnown = true;
                } else if (!endKnown && yellowEnd.contains(c)) {
                    s.end = true;
                    endKnown = true;
                }
                singles.add(s);
            }
        }

        List<Piece> all = new ArrayList<>(orderedPacks);
        all.addAll(singles);
        List<Piece> result = new ArrayList<>();
        for (Piece p : all) if (p.start) result.add(p);
        for (Piece p : all) if (!p.start && !p.end) result.add(p);
        for (Piece p : all) if (p.end && !p.start) result.add(p);
        return result;
    }

    private final class Board extends JComponent {
        private int dragIndex = -1;
        private boolean dragging = false;
        private float dragX;
        private float grabOffset;

        char externalLetter = 0;
        float externalX;

        final class Metrics {
            float tw, th, gap, startX, y, scale;
        }

        Board() {
            setPreferredSize(new Dimension(100, 68));
            setFocusable(true);
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    activate();
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    int idx = hitTest(e.getX(), e.getY());
                    if (idx >= 0) {
                        Metrics m = metrics(0, 0);
                        dragIndex = idx;
                        grabOffset = e.getX() - pieceX(idx, m);
                        dragX = e.getX();
                        dragging = false;
                    }
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (dragIndex < 0) return;
                    dragX = e.getX();
                    dragging = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (dragIndex >= 0 && dragging) {
                        Metrics m = metrics(0, 0);
                        List<Piece> rest = new ArrayList<>(pieces);
                        Piece moved = rest.remove(dragIndex);
                        float movedW = width(moved, m);
                        int ins = insertionIndex(rest, movedW, dragX - grabOffset + movedW / 2f, m);
                        rest.add(ins, moved);
                        pieces.clear();
                        pieces.addAll(rest);
                    }
                    dragIndex = -1;
                    dragging = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    int hit = hitTest(e.getX(), e.getY());
                    if (hit >= 0 && pieces.get(hit).tray != null
                            && pieces.get(hit).tray.state == BrokenWord.State.UNKNOWN) {
                        if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1) {
                            BrokenWord.cycle(pieces.get(hit).tray);
                            repaint();
                        }
                        return;
                    }
                    boolean remove = SwingUtilities.isRightMouseButton(e)
                            || (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2);
                    if (!remove) return;
                    int idx = hitTest(e.getX(), e.getY());
                    if (idx >= 0) {
                        pieces.remove(idx);
                        repaint();
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyTyped(KeyEvent e) {
                    addUserLetter(e.getKeyChar());
                }

                @Override
                public void keyPressed(KeyEvent e) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_BACK_SPACE, KeyEvent.VK_DELETE -> removeLastUserLetter();
                        case KeyEvent.VK_ENTER -> useAsGuess();
                        case KeyEvent.VK_ESCAPE -> setActive(false);
                        default -> { }
                    }
                }
            });
        }

        Metrics metrics(int extraLetters, int extraPieces) {
            Metrics m = new Metrics();
            int letters = extraLetters;
            for (Piece p : pieces) letters += p.letters.length();
            int count = pieces.size() + extraPieces;

            float natural = letters * TILE_W + Math.max(0, count - 1) * GAP;
            float avail = getWidth() - 24f;
            m.scale = natural <= 0 ? 1f : Math.min(1f, avail / natural);
            m.tw = TILE_W * m.scale;
            m.th = TILE_H * Math.max(m.scale, 0.7f);
            m.gap = GAP * m.scale;
            float total = letters * m.tw + Math.max(0, count - 1) * m.gap;
            m.startX = (getWidth() - total) / 2f;
            m.y = (getHeight() - m.th) / 2f;
            return m;
        }

        private float width(Piece p, Metrics m) {
            return p.letters.length() * m.tw;
        }

        private float pieceX(int index, Metrics m) {
            float x = m.startX;
            for (int i = 0; i < index; i++) x += width(pieces.get(i), m) + m.gap;
            return x;
        }

        private int hitTest(int px, int py) {
            Metrics m = metrics(0, 0);
            if (py < m.y || py > m.y + m.th) return -1;
            float x = m.startX;
            for (int i = 0; i < pieces.size(); i++) {
                float w = width(pieces.get(i), m);
                if (px >= x && px <= x + w) return i;
                x += w + m.gap;
            }
            return -1;
        }

        int insertionIndex(List<Piece> rest, float movedWidth, float movedCenter, Metrics m) {
            float x = m.startX;
            int idx = 0;
            for (Piece p : rest) {
                float w = width(p, m);
                if (x + w / 2f < movedCenter) idx++;
                x += w + m.gap;
            }
            return idx;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean highlight = active || externalLetter != 0;

            g2.setColor(highlight ? BOARD_BG_ACTIVE : BOARD_BG);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            g2.setColor(highlight ? ACTIVE_BORDER : BOARD_BORDER);
            g2.setStroke(new BasicStroke(highlight ? 2f : 1f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);

            if (dragIndex >= 0 && dragging) {
                Metrics m = metrics(0, 0);
                List<Piece> rest = new ArrayList<>(pieces);
                Piece moved = rest.remove(dragIndex);
                float movedW = width(moved, m);
                int ins = insertionIndex(rest, movedW, dragX - grabOffset + movedW / 2f, m);
                drawWithPlaceholder(g2, rest, ins, movedW, m);

                float dx = dragX - grabOffset;
                g2.setColor(new Color(0, 0, 0, 90));
                g2.fill(new RoundRectangle2D.Float(dx + 3, m.y + 1, movedW, m.th, 10, 10));
                drawPiece(g2, moved, dx, m.y - 4, m);
            } else if (externalLetter != 0) {
                Metrics m = metrics(1, 1);
                int ins = insertionIndex(pieces, m.tw, externalX, m);
                drawWithPlaceholder(g2, pieces, ins, m.tw, m);
            } else if (pieces.isEmpty()) {
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                g2.setColor(TEXT_MUTED);
                String msg = active
                        ? "Type letters, or drag them here from the keyboard"
                        : "Press \u201CCollect letters\u201D after a guess, or click here and type";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            } else {
                Metrics m = metrics(0, 0);
                float x = m.startX;
                for (Piece p : pieces) {
                    drawPiece(g2, p, x, m.y, m);
                    x += width(p, m) + m.gap;
                }
            }

            g2.dispose();
        }

        private void drawWithPlaceholder(Graphics2D g2, List<Piece> rest, int ins, float placeholderW, Metrics m) {
            float x = m.startX;
            for (int k = 0; k <= rest.size(); k++) {
                if (k == ins) {
                    drawPlaceholder(g2, x, m, placeholderW);
                    x += placeholderW + m.gap;
                }
                if (k < rest.size()) {
                    drawPiece(g2, rest.get(k), x, m.y, m);
                    x += width(rest.get(k), m) + m.gap;
                }
            }
        }

        private void drawPlaceholder(Graphics2D g2, float x, Metrics m, float w) {
            g2.setColor(new Color(99, 102, 241, 160));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 4f}, 0f));
            g2.draw(new RoundRectangle2D.Float(x + 1, m.y + 1, w - 2, m.th - 2, 10, 10));
        }

        private void drawPiece(Graphics2D g2, Piece p, float x, float y, Metrics m) {
            int n = p.letters.length();
            if (p.tray != null) {
                drawTrayPiece(g2, p.tray, x, y, m);
                return;
            }

            Color fill;
            if (p.userAdded) fill = COLOR_USER;
            else if (p.status == GameEngine.LetterStatus.ADJACENT) fill = PuzzleTile.GREEN;
            else fill = PuzzleTile.YELLOW;
            Color outline = p.userAdded ? COLOR_USER_BORDER : PuzzleTile.OUTLINE;
            Font font = new Font("Segoe UI", Font.BOLD, Math.max(12, Math.round(24 * m.scale)));

            for (int k = 0; k < n; k++) {
                PuzzleTile.Edge left = k == 0
                        ? (p.start ? PuzzleTile.Edge.BORDER : PuzzleTile.Edge.PLAIN)
                        : PuzzleTile.Edge.SOCKET;
                PuzzleTile.Edge right = k == n - 1
                        ? (p.end ? PuzzleTile.Edge.BORDER : PuzzleTile.Edge.PLAIN)
                        : PuzzleTile.Edge.KNOB;
                PuzzleTile.paint(g2, x + k * m.tw, y, m.tw, m.th, left, right, fill, outline,
                        p.userAdded ? 1.4f : 2f,
                        String.valueOf(WordManager.displayChar(p.letters.charAt(k))), font);
            }
        }

        private void drawTrayPiece(Graphics2D g2, BrokenWord.Piece t, float x, float y, Metrics m) {
            int n = t.text.length();
            boolean fake = t.state == BrokenWord.State.FAKE;
            Color fill = switch (t.state) {
                case REAL -> PuzzleTile.GREEN;
                case FAKE -> new Color(44, 44, 48);
                default -> COLOR_TRAY;
            };
            Font font = new Font("Segoe UI", Font.BOLD, Math.max(12, Math.round(24 * m.scale)));
            for (int k = 0; k < n; k++) {
                PuzzleTile.Edge left = k == 0
                        ? (t.start ? PuzzleTile.Edge.BORDER : PuzzleTile.Edge.PLAIN)
                        : PuzzleTile.Edge.SOCKET;
                PuzzleTile.Edge right = k == n - 1
                        ? (t.end ? PuzzleTile.Edge.BORDER : PuzzleTile.Edge.PLAIN)
                        : PuzzleTile.Edge.KNOB;
                PuzzleTile.paint(g2, x + k * m.tw, y, m.tw, m.th, left, right, fill,
                        fake ? new Color(70, 70, 76) : PuzzleTile.OUTLINE, 2f,
                        fake ? "" : String.valueOf(WordManager.displayChar(t.text.charAt(k))), font);
                if (fake) {
                    g2.setFont(font);
                    FontMetrics fm = g2.getFontMetrics();
                    String ch = String.valueOf(WordManager.displayChar(t.text.charAt(k)));
                    g2.setColor(new Color(95, 95, 102));
                    g2.drawString(ch, x + k * m.tw + (m.tw - fm.stringWidth(ch)) / 2f,
                            y + (m.th - fm.getHeight()) / 2f + fm.getAscent());
                }
            }
            if (fake) {
                float w = n * m.tw;
                java.awt.geom.Path2D.Float crack = new java.awt.geom.Path2D.Float();
                crack.moveTo(x + w * 0.08f, y + m.th * 0.15f);
                crack.lineTo(x + w * 0.35f, y + m.th * 0.45f);
                crack.lineTo(x + w * 0.28f, y + m.th * 0.58f);
                crack.lineTo(x + w * 0.62f, y + m.th * 0.70f);
                crack.lineTo(x + w * 0.55f, y + m.th * 0.82f);
                crack.lineTo(x + w * 0.92f, y + m.th * 0.92f);
                g2.setColor(new Color(220, 38, 38, 200));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(crack);
            }
        }
    }
}