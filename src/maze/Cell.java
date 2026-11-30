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

/** Zero-based coordinates. Records provide value equality for sets and maps. */
public record Cell(int row, int col) {
    public Cell offset(int dr, int dc) { return new Cell(row + dr, col + dc); }
}
