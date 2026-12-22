/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #7
 * 1 - 5026251027 - Veronica Ega Putri Habibie
 * 2 - 5026251043 - Tantrana Cinta Veliansyah
 * 3 - 5026251107 - Najwalina Azzahra
 */
package maze;

import java.util.List;

public final class Checks {
    static void require(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        Maze m = new Maze("S#E", "...");
        PathFinder bfs = new BfsFinder();
        GameState g = new GameState(m, bfs);
        require(!m.open(new Cell(0, 1)), "wall");
        require(!m.open(new Cell(-1, 0)), "boundary");
        require(m.open(m.exit()), "exit is walkable");
        require(g.moves() == 0 && g.player().equals(m.start()), "initial state");
        System.out.println("Supplied model checks passed.");
        if (args.length == 0) return;

        require(m.neighbours(m.start()).equals(List.of(new Cell(1, 0))), "A: neighbours");
        require(!g.move(0, 1) && g.moves() == 0, "B: wall leaves state unchanged");
        require(g.move(1, 0) && g.moves() == 1, "B: legal move");

        // ===== Tes minggu 1 (najwalina) =====
        require(m.neighbours(new Cell(0, 1)).isEmpty(), "A: tembok tidak punya tetangga");
        require(m.neighbours(new Cell(5, 5)).isEmpty(), "A: di luar peta tidak punya tetangga");
        require(m.neighbours(new Cell(1, 1)).equals(List.of(new Cell(1, 0), new Cell(1, 2))), "A: lorong");
        require(m.neighbours(new Cell(1, 0)).contains(new Cell(0, 0)), "A: jalan dua arah");
        Maze j = new Maze("S.E", "...", "...");
        require(j.neighbours(new Cell(1, 1)).size() == 4, "A: persimpangan punya 4 tetangga");
        Maze se = new Maze("SE");
        GameState s = new GameState(se, bfs);
        require(!s.move(0, -1) && s.moves() == 0, "B: ke kiri dari start ditolak");
        require(!s.move(1, 1) && s.moves() == 0, "B: diagonal ditolak");
        require(s.move(0, 1) && s.won() && s.moves() == 1, "B: ke kanan langsung menang");
        require(!s.move(0, -1) && s.moves() == 1, "B: setelah menang tidak bisa jalan");
        s.reset();
        require(s.player().equals(se.start()) && s.moves() == 0, "B: restart kembali ke awal");
        System.out.println("Tes minggu 1 (A dan B) lolos.");

        g.reset();
        List<Cell> route = g.route();
        require(route.size() == 5 && route.get(0).equals(m.start())
                && route.get(4).equals(m.exit()), "C: four-step detour");
        System.out.println("First three milestones passed. Add the remaining guide cases.");

        // ===== Tes minggu 2 (BFS: loop, tanpa jalan, singleton) =====
        Maze loopMaze = new Maze("S.", ".E");
        List<Cell> loopRoute = bfs.path(loopMaze, loopMaze.start(), loopMaze.exit());
        require(loopRoute.size() == 3
                && loopRoute.get(0).equals(loopMaze.start())
                && loopRoute.get(2).equals(loopMaze.exit()), "C: loop shortest path (2 moves)");

        Maze blocked = new Maze("S#E");
        List<Cell> noPathRoute = bfs.path(blocked, blocked.start(), blocked.exit());
        require(noPathRoute.isEmpty(), "C: unreachable exit returns empty list");

        Cell sameCell = m.start();
        List<Cell> singletonRoute = bfs.path(m, sameCell, sameCell);
        require(singletonRoute.equals(List.of(sameCell)), "C: singleton route when from equals to");
        System.out.println("Tes minggu 2 (BFS) lolos.");

        // ===== Tes tambahan minggu 3 (Vero) =====
        require(new Cell(0, 0).directionTo(new Cell(1, 0)).equals("Down"), "Fitur: arah Down");
        require(new Cell(1, 1).directionTo(new Cell(1, 2)).equals("Right"), "Fitur: arah Right");
        require(new GameState(MazeApp.DEMO, bfs).shortestFromStart() == 11, "Fitur: DEMO terpendek 11 langkah");
        require(new GameState(blocked, bfs).shortestFromStart() == -1, "Fitur: tanpa jalan = -1");
        System.out.println("Tes minggu 3 (fitur) lolos.");
    }
}