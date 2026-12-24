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

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Paints everything that floats on the sea (MazeApp paints the sea itself). It only reads Maze,
 * GameState and Hunter: walls, start, exit, position and moves always come from the model. The only state kept here is cosmetic: the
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
    static final int CAUGHT_MS = 1700;
    private static final int TRAIL_STEP_MS = 60;   // delay between two pieces of the hint trail
    private static final int TRAIL_FADE_MS = 350;
    private static final int PROWL_MS = 260;       // the beast slides slower than the ship

    private enum Kind { GLIDE, SPLASH, COLLISION, VICTORY, CAUGHT, SINK }

    /** One running effect. Effects never touch the model. */
    private record Fx(Kind kind, Cell at, int dr, int dc, long start, int duration) {
        float progress(long now) { return Math.min(1f, (now - start) / (float) duration); }
    }

    private final GameState game;
    private final Supplier<Cell> hint;
    private final Supplier<List<Cell>> hintRoute;
    private final Chapter chapter;
    private final Hunter hunter;       // null in a chapter without one
    private Cell beastFrom;            // cosmetic: where the beast is drawn sliding from
    private long prowlStart;
    private String lostTitle = "";
    private List<Cell> shownRoute = List.of();   // the hint route now being drawn, and since when
    private long routeStart;
    private final List<Fx> effects = new ArrayList<>();
    private final Timer animation;
    private Timer victoryDelay;
    /** Keeps the monsters moving while this board is on screen. */
    private final Timer sway = new Timer(40, e -> { if (isShowing()) repaint(); });
    // The sprites' bows (painted eye, sail, pennant) point opposite to their file names, so each
    // direction uses the file whose bow really points that way.
    private static final String BOW_UP = "ship_down.png", BOW_DOWN = "ship_up.png";
    private static final String BOW_LEFT = "ship_right.png", BOW_RIGHT = "ship_left.png";
    private static final Color BEAST_RED = new Color(0xC8321E);
    private String heading = BOW_RIGHT;
    // Drawn ship position in cell units while gliding; the model's position is already final.
    private float fromRow, fromCol, toRow, toCol;
    private long glideStart;

    BoardView(GameState game, Supplier<Cell> hint, Supplier<List<Cell>> hintRoute, Chapter chapter, Hunter hunter) {
        this.game = game;
        this.hint = hint;
        this.hintRoute = hintRoute;
        this.chapter = chapter;
        this.hunter = hunter;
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

    @Override public void addNotify() { super.addNotify(); sway.start(); }

    @Override public void removeNotify() { sway.stop(); super.removeNotify(); }

    /** Where the maze itself lies inside this component. */
    Rectangle field() {
        int w = game.maze().width() * TILE, h = game.maze().height() * TILE;
        return new Rectangle((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
    }

    /**
     * Successful move: turn the ship, glide it from where it is drawn now into the new cell, and
     * splash there. A move during a glide starts from the drawn spot, so the ship never jumps.
     */
    void sailed(int dr, int dc) {
        heading = dr < 0 ? BOW_UP : dr > 0 ? BOW_DOWN : dc < 0 ? BOW_LEFT : BOW_RIGHT;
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

    /** The beast has just swum one square: slide it from {@code before} to where it is now. */
    void hunted(Cell before) {
        beastFrom = before;
        prowlStart = System.currentTimeMillis();
    }

    /** The chapter is lost: darken the sea until MazeApp starts the chapter over. */
    void lost(String title) {
        lostTitle = title;
        start(new Fx(Kind.CAUGHT, game.player(), 0, 0, System.currentTimeMillis(), CAUGHT_MS));
    }

    /** The storm takes the ship: it spins, shrinks and goes under. */
    void sink() { start(new Fx(Kind.SINK, game.player(), 0, 0, System.currentTimeMillis(), CAUGHT_MS)); }

    /** Arrival at Ithaca: golden glow and sparkles, then run {@code then} (shows the victory screen). */
    void celebrate(Runnable then) {
        start(new Fx(Kind.VICTORY, game.maze().exit(), 0, 0, System.currentTimeMillis(), VICTORY_MS));
        if (victoryDelay != null) victoryDelay.stop();
        victoryDelay = new Timer(VICTORY_MS, e -> then.run());
        victoryDelay.setRepeats(false);
        victoryDelay.start();
    }

    void restarted() {
        heading = BOW_RIGHT;
        beastFrom = null;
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
        int x0 = field().x, y0 = field().y;
        long now = System.currentTimeMillis();

        for (int r = 0; r < maze.height(); r++) {
            for (int c = 0; c < maze.width(); c++) {
                if (!maze.open(new Cell(r, c))) paintHazard(g, r, c, x0 + c * TILE, y0 + r * TILE, now);
            }
        }
        landmark(g, maze.start(), x0, y0, chapter.from(), OdysseyArt.SEAFOAM);
        landmark(g, maze.exit(), x0, y0, chapter.to(), OdysseyArt.GOLD);

        if (!game.won()) paintOpenWater(g, x0, y0);
        paintRoute(g, x0, y0, now);
        Cell h = hint.get();
        if (h != null) paintHint(g, h, x0, y0);
        for (Fx f : effects) if (f.kind() == Kind.SPLASH) paintWake(g, f, x0, y0, now);
        for (Fx f : effects) if (f.kind() == Kind.VICTORY) paintGlow(g, f, x0, y0, now);
        paintShip(g, game.player(), x0, y0, now);
        if (hunter != null) paintBeast(g, x0, y0, now);
        for (Fx f : effects) {
            switch (f.kind()) {
                case SPLASH -> paintDroplets(g, f, x0, y0, now);
                case COLLISION -> paintImpact(g, f, x0, y0, now);
                case VICTORY -> paintSparkles(g, f, x0, y0, now);
                case CAUGHT -> paintCaught(g, f, now);
                default -> { }   // GLIDE only moves the ship (paintShip)
            }
        }
        g.dispose();
    }

    /**
     * The hint's whole route as a gold trail that grows from the ship to the exit: every piece fades
     * in a little after the one before it. The route itself was complete the moment BFS returned it.
     */
    private void paintRoute(Graphics2D g, int x0, int y0, long now) {
        List<Cell> route = hintRoute.get();
        if (route != shownRoute) {
            shownRoute = route;
            routeStart = now;
        }
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {1f, 11f}, 0f));
        for (int i = 1; i < route.size(); i++) {
            float in = Math.min(1f, (now - routeStart - (i - 1) * TRAIL_STEP_MS) / (float) TRAIL_FADE_MS);
            if (in <= 0f) break;
            Cell a = route.get(i - 1), b = route.get(i);
            g.setColor(OdysseyArt.alpha(OdysseyArt.GOLD, Math.round(255 * in)));
            g.draw(new Line2D.Float(centerX(a, x0), centerY(a, y0), centerX(b, x0), centerY(b, y0)));
        }
    }

    /** A faint ring on every square the ship can sail to now: Maze.neighbours of its position. */
    private void paintOpenWater(Graphics2D g, int x0, int y0) {
        g.setStroke(new BasicStroke(1.6f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 95));
        for (Cell p : game.maze().neighbours(game.player())) {
            if (p.equals(hint.get())) continue;   // the hint has its own, stronger mark
            float cx = centerX(p, x0), cy = centerY(p, y0);
            g.draw(new Ellipse2D.Float(cx - 7, cy - 4.5f, 14, 9));
        }
    }

    /**
     * A wall cell, styled by what lives there so the three kinds read apart at a glance:
     * creatures (Cyclops, Scylla) are full size over a dark red danger shadow, Charybdis is a
     * whirlpool sunk into the water with no shadow, and reefs / wrecks sit lower and smaller on a
     * dark rock shadow. The sprites are transparent PNGs with their own foam, drawn as they are
     * (aspect kept, no mask). No frame, no box: every wall cell still blocks exactly as before.
     */
    private void paintHazard(Graphics2D g, int r, int c, int x, int y, long now) {
        String art = chapter.hazardAt(r, c);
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

        // Wrecks are darkened and heeled over, so they never look like the player's own ship.
        boolean wreck = art.equals(Chapter.WRECK);
        BufferedImage sprite = OdysseyArt.tinted(art, size, wreck ? OdysseyArt.alpha(OdysseyArt.DEEP, 135) : null);
        int sx = Math.round(cx - size / 2f), sy = Math.round(cy - size / 2f) + (creature ? -2 : whirlpool ? 0 : 5);
        if (sprite != null) {
            Graphics2D s = (Graphics2D) g.create();
            // Only the monsters are alive: Charybdis turns, Scylla sways, the Cyclops rises and
            // sinks. They never leave their own square, so the maze stays the same graph.
            double beat = now / 700.0 + r * 1.7 + c;
            if (wreck) s.rotate(Math.toRadians(-24), cx, cy);
            else if (whirlpool) s.rotate(-(now % 9000) / 9000.0 * 2 * Math.PI, cx, cy);
            else if (art.contains("scylla")) s.rotate(Math.toRadians(5 * Math.sin(beat)), cx, y + TILE);
            else if (creature) s.translate(0, 3 * Math.sin(beat));
            s.drawImage(sprite, sx, sy, null);
            s.dispose();
        } else {
            g.setColor(new Color(0x5B5E63));
            g.fill(new Ellipse2D.Float(x + 14, y + 18, TILE - 28, TILE - 30));
        }
    }

    /** Island sprites have a 512 px canvas with transparent margins; this size keeps the land in its cell. */
    private static final int ISLAND = TILE + 8;

    /**
     * The island at S or E: the whole island sprite (transparent, with its own coast and foam) drawn in
     * its S / E cell, no card or frame, over a soft glow in the endpoint's colour, and named below.
     * While the ship sits on the island the island fades back so the ship stays easy to find.
     */
    private void landmark(Graphics2D g, Cell p, int x0, int y0, Chapter.Island place, Color accent) {
        float cx = x0 + p.col() * TILE + TILE / 2f, cy = y0 + p.row() * TILE + TILE / 2f;
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy + 4), TILE * 0.55f, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(accent, 70), OdysseyArt.alpha(accent, 0)}));
        g.fill(new Ellipse2D.Float(cx - TILE * 0.55f, cy + 4 - TILE * 0.55f, TILE * 1.1f, TILE * 1.1f));

        BufferedImage island = OdysseyArt.tinted(place.art(), ISLAND, place.tint());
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
        OdysseyArt.centered(g, place.name(), Math.round(cx) + 1, baseline + 1);
        g.setColor(accent.brighter());
        OdysseyArt.centered(g, place.name(), Math.round(cx), baseline);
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
        for (Fx f : effects) {
            if (f.kind() != Kind.SINK) continue;
            float t = Math.min(1f, f.progress(now) * 1.15f);
            g = (Graphics2D) g.create();   // the turn, size and fade apply to the ship only
            g.translate(cx, cy + 14 * t);
            g.rotate(t * t * 2.5 * Math.PI);
            g.scale(1 - 0.75 * t, 1 - 0.75 * t);
            g.translate(-cx, -cy);
            g.setComposite(AlphaComposite.SrcOver.derive(1f - t * t));
        }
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

    /** The one monster that leaves its square: Scylla's sprite in Poseidon's dark, with a red halo. */
    private void paintBeast(Graphics2D g, int x0, int y0, long now) {
        Cell to = hunter.position(), from = beastFrom == null ? to : beastFrom;
        float t = Math.min(1f, (now - prowlStart) / (float) PROWL_MS);
        t = t * t * (3 - 2 * t);
        float cx = centerX(from, x0) + (centerX(to, x0) - centerX(from, x0)) * t;
        float cy = centerY(from, y0) + (centerY(to, y0) - centerY(from, y0)) * t;
        int gap = Math.abs(to.row() - game.player().row()) + Math.abs(to.col() - game.player().col());
        boolean close = gap <= 3;   // warn: it is near
        int glow = (close ? 220 : 165) + (int) (30 * Math.sin(now / 180.0));
        g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), TILE * 0.6f, new float[] {0f, 0.55f, 1f},
                new Color[] {OdysseyArt.alpha(BEAST_RED, glow), OdysseyArt.alpha(BEAST_RED, glow / 2),
                        OdysseyArt.alpha(BEAST_RED, 0)}));
        g.fill(new Ellipse2D.Float(cx - TILE * 0.6f, cy - TILE * 0.6f, TILE * 1.2f, TILE * 1.2f));
        g.setStroke(new BasicStroke(close ? 3.5f : 1.8f));
        g.setColor(OdysseyArt.alpha(new Color(0xFF5A3C), close ? 240 : 150));
        g.draw(new Ellipse2D.Float(cx - TILE * 0.48f, cy - TILE * 0.48f, TILE * 0.96f, TILE * 0.96f));
        BufferedImage sprite = OdysseyArt.tinted("obstacles/scylla_tentacles.png", TILE, new Color(70, 10, 110, 105));
        Graphics2D s = (Graphics2D) g.create();
        s.rotate(Math.toRadians(8 * Math.sin(now / 260.0)), cx, cy + TILE / 2f);
        if (sprite != null) s.drawImage(sprite, Math.round(cx - TILE / 2f), Math.round(cy - TILE / 2f), null);
        s.dispose();
    }

    private void paintCaught(Graphics2D g, Fx f, long now) {
        float in = Math.min(1f, f.progress(now) * 4);
        g.setComposite(AlphaComposite.SrcOver.derive(in));
        OdysseyArt.dim(g, getWidth(), getHeight());
        g.setFont(OdysseyArt.display(Font.BOLD, 40f, 0.06f));
        OdysseyArt.title(g, lostTitle, getWidth() / 2, getHeight() / 2);
        OdysseyArt.ornament(g, getWidth() / 2, getHeight() / 2 + 26, 190);
        g.setComposite(AlphaComposite.SrcOver);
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
