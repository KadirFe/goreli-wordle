import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

public final class PuzzleTile {

    public enum Edge { PLAIN, BORDER, KNOB, SOCKET }

    public static final Color GREEN = new Color(83, 141, 78);
    public static final Color YELLOW = new Color(181, 159, 59);
    public static final Color GRAY = new Color(58, 58, 60);
    public static final Color OUTLINE = new Color(24, 24, 26);
    private static final Color FRAME_BAR = new Color(255, 255, 255, 190);

    private PuzzleTile() {}

    public static Color colorFor(GameEngine.LetterStatus status) {
        return switch (status) {
            case ADJACENT -> GREEN;
            case PRESENT -> YELLOW;
            default -> GRAY;
        };
    }

    public static Edge[][] edgesFor(List<GameEngine.EvaluatedLetter> letters) {
        int n = letters.size();
        Edge[][] edges = new Edge[n][2];
        for (int i = 0; i < n; i++) {
            GameEngine.EvaluatedLetter el = letters.get(i);
            boolean gluedLeft = i > 0 && letters.get(i - 1).glueToNext;
            edges[i][0] = el.isTargetStart ? Edge.BORDER : (gluedLeft ? Edge.SOCKET : Edge.PLAIN);
            edges[i][1] = el.isTargetEnd ? Edge.BORDER : (el.glueToNext ? Edge.KNOB : Edge.PLAIN);
        }
        return edges;
    }

    public static Shape shape(float x, float y, float w, float h, Edge left, Edge right) {
        float corner = h * 0.14f;
        float rl = left == Edge.PLAIN ? corner : 0f;
        float rr = right == Edge.PLAIN ? corner : 0f;

        Path2D.Float body = new Path2D.Float();
        body.moveTo(x + rl, y);
        body.lineTo(x + w - rr, y);
        if (rr > 0) body.quadTo(x + w, y, x + w, y + rr);
        body.lineTo(x + w, y + h - rr);
        if (rr > 0) body.quadTo(x + w, y + h, x + w - rr, y + h);
        body.lineTo(x + rl, y + h);
        if (rl > 0) body.quadTo(x, y + h, x, y + h - rl);
        body.lineTo(x, y + rl);
        if (rl > 0) body.quadTo(x, y, x + rl, y);
        body.closePath();

        Area area = new Area(body);
        if (right == Edge.KNOB) area.add(knob(x + w, y, h));
        if (left == Edge.SOCKET) area.subtract(knob(x, y, h));
        return area;
    }

    private static Area knob(float edgeX, float y, float h) {
        float head = h * 0.155f;
        float reach = h * 0.27f;
        float neck = h * 0.085f;
        float cy = y + h / 2f;
        float cx = edgeX + reach - head;

        Area knob = new Area(new Ellipse2D.Float(cx - head, cy - head, head * 2, head * 2));
        knob.add(new Area(new Rectangle2D.Float(edgeX - 0.5f, cy - neck, cx - edgeX + 0.5f, neck * 2)));
        return knob;
    }

    public static void paint(Graphics2D g2, float x, float y, float w, float h, Edge left, Edge right,
                             Color fill, Color outline, float stroke, String text, Font font) {
        Shape s = shape(x, y, w, h, left, right);
        g2.setColor(fill);
        g2.fill(s);

        float bar = Math.max(3f, h * 0.07f);
        float inset = Math.max(4f, h * 0.12f);
        g2.setColor(FRAME_BAR);
        if (left == Edge.BORDER) {
            g2.fill(new RoundRectangle2D.Float(x + bar * 0.9f, y + inset, bar, h - inset * 2, bar, bar));
        }
        if (right == Edge.BORDER) {
            g2.fill(new RoundRectangle2D.Float(x + w - bar * 1.9f, y + inset, bar, h - inset * 2, bar, bar));
        }

        g2.setColor(outline);
        g2.setStroke(new BasicStroke(stroke));
        g2.draw(s);

        if (text != null && !text.isEmpty()) {
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Color.WHITE);
            g2.drawString(text, x + (w - fm.stringWidth(text)) / 2f,
                    y + (h - fm.getHeight()) / 2f + fm.getAscent());
        }
    }

    public static List<Float> layout(List<GameEngine.EvaluatedLetter> letters, float tileW, float gap) {
        List<Float> xs = new ArrayList<>();
        float x = 0;
        for (int i = 0; i < letters.size(); i++) {
            xs.add(x);
            x += tileW;
            if (!letters.get(i).glueToNext) x += gap;
        }
        return xs;
    }
}