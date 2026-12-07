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
    /**
     * The game's only two font families. DISPLAY, a high-contrast inscription-style serif, is for
     * titles, headings and numbers. TEXT, a classical humanist face, is for subtitles, buttons,
     * labels and messages. Hierarchy comes from size, weight and tracking, never a third family.
     * Each picks the first family installed (macOS / Windows fallbacks), else Java's logical font.
     */
    private static final String DISPLAY = pickFamily(Font.SERIF,
            "Cinzel", "Trajan Pro", "Didot", "Palatino Linotype", "Palatino", "Georgia");
    private static final String TEXT = pickFamily(Font.SANS_SERIF,
            "Optima", "Candara", "Gill Sans", "Gill Sans MT", "Segoe UI");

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

    private static String pickFamily(String fallback, String... wanted) {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : wanted) {
            if (installed.contains(f)) return f;
        }
        return fallback;
    }

    static Font display(int style, float size, float tracking) { return font(DISPLAY, style, size, tracking); }

    static Font text(int style, float size, float tracking) { return font(TEXT, style, size, tracking); }

    private static Font font(String family, int style, float size, float tracking) {
        Font f = new Font(family, style, 12).deriveFont(size);
        if (tracking == 0f) return f;
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.TRACKING, tracking);
        return f.deriveFont(attrs);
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

    /**
     * Scaled copy whose edges fade out in a soft ellipse, cached once per size. Removes the square
     * edges of the supplied sprites so they sit in the water instead of looking like stickers.
     */
    static BufferedImage feathered(String rel, int w, int h) { return feathered(rel, w, h, 0.72f); }

    /** As above; {@code reach} is the ellipse radius as a fraction of the size (smaller fades more). */
    static BufferedImage feathered(String rel, int w, int h, float reach) {
        String key = rel + "~feather" + reach + "@" + w + "x" + h;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        BufferedImage src = scaled(rel, w, h);
        BufferedImage out = null;
        if (src != null) {
            out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(src, 0, 0, null);
            g.setComposite(AlphaComposite.DstIn);
            java.awt.geom.AffineTransform ellipse = new java.awt.geom.AffineTransform();
            ellipse.translate(w / 2.0, h / 2.0);
            ellipse.scale(w * reach, h * reach);
            g.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Float(0, 0), 1f, new java.awt.geom.Point2D.Float(0, 0),
                    new float[] {0f, 0.8f, 1f}, new Color[] {Color.WHITE, Color.WHITE, alpha(Color.WHITE, 0)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE, MultipleGradientPaint.ColorSpaceType.SRGB, ellipse));
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
        CACHE.put(key, out);
        return out;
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
        g.setColor(alpha(GOLD, 45));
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
        private boolean quiet;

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

        /** Secondary style: outline only, so the main actions keep the visual weight. */
        Button quiet() {
            quiet = true;
            setForeground(alpha(IVORY, 215));
            return this;
        }

        private void init() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setForeground(IVORY);
            setFont(text(Font.BOLD, size, 0.08f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            int w = getWidth(), h = getHeight(), arc = h / 2;
            boolean hot = getModel().isRollover();
            boolean down = getModel().isPressed();
            if (quiet) {
                g.setColor(alpha(NAVY, down ? 230 : hot ? 200 : 140));
                g.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
                g.setStroke(new BasicStroke(1.2f));
                g.setColor(alpha(hot ? GOLD : BRONZE, hot ? 230 : 150));
                g.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            } else {
                Color top = down ? new Color(0x5A2A14) : hot ? new Color(0x8E4A22) : new Color(0x6E3519);
                g.setPaint(new GradientPaint(0, 0, top, 0, h, new Color(0x3A1A0C)));
                g.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);
                g.setStroke(new BasicStroke(hot ? 2.2f : 1.6f));
                g.setColor(hot ? GOLD : BRONZE);
                g.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            }
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(hot ? Color.WHITE : getForeground());
            String text = getText();
            g.drawString(text, (w - fm.stringWidth(text)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2 + (down ? 1 : 0));
            g.dispose();
        }
    }
}
