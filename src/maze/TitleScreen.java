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
    private final OdysseyArt.Button sound = new OdysseyArt.Button("", 12f).quiet();
    private BufferedImage distant;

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

    /**
     * Ithaca far away at dusk: the feathered island with its own sky tinted to the dusk sky, so it
     * melts into the horizon instead of showing a patch of a different sky. Built once.
     */
    private BufferedImage distantIthaca() {
        if (distant != null) return distant;
        BufferedImage src = OdysseyArt.feathered("locations/ithaca_finish.png", 252, 120, 0.5f);
        if (src == null) return null;
        distant = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = distant.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.setComposite(AlphaComposite.SrcAtop);
        g.setPaint(new LinearGradientPaint(0, 0, 0, src.getHeight(), new float[] {0f, 0.45f, 0.8f},
                new Color[] {new Color(0x8A5A4A), OdysseyArt.alpha(new Color(0xB07050), 120), OdysseyArt.alpha(OdysseyArt.GOLD, 0)}));
        g.fillRect(0, 0, src.getWidth(), src.getHeight());
        g.dispose();
        return distant;
    }

    static String soundLabel(SoundBoard audio) { return audio.muted() ? "SOUND: OFF" : "SOUND: ON"; }

    /** Make START VOYAGE the window's default button, so Enter also begins the game. */
    @Override public void addNotify() {
        super.addNotify();
        if (getRootPane() != null) getRootPane().setDefaultButton(start);
    }

    @Override public void doLayout() {
        int w = getWidth(), h = getHeight();
        start.setBounds(w / 2 - 140, (int) (h * 0.60), 280, 58);
        sound.setBounds(w - 150, 18, 132, 32);
    }

    /**
     * One calm scene with a single focal line: title, then START VOYAGE, then the ship heading to
     * Ithaca on the horizon. Dusk sky, one sun glow and its path on the water, dark edges.
     */
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight(), horizon = (int) (h * 0.50);
        int sunX = (int) (w * 0.70);

        g.setPaint(new LinearGradientPaint(0, 0, 0, horizon, new float[] {0f, 0.6f, 1f},
                new Color[] {OdysseyArt.DEEP, new Color(0x24365A), new Color(0x8A5A4A)}));
        g.fillRect(0, 0, w, horizon);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(sunX, horizon), w * 0.42f, new float[] {0f, 0.25f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, 210), OdysseyArt.alpha(new Color(0xE07A3C), 80),
                        OdysseyArt.alpha(OdysseyArt.DEEP, 0)}));
        g.fillRect(0, 0, w, horizon);

        BufferedImage sea = OdysseyArt.cover("tiles/ocean_background.png", w, h - horizon);
        if (sea != null) {
            g.drawImage(sea, 0, horizon, null);
        } else {
            g.setPaint(new GradientPaint(0, horizon, OdysseyArt.TEAL, 0, h, OdysseyArt.NAVY));
            g.fillRect(0, horizon, w, h - horizon);
        }
        g.setPaint(new GradientPaint(0, horizon, OdysseyArt.alpha(new Color(0x24365A), 120), 0, h,
                OdysseyArt.alpha(OdysseyArt.DEEP, 200)));
        g.fillRect(0, horizon, w, h - horizon);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(sunX, horizon + 40), w * 0.22f, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.GOLD, 90), OdysseyArt.alpha(OdysseyArt.GOLD, 0)}));
        g.fillRect(0, horizon, w, h - horizon);   // the sun's path on the water

        BufferedImage home = distantIthaca();
        if (home != null) g.drawImage(home, sunX - home.getWidth() / 2, horizon - 78, null);

        BufferedImage ship = OdysseyArt.scaled("player/ship_right.png", 180, 180);
        if (ship != null) g.drawImage(ship, (int) (w * 0.22) - 90, h - 205, null);

        g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h * 0.45f), Math.max(w, h) * 0.75f,
                new float[] {0.5f, 1f}, new Color[] {OdysseyArt.alpha(Color.BLACK, 0), OdysseyArt.alpha(Color.BLACK, 150)}));
        g.fillRect(0, 0, w, h);

        int titleY = (int) (h * 0.27);
        g.setFont(OdysseyArt.display(Font.BOLD, 96f, 0.10f));
        OdysseyArt.title(g, "ODYSSEY", w / 2, titleY);
        OdysseyArt.ornament(g, w / 2, titleY + 26, 150);
        g.setFont(OdysseyArt.text(Font.PLAIN, 20f, 0.42f));
        g.setColor(OdysseyArt.IVORY);
        OdysseyArt.centered(g, "THE JOURNEY HOME", w / 2, titleY + 64);

        g.setFont(OdysseyArt.text(Font.ITALIC, 15f, 0f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 210));
        OdysseyArt.centered(g, "Sail from Troy past monsters and reefs to reach Ithaca.", w / 2, (int) (h * 0.60) + 88);
        g.setFont(OdysseyArt.text(Font.PLAIN, 12f, 0.06f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 140));
        OdysseyArt.centered(g, "Arrow keys or buttons to sail  \u00b7  Restart any time", w / 2, h - 20);
        g.dispose();
    }
}
