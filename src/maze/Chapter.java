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

import java.awt.Color;
import java.util.List;

/**
 * One part of the voyage: a fixed maze plus the story told around it. The rules are the same in
 * every chapter. Only the map, the art and the words change, so Maze, GameState and BfsFinder
 * need no special case for any of them. {@code seconds} is the time until Poseidon's storm, 0 for
 * no limit. {@code lair} is where his beast starts, or null when nothing hunts the ship; it swims
 * one square every {@code stepMs}. The two are balanced, so both can end a voyage.
 */
record Chapter(String numeral, String title, Island from, Island to, Maze maze, int hints, int seconds, Cell lair, int stepMs,
               List<String> hazards,
               Color mood, List<String> intro, List<String> arrival) {

    /** A place the ship leaves or reaches. The tint tells islands that share a sprite apart. */
    record Island(String name, String art, Color tint) { }

    private static final Island TROY = new Island("TROY", "locations/troy_start.png", null);
    private static final Island AEOLIA = new Island("AEOLIA", "locations/ithaca_finish.png", new Color(200, 215, 235, 105));
    private static final Island AEAEA = new Island("AEAEA", "locations/ithaca_finish.png", new Color(120, 60, 150, 95));
    private static final Island ITHACA = new Island("ITHACA", "locations/ithaca_finish.png", null);

    private static final String CYCLOPS = "obstacles/cyclops.png";
    private static final String SCYLLA = "obstacles/scylla_tentacles.png";
    private static final String CHARYBDIS = "obstacles/charybdis_whirlpool.png";
    private static final String REEF = "obstacles/rocky_reef.png";
    static final String WRECK = "obstacles/shipwreck.png";

    /** The whole voyage in order. Each chapter starts on the island where the last one ended. */
    static final List<Chapter> VOYAGE = List.of(
            new Chapter("I", "THE MONSTER'S CAVE", TROY, AEOLIA, MazeApp.DEMO, 1, 0, null, 0,
                    List.of(CYCLOPS, REEF, REEF), new Color(10, 28, 48, 45),
                    List.of("Troy has fallen. After ten years of war,\ntwelve ships turn for home.",
                            "Hunger leads you to the wrong shore.\nThe one who lives there has a single eye.",
                            "Slip past the Cyclops before he wakes."),
                    List.of("You escaped, but you shouted your name across the water.",
                            "Now Poseidon, his father, knows whom to hunt.")),
            new Chapter("II", "LAND OF GIANTS", AEOLIA, AEAEA,
                    new Maze("S.#.......", ".#....##..", "..#..##...", ".#...#.#..", "........#E"),
                    1, 14, new Cell(0, 8), 1000,
                    List.of(REEF, WRECK, REEF), new Color(170, 185, 195, 60),
                    List.of("The wind god gave you a fair wind.\nYour crew opened the bag and let it go.",
                            "Now giants hurl rocks from the cliffs.\nEleven of your twelve ships are lost.",
                            "Poseidon's beast hunts the last one.\nLand before his storm, or the sea takes you."),
                    List.of("Circe turns your men into pigs, then sets them free.",
                            "In the land of the dead, a prophet tells you the way home.")),
            new Chapter("III", "THE WHIRLPOOL", AEAEA, ITHACA,
                    new Maze("S.#....#..##.", ".#...#..#....", ".#...##...#..", "..#....#..#..", "........##..E"),
                    2, 18, new Cell(2, 8), 1100,
                    List.of(CHARYBDIS, SCYLLA, SCYLLA), new Color(40, 16, 70, 95),
                    List.of("On one side Scylla,\nwho takes six sailors at a time.",
                            "On the other Charybdis,\nwho swallows the sea itself.",
                            "There is no safe way home.\nThere is only the shortest one."),
                    List.of("Past the whirlpool and the Sun god's sacred herd,",
                            "you have finally returned home.")));

    /** Fixed choice per wall cell, so the art never changes between repaints. */
    String hazardAt(int r, int c) { return hazards.get(Math.floorMod(r * 2 + c * 3 + r * c, hazards.size())); }
}
