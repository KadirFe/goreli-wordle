import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.util.Set;

public class ClueShopDialog extends JDialog {

    public enum ClueType {
        LENGTH("Word length", "How many letters the hidden word has.", 150),
        FIRST_LETTER("First letter", "The letter the hidden word starts with.", 120),
        LAST_LETTER("Last letter", "The letter the hidden word ends with.", 120),
        VOWELS("Vowel count", "How many of A, E, I, O, U the word contains.", 80),
        PAIR("Pair question", "Ask: does one letter come right before another?", 60),
        EXPOSE_FAKE("Expose a fake", "Crack one of the fake pieces on the pad.", 100);

        public final String title;
        public final String description;
        public final int cost;

        ClueType(String title, String description, int cost) {
            this.title = title;
            this.description = description;
            this.cost = cost;
        }
    }

    public record Purchase(ClueType type, char first, char second) {}

    private static final Color BG = new Color(24, 24, 27);
    private static final Color ROW_BG = new Color(32, 32, 36);
    private static final Color TEXT = new Color(212, 212, 216);
    private static final Color MUTED = new Color(161, 161, 170);

    private Purchase result;

    public ClueShopDialog(Frame owner, int score, Set<ClueType> unavailable) {
        this(owner, score, unavailable, java.util.EnumSet.range(ClueType.LENGTH, ClueType.PAIR));
    }

    public ClueShopDialog(Frame owner, int score, Set<ClueType> unavailable, Set<ClueType> offered) {
        super(owner, "Clue Shop", true);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(BG);
        content.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Clue Shop");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        JLabel balance = new JLabel("You have " + score + " points. Clues are paid from your score.");
        balance.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        balance.setForeground(MUTED);
        balance.setBorder(new EmptyBorder(2, 0, 10, 0));
        balance.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(balance);

        for (ClueType type : ClueType.values()) {
            if (!offered.contains(type)) continue;
            boolean affordable = score > type.cost;
            boolean available = !unavailable.contains(type);
            content.add(row(type, affordable, available));
            content.add(Box.createRigidArea(new Dimension(0, 8)));
        }

        JButton close = new JButton("Close");
        styleButton(close, new Color(63, 63, 70));
        close.addActionListener(e -> dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottom.setOpaque(false);
        bottom.add(close);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(bottom);

        setContentPane(content);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    public Purchase getResult() {
        return result;
    }

    private JPanel row(ClueType type, boolean affordable, boolean available) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(ROW_BG);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        JLabel name = new JLabel(type.title);
        name.setFont(new Font("Segoe UI", Font.BOLD, 14));
        name.setForeground(available ? Color.WHITE : MUTED);
        JLabel desc = new JLabel(available ? type.description
                : (type == ClueType.EXPOSE_FAKE ? "Every fake piece is already cracked." : "Already known for this word."));
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        desc.setForeground(MUTED);
        text.add(name);
        text.add(desc);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);

        JTextField firstField = null;
        JTextField secondField = null;
        if (type == ClueType.PAIR) {
            firstField = letterField();
            secondField = letterField();
            JLabel arrow = new JLabel("then");
            arrow.setForeground(MUTED);
            right.add(firstField);
            right.add(arrow);
            right.add(secondField);
        }

        JButton buy = new JButton("Buy  -" + type.cost);
        styleButton(buy, new Color(217, 119, 6));
        buy.setEnabled(affordable && available);
        if (!affordable && available) buy.setToolTipText("Not enough points");

        JTextField f1 = firstField;
        JTextField f2 = secondField;
        buy.addActionListener(e -> {
            if (type == ClueType.PAIR) {
                String a = WordManager.normalize(f1.getText());
                String b = WordManager.normalize(f2.getText());
                if (a.length() != 1 || b.length() != 1) {
                    JOptionPane.showMessageDialog(this, "Type one letter in each box.", "Pair question",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
                result = new Purchase(type, a.charAt(0), b.charAt(0));
            } else {
                result = new Purchase(type, ' ', ' ');
            }
            dispose();
        });
        right.add(buy);

        row.add(text, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static JTextField letterField() {
        JTextField f = new JTextField(2);
        f.setHorizontalAlignment(JTextField.CENTER);
        f.setFont(new Font("Segoe UI", Font.BOLD, 15));
        f.setBackground(new Color(39, 39, 42));
        f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE);
        f.setBorder(BorderFactory.createLineBorder(new Color(82, 82, 91), 1));
        f.setPreferredSize(new Dimension(34, 30));
        ((AbstractDocument) f.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String s, AttributeSet a) throws BadLocationException {
                replace(fb, offset, 0, s, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet a) throws BadLocationException {
                String add = s == null ? "" : WordManager.displayWord(s);
                fb.replace(0, fb.getDocument().getLength(), add.isEmpty() ? "" : add.substring(add.length() - 1), a);
            }
        });
        return f;
    }

    private static void styleButton(JButton b, Color bg) {
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
}