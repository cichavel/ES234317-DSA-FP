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

import java.util.List;

public final class GameState {
    private final Maze maze;
    private final PathFinder finder;
    private Cell player;
    private int moves;

    public GameState(Maze maze, PathFinder finder) {
        this.maze = maze;
        this.finder = finder;
        reset();
    }

    public Maze maze() { return maze; }
    public Cell player() { return player; }
    public int moves() { return moves; }
    public boolean won() { return player.equals(maze.exit()); }

    public void reset() {
        player = maze.start();
        moves = 0;
    }

    /** Return true only when the move is applied. */
    public boolean move(int dr, int dc) {
        if (won()) {
            return false;
        }
        Cell target = player.offset(dr, dc);
        if (!maze.neighbours(player).contains(target)) {
            return false;
        }
        player = target;
        moves++;
        return true;
    }

    public List<Cell> route() { return finder.path(maze, player, maze.exit()); }

    /** Fewest moves from the entrance to the exit, or -1 when the exit is unreachable. */
    public int shortestFromStart() {
        List<Cell> best = finder.path(maze, maze.start(), maze.exit());
        return best.isEmpty() ? -1 : best.size() - 1;
    }
}
