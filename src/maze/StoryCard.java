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
import java.awt.event.MouseAdapter;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * The opening of a chapter, shown over the board before the ship may move. The story appears one
 * part at a time; SET SAIL works from the first frame, so nobody has to wait for the text.
 */
final class StoryCard extends JPanel {
    private static final int CARD_W = 520;
    private static final int CARD_H = 392;
    private static final int PART_MS = 1300;   // time between two parts of the story
    private static final int FADE_MS = 700;
    private final OdysseyArt.Button sail = new OdysseyArt.Button("SET SAIL", 16f);
    private final Chapter chapter;
    private final Runnable onSail;
    private final Timer reveal = new Timer(16, null);
    private long shownAt;

    /** {@code onSail} runs once the card is closed and the chapter really starts. */
    StoryCard(Chapter chapter, Runnable onSail) {
        super(null);
        this.chapter = chapter;
        this.onSail = onSail;
        setOpaque(false);
        setVisible(false);
        addMouseListener(new MouseAdapter() { });   // swallow clicks meant for the board
        sail.addActionListener(e -> dismiss());
        add(sail);
        reveal.addActionListener(e -> {
            if (opacity(chapter.intro().size()) >= 1f) reveal.stop();
            repaint();
        });
    }

    void open() {
        shownAt = System.currentTimeMillis();
        setVisible(true);
        reveal.start();
    }

    void dismiss() {
        reveal.stop();
        setVisible(false);
        onSail.run();
    }

    /** Fade of part i: each one starts PART_MS after the one before it. */
    private float opacity(int i) {
        float t = (System.currentTimeMillis() - shownAt - (long) i * PART_MS) / (float) FADE_MS;
        return Math.max(0f, Math.min(1f, t));
    }

    @Override public void doLayout() {
        sail.setBounds(getWidth() / 2 - 100, (getHeight() + CARD_H) / 2 - 62, 200, 46);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = OdysseyArt.smooth(g0);
        int w = getWidth(), h = getHeight(), cx = w / 2;
        OdysseyArt.dim(g, w, h);
        int y = (h - CARD_H) / 2;
        OdysseyArt.frame(g, (w - CARD_W) / 2, y, CARD_W, CARD_H, 22);

        g.setFont(OdysseyArt.text(Font.BOLD, 13f, 0.3f));
        g.setColor(OdysseyArt.SEAFOAM);
        OdysseyArt.centered(g, "CHAPTER " + chapter.numeral(), cx, y + 42);
        g.setFont(OdysseyArt.display(Font.BOLD, 30f, 0.05f));
        OdysseyArt.title(g, chapter.title(), cx, y + 82);
        OdysseyArt.ornament(g, cx, y + 104, 120);

        int line = y + 138;
        for (int i = 0; i < chapter.intro().size(); i++) {
            g.setComposite(AlphaComposite.SrcOver.derive(opacity(i)));
            g.setFont(OdysseyArt.text(Font.ITALIC, 16f, 0f));
            g.setColor(OdysseyArt.IVORY);
            for (String s : chapter.intro().get(i).split("\n")) {
                OdysseyArt.centered(g, s, cx, line);
                line += 21;
            }
            line += 11;
        }
        g.setComposite(AlphaComposite.SrcOver.derive(opacity(chapter.intro().size())));
        g.setFont(OdysseyArt.text(Font.BOLD, 13f, 0.16f));
        g.setColor(OdysseyArt.GOLD);
        OdysseyArt.centered(g, chapter.from().name() + "  TO  " + chapter.to().name(), cx, y + CARD_H - 78);
        g.dispose();
    }
}
