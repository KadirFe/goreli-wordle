import java.util.*;

public class ScoreManager {
    public static final int INITIAL_SCORE = 1000;
    private static final int BASE_COST = 120;

    private int currentScore;
    private final Set<Character> knownPresentLetters = new HashSet<>();
    private final Set<String> knownAdjacentPairs = new HashSet<>();

    public ScoreManager() {
        this.currentScore = INITIAL_SCORE;
    }

    public void reset() {
        this.currentScore = INITIAL_SCORE;
        resetKnowledge();
    }

    public void resetKnowledge() {
        this.knownPresentLetters.clear();
        this.knownAdjacentPairs.clear();
    }

    public boolean canAfford(int cost) {
        return currentScore >= cost;
    }

    public int spend(int cost) {
        currentScore = Math.max(0, currentScore - cost);
        return currentScore;
    }

    public int add(int points) {
        currentScore += points;
        return currentScore;
    }

    public int evaluateGuessScore(List<GameEngine.EvaluatedLetter> evaluatedLetters) {
        double successMultiplier = 0.0;
        int n = evaluatedLetters.size();

        for (int i = 0; i < n; i++) {
            GameEngine.EvaluatedLetter el = evaluatedLetters.get(i);

            if (el.status == GameEngine.LetterStatus.PRESENT && !knownPresentLetters.contains(el.letter)) {
                successMultiplier += 0.12;
                knownPresentLetters.add(el.letter);
            }

            if (el.glueToNext && i < n - 1) {
                char c1 = el.letter;
                char c2 = evaluatedLetters.get(i + 1).letter;
                String pair = "" + c1 + c2;

                if (!knownAdjacentPairs.contains(pair)) {
                    if (knownPresentLetters.contains(c1) && knownPresentLetters.contains(c2)) {
                        successMultiplier += 0.35;
                    } else {
                        successMultiplier += 0.25;
                    }
                    knownAdjacentPairs.add(pair);
                    knownPresentLetters.add(c1);
                    knownPresentLetters.add(c2);
                }
            }
        }

        successMultiplier = Math.min(1.0, successMultiplier);
        int deduction = (int) Math.round(BASE_COST * (1.0 - successMultiplier));
        currentScore = Math.max(0, currentScore - deduction);

        return deduction;
    }

    public int getCurrentScore() {
        return currentScore;
    }

    public boolean isBankrupt() {
        return currentScore <= 0;
    }
}