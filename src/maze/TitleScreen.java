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
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/** Opening screen. START VOYAGE runs the supplied callback, which switches to the game. */
final class TitleScreen extends JPanel {
    private final OdysseyArt.Button start = new OdysseyArt.Button("START VOYAGE", 22f);
    private final OdysseyArt.Button sound = new OdysseyArt.Button("", 12f);

    TitleScreen(SoundBoard audio, Runnable startVoyage) {
        super(null);
        setOpaque(true);
        setBackground(OdysseyArt.DEEP);
        setPreferredSize(new Dimension(980, 660));
        start.addActionListener(e -> {
            if (getRootPane() != null) getRootPane().setDefaultButton(null);   // Enter must not restart the voyage later
            audio.play(SoundBoard.Cue.CLICK);
            startVoyage.run();
        });
        sound.addActionListener(e -> audio.toggleMuted());
        audio.onChange(() -> sound.setText(soundLabel(audio)));
        sound.setText(soundLabel(audio));
        add(start);
        add(sound);
    }

    static String soundLabel(SoundBoard audio) { return audio.muted() ? "SOUND: OFF" : "SOUND: ON"; }

    /** Make START VOYAGE the window's default button, so Enter also begins the game. */
    @Override public void addNotify() {
        super.addNotify();
        if (getRootPane() != null) getRootPane().setDefaultButton(start);
    }

    @Override public void doLayout() {
        int w = getWidth(), h = getHeight();
        start.setBounds(w / 2 - 150, (int) (h * 0.56), 300, 62);
        sound.setBounds(w - 156, 18, 138, 34);
    }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight(), horizon = (int) (h * 0.46);

        g.setPaint(new GradientPaint(0, 0, OdysseyArt.DEEP, 0, horizon, new Color(0x3B4E6B)));
        g.fillRect(0, 0, w, horizon);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, horizon), w * 0.45f,
                new float[] {0f, 0.35f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, 200), OdysseyArt.alpha(new Color(0xE07A3C), 90),
                        OdysseyArt.alpha(OdysseyArt.DEEP, 0)}));
        g.fillRect(0, 0, w, horizon);

        BufferedImage sea = OdysseyArt.cover("tiles/ocean_background.png", w, h - horizon);
        if (sea != null) {
            g.drawImage(sea, 0, horizon, null);
        } else {
            g.setPaint(new GradientPaint(0, horizon, OdysseyArt.TEAL, 0, h, OdysseyArt.NAVY));
            g.fillRect(0, horizon, w, h - horizon);
        }
        g.setPaint(new GradientPaint(0, horizon, OdysseyArt.alpha(OdysseyArt.GOLD, 70), 0, h,
                OdysseyArt.alpha(OdysseyArt.DEEP, 215)));
        g.fillRect(0, horizon, w, h - horizon);

        landmark(g, "locations/troy_start.png", 22, 40, (int) (w * 0.24), horizon + 30, "TROY");
        landmark(g, "locations/ithaca_finish.png", 0, w - 40 - (int) (w * 0.24), (int) (w * 0.24), horizon + 30, "ITHACA");

        BufferedImage ship = OdysseyArt.scaled("player/ship_right.png", 200, 200);
        if (ship != null) g.drawImage(ship, w / 2 - 100, h - 230, null);

        g.setFont(OdysseyArt.spaced(Font.BOLD, 92f, 0.12f));
        OdysseyArt.title(g, "ODYSSEY", w / 2, (int) (h * 0.25));
        OdysseyArt.ornament(g, w / 2, (int) (h * 0.25) + 24, 170);
        g.setFont(OdysseyArt.spaced(Font.PLAIN, 24f, 0.32f));
        g.setColor(OdysseyArt.IVORY);
        OdysseyArt.centered(g, "THE JOURNEY HOME", w / 2, (int) (h * 0.25) + 64);

        g.setFont(OdysseyArt.serif(Font.ITALIC, 15f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 220));
        OdysseyArt.centered(g, "Sail from Troy past monsters and reefs to reach Ithaca.", w / 2, (int) (h * 0.56) + 92);
        g.setFont(OdysseyArt.serif(Font.PLAIN, 13f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 170));
        OdysseyArt.centered(g, "Arrow keys or buttons to sail  ·  Restart any time", w / 2, h - 18);
        g.dispose();
    }

    private void landmark(Graphics2D g, String rel, int cropTop, int x, int width, int y, String name) {
        BufferedImage src = OdysseyArt.image(rel);
        if (src == null) return;
        int height = width * (src.getHeight() - cropTop) / src.getWidth();
        OdysseyArt.frame(g, x - 8, y - 8, width + 16, height + 40, 14);
        g.drawImage(src, x, y, x + width, y + height, 0, cropTop, src.getWidth(), src.getHeight(), null);
        g.setColor(OdysseyArt.BRONZE);
        g.drawRect(x, y, width, height);
        g.setFont(OdysseyArt.spaced(Font.BOLD, 15f, 0.15f));
        g.setColor(OdysseyArt.GOLD);
        OdysseyArt.centered(g, name, x + width / 2, y + height + 23);
    }
}
