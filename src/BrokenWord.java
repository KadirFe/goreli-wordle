import java.util.*;

public class BrokenWord {

    public enum State { UNKNOWN, REAL, FAKE }

    public static final class Piece {
        public String text;
        final String original;
        public boolean scrambled;
        final boolean real;
        public State state = State.UNKNOWN;
        public boolean start;
        public boolean end;

        Piece(String text, boolean real) {
            this.text = text;
            this.original = text;
            this.real = real;
        }
    }

    public static final int MIN_DECOYS = 3;
    public static final int MAX_DECOYS = 5;
    public static final int MAX_GUESSES = 6;

    private final String target;
    private final List<Piece> pieces = new ArrayList<>();
    private final int realCount;
    private final List<String> realInOrder;
    private final int decoyCount;
    private String scrambledFrom;

    public BrokenWord(String target, List<String> decoyPool, Collection<String> trapWords, Random random) {
        this.target = target;
        this.decoyCount = MIN_DECOYS + random.nextInt(MAX_DECOYS - MIN_DECOYS + 1);

        List<String> parts = split(target, random);
        realCount = parts.size();
        realInOrder = List.copyOf(parts);
        for (String p : parts) pieces.add(new Piece(p, true));

        Set<String> used = new HashSet<>(parts);
        List<String> decoys = chooseTrapDecoys(parts, trapWords, used, random);
        for (String d : decoys) {
            pieces.add(new Piece(d, false));
            used.add(d);
        }

        Set<Character> targetLetters = new HashSet<>();
        for (char c : target.toCharArray()) targetLetters.add(c);
        List<String> shuffled = new ArrayList<>(decoyPool);
        Collections.shuffle(shuffled, random);
        int added = decoys.size();
        for (int pass = 0; pass < 2 && added < decoyCount; pass++) {
            for (String d : shuffled) {
                if (added >= decoyCount) break;
                if (used.contains(d) || target.contains(d)) continue;
                if (pass == 0 && !sharesLetter(d, targetLetters)) continue;
                pieces.add(new Piece(d, false));
                used.add(d);
                added++;
            }
        }
        Collections.shuffle(pieces, random);

        scrambleOne(random);
    }

    private void scrambleOne(Random random) {
        List<Piece> options = new ArrayList<>();
        for (Piece p : pieces) {
            if (p.real && p.text.length() == 3 && permutations(p.original).size() > 1) options.add(p);
        }
        if (options.isEmpty()) {
            for (Piece p : pieces) {
                if (p.real && permutations(p.original).size() > 1) options.add(p);
            }
        }
        Collections.shuffle(options, random);
        List<Piece> fallback = new ArrayList<>();
        for (Piece p : pieces) if (p.real && !options.contains(p)) fallback.add(p);
        Collections.shuffle(fallback, random);
        options.addAll(fallback);
        Set<String> taken = new HashSet<>();
        for (Piece q : pieces) taken.add(q.text);
        for (Piece p : options) {
            List<String> perms = new ArrayList<>(permutations(p.original));
            perms.remove(p.original);
            perms.removeIf(taken::contains);
            if (perms.isEmpty()) continue;
            p.text = perms.get(random.nextInt(perms.size()));
            p.scrambled = true;
            scrambledFrom = p.original;
            return;
        }
    }

    static List<String> permutations(String s) {
        TreeSet<String> out = new TreeSet<>();
        permute("", s, out);
        return new ArrayList<>(out);
    }

    private static void permute(String prefix, String rest, Set<String> out) {
        if (rest.isEmpty()) {
            out.add(prefix);
            return;
        }
        for (int i = 0; i < rest.length(); i++) {
            permute(prefix + rest.charAt(i), rest.substring(0, i) + rest.substring(i + 1), out);
        }
    }

    public static void cycle(Piece p) {
        if (p.state != State.UNKNOWN) return;
        List<String> perms = permutations(p.original);
        int i = perms.indexOf(p.text);
        p.text = perms.get((i + 1) % perms.size());
    }

    private List<String> chooseTrapDecoys(List<String> parts, Collection<String> trapWords,
                                          Set<String> used, Random random) {
        int k = parts.size();
        List<List<String>> options = new ArrayList<>();
        for (String w : trapWords) {
            if (w.equals(target) || w.length() < 4 || w.length() > 7) continue;
            for (List<String> split : splits(w, k)) {
                List<String> realLeft = new ArrayList<>(parts);
                List<String> extra = new ArrayList<>();
                boolean ok = true;
                for (String chunk : split) {
                    if (realLeft.remove(chunk)) continue;
                    if (target.contains(chunk) || used.contains(chunk)) {
                        ok = false;
                        break;
                    }
                    extra.add(chunk);
                }
                if (!ok || extra.isEmpty() || extra.size() == k) continue;
                if (extra.size() > decoyCount) continue;
                if (new HashSet<>(extra).size() != extra.size()) continue;
                options.add(extra);
            }
        }
        Collections.shuffle(options, random);
        options.sort(Comparator.comparingInt(List::size));

        List<String> chosen = new ArrayList<>();
        for (List<String> extra : options) {
            List<String> fresh = new ArrayList<>();
            for (String e : extra) if (!chosen.contains(e)) fresh.add(e);
            if (fresh.isEmpty()) continue;
            if (chosen.size() + fresh.size() > decoyCount) continue;
            chosen.addAll(fresh);
            if (chosen.size() >= decoyCount) break;
        }
        return chosen;
    }

    private static List<List<String>> splits(String w, int k) {
        List<List<String>> out = new ArrayList<>();
        splitRec(w, 0, k, new ArrayList<>(), out);
        return out;
    }

    private static void splitRec(String w, int pos, int k, List<String> cur, List<List<String>> out) {
        if (pos == w.length()) {
            if (cur.size() == k) out.add(new ArrayList<>(cur));
            return;
        }
        if (cur.size() >= k) return;
        for (int len = 2; len <= 3 && pos + len <= w.length(); len++) {
            cur.add(w.substring(pos, pos + len));
            splitRec(w, pos + len, k, cur, out);
            cur.remove(cur.size() - 1);
        }
    }

    private static boolean sharesLetter(String s, Set<Character> letters) {
        for (char c : s.toCharArray()) if (letters.contains(c)) return true;
        return false;
    }

    private static List<String> split(String word, Random random) {
        List<String> parts = new ArrayList<>();
        int i = 0;
        int n = word.length();
        while (i < n) {
            int left = n - i;
            int len;
            if (left <= 3) len = left;
            else if (left == 4) len = 2;
            else len = random.nextBoolean() ? 2 : 3;
            parts.add(word.substring(i, i + len));
            i += len;
        }
        return parts;
    }

    public static List<String> buildDecoyPool(Collection<String> commonWords) {
        Map<String, Integer> counts = new HashMap<>();
        for (String w : commonWords) {
            for (int len = 2; len <= 3; len++) {
                for (int i = 0; i + len <= w.length(); i++) {
                    counts.merge(w.substring(i, i + len), 1, Integer::sum);
                }
            }
        }
        List<String> pool = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            int min = e.getKey().length() == 2 ? 40 : 15;
            if (e.getValue() >= min) pool.add(e.getKey());
        }
        Collections.sort(pool);
        return pool;
    }

    public String target() {
        return target;
    }

    public List<Piece> pieces() {
        return Collections.unmodifiableList(pieces);
    }

    public List<String> realPiecesInOrder() {
        return realInOrder;
    }

    public List<String> fakePieces() {
        List<String> out = new ArrayList<>();
        for (Piece p : pieces) if (!p.real) out.add(p.original);
        return out;
    }

    public int decoyCount() {
        return decoyCount;
    }

    public String scrambledOriginal() {
        return scrambledFrom;
    }

    public int realCount() {
        return realCount;
    }

    public int fakesFound() {
        int n = 0;
        for (Piece p : pieces) if (p.state == State.FAKE) n++;
        return n;
    }

    public int realFound() {
        int n = 0;
        for (Piece p : pieces) if (p.state == State.REAL) n++;
        return n;
    }

    public void update(String guess, List<GameEngine.EvaluatedLetter> evaluated) {
        Set<Character> absent = new HashSet<>();
        for (int i = 0; i < guess.length(); i++) {
            char c = guess.charAt(i);
            boolean anyFound = false;
            for (int j = 0; j < guess.length(); j++) {
                if (guess.charAt(j) == c && evaluated.get(j).status != GameEngine.LetterStatus.ABSENT) anyFound = true;
            }
            if (!anyFound) absent.add(c);
        }

        for (Piece p : pieces) {
            if (p.state == State.FAKE) continue;
            int idx = guess.indexOf(p.original);
            if (idx >= 0) {
                p.text = p.original;
                p.scrambled = false;
                if (p.real) {
                    p.state = State.REAL;
                    if (evaluated.get(idx).isTargetStart && target.startsWith(p.original)) p.start = true;
                    if (evaluated.get(idx + p.original.length() - 1).isTargetEnd && target.endsWith(p.original)) p.end = true;
                } else {
                    p.state = State.FAKE;
                }
                continue;
            }
            if (p.state == State.UNKNOWN) {
                for (char c : p.original.toCharArray()) {
                    if (absent.contains(c)) {
                        p.state = State.FAKE;
                        p.text = p.original;
                        break;
                    }
                }
            }
        }
    }

    public Piece exposeFake(Random random) {
        List<Piece> hidden = new ArrayList<>();
        for (Piece p : pieces) if (!p.real && p.state == State.UNKNOWN) hidden.add(p);
        if (hidden.isEmpty()) return null;
        Piece p = hidden.get(random.nextInt(hidden.size()));
        p.state = State.FAKE;
        p.text = p.original;
        return p;
    }

    public boolean hasHiddenFake() {
        for (Piece p : pieces) if (!p.real && p.state == State.UNKNOWN) return true;
        return false;
    }

    public List<String> buildableWords(Collection<String> dictionary) {
        List<String> texts = new ArrayList<>();
        for (Piece p : pieces) texts.add(p.text);
        List<String> out = new ArrayList<>();
        boolean[] usedFlags = new boolean[texts.size()];
        for (String w : dictionary) {
            if (canBuild(w, 0, texts, usedFlags, 0)) out.add(w);
        }
        return out;
    }

    private boolean canBuild(String w, int pos, List<String> texts, boolean[] used, int count) {
        if (pos == w.length()) return count == realCount;
        if (count >= realCount) return false;
        for (int i = 0; i < texts.size(); i++) {
            if (used[i]) continue;
            String t = texts.get(i);
            if (w.startsWith(t, pos)) {
                used[i] = true;
                boolean ok = canBuild(w, pos + t.length(), texts, used, count + 1);
                used[i] = false;
                if (ok) return true;
            }
        }
        return false;
    }
}