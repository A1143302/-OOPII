import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 【設計模式 3：Singleton】整場遊戲只有一份狀態
 * 【設計模式 4：Observer】每位玩家的連線(ClientHandler)訂閱狀態，有更新就收到通知
 *
 * 規則：
 *  - 按對：往上爬一格；第一個爬到 GOAL 格的人獲勝。
 *  - 按錯：硬直一小段時間（普通 0.5 秒、困難 1 秒），這段時間按鍵無效。
 *    畫面上不會寫「硬直」，只用角色變半透明、頭上轉星星來表現。
 *  - 障礙賽模式才有岩石：3 塊，要對著岩石連按 3 次才能擊碎、通過；
 *    擊碎過的岩石不會再出現。普通模式沒有岩石。
 */
public class GameState {
    public static final int LANES = 4, GOAL = 15, OB_HITS_MAX = 3;
    private static final GameState INSTANCE = new GameState();
    public static GameState get() { return INSTANCE; }

    public interface Listener { void onUpdate(String msg); }

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final int[] height = new int[LANES];
    private final char[] prompt = new char[LANES];
    private final int[] miss = new int[LANES];       // 累計按錯次數（Client 用來播放按錯動畫）
    private final int[] progress = new int[LANES];   // 目前正在擊碎的岩石已經打了幾下
    private final int[] broken = new int[LANES];     // 已擊碎的岩石（第 k 位元 = 第 k 格的岩石）
    private final long[] frozenUntil = new long[LANES]; // 硬直到什麼時候為止（毫秒時間）
    private final int[] chars = {0, 1, 2, 3};
    private final boolean[] human = new boolean[LANES];
    private final Random rnd = new Random();
    private int[] obstacles = new int[0];
    private int penaltyMs = 500;
    private int obHits = 3;
    private int[] rockBase = {4, 8, 12};
    private PromptStrategy strategy = PromptFactory.create("digit");
    private boolean running = false;
    private int winner = -1;

    private GameState() {}

    public void subscribe(Listener l) { listeners.add(l); }
    public void unsubscribe(Listener l) { listeners.remove(l); }

    /** 每局開始前：套用難度與字符模式、記錄哪些跑道是真人、各跑道的角色、產生障礙 */
    public synchronized void prepare(Difficulty d, CharMode cm, boolean[] humanFlags, int[] charIdx) {
        strategy = PromptFactory.create(cm.key);
        penaltyMs = d.penaltyMs;
        obHits = d.obHits;
        rockBase = d.rockBase;
        System.arraycopy(humanFlags, 0, human, 0, LANES);
        System.arraycopy(charIdx, 0, chars, 0, LANES);
        for (int i = 0; i < LANES; i++) {
            height[i] = 0; miss[i] = 0; progress[i] = 0; broken[i] = 0; prompt[i] = '-'; frozenUntil[i] = 0;
        }
        obstacles = d.obstacles ? makeObstacles() : new int[0];
        winner = -1;
        running = false;
    }

    /** 依難度決定岩石數量，位置為基準 ±1 格，彼此至少相隔 2 格；四條跑道的位置相同 */
    private int[] makeObstacles() {
        int[] base = rockBase;
        int[] r = new int[base.length];
        for (int i = 0; i < base.length; i++) r[i] = base[i] + rnd.nextInt(3) - 1;
        return r;
    }

    private boolean blocked(int lane, int step) {
        if ((broken[lane] & (1 << step)) != 0) return false;
        for (int k : obstacles) if (k == step) return true;
        return false;
    }

    /** 倒數結束後呼叫：發出第一題並開始計分 */
    public synchronized void start() {
        for (int i = 0; i < LANES; i++) prompt[i] = strategy.next();
        winner = -1;
        running = true;
        broadcast();
    }

    /** 回傳 true 代表按對。synchronized：兩人同時到頂時，先處理到的人獲勝 */
    public synchronized boolean pressKey(int id, char c) {
        if (!running || id < 0 || id >= LANES) return false;
        long now = System.currentTimeMillis();
        if (now < frozenUntil[id]) return false;           // 硬直中：按鍵無效（也不會再被罰）
        boolean ok = Character.toUpperCase(c) == prompt[id];
        if (ok) {
            int next = height[id] + 1;
            if (blocked(id, next)) {                      // 前面有岩石：要連按才能擊碎
                progress[id]++;
                if (progress[id] >= obHits) {
                    broken[id] |= 1 << next;
                    progress[id] = 0;
                    height[id] = next;
                }
            } else {
                height[id] = next;
            }
            prompt[id] = strategy.next();
            if (height[id] >= GOAL) { winner = id; running = false; }
        } else {
            miss[id]++;                                    // 按錯：硬直一小段時間，高度不變
            frozenUntil[id] = now + penaltyMs;
        }
        broadcast();
        return ok;
    }

    public synchronized char promptOf(int lane) { return prompt[lane]; }
    public synchronized boolean isRunning() { return running; }
    public synchronized int getWinner() { return winner; }

    private static void join(StringBuilder sb, int[] a) {
        for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(','); sb.append(a[i]); }
    }

    /** STATE <高度> <提示> <按錯次數> <勝者> <角色> <是否真人> <岩石位置|-> <正在擊碎的次數> <已擊碎遮罩> */
    public synchronized String snapshot() {
        StringBuilder sb = new StringBuilder("STATE ");
        join(sb, height); sb.append(' ');
        for (int i = 0; i < LANES; i++) { if (i > 0) sb.append(','); sb.append(prompt[i]); }
        sb.append(' ');
        join(sb, miss); sb.append(' ');
        sb.append(winner).append(' ');
        join(sb, chars); sb.append(' ');
        for (int i = 0; i < LANES; i++) { if (i > 0) sb.append(','); sb.append(human[i] ? 1 : 0); }
        sb.append(' ');
        if (obstacles.length == 0) sb.append('-'); else join(sb, obstacles);
        sb.append(' ');
        join(sb, progress); sb.append(' ');
        join(sb, broken); sb.append(' ');
        long now = System.currentTimeMillis();            // 最後一欄：各跑道硬直還剩幾毫秒
        for (int i = 0; i < LANES; i++) { if (i > 0) sb.append(','); sb.append(Math.max(0, frozenUntil[i] - now)); }
        return sb.toString();
    }

    public synchronized void broadcast() { announce(snapshot()); }

    public void announce(String msg) {
        for (Listener l : listeners) l.onUpdate(msg);
    }
}
