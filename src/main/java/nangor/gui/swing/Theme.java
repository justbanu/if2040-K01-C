package nangor.ui.swing;

import java.awt.Color;
import java.awt.Font;

/** Warna dan font bersama untuk seluruh tampilan Swing. */
public final class Theme {
    public static final Color BG = new Color(0x0F1218);
    public static final Color PANEL = new Color(0x1A2030);
    public static final Color PANEL_LIGHT = new Color(0x263049);
    public static final Color TEXT = new Color(0xE8ECF5);
    public static final Color MUTED = new Color(0x8D97AD);
    public static final Color GOLD = new Color(0xFFC43D);
    public static final Color GOLD_DARK = new Color(0xC98A12);
    public static final Color RED = new Color(0xFF5A5F);
    public static final Color GREEN = new Color(0x4CD97B);
    public static final Color CYAN = new Color(0x4FD8F0);
    public static final Color BLUE = new Color(0x4DA3FF);
    public static final Color PURPLE = new Color(0xB36BFF);

    public static Font sans(int style, float size) { return new Font(Font.SANS_SERIF, style, 1).deriveFont(style, size); }

    public static Font mono(int style, float size) { return new Font(Font.MONOSPACED, style, 1).deriveFont(style, size); }

    private Theme() { }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
