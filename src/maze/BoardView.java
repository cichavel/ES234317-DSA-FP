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
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Paints the maze as one continuous sea. It only reads Maze and GameState: walls, start, exit,
 * position and moves always come from the model. The only state kept here is cosmetic: the
 * ship's heading and short-lived effects (splash, collision, victory) driven by a Swing Timer
 * that stops as soon as no effect is running.
 */
final class BoardView extends JComponent {
    static final int TILE = 84;
    private static final int PAD = 14;
    private static final int SPLASH_MS = 450;
    private static final int COLLISION_MS = 380;
    static final int VICTORY_MS = 1100;

    private enum Kind { SPLASH, COLLISION, VICTORY }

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

    BoardView(GameState game, Supplier<Cell> hint) {
        this.game = game;
        this.hint = hint;
        Maze maze = game.maze();
        setPreferredSize(new Dimension(maze.width() * TILE + 2 * PAD, maze.height() * TILE + 2 * PAD));
        animation = new Timer(16, e -> {
            long now = System.currentTimeMillis();
            effects.removeIf(f -> now - f.start() > f.duration());
            if (effects.isEmpty()) ((Timer) e.getSource()).stop();
            repaint();
        });
    }

    /** Successful move: turn the ship and splash at the cell it just entered. */
    void sailed(int dr, int dc) {
        heading = dr < 0 ? "ship_up.png" : dr > 0 ? "ship_down.png" : dc < 0 ? "ship_left.png" : "ship_right.png";
        start(new Fx(Kind.SPLASH, game.player(), dr, dc, System.currentTimeMillis(), SPLASH_MS));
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
        landmark(g, maze.start(), x0, y0, "locations/troy_start.png", 80, 22, 120, "TROY", OdysseyArt.SEAFOAM);
        landmark(g, maze.exit(), x0, y0, "locations/ithaca_finish.png", 120, 0, 143, "ITHACA", OdysseyArt.GOLD);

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
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 22));   // faint lanes, only to help counting squares
        g.setStroke(new BasicStroke(1f));
        for (int c = 1; c < game.maze().width(); c++) g.drawLine(x0 + c * TILE, y0, x0 + c * TILE, y0 + bh);
        for (int r = 1; r < game.maze().height(); r++) g.drawLine(x0, y0 + r * TILE, x0 + bw, y0 + r * TILE);
    }

    /** A wall cell: shadow and foam in the water, then the creature on top. No frame, no box. */
    private void paintHazard(Graphics2D g, int r, int c, int x, int y) {
        float cx = x + TILE / 2f, cy = y + TILE / 2f;
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy + 6), TILE * 0.55f, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.DEEP, 150), OdysseyArt.alpha(OdysseyArt.DEEP, 0)}));
        g.fill(new Ellipse2D.Float(x - 4, y - 2, TILE + 8, TILE + 10));
        g.setColor(OdysseyArt.alpha(Color.WHITE, 55));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {9f, 6f}, (r * 7 + c * 3) % 15));
        g.draw(new Ellipse2D.Float(x + 8, y + TILE * 0.62f, TILE - 16, TILE * 0.28f));

        String art = OdysseyArt.obstacleFor(r, c);
        int size = TILE - 4;
        BufferedImage monster = OdysseyArt.scaled(art, size, size);
        if (monster != null) {
            g.drawImage(monster, x + 2, y + 2, null);
        } else {
            g.setColor(new Color(0x5B5E63));
            g.fill(new Ellipse2D.Float(x + 14, y + 18, TILE - 28, TILE - 30));
        }
    }

    /** Troy or Ithaca drawn inside its own S / E cell, from a square crop of the supplied panel. */
    private void landmark(Graphics2D g, Cell p, int x0, int y0, String rel, int sx, int sy, int side,
                          String name, Color accent) {
        int x = x0 + p.col() * TILE, y = y0 + p.row() * TILE;
        Shape card = new RoundRectangle2D.Float(x + 3, y + 3, TILE - 6, TILE - 6, 16, 16);
        BufferedImage art = OdysseyArt.crop(rel, sx, sy, side, side, TILE - 6, TILE - 6);
        Shape before = g.getClip();
        g.clip(card);
        if (art != null) {
            g.drawImage(art, x + 3, y + 3, null);
        } else {
            g.setPaint(new GradientPaint(x, y, OdysseyArt.SEAFOAM, x, y + TILE, OdysseyArt.TEAL));
            g.fill(card);
        }
        g.setPaint(new GradientPaint(0, y + TILE - 30, OdysseyArt.alpha(OdysseyArt.DEEP, 0), 0, y + TILE,
                OdysseyArt.alpha(OdysseyArt.DEEP, 220)));
        g.fillRect(x, y + TILE - 30, TILE, 30);
        g.setClip(before);
        g.setStroke(new BasicStroke(2f));
        g.setColor(accent);
        g.draw(card);
        g.setFont(OdysseyArt.spaced(Font.BOLD, 12f, 0.1f));
        g.setColor(Color.BLACK);
        OdysseyArt.centered(g, name, x + TILE / 2 + 1, y + TILE - 8);
        g.setColor(accent.brighter());
        OdysseyArt.centered(g, name, x + TILE / 2, y + TILE - 9);
    }

    private void paintHint(Graphics2D g, Cell p, int x0, int y0) {
        int x = x0 + p.col() * TILE, y = y0 + p.row() * TILE;
        g.setColor(OdysseyArt.alpha(OdysseyArt.GOLD, 70));
        g.fillOval(x + 14, y + 14, TILE - 28, TILE - 28);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(OdysseyArt.GOLD);
        g.drawOval(x + 14, y + 14, TILE - 28, TILE - 28);
        g.setFont(OdysseyArt.serif(Font.BOLD, 28f));
        OdysseyArt.centered(g, "+", x + TILE / 2, y + TILE / 2 + 10);
    }

    private void paintShip(Graphics2D g, Cell p, int x0, int y0, long now) {
        float x = x0 + p.col() * TILE, y = y0 + p.row() * TILE;
        for (Fx f : effects) {
            if (f.kind() == Kind.COLLISION) {
                double push = Math.sin(Math.PI * f.progress(now)) * 11;
                x += f.dc() * push;
                y += f.dr() * push;
            }
        }
        g.setColor(OdysseyArt.alpha(OdysseyArt.DEEP, 120));
        g.fill(new Ellipse2D.Float(x + 10, y + 16, TILE - 20, TILE - 30));
        g.setColor(OdysseyArt.alpha(OdysseyArt.GOLD, 150));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Ellipse2D.Float(x + 10, y + 16, TILE - 20, TILE - 30));
        BufferedImage ship = OdysseyArt.scaled("player/" + heading, TILE, TILE);
        if (ship != null) {
            g.drawImage(ship, Math.round(x), Math.round(y), null);
        } else {
            g.setColor(new Color(0xB8321F));
            g.fill(new Ellipse2D.Float(x + 24, y + 24, TILE - 48, TILE - 48));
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
