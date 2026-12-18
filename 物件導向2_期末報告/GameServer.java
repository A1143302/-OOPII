import java.io.*;
import java.net.*;
import java.util.*;

/**
 * 伺服器：java GameServer [每局真人人數=1] [埠號=6789]
 * 不足 4 人的跑道由電腦(Bot)補上。Server 不會自己結束，可以連續玩很多局。
 *
 * 通訊協定（純文字，一行一則，UTF-8）
 *   Client→Server：JOIN <角色0-3> <NORMAL|HARD> <DIGIT|LETTER|MIXED>
 *                                                   加入（第一位玩家選的難度與字符模式為準）
 *                  KEY <字元>                      按鍵
 *                  AGAIN                           結束畫面按「再玩一局」
 *                  QUIT                            離開
 *   Server→Client：WELCOME <跑道> <難度> <字符模式>  本局你在第幾條跑道
 *                  LOBBY <文字>                    等待中的提示
 *                  COUNT <5..1>                    倒數
 *                  GO                              開始
 *                  STATE <高度> <提示> <按錯次數> <勝者> <角色> <是否真人> <岩石位置|-> <擊碎進度> <已擊碎遮罩> <硬直剩餘ms>
 *                  RESULT <勝者跑道>               本局結束
 *                  FULL                            房間已滿
 */
public class GameServer {
    static final int DEFAULT_PORT = 6789;
    static final int COUNTDOWN = 5;
    static final Object LOCK = new Object();
    static final List<ClientHandler> sessions = new ArrayList<>();
    static int needed = 1;

    public static void main(String[] args) throws Exception {
        needed = args.length > 0 ? Math.max(1, Math.min(GameState.LANES, Integer.parseInt(args[0]))) : 1;
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        ServerSocket ss = new ServerSocket(port);
        System.out.println("Server 啟動：每局需要 " + needed + " 位真人，其餘由電腦補上 (port " + port + ")");

        Thread acceptor = new Thread(() -> {
            while (true) {
                try {
                    Socket s = ss.accept();
                    System.out.println("連線：" + s.getInetAddress());
                    new Thread(new ClientHandler(s)).start();
                } catch (IOException e) { return; }
            }
        }, "acceptor");
        acceptor.start();

        while (true) {
            waitForPlayers();
            playRound();
        }
    }

    /** 等到人數足夠、而且每位玩家都按了「開始/再玩一局」 */
    static void waitForPlayers() throws InterruptedException {
        synchronized (LOCK) {
            while (true) {
                int total = sessions.size(), ready = 0;
                for (ClientHandler h : sessions) if (h.ready) ready++;
                if (total >= needed && ready == total) return;
                GameState.get().announce("LOBBY 等待玩家… 已準備 " + ready + "/" + Math.max(total, needed));
                LOCK.wait();
            }
        }
    }

    static void playRound() throws InterruptedException {
        List<ClientHandler> players;
        Difficulty diff;
        CharMode cm;
        synchronized (LOCK) {
            players = new ArrayList<>(sessions);
            for (ClientHandler h : players) h.ready = false;
            diff = players.get(0).diff;               // 第一位玩家選的難度、字符模式為準
            cm = players.get(0).cmode;
        }

        boolean[] human = new boolean[GameState.LANES];
        int[] chars = new int[GameState.LANES];
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < players.size(); i++) {
            ClientHandler h = players.get(i);
            h.lane = i;
            human[i] = true;
            chars[i] = h.charIdx;
            used.add(h.charIdx);
        }
        int next = 0;
        for (int lane = players.size(); lane < GameState.LANES; lane++) {   // 電腦選沒人用的角色
            while (used.contains(next)) next++;
            chars[lane] = next;
            used.add(next);
        }

        GameState gs = GameState.get();
        gs.prepare(diff, cm, human, chars);
        System.out.println("新的一局：真人 " + players.size() + " 位，" + diff.label
            + (diff.obstacles ? "（障礙賽：" + diff.rockBase.length + " 塊岩石 × " + diff.obHits + " 下）" : "（一般賽）") + "，題目：" + cm.label);
        for (ClientHandler h : players) h.onUpdate("WELCOME " + h.lane + " " + diff.name() + " " + cm.name());
        gs.broadcast();

        for (int i = COUNTDOWN; i >= 1; i--) {
            gs.announce("COUNT " + i);
            Thread.sleep(1000);
        }
        gs.announce("GO");
        gs.start();

        List<Bot> bots = new ArrayList<>();
        for (int lane = 0; lane < GameState.LANES; lane++) {
            if (!human[lane]) {
                Bot b = new Bot(lane, diff);
                bots.add(b);
                new Thread(b, "bot-" + lane).start();
            }
        }

        while (gs.isRunning()) Thread.sleep(50);
        for (Bot b : bots) b.stop = true;
        int w = gs.getWinner();
        System.out.println("本局結束：第 " + (w + 1) + " 條跑道獲勝");
        gs.announce("RESULT " + w);
    }
}

/** 每位玩家一條執行緒，負責接收指令；同時是 Observer，收到狀態就轉送給 Client */
class ClientHandler implements Runnable, GameState.Listener {
    private final Socket socket;
    private PrintWriter out;
    volatile boolean ready;
    volatile int lane = -1;
    int charIdx;
    Difficulty diff = Difficulty.NORMAL;
    CharMode cmode = CharMode.DIGIT;

    ClientHandler(Socket s) { this.socket = s; }

    public synchronized void onUpdate(String msg) { if (out != null) out.println(msg); }

    public void run() {
        boolean joined = false;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"))) {
            synchronized (this) {
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
            }
            GameState.get().subscribe(this);
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("JOIN ")) {
                    String[] p = line.split(" ");
                    synchronized (GameServer.LOCK) {
                        if (!joined) {
                            if (GameServer.sessions.size() >= GameState.LANES) { onUpdate("FULL"); return; }
                            try { charIdx = Math.floorMod(Integer.parseInt(p[1]), 4); } catch (Exception e) { charIdx = 0; }
                            diff = Difficulty.fromName(p.length > 2 ? p[2] : "NORMAL");
                            cmode = CharMode.fromName(p.length > 3 ? p[3] : "DIGIT");
                            GameServer.sessions.add(this);
                            joined = true;
                            System.out.println("玩家加入：角色 " + charIdx + "，" + diff.label + "，題目：" + cmode.label);
                        }
                        ready = true;
                        GameServer.LOCK.notifyAll();
                    }
                } else if (line.equals("AGAIN") && joined) {
                    synchronized (GameServer.LOCK) { ready = true; GameServer.LOCK.notifyAll(); }
                } else if (line.startsWith("KEY ") && line.length() > 4) {
                    if (lane >= 0) GameState.get().pressKey(lane, line.charAt(4));
                } else if (line.equals("QUIT")) {
                    break;
                }
            }
        } catch (IOException e) {
            // 連線中斷，進入清理
        } finally {
            synchronized (GameServer.LOCK) {
                GameServer.sessions.remove(this);
                GameServer.LOCK.notifyAll();
            }
            GameState.get().unsubscribe(this);
            try { socket.close(); } catch (IOException ignored) {}
            System.out.println("玩家離線");
        }
    }
}

/** 電腦玩家：依難度隨機延遲後按下目前提示，偶爾按錯（會硬直） */
class Bot implements Runnable {
    private final int lane;
    private final Difficulty d;
    private final Random r = new Random();
    volatile boolean stop = false;

    Bot(int lane, Difficulty d) { this.lane = lane; this.d = d; }

    public void run() {
        GameState gs = GameState.get();
        while (!stop) {
            try { Thread.sleep(d.botMinMs + r.nextInt(d.botSpanMs)); } catch (InterruptedException e) { return; }
            if (stop || !gs.isRunning()) continue;
            char target = gs.promptOf(lane);
            if (target == '-') continue;
            char press = r.nextInt(d.botMistakeOneIn) == 0 ? '#' : target;
            gs.pressKey(lane, press);
        }
    }
}
