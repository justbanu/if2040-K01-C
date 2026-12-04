package nangor.gui;

import java.awt.Color;

// Gameplay uses the menu's garden, timber, and parchment colors.
public final class Theme {
    public static final Color BG = new Color(0x18291F);
    public static final Color PANEL = new Color(0x3B2B20);
    public static final Color PANEL_LIGHT = new Color(0x65523A);
    public static final Color TEXT = GameTheme.PAPER;
    public static final Color GOLD = new Color(0xF1D28B);
    public static final Color GOLD_DARK = new Color(0xB28B42);
    public static final Color RED = new Color(0xEC8871);
    public static final Color GREEN = new Color(0xADC376);
    public static final Color CYAN = new Color(0xB7D5A2);
    public static final Color BLUE = new Color(0xA8D1DC);

    private Theme() { }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); }

}
