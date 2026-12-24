# Maze Escape: Odyssey, The Journey Home
Final project ES234317 Algorithm and Data Structures, Group #6 - Warga Keren Bissmillah Cumlaude.
- 5026251027 - Veronica Ega Putri Habibie
- 5026251043 - Tantrana Cinta Veliansyah
- 5026251107 - Najwalina Azzahra

## Build, run, and test
Requires JDK 17 or newer. Run from this directory:

    javac --release 17 -d out "@sources.txt"
    java -cp out maze.MazeApp
    java -cp out maze.Checks milestones
    java -cp out maze.ChapterChecks

## How to play
Sail from S to E with the arrow keys or the buttons. Rocks and monsters block the way.
Hint shows the shortest route from the current position. Each chapter has a limited number of hints.
In chapters II and III, arrive before the beast or the storm catches the ship.

## Code
- Maze.neighbours: legal moves (graph edges)
- GameState.move: player position, move count, victory
- BfsFinder.path: shortest path with breadth-first search
- Hunter: the beast, which uses the same BfsFinder to reach the ship
- Chapter and Voyage: the three maps and their order
