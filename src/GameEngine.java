import java.util.*;

public class GameEngine {
    public enum LetterStatus {
        ABSENT,
        PRESENT,
        ADJACENT
    }

    public static class EvaluatedLetter {
        public char letter;
        public LetterStatus status;
        public boolean glueToNext;
        public boolean isTargetStart;
        public boolean isTargetEnd;

        public EvaluatedLetter(char letter) {
            this.letter = letter;
            this.status = LetterStatus.ABSENT;
            this.glueToNext = false;
            this.isTargetStart = false;
            this.isTargetEnd = false;
        }
    }

    public static List<EvaluatedLetter> evaluate(String guess, String target) {
        return evaluate(guess, target, -1);
    }

    public static List<EvaluatedLetter> evaluate(String guess, String target, int split) {
        guess = WordManager.normalize(guess);
        target = WordManager.normalize(target);

        int n = guess.length();
        int m = target.length();

        List<EvaluatedLetter> evaluated = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            evaluated.add(new EvaluatedLetter(guess.charAt(i)));
        }

        boolean[] guessUsed = new boolean[n];
        boolean[] targetUsed = new boolean[m];

        for (int len = n; len >= 2; len--) {
            for (int i = 0; i <= n - len; i++) {
                if (anyUsed(guessUsed, i, len)) continue;

                String sub = guess.substring(i, i + len);
                int idx = findBestOccurrence(target, sub, targetUsed, split);
                if (idx == -1) continue;

                for (int k = 0; k < len; k++) {
                    guessUsed[i + k] = true;
                    targetUsed[idx + k] = true;
                    EvaluatedLetter el = evaluated.get(i + k);
                    el.status = LetterStatus.ADJACENT;
                    if (k < len - 1) {
                        el.glueToNext = true;
                    }
                }

                if (isStartBoundary(idx, split)) {
                    evaluated.get(i).isTargetStart = true;
                }
                if (isEndBoundary(idx + len, m, split)) {
                    evaluated.get(i + len - 1).isTargetEnd = true;
                }
            }
        }

        for (int i = 0; i < n; i++) {
            if (guessUsed[i]) continue;

            char c = guess.charAt(i);
            int slot = findYellowSlot(target, c, targetUsed, split);
            EvaluatedLetter el = evaluated.get(i);

            if (slot == -1) {
                el.status = LetterStatus.ABSENT;
                continue;
            }

            targetUsed[slot] = true;
            guessUsed[i] = true;
            el.status = LetterStatus.PRESENT;
            if (isStartBoundary(slot, split)) {
                el.isTargetStart = true;
            }
            if (isEndBoundary(slot + 1, m, split)) {
                el.isTargetEnd = true;
            }
        }

        return evaluated;
    }

    private static boolean anyUsed(boolean[] used, int from, int len) {
        for (int k = 0; k < len; k++) {
            if (used[from + k]) return true;
        }
        return false;
    }

    private static boolean rangeFree(boolean[] used, int from, int len) {
        return !anyUsed(used, from, len);
    }

    private static boolean isStartBoundary(int index, int split) {
        return index == 0 || (split > 0 && index == split);
    }

    private static boolean isEndBoundary(int endExclusive, int length, int split) {
        return endExclusive == length || (split > 0 && endExclusive == split);
    }

    private static int findBestOccurrence(String target, String sub, boolean[] targetUsed, int split) {
        int m = target.length();
        int len = sub.length();
        int firstFree = -1;

        int pos = 0;
        while (pos <= m - len) {
            int idx = target.indexOf(sub, pos);
            if (idx == -1) break;

            if (rangeFree(targetUsed, idx, len)) {
                if (isStartBoundary(idx, split) || isEndBoundary(idx + len, m, split)) {
                    return idx;
                }
                if (firstFree == -1) {
                    firstFree = idx;
                }
            }
            pos = idx + 1;
        }
        return firstFree;
    }

    private static int findYellowSlot(String target, char c, boolean[] targetUsed, int split) {
        int m = target.length();
        if (m == 0) return -1;

        int[] preferred = split > 0 ? new int[]{0, m - 1, split, split - 1} : new int[]{0, m - 1};
        for (int j : preferred) {
            if (j >= 0 && j < m && !targetUsed[j] && target.charAt(j) == c) return j;
        }
        for (int j = 0; j < m; j++) {
            if (!targetUsed[j] && target.charAt(j) == c) return j;
        }
        return -1;
    }
}