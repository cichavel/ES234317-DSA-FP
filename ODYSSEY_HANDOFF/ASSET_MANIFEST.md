# ASSET MANIFEST

All paths below are relative to the repository root after `ODYSSEY_HANDOFF/` is extracted there.

## Player sprites

| File | Size | Use |
|---|---:|---|
| `ODYSSEY_HANDOFF/assets/player/ship_up.png` | 128×128 RGBA | Player sailing upward |
| `ODYSSEY_HANDOFF/assets/player/ship_down.png` | 128×128 RGBA | Player sailing downward |
| `ODYSSEY_HANDOFF/assets/player/ship_left.png` | 128×128 RGBA | Player sailing left |
| `ODYSSEY_HANDOFF/assets/player/ship_right.png` | 128×128 RGBA | Player sailing right |

The directional sprites are rotations of the same ship design. Use the direction of the most recent successful movement. Keep the sprite centered on the current `GameState` player cell.

## Walkable ocean tiles

| File | Size | Use |
|---|---:|---|
| `ODYSSEY_HANDOFF/assets/tiles/ocean_01.png` | 128×128 RGB | Primary walkable sea tile |
| `ODYSSEY_HANDOFF/assets/tiles/ocean_02.png` | 128×128 RGB | Visual variation |
| `ODYSSEY_HANDOFF/assets/tiles/ocean_03.png` | 128×128 RGB | Visual variation |
| `ODYSSEY_HANDOFF/assets/tiles/ocean_04.png` | 128×128 RGB | Visual variation |

These textures are not guaranteed to be perfectly seamless. Use them conservatively and select variants deterministically (for example, from row/column) so the appearance does not flicker between repaint calls. The path grid must remain easy to read.

## Obstacles / blocked cells

| File | Size | Use |
|---|---:|---|
| `ODYSSEY_HANDOFF/assets/obstacles/cyclops.png` | 160×160 RGBA | Cyclops / Polyphemus obstacle |
| `ODYSSEY_HANDOFF/assets/obstacles/scylla_tentacles.png` | 160×160 RGBA | Scylla tentacles |
| `ODYSSEY_HANDOFF/assets/obstacles/charybdis_whirlpool.png` | 160×160 RGBA | Charybdis whirlpool |
| `ODYSSEY_HANDOFF/assets/obstacles/rocky_reef.png` | 160×160 RGBA | Rocky reef |
| `ODYSSEY_HANDOFF/assets/obstacles/shipwreck.png` | 160×160 RGBA | Shipwreck |

Every one of these is purely visual decoration for a cell that is already a wall (`#`). Never make a wall passable or derive collision from the image.

## Start and finish landmarks

| File | Size | Use |
|---|---:|---|
| `ODYSSEY_HANDOFF/assets/locations/troy_start.png` | 289×142 RGB | Troy — start landmark |
| `ODYSSEY_HANDOFF/assets/locations/ithaca_finish.png` | 300×143 RGB | Ithaca — finish landmark |

These are opaque scenic panels rather than transparent single-cell sprites. Use them as compact cards, small map labels, or a visual accent beside the board. Keep logical `S` and `E` coordinates unchanged and do not let the panels cover paths.

## Audio drop folder

Place audio files in `ODYSSEY_HANDOFF/assets/audio/`:

- `intro_theme.wav` — optional short opening/game-start music. Plays once after START is clicked, for a maximum of 60 seconds, and does not loop.
- `move.wav` — play only after a successful move.
- `collision.wav` — play when the player attempts an invalid move into a wall / blocked direction.
- `victory.wav` — play once when the exit is reached.
- `button_click.wav` — optional UI click sound.

Use WAV PCM if possible for compatibility with Java Sound. No internet streaming or remote URLs. Missing audio must never crash the game. See `assets/audio/ADD_AUDIO_HERE.md`.

## Visual references

`ODYSSEY_HANDOFF/references/` contains the team's three reference images: Greek coastal city/architecture, Cyclops, and Greek sailing ship, plus a generated style reference board. These are for visual direction only; the individual files in `assets/` are the intended in-game sprites.
