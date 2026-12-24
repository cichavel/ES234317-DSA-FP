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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class BfsFinder implements PathFinder {
    @Override
    public List<Cell> path(Maze maze, Cell from, Cell to) {
        Queue<Cell> frontier = new ArrayDeque<>();
        Map<Cell, Cell> parent = new HashMap<>();

        frontier.add(from);
        parent.put(from, null);

        while (!frontier.isEmpty()) {
            Cell current = frontier.remove();
            if (current.equals(to)) break;

            for (Cell next : maze.neighbours(current)) {
                if (!parent.containsKey(next)) {
                    parent.put(next, current);
                    frontier.add(next);
                }
            }
        }

        if (!parent.containsKey(to)) return List.of();

        List<Cell> route = new ArrayList<>();
        for (Cell c = to; c != null; c = parent.get(c)) {
            route.add(c);
        }
        Collections.reverse(route);
        return route;
    }
}
