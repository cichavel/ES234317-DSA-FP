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

/** Shown over the board while GameState.won() is true. Its button calls the normal restart. */
final class VictoryOverlay extends JPanel {
    private static final int CARD_W = 500;
    private static final int CARD_H = 330;
    private final OdysseyArt.Button again = new OdysseyArt.Button("SAIL AGAIN", 16f);
    private final IntSupplier moves;

    VictoryOverlay(IntSupplier moves, Runnable restart) {
        super(null);
        this.moves = moves;
        setOpaque(false);
        setVisible(false);
        addMouseListener(new MouseAdapter() { });   // swallow clicks so the board below stays inert
        again.addActionListener(e -> restart.run());
        add(again);
    }

    void reveal() {
        setVisible(true);
        repaint();
    }

    @Override public void doLayout() {
        int x = (getWidth() - CARD_W) / 2, y = (getHeight() - CARD_H) / 2;
        again.setBounds(x + CARD_W / 2 - 100, y + CARD_H - 64, 200, 46);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight();
        g.setColor(OdysseyArt.alpha(OdysseyArt.DEEP, 170));
        g.fillRect(0, 0, w, h);
        int x = (w - CARD_W) / 2, y = (h - CARD_H) / 2;
        OdysseyArt.frame(g, x, y, CARD_W, CARD_H, 22);

        BufferedImage home = OdysseyArt.image("locations/ithaca_finish.png");
        if (home != null) {
            int iw = 210, ih = iw * home.getHeight() / home.getWidth();
            g.drawImage(home, x + (CARD_W - iw) / 2, y + 22, iw, ih, null);
            g.setColor(OdysseyArt.BRONZE);
            g.drawRect(x + (CARD_W - iw) / 2, y + 22, iw, ih);
        }
        g.setFont(OdysseyArt.spaced(Font.BOLD, 26f, 0.06f));
        OdysseyArt.title(g, "WELCOME HOME, ODYSSEUS!", w / 2, y + 160);
        OdysseyArt.ornament(g, w / 2, y + 176, 120);
        g.setFont(OdysseyArt.serif(Font.ITALIC, 15f));
        g.setColor(OdysseyArt.IVORY);
        OdysseyArt.centered(g, "After all the storms, the monsters, and the endless seas,", w / 2, y + 204);
        OdysseyArt.centered(g, "you have finally returned home.", w / 2, y + 224);
        g.setFont(OdysseyArt.spaced(Font.BOLD, 15f, 0.1f));
        g.setColor(OdysseyArt.GOLD);
        int n = moves.getAsInt();
        OdysseyArt.centered(g, "VOYAGE COMPLETED IN " + n + (n == 1 ? " MOVE" : " MOVES"), w / 2, y + 252);
        g.dispose();
    }
}
