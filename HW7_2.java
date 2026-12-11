// HW7_2, 骰子遊戲客戶端（Swing 視窗 + Socket + 下注籌碼 + 排行榜 + 豹子提示 + 聊天室）
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import javax.swing.*;

public class HW7_2 extends JFrame {
    private static final int DEFAULT_PORT = 5000;
    private DicePanel[] dice = new DicePanel[4];  // 0,1 玩家; 2,3 莊家
    private JLabel lblMsg = new JLabel("按「擲骰子」開始", JLabel.CENTER);
    private JLabel lblScore = new JLabel("勝0 敗0 和0", JLabel.CENTER);
    private JLabel lblChips = new JLabel("籌碼：100", JLabel.CENTER);
    private JLabel lblRank = new JLabel("排行榜：尚未查詢", JLabel.CENTER);
    private JSpinner spnBet;
    private JButton btnRoll = new JButton("擲骰子");
    private JButton btnRank = new JButton("排行榜");

    // 聊天室元件
    private JTextArea txtChat = new JTextArea(12, 22);
    private JTextField txtInput = new JTextField();
    private JButton btnSend = new JButton("送出");

    private int win, lose, tie;
    private int chips = 100;
    private String playerName;
    private BufferedReader in;
    private PrintWriter out;

    public HW7_2(String host, int port, String name) throws IOException {
        super("網路骰子對戰");
        this.playerName = (name == null || name.isBlank()) ? "玩家" : name.trim();

        Socket s = new Socket(host, port);
        in = new BufferedReader(
                 new InputStreamReader(s.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(
                 s.getOutputStream(), "UTF-8"), true);
        out.println("NAME " + this.playerName);

        // 左側：遊戲主面板（骰子區 + 控制區）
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

        lblMsg.setFont(new Font(Font.DIALOG, Font.BOLD, 18));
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

        JPanel gamePanel = new JPanel(new BorderLayout());
        gamePanel.add(board, BorderLayout.CENTER);
        gamePanel.add(bottom, BorderLayout.SOUTH);

        // 右側：聊天室面板
        txtChat.setEditable(false);
        txtChat.setLineWrap(true);
        txtChat.setWrapStyleWord(true);
        JPanel chatInputPanel = new JPanel(new BorderLayout(5, 0));
        chatInputPanel.add(txtInput, BorderLayout.CENTER);
        chatInputPanel.add(btnSend, BorderLayout.EAST);

        JPanel chatPanel = new JPanel(new BorderLayout(5, 5));
        chatPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(10, 0, 10, 10),
            BorderFactory.createTitledBorder("聊天室")
        ));
        chatPanel.add(new JScrollPane(txtChat), BorderLayout.CENTER);
        chatPanel.add(chatInputPanel, BorderLayout.SOUTH);

        add(gamePanel, BorderLayout.CENTER);
        add(chatPanel, BorderLayout.EAST);

        // 綁定事件
        btnRoll.addActionListener(e -> roll());
        btnRank.addActionListener(e -> fetchRank());
        ActionListener sendAction = e -> sendChat();
        btnSend.addActionListener(sendAction);
        txtInput.addActionListener(sendAction);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                out.println("BYE");
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);

        // 啟動單一背景執行緒，統一接收伺服器訊息
        startListenerThread();
    }

    private void startListenerThread() {
        new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    final String msg = line;
                    SwingUtilities.invokeLater(() -> handleServerMessage(msg));
                }
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    lblMsg.setText("與伺服器的連線中斷");
                    btnRoll.setEnabled(false);
                    btnRank.setEnabled(false);
                    btnSend.setEnabled(false);
                });
            }
        }).start();
    }

    private void handleServerMessage(String line) {
        if (line.startsWith("RESULT,")) {
            String[] parts = line.split(",", 7);
            if (parts.length >= 7) {
                animate(parts);
            }
        } else if (line.startsWith("RANK,")) {
            lblRank.setText("排行榜：" + line.substring(5));
            btnRank.setEnabled(true);
        } else if (line.startsWith("CHAT,")) {
            String[] parts = line.split(",", 3);
            if (parts.length == 3) {
                txtChat.append(parts[1] + "：" + parts[2] + "\n");
                txtChat.setCaretPosition(txtChat.getDocument().getLength());
            }
        }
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
        out.println("ROLL " + bet);
    }

    private void fetchRank() {
        btnRank.setEnabled(false);
        out.println("RANK");
    }

    private void sendChat() {
        String text = txtInput.getText().trim();
        if (!text.isEmpty()) {
            out.println("SAY " + text);
            txtInput.setText("");
        }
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
        boolean pLeopard = (dice[0].getValue() == dice[1].getValue());
        boolean dLeopard = (dice[2].getValue() == dice[3].getValue());
        String outcome = r[5];
        chips = Integer.parseInt(r[6]);

        String msg;
        if (outcome.equals("WIN")) {
            win++;
            msg = pLeopard && !dLeopard ? "豹子獲勝！" : "你贏了！";
        } else if (outcome.equals("LOSE")) {
            lose++;
            msg = dLeopard && !pLeopard ? "莊家豹子贏！" : "莊家贏！";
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
                new HW7_2(host, targetPort, name).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "無法連線，請先執行 HW6_1 伺服器");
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