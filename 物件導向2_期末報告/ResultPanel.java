import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** 結果畫面：贏了「恭喜獲勝」（舉旗 + 彩帶），輸了「挑戰失敗」（疊羅漢）；可選「再玩一局」、「換模式」或「結束遊戲」 */
public class ResultPanel extends JPanel {
    public interface Listener { void onAgain(); void onMenu(); void onQuit(); }

    private static final int METERS_PER_STEP = 15;
    private boolean win;
    private int me = -1;
    private int[] heights = new int[4], chars = {0, 1, 2, 3};
    private boolean[] human = new boolean[4];
    private Integer[] order = {0, 1, 2, 3};

    private final PixelButton againBtn = new PixelButton("再玩一局", new Color(0x4DB6A0), PixelButton.Icon.NONE);
    private final PixelButton menuBtn = new PixelButton("換模式", new Color(0x4AA8F0), PixelButton.Icon.NONE);
    private final PixelButton quitBtn = new PixelButton("結束遊戲", Ui.ACCENT, PixelButton.Icon.NONE);
    private final List<double[]> bits = new ArrayList<>();      // x, y, vy, phase, size, colorIdx
    private final Random rnd = new Random();
    private static final Color[] CONF = {
        new Color(0xFF6B5B), new Color(0x4AA8F0), new Color(0x5DB95C),
        new Color(0xFFD23F), new Color(0x9B6BE0), new Color(0xFF9F43)};

    public ResultPanel(Listener l) {
        setLayout(null);
        add(againBtn); add(menuBtn); add(quitBtn);
        menuBtn.addActionListener(e -> l.onMenu());
        againBtn.addActionListener(e -> l.onAgain());
        quitBtn.addActionListener(e -> l.onQuit());
        new javax.swing.Timer(33, e -> {
            if (!isShowing()) return;
            if (win) step();
            repaint();
        }).start();
    }

    /** 本局結束：winnerLane 是第一個到頂的跑道，me 是自己的跑道 */
    public void showResult(boolean win, int me, int winnerLane, int[] heights, int[] chars, boolean[] human) {
        this.win = win;
        this.me = me;
        this.heights = heights.clone();
        this.chars = chars.clone();
        this.human = human.clone();
        Integer[] o = {0, 1, 2, 3};
        final int[] h = this.heights;
        Arrays.sort(o, (a, b) -> {
            if (a.equals(b)) return 0;
            if (a == winnerLane) return -1;
            if (b == winnerLane) return 1;
            return h[b] - h[a];
        });
        this.order = o;
        bits.clear();
        if (win) {
            int w = Math.max(getWidth(), 900), hh = Math.max(getHeight(), 700);
            for (int i = 0; i < 90; i++)
                bits.add(new double[]{rnd.nextDouble() * w, -rnd.nextDouble() * hh, 2 + rnd.nextDouble() * 3,
                    rnd.nextDouble() * 6.28, 6 + rnd.nextInt(3) * 3, rnd.nextInt(CONF.length)});
        }
        repaint();
    }

    private void step() {
        int w = Math.max(getWidth(), 1), h = Math.max(getHeight(), 1);
        for (double[] b : bits) {
            b[1] += b[2];
            b[3] += 0.1;
            b[0] += Math.sin(b[3]) * 1.2;
            if (b[1] > h + 10) { b[1] = -10; b[0] = rnd.nextDouble() * w; }
        }
    }

    // ---------------- 版面 ----------------
    private Rectangle dialog() {
        int W = getWidth(), H = getHeight();
        int dw = Math.min(W - 60, 800), dh = Math.min(H - 50, 540);
        return new Rectangle((W - dw) / 2, (H - dh) / 2, dw, dh);
    }

    @Override public void doLayout() {
        Rectangle d = dialog();
        againBtn.setBounds(d.x + d.width / 2 - 291, d.y + d.height - 74, 184, 52);
        menuBtn.setBounds(d.x + d.width / 2 - 92, d.y + d.height - 74, 184, 52);
        quitBtn.setBounds(d.x + d.width / 2 + 107, d.y + d.height - 74, 184, 52);
    }

    private static int meters(int steps) { return steps * METERS_PER_STEP; }

    private String pname(int lane) {
        return "Player " + (lane + 1) + (lane == me ? "（你）" : human[lane] ? "" : "（電腦）");
    }

    // ---------------- 繪製 ----------------
    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Ui.antialias(g);
        int W = getWidth(), H = getHeight();
        Scenery.paint(g, W, H);
        Rectangle d = dialog();
        Color frame = win ? new Color(0x7CC28E) : new Color(0xC79A72);
        Ui.panel(g, d.x, d.y, d.width, d.height, Ui.CREAM, frame);
        Ui.panelFlat(g, d.x + 9, d.y + 9, d.width - 18, d.height - 18, new Color(0, 0, 0, 0), Ui.mix(frame, Color.WHITE, 0.55));

        int cx = d.x + d.width / 2;
        // 標題
        if (win) {
            g.setFont(Ui.font(Font.BOLD, 62));
            Ui.outlinedCentered(g, "恭喜獲勝！", cx, d.y + 84, new Color(0x6CC49C), new Color(0xB0892A), 3);
            Ui.sparkle(g, cx - 220, d.y + 52, 12, new Color(0xFFD23F));
            Ui.sparkle(g, cx + 222, d.y + 56, 12, new Color(0xFFD23F));
            Ui.sparkle(g, cx - 250, d.y + 92, 8, new Color(0xC7B6F5));
            Ui.sparkle(g, cx + 252, d.y + 96, 8, new Color(0xF5B6C7));
        } else {
            g.setFont(Ui.font(Font.BOLD, 62));
            int tw = g.getFontMetrics().stringWidth("挑戰失敗");
            int ix = cx - (tw + 76) / 2;
            Ui.panelFlat(g, ix, d.y + 34, 56, 56, Ui.CREAM, new Color(0xF2726A));
            g.setColor(new Color(0xF2726A));
            g.setStroke(new BasicStroke(9, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g.drawLine(ix + 15, d.y + 49, ix + 41, d.y + 75);
            g.drawLine(ix + 41, d.y + 49, ix + 15, d.y + 75);
            g.setStroke(new BasicStroke(1));
            g.setFont(Ui.font(Font.BOLD, 62));
            Ui.outlined(g, "挑戰失敗", ix + 76, d.y + 84, new Color(0xFF7468), new Color(0xA8453B), 3);
        }
        g.setFont(Ui.font(Font.BOLD, 22));
        g.setColor(Ui.BROWN_DARK);
        String sub = win ? "你成功爬到最高點！你就是打字爬塔王！"
            : "冠軍是 " + pname(order[0]) + "，再接再厲！下次一定可以更高！";
        Ui.drawCentered(g, sub, cx, d.y + 122);
        g.setColor(new Color(199, 154, 114, 130));
        g.fillRect(d.x + 30, d.y + 134, d.width - 60, 2);

        int areaTop = d.y + 148, areaBottom = d.y + d.height - 90;
        int leftW = (int) (d.width * 0.34);
        if (win) drawWinner(g, d.x + 30, areaTop, leftW, areaBottom - areaTop);
        else drawTower(g, d.x + 30, areaTop, leftW, areaBottom - areaTop);
        drawRanking(g, d.x + 30 + leftW + 20, areaTop + 10, d.x + d.width - 30, areaBottom);

        if (win) {
            for (double[] b : bits) {
                g.setColor(CONF[(int) b[5]]);
                int s = (int) b[4];
                g.fillRect((int) b[0], (int) b[1], s, s);
            }
        }
        g.dispose();
    }

    /** 左側（贏）：站在柱子頂端舉旗的冠軍 */
    private void drawWinner(Graphics2D g, int x, int y, int w, int h) {
        int cx = x + w / 2;
        int platY = y + 120, bottom = y + h;
        g.setColor(new Color(0xC58B52));
        g.fillRect(cx - 22, platY, 44, bottom - platY);
        g.setColor(new Color(0xDDA56C)); g.fillRect(cx - 22, platY, 8, bottom - platY);
        g.setColor(new Color(0xA06B3C)); g.fillRect(cx + 14, platY, 8, bottom - platY);
        for (int k = 0, py = platY + 44; py < bottom - 12; k++, py += 44) {
            g.setColor(new Color(0xE88A3C));
            if (k % 2 == 0) g.fillRect(cx + 22, py, 26, 10); else g.fillRect(cx - 48, py, 26, 10);
        }
        g.setColor(new Color(0x7CCB62));
        g.fillRect(cx - 62, platY - 2, 124, 14);
        g.setColor(new Color(0x8B5E3C));
        g.fillRect(cx - 62, platY + 12, 124, 8);
        int champ = order[0];
        CharacterArt.draw(g, chars[champ], cx - 62, platY - 118, 124);
        // 旗子（紅底 + 白色肉球）
        int fx = cx + 46;
        g.setColor(new Color(0x5B3A21));
        g.fillRect(fx, platY - 98, 5, 98);
        g.setColor(new Color(0xF2726A));
        g.fillRect(fx + 5, platY - 98, 54, 34);
        g.setColor(Color.WHITE);
        g.fillRect(fx + 25, platY - 86, 12, 10);
        g.fillRect(fx + 21, platY - 92, 4, 4); g.fillRect(fx + 28, platY - 94, 4, 4);
        g.fillRect(fx + 35, platY - 92, 4, 4); g.fillRect(fx + 41, platY - 88, 4, 4);
        Ui.sparkle(g, cx - 70, platY - 90, 9, new Color(0xFFD23F));
        Ui.sparkle(g, cx - 50, platY - 130, 7, new Color(0xC7B6F5));
    }

    /** 左側（輸）：四位玩家疊羅漢 */
    private void drawTower(Graphics2D g, int x, int y, int w, int h) {
        int cs = 78, stepY = (h - cs - 10) / 3;
        int px = x + w / 2 + 26;                       // 柱子在右邊，角色疊在左邊靠著它
        int cx = px - 36;
        g.setColor(new Color(0xC58B52));
        g.fillRect(px - 14, y, 28, h);
        g.setColor(new Color(0xDDA56C)); g.fillRect(px - 14, y, 6, h);
        g.setColor(new Color(0xA06B3C)); g.fillRect(px + 8, y, 6, h);
        Color[] peg = {new Color(0xFFB07A), new Color(0x7FD0E0), new Color(0xA5D86E), new Color(0xB79AE8)};
        for (int k = 3; k >= 0; k--) {
            int lane = order[k];
            int cy = y + 4 + k * stepY;
            g.setColor(peg[k]);
            g.fillRect(px + 14, cy + 30, 26, 10);
            CharacterArt.draw(g, chars[lane], cx - cs / 2, cy, cs);
        }
        g.setColor(new Color(0x7CCB62));
        g.fillRect(px - 76, y + h - 4, 120, 6);
    }

    private void drawRanking(Graphics2D g, int x0, int y0, int x1, int y1) {
        int w = x1 - x0, h = y1 - y0;
        Color mint = new Color(0x7CC5A6);
        Ui.panelFlat(g, x0, y0, w, h, new Color(255, 253, 244), mint);
        // 標題標籤
        g.setFont(Ui.font(Font.BOLD, 16));
        Ui.panelFlat(g, x0 + w / 2 - 54, y0 - 13, 108, 28, mint, Ui.mix(mint, new Color(0x2B4A3C), 0.4));
        Ui.outlinedCentered(g, "本局結果", x0 + w / 2, y0 + 7, Color.WHITE, Ui.mix(mint, new Color(0x2B4A3C), 0.5), 1);

        int rowH = (h - 26) / 4;
        for (int k = 0; k < 4; k++) {
            int lane = order[k], ry = y0 + 20 + k * rowH;
            Color c = Ui.lane(lane);
            if (lane == me) {
                g.setColor(new Color(0xFFE9C9));
                g.fillRect(x0 + 10, ry + 3, w - 20, rowH - 6);
                g.setColor(new Color(0xF5B87A));
                g.drawRect(x0 + 10, ry + 3, w - 21, rowH - 7);
            }
            int cyr = ry + rowH / 2;
            g.setColor(c);
            g.fillRect(x0 + 22, cyr - 13, 26, 26);
            g.setFont(Ui.font(Font.BOLD, 17));
            g.setColor(Color.WHITE);
            Ui.drawCentered(g, String.valueOf(k + 1), x0 + 35, cyr + 6);
            CharacterArt.drawAvatar(g, chars[lane], x0 + 58, cyr - 20, 40);
            g.setFont(Ui.font(Font.BOLD, 18));
            g.setColor(Ui.BROWN_DARK);
            g.drawString(pname(lane), x0 + 108, cyr + 6);
            g.setFont(Ui.font(Font.BOLD, 20));
            g.setColor(c);
            Ui.drawRight(g, meters(heights[lane]) + " m", x0 + w - 22, cyr + 7);
            if (k < 3) {
                g.setColor(new Color(199, 154, 114, 110));
                for (int dx = x0 + 16; dx < x0 + w - 16; dx += 8) g.fillRect(dx, ry + rowH - 1, 4, 2);
            }
        }
    }
}
