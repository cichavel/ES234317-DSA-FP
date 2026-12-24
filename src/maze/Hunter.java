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

/**
 * Poseidon's beast. It chases the ship with the same PathFinder that gives the player hints, only
 * with other endpoints: from the beast to the ship instead of from the ship to the exit.
 * It does not wait for the ship: MazeApp calls {@link #step} from a Swing timer, on the same thread
 * as the key presses, so the two can never change the game at the same moment.
 */
final class Hunter {
    private final Maze maze;
    private final PathFinder finder;
    private final Cell lair;
    private Cell position;

    Hunter(Maze maze, PathFinder finder, Cell lair) {
        this.maze = maze;
        this.finder = finder;
        this.lair = lair;
        reset();
    }

    Cell position() { return position; }

    void reset() { position = lair; }

    boolean at(Cell ship) { return position.equals(ship); }

    /** Swim one square along a shortest path to the ship. True when that catches it. */
    boolean step(Cell ship) {
        // The ship moves too, so a fresh search every time: an old route may lead to an empty square.
        List<Cell> route = finder.path(maze, position, ship);
        if (route.size() > 1) position = route.get(1);
        return at(ship);
    }
}
