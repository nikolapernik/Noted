import java.awt.Color;
import java.awt.Font;

public final class SynthTheme {
    private SynthTheme() {}

    // Backgrounds
    public static final Color BG_DARK    = new Color(18,  19,  24);
    public static final Color BG_PANEL   = new Color(26,  28,  36);
    public static final Color BG_SECTION = new Color(32,  35,  46);
    public static final Color BG_CONTROL = new Color(14,  15,  20);

    // Accents
    public static final Color ACCENT       = new Color(200, 255,  60);   // yellow-green
    public static final Color ACCENT_DIM   = new Color( 80, 102,  24);
    public static final Color ACCENT_ORANGE= new Color(255, 110,  50);
    public static final Color ACCENT_BLUE  = new Color( 60, 200, 255);

    // Text
    public static final Color TEXT_BRIGHT = new Color(210, 215, 230);
    public static final Color TEXT_DIM    = new Color( 90, 100, 120);
    public static final Color TEXT_OFF    = new Color( 55,  60,  75);

    // Borders
    public static final Color BORDER      = new Color( 42,  46,  60);
    public static final Color BORDER_LIT  = new Color( 70,  80, 100);

    // Fonts
    public static final Font  FONT_MONO   = new Font("Monospaced", Font.PLAIN,  11);
    public static final Font  FONT_MONO_S = new Font("Monospaced", Font.PLAIN,   9);
    public static final Font  FONT_LABEL  = new Font("Monospaced", Font.BOLD,   10);
    public static final Font  FONT_TITLE  = new Font("Monospaced", Font.BOLD,   12);
    public static final Font  FONT_DISP   = new Font("Monospaced", Font.BOLD,   18);
}
