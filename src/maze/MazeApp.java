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
import java.awt.event.ActionEvent;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Game screen with the "Odyssey: The Journey Home" skin. Input, movement and win/reset rules are
 * unchanged: every key and button still goes through one Action that calls GameState.move.
 */
public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");
    private final GameState game;
    private final SoundBoard audio;
    private final Hunter hunter;       // null in a chapter without one
    private boolean lost;              // caught or out of time; the chapter is about to start over
    private final Timer rescue = new Timer(BoardView.CAUGHT_MS, e -> {
        newAttempt();
        setSail();
        draw("The chapter begins again.");
    });
    // Both run only while the ship is at sea: from SET SAIL until it arrives, is lost, or leaves.
    private final Timer prowl;                                        // one beast step per tick
    private final Timer clock = new Timer(100, e -> watchClock());
    private static final int STORM_MS = 12_000;                       // the storm is visible this long
    private long deadline;             // when the storm arrives, in System.currentTimeMillis()
    private final BoardView board;
    private final VictoryOverlay victory;
    private final StoryCard story;
    private final Chapter chapter;
    private final JLabel message = new JLabel();
    private Cell hint;                          // the next square, as in the UML
    private List<Cell> hintRoute = List.of();   // the full route that hint belongs to
    private int hintsLeft;                      // chapter.hints() per attempt; each shows the whole route
    private final JButton ask = new OdysseyArt.Button("Hint", 13f);
    private BufferedImage sea;   // the painted ocean, kept until the window size changes
    private final Timer fade = new Timer(16, null);   // screen fade-in after START VOYAGE (cosmetic)
    private long fadeStart;
    private static final int FADE_MS = 450;

    public MazeApp(GameState game) { this(game, SoundBoard.silent()); }

    /** One maze on its own: no story card, and SAIL AGAIN restarts the same maze. */
    MazeApp(GameState game, SoundBoard audio) { this(game, audio, Chapter.VOYAGE.get(0), null, null, null); }

    /**
     * One chapter of the voyage. {@code journey} is set only on the last chapter and gives the
     * totals for its victory card; {@code onward} runs when the player leaves that card, and
     * {@code menu} returns to the title screen.
     */
    MazeApp(GameState game, SoundBoard audio, Chapter chapter, Supplier<String> journey,
            Runnable onward, Runnable menu) {
        super(new BorderLayout(16, 12));
        this.game = game;
        this.audio = audio;
        this.chapter = chapter;
        setOpaque(true);
        setBackground(OdysseyArt.DEEP);
        setBorder(new EmptyBorder(0, 18, 14, 18));

        hunter = chapter.lair() == null ? null : new Hunter(game.maze(), new BfsFinder(), chapter.lair());
        prowl = new Timer(Math.max(1, chapter.stepMs()), e -> beastStep());
        rescue.setRepeats(false);
        board = new BoardView(game, () -> hint, () -> hintRoute, chapter, hunter);
        story = new StoryCard(chapter, this::setSail);
        boolean ending = journey != null || onward == null;   // home at last, or a maze on its own
        victory = new VictoryOverlay(chapter, ending ? "WELCOME HOME, ODYSSEUS!" : "YOU REACHED " + chapter.to().name(),
                ending ? "SAIL AGAIN" : "NEXT CHAPTER", journey != null ? journey : this::chapterSummary,
                onward != null ? onward : this::restart);
        JPanel stage = new JPanel();
        stage.setOpaque(false);
        stage.setLayout(new OverlayLayout(stage));
        story.setAlignmentX(0.5f);
        story.setAlignmentY(0.5f);
        victory.setAlignmentX(0.5f);
        victory.setAlignmentY(0.5f);
        board.setAlignmentX(0.5f);
        board.setAlignmentY(0.5f);
        stage.add(story);     // added first, so the cards are painted on top of the board
        stage.add(victory);
        stage.add(board);

        // Three groups, spaced apart: sail (directions), help (Hint, Restart), settings (Sound).
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        bar.setOpaque(false);
        direction(bar, "Up", "UP", -1, 0);
        direction(bar, "Down", "DOWN", 1, 0);
        direction(bar, "Left", "LEFT", 0, -1);
        direction(bar, "Right", "RIGHT", 0, 1);
        bar.add(Box.createHorizontalStrut(22));
        refillHints();
        ask.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); showHint(); });
        bar.add(ask);
        JButton reset = new OdysseyArt.Button("Restart", 13f);
        reset.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); restart(); });
        bar.add(reset);
        bar.add(Box.createHorizontalStrut(22));
        if (menu != null) {
            JButton home = new OdysseyArt.Button("MENU", 12f).quiet();
            home.addActionListener(e -> { newAttempt(); menu.run(); });   // also stops the beast and the clock
            bar.add(home);
        }
        JButton sound = new OdysseyArt.Button(TitleScreen.soundLabel(audio), 12f).quiet();
        sound.addActionListener(e -> audio.toggleMuted());
        audio.onChange(() -> sound.setText(TitleScreen.soundLabel(audio)));
        bar.add(sound);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(new Header(), BorderLayout.CENTER);
        top.add(bar, BorderLayout.SOUTH);

        message.setFont(OdysseyArt.text(Font.ITALIC, 15f, 0f));
        message.setForeground(OdysseyArt.alpha(OdysseyArt.IVORY, 215));
        message.setHorizontalAlignment(SwingConstants.CENTER);

        add(top, BorderLayout.NORTH);
        add(stage, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        // Enter turns the page: SET SAIL on the story card, or the button on the victory card.
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released ENTER"), "PAGE");
        getActionMap().put("PAGE", new AbstractAction() {
            public void actionPerformed(ActionEvent event) {
                if (story.isVisible()) story.dismiss();
                else if (victory.isVisible()) victory.proceed();
            }
        });
        draw(objective());
        fade.addActionListener(e -> { if (fadeAlpha() == 0f) fade.stop(); repaint(); });
    }

    private String objective() {
        return "Sail from " + chapter.from().name() + " (S) to " + chapter.to().name()
                + " (E). " + (hunter == null ? "Use the arrow keys or buttons."
                : "The beast never stops. Arrive before the storm.");
    }

    /** Enter this chapter: a fresh maze under its story card. The ship waits until SET SAIL. */
    void begin() {
        newAttempt();
        draw(objective());
        story.open();
        fadeIn();
        requestFocusInWindow();
    }

    /** Soft fade from the dark of the title screen into the game. Input works during the fade. */
    void fadeIn() {
        fadeStart = System.currentTimeMillis();
        fade.start();
        repaint();
    }

    private float fadeAlpha() {
        float t = (System.currentTimeMillis() - fadeStart) / (float) FADE_MS;
        return t >= 1f ? 0f : (1f - t) * (1f - t);
    }

    @Override protected void paintChildren(Graphics g0) {
        super.paintChildren(g0);
        float a = fadeAlpha();
        if (a > 0f) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(OdysseyArt.alpha(OdysseyArt.DEEP, Math.round(255 * a)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }

    private void direction(JPanel bar, String label, String key, int dr, int dc) {
        Action action = new AbstractAction(label) {
            public void actionPerformed(ActionEvent event) {
                if (story.isVisible() || lost) return;   // no sailing during the story or once lost
                if (game.won()) { draw("Exit reached. Restart to play again."); return; }
                boolean moved = game.move(dr, dc);
                if (moved) {
                    clearHint();
                    board.sailed(dr, dc);
                    if (game.won()) {
                        stopTimers();
                        audio.stopMusic();
                        audio.play(SoundBoard.Cue.VICTORY);
                        board.celebrate(() -> { if (game.won()) victory.reveal(); });
                    } else if (hunter != null && hunter.at(game.player())) {
                        lose("POSEIDON'S BEAST FOUND YOU", "You sailed straight into the beast.");
                        return;
                    } else {
                        audio.play(SoundBoard.Cue.MOVE);
                    }
                } else {
                    board.blocked(dr, dc);
                    audio.play(SoundBoard.Cue.COLLISION);
                }
                draw(game.won() ? victoryMessage() : moved ? "Keep exploring." : "No move.");
            }
        };
        bar.add(new OdysseyArt.Button(action, 13f));
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, action);
    }

    /** Everything back to the start of the chapter. */
    private void newAttempt() {
        rescue.stop();
        stopTimers();
        lost = false;
        game.reset();
        if (hunter != null) hunter.reset();
        clearHint();
        refillHints();
        board.restarted();
    }

    /** The ship leaves the island: from now on the beast swims and the time runs. */
    private void setSail() {
        if (hunter != null) prowl.restart();
        if (chapter.seconds() > 0) {
            deadline = System.currentTimeMillis() + chapter.seconds() * 1000L;
            clock.start();
        }
    }

    private void stopTimers() {
        prowl.stop();
        clock.stop();
    }

    private void beastStep() {
        Cell before = hunter.position();
        boolean caught = hunter.step(game.player());
        board.hunted(before);
        if (caught) lose("POSEIDON'S BEAST FOUND YOU", "The beast has caught you.");
    }

    private void watchClock() {
        if (!lost && System.currentTimeMillis() >= deadline) {
            lose("POSEIDON'S STORM IS HERE", "Out of time. The storm took your ship.");
            board.sink();
            clock.start();   // keeps the storm raging until the chapter starts over
        }
        repaint();
    }

    private void lose(String title, String feedback) {
        stopTimers();
        lost = true;
        clearHint();
        audio.play(SoundBoard.Cue.COLLISION);
        board.lost(title);
        rescue.restart();
        draw(feedback);
    }

    /** Whole seconds until the storm. The full time while the clock is not running yet. */
    private int secondsLeft() {
        if (!clock.isRunning()) return lost ? 0 : chapter.seconds();
        return (int) Math.max(0, (deadline - System.currentTimeMillis() + 999) / 1000);
    }

    private void restart() {
        newAttempt();
        setSail();
        audio.restartMusic();   // Restart and SAIL AGAIN both begin a new voyage: music from the top
        draw("Restarted.");
    }

    /** The route was drawn from the old position, so any successful move clears it. */
    private void clearHint() {
        hint = null;
        hintRoute = List.of();
    }

    private void refillHints() {
        hintsLeft = chapter.hints();
        ask.setText("Hint (" + hintsLeft + ")");
    }

    private void showHint() {
        if (story.isVisible() || lost) return;
        if (game.won()) { draw("Already at the exit."); return; }
        try {
            if (hint == null) {   // asking again while the route is still shown costs nothing
                if (hintsLeft == 0) { draw("No hints left. Restart the chapter to get " + chapter.hints() + " more."); return; }
                List<Cell> route = game.route();
                if (route.size() < 2) { draw("No route to the exit."); return; }
                hint = route.get(1);
                hintRoute = route;
                hintsLeft--;
                ask.setText("Hint (" + hintsLeft + ")");
            }
            draw("Hint: go " + game.player().directionTo(hint) + " to the tile marked +. "
                    + (hintRoute.size() - 1) + " moves to " + chapter.to().name() + ".");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    /** The same comparison, short enough for the victory card. */
    private String chapterSummary() {
        return "CROSSED IN " + game.moves() + " MOVES  \u00b7  SHORTEST " + game.shortestFromStart();
    }

    /** Victory summary: player's moves compared with the shortest possible from the entrance. */
    private String victoryMessage() {
        int best = game.shortestFromStart();
        if (best < 0) {
            return "Exit reached in " + game.moves() + " moves.";
        }
        int extra = game.moves() - best;
        return "Exit reached in " + game.moves() + " moves. Shortest: " + best
                + (extra == 0 ? ". Perfect route!" : " (" + extra + " extra).");
    }

    /** Refresh every view from the model; nothing here stores its own copy of position or moves. */
    private void draw(String feedback) {
        message.setText(feedback);   // the move count is shown in the header
        if (!game.won()) victory.setVisible(false);   // shown by the arrival effect once it finishes
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        int w = getWidth(), h = getHeight();
        if (sea == null || sea.getWidth() != w || sea.getHeight() != h) sea = paintSea(w, h);
        g0.drawImage(sea, 0, 0, null);
        if (clock.isRunning()) paintStorm(g0, w, h);
    }

    /**
     * The storm gathers over the last STORM_MS: darker water, denser rain, then lightning. It is part
     * of the sea, under the board, so the ship, the beast and the route always stay readable.
     */
    private void paintStorm(Graphics g0, int w, int h) {
        long now = System.currentTimeMillis(), left = deadline - now;
        if (left >= STORM_MS) return;
        float force = Math.min(1f, 1f - left / (float) STORM_MS);
        Graphics2D g = OdysseyArt.smooth(g0);
        g.setColor(new Color(4, 8, 18, Math.round(165 * force)));
        g.fillRect(0, 0, w, h);
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, Math.round(40 + 70 * force)));
        int drops = Math.round(170 * force);
        for (int i = 0; i < drops; i++) {   // scattered by a hash, falling with time: nothing to store
            int spot = (i + 1) * 0x9E3779B1;
            int x = Math.floorMod((spot >>> 16) - (int) (now / 6), w);
            int y = Math.floorMod((spot & 0xffff) * 7 + (int) (now % 100_000), h);
            g.drawLine(x, y, x - 6, y + 20);
        }
        if (left < 5000 && Math.floorMod(left, lost ? 520 : 1600) < 110) {
            g.setColor(new Color(215, 228, 255, 80));
            g.fillRect(0, 0, w, h);
        }
        g.dispose();
    }

    /**
     * One ocean for the whole window, painted once per window size. The water outside the maze
     * grows darker with distance, so the edge of the map shows without a frame or grid lines.
     */
    private BufferedImage paintSea(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = OdysseyArt.smooth(img.createGraphics());
        g.setPaint(new GradientPaint(0, 0, OdysseyArt.TEAL, 0, h, OdysseyArt.NAVY));
        g.fillRect(0, 0, w, h);
        BufferedImage ocean = OdysseyArt.image("tiles/ocean_background.png");
        if (ocean != null) {
            double s = Math.max(w / (double) ocean.getWidth(), h / (double) ocean.getHeight());
            int ow = (int) Math.ceil(ocean.getWidth() * s), oh = (int) Math.ceil(ocean.getHeight() * s);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(ocean, (w - ow) / 2, (h - oh) / 2, ow, oh, null);
        }
        g.setColor(chapter.mood());   // each chapter has its own weather over the same sea
        g.fillRect(0, 0, w, h);
        Rectangle field = SwingUtilities.convertRectangle(board, board.field(), this);
        g.setColor(OdysseyArt.alpha(OdysseyArt.DEEP, 17));
        for (int i = 0; i < 14; i++) {
            Area outside = new Area(new Rectangle(0, 0, w, h));
            int out = 2 + i * 7;
            outside.subtract(new Area(new RoundRectangle2D.Float(field.x - out, field.y - out,
                    field.width + 2 * out, field.height + 2 * out, 40 + out, 40 + out)));
            g.fill(outside);
        }
        g.dispose();
        return img;
    }

    /** Compact title strip with the live move counter read from GameState. */
    private final class Header extends JComponent {
        Header() { setPreferredSize(new Dimension(900, 78)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = OdysseyArt.smooth(g0);
            int w = getWidth();
            g.setFont(OdysseyArt.display(Font.BOLD, 34f, 0.12f));
            OdysseyArt.title(g, "ODYSSEY", w / 2, 44);
            g.setFont(OdysseyArt.text(Font.PLAIN, 12f, 0.4f));
            g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 200));
            OdysseyArt.centered(g, chapter.numeral() + "  \u00b7  " + chapter.title(), w / 2, 66);

            panel(g, w - 150, "MOVES", game.moves(), OdysseyArt.GOLD);
            if (chapter.seconds() > 0 && !game.won()) {
                int left = secondsLeft();
                panel(g, 0, "STORM IN", left, left <= 10 ? new Color(0xFF6A4A) : OdysseyArt.GOLD);
            }
            g.dispose();
        }

        private void panel(Graphics2D g, int bx, String label, int value, Color ink) {
            g.setColor(OdysseyArt.alpha(OdysseyArt.NAVY, 200));
            g.fillRoundRect(bx, 18, 150, 46, 14, 14);
            g.setColor(OdysseyArt.alpha(OdysseyArt.BRONZE, 170));
            g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(bx, 18, 149, 45, 14, 14);
            g.setFont(OdysseyArt.text(Font.BOLD, 11f, 0.22f));
            g.setColor(OdysseyArt.SEAFOAM);
            g.drawString(label, bx + 16, 46);
            g.setFont(OdysseyArt.display(Font.BOLD, 28f, 0f));
            g.setColor(ink);
            String n = String.valueOf(value);
            g.drawString(n, bx + 134 - g.getFontMetrics().stringWidth(n), 51);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SoundBoard audio = new SoundBoard(OdysseyArt.ROOT.resolve(OdysseyArt.ASSETS + "audio"));
            JFrame frame = new JFrame("Odyssey: The Journey Home | ES234317");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new Voyage(audio));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}