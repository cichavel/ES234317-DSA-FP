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
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/** Opening screen. START VOYAGE runs the supplied callback, which switches to the game. */
final class TitleScreen extends JPanel {
    private final OdysseyArt.Button start = new OdysseyArt.Button("START VOYAGE", 22f);
    private final OdysseyArt.Button sound = new OdysseyArt.Button("", 12f).quiet();
    /** Opening panorama (asset pack v2): Troy, the ship and Ithaca are all inside this one image. */
    private static final String PANORAMA = "backgrounds/opening_panorama.png";

    TitleScreen(SoundBoard audio, Runnable startVoyage) {
        super(null);
        setOpaque(true);
        setBackground(OdysseyArt.DEEP);
        setPreferredSize(new Dimension(1160, 660));   // close to the panorama's 16:9, so the crop keeps both coasts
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
        ready();
    }

    /** Called whenever the title comes back on screen, so Enter works on it again. */
    void ready() {
        if (getRootPane() != null) getRootPane().setDefaultButton(start);
    }

    @Override public void doLayout() {
        int w = getWidth(), h = getHeight();
        start.setBounds(w / 2 - 140, (int) (h * 0.76), 280, 58);
        sound.setBounds(w - 150, 18, 132, 32);
    }

    /**
     * The panorama fills the screen (cover crop, aspect kept, centred on the horizon). Nothing is
     * drawn over its landmarks or its ship. Two soft dark gradients, over the sky for the title
     * and over the near sea for START VOYAGE, keep the live Swing text and button readable.
     */
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight();

        BufferedImage scene = OdysseyArt.cover(PANORAMA, w, h);
        if (scene != null) {
            g.drawImage(scene, 0, 0, null);
        } else {   // panorama missing: plain dusk sky and sea, so the screen still works
            g.setPaint(new GradientPaint(0, 0, OdysseyArt.NAVY, 0, h * 0.6f, new Color(0x8A5A4A)));
            g.fillRect(0, 0, w, (int) (h * 0.6));
            g.setPaint(new GradientPaint(0, h * 0.6f, OdysseyArt.TEAL, 0, h, OdysseyArt.DEEP));
            g.fillRect(0, (int) (h * 0.6), w, h - (int) (h * 0.6));
        }
        g.setPaint(new LinearGradientPaint(0, 0, 0, h * 0.48f, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.DEEP, 170), OdysseyArt.alpha(OdysseyArt.DEEP, 0)}));
        g.fillRect(0, 0, w, (int) (h * 0.48));
        g.setPaint(new LinearGradientPaint(0, h * 0.62f, 0, h, new float[] {0f, 1f},
                new Color[] {OdysseyArt.alpha(OdysseyArt.DEEP, 0), OdysseyArt.alpha(OdysseyArt.DEEP, 205)}));
        g.fillRect(0, (int) (h * 0.62), w, h - (int) (h * 0.62));

        int titleY = (int) (h * 0.21);
        g.setFont(OdysseyArt.display(Font.BOLD, 96f, 0.10f));
        OdysseyArt.title(g, "ODYSSEY", w / 2, titleY);
        OdysseyArt.ornament(g, w / 2, titleY + 26, 150);
        g.setFont(OdysseyArt.text(Font.PLAIN, 20f, 0.42f));
        g.setColor(OdysseyArt.IVORY);
        OdysseyArt.centered(g, "THE JOURNEY HOME", w / 2, titleY + 64);

        g.setFont(OdysseyArt.text(Font.ITALIC, 15f, 0f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 225));
        OdysseyArt.centered(g, "Sail from Troy past monsters and reefs to reach Ithaca.", w / 2, (int) (h * 0.76) + 84);
        g.setFont(OdysseyArt.text(Font.PLAIN, 12f, 0.06f));
        g.setColor(OdysseyArt.alpha(OdysseyArt.IVORY, 150));
        OdysseyArt.centered(g, "Arrow keys or buttons to sail  \u00b7  Restart any time", w / 2, h - 16);
        g.dispose();
    }
}
