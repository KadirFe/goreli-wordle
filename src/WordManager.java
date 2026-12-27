import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class WordManager {
    private final Set<String> validWords = new HashSet<>();
    private final List<String> targetCandidates = new ArrayList<>();
    private final List<PossibleWordsTracker.Candidate> compounds = new ArrayList<>();
    private final Random random = new Random();
    private List<String> dictionaryCache;

    public WordManager(String fileName) {
        loadWords(fileName);
    }

    public static char normalizeChar(char c) {
        switch (c) {
            case 'I', 'i', '\u0130', '\u0131' -> {
                return 'i';
            }
            default -> {
                char lower = Character.toLowerCase(c);
                return (lower >= 'a' && lower <= 'z') ? lower : 0;
            }
        }
    }

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char n = normalizeChar(s.charAt(i));
            if (n != 0) sb.append(n);
        }
        return sb.toString();
    }

    public static char displayChar(char c) {
        char n = normalizeChar(c);
        return n == 0 ? c : Character.toUpperCase(n);
    }

    public static String displayWord(String s) {
        String n = normalize(s);
        StringBuilder sb = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) sb.append(displayChar(n.charAt(i)));
        return sb.toString();
    }

    private static boolean isPlainWord(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (normalizeChar(s.charAt(i)) == 0) return false;
        }
        return true;
    }

    public static final String TARGETS_FILE = "targets.txt";
    public static final String COMPOUNDS_FILE = "compounds.txt";

    private void loadWords(String fileName) {
        try (BufferedReader reader = openWordFile(fileName)) {
            if (reader != null) readDictionary(reader);
        } catch (Exception ignored) {}

        if (validWords.isEmpty()) {
            loadFallbackWords();
            return;
        }

        try (BufferedReader reader = openWordFile(TARGETS_FILE)) {
            if (reader != null) readTargets(reader);
        } catch (Exception ignored) {}

        try (BufferedReader reader = openWordFile(COMPOUNDS_FILE)) {
            if (reader != null) readCompounds(reader);
        } catch (Exception ignored) {}

        if (targetCandidates.isEmpty()) {
            for (String word : validWords) {
                if (word.length() >= 4 && word.length() <= 7) targetCandidates.add(word);
            }
            Collections.sort(targetCandidates);
        }
    }

    private BufferedReader openWordFile(String fileName) throws Exception {
        String userHome = System.getProperty("user.home");
        List<File> possibleLocations = new ArrayList<>();

        possibleLocations.add(new File(userHome + File.separator + "Desktop" + File.separator + "Wordle" + File.separator + fileName));
        possibleLocations.add(new File(userHome + File.separator + "Masa\u00FCst\u00FC" + File.separator + "Wordle" + File.separator + fileName));
        possibleLocations.add(new File(fileName));
        possibleLocations.add(new File("Wordle" + File.separator + fileName));

        for (File file : possibleLocations) {
            if (file.exists() && !file.isDirectory()) {
                return Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8);
            }
        }

        InputStream is = getClass().getClassLoader().getResourceAsStream(fileName);
        if (is != null) {
            return new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        }
        return null;
    }

    private static String cleanLine(String line) {
        String word = line.trim();
        if (word.startsWith("\uFEFF")) word = word.substring(1);
        if (!isPlainWord(word)) return null;
        return normalize(word);
    }

    private void readDictionary(BufferedReader reader) throws Exception {
        String line;
        while ((line = reader.readLine()) != null) {
            String word = cleanLine(line);
            if (word != null && word.length() >= 2) validWords.add(word);
        }
    }

    private void readTargets(BufferedReader reader) throws Exception {
        Set<String> seen = new HashSet<>();
        String line;
        while ((line = reader.readLine()) != null) {
            String word = cleanLine(line);
            if (word == null || word.length() < 4 || word.length() > 7) continue;
            if (!validWords.contains(word)) continue;
            if (seen.add(word)) targetCandidates.add(word);
        }
    }

    private void readCompounds(BufferedReader reader) throws Exception {
        Set<String> seen = new HashSet<>();
        String line;
        while ((line = reader.readLine()) != null) {
            String[] parts = line.trim().split("\\+");
            if (parts.length != 2) continue;
            String first = cleanLine(parts[0]);
            String second = cleanLine(parts[1]);
            if (first == null || second == null) continue;
            String word = first + second;
            if (!validWords.contains(word) || !validWords.contains(first) || !validWords.contains(second)) continue;
            if (seen.add(word)) compounds.add(new PossibleWordsTracker.Candidate(word, first.length()));
        }
    }

    private void loadFallbackWords() {
        validWords.clear();
        targetCandidates.clear();
        String[] fallback = {"planet", "silver", "garden", "window", "forest", "stream", "castle", "bread", "merit", "enable"};
        for (String w : fallback) {
            validWords.add(w);
            targetCandidates.add(w);
        }
    }

    public boolean isValidWord(String word) {
        return validWords.contains(normalize(word));
    }

    public List<String> getDictionaryWords(int minLength, int maxLength) {
        if (minLength == 4 && maxLength == 7 && dictionaryCache != null) return dictionaryCache;
        List<String> words = new ArrayList<>();
        for (String word : validWords) {
            if (word.length() >= minLength && word.length() <= maxLength) words.add(word);
        }
        Collections.sort(words);
        List<String> result = Collections.unmodifiableList(words);
        if (minLength == 4 && maxLength == 7) dictionaryCache = result;
        return result;
    }

    public List<PossibleWordsTracker.Candidate> getCompounds() {
        return Collections.unmodifiableList(compounds);
    }

    public boolean hasCompounds() {
        return !compounds.isEmpty();
    }

    public PossibleWordsTracker.Candidate getRandomCompound() {
        if (compounds.isEmpty()) return new PossibleWordsTracker.Candidate("sunflower", 3);
        return compounds.get(random.nextInt(compounds.size()));
    }

    public String getRandomTargetStartingWith(char first, Set<String> exclude) {
        List<String> options = new ArrayList<>();
        for (String w : targetCandidates) {
            if (w.charAt(0) == first && !exclude.contains(w)) options.add(w);
        }
        if (options.isEmpty()) return null;
        return options.get(random.nextInt(options.size()));
    }

    public List<String> buildChain(int length) {
        for (int attempt = 0; attempt < 200; attempt++) {
            List<String> chain = new ArrayList<>();
            Set<String> used = new HashSet<>();
            String current = getRandomTargetWord();
            chain.add(current);
            used.add(current);
            while (chain.size() < length) {
                String next = getRandomTargetStartingWith(current.charAt(current.length() - 1), used);
                if (next == null) break;
                chain.add(next);
                used.add(next);
                current = next;
            }
            if (chain.size() == length) return chain;
        }
        List<String> fallback = new ArrayList<>();
        for (int i = 0; i < length; i++) fallback.add(getRandomTargetWord());
        return fallback;
    }

    public List<String> getTargetCandidates() {
        return Collections.unmodifiableList(targetCandidates);
    }

    public String getRandomTargetWord() {
        if (targetCandidates.isEmpty()) return "merit";
        return targetCandidates.get(random.nextInt(targetCandidates.size()));
    }
}