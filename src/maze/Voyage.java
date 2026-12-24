/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #6 - Warga Keren Bissmillah Cumlaude
 * 1 - 5026251027 - Veronica Ega Putri Habibie
 * 2 - 5026251043 - Tantrana Cinta Veliansyah
 * 3 - 5026251107 - Najwalina Azzahra
 */
package maze;

import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * The order of the screens: title, then one MazeApp per chapter. Every chapter gets its own
 * GameState with its own Maze, so nothing carries over from one map to the next.
 */
final class Voyage extends JPanel {
    private final CardLayout cards = new CardLayout();
    private final List<GameState> games = new ArrayList<>();
    private final List<MazeApp> screens = new ArrayList<>();

    Voyage(SoundBoard audio) {
        setLayout(cards);
        TitleScreen title = new TitleScreen(audio, () -> { audio.startMusic(); enter(0); });
        add(title, "title");
        Runnable menu = () -> {
            audio.stopMusic();
            cards.show(this, "title");
            title.ready();
        };
        int last = Chapter.VOYAGE.size() - 1;
        for (int i = 0; i <= last; i++) {
            Chapter chapter = Chapter.VOYAGE.get(i);
            GameState game = new GameState(chapter.maze(), new BfsFinder());
            int next = i == last ? 0 : i + 1;   // after Ithaca, SAIL AGAIN starts the voyage over
            MazeApp screen = new MazeApp(game, audio, chapter,
                    i == last ? this::journeySummary : null,
                    () -> { audio.restartMusic(); enter(next); }, menu);
            games.add(game);
            screens.add(screen);
            add(screen, chapter.numeral());
        }
    }

    private void enter(int i) {
        cards.show(this, Chapter.VOYAGE.get(i).numeral());
        screens.get(i).begin();
    }

    /** Moves over all chapters, next to the fewest possible. */
    private String journeySummary() {
        int moves = 0, best = 0;
        for (GameState g : games) {
            moves += g.moves();
            best += g.shortestFromStart();
        }
        return "WHOLE JOURNEY: " + moves + " MOVES  \u00b7  SHORTEST " + best;
    }
}
