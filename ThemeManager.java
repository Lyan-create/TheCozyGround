package LogInGui;

import java.awt.Color;

public class ThemeManager {

    public static boolean isDark = true;

    // ── DARK THEME ────────────────────────────────────────────────────────────
    private static final Color DARK_BG         = new Color(12, 10, 8);
    private static final Color DARK_SIDEBAR    = new Color(8, 6, 5);
    private static final Color DARK_CARD       = new Color(22, 17, 13);
    private static final Color DARK_CARD_INNER = new Color(30, 23, 17);
    private static final Color DARK_TEXT_WARM  = new Color(235, 215, 185);
    private static final Color DARK_TEXT_MUTED = new Color(130, 105, 78);
    private static final Color DARK_BORDER     = new Color(42, 32, 22);
    private static final Color DARK_ROW_ALT    = new Color(27, 21, 15);
    private static final Color DARK_SEL_BG     = new Color(60, 42, 24);

    // ── LIGHT THEME ───────────────────────────────────────────────────────────
    private static final Color LIGHT_BG         = new Color(250, 246, 240);
    private static final Color LIGHT_SIDEBAR    = new Color(235, 225, 210);
    private static final Color LIGHT_CARD       = new Color(255, 255, 255);
    private static final Color LIGHT_CARD_INNER = new Color(245, 240, 232);
    private static final Color LIGHT_TEXT_WARM  = new Color(55, 35, 15);
    private static final Color LIGHT_TEXT_MUTED = new Color(140, 110, 75);
    private static final Color LIGHT_BORDER     = new Color(210, 195, 170);
    private static final Color LIGHT_ROW_ALT    = new Color(248, 244, 238);
    private static final Color LIGHT_SEL_BG     = new Color(255, 235, 195);

    // ── GETTERS ───────────────────────────────────────────────────────────────
    public static Color bg()        { return isDark ? DARK_BG         : LIGHT_BG; }
    public static Color sidebar()   { return isDark ? DARK_SIDEBAR    : LIGHT_SIDEBAR; }
    public static Color card()      { return isDark ? DARK_CARD       : LIGHT_CARD; }
    public static Color cardInner() { return isDark ? DARK_CARD_INNER : LIGHT_CARD_INNER; }
    public static Color textWarm()  { return isDark ? DARK_TEXT_WARM  : LIGHT_TEXT_WARM; }
    public static Color textMuted() { return isDark ? DARK_TEXT_MUTED : LIGHT_TEXT_MUTED; }
    public static Color border()    { return isDark ? DARK_BORDER     : LIGHT_BORDER; }
    public static Color rowAlt()    { return isDark ? DARK_ROW_ALT    : LIGHT_ROW_ALT; }
    public static Color selBg()     { return isDark ? DARK_SEL_BG     : LIGHT_SEL_BG; }

    public static void toggle() {
        isDark = !isDark;
    }
}