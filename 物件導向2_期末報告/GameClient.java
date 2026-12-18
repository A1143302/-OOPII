import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.*;

/**
 * 客戶端：java GameClient [伺服器IP=localhost] [埠號=6789]
 * 畫面流程：登入(選角色/字符/模式) → 遊戲(倒數5秒) → 結果(恭喜/失敗) → 再玩一局 或 結束
 */
public class GameClient extends JFrame {
    static final int DEFAULT_PORT = 6789;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LoginPanel login;
    private final GamePanel game = new GamePanel();
    private final ResultPanel result;
    private final int port;

    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile int myId = -1;
    private volatile boolean playing = false;
    private volatile String screen = "LOGIN";
    private volatile String endReason = null;

    // 網路執行緒維護的最新狀態（結果畫面要用）
    private int[] heights = new int[GameState.LANES];
    private int[] chars = {0, 1, 2, 3};
    private boolean[] human = new boolean[GameState.LANES];

    public GameClient(String host, int port) {
        super("愛爬才會贏");
        this.port = port;
        login = new LoginPanel(host, (h, c, d, m) -> connect(h, c, d, m));
        result = new ResultPanel(new ResultPanel.Listener() {
            public void onAgain() { playAgain(); }
            public void onQuit() { quit(); }
            public void onMenu() { backToMenu(); }
        });
        root.add(login, "LOGIN");
        root.add(game, "GAME");
        root.add(result, "RESULT");
        setContentPane(root);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { quit(); }
        });
        setSize(960, 740);
        setMinimumSize(new Dimension(820, 680));
        setLocationRelativeTo(null);

        // 全域接收按鍵：不用先點視窗；只有比賽進行中才送出
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() == KeyEvent.KEY_TYPED && playing && out != null) {
                char c = e.getKeyChar();
                if (Character.isLetterOrDigit(c)) out.println("KEY " + c);
            }
            return false;
        });
    }

    private void show(String name) {
        screen = name;
        cards.show(root, name);
    }

    // ---------------- 連線 ----------------
    private void connect(String host, int charIdx, Difficulty diff, CharMode mode) {
        endReason = null;
        new Thread(() -> {
            boolean connected = false;
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 4000);
                PrintWriter w = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
                socket = s;
                out = w;
                connected = true;
                w.println("JOIN " + charIdx + " " + diff.name() + " " + mode.name());
                SwingUtilities.invokeLater(() -> {
                    game.resetForRound();
                    game.setMyId(-1);
                    game.setModeTag("");
                    game.setMessage("連線成功，等待遊戲開始…");
                    show("GAME");
                });
                String line;
                while ((line = in.readLine()) != null) handle(line);
            } catch (IOException e) {
                // 連線失敗或中斷：往下處理
            }
            out = null;
            playing = false;
            myId = -1;
            String msg = endReason != null ? endReason
                : connected ? "與伺服器斷線了"
                : "無法連線到伺服器（" + host + ":" + port + "），請確認 Server 已啟動";
            SwingUtilities.invokeLater(() -> {
                login.setBusy(false);
                login.setStatus(msg);
                show("LOGIN");
            });
        }, "net").start();
    }

    // ---------------- 處理伺服器訊息 ----------------
    private static int[] ints(String s, int n) {
        String[] t = s.split(",");
        int[] r = new int[n];
        for (int i = 0; i < n && i < t.length; i++) r[i] = Integer.parseInt(t[i].trim());
        return r;
    }

    private static int[] intList(String s) {
        if (s.equals("-") || s.isEmpty()) return new int[0];
        String[] t = s.split(",");
        int[] r = new int[t.length];
        for (int i = 0; i < t.length; i++) r[i] = Integer.parseInt(t[i].trim());
        return r;
    }

    private void handle(String line) {
        if (line.startsWith("WELCOME ")) {
            String[] p = line.split(" ");
            myId = Integer.parseInt(p[1].trim());
            Difficulty d = p.length > 2 ? Difficulty.fromName(p[2]) : Difficulty.NORMAL;
            CharMode cm = p.length > 3 ? CharMode.fromName(p[3]) : CharMode.DIGIT;
            String tag = cm.label + "題 ｜ " + (d.obstacles ? "障礙賽" : "普通");
            playing = false;
            SwingUtilities.invokeLater(() -> {
                game.resetForRound();
                game.setMyId(myId);
                game.setModeTag(tag);
                game.setObHits(d.obHits);
                game.setMessage("遊戲即將開始");
                show("GAME");
            });
        } else if (line.startsWith("LOBBY ")) {
            String m = line.substring(6);
            SwingUtilities.invokeLater(() -> { if (screen.equals("GAME") && myId < 0) game.setMessage(m); });
        } else if (line.startsWith("COUNT ")) {
            int n = Integer.parseInt(line.substring(6).trim());
            playing = false;
            if (myId >= 0) SwingUtilities.invokeLater(() -> game.setCountdown(n));
        } else if (line.equals("GO")) {
            if (myId < 0) return;
            playing = true;
            SwingUtilities.invokeLater(() -> { game.showGo(); game.setMessage("看提示，按下對應的鍵！"); });
        } else if (line.startsWith("STATE ")) {
            if (myId < 0) return;
            String[] p = line.split(" ");
            int n = GameState.LANES;
            int[] h = ints(p[1], n), ms = ints(p[3], n), ch = ints(p[5], n);
            String[] cs = p[2].split(",");
            boolean[] hu = new boolean[n];
            String[] hus = p[6].split(",");
            for (int i = 0; i < n; i++) hu[i] = hus[i].equals("1");
            int[] obs = p.length > 7 ? intList(p[7]) : new int[0];
            int[] prog = p.length > 8 ? ints(p[8], n) : new int[n];
            int[] brk = p.length > 9 ? ints(p[9], n) : new int[n];
            int[] fzI = p.length > 10 ? ints(p[10], n) : new int[n];
            long[] fz = new long[n];
            for (int i = 0; i < n; i++) fz[i] = fzI[i];
            heights = h; chars = ch; human = hu;
            SwingUtilities.invokeLater(() -> game.setState(h, cs, ms, ch, hu, obs, prog, brk, fz));
        } else if (line.startsWith("RESULT ")) {
            if (myId < 0) return;
            showResult(Integer.parseInt(line.substring(7).trim()));
        } else if (line.equals("FULL")) {
            endReason = "房間已滿（最多 4 位真人）";
        }
    }

    private void showResult(int winnerLane) {
        playing = false;
        final int me = myId;
        final int[] h = heights.clone(), ch = chars.clone();
        final boolean[] hu = human.clone();
        SwingUtilities.invokeLater(() -> {
            result.showResult(winnerLane == me, me, winnerLane, h, ch, hu);
            show("RESULT");
        });
    }

    // ---------------- 結果畫面的按鈕 ----------------
    private void playAgain() {
        PrintWriter w = out;
        if (w == null) { show("LOGIN"); return; }
        myId = -1;
        playing = false;
        w.println("AGAIN");
        game.resetForRound();
        game.setMyId(-1);
        game.setModeTag("");
        game.setMessage("等待其他玩家準備…");
        show("GAME");
    }

    /** 結果畫面「換模式」：離開這個房間，回到登入畫面重新選角色/字符/模式 */
    private void backToMenu() {
        endReason = "";
        playing = false;
        try {
            PrintWriter w = out;
            if (w != null) w.println("QUIT");
            Socket s = socket;
            if (s != null) s.close();
        } catch (IOException ignored) {}
    }

    private void quit() {
        try {
            PrintWriter w = out;
            if (w != null) w.println("QUIT");
            Socket s = socket;
            if (s != null) s.close();
        } catch (IOException ignored) {}
        dispose();
        System.exit(0);
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        SwingUtilities.invokeLater(() -> new GameClient(host, port).setVisible(true));
    }
}
