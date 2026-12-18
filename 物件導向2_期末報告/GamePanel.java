import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/**
 * 遊戲畫面：倒數/計時、高度排行、4 條跑道（高度尺 + 角色往上爬 + 障礙岩石）、每位玩家卡片、本輪提示。
 * 按錯會硬直，但畫面上不寫字：角色變半透明、頭上冒星星，提示框變灰並出現倒數條。
 */
public class GamePanel extends JPanel {
    private static final int LANES = GameState.LANES, GOAL = GameState.GOAL;
    private int OB_HITS = 3;                         // 擊碎一塊岩石要連按幾次（依難度，由 Server 通知）
    private static final int METERS_PER_STEP = 15;     // 每爬一格 = 15 公尺，頂端 = 225 公尺
    private static final int MISS_MS = 700;            // 按錯提示持續時間

    private int[] heights = new int[LANES];
    private String[] prompts = {"-", "-", "-", "-"};
    private int[] chars = {0, 1, 2, 3};
    private boolean[] human = new boolean[LANES];
    private int[] miss = new int[LANES];
    private int[] obstacles = new int[0];
    private int[] progress = new int[LANES];
    private int[] broken = new int[LANES];
    private boolean haveBaseline = false;

    private final double[] shown = new double[LANES];       // 畫面上的高度（平滑移動，退格時會滑下來）
    private final long[] missAt = new long[LANES];
    private final long[] freezeEnd = new long[LANES];
    private final long[] freezeTotal = new long[LANES];
    private final long[] hitAt = new long[LANES];
    private final long[] breakAt = new long[LANES];
    private final int[] breakStep = new int[LANES];

    private int myId = -1;
    private int countdown = 0;
    private long goUntil = 0, playStart = 0;
    private String message = "", modeTag = "";

    public GamePanel() {
        setPreferredSize(new Dimension(900, 700));
        new javax.swing.Timer(33, e -> {
            if (!isShowing()) return;
            for (int i = 0; i < LANES; i++) {
                double d = heights[i] - shown[i];
                shown[i] = Math.abs(d) < 0.02 ? heights[i] : shown[i] + d * 0.3;
            }
            repaint();
        }).start();
    }

    public void resetForRound() {
        heights = new int[LANES];
        prompts = new String[]{"-", "-", "-", "-"};
        miss = new int[LANES];
        progress = new int[LANES];
        broken = new int[LANES];
        obstacles = new int[0];
        haveBaseline = false;
        Arrays.fill(shown, 0);
        Arrays.fill(missAt, 0);
        Arrays.fill(freezeEnd, 0);
        Arrays.fill(hitAt, 0);
        Arrays.fill(breakAt, 0);
        countdown = 0;
        goUntil = 0;
        playStart = 0;
    }

    public void setMyId(int id) { myId = id; }
    public void setObHits(int n) { OB_HITS = n; }
    public void setModeTag(String t) { modeTag = t == null ? "" : t; }
    public void setMessage(String m) { message = m; }
    public void setCountdown(int n) { countdown = n; }
    public void showGo() {
        countdown = 0;
        goUntil = System.currentTimeMillis() + 900;
        playStart = System.currentTimeMillis();
    }

    public void setState(int[] h, String[] p, int[] ms, int[] ch, boolean[] hu, int[] obs, int[] prog, int[] brk, long[] fz) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < LANES; i++) {
            if (fz[i] > 0) {
                if (freezeEnd[i] <= now) freezeTotal[i] = fz[i];
                freezeEnd[i] = now + fz[i];
            } else freezeEnd[i] = 0;
        }
        if (haveBaseline) {
            for (int i = 0; i < LANES; i++) {
                if (ms[i] > miss[i]) missAt[i] = now;
                if (prog[i] > progress[i]) hitAt[i] = now;
                int nb = brk[i] & ~broken[i];
                if (nb != 0) { breakAt[i] = now; breakStep[i] = Integer.numberOfTrailingZeros(nb); hitAt[i] = now; }
            }
        } else {
            for (int i = 0; i < LANES; i++) shown[i] = h[i];
            haveBaseline = true;
        }
        heights = h; prompts = p; miss = ms; chars = ch; human = hu;
        obstacles = obs; progress = prog; broken = brk;
    }

    private static String pname(int i) { return "Player " + (i + 1); }
    private String tag(int i) { return i == myId ? "你" : human[i] ? "玩家" : "電腦"; }
    private static int meters(int steps) { return steps * METERS_PER_STEP; }

    private boolean isObstacle(int step) {
        for (int k : obstacles) if (k == step) return true;
        return false;
    }

    private boolean frozen(int lane, long now) { return now < freezeEnd[lane]; }

    private boolean nextBlocked(int lane) {
        int next = heights[lane] + 1;
        return isObstacle(next) && (broken[lane] & (1 << next)) == 0;
    }

    /** 按錯提示的強度 1.0 → 0.0（沒有按錯就是 0） */
    private double missPower(int lane, long now) {
        long dt = now - missAt[lane];
        if (missAt[lane] == 0 || dt >= MISS_MS) return 0;
        return 1.0 - dt / (double) MISS_MS;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Ui.antialias(g);
        int W = getWidth(), H = getHeight();
        long now = System.currentTimeMillis();
        Scenery.paint(g, W, H, false);

        int m = 18, topY = 14, topH = 124;

        // ---- 左上：倒數 / 遊戲時間 + 本局模式
        int tw = Math.min(300, W * 34 / 100);
        Ui.panel(g, m, topY, tw, topH, Ui.CREAM, Ui.PANEL_BORDER);
        String label, time;
        if (countdown > 0) { label = "倒數計時"; time = String.format("00:%02d", countdown); }
        else if (playStart > 0) {
            long s = (now - playStart) / 1000;
            label = "遊戲時間"; time = String.format("%02d:%02d", s / 60, s % 60);
        } else { label = "等待中"; time = "--:--"; }
        g.setFont(Ui.font(Font.BOLD, 18));
        g.setColor(Ui.BROWN_DARK);
        Ui.drawCentered(g, label, m + tw / 2, topY + 30);
        g.setFont(Ui.font(Font.BOLD, 48));
        Ui.outlinedCentered(g, time, m + tw / 2, topY + 86, new Color(0x3F8FE0), new Color(0x1D4E91), 2);
        if (!modeTag.isEmpty()) {
            g.setFont(Ui.font(Font.BOLD, 14));
            g.setColor(new Color(0x8A5A2B));
            Ui.drawCentered(g, modeTag, m + tw / 2, topY + 112);
        }

        // ---- 右上：目前高度排行
        int rw = Math.min(390, W * 45 / 100), rx = W - m - rw;
        Ui.panel(g, rx, topY, rw, topH, Ui.CREAM, Ui.PANEL_BORDER);
        g.setFont(Ui.font(Font.BOLD, 18));
        g.setColor(Ui.BROWN_DARK);
        Ui.drawCentered(g, "目前高度排行", rx + rw / 2, topY + 28);
        Integer[] order = {0, 1, 2, 3};
        final int[] hs = heights;
        Arrays.sort(order, (a, b) -> hs[b] - hs[a]);
        for (int k = 0; k < 4; k++) {
            int i = order[k], ry = topY + 40 + k * 20;
            g.setColor(Ui.lane(i));
            g.fillRect(rx + 22, ry, 16, 16);
            g.setFont(Ui.font(Font.BOLD, 12));
            g.setColor(Color.WHITE);
            Ui.drawCentered(g, String.valueOf(k + 1), rx + 30, ry + 13);
            g.setFont(Ui.font(Font.BOLD, 14));
            g.setColor(Ui.BROWN_DARK);
            g.drawString(pname(i) + (i == myId ? "（你）" : ""), rx + 50, ry + 14);
            g.setColor(Ui.lane(i));
            Ui.drawRight(g, meters(hs[i]) + " m", rx + rw - 22, ry + 14);
        }

        // ---- 4 條跑道
        int gap = 14, laneTop = topY + topH + 28, laneBottom = H - 172;
        int lw = (W - 2 * m - 3 * gap) / 4;
        for (int i = 0; i < LANES; i++) drawLane(g, i, m + i * (lw + gap), laneTop, lw, laneBottom - laneTop, now);

        // ---- 每位玩家卡片
        int cardY = laneBottom + 10, cardH = 84;
        for (int i = 0; i < LANES; i++) drawCard(g, i, m + i * (lw + gap), cardY, lw, cardH);

        // ---- 底部：本輪請輸入（按錯時整個面板會紅閃、晃動）
        int bw = Math.min(W - 40, 420), bx = (W - bw) / 2, by = H - 14 - 54;
        double mp = myId >= 0 ? missPower(myId, now) : 0;
        int shake = mp > 0 ? (int) (Math.sin((1 - mp) * MISS_MS * 0.06) * 6 * mp) : 0;
        boolean myFrozen = myId >= 0 && frozen(myId, now);
        Ui.panel(g, bx + shake, by, bw, 54, myFrozen ? new Color(0xDEDEDE) : Ui.CREAM,
            myFrozen ? new Color(0x8A8F96) : Ui.PANEL_BORDER);
        String mine = myId >= 0 ? prompts[myId] : "-";
        if (!mine.equals("-")) {
            String lead = "本輪請輸入：";
            Color leadColor = Ui.BROWN_DARK, keyColor = new Color(0x3F8FE0), keyOutline = new Color(0x1D4E91);
            if (myFrozen) {
                leadColor = new Color(0x8A8F96);
                keyColor = new Color(0xB4B9C0); keyOutline = new Color(0x7D838B);
                double ratio = Math.min(1.0, (freezeEnd[myId] - now) / (double) Math.max(1, freezeTotal[myId]));
                g.setColor(new Color(0x8A8F96));
                g.fillRect(bx + shake + 18, by + 46, (int) ((bw - 36) * ratio), 4);
            } else if (nextBlocked(myId)) {
                lead = "擊碎岩石 " + (progress[myId] + 1) + "/" + OB_HITS + "：";
                leadColor = new Color(0x4E5A66);
                keyColor = new Color(0xE9604F); keyOutline = new Color(0x8E2A1E);
            }
            g.setFont(Ui.font(Font.BOLD, 24));
            int lwid = g.getFontMetrics().stringWidth(lead);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 40));
            int kw = g.getFontMetrics().stringWidth(mine);
            int x0 = W / 2 + shake - (lwid + 14 + kw) / 2;
            g.setFont(Ui.font(Font.BOLD, 24));
            g.setColor(leadColor);
            g.drawString(lead, x0, by + 36);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 40));
            Ui.outlined(g, mine, x0 + lwid + 14, by + 40, keyColor, keyOutline, 2);
        } else {
            g.setFont(Ui.font(Font.BOLD, 20));
            g.setColor(Ui.BROWN_DARK);
            Ui.drawCentered(g, message, W / 2, by + 34);
        }

        // ---- 自己按錯時，畫面邊緣閃一下紅光（不會擋住畫面、也不會讓人不能操作）
        if (mp > 0) {
            int a = (int) (95 * mp);
            g.setColor(new Color(233, 96, 79, a));
            int t = 14;
            g.fillRect(0, 0, W, t); g.fillRect(0, H - t, W, t); g.fillRect(0, 0, t, H); g.fillRect(W - t, 0, t, H);
        }

        // ---- 倒數 / GO
        if (countdown > 0) {
            g.setColor(new Color(20, 30, 50, 80));
            g.fillRect(0, laneTop - 24, W, laneBottom - laneTop + 24);
            int cx = W / 2, cy = (laneTop + laneBottom) / 2;
            g.setFont(Ui.font(Font.BOLD, 30));
            Ui.outlinedCentered(g, "準備！照提示按對應的鍵", cx, cy - 100, Color.WHITE, new Color(0x3A2412), 2);
            g.setFont(Ui.font(Font.BOLD, 190));
            Ui.outlinedCentered(g, String.valueOf(countdown), cx, cy + 70, Ui.ACCENT, new Color(0x5B3A21), 5);
        } else if (now < goUntil) {
            g.setFont(Ui.font(Font.BOLD, 140));
            Ui.outlinedCentered(g, "GO!", W / 2, (laneTop + laneBottom) / 2 + 50, new Color(0xFF6B5B), Color.WHITE, 5);
        }
        g.dispose();
    }

    private void drawLane(Graphics2D g, int i, int lx, int lt, int lw, int lh, long now) {
        Color c = Ui.lane(i);
        boolean mine = i == myId;
        double mp = missPower(i, now);
        Ui.panelFlat(g, lx, lt, lw, lh, new Color(255, 255, 255, 70),
            mine ? c : Ui.mix(c, Color.WHITE, 0.35));
        if (mine) Ui.panelFlat(g, lx - 3, lt - 3, lw + 6, lh + 6, new Color(0, 0, 0, 0), new Color(c.getRed(), c.getGreen(), c.getBlue(), 90));
        if (mp > 0) {   // 按錯：整條跑道泛紅一下
            Ui.panelFlat(g, lx, lt, lw, lh, new Color(233, 96, 79, (int) (85 * mp)),
                new Color(233, 96, 79, (int) (255 * Math.min(1.0, mp * 1.6))));
        }

        // 玩家名稱標籤（壓在面板上緣）
        int pw = lw - 36, px = lx + 18;
        Color bd = Ui.mix(c, new Color(0x3A2412), 0.4);
        Ui.panelFlat(g, px, lt - 14, pw, 28, c, bd);
        g.setFont(Ui.font(Font.BOLD, 15));
        Ui.outlinedCentered(g, pname(i) + "（" + tag(i) + "）", lx + lw / 2, lt + 6, Color.WHITE, bd, 1);

        // 高度尺（木桿）
        int poleX = lx + (int) (lw * 0.58);
        int poleTop = lt + 36, poleBottom = lt + lh - 16;
        int span = poleBottom - poleTop - 60;                    // 中心點可移動的範圍
        g.setColor(new Color(0xC58B52));
        g.fillRect(poleX - 7, poleTop, 14, poleBottom - poleTop);
        g.setColor(new Color(0xDDA56C));
        g.fillRect(poleX - 7, poleTop, 4, poleBottom - poleTop);
        g.setColor(new Color(0xA06B3C));
        g.fillRect(poleX + 3, poleTop, 4, poleBottom - poleTop);
        for (int k = 0; k <= GOAL; k++) {
            int y = poleBottom - 30 - (int) (k / (double) GOAL * span);
            boolean major = k % 5 == 0;
            g.setColor(c);
            g.fillRect(poleX + 7, y - 1, major ? 14 : 8, 3);
            if (major) {
                g.setFont(Ui.font(Font.BOLD, 12));
                g.setColor(Ui.BROWN_DARK);
                Ui.drawRight(g, meters(k) + " m", poleX - 14, y + 4);
            }
        }
        // 終點旗
        g.setColor(new Color(0x5B3A21));
        g.fillRect(poleX - 1, poleTop - 22, 3, 22);
        g.setColor(c);
        g.fillRect(poleX + 2, poleTop - 22, 14, 4); g.fillRect(poleX + 2, poleTop - 18, 11, 4); g.fillRect(poleX + 2, poleTop - 14, 8, 4);
        // 底座草丘
        g.setColor(new Color(0x7CCB62));
        g.fillOval(poleX - 30, poleBottom - 6, 60, 16);

        // 障礙岩石（掛在該格正上方；已擊碎的不再畫）
        int lowest = -1;
        for (int k : obstacles) if ((broken[i] & (1 << k)) == 0 && (lowest < 0 || k < lowest)) lowest = k;
        for (int k : obstacles) {
            if ((broken[i] & (1 << k)) != 0) continue;
            int ry = poleBottom - 30 - (int) (k / (double) GOAL * span) - 22;
            long hd = now - hitAt[i];
            int sx = (hitAt[i] > 0 && hd < 260) ? (int) (Math.sin(hd * 0.09) * 4 * (1 - hd / 260.0)) : 0;
            drawRock(g, poleX + sx, ry, k == lowest ? progress[i] : 0);
        }
        // 岩石被擊碎時的碎片
        if (breakAt[i] > 0 && now - breakAt[i] < 520) {
            double t = (now - breakAt[i]) / 520.0;
            int ry = poleBottom - 30 - (int) (breakStep[i] / (double) GOAL * span) - 22;
            for (int j = 0; j < 8; j++) {
                double ang = j * Math.PI / 4 + 0.3;
                int dx = (int) (Math.cos(ang) * t * 46), dy = (int) (Math.sin(ang) * t * 40 + t * t * 34);
                int s = Math.max(2, (int) (8 * (1 - t)));
                g.setColor(j % 2 == 0 ? new Color(0x8E99A4) : new Color(0xB9C3CD));
                g.fillRect(poleX + dx - s / 2, ry + dy - s / 2, s, s);
            }
        }

        // 角色（高度是平滑移動的；按錯時左右晃動）
        int cs = 60;
        int cy = poleBottom - 30 - (int) (Math.min(GOAL, shown[i]) / GOAL * span);
        int dx = mp > 0 ? (int) (Math.sin((1 - mp) * MISS_MS * 0.06) * 7 * mp) : 0;
        boolean fr = frozen(i, now);
        Composite old = g.getComposite();
        if (fr) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        CharacterArt.draw(g, chars[i], poleX - cs / 2 + dx, cy - cs / 2, cs);
        g.setComposite(old);

        // 硬直：不寫字，只在頭上轉三顆星星
        if (fr) {
            for (int j = 0; j < 3; j++) {
                double ang = now * 0.007 + j * 2.094;
                int sx = (int) (poleX + dx + Math.cos(ang) * 20);
                int sy = (int) (cy - cs / 2 + 2 + Math.sin(ang) * 6);
                Ui.sparkle(g, sx, sy, 6, new Color(0xFFD23F));
            }
        }
    }

    /** 像素風岩石；prog = 已經打了幾下（裂痕越多越快碎），上方的小方塊是剩餘次數 */
    private void drawRock(Graphics2D g, int cx, int cy, int prog) {
        int p = 4;
        int[][] rows = {{3, 6}, {1, 10}, {0, 12}, {0, 12}, {0, 12}, {1, 10}};
        int w = 12 * p, h = rows.length * p, x0 = cx - w / 2, y0 = cy - h / 2;
        Color line = new Color(0x3F474F);
        g.setColor(line);
        for (int r = 0; r < rows.length; r++)
            g.fillRect(x0 + rows[r][0] * p - 2, y0 + r * p - 2, rows[r][1] * p + 4, p + 4);
        for (int r = 0; r < rows.length; r++) {
            g.setColor(r <= 1 ? new Color(0xB9C3CD) : r >= 4 ? new Color(0x6F7B87) : new Color(0x8E99A4));
            g.fillRect(x0 + rows[r][0] * p, y0 + r * p, rows[r][1] * p, p);
        }
        g.setColor(new Color(0xDCE4EA));
        g.fillRect(x0 + 5 * p, y0 + p, p, p);
        g.setColor(line);
        if (prog >= 1) { g.fillRect(cx - 2, y0 + p, 3, p); g.fillRect(cx, y0 + 2 * p, 3, p); g.fillRect(cx - 3, y0 + 3 * p, 3, p); }
        if (prog >= 2) {
            g.fillRect(cx + 10, y0 + 2 * p, 3, p); g.fillRect(cx + 13, y0 + 3 * p, 3, p); g.fillRect(cx + 10, y0 + 4 * p, 3, p);
            g.fillRect(cx - 14, y0 + 3 * p, 3, p); g.fillRect(cx - 17, y0 + 4 * p, 3, p);
        }
        int remaining = OB_HITS - prog;
        for (int j = 0; j < OB_HITS; j++) {
            g.setColor(j < remaining ? new Color(0xE9604F) : new Color(0xC9CED3));
            g.fillRect(cx - OB_HITS * 4 + j * 8 + 1, y0 - 9, 6, 6);
        }
    }

    private void drawCard(Graphics2D g, int i, int x, int y, int w, int h) {
        Color c = Ui.lane(i);
        Ui.panel(g, x, y, w, h, Ui.mix(c, Ui.CREAM, 0.86), Ui.mix(c, Color.WHITE, i == myId ? 0.0 : 0.3));
        boolean narrow = w < 205;                               // 視窗較小時，字和頭像縮小一點
        int split = x + (int) (w * (narrow ? 0.64 : 0.62));
        int av = narrow ? 40 : 46, tx = x + (narrow ? 52 : 60);

        CharacterArt.drawAvatar(g, chars[i], x + 7, y + 20, av);
        g.setFont(Ui.font(Font.BOLD, narrow ? 14 : 16));
        g.setColor(c);
        g.drawString(pname(i), tx, y + 28);
        g.setFont(Ui.font(Font.BOLD, narrow ? 11 : 12));
        g.setColor(Ui.BROWN_DARK);
        g.drawString("目前高度", tx, y + 46);
        g.setFont(Ui.font(Font.BOLD, narrow ? 16 : 20));
        g.setColor(c);
        g.drawString(meters(heights[i]) + " m", tx, y + 70);

        g.setColor(Ui.mix(c, Color.WHITE, 0.5));
        g.fillRect(split, y + 14, 2, h - 28);
        g.setFont(Ui.font(Font.BOLD, narrow ? 11 : 12));
        g.setColor(Ui.BROWN_DARK);
        Ui.drawCentered(g, nextBlocked(i) ? "擊碎岩石" : "目前要按", (split + x + w) / 2, y + 30);
        String p = prompts[i].equals("-") ? "?" : prompts[i];
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, narrow ? 34 : 40));
        g.setColor(frozen(i, System.currentTimeMillis()) ? new Color(0xA9AEB5) : nextBlocked(i) ? new Color(0xE9604F) : c);
        Ui.drawCentered(g, p,(split + x + w) / 2, y + 68);
    }
}
