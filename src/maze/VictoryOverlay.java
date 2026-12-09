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
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;
import java.util.function.IntSupplier;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Shown over the board while GameState.won() is true. Its button calls the normal restart.
 * It fades in over the board (not the whole window), so the arrival glow flows into it.
 */
final class VictoryOverlay extends JPanel {
    private static final int CARD_W = 500;
    private static final int CARD_H = 330;
    private final OdysseyArt.Button again = new OdysseyArt.Button("SAIL AGAIN", 16f);
    private static final int FADE_MS = 380;
    private final IntSupplier moves;
    private final Dimension boardSize;
    private final Timer fade = new Timer(16, null);
    private long shownAt;

    VictoryOverlay(IntSupplier moves, Runnable restart, Dimension boardSize) {
        super(null);
        this.moves = moves;
        this.boardSize = boardSize;
        fade.addActionListener(e -> { if (opacity() >= 1f) fade.stop(); repaint(); });
        setOpaque(false);
        setVisible(false);
        addMouseListener(new MouseAdapter() { });   // swallow clicks so the board below stays inert
        again.addActionListener(e -> restart.run());
        add(again);
    }

    void reveal() {
        shownAt = System.currentTimeMillis();
        setVisible(true);
        fade.start();
        repaint();
    }

    private float opacity() {
        float t = Math.min(1f, (System.currentTimeMillis() - shownAt) / (float) FADE_MS);
        return 1f - (1f - t) * (1f - t);
    }

    /** Everything, button included, fades in together; the button works from the first frame. */
    @Override public void paint(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setComposite(AlphaComposite.SrcOver.derive(opacity()));
        super.paint(g);
        g.dispose();
    }

    @Override public void doLayout() {
        int x = (getWidth() - CARD_W) / 2, y = (getHeight() - CARD_H) / 2;
        again.setBounds(x + CARD_W / 2 - 100, y + CARD_H - 64, 200, 46);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight();
        int bw = boardSize.width - 8, bh = boardSize.height - 8;   // dim the board only, inside its frame
        g.setColor(OdysseyArt.alpha(OdysseyArt.DEEP, 175));
        g.fillRoundRect((w - bw) / 2, (h - bh) / 2, bw, bh, 14, 14);
        int x = (w - CARD_W) / 2, y = (h - CARD_H) / 2;
        OdysseyArt.frame(g, x, y, CARD_W, CARD_H, 22);

        // Ithaca island sprite (transparent): no photo frame. Its land spans about 15%-85% of the
        // canvas height, so this places it between the card's top edge and the heading.
        int side = 160;
        BufferedImage home = OdysseyArt.scaled("locations/ithaca_finish.png", side, side);
        if (home != null) {
            g.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Float(w / 2f, y + 82), 110f, new float[] {0f, 1f},
                    new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, 70), OdysseyArt.alpha(OdysseyArt.GOLD, 0)}));
            g.fillOval(w / 2 - 110, y + 82 - 110, 220, 220);
            g.drawImage(home, (w - side) / 2, y, null);
        }
        g.setFont(OdysseyArt.display(Font.BOLD, 25f, 0.04f));
        OdysseyArt.title(g, "WELCOME HOME, ODYSSEUS!", w / 2, y + 160);
        OdysseyArt.ornament(g, w / 2, y + 176, 120);
        g.setFont(OdysseyArt.text(Font.ITALIC, 15f, 0f));
        g.setColor(OdysseyArt.IVORY);
        OdysseyArt.centered(g, "After all the storms, the monsters, and the endless seas,", w / 2, y + 204);
        OdysseyArt.centered(g, "you have finally returned home.", w / 2, y + 224);
        g.setFont(OdysseyArt.text(Font.BOLD, 13f, 0.16f));
        g.setColor(OdysseyArt.GOLD);
        int n = moves.getAsInt();
        OdysseyArt.centered(g, "VOYAGE COMPLETED IN " + n + (n == 1 ? " MOVE" : " MOVES"), w / 2, y + 252);
        g.dispose();
    }
}
