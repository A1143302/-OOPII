import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** 共用的顏色、字型與像素風繪圖小工具 */
public final class Ui {
    private Ui() {}

    /** 像素單位（缺角、邊框的大小） */
    public static final int U = 3;

    public static final Color CREAM = new Color(0xFFF7E3);
    public static final Color CREAM2 = new Color(0xF8EBCB);
    public static final Color PANEL_BORDER = new Color(0xB98A5E);
    public static final Color BROWN = new Color(0x9A6B43);
    public static final Color BROWN_DARK = new Color(0x5B3A21);
    public static final Color ACCENT = new Color(0xF28B3A);
    public static final Color GREEN = new Color(0x5DB95C);
    public static final Color BLUE = new Color(0x3F8FE0);
    public static final Color RED = new Color(0xE9604F);
    /** 4 條跑道（Player 1~4）的代表色：藍、橘、綠、紫 */
    public static final Color[] LANE = {
        new Color(0x3F8FE0), new Color(0xF28B3A), new Color(0x5DB95C), new Color(0x8F64DA)};

    public static Color lane(int i) { return LANE[Math.floorMod(i, LANE.length)]; }

    public static Color mix(Color a, Color b, double t) {
        return new Color(
            (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
            (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // ---------------- 字型 ----------------
    private static final String[] CANDIDATES = {
        "Microsoft JhengHei", "微軟正黑體", "PingFang TC", "Noto Sans CJK TC",
        "Noto Sans TC", "WenQuanYi Zen Hei", "Dialog"};
    private static String family;

    private static synchronized String family() {
        if (family == null) {
            Set<String> names = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String c : CANDIDATES) if (names.contains(c)) { family = c; break; }
            if (family == null) family = "Dialog";
        }
        return family;
    }

    public static Font font(int style, int size) { return new Font(family(), style, size); }

    public static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // ---------------- 像素風面板 ----------------
    /** 四個角缺一格的矩形（像素風圓角） */
    public static Shape notch(int x, int y, int w, int h) {
        int u = U;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + u, y); p.lineTo(x + w - u, y); p.lineTo(x + w - u, y + u); p.lineTo(x + w, y + u);
        p.lineTo(x + w, y + h - u); p.lineTo(x + w - u, y + h - u); p.lineTo(x + w - u, y + h);
        p.lineTo(x + u, y + h); p.lineTo(x + u, y + h - u); p.lineTo(x, y + h - u);
        p.lineTo(x, y + u); p.lineTo(x + u, y + u);
        p.closePath();
        return p;
    }

    /** 米色面板：外框 + 內底 + 淡淡陰影 */
    public static void panel(Graphics2D g, int x, int y, int w, int h, Color fill, Color border) {
        g.setColor(new Color(0, 0, 0, 34));
        g.fill(notch(x + U, y + 2 * U, w, h));
        panelFlat(g, x, y, w, h, fill, border);
    }

    /** 沒有陰影的面板（內底可以半透明，外框是空心的） */
    public static void panelFlat(Graphics2D g, int x, int y, int w, int h, Color fill, Color border) {
        Area ring = new Area(notch(x, y, w, h));
        Area inner = new Area(notch(x + U, y + U, w - 2 * U, h - 2 * U));
        ring.subtract(inner);
        g.setColor(border);
        g.fill(ring);
        g.setColor(fill);
        g.fill(inner);
    }

    // ---------------- 文字 ----------------
    public static void outlined(Graphics2D g, String s, int x, int y, Color fill, Color outline, int t) {
        g.setColor(outline);
        for (int dx = -t; dx <= t; dx++)
            for (int dy = -t; dy <= t; dy++) {
                if (dx == 0 && dy == 0) continue;
                if (dx * dx + dy * dy > t * t + 1) continue;
                g.drawString(s, x + dx, y + dy);
            }
        g.setColor(fill);
        g.drawString(s, x, y);
    }

    public static void outlinedCentered(Graphics2D g, String s, int cx, int y, Color fill, Color outline, int t) {
        outlined(g, s, cx - g.getFontMetrics().stringWidth(s) / 2, y, fill, outline, t);
    }

    public static void drawCentered(Graphics2D g, String s, int cx, int baseline) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
    }

    public static void drawRight(Graphics2D g, String s, int rightX, int baseline) {
        g.drawString(s, rightX - g.getFontMetrics().stringWidth(s), baseline);
    }

    // ---------------- 小圖樣 ----------------
    public static void sparkle(Graphics2D g, int cx, int cy, int r, Color c) {
        Path2D.Double p = new Path2D.Double();
        double q = r / 4.0;
        p.moveTo(cx, cy - r); p.lineTo(cx + q, cy - q); p.lineTo(cx + r, cy); p.lineTo(cx + q, cy + q);
        p.lineTo(cx, cy + r); p.lineTo(cx - q, cy + q); p.lineTo(cx - r, cy); p.lineTo(cx - q, cy - q);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    private static final String[] HEART = {
        ".XX.XX.",
        "XXXXXXX",
        "XXXXXXX",
        ".XXXXX.",
        "..XXX..",
        "...X..."};

    public static void heart(Graphics2D g, int x, int y, int u, Color c) {
        g.setColor(c);
        for (int r = 0; r < HEART.length; r++)
            for (int k = 0; k < HEART[r].length(); k++)
                if (HEART[r].charAt(k) == 'X') g.fillRect(x + k * u, y + r * u, u, u);
    }
}
