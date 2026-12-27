import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.ToIntFunction;
import java.util.prefs.Preferences;

public class RelativeWordleApp extends JFrame {

    public enum GameMode {
        CLASSIC("Classic", "Find one hidden word."),
        BROKEN("Broken Word", "Rebuild the word from its pieces in 6 guesses. No colours, hidden fakes, one hidden scrambled piece."),
        CHAIN("Chain", "Five words in a row. Each word starts with the last letter of the one before.");

        public final String title;
        public final String description;

        GameMode(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    private static final int CHAIN_LENGTH = 5;
    private static final int CHAIN_BONUS = 300;
    private static final int BROKEN_GUESS_COST = 100;
    private static final String PREF_HOW_TO_SEEN = "howToPlaySeen";
    private static final Color BG_DARK = new Color(18, 18, 19);
    private static final Color BAR_DARK = new Color(24, 24, 27);

    private final WordManager wordManager;
    private final ScoreManager scoreManager;

    private GameMode mode = GameMode.CLASSIC;
    private String targetWord;
    private int targetSplit = -1;
    private boolean roundOver = false;
    private final List<List<GameEngine.EvaluatedLetter>> guessHistory = new ArrayList<>();

    private List<String> chainWords = new ArrayList<>();
    private int chainIndex = 0;


    private final Set<ClueShopDialog.ClueType> knownClues = EnumSet.noneOf(ClueShopDialog.ClueType.class);
    private final List<String> clueTexts = new ArrayList<>();

    private PossibleWordsTracker tracker;
    private BrokenWord broken;
    private final Random brokenRandom = new Random();
    private List<String> decoyPool;
    private int guessesLeft;
    private int pendingCounterUpdates = 0;
    private final ExecutorService counterExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "possible-words-counter");
        t.setDaemon(true);
        return t;
    });

    private final JPanel historyPanel;
    private final JScrollPane scrollPane;
    private final JTextField inputField;
    private final JButton submitBtn;
    private final JButton cluesBtn;
    private final JButton giveUpBtn;
    private final JLabel statusLabel;
    private final JLabel scoreLabel;
    private final JLabel possibleLabel;
    private final JLabel cluesLabel;
    private final JPanel cluesBar;
    private final KeyboardPanel keyboardPanel;
    private final ScratchPadPanel scratchPad;

    public RelativeWordleApp() {
        wordManager = new WordManager("words.txt");
        scoreManager = new ScoreManager();

        setTitle("Mbasakk Wordle");
        setSize(620, 920);
        setMinimumSize(new Dimension(580, 800));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_DARK);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(BAR_DARK);
        topPanel.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel infoPanel = new JPanel(new GridLayout(3, 1, 0, 3));
        infoPanel.setOpaque(false);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        statusLabel.setForeground(new Color(220, 220, 225));

        scoreLabel = new JLabel(" ");
        scoreLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        scoreLabel.setForeground(new Color(245, 158, 11));

        possibleLabel = new JLabel(" ");
        possibleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        possibleLabel.setForeground(new Color(125, 211, 252));

        infoPanel.add(statusLabel);
        infoPanel.add(scoreLabel);
        infoPanel.add(possibleLabel);
        topPanel.add(infoPanel, BorderLayout.CENTER);

        JPanel rightBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtnPanel.setOpaque(false);

        cluesBtn = createStyledButton("Clues", new Color(217, 119, 6), Color.WHITE);
        cluesBtn.setToolTipText("Buy clues with your points");
        cluesBtn.addActionListener(e -> openClueShop());

        giveUpBtn = createStyledButton("Give Up", new Color(220, 38, 38), Color.WHITE);
        giveUpBtn.addActionListener(e -> handleGiveUp());

        JButton newGameBtn = createStyledButton("New Game \u25BE", new Color(79, 70, 229), Color.WHITE);
        JPopupMenu modeMenu = new JPopupMenu();
        for (GameMode m : GameMode.values()) {
            JMenuItem item = new JMenuItem("<html><b>" + m.title + "</b><br><span style='color:gray'>"
                    + m.description + "</span></html>");
            item.addActionListener(e -> startGame(m));
            modeMenu.add(item);
        }
        newGameBtn.addActionListener(e -> modeMenu.show(newGameBtn, 0, newGameBtn.getHeight()));

        JButton helpBtn = createStyledButton("?", new Color(63, 63, 70), Color.WHITE);
        helpBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        helpBtn.setToolTipText("How to play");
        helpBtn.addActionListener(e -> showHowToPlay());

        rightBtnPanel.add(cluesBtn);
        rightBtnPanel.add(giveUpBtn);
        rightBtnPanel.add(newGameBtn);
        rightBtnPanel.add(helpBtn);
        topPanel.add(rightBtnPanel, BorderLayout.EAST);

        cluesLabel = new JLabel(" ");
        cluesLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cluesLabel.setForeground(new Color(253, 230, 138));
        cluesBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        cluesBar.setBackground(new Color(41, 37, 36));
        cluesBar.add(cluesLabel);
        cluesBar.setVisible(false);

        JPanel north = new JPanel(new BorderLayout());
        north.add(topPanel, BorderLayout.NORTH);
        north.add(cluesBar, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        historyPanel = new JPanel();
        historyPanel.setLayout(new BoxLayout(historyPanel, BoxLayout.Y_AXIS));
        historyPanel.setBackground(BG_DARK);
        historyPanel.setBorder(new EmptyBorder(12, 0, 12, 0));

        JPanel historyWrapper = new JPanel(new BorderLayout());
        historyWrapper.setBackground(BG_DARK);
        historyWrapper.add(historyPanel, BorderLayout.NORTH);

        scrollPane = new JScrollPane(historyWrapper);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(BG_DARK);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        scratchPad = new ScratchPadPanel(() -> guessHistory, this::useScratchAsGuess);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(BG_DARK);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(scratchPad, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);

        JPanel bottomContainer = new JPanel();
        bottomContainer.setLayout(new BoxLayout(bottomContainer, BoxLayout.Y_AXIS));
        bottomContainer.setBackground(BG_DARK);

        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        inputPanel.setBackground(BAR_DARK);
        inputPanel.setBorder(new EmptyBorder(8, 0, 8, 0));

        JLabel wordLbl = new JLabel("WORD:");
        wordLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        wordLbl.setForeground(new Color(161, 161, 170));

        inputField = new JTextField(12);
        inputField.setFont(new Font("Segoe UI", Font.BOLD, 18));
        inputField.setHorizontalAlignment(JTextField.CENTER);
        inputField.setBackground(new Color(39, 39, 42));
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(Color.WHITE);
        inputField.setBorder(BorderFactory.createLineBorder(new Color(82, 82, 91), 1));
        inputField.setPreferredSize(new Dimension(190, 38));
        inputField.addActionListener(this::handleGuess);

        ((AbstractDocument) inputField.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr) throws BadLocationException {
                super.insertString(fb, offset, WordManager.displayWord(text), attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
                super.replace(fb, offset, length, text == null ? null : WordManager.displayWord(text), attrs);
            }
        });

        inputField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                scratchPad.setActive(false);
            }
        });

        submitBtn = createStyledButton("Guess", new Color(34, 197, 94), Color.WHITE);
        submitBtn.setPreferredSize(new Dimension(85, 38));
        submitBtn.addActionListener(this::handleGuess);

        inputPanel.add(wordLbl);
        inputPanel.add(inputField);
        inputPanel.add(submitBtn);

        keyboardPanel = new KeyboardPanel(this::handleVirtualKey);
        keyboardPanel.setLetterDragListener(scratchPad);

        bottomContainer.add(inputPanel);
        bottomContainer.add(keyboardPanel);
        add(bottomContainer, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                inputField.requestFocusInWindow();
                if (!howToPlaySeen()) {
                    SwingUtilities.invokeLater(() -> showHowToPlay());
                }
            }
        });

        startGame(GameMode.CLASSIC);
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFocusable(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        return btn;
    }

    private void startGame(GameMode newMode) {
        mode = newMode;
        scoreManager.reset();
        targetSplit = -1;

        switch (mode) {
            case CLASSIC -> targetWord = wordManager.getRandomTargetWord();
            case BROKEN -> {
                String t;
                do {
                    t = wordManager.getRandomTargetWord();
                } while (t.length() < 5);
                if (decoyPool == null) decoyPool = BrokenWord.buildDecoyPool(wordManager.getTargetCandidates());
                broken = new BrokenWord(t, decoyPool, wordManager.getTargetCandidates(), brokenRandom);
                targetWord = t;
            }
            case CHAIN -> {
                chainWords = wordManager.buildChain(CHAIN_LENGTH);
                chainIndex = 0;
                targetWord = chainWords.get(0);
            }
        }
        startRound();
    }

    private void startRound() {
        roundOver = false;
        guessHistory.clear();
        knownClues.clear();
        clueTexts.clear();
        scoreManager.resetKnowledge();
        scratchPad.clear();
        scratchPad.setActive(false);
        historyPanel.removeAll();
        historyPanel.revalidate();
        historyPanel.repaint();
        keyboardPanel.resetKeys();
        scratchPad.setTray(mode == GameMode.BROKEN ? broken.pieces() : null);
        inputField.setEnabled(true);
        submitBtn.setEnabled(true);
        cluesBtn.setEnabled(true);
        giveUpBtn.setEnabled(true);
        inputField.setText("");

        tracker = new PossibleWordsTracker(wordManager.getDictionaryWords(4, 7));
        guessesLeft = BrokenWord.MAX_GUESSES;
        pendingCounterUpdates = 0;

        if (mode == GameMode.CHAIN && chainIndex > 0) {
            char first = targetWord.charAt(0);
            knownClues.add(ClueShopDialog.ClueType.FIRST_LETTER);
            clueTexts.add("Starts with " + WordManager.displayChar(first));
            tracker.applyFilter(w -> w.charAt(0) == first);
        }

        showPossibleCount(tracker.count());
        refreshStatus();
        refreshScore(null);
        refreshClues();
        inputField.requestFocusInWindow();
    }

    private void refreshStatus() {
        String text = switch (mode) {
            case CLASSIC -> "Classic";
            case BROKEN -> "Broken \u00B7 green " + broken.realFound() + " \u00B7 cracked " + broken.fakesFound();
            case CHAIN -> "Chain \u00B7 word " + (chainIndex + 1) + "/" + CHAIN_LENGTH;
        };
        statusLabel.setText(text);
    }

    private void refreshScore(Integer lastDeduction) {
        String text = "Score: " + scoreManager.getCurrentScore();
        if (lastDeduction != null) text += " (-" + lastDeduction + ")";
        scoreLabel.setText(text);
    }

    private void refreshClues() {
        cluesLabel.setText("Clues: " + String.join("   \u00B7   ", clueTexts));
        cluesBar.setVisible(!clueTexts.isEmpty());
        cluesBar.getParent().revalidate();
    }

    private void showHowToPlay() {
        new HowToPlayDialog(this).setVisible(true);
        markHowToPlaySeen();
        inputField.requestFocusInWindow();
    }

    private static boolean howToPlaySeen() {
        try {
            return Preferences.userRoot().node("relative-wordle").getBoolean(PREF_HOW_TO_SEEN, false);
        } catch (Exception e) {
            return false;
        }
    }

    private static void markHowToPlaySeen() {
        try {
            Preferences.userRoot().node("relative-wordle").putBoolean(PREF_HOW_TO_SEEN, true);
        } catch (Exception ignored) {}
    }

    private void updatePossibleWords(ToIntFunction<PossibleWordsTracker> update) {
        if (mode == GameMode.BROKEN) {
            showPossibleCount(0);
            return;
        }
        PossibleWordsTracker current = tracker;
        pendingCounterUpdates++;
        possibleLabel.setText(counterLabel() + ": counting...");
        counterExecutor.submit(() -> {
            int count = update.applyAsInt(current);
            SwingUtilities.invokeLater(() -> {
                if (current != tracker) return;
                pendingCounterUpdates--;
                if (pendingCounterUpdates == 0) showPossibleCount(count);
            });
        });
    }

    private String counterLabel() {
        return "Possible words";
    }

    private void showPossibleCount(int count) {
        if (mode == GameMode.BROKEN) {
            possibleLabel.setText("Guesses left: " + guessesLeft + " of " + BrokenWord.MAX_GUESSES);
            possibleLabel.setToolTipText("Broken Word gives you " + BrokenWord.MAX_GUESSES + " guesses");
            return;
        }
        if (count == 1) {
            possibleLabel.setText("Only 1 possible word left!");
        } else {
            possibleLabel.setText(String.format("%s: %,d", counterLabel(), count));
        }
        possibleLabel.setToolTipText("How many 4-7 letter dictionary words still fit every clue");
    }

    private void handleVirtualKey(String key) {
        if (roundOver) return;

        if (scratchPad.isActive()) {
            if (key.equals("ENTER")) {
                scratchPad.useAsGuess();
            } else if (key.equals("\u232B")) {
                scratchPad.removeLastUserLetter();
            } else {
                scratchPad.addUserLetter(key.charAt(0));
            }
            return;
        }

        if (key.equals("ENTER")) {
            handleGuess(null);
        } else if (key.equals("\u232B")) {
            String text = inputField.getText();
            if (!text.isEmpty()) {
                inputField.setText(text.substring(0, text.length() - 1));
            }
        } else {
            inputField.setText(inputField.getText() + key);
        }
        inputField.requestFocusInWindow();
    }

    private void handleGuess(ActionEvent e) {
        if (roundOver) return;
        String guess = WordManager.normalize(inputField.getText());

        if (guess.length() < 2) {
            JOptionPane.showMessageDialog(this, "Please enter at least 2 letters!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!wordManager.isValidWord(guess)) {
            JOptionPane.showMessageDialog(this, "'" + WordManager.displayWord(guess) + "' is not a valid word!", "Dictionary Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<GameEngine.EvaluatedLetter> evaluated = GameEngine.evaluate(guess, targetWord, targetSplit);
        if (mode == GameMode.BROKEN) {
            broken.update(guess, evaluated);
            scratchPad.refreshTray();
            if (!guess.equals(targetWord)) guessesLeft--;
            refreshStatus();
        }
        guessHistory.add(evaluated);
        updatePossibleWords(t -> t.applyGuess(guess, evaluated));

        boolean blind = mode == GameMode.BROKEN;
        if (!blind) {
            for (GameEngine.EvaluatedLetter el : evaluated) {
                keyboardPanel.updateKeyColor(el.letter, el.status);
            }
        }

        boolean won = guess.equals(targetWord);
        if (won) {
            refreshScore(null);
        } else if (blind) {
            scoreManager.spend(BROKEN_GUESS_COST);
            refreshScore(BROKEN_GUESS_COST);
        } else {
            refreshScore(scoreManager.evaluateGuessScore(evaluated));
        }

        historyPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        GuessRowPanel row = new GuessRowPanel(evaluated, blind && !won);
        historyPanel.add(row);
        historyPanel.revalidate();
        historyPanel.repaint();
        inputField.setText("");

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });

        if (won) {
            SwingUtilities.invokeLater(this::onWordSolved);
        } else if (mode == GameMode.BROKEN && guessesLeft <= 0) {
            SwingUtilities.invokeLater(() -> onWordFailed("You used all " + BrokenWord.MAX_GUESSES + " guesses."));
        } else if (scoreManager.isBankrupt()) {
            SwingUtilities.invokeLater(() -> onWordFailed("You ran out of points."));
        }
    }

    private void useScratchAsGuess(String word) {
        if (roundOver || word.isEmpty()) return;
        inputField.setText(word);
        inputField.requestFocusInWindow();
    }

    private void openClueShop() {
        if (roundOver) return;
        Set<ClueShopDialog.ClueType> offered = mode == GameMode.BROKEN
                ? EnumSet.allOf(ClueShopDialog.ClueType.class)
                : EnumSet.range(ClueShopDialog.ClueType.LENGTH, ClueShopDialog.ClueType.PAIR);
        Set<ClueShopDialog.ClueType> unavailable = EnumSet.noneOf(ClueShopDialog.ClueType.class);
        unavailable.addAll(knownClues);
        if (mode == GameMode.BROKEN && !broken.hasHiddenFake()) {
            unavailable.add(ClueShopDialog.ClueType.EXPOSE_FAKE);
        }
        ClueShopDialog shop = new ClueShopDialog(this, scoreManager.getCurrentScore(), unavailable, offered);
        shop.setVisible(true);
        ClueShopDialog.Purchase p = shop.getResult();
        if (p == null) return;

        ClueShopDialog.ClueType type = p.type();
        scoreManager.spend(type.cost);
        refreshScore(type.cost);

        String word = targetWord;
        switch (type) {
            case LENGTH -> {
                int length = word.length();
                knownClues.add(type);
                clueTexts.add(length + " letters");
                updatePossibleWords(t -> t.applyLength(length));
            }
            case FIRST_LETTER -> {
                char c = word.charAt(0);
                knownClues.add(type);
                clueTexts.add("Starts with " + WordManager.displayChar(c));
                updatePossibleWords(t -> t.applyFilter(w -> w.charAt(0) == c));
            }
            case LAST_LETTER -> {
                char c = word.charAt(word.length() - 1);
                knownClues.add(type);
                clueTexts.add("Ends with " + WordManager.displayChar(c));
                updatePossibleWords(t -> t.applyFilter(w -> w.charAt(w.length() - 1) == c));
            }
            case VOWELS -> {
                int vowels = countVowels(word);
                knownClues.add(type);
                clueTexts.add(vowels + (vowels == 1 ? " vowel" : " vowels"));
                updatePossibleWords(t -> t.applyFilter(w -> countVowels(w) == vowels));
            }
            case EXPOSE_FAKE -> {
                BrokenWord.Piece fake = broken.exposeFake(brokenRandom);
                if (fake != null) {
                    String text = fake.text;
                    clueTexts.add(WordManager.displayWord(text) + " is fake");
                    updatePossibleWords(t -> t.applyFilter(w -> !w.contains(text)));
                    scratchPad.refreshTray();
                    refreshStatus();
                }
            }
            case PAIR -> {
                String pair = "" + p.first() + p.second();
                boolean yes = word.contains(pair);
                String label = WordManager.displayChar(p.first()) + "\u2192" + WordManager.displayChar(p.second());
                clueTexts.add(label + (yes ? " yes" : " no"));
                updatePossibleWords(t -> t.applyFilter(w -> w.contains(pair) == yes));
                JOptionPane.showMessageDialog(this,
                        yes ? "Yes! " + label.replace("\u2192", " comes right before ") + " in the hidden word."
                            : "No. " + label.replace("\u2192", " never comes right before ") + " in the hidden word.",
                        "Pair question", JOptionPane.INFORMATION_MESSAGE);
            }
        }
        refreshClues();

        if (scoreManager.isBankrupt()) {
            onWordFailed("You ran out of points.");
        }
    }

    private String piecesText() {
        if (mode != GameMode.BROKEN || broken == null) return "";
        List<String> real = new ArrayList<>();
        for (String t : broken.realPiecesInOrder()) real.add(WordManager.displayWord(t));
        List<String> fake = new ArrayList<>();
        for (String t : broken.fakePieces()) fake.add(WordManager.displayWord(t));
        String scrambled = broken.scrambledOriginal();
        return "\n\nReal pieces: " + String.join(" + ", real)
                + "\nFake pieces (" + fake.size() + "): " + String.join(", ", fake)
                + (scrambled == null ? "" : "\nScrambled piece: " + WordManager.displayWord(scrambled));
    }

    private static int countVowels(String w) {
        int n = 0;
        for (int i = 0; i < w.length(); i++) {
            if ("aeiou".indexOf(w.charAt(i)) >= 0) n++;
        }
        return n;
    }

    private void handleGiveUp() {
        if (roundOver) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to give up this word?", "Give Up",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            onWordFailed("You gave up.");
        }
    }

    private String shownWord() {
        String w = WordManager.displayWord(targetWord);
        if (targetSplit > 0) return w.substring(0, targetSplit) + " + " + w.substring(targetSplit);
        return w;
    }

    private void onWordSolved() {
        int score = scoreManager.getCurrentScore();
        switch (mode) {
            case CLASSIC, BROKEN -> {
                JOptionPane.showMessageDialog(this, "Congratulations! You found the hidden word: " + shownWord()
                        + "\nFinal score: " + score + piecesText(), "You Won!", JOptionPane.INFORMATION_MESSAGE);
                endRound("You won!");
            }
            case CHAIN -> {
                if (chainIndex < CHAIN_LENGTH - 1) {
                    scoreManager.add(CHAIN_BONUS);
                    String next = chainWords.get(chainIndex + 1);
                    JOptionPane.showMessageDialog(this, "Word " + (chainIndex + 1) + " of " + CHAIN_LENGTH + " solved: "
                            + shownWord() + "\nBonus: +" + CHAIN_BONUS + " points"
                            + "\n\nThe next word starts with " + WordManager.displayChar(next.charAt(0)) + ".",
                            "Chain", JOptionPane.INFORMATION_MESSAGE);
                    chainIndex++;
                    targetWord = next;
                    startRound();
                } else {
                    JOptionPane.showMessageDialog(this, "Chain complete! All " + CHAIN_LENGTH + " words found:\n"
                            + chainSummary(CHAIN_LENGTH) + "\n\nFinal score: " + score,
                            "You Won!", JOptionPane.INFORMATION_MESSAGE);
                    endRound("Chain complete!");
                }
            }
        }
    }

    private void onWordFailed(String reason) {
        if (roundOver) return;
        switch (mode) {
            case CLASSIC, BROKEN -> {
                JOptionPane.showMessageDialog(this, reason + "\nThe hidden word was: " + shownWord() + piecesText(),
                        "Game Over", JOptionPane.INFORMATION_MESSAGE);
                endRound("Game over \u00B7 " + shownWord());
            }
            case CHAIN -> {
                int score = scoreManager.getCurrentScore();
                JOptionPane.showMessageDialog(this, reason + "\nThe hidden word was: " + shownWord()
                        + "\n\nThe chain ended at word " + (chainIndex + 1) + " of " + CHAIN_LENGTH + "."
                        + (chainIndex > 0 ? "\nWords found: " + chainSummary(chainIndex) : "")
                        + "\nFinal score: " + score, "Chain broken", JOptionPane.INFORMATION_MESSAGE);
                endRound("Chain broken at word " + (chainIndex + 1));
            }
        }
    }

    private String chainSummary(int count) {
        List<String> words = new ArrayList<>();
        for (int i = 0; i < count; i++) words.add(WordManager.displayWord(chainWords.get(i)));
        return String.join(" \u2192 ", words);
    }

    private void endRound(String statusText) {
        roundOver = true;
        inputField.setEnabled(false);
        submitBtn.setEnabled(false);
        cluesBtn.setEnabled(false);
        giveUpBtn.setEnabled(false);
        keyboardPanel.setKeysEnabled(false);
        statusLabel.setText(statusText);
        refreshScore(null);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new RelativeWordleApp().setVisible(true));
    }
}