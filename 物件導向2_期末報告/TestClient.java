import java.io.*;
import java.net.*;

/**
 * 無畫面測試客戶端：java TestClient [NORMAL|HARD] [局數] [每次按鍵延遲ms] [DIGIT|LETTER|MIXED]
 * 自動輸入正確字符，驗證多局流程（含障礙賽）。
 */
public class TestClient {
    public static void main(String[] a) throws Exception {
        String diff = a.length > 0 ? a[0] : "NORMAL";
        int rounds = a.length > 1 ? Integer.parseInt(a[1]) : 2;
        int delay = a.length > 2 ? Integer.parseInt(a[2]) : 0;   // 每次按鍵前等幾毫秒，模擬真人速度
        String mode = a.length > 3 ? a[3] : "MIXED";
        Socket s = new Socket("localhost", 6789);
        PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
        out.println("JOIN 2 " + diff + " " + mode);
        int id = -1, done = 0, presses = 0;
        boolean go = false;
        String last = "", line;
        long t0 = System.currentTimeMillis();
        while ((line = in.readLine()) != null) {
            long t = System.currentTimeMillis() - t0;
            if (line.startsWith("WELCOME")) {
                id = Integer.parseInt(line.split(" ")[1]); go = false; last = ""; presses = 0;
                System.out.println(t + "ms " + line);
            } else if (line.startsWith("COUNT") || line.startsWith("LOBBY")) {
                System.out.println(t + "ms " + line);
            } else if (line.equals("GO")) {
                go = true; System.out.println(t + "ms GO");
            } else if (line.startsWith("STATE") && go && id >= 0) {
                String[] p = line.split(" ");
                String pr = p[2].split(",")[id];
                String key = p[1].split(",")[id] + ":" + pr + ":" + p[8].split(",")[id] + ":" + p[3].split(",")[id];
                if (!key.equals(last)) {
                    last = key;
                    if (delay > 0) Thread.sleep(delay);
                    out.println("KEY " + pr);
                    presses++;
                }
            } else if (line.startsWith("STATE") && !go && id >= 0 && last.isEmpty()) {
                String[] p = line.split(" ");
                System.out.println(t + "ms 岩石位置=" + p[7]);
                last = "-";
            } else if (line.startsWith("RESULT")) {
                System.out.println(t + "ms " + line + "  (我的跑道=" + id + "，共按 " + presses + " 次)");
                go = false;
                if (++done >= rounds) { out.println("QUIT"); break; }
                out.println("AGAIN");
            }
        }
        System.out.println("測試結束，共 " + done + " 局");
    }
}
