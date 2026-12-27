import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

public class PossibleWordsTracker {

    public record Candidate(String word, int split) {}

    private List<Candidate> remaining;

    public PossibleWordsTracker(Collection<String> words) {
        this.remaining = new ArrayList<>();
        for (String w : words) remaining.add(new Candidate(w, -1));
    }

    public static PossibleWordsTracker ofCandidates(Collection<Candidate> candidates) {
        PossibleWordsTracker t = new PossibleWordsTracker(List.of());
        t.remaining = new ArrayList<>(candidates);
        return t;
    }

    public synchronized int count() {
        return remaining.size();
    }

    public synchronized int applyGuess(String guess, List<GameEngine.EvaluatedLetter> feedback) {
        List<Candidate> next = new ArrayList<>();
        for (Candidate c : remaining) {
            if (sameFeedback(GameEngine.evaluate(guess, c.word(), c.split()), feedback)) {
                next.add(c);
            }
        }
        remaining = next;
        return remaining.size();
    }

    public synchronized int applyFilter(Predicate<String> keep) {
        remaining.removeIf(c -> !keep.test(c.word()));
        return remaining.size();
    }

    public synchronized int applyLength(int length) {
        return applyFilter(word -> word.length() == length);
    }

    static boolean sameFeedback(List<GameEngine.EvaluatedLetter> a, List<GameEngine.EvaluatedLetter> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            GameEngine.EvaluatedLetter x = a.get(i);
            GameEngine.EvaluatedLetter y = b.get(i);
            if (x.status != y.status
                    || x.glueToNext != y.glueToNext
                    || x.isTargetStart != y.isTargetStart
                    || x.isTargetEnd != y.isTargetEnd) {
                return false;
            }
        }
        return true;
    }
}