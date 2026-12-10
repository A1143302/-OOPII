// HW6_2, 骰子遊戲客戶端（Swing 視窗 + Socket + 下注籌碼 + 排行榜）
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import javax.swing.*;

public class HW6_2 extends JFrame {
    private static final int DEFAULT_PORT = 5000;
    private DicePanel[] dice = new DicePanel[4];  // 0,1 玩家; 2,3 莊家
    private JLabel lblMsg = new JLabel("按「擲骰子」開始", JLabel.CENTER);
    private JLabel lblScore = new JLabel("勝0 敗0 和0", JLabel.CENTER);
    private JLabel lblChips = new JLabel("籌碼：100", JLabel.CENTER);
    private JLabel lblRank = new JLabel("排行榜：尚未查詢", JLabel.CENTER);
    private JSpinner spnBet;
    private JButton btnRoll = new JButton("擲骰子");
    private JButton btnRank = new JButton("排行榜");
    private int win, lose, tie;
    private int chips = 100;
    private String playerName;
    private BufferedReader in;
    private PrintWriter out;

    public HW6_2(String host, int port, String name) throws IOException {
        super("網路骰子對戰");
        this.playerName = (name == null || name.isBlank()) ? "玩家" : name.trim();

        Socket s = new Socket(host, port);
        in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true);
        out.println("NAME " + this.playerName);

        JPanel board = new JPanel(new GridLayout(2, 3, 12, 12));
        board.setBorder(BorderFactory.createEmptyBorder(15, 15, 10, 15));
        Color blue = new Color(30, 110, 200);
        Color red = new Color(210, 60, 50);
        board.add(new JLabel("玩家（" + this.playerName + "）", JLabel.CENTER));
        board.add(dice[0] = new DicePanel(blue));
        board.add(dice[1] = new DicePanel(blue));
        board.add(new JLabel("莊家", JLabel.CENTER));
        board.add(dice[2] = new DicePanel(red));
        board.add(dice[3] = new DicePanel(red));

        spnBet = new JSpinner(new SpinnerNumberModel(10, 1, 100, 10));
        JPanel betPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        betPanel.add(new JLabel("下注籌碼："));
        betPanel.add(spnBet);
        betPanel.add(lblChips);

        lblMsg.setFont(new Font(Font.DIALOG, Font.BOLD, 20));
        JPanel bottom = new JPanel(new GridLayout(5, 1, 5, 5));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 15, 15, 15));
        bottom.add(lblMsg);
        bottom.add(lblScore);
        bottom.add(betPanel);

        JPanel btnPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        btnPanel.add(btnRoll);
        btnPanel.add(btnRank);
        bottom.add(btnPanel);
        bottom.add(lblRank);

        add(board, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        btnRoll.addActionListener(e -> roll());
        btnRank.addActionListener(e -> fetchRank());

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                out.println("BYE");
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private void updateSpinnerRange() {
        if (chips <= 0) {
            spnBet.setModel(new SpinnerNumberModel(0, 0, 0, 1));
            spnBet.setEnabled(false);
        } else {
            int current = (Integer) spnBet.getValue();
            if (current < 1) current = 1;
            if (current > chips) current = chips;
            spnBet.setModel(new SpinnerNumberModel(current, 1, chips, 10));
            spnBet.setEnabled(true);
        }
    }

    private void roll() {
        btnRoll.setEnabled(false);
        btnRank.setEnabled(false);
        int bet = (Integer) spnBet.getValue();

        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                out.println("ROLL " + bet);
                return in.readLine();
            }
            protected void done() {
                try {
                    String line = get();
                    if (line == null) {
                        lblMsg.setText("與伺服器的連線中斷");
                        btnRank.setEnabled(true);
                        return;
                    }
                    String[] parts = line.split(",", 7);
                    if (parts.length >= 7 && parts[0].equals("RESULT")) {
                        animate(parts);
                    } else {
                        btnRoll.setEnabled(chips > 0);
                        btnRank.setEnabled(true);
                    }
                } catch (Exception ex) {
                    lblMsg.setText("與伺服器的連線中斷");
                    btnRank.setEnabled(true);
                }
            }
        }.execute();
    }

    private void animate(String[] r) {
        int[] tick = {0};
        Timer t = new Timer(60, e -> {
            for (DicePanel d : dice)
                d.setValue((int) (Math.random() * 6) + 1);
            if (++tick[0] == 12) {
                ((Timer) e.getSource()).stop();
                showResult(r);
            }
        });
        t.start();
    }

    private void showResult(String[] r) {
        // r[1]=p1, r[2]=p2, r[3]=d1, r[4]=d2, r[5]=結果, r[6]=剩餘籌碼
        dice[0].setValue(Integer.parseInt(r[1]));
        dice[1].setValue(Integer.parseInt(r[2]));
        dice[2].setValue(Integer.parseInt(r[3]));
        dice[3].setValue(Integer.parseInt(r[4]));

        int p = dice[0].getValue() + dice[1].getValue();
        int d = dice[2].getValue() + dice[3].getValue();
        String outcome = r[5];
        chips = Integer.parseInt(r[6]);

        String msg;
        if (outcome.equals("WIN")) {
            win++;
            msg = "你贏了！";
        } else if (outcome.equals("LOSE")) {
            lose++;
            msg = "莊家贏！";
        } else if (outcome.equals("TIE")) {
            tie++;
            msg = "平手！";
        } else {
            msg = "籌碼已輸光，遊戲結束！";
        }

        lblMsg.setText(msg + " " + p + " : " + d);
        lblScore.setText("勝" + win + " 敗" + lose + " 和" + tie);
        lblChips.setText("籌碼：" + chips);
        updateSpinnerRange();

        if (chips <= 0) {
            lblMsg.setText("籌碼輸光了，遊戲結束！");
            btnRoll.setEnabled(false);
        } else {
            btnRoll.setEnabled(true);
        }
        btnRank.setEnabled(true);
    }

    private void fetchRank() {
        btnRank.setEnabled(false);
        new SwingWorker<String, Void>() {
            protected String doInBackground() throws Exception {
                out.println("RANK");
                return in.readLine();
            }
            protected void done() {
                try {
                    String line = get();
                    if (line != null && line.startsWith("RANK,")) {
                        lblRank.setText("排行榜：" + line.substring(5));
                    }
                } catch (Exception ex) {
                    lblRank.setText("排行榜：取得失敗");
                } finally {
                    btnRank.setEnabled(true);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "127.0.0.1";
        int port = DEFAULT_PORT;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                port = DEFAULT_PORT;
            }
        }
        String presetName = (args.length > 2) ? args[2] : "";

        final int targetPort = port;
        SwingUtilities.invokeLater(() -> {
            String name = presetName;
            if (name.isBlank()) {
                name = JOptionPane.showInputDialog(null, "請輸入玩家名稱：", "玩家名稱", JOptionPane.PLAIN_MESSAGE);
                if (name == null) return;
                if (name.isBlank()) name = "玩家";
            }
            try {
                new HW6_2(host, targetPort, name).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "無法連線，請先執行 Ch18_10 伺服器");
            }
        });
    }
}

// 骰子面板：用 Graphics 畫出 1~6 點
class DicePanel extends JPanel {
    private int value = 1;
    private Color color;

    DicePanel(Color color) {
        this.color = color;
        setPreferredSize(new Dimension(90, 90));
    }

    void setValue(int v) { value = v; repaint(); }
    int getValue() { return value; }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 10, h = getHeight() - 10;
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(5, 5, w, h, 20, 20);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(3));
        g2.drawRoundRect(5, 5, w, h, 20, 20);

        int L = 5 + w / 4, M = 5 + w / 2, R = 5 + w * 3 / 4;
        int T = 5 + h / 4, C = 5 + h / 2, B = 5 + h * 3 / 4;
        int[][][] pips = {
            {},
            {{M, C}},
            {{L, T}, {R, B}},
            {{L, T}, {M, C}, {R, B}},
            {{L, T}, {R, T}, {L, B}, {R, B}},
            {{L, T}, {R, T}, {M, C}, {L, B}, {R, B}},
            {{L, T}, {R, T}, {L, C}, {R, C}, {L, B}, {R, B}}
        };
        int rad = w / 10;
        for (int[] p : pips[value])
            g2.fillOval(p[0] - rad, p[1] - rad, rad * 2, rad * 2);
    }
}