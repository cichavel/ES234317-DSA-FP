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
import java.awt.event.ActionEvent;
import java.util.List;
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
    private final BoardView board;
    private final VictoryOverlay victory;
    private final JLabel message = new JLabel();
    private Cell hint;
    private final Timer fade = new Timer(16, null);   // screen fade-in after START VOYAGE (cosmetic)
    private long fadeStart;
    private static final int FADE_MS = 450;

    public MazeApp(GameState game) { this(game, SoundBoard.silent()); }

    MazeApp(GameState game, SoundBoard audio) {
        super(new BorderLayout(16, 12));
        this.game = game;
        this.audio = audio;
        setOpaque(true);
        setBackground(OdysseyArt.DEEP);
        setBorder(new EmptyBorder(0, 18, 14, 18));

        board = new BoardView(game, () -> hint);
        victory = new VictoryOverlay(game::moves, this::restart, board.getPreferredSize());
        JPanel stage = new JPanel();
        stage.setOpaque(false);
        stage.setLayout(new OverlayLayout(stage));
        victory.setAlignmentX(0.5f);
        victory.setAlignmentY(0.5f);
        board.setAlignmentX(0.5f);
        board.setAlignmentY(0.5f);
        stage.add(victory);   // added first, so it is painted on top of the board
        stage.add(board);

        // Three groups, spaced apart: sail (directions), help (Hint, Restart), settings (Sound).
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        bar.setOpaque(false);
        direction(bar, "Up", "UP", -1, 0);
        direction(bar, "Down", "DOWN", 1, 0);
        direction(bar, "Left", "LEFT", 0, -1);
        direction(bar, "Right", "RIGHT", 0, 1);
        bar.add(Box.createHorizontalStrut(22));
        JButton ask = new OdysseyArt.Button("Hint", 13f);
        ask.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); showHint(); });
        bar.add(ask);
        JButton reset = new OdysseyArt.Button("Restart", 13f);
        reset.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); restart(); });
        bar.add(reset);
        bar.add(Box.createHorizontalStrut(22));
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
        draw("Sail the ship from Troy (S) to Ithaca (E). Use the arrow keys or buttons.");
        fade.addActionListener(e -> { if (fadeAlpha() == 0f) fade.stop(); repaint(); });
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
                if (game.won()) { draw("Exit reached. Restart to play again."); return; }
                boolean moved = game.move(dr, dc);
                if (moved) {
                    hint = null;
                    board.sailed(dr, dc);
                    if (game.won()) {
                        audio.stopMusic();
                        audio.play(SoundBoard.Cue.VICTORY);
                        board.celebrate(() -> { if (game.won()) victory.reveal(); });
                    }
                    // No sound on a normal move: the music and the splash already carry it.
                    // (Cue.MOVE stays in SoundBoard; call audio.play(SoundBoard.Cue.MOVE) here to bring it back.)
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

    private void restart() {
        game.reset();
        hint = null;
        board.restarted();
        audio.restartMusic();   // Restart and SAIL AGAIN both begin a new voyage: music from the top
        draw("Restarted.");
    }

    private void showHint() {
        if (game.won()) { draw("Already at the exit."); return; }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            draw(hint == null ? "No route to the exit."
                    : "Hint: go " + game.player().directionTo(hint) + " to the tile marked +.");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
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
        Graphics2D g = OdysseyArt.smooth(g0);
        g.setPaint(new GradientPaint(0, 0, OdysseyArt.DEEP, 0, getHeight(), OdysseyArt.NAVY));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    /** Compact title strip with the live move counter read from GameState. */
    private final class Header extends JComponent {
        Header() { setPreferredSize(new Dimension(900, 78)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = OdysseyArt.smooth(g0);
            int w = getWidth();
            g.setColor(OdysseyArt.alpha(OdysseyArt.BRONZE, 160));
            g.fillRect(0, getHeight() - 2, w, 2);
            g.setFont(OdysseyArt.display(Font.BOLD, 34f, 0.12f));
            OdysseyArt.title(g, "ODYSSEY", w / 2, 44);
            g.setFont(OdysseyArt.text(Font.PLAIN, 12f, 0.4f));
            g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 200));
            OdysseyArt.centered(g, "THE JOURNEY HOME", w / 2, 66);

            int bx = w - 150;
            g.setColor(OdysseyArt.alpha(OdysseyArt.NAVY, 200));
            g.fillRoundRect(bx, 18, 150, 46, 14, 14);
            g.setColor(OdysseyArt.alpha(OdysseyArt.BRONZE, 170));
            g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(bx, 18, 149, 45, 14, 14);
            g.setFont(OdysseyArt.text(Font.BOLD, 11f, 0.22f));
            g.setColor(OdysseyArt.SEAFOAM);
            g.drawString("MOVES", bx + 16, 46);
            g.setFont(OdysseyArt.display(Font.BOLD, 28f, 0f));
            g.setColor(OdysseyArt.GOLD);
            String n = String.valueOf(game.moves());
            g.drawString(n, bx + 134 - g.getFontMetrics().stringWidth(n), 51);
            g.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SoundBoard audio = new SoundBoard(OdysseyArt.ROOT.resolve(OdysseyArt.ASSETS + "audio"));
            JFrame frame = new JFrame("Odyssey: The Journey Home | ES234317");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            CardLayout cards = new CardLayout();
            JPanel deck = new JPanel(cards);
            MazeApp app = new MazeApp(new GameState(DEMO, new BfsFinder()), audio);
            deck.add(new TitleScreen(audio, () -> {
                cards.show(deck, "game");
                app.fadeIn();
                audio.startMusic();
                app.requestFocusInWindow();
            }), "title");
            deck.add(app, "game");
            frame.add(deck);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}