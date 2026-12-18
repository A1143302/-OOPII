import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

/** 登入畫面：選角色（圖片）、選題目字符（數字/字母/混合）、選普通/障礙賽、按「進入遊戲」 */
public class LoginPanel extends JPanel {
    public interface Listener { void onStart(String host, int charIdx, Difficulty diff, CharMode mode); }

    private static final Color[] CARD = {Ui.LANE[0], Ui.LANE[1], Ui.LANE[2], Ui.LANE[3]};
    private static final Color CHIP = new Color(0x8F64DA);

    private int selected = 0, hover = -1;
    private Difficulty diff = Difficulty.NORMAL;
    private CharMode mode = CharMode.DIGIT;
    private String statusText = "";

    private final PixelButton[] modeBtns = new PixelButton[CharMode.values().length];
    private final PixelButton normalBtn = new PixelButton("普通模式", Ui.BLUE, PixelButton.Icon.FLAG);
    private final PixelButton hardBtn = new PixelButton("障礙賽", Ui.ACCENT, PixelButton.Icon.TROPHY);
    private final PixelButton startBtn = new PixelButton("進入遊戲", new Color(0x3C9AD8), PixelButton.Icon.NONE);

    /** defaultHost：要連的伺服器位址（由 java GameClient <IP> 指定，沒指定就是 localhost） */
    public LoginPanel(String defaultHost, Listener listener) {
        setLayout(null);
        for (int i = 0; i < modeBtns.length; i++) {
            final CharMode m = CharMode.values()[i];
            modeBtns[i] = new PixelButton(m.label + "題", CHIP, PixelButton.Icon.NONE);
            modeBtns[i].addActionListener(e -> applyMode(m));
            add(modeBtns[i]);
        }
        add(normalBtn); add(hardBtn); add(startBtn);

        normalBtn.addActionListener(e -> applyDifficulty(Difficulty.NORMAL));
        hardBtn.addActionListener(e -> applyDifficulty(Difficulty.HARD));
        startBtn.addActionListener(e -> {
            setBusy(true);
            setStatus("");
            listener.onStart(defaultHost == null || defaultHost.trim().isEmpty() ? "localhost" : defaultHost.trim(),
                selected, diff, mode);
        });
        applyMode(CharMode.DIGIT);
        applyDifficulty(Difficulty.NORMAL);

        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = cardAt(e.getPoint());
                if (i >= 0) { selected = i; repaint(); }
            }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int i = cardAt(e.getPoint());
                if (i != hover) {
                    hover = i;
                    setCursor(Cursor.getPredefinedCursor(i >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }
        });
    }

    public void setStatus(String s) { statusText = s == null ? "" : s; repaint(); }

    public void setBusy(boolean busy) {
        startBtn.setEnabled(!busy);
        startBtn.setText(busy ? "連線中…" : "進入遊戲");
    }

    private void applyMode(CharMode m) {
        mode = m;
        for (int i = 0; i < modeBtns.length; i++) modeBtns[i].setActive(CharMode.values()[i] == m);
        repaint();
    }

    private void applyDifficulty(Difficulty d) {
        diff = d;
        normalBtn.setActive(d == Difficulty.NORMAL);
        hardBtn.setActive(d == Difficulty.HARD);
        repaint();
    }

    // ---------------- 版面計算 ----------------
    private int oy() { return Math.max(0, (getHeight() - 660) / 2); }

    private Rectangle cardRect(int i) {
        int gap = 16, cw = Math.min(176, (getWidth() - 80 - 3 * gap) / 4);
        int total = 4 * cw + 3 * gap, x0 = (getWidth() - total) / 2;
        return new Rectangle(x0 + i * (cw + gap), oy() + 186, cw, 196);
    }

    private int cardAt(Point p) {
        for (int i = 0; i < CharacterArt.COUNT; i++) if (cardRect(i).contains(p)) return i;
        return -1;
    }

    @Override public void doLayout() {
        int W = getWidth(), oy = oy();
        int cw = 128, cg = 12, total = modeBtns.length * cw + (modeBtns.length - 1) * cg;
        for (int i = 0; i < modeBtns.length; i++)
            modeBtns[i].setBounds((W - total) / 2 + i * (cw + cg), oy + 398, cw, 46);
        normalBtn.setBounds(W / 2 - 200, oy + 458, 190, 50);
        hardBtn.setBounds(W / 2 + 10, oy + 458, 190, 50);
        startBtn.setBounds(W / 2 - 160, oy + 534, 320, 60);
    }

    // ---------------- 繪製 ----------------
    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Ui.antialias(g);
        int W = getWidth(), oy = oy();
        Scenery.paint(g, W, getHeight());

        // 標題橫幅
        int bw = Math.min(W - 80, 620), bh = 134, bx = (W - bw) / 2, by = oy + 22;
        Ui.panel(g, bx, by, bw, bh, Ui.CREAM, Ui.PANEL_BORDER);
        Ui.heart(g, bx + 24, by + 22, 4, new Color(0xFFB3C7));
        Ui.heart(g, bx + bw - 24 - 28, by + 22, 4, new Color(0xFFB3C7));
        String title = "愛爬才會贏";
        Color[] tc = {new Color(0x35C0E8), new Color(0x3AA0E6), new Color(0x4CBF6B), new Color(0x6CCB5A), new Color(0xF28B3A)};
        g.setFont(Ui.font(Font.BOLD, 66));
        FontMetrics fm = g.getFontMetrics();
        int gap = 8, total = -gap;
        for (int i = 0; i < title.length(); i++) total += fm.stringWidth(title.substring(i, i + 1)) + gap;
        int tx = (W - total) / 2, ty = by + 78;
        for (int i = 0; i < title.length(); i++) {
            String c = title.substring(i, i + 1);
            Ui.outlined(g, c, tx, ty, tc[i], Ui.mix(tc[i], new Color(0x1F2F4A), 0.55), 3);
            tx += fm.stringWidth(c) + gap;
        }
        // 副標題
        g.setFont(Ui.font(Font.BOLD, 17));
        String sub = "四人連線打字競速遊戲";
        int sw = g.getFontMetrics().stringWidth(sub) + 70;
        Ui.panelFlat(g, W / 2 - sw / 2, by + bh - 44, sw, 30, Ui.CREAM2, Ui.PANEL_BORDER);
        g.setColor(Ui.BROWN_DARK);
        Ui.drawCentered(g, sub, W / 2, by + bh - 23);
        g.setColor(Ui.GREEN);
        g.fillRect(W / 2 - sw / 2 + 14, by + bh - 33, 8, 8);
        g.fillRect(W / 2 + sw / 2 - 22, by + bh - 33, 8, 8);

        // 角色卡片
        for (int i = 0; i < CharacterArt.COUNT; i++) drawCard(g, i);

        // 進入遊戲旁的星星
        Ui.sparkle(g, W / 2 - 186, oy + 564, 11, new Color(0xFFE066));
        Ui.sparkle(g, W / 2 + 186, oy + 564, 11, new Color(0xFFE066));

        // 連線狀態（連不上時才會出現）
        if (!statusText.isEmpty()) {
            g.setFont(Ui.font(Font.BOLD, 15));
            int w = g.getFontMetrics().stringWidth(statusText) + 36;
            Ui.panelFlat(g, W / 2 - w / 2, oy + 612, w, 30, Ui.CREAM, Ui.RED);
            g.setColor(Ui.RED);
            Ui.drawCentered(g, statusText, W / 2, oy + 633);
        }
        g.dispose();
    }

    private void drawCard(Graphics2D g, int i) {
        Rectangle r = cardRect(i);
        boolean sel = selected == i, hov = hover == i;
        Color c = CARD[i];
        Color fill = Ui.mix(c, Color.WHITE, hov ? 0.82 : 0.88);
        Color border = sel ? Ui.ACCENT : Ui.mix(c, Color.WHITE, 0.35);
        if (sel) {   // 選中時外面多一圈橘色光暈
            Ui.panelFlat(g, r.x - 5, r.y - 5, r.width + 10, r.height + 10, new Color(0, 0, 0, 0), new Color(242, 139, 58, 120));
        }
        Ui.panel(g, r.x, r.y, r.width, r.height, fill, border);

        // 上方名稱標籤
        int pw = r.width - 36, px = r.x + 18, py = r.y + 12;
        Ui.panelFlat(g, px, py, pw, 28, c, Ui.mix(c, new Color(0x3A2412), 0.4));
        g.setFont(Ui.font(Font.BOLD, 17));
        Ui.outlinedCentered(g, CharacterArt.NAMES[i], r.x + r.width / 2, py + 20, Color.WHITE, Ui.mix(c, new Color(0x3A2412), 0.4), 1);

        // 腳下陰影 + 角色
        g.setColor(new Color(0, 0, 0, 40));
        g.fillOval(r.x + r.width / 2 - 36, r.y + 150, 72, 14);
        CharacterArt.draw(g, i, r.x + (r.width - 112) / 2, r.y + 46, 112);

        if (sel) {
            g.setFont(Ui.font(Font.BOLD, 14));
            Ui.panelFlat(g, r.x + r.width / 2 - 36, r.y + r.height - 32, 72, 22, Ui.ACCENT, new Color(0x9A4A12));
            Ui.outlinedCentered(g, "已選擇", r.x + r.width / 2, r.y + r.height - 16, Color.WHITE, new Color(0x9A4A12), 1);
        }
    }
}
