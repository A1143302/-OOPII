import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** 像素風背景：階梯狀的天空、雲、遠山、樹、草地、花、籬笆（畫一次後快取） */
public final class Scenery {
    private Scenery() {}

    private static final BufferedImage[] cache = new BufferedImage[2];
    private static final int[] cw = new int[2], ch = new int[2];

    public static void paint(Graphics2D g, int w, int h) { paint(g, w, h, true); }

    /** trees=false：不畫樹（遊戲畫面被面板蓋住，樹會露出來很奇怪） */
    public static void paint(Graphics2D g, int w, int h, boolean trees) {
        if (w <= 0 || h <= 0) return;
        int k = trees ? 1 : 0;
        if (cache[k] == null || cw[k] != w || ch[k] != h) { cache[k] = render(w, h, trees); cw[k] = w; ch[k] = h; }
        g.drawImage(cache[k], 0, 0, null);
    }

    private static BufferedImage render(int w, int h, boolean trees) {
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        int gt = (int) (h * 0.80);                                   // 草地頂端

        // 天空：一格一格的色帶
        Color top = new Color(0x6CBFEF), bot = new Color(0xDCF3FB);
        int bands = 14;
        for (int i = 0; i < bands; i++) {
            g.setColor(Ui.mix(top, bot, i / (double) (bands - 1)));
            g.fillRect(0, i * gt / bands, w, gt / bands + 2);
        }

        // 雲
        cloud(g, (int) (w * 0.07), (int) (h * 0.10), 6);
        cloud(g, (int) (w * 0.55), (int) (h * 0.05), 5);
        cloud(g, (int) (w * 0.82), (int) (h * 0.20), 6);
        cloud(g, (int) (w * 0.30), (int) (h * 0.33), 4);

        // 遠山（兩層）
        hills(g, w, gt, 0xB9E6A3, 60, 0.011, 0.6);
        hills(g, w, gt, 0xA3DB8B, 36, 0.017, 2.1);

        // 樹
        if (trees) {
            tree(g, (int) (w * 0.05), gt + 4, 6);
            tree(g, (int) (w * 0.93), gt + 6, 7);
            tree(g, (int) (w * 0.16), gt - 2, 4);
            tree(g, (int) (w * 0.84), gt - 4, 4);
        }

        // 草地：色帶
        Color g1 = new Color(0x97DB70), g2 = new Color(0x74C157);
        int gb = 6;
        for (int i = 0; i < gb; i++) {
            g.setColor(Ui.mix(g1, g2, i / (double) (gb - 1)));
            int y0 = gt + i * (h - gt) / gb;
            g.fillRect(0, y0, w, (h - gt) / gb + 2);
        }

        // 花
        Random r = new Random(11);
        Color[] fc = {Color.WHITE, new Color(0xFFB3C7), new Color(0xFFE066)};
        for (int i = 0; i < 46; i++) {
            int x = r.nextInt(w), y = gt + 10 + r.nextInt(Math.max(1, h - gt - 20));
            g.setColor(fc[r.nextInt(fc.length)]);
            g.fillRect(x, y - 3, 3, 3); g.fillRect(x - 3, y, 3, 3); g.fillRect(x + 3, y, 3, 3); g.fillRect(x, y + 3, 3, 3);
            g.setColor(new Color(0xFFD23F));
            g.fillRect(x, y, 3, 3);
        }

        // 籬笆
        fence(g, 0, h - 8, Math.min(w / 6, 120));
        fence(g, w - Math.min(w / 6, 120), h - 8, Math.min(w / 6, 120));
        g.dispose();
        return im;
    }

    private static void cloud(Graphics2D g, int x, int y, int s) {
        g.setColor(Color.WHITE);
        g.fillRect(x + 2 * s, y, 5 * s, s);
        g.fillRect(x + s, y + s, 8 * s, s);
        g.fillRect(x, y + 2 * s, 11 * s, 2 * s);
        g.setColor(new Color(0xE3F2FB));
        g.fillRect(x + s, y + 4 * s - s / 2, 9 * s, s / 2 + 1);
    }

    private static void hills(Graphics2D g, int w, int gt, int rgb, int amp, double freq, double phase) {
        g.setColor(new Color(rgb));
        for (int x = 0; x < w; x += 6) {
            int hh = (int) (amp * (0.55 + 0.45 * Math.sin(x * freq + phase)));
            hh = hh / 6 * 6;
            g.fillRect(x, gt - hh, 6, hh + 2);
        }
    }

    private static void tree(Graphics2D g, int x, int gy, int s) {
        g.setColor(new Color(0x8B5E3C));
        g.fillRect(x + 2 * s, gy - 4 * s, 2 * s, 4 * s);
        Color leaf = new Color(0x5BB04C), leafD = new Color(0x449A3E);
        g.setColor(leaf);
        g.fillRect(x, gy - 8 * s, 6 * s, 4 * s);
        g.fillRect(x + s, gy - 10 * s, 4 * s, 2 * s);
        g.setColor(leafD);
        g.fillRect(x + 4 * s, gy - 8 * s, 2 * s, 4 * s);
        g.fillRect(x, gy - 5 * s, 6 * s, s);
    }

    private static void fence(Graphics2D g, int x0, int y, int len) {
        Color wood = new Color(0xB5814E), woodD = new Color(0x8C5E35);
        g.setColor(wood);
        g.fillRect(x0, y - 22, len, 4);
        g.fillRect(x0, y - 11, len, 4);
        for (int x = x0 + 4; x < x0 + len - 4; x += 22) {
            g.setColor(wood); g.fillRect(x, y - 28, 8, 32);
            g.setColor(woodD); g.fillRect(x + 6, y - 28, 2, 32);
        }
    }
}
