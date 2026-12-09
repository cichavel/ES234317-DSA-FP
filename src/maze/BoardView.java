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

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Paints the maze as one continuous sea. It only reads Maze and GameState: walls, start, exit,
 * position and moves always come from the model. The only state kept here is cosmetic: the
 * ship's heading, where the ship is drawn while it glides into the cell the model already moved
 * it to, and short-lived effects (glide, splash, collision, victory) driven by a Swing Timer
 * that stops as soon as no effect is running.
 */
final class BoardView extends JComponent {
    static final int TILE = 84;
    private static final int PAD = 14;
    /** Ship motion: a glide into an open cell and a bump against a blocked edge take about as long. */
    private static final int GLIDE_MS = 150;
    private static final int BUMP_MS = 170;
    private static final float BUMP_PX = 9f;
    private static final int SPLASH_MS = 450;
    private static final int COLLISION_MS = 320;   // impact burst; the ship's bump is the first BUMP_MS
    static final int VICTORY_MS = 1100;

    private enum Kind { GLIDE, SPLASH, COLLISION, VICTORY }

    /** One running effect. Effects never touch the model. */
    private record Fx(Kind kind, Cell at, int dr, int dc, long start, int duration) {
        float progress(long now) { return Math.min(1f, (now - start) / (float) duration); }
    }

    private final GameState game;
    private final Supplier<Cell> hint;
    private final List<Fx> effects = new ArrayList<>();
    private final Timer animation;
    private Timer victoryDelay;
    private String heading = "ship_right.png";
    // Drawn ship position in cell units while gliding; the model's position is already final.
    private float fromRow, fromCol, toRow, toCol;
    private long glideStart;

    BoardView(GameState game, Supplier<Cell> hint) {
        this.game = game;
        this.hint = hint;
        Maze maze = game.maze();
        setPreferredSize(new Dimension(maze.width() * TILE + 2 * PAD, maze.height() * TILE + 2 * PAD));
        settle(game.player());
        animation = new Timer(16, e -> {
            long now = System.currentTimeMillis();
            effects.removeIf(f -> now - f.start() > f.duration());
            if (effects.isEmpty()) ((Timer) e.getSource()).stop();
            repaint();
        });
    }

    /**
     * Successful move: turn the ship, glide it from where it is drawn now into the new cell, and
     * splash there. A move during a glide starts from the drawn spot, so the ship never jumps.
     */
    void sailed(int dr, int dc) {
        heading = dr < 0 ? "ship_up.png" : dr > 0 ? "ship_down.png" : dc < 0 ? "ship_left.png" : "ship_right.png";
        long now = System.currentTimeMillis();
        float[] here = drawnCell(now);
        fromRow = here[0];
        fromCol = here[1];
        toRow = game.player().row();
        toCol = game.player().col();
        glideStart = now;
        start(new Fx(Kind.GLIDE, game.player(), dr, dc, now, GLIDE_MS));
        start(new Fx(Kind.SPLASH, game.player(), dr, dc, now, SPLASH_MS));
    }

    private void settle(Cell p) {
        fromRow = toRow = p.row();
        fromCol = toCol = p.col();
        glideStart = 0;
    }

    /** Where the ship is drawn, in cell units: eased from the glide start to the model's cell. */
    private float[] drawnCell(long now) {
        float t = Math.min(1f, (now - glideStart) / (float) GLIDE_MS);
        float e = 1f - (1f - t) * (1f - t) * (1f - t);   // ease-out: quick start, soft landing
        return new float[] {fromRow + (toRow - fromRow) * e, fromCol + (toCol - fromCol) * e};
    }

    /** Rejected move: impact at the edge the ship tried to cross, plus a short recoil. */
    void blocked(int dr, int dc) {
        start(new Fx(Kind.COLLISION, game.player(), Integer.signum(dr), Integer.signum(dc),
                System.currentTimeMillis(), COLLISION_MS));
    }

    /** Arrival at Ithaca: golden glow and sparkles, then run {@code then} (shows the victory screen). */
    void celebrate(Runnable then) {
        start(new Fx(Kind.VICTORY, game.maze().exit(), 0, 0, System.currentTimeMillis(), VICTORY_MS));
        if (victoryDelay != null) victoryDelay.stop();
        victoryDelay = new Timer(VICTORY_MS, e -> then.run());
        victoryDelay.setRepeats(false);
        victoryDelay.start();
    }

    void restarted() {
        heading = "ship_right.png";
        settle(game.player());
        effects.clear();
        animation.stop();
        if (victoryDelay != null) victoryDelay.stop();
        repaint();
    }

    private void start(Fx fx) {
        effects.add(fx);
        if (!animation.isRunning()) animation.start();
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = OdysseyArt.smooth(g0);
        Maze maze = game.maze();
        int bw = maze.width() * TILE, bh = maze.height() * TILE;
        int x0 = (getWidth() - bw) / 2, y0 = (getHeight() - bh) / 2;
        long now = System.currentTimeMillis();

        OdysseyArt.frame(g, x0 - PAD, y0 - PAD, bw + 2 * PAD, bh + 2 * PAD, 16);
        paintSea(g, x0, y0, bw, bh);

        for (int r = 0; r < maze.height(); r++) {
            for (int c = 0; c < maze.width(); c++) {
                if (!maze.open(new Cell(r, c))) paintHazard(g, r, c, x0 + c * TILE, y0 + r * TILE);
            }
        }
        landmark(g, maze.start(), x0, y0, "locations/troy_start.png", "TROY", OdysseyArt.SEAFOAM);
        landmark(g, maze.exit(), x0, y0, "locations/ithaca_finish.png", "ITHACA", OdysseyArt.GOLD);

        Cell h = hint.get();
        if (h != null) paintHint(g, h, x0, y0);
        for (Fx f : effects) if (f.kind() == Kind.SPLASH) paintWake(g, f, x0, y0, now);
        for (Fx f : effects) if (f.kind() == Kind.VICTORY) paintGlow(g, f, x0, y0, now);
        paintShip(g, game.player(), x0, y0, now);
        for (Fx f : effects) {
            switch (f.kind()) {
                case SPLASH -> paintDroplets(g, f, x0, y0, now);
                case COLLISION -> paintImpact(g, f, x0, y0, now);
                case VICTORY -> paintSparkles(g, f, x0, y0, now);
                default -> { }   // GLIDE only moves the ship (paintShip)
            }
        }
        g.dispose();
    }

    /** One continuous ocean image, cropped to the board's proportions and scaled once (cached). */
    private void paintSea(Graphics2D g, int x0, int y0, int bw, int bh) {
        BufferedImage sea = OdysseyArt.cover("tiles/ocean_background.png", bw, bh);
        if (sea != null) {
            g.drawImage(sea, x0, y0, null);
        } else {
            g.setPaint(new GradientPaint(x0, y0, OdysseyArt.TEAL, x0, y0 + bh, OdysseyArt.NAVY));
            g.fillRect(x0, y0, bw, bh);
        }
        // Soft vignette for depth, then tiny marks where four squares meet: enough to count
        // squares without drawing a table over the sea. The grid itself (Maze) is unchanged.
        g.setPaint(new RadialGradientPaint(new Point2D.Float(x0 + bw / 2f, y0 + bh / 2f), Math.max(bw, bh) * 0.75f,
                new float[] {0.55f, 1f}, new Color[] {OdysseyArt.alpha(OdysseyArt.DEEP, 0), OdysseyArt.alpha(OdysseyArt.DEEP, 120)}));
        g.fillRect(x0, y0, bw, bh);
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 60));
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int c = 1; c < game.maze().width(); c++) {
            for (int r = 1; r < game.maze().height(); r++) {
                int x = x0 + c * TILE, y = y0 + r * TILE;
                g.drawLine(x - 4, y, x + 4, y);
                g.drawLine(x, y - 4, x, y + 4);
            }
        }
    }

    /**
     * A wall cell, styled by what lives there so the three kinds read apart at a glance:
     * creatures (Cyclops, Scylla) are full size over a dark red danger shadow, Charybdis is a
     * whirlpool sunk into the water with no shadow, and reefs / wrecks sit lower and smaller on a
     * dark rock shadow. The sprites are transparent PNGs with their own foam, drawn as they are
     * (aspect kept, no mask). No frame, no box: every wall cell still blocks exactly as before.
     */
    private void paintHazard(Graphics2D g, int r, int c, int x, int y) {
        String art = OdysseyArt.obstacleFor(r, c);
        boolean creature = art.contains("cyclops") || art.contains("scylla");
        boolean whirlpool = art.contains("charybdis");
        float cx = x + TILE / 2f, cy = y + TILE / 2f;
        int size = creature ? TILE + 2 : whirlpool ? TILE + 6 : TILE - 8;

        if (whirlpool) {
            g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), TILE * 0.42f, new float[] {0f, 1f},
                    new Color[] {OdysseyArt.alpha(new Color(0x041019), 150), OdysseyArt.alpha(OdysseyArt.DEEP, 0)}));
            g.fill(new Ellipse2D.Float(cx - TILE * 0.42f, cy - TILE * 0.42f, TILE * 0.84f, TILE * 0.84f));
        } else {
            Color shade = creature ? new Color(0x4A1414) : OdysseyArt.DEEP;
            g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy + 10), TILE * 0.5f, new float[] {0f, 1f},
                    new Color[] {OdysseyArt.alpha(shade, creature ? 130 : 110), OdysseyArt.alpha(shade, 0)}));
            g.fill(new Ellipse2D.Float(x - 2, y + 6, TILE + 4, TILE));
        }

        BufferedImage sprite = OdysseyArt.scaled(art, size, size);
        int sx = Math.round(cx - size / 2f), sy = Math.round(cy - size / 2f) + (creature ? -2 : whirlpool ? 0 : 5);
        if (sprite != null) {
            g.drawImage(sprite, sx, sy, null);
        } else {
            g.setColor(new Color(0x5B5E63));
            g.fill(new Ellipse2D.Float(x + 14, y + 18, TILE - 28, TILE - 30));
        }
    }

    /** Island sprites have a 512 px canvas with transparent margins; this size keeps the land in its cell. */
    private static final int ISLAND = TILE + 8;

    /**
     * Troy or Ithaca: the whole island sprite (transparent, with its own coast and foam) drawn in
     * its S / E cell, no card or frame, over a soft glow in the endpoint's colour, and named below.
     * While the ship sits on the island the island fades back so the ship stays easy to find.
     */
    private void landmark(Graphics2D g, Cell p, int x0, int y0, String rel, String name, Color accent) {
        float cx = x0 + p.col() * TILE + TILE / 2f, cy = y0 + p.row() * TILE + TILE / 2f;
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy + 4), TILE * 0.55f, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(accent, 70), OdysseyArt.alpha(accent, 0)}));
        g.fill(new Ellipse2D.Float(cx - TILE * 0.55f, cy + 4 - TILE * 0.55f, TILE * 1.1f, TILE * 1.1f));

        BufferedImage island = OdysseyArt.scaled(rel, ISLAND, ISLAND);
        float[] ship = drawnCell(System.currentTimeMillis());
        float near = 1f - Math.min(1f, Math.abs(ship[0] - p.row()) + Math.abs(ship[1] - p.col()));
        Composite before = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(1f - 0.45f * near));
        if (island != null) {
            g.drawImage(island, Math.round(cx - ISLAND / 2f), Math.round(cy - ISLAND / 2f) - 4, null);
        } else {
            g.setColor(accent.darker());
            g.fill(new Ellipse2D.Float(cx - 26, cy - 18, 52, 36));
        }
        g.setComposite(before);

        int baseline = y0 + p.row() * TILE + TILE - 6;
        g.setFont(OdysseyArt.text(Font.BOLD, 11f, 0.14f));
        g.setColor(OdysseyArt.alpha(Color.BLACK, 200));
        OdysseyArt.centered(g, name, Math.round(cx) + 1, baseline + 1);
        g.setColor(accent.brighter());
        OdysseyArt.centered(g, name, Math.round(cx), baseline);
    }

    private void paintHint(Graphics2D g, Cell p, int x0, int y0) {
        int x = x0 + p.col() * TILE, y = y0 + p.row() * TILE;
        g.setColor(OdysseyArt.alpha(OdysseyArt.GOLD, 70));
        g.fillOval(x + 14, y + 14, TILE - 28, TILE - 28);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(OdysseyArt.GOLD);
        g.drawOval(x + 14, y + 14, TILE - 28, TILE - 28);
        g.setFont(OdysseyArt.display(Font.BOLD, 28f, 0f));
        OdysseyArt.centered(g, "+", x + TILE / 2, y + TILE / 2 + 10);
    }

    /**
     * The ship is the one thing the player must always find: a soft shadow under it, a warm halo
     * that no other object has, and a sprite whose hull fills most of one square. Drawn at the glide
     * position, plus a quick bump toward a blocked edge.
     */
    private void paintShip(Graphics2D g, Cell p, int x0, int y0, long now) {
        float[] at = drawnCell(now);
        float x = x0 + at[1] * TILE, y = y0 + at[0] * TILE;
        for (Fx f : effects) {
            if (f.kind() == Kind.COLLISION) {
                float t = Math.min(1f, (now - f.start()) / (float) BUMP_MS);
                double push = Math.sin(Math.PI * t) * BUMP_PX;
                x += f.dc() * push;
                y += f.dr() * push;
            }
        }
        float cx = x + TILE / 2f, cy = y + TILE / 2f;
        g.setColor(OdysseyArt.alpha(Color.BLACK, 70));
        g.fill(new Ellipse2D.Float(cx - 26, cy - 14 + 6, 52, 30));
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), TILE * 0.5f, new float[] {0f, 0.6f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, 120), OdysseyArt.alpha(OdysseyArt.GOLD, 45),
                        OdysseyArt.alpha(OdysseyArt.GOLD, 0)}));
        g.fill(new Ellipse2D.Float(cx - TILE * 0.5f, cy - TILE * 0.5f, TILE, TILE));
        int size = TILE;   // the art fills about 87% of its canvas, so the hull stays inside the square
        BufferedImage ship = OdysseyArt.scaled("player/" + heading, size, size);
        if (ship != null) {
            g.drawImage(ship, Math.round(cx - size / 2f), Math.round(cy - size / 2f), null);
        } else {
            g.setColor(new Color(0xB8321F));
            g.fill(new Ellipse2D.Float(cx - 18, cy - 18, 36, 36));
        }
    }

    private static float centerX(Cell p, int x0) { return x0 + p.col() * TILE + TILE / 2f; }
    private static float centerY(Cell p, int y0) { return y0 + p.row() * TILE + TILE / 2f; }

    /** Expanding rings at the new cell and a fading foam trail from the cell the ship left. */
    private void paintWake(Graphics2D g, Fx f, int x0, int y0, long now) {
        float t = f.progress(now), fade = 1f - t;
        float cx = centerX(f.at(), x0), cy = centerY(f.at(), y0);
        g.setStroke(new BasicStroke(3.5f));
        for (int i = 0; i < 2; i++) {
            float rad = 16 + (t + i * 0.3f) * 34;
            g.setColor(OdysseyArt.alpha(Color.WHITE, (int) (235 * fade)));
            g.draw(new Ellipse2D.Float(cx - rad, cy - rad * 0.6f, rad * 2, rad * 1.2f));
        }
        float bx = cx - f.dc() * TILE, by = cy - f.dr() * TILE;
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(OdysseyArt.alpha(Color.WHITE, (int) (120 * fade)));
        g.drawLine(Math.round(bx), Math.round(by), Math.round(cx - f.dc() * 18), Math.round(cy - f.dr() * 18));
    }

    private void paintDroplets(Graphics2D g, Fx f, int x0, int y0, long now) {
        float t = f.progress(now), fade = 1f - t;
        float cx = centerX(f.at(), x0), cy = centerY(f.at(), y0);
        g.setColor(OdysseyArt.alpha(new Color(0xEFFFFC), (int) (250 * fade)));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.3;
            float d = 18 + t * 30, rr = 5 * fade + 1.5f;
            g.fill(new Ellipse2D.Float((float) (cx + Math.cos(a) * d) - rr, (float) (cy + Math.sin(a) * d * 0.7 - t * 10) - rr, rr * 2, rr * 2));
        }
    }

    /** White water burst at the blocked edge, so the hit reads even though nothing moves. */
    private void paintImpact(Graphics2D g, Fx f, int x0, int y0, long now) {
        float t = f.progress(now), fade = 1f - t;
        float ix = centerX(f.at(), x0) + f.dc() * TILE * 0.48f, iy = centerY(f.at(), y0) + f.dr() * TILE * 0.48f;
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 9; i++) {
            double a = i * 2 * Math.PI / 9;
            float in = 6 + t * 10, out = 14 + t * 18;
            g.setColor(OdysseyArt.alpha(i % 3 == 0 ? OdysseyArt.GOLD : Color.WHITE, (int) (235 * fade)));
            g.drawLine(Math.round(ix + (float) Math.cos(a) * in), Math.round(iy + (float) Math.sin(a) * in),
                    Math.round(ix + (float) Math.cos(a) * out), Math.round(iy + (float) Math.sin(a) * out));
        }
        float rad = 6 + t * 20;
        g.setColor(OdysseyArt.alpha(Color.WHITE, (int) (200 * fade)));
        g.draw(new Ellipse2D.Float(ix - rad, iy - rad, rad * 2, rad * 2));
    }

    private void paintGlow(Graphics2D g, Fx f, int x0, int y0, long now) {
        float t = f.progress(now);
        float cx = centerX(f.at(), x0), cy = centerY(f.at(), y0);
        float rad = TILE * (0.6f + t * 1.1f);
        int a = (int) (210 * Math.sin(Math.PI * Math.min(1f, t * 1.3f)));
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), rad, new float[] {0f, 0.45f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, Math.max(0, a)),
                        OdysseyArt.alpha(OdysseyArt.GOLD, Math.max(0, a / 3)), OdysseyArt.alpha(OdysseyArt.GOLD, 0)}));
        g.fill(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    private void paintSparkles(Graphics2D g, Fx f, int x0, int y0, long now) {
        float t = f.progress(now), fade = 1f - t * t;
        float cx = centerX(f.at(), x0), cy = centerY(f.at(), y0);
        for (int i = 0; i < 14; i++) {
            double a = i * 2 * Math.PI / 14 + t * 1.5;
            float d = 18 + t * (50 + (i % 3) * 14);
            star(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d, 4 + (i % 2) * 3 * fade,
                    OdysseyArt.alpha(i % 2 == 0 ? OdysseyArt.GOLD : Color.WHITE, (int) (255 * fade)));
        }
    }

    private static void star(Graphics2D g, float x, float y, float s, Color color) {
        Polygon p = new Polygon();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            float rr = i % 2 == 0 ? s * 2 : s * 0.5f;
            p.addPoint(Math.round(x + (float) Math.cos(a) * rr), Math.round(y + (float) Math.sin(a) * rr));
        }
        g.setColor(color);
        g.fillPolygon(p);
    }
}
