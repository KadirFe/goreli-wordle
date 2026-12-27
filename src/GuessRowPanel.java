import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class GuessRowPanel extends JPanel {
    private static final float TILE_W = 54f;
    private static final float TILE_H = 58f;
    private static final float GAP = 12f;
    private static final float PLAIN_GAP = 6f;
    private static final Font LETTER_FONT = new Font("Segoe UI", Font.BOLD, 26);
    private static final Color PLAIN_FILL = new Color(72, 76, 92);

    private final List<GameEngine.EvaluatedLetter> letters;
    private final boolean plain;
    private final PuzzleTile.Edge[][] edges;
    private final List<Float> xs;
    private final float rowWidth;

    public GuessRowPanel(List<GameEngine.EvaluatedLetter> letters) {
        this(letters, false);
    }

    public GuessRowPanel(List<GameEngine.EvaluatedLetter> letters, boolean plain) {
        this.letters = letters;
        this.plain = plain;
        this.edges = PuzzleTile.edgesFor(letters);
        if (plain) {
            xs = new ArrayList<>();
            for (int i = 0; i < letters.size(); i++) xs.add(i * (TILE_W + PLAIN_GAP));
        } else {
            xs = PuzzleTile.layout(letters, TILE_W, GAP);
        }
        this.rowWidth = letters.isEmpty() ? 0 : xs.get(xs.size() - 1) + TILE_W;
        setOpaque(false);
        setPreferredSize(new Dimension(Math.round(rowWidth) + 8, Math.round(TILE_H) + 8));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        float startX = (getWidth() - rowWidth) / 2f;
        float y = (getHeight() - TILE_H) / 2f;
        for (int i = 0; i < letters.size(); i++) {
            GameEngine.EvaluatedLetter el = letters.get(i);
            String text = String.valueOf(WordManager.displayChar(el.letter));
            if (plain) {
                PuzzleTile.paint(g2, startX + xs.get(i), y, TILE_W, TILE_H, PuzzleTile.Edge.PLAIN, PuzzleTile.Edge.PLAIN,
                        PLAIN_FILL, PuzzleTile.OUTLINE, 2.2f, text, LETTER_FONT);
            } else {
                PuzzleTile.paint(g2, startX + xs.get(i), y, TILE_W, TILE_H, edges[i][0], edges[i][1],
                        PuzzleTile.colorFor(el.status), PuzzleTile.OUTLINE, 2.2f, text, LETTER_FONT);
            }
        }
        g2.dispose();
    }
}