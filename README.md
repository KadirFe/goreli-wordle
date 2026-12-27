# Göreli Wordle (Relative Wordle)

A desktop word game in Java Swing. Unlike classic Wordle, a guess is judged by which letters stand **side by side** in the hidden word, not by their exact position. The length of the word (4 to 7 letters) is hidden too.

![Screenshot](docs/screenshot.png)

## Colors

| Color | Meaning |
| --- | --- |
| Green | These letters stand next to each other in the word, in this order |
| Yellow | The letter is in the word |
| Gray | The letter is not in the word |

Green letters lock together like jigsaw pieces. A flat edge marks the first or last letter of the word.

## Game modes

- **Classic:** find one hidden word.
- **Broken Word:** rebuild a word from its pieces in 6 guesses, with fake pieces mixed in.
- **Chain:** find five words in a row, each starting with the last letter of the one before.

You start with 1000 points, and a clue shop sells hints. After each guess, a counter shows how many dictionary words still fit every clue.

## Run

Requires JDK 21 or later. Run from the project folder, so the game finds its word lists:

```bash
javac -encoding UTF-8 -d out src/*.java
java -cp out RelativeWordleApp
```

## Structure

| File | Role |
| --- | --- |
| `src/GameEngine.java` | Compares a guess with the hidden word |
| `src/PossibleWordsTracker.java` | Removes words that no longer fit the clues |
| `src/WordManager.java` | Loads the word lists and picks the hidden words |
| `src/ScoreManager.java` | Keeps the score |
| `src/BrokenWord.java` | Broken Word mode |
| `src/RelativeWordleApp.java` | Main window |

The possible-word count runs on a background thread, so the window stays responsive.
