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
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Visual theme for the Odyssey skin: palette, fonts, cached images and themed widgets. Purely visual. */
final class OdysseyArt {
    static final Color NAVY = new Color(0x102B46);
    static final Color DEEP = new Color(0x0A1C30);
    static final Color TEAL = new Color(0x176B78);
    static final Color SEAFOAM = new Color(0x55A8A0);
    static final Color IVORY = new Color(0xE8DAB8);
    static final Color BRONZE = new Color(0xC58A43);
    static final Color GOLD = new Color(0xF3B65C);

    static final String ASSETS = "ODYSSEY_HANDOFF/assets/";
    static final Path ROOT = findRoot();

    private static final String[] OBSTACLES = {"obstacles/cyclops.png", "obstacles/scylla_tentacles.png",
            "obstacles/charybdis_whirlpool.png", "obstacles/rocky_reef.png", "obstacles/shipwreck.png"};
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final String FAMILY = pickFamily();

    private OdysseyArt() { }

    /** Repository root: the run directory, or the parent of the compiled classes folder (out/). */
    private static Path findRoot() {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Paths.get("").toAbsolutePath());
        try {
            Path classes = Paths.get(OdysseyArt.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            candidates.add(classes.getParent());
            candidates.add(classes);
        } catch (URISyntaxException | RuntimeException ignored) {
            // fall back to the working directory
        }
        for (Path p : candidates) {
            if (p != null && Files.isDirectory(p.resolve(ASSETS))) return p;
        }
        return candidates.get(0);
    }

    private static String pickFamily() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[] {"Cinzel", "Trajan Pro", "Palatino", "Georgia"}) {
            if (installed.contains(f)) return f;
        }
        return Font.SERIF;
    }

    static Font serif(int style, float size) { return new Font(FAMILY, style, 12).deriveFont(size); }

    static Font spaced(int style, float size, float tracking) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.TRACKING, tracking);
        return serif(style, size).deriveFont(attrs);
    }

    /** Asset file decoded once; null when missing or unreadable (callers draw a fallback). */
    static BufferedImage image(String rel) {
        if (CACHE.containsKey(rel)) return CACHE.get(rel);
        BufferedImage img = null;
        try {
            File f = ROOT.resolve(ASSETS + rel).toFile();
            if (f.isFile()) img = ImageIO.read(f);
        } catch (Exception | LinkageError unreadable) {
            img = null;
        }
        CACHE.put(rel, img);
        return img;
    }

    /** Scaled copy, rendered once per size and then reused by every repaint. */
    static BufferedImage scaled(String rel, int w, int h) {
        String key = rel + "@" + w + "x" + h;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        BufferedImage src = image(rel);
        BufferedImage out = null;
        if (src != null) {
            out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
            g.dispose();
        }
        CACHE.put(key, out);
        return out;
    }

    /** Crop a source region and scale it to w x h, once; later calls reuse the cached result. */
    static BufferedImage crop(String rel, int sx, int sy, int sw, int sh, int w, int h) {
        String key = rel + "#" + sx + "," + sy + "," + sw + "," + sh + "@" + w + "x" + h;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        BufferedImage src = image(rel);
        BufferedImage out = null;
        if (src != null) {
            sw = Math.min(sw, src.getWidth() - sx);
            sh = Math.min(sh, src.getHeight() - sy);
            out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, sx, sy, sx + sw, sy + sh, null);
            g.dispose();
        }
        CACHE.put(key, out);
        return out;
    }

    /** Like CSS background-size: cover. Keeps the aspect ratio, crops the overflow evenly. */
    static BufferedImage cover(String rel, int w, int h) {
        BufferedImage src = image(rel);
        if (src == null) return null;
        double scale = Math.max(w / (double) src.getWidth(), h / (double) src.getHeight());
        int sw = (int) Math.round(w / scale), sh = (int) Math.round(h / scale);
        return crop(rel, (src.getWidth() - sw) / 2, (src.getHeight() - sh) / 2, sw, sh, w, h);
    }

    /** Deterministic per-cell choice, so obstacle art never changes between repaints. */
    static String obstacleFor(int r, int c) { return OBSTACLES[Math.floorMod(r * 2 + c * 3, OBSTACLES.length)]; }

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return g2;
    }

    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    static void centered(Graphics2D g, String text, int cx, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text) / 2, baseline);
    }

    /** Gold text with a soft dark shadow for titles. */
    static void title(Graphics2D g, String text, int cx, int baseline) {
        g.setColor(alpha(Color.BLACK, 140));
        centered(g, text, cx + 2, baseline + 3);
        g.setPaint(new GradientPaint(0, baseline - g.getFont().getSize(), GOLD, 0, baseline, BRONZE));
        centered(g, text, cx, baseline);
    }

    /** Navy panel with a double bronze border, used for cards and frames. */
    static void frame(Graphics2D g, int x, int y, int w, int h, int arc) {
        g.setPaint(new GradientPaint(x, y, NAVY, x, y + h, DEEP));
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setStroke(new BasicStroke(2f));
        g.setColor(BRONZE);
        g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, arc, arc);
        g.setStroke(new BasicStroke(1f));
        g.setColor(alpha(GOLD, 90));
        g.drawRoundRect(x + 5, y + 5, w - 11, h - 11, Math.max(0, arc - 6), Math.max(0, arc - 6));
    }

    /** Small diamond-and-line ornament under titles. */
    static void ornament(Graphics2D g, int cx, int y, int half) {
        g.setColor(BRONZE);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(cx - half, y, cx - 10, y);
        g.drawLine(cx + 10, y, cx + half, y);
        Polygon d = new Polygon(new int[] {cx, cx + 6, cx, cx - 6}, new int[] {y - 6, y, y + 6, y}, 4);
        g.setColor(GOLD);
        g.fillPolygon(d);
    }

    /** Bronze plaque button with hover glow. Behaviour comes from the Action or listeners as usual. */
    static final class Button extends JButton {
        private final float size;

        Button(String text, float size) {
            super(text);
            this.size = size;
            init();
        }

        Button(Action action, float size) {
            super(action);
            this.size = size;
            init();
        }

        private void init() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setForeground(IVORY);
            setFont(spaced(Font.BOLD, size, 0.08f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            int w = getWidth(), h = getHeight(), arc = h / 2;
            boolean hot = getModel().isRollover();
            boolean down = getModel().isPressed();
            Color top = down ? new Color(0x5A2A14) : hot ? new Color(0x8E4A22) : new Color(0x6E3519);
            g.setPaint(new GradientPaint(0, 0, top, 0, h, new Color(0x3A1A0C)));
            g.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
            g.setStroke(new BasicStroke(hot ? 2.4f : 1.8f));
            g.setColor(hot ? GOLD : BRONZE);
            g.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            g.setColor(alpha(GOLD, hot ? 120 : 60));
            g.drawRoundRect(4, 4, w - 9, h - 9, Math.max(0, arc - 6), Math.max(0, arc - 6));
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(hot ? Color.WHITE : getForeground());
            String text = getText();
            g.drawString(text, (w - fm.stringWidth(text)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2 + (down ? 1 : 0));
            g.dispose();
        }
    }
}
