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

/** Zero-based coordinates. Records provide value equality for sets and maps. */
public record Cell(int row, int col) {
    public Cell offset(int dr, int dc) { return new Cell(row + dr, col + dc); }

    /** Name of the one-step direction from this cell to an adjacent cell. */
    public String directionTo(Cell next) {
        int dr = next.row - row;
        int dc = next.col - col;
        if (dr == -1 && dc == 0) return "Up";
        if (dr == 1 && dc == 0) return "Down";
        if (dr == 0 && dc == -1) return "Left";
        if (dr == 0 && dc == 1) return "Right";
        throw new IllegalArgumentException(next + " is not adjacent to " + this);
    }
}

