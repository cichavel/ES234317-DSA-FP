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

    public MazeApp(GameState game) { this(game, SoundBoard.silent()); }

    MazeApp(GameState game, SoundBoard audio) {
        super(new BorderLayout(16, 12));
        this.game = game;
        this.audio = audio;
        setOpaque(true);
        setBackground(OdysseyArt.DEEP);
        setBorder(new EmptyBorder(0, 18, 14, 18));

        board = new BoardView(game, () -> hint);
        victory = new VictoryOverlay(game::moves, this::restart);
        JPanel stage = new JPanel();
        stage.setOpaque(false);
        stage.setLayout(new OverlayLayout(stage));
        victory.setAlignmentX(0.5f);
        victory.setAlignmentY(0.5f);
        board.setAlignmentX(0.5f);
        board.setAlignmentY(0.5f);
        stage.add(victory);   // added first, so it is painted on top of the board
        stage.add(board);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        bar.setOpaque(false);
        direction(bar, "Up", "UP", -1, 0);
        direction(bar, "Down", "DOWN", 1, 0);
        direction(bar, "Left", "LEFT", 0, -1);
        direction(bar, "Right", "RIGHT", 0, 1);
        JButton ask = new OdysseyArt.Button("Hint", 13f);
        ask.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); showHint(); });
        bar.add(ask);
        JButton reset = new OdysseyArt.Button("Restart", 13f);
        reset.addActionListener(e -> { audio.play(SoundBoard.Cue.CLICK); restart(); });
        bar.add(reset);
        JButton sound = new OdysseyArt.Button(TitleScreen.soundLabel(audio), 12f);
        sound.addActionListener(e -> audio.toggleMuted());
        audio.onChange(() -> sound.setText(TitleScreen.soundLabel(audio)));
        bar.add(sound);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(new Header(), BorderLayout.CENTER);
        top.add(bar, BorderLayout.SOUTH);

        message.setFont(OdysseyArt.serif(Font.ITALIC, 15f));
        message.setForeground(OdysseyArt.IVORY);
        message.setHorizontalAlignment(SwingConstants.CENTER);

        add(top, BorderLayout.NORTH);
        add(stage, BorderLayout.CENTER);
        add(message, BorderLayout.SOUTH);
        draw("Sail the ship from Troy (S) to Ithaca (E). Use the arrow keys or buttons.");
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
                        audio.play(SoundBoard.Cue.VICTORY);
                        board.celebrate(() -> { if (game.won()) victory.reveal(); });
                    } else {
                        audio.play(SoundBoard.Cue.MOVE);
                    }
                } else {
                    board.blocked(dr, dc);
                    audio.play(SoundBoard.Cue.COLLISION);
                }
                draw(game.won() ? "Exit reached!" : moved ? "Keep exploring." : "No move.");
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
        draw("Restarted.");
    }

    private void showHint() {
        if (game.won()) { draw("Already at the exit."); return; }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            draw(hint == null ? "No route to the exit." : "Try the tile marked +.");
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    /** Refresh every view from the model; nothing here stores its own copy of position or moves. */
    private void draw(String feedback) {
        message.setText("Moves " + game.moves() + "   |   " + feedback);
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
            g.setFont(OdysseyArt.spaced(Font.BOLD, 34f, 0.12f));
            OdysseyArt.title(g, "ODYSSEY", w / 2, 44);
            g.setFont(OdysseyArt.spaced(Font.PLAIN, 13f, 0.35f));
            g.setColor(OdysseyArt.IVORY);
            OdysseyArt.centered(g, "THE JOURNEY HOME", w / 2, 66);

            int bx = w - 150;
            OdysseyArt.frame(g, bx, 16, 150, 50, 14);
            g.setFont(OdysseyArt.spaced(Font.BOLD, 11f, 0.2f));
            g.setColor(OdysseyArt.SEAFOAM);
            g.drawString("MOVES", bx + 16, 46);
            g.setFont(OdysseyArt.serif(Font.BOLD, 26f));
            g.setColor(OdysseyArt.GOLD);
            String n = String.valueOf(game.moves());
            g.drawString(n, bx + 134 - g.getFontMetrics().stringWidth(n), 50);

            g.setFont(OdysseyArt.serif(Font.ITALIC, 13f));
            g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 200));
            g.drawString(game.won() ? "Home in Ithaca" : "Sailing from Troy to Ithaca", 0, 46);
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
                audio.playIntro();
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
