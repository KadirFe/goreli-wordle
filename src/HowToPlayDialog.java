import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class HowToPlayDialog extends JDialog {
    private static final Color BG = new Color(24, 24, 27);
    private static final Color EXAMPLE_BG = new Color(18, 18, 19);
    private static final Color TEXT = new Color(212, 212, 216);
    private static final Color HEADING = Color.WHITE;
    private static final Color MUTED = new Color(161, 161, 170);
    private static final String GREEN = "#6aaa64";
    private static final String YELLOW = "#c9b458";
    private static final String GRAY = "#8a8a8e";
    private static final int TEXT_WIDTH = 360;

    public HowToPlayDialog(Frame owner) {
        super(owner, "How to Play", true);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(BG);
        content.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel("How to Play");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(HEADING);
        add(content, title);

        add(content, text("Find the hidden English word. Its length is hidden too: it has "
                + "<b>4 to 7 letters</b>. Your guesses can be any real word of 2 or more letters, "
                + "of any length. Think of it as a jigsaw puzzle: every guess gives you pieces."));

        add(content, heading("What the colors mean"));
        add(content, text("<span style='color:" + YELLOW + "'><b>Yellow</b></span>: the letter is somewhere in the word."));
        add(content, text("<span style='color:" + GREEN + "'><b>Green</b></span>: these letters stand <b>side by side</b> "
                + "in the word, in this exact order. Green does <b>not</b> mean the letters are in the same "
                + "place as in your guess."));
        add(content, text("<span style='color:" + GRAY + "'><b>Gray</b></span>: the letter is not in the word "
                + "(or you used it more times than the word has it)."));

        add(content, heading("What the shapes mean"));
        add(content, text("Green letters <b>lock into each other</b> like jigsaw pieces: a piece that "
                + "fits into its neighbour stands right next to it in the word."));
        add(content, text("A piece with a <b>flat edge and a light stripe</b> is an edge piece, like the frame "
                + "of a jigsaw. On the left side it means the <b>first</b> letter of the word, on the right "
                + "side the <b>last</b> letter."));

        add(content, heading("Examples"));
        add(content, text("Suppose the hidden word is <b>PLANET</b>."));
        add(content, example("splan", "planet", -1,
                "<b>PLAN</b> is green and locked together: these four letters stand side by side in the "
                        + "word. They are shifted one place compared to the word, and they are still green. "
                        + "The flat edge on P shows the word <b>starts</b> with PLAN. S is not in the word."));
        add(content, example("net", "planet", -1,
                "<b>NET</b> is green, and the flat edge on T shows the word <b>ends</b> with NET."));
        add(content, example("pearl", "planet", -1,
                "P, E, A and L are in the word, but they are not next to each other as typed here, "
                        + "so they are yellow. The flat edge on P still shows that P is the first letter. "
                        + "R is not in the word."));

        add(content, heading("Score"));
        add(content, text("You start with <b>1000</b> points. Each guess costs up to <b>120</b> points; guesses "
                + "that reveal new letters or new green pairs cost less. The winning guess is free. "
                + "At 0 points the game is over."));

        add(content, heading("Clue shop"));
        add(content, text("Press <b>Clues</b> to spend points on help: the <b>word length</b> (150), the "
                + "<b>first</b> or <b>last letter</b> (120 each), the <b>number of vowels</b> (80), or a "
                + "<b>pair question</b> (60) such as \"Does A come right before N?\". Clues you bought "
                + "are listed under the top bar, and the counter uses them too."));

        add(content, heading("Game modes"));
        add(content, text("Pick a mode with <b>New Game</b>:"));
        add(content, text("<b>Classic</b>: find one hidden word."));
        add(content, text("<b>Broken Word</b>: rebuild the word from its pieces in 6 guesses, without colours; see below."));
        add(content, text("<b>Chain</b>: find five words in a row. Each word starts with the last letter "
                + "of the word before, so you always know its first letter. Your score carries over and "
                + "every solved word gives a <b>+300</b> bonus."));
        add(content, heading("Broken Word mode"));
        add(content, text("The hidden word is cut into pieces of 2 or 3 letters and laid out on the "
                + "scratchpad. Between <b>3 and 5 fake pieces</b> are mixed in, and you are not told how many. "
                + "Many fakes are traps: together with some real pieces they spell other real words. "
                + "<b>One real piece is scrambled</b>, its letters in the wrong order, and nothing shows which "
                + "one. Click any grey piece to try another order of its letters. You have <b>6 guesses</b>, "
                + "and each wrong guess costs 100 points."));
        add(content, text("There are <b>no colours</b> in this mode: your guesses stay grey and the keyboard "
                + "does not change. Only the pieces answer. Guess a real word that contains a piece in its "
                + "original order: a real piece turns <span style='color:" + GREEN + "'><b>green</b></span> "
                + "(with an edge if it starts or ends the word), a fake one <b>cracks</b>. A piece also cracks "
                + "when one of its letters turns out not to be in the word. If a piece you typed stays grey, "
                + "its letters were in the wrong order: that is the scrambled one."));
        add(content, text("Drag the pieces into order and press <b>Use as guess</b>; cracked pieces are left "
                + "out automatically. <b>Reset pieces</b> puts everything back. The clue shop can also "
                + "<b>expose a fake</b> piece for 100 points."));

        add(content, heading("Scratchpad"));
        add(content, text("Press <b>Collect letters</b> to bring everything you have found into the pad: "
                + "green pieces stay locked together, yellow letters come one by one. Drag pieces to try "
                + "other orders. Click the pad to type into it, or drag keys from the keyboard into it. "
                + "Double-click a piece to remove it. <b>Use as guess</b> copies the pad into the word box."));

        add(content, heading("Possible words"));
        add(content, text("The counter at the top shows how many 4-7 letter words in the dictionary "
                + "still fit <b>every</b> clue you have seen. The dictionary also has rare words, "
                + "but the hidden word is always a common one. In Broken Word mode it is hidden; you see "
                + "your guesses left instead."));

        JButton close = new JButton("Let's play");
        close.setFont(new Font("Segoe UI", Font.BOLD, 13));
        close.setBackground(new Color(34, 197, 94));
        close.setForeground(Color.WHITE);
        close.setOpaque(true);
        close.setBorderPainted(false);
        close.setFocusPainted(false);
        close.setBorder(BorderFactory.createEmptyBorder(8, 22, 8, 22));
        close.setCursor(new Cursor(Cursor.HAND_CURSOR));
        close.addActionListener(e -> dispose());

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonRow.setOpaque(false);
        buttonRow.add(close);
        content.add(Box.createRigidArea(new Dimension(0, 14)));
        add(content, buttonRow);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        setContentPane(scroll);

        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setSize(540, 700);
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    private static void add(JPanel content, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(c);
    }

    private static JLabel heading(String s) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", Font.BOLD, 16));
        l.setForeground(HEADING);
        l.setBorder(new EmptyBorder(16, 0, 4, 0));
        return l;
    }

    private static JLabel text(String html) {
        JLabel l = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + html + "</body></html>");
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(TEXT);
        l.setBorder(new EmptyBorder(3, 0, 3, 0));
        return l;
    }

    private static JPanel example(String guess, String target, int split, String explanation) {
        return exampleBox(guess, new GuessRowPanel(GameEngine.evaluate(guess, target, split)), explanation);
    }

    private static JPanel exampleBox(String guess, GuessRowPanel row, String explanation) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(EXAMPLE_BG);
        box.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(6, 0, 6, 0),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(39, 39, 42), 1, true),
                        new EmptyBorder(8, 10, 10, 10))));

        JLabel caption = new JLabel("Guess: " + WordManager.displayWord(guess));
        caption.setFont(new Font("Segoe UI", Font.BOLD, 12));
        caption.setForeground(MUTED);
        caption.setAlignmentX(Component.CENTER_ALIGNMENT);

        row.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel explain = new JLabel("<html><body style='width:" + (TEXT_WIDTH - 30) + "px'>" + explanation + "</body></html>");
        explain.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        explain.setForeground(TEXT);
        explain.setBorder(new EmptyBorder(6, 4, 0, 4));
        explain.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(caption);
        box.add(row);
        box.add(explain);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
        return box;
    }
}