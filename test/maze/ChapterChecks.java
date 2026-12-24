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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/** Checks for the three chapter maps. Run: java -cp out maze.ChapterChecks */
public final class ChapterChecks {
    private static void require(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        BfsFinder bfs = new BfsFinder();
        int[] shortest = {11, 21, 26};
        List<Chapter> voyage = Chapter.VOYAGE;
        require(voyage.size() == shortest.length, "jumlah chapter");
        require(voyage.get(0).maze() == MazeApp.DEMO, "chapter 1 tetap memakai peta dari dosen");

        for (int i = 0; i < shortest.length; i++) {
            Chapter ch = voyage.get(i);
            Maze m = ch.maze();
            List<Cell> route = bfs.path(m, m.start(), m.exit());
            require(route.size() - 1 == shortest[i], "chapter " + ch.numeral() + ": rute terpendek " + shortest[i]);
            require(route.get(0).equals(m.start()) && route.get(route.size() - 1).equals(m.exit()),
                    "chapter " + ch.numeral() + ": kedua ujung rute benar");
            for (int k = 1; k < route.size(); k++) {
                require(m.neighbours(route.get(k - 1)).contains(route.get(k)),
                        "chapter " + ch.numeral() + ": langkah " + k + " sah");
            }

            // Follow the hint from wherever the ship is now: it must win in exactly the shortest count.
            GameState g = new GameState(m, bfs);
            while (!g.won()) {
                Cell here = g.player(), next = g.route().get(1);
                require(g.move(next.row() - here.row(), next.col() - here.col()), "hint selalu langkah sah");
                require(g.moves() <= shortest[i], "hint tidak pernah memutar");
            }
            require(g.moves() == shortest[i], "chapter " + ch.numeral() + ": mengikuti hint = rute terpendek");
            for (int moveMs : new int[] {300, 400, 500}) {   // quick, normal and slow hands
                if (ch.lair() == null) break;
                int moves = fewestMoves(ch, bfs, moveMs, 1500);
                require(moves > 0, "chapter " + ch.numeral() + ": bisa menang dengan tempo " + moveMs + " ms");
                require(1500 + moves * moveMs < ch.seconds() * 1000, "chapter " + ch.numeral() + ": waktunya cukup");
            }
            if (i > 0) require(ch.from().equals(voyage.get(i - 1).to()), "cerita menyambung antar chapter");
        }
        require(voyage.get(0).lair() == null, "chapter 1 tanpa monster");
        hunterChecks(bfs);
        System.out.println("Tes chapter (3 peta) lolos.");
    }

    /** Ship, beast, and the time since the beast last moved. */
    private record Moment(Cell ship, Cell beast, int sinceStep) { }

    /**
     * Fewest ship moves (waiting counts) that win against the beast, or -1. The ship waits thinkMs
     * and then acts every moveMs. This is BFS again, over moments of the chase instead of cells.
     */
    private static int fewestMoves(Chapter ch, BfsFinder bfs, int moveMs, int thinkMs) {
        Maze m = ch.maze();
        Moment first = chase(new Moment(m.start(), ch.lair(), 0), thinkMs, ch, bfs);
        Map<Moment, Integer> moves = new HashMap<>();
        Queue<Moment> frontier = new ArrayDeque<>();
        if (first != null) { moves.put(first, 0); frontier.add(first); }
        while (!frontier.isEmpty()) {
            Moment now = frontier.remove();
            Moment later = chase(now, moveMs, ch, bfs);
            if (later == null) continue;   // caught while waiting for the next key press
            List<Cell> choices = m.neighbours(now.ship());
            choices.add(now.ship());
            for (Cell next : choices) {
                if (next.equals(m.exit())) return moves.get(now) + 1;
                Moment then = new Moment(next, later.beast(), later.sinceStep());
                if (next.equals(later.beast()) || moves.containsKey(then)) continue;
                moves.put(then, moves.get(now) + 1);
                frontier.add(then);
            }
        }
        return -1;
    }

    /** Let ms pass while the ship stays put; null when the beast reaches it. */
    private static Moment chase(Moment from, int ms, Chapter ch, BfsFinder bfs) {
        Hunter beast = new Hunter(ch.maze(), bfs, from.beast());
        int time = from.sinceStep() + ms;
        for (; time >= ch.stepMs(); time -= ch.stepMs()) {
            if (beast.step(from.ship())) return null;
        }
        return new Moment(from.ship(), beast.position(), time);
    }

    /** The beast on a straight lane, then behind a wall. */
    private static void hunterChecks(BfsFinder bfs) {
        Hunter beast = new Hunter(new Maze("S.....E"), bfs, new Cell(0, 3));
        require(!beast.step(new Cell(0, 0)) && beast.position().equals(new Cell(0, 2)), "monster maju satu kotak");
        require(!beast.step(new Cell(0, 5)) && beast.position().equals(new Cell(0, 3)), "monster mengikuti posisi kapal yang baru");
        require(beast.step(new Cell(0, 4)) && beast.at(new Cell(0, 4)), "monster sampai ke kapal: tertangkap");
        beast.reset();
        require(beast.position().equals(new Cell(0, 3)), "reset: monster kembali ke sarang");
        Hunter stuck = new Hunter(new Maze("S.#.E"), bfs, new Cell(0, 3));
        require(!stuck.step(new Cell(0, 0)) && stuck.position().equals(new Cell(0, 3)), "tanpa jalan: monster diam");
        System.out.println("Tes monster pengejar lolos.");
    }
}
