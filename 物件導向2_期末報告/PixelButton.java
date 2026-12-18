import javax.swing.*;
import java.awt.*;

/** 像素風立體按鈕。active=false 時畫成淺色（用在「未被選中」的選項） */
public class PixelButton extends JButton {
    public enum Icon { NONE, FLAG, TROPHY }

    private final Color base;
    private final Icon icon;
    private boolean active = true;

    public PixelButton(String text, Color base, Icon icon) {
        super(text);
        this.base = base;
        this.icon = icon;
        setFont(Ui.font(Font.BOLD, 21));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(190, 52));
    }

    public void setActive(boolean a) { active = a; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Ui.antialias(g);
        int w = getWidth(), h = getHeight(), u = Ui.U;
        int depth = u * 2;
        boolean pressed = getModel().isPressed() && isEnabled();
        int off = pressed ? u : 0;
        int faceH = h - depth;

        Color dark = new Color(0x3A2412);
        Color fill = !isEnabled() ? new Color(0xCFC8B8) : active ? base : Ui.mix(base, Color.WHITE, 0.62);
        if (isEnabled() && getModel().isRollover()) fill = Ui.mix(fill, Color.WHITE, 0.16);
        Color border = !isEnabled() ? new Color(0x9E9684) : Ui.mix(base, dark, 0.5);

        g.setColor(Ui.mix(border, dark, 0.2));
        g.fill(Ui.notch(0, depth, w, faceH));                       // 底部厚度
        Ui.panelFlat(g, 0, off, w, faceH, fill, border);            // 按鈕面
        g.setColor(new Color(255, 255, 255, 95));
        g.fillRect(2 * u, off + u, w - 4 * u, u);                   // 上緣高光

        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(getText());
        int iconW = icon == Icon.NONE ? 0 : 24;
        int x0 = (w - (tw + iconW)) / 2;
        int base0 = off + (faceH - fm.getHeight()) / 2 + fm.getAscent();
        if (icon != Icon.NONE) {
            drawIcon(g, x0, off + (faceH - 20) / 2);
            x0 += iconW;
        }
        if (active || !isEnabled()) Ui.outlined(g, getText(), x0, base0, Color.WHITE, border, 1);
        else { g.setColor(Ui.BROWN_DARK); g.drawString(getText(), x0, base0); }
        g.dispose();
    }

    private void drawIcon(Graphics2D g, int x, int y) {
        Color ink = active ? Color.WHITE : Ui.BROWN_DARK;
        if (icon == Icon.FLAG) {
            g.setColor(new Color(0x5B3A21)); g.fillRect(x + 3, y + 2, 3, 17);
            g.setColor(active ? new Color(0xFF6B5B) : new Color(0xE9604F));
            g.fillRect(x + 6, y + 2, 11, 3); g.fillRect(x + 6, y + 5, 9, 3); g.fillRect(x + 6, y + 8, 7, 3);
        } else if (icon == Icon.TROPHY) {
            Color gold = new Color(0xFFC93C), gd = new Color(0xC98A12);
            g.setColor(gd); g.fillRect(x, y + 3, 4, 7); g.fillRect(x + 16, y + 3, 4, 7);
            g.setColor(gold); g.fillRect(x + 3, y + 1, 14, 10); g.fillRect(x + 6, y + 11, 8, 3);
            g.setColor(gd); g.fillRect(x + 8, y + 14, 4, 3); g.fillRect(x + 4, y + 17, 12, 3);
            g.setColor(ink); g.fillRect(x + 5, y + 3, 2, 5);
        }
    }
}
