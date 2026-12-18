import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 角色圖片（像素風）。
 * 若執行資料夾裡有 images/char0.png ~ char3.png 就用你們自己的圖片（建議正方形、透明背景），
 * 沒有的話就用程式畫的預設像素角色。執行 `java CharacterArt` 可把預設角色輸出成 PNG 當範本。
 */
public final class CharacterArt {
    private CharacterArt() {}

    public static final String[] NAMES = {"貓咪", "狐狸", "小熊", "兔兔"};
    public static final int COUNT = NAMES.length;
    private static final int N = 32;                       // 角色畫在 32x32 的小格子上，再放大
    private static final BufferedImage[] IMG = new BufferedImage[COUNT];     // 使用者自訂圖片
    private static final BufferedImage[] SPRITE = new BufferedImage[COUNT];  // 預設像素角色

    static {
        for (int i = 0; i < COUNT; i++) {
            File f = new File("images/char" + i + ".png");
            if (f.isFile()) {
                try { IMG[i] = ImageIO.read(f); } catch (Exception ignored) {}
            }
        }
    }

    /** 全身（頭 + 身體），畫在 (x, y) 開始的 size×size 方框內 */
    public static void draw(Graphics2D g0, int idx, int x, int y, int size) {
        idx = Math.floorMod(idx, COUNT);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        BufferedImage im = IMG[idx] != null ? IMG[idx] : sprite(idx);
        double sc = Math.min((double) size / im.getWidth(), (double) size / im.getHeight());
        int w = (int) (im.getWidth() * sc), h = (int) (im.getHeight() * sc);
        g.drawImage(im, x + (size - w) / 2, y + (size - h) / 2, w, h, null);
        g.dispose();
    }

    /** 大頭貼（只取頭的部分），用在排行榜、玩家卡片 */
    public static void drawAvatar(Graphics2D g0, int idx, int x, int y, int size) {
        idx = Math.floorMod(idx, COUNT);
        if (IMG[idx] != null) { draw(g0, idx, x, y, size); return; }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // 取原圖上半部（頭），貼成接近正方形
        g.drawImage(sprite(idx), x, y + size / 8, x + size, y + size / 8 + size * 24 / 32, 0, 0, N, 24, null);
        g.dispose();
    }

    private static synchronized BufferedImage sprite(int idx) {
        if (SPRITE[idx] == null) SPRITE[idx] = build(idx);
        return SPRITE[idx];
    }

    // ---------- 像素繪圖小工具（關閉反鋸齒） ----------
    private static final class Px {
        final BufferedImage im = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = im.createGraphics();
        Px() { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF); }
        void ell(Color f, Color o, int x, int y, int w, int h) {
            if (o != null) { g.setColor(o); g.fillOval(x - 1, y - 1, w + 2, h + 2); }
            g.setColor(f); g.fillOval(x, y, w, h);
        }
        void rect(Color f, int x, int y, int w, int h) { g.setColor(f); g.fillRect(x, y, w, h); }
        void pix(Color c, int x, int y) { rect(c, x, y, 1, 1); }
        void poly(Color f, Color o, int... p) {
            int n = p.length / 2;
            int[] xs = new int[n], ys = new int[n];
            for (int i = 0; i < n; i++) { xs[i] = p[2 * i]; ys[i] = p[2 * i + 1]; }
            g.setColor(f); g.fillPolygon(xs, ys, n);
            if (o != null) { g.setColor(o); g.drawPolygon(xs, ys, n); }
        }
    }

    private static final Color OUT = new Color(0x4A3326), EYE = new Color(0x2B1D14), PINK = new Color(0xFF9FB0);

    private static void face(Px p, int top) {
        p.rect(EYE, 10, top + 7, 2, 3);
        p.rect(EYE, 20, top + 7, 2, 3);
        p.pix(Color.WHITE, 10, top + 7);
        p.pix(Color.WHITE, 20, top + 7);
        p.rect(PINK, 7, top + 11, 3, 2);
        p.rect(PINK, 22, top + 11, 3, 2);
        p.rect(EYE, 15, top + 11, 2, 1);
        p.pix(EYE, 14, top + 12); p.pix(EYE, 15, top + 13); p.pix(EYE, 16, top + 13); p.pix(EYE, 17, top + 12);
    }

    private static BufferedImage build(int idx) {
        Px p = new Px();
        switch (idx) {
            case 0: { // 貓咪（灰）
                Color fur = new Color(0x9CA7B3), shirt = new Color(0x4C9BE8), white = new Color(0xF2F5F8), dark = new Color(0x6F7C8A);
                p.ell(shirt, OUT, 9, 20, 14, 11);
                p.ell(fur, OUT, 3, 17, 6, 6); p.ell(fur, OUT, 23, 17, 6, 6);
                p.poly(fur, OUT, 6, 9, 7, 1, 14, 6);
                p.poly(fur, OUT, 26, 9, 25, 1, 18, 6);
                p.poly(PINK, null, 8, 7, 8, 4, 11, 6);
                p.poly(PINK, null, 24, 7, 24, 4, 21, 6);
                p.ell(fur, OUT, 5, 5, 22, 17);
                p.ell(white, null, 9, 13, 14, 8);
                p.rect(dark, 14, 6, 1, 3); p.rect(dark, 16, 5, 1, 4); p.rect(dark, 18, 6, 1, 3);
                face(p, 5);
                break;
            }
            case 1: { // 狐狸（橘）
                Color fur = new Color(0xF08A3A), shirt = new Color(0x5DB95C), white = new Color(0xFFF3E4), tip = new Color(0x5C2E12);
                p.ell(shirt, OUT, 9, 20, 14, 11);
                p.ell(fur, OUT, 3, 17, 6, 6); p.ell(fur, OUT, 23, 17, 6, 6);
                p.poly(fur, OUT, 6, 9, 7, 0, 14, 6);
                p.poly(fur, OUT, 26, 9, 25, 0, 18, 6);
                p.poly(tip, null, 7, 1, 9, 3, 6, 4);
                p.poly(tip, null, 25, 1, 23, 3, 26, 4);
                p.ell(fur, OUT, 5, 5, 22, 17);
                p.ell(white, null, 8, 14, 16, 7);
                face(p, 5);
                p.rect(EYE, 15, 16, 2, 2);
                break;
            }
            case 2: { // 小熊（棕）
                Color fur = new Color(0x9B6B45), shirt = new Color(0xF2A33A), muzzle = new Color(0xDDB88C), inner = new Color(0xD9A878);
                p.ell(shirt, OUT, 9, 20, 14, 11);
                p.ell(fur, OUT, 3, 17, 6, 6); p.ell(fur, OUT, 23, 17, 6, 6);
                p.ell(fur, OUT, 4, 2, 8, 8); p.ell(fur, OUT, 20, 2, 8, 8);
                p.ell(inner, null, 6, 4, 4, 4); p.ell(inner, null, 22, 4, 4, 4);
                p.ell(fur, OUT, 5, 5, 22, 17);
                p.ell(muzzle, null, 11, 13, 10, 8);
                face(p, 5);
                p.rect(EYE, 15, 15, 2, 2);
                break;
            }
            default: { // 兔兔（白）
                Color fur = new Color(0xFBFBFB), shirt = new Color(0x9B6BE0), ear = new Color(0xFFB6C8);
                p.ell(shirt, OUT, 9, 22, 14, 9);
                p.ell(fur, OUT, 3, 19, 6, 6); p.ell(fur, OUT, 23, 19, 6, 6);
                p.ell(fur, OUT, 8, 0, 6, 14); p.ell(fur, OUT, 18, 0, 6, 14);
                p.ell(ear, null, 10, 3, 2, 9); p.ell(ear, null, 20, 3, 2, 9);
                p.ell(fur, OUT, 5, 9, 22, 15);
                face(p, 9);
                p.rect(ear, 15, 20, 2, 1);
            }
        }
        p.g.dispose();
        return p.im;
    }

    /** java CharacterArt：把預設角色輸出成 images/char0~3.png（256x256），可當替換用的範本 */
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        new File("images").mkdirs();
        for (int i = 0; i < COUNT; i++) {
            BufferedImage src = build(i);
            BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(src, 0, 0, 256, 256, null);
            g.dispose();
            ImageIO.write(out, "png", new File("images/char" + i + ".png"));
        }
        System.out.println("已輸出 images/char0.png ~ char" + (COUNT - 1) + ".png");
    }
}
