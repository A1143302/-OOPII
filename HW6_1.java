// HW6_1, 骰子遊戲伺服器（支援多位玩家 + 下注籌碼 + 排行榜 + 豹子規則 + 聊天室）
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HW6_1 {
    private static final int DEFAULT_PORT = 5000;
    private static final int START_CHIPS = 100;
    private static final Map<String, Integer> winMap = new ConcurrentHashMap<>();
    private static final Set<PrintWriter> clients = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("埠號參數無效，改用預設埠號 " + DEFAULT_PORT);
            }
        }

        ServerSocket svs = new ServerSocket();
        svs.setReuseAddress(true);
        svs.bind(new InetSocketAddress(port));
        System.out.println("骰子伺服器啟動（埠號 " + port + "），等候玩家連線...");

        while (true) {
            Socket s = svs.accept();
            System.out.println("玩家加入: " + s.getInetAddress());
            new Thread(() -> serve(s)).start();
        }
    }

    static void serve(Socket s) {
        Random rnd = new Random();
        int chips = START_CHIPS;
        String playerName = "玩家_" + s.getPort();
        winMap.putIfAbsent(playerName, 0);

        try (Socket clientSocket = s;
             BufferedReader in = new BufferedReader(
                 new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                 clientSocket.getOutputStream(), "UTF-8"), true)) {

            clients.add(out);
            try {
                String cmd;
                while ((cmd = in.readLine()) != null) {
                    cmd = cmd.trim();
                    if (cmd.startsWith("NAME ")) {
                        String given = cmd.substring(5).trim();
                        if (!given.isEmpty()) {
                            winMap.remove(playerName);
                            playerName = given;
                            winMap.putIfAbsent(playerName, 0);
                        }
                        out.println("INIT," + chips + "," + playerName);
                        broadcast("CHAT,系統," + playerName + " 加入了遊戲");

                    } else if (cmd.equals("ROLL") || cmd.startsWith("ROLL ")) {
                        if (chips <= 0) {
                            out.println("RESULT,1,1,6,6,GAMEOVER,0");
                            continue;
                        }

                        int bet = 10;
                        if (cmd.startsWith("ROLL ")) {
                            try {
                                bet = Integer.parseInt(cmd.substring(5).trim());
                            } catch (NumberFormatException ex) {
                                bet = 10;
                            }
                        }
                        if (bet < 1) bet = 1;
                        if (bet > chips) bet = chips;

                        int p1 = roll(rnd), p2 = roll(rnd);
                        int d1 = roll(rnd), d2 = roll(rnd);
                        int p = p1 + p2, d = d1 + d2;

                        // 豹子規則：兩顆點數相同為豹子，豹子優先於一般點數；雙方皆豹子或皆非豹子時比總和
                        boolean pLeopard = (p1 == p2);
                        boolean dLeopard = (d1 == d2);

                        String r;
                        if (pLeopard && !dLeopard) {
                            r = "WIN";
                        } else if (!pLeopard && dLeopard) {
                            r = "LOSE";
                        } else if (p > d) {
                            r = "WIN";
                        } else if (p < d) {
                            r = "LOSE";
                        } else {
                            r = "TIE";
                        }

                        if (r.equals("WIN")) {
                            chips += bet;
                            winMap.put(playerName, winMap.getOrDefault(playerName, 0) + 1);
                        } else if (r.equals("LOSE")) {
                            chips -= bet;
                        }

                        out.println("RESULT," + p1 + "," + p2 + "," + d1 + "," + d2 + "," + r + "," + chips);

                    } else if (cmd.equals("RANK")) {
                        out.println("RANK," + buildTop3Rank());

                    } else if (cmd.startsWith("SAY ")) {
                        String text = cmd.substring(4).trim();
                        if (!text.isEmpty()) {
                            broadcast("CHAT," + playerName + "," + text);
                        }

                    } else if (cmd.equals("BYE")) {
                        break;
                    }
                }
            } finally {
                clients.remove(out);
                broadcast("CHAT,系統," + playerName + " 離開了遊戲");
            }
        } catch (IOException e) {
            System.out.println("連線中斷: " + e.getMessage());
        }
        System.out.println("玩家離開: " + playerName);
    }

    private static void broadcast(String message) {
        for (PrintWriter writer : clients) {
            writer.println(message);
        }
    }

    private static String buildTop3Rank() {
        if (winMap.isEmpty()) {
            return "目前尚無排行紀錄";
        }
        var list = new ArrayList<>(winMap.entrySet());
        list.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        int limit = Math.min(3, list.size());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(" | ");
            Map.Entry<String, Integer> entry = list.get(i);
            sb.append(i + 1).append(". ").append(entry.getKey())
              .append(" (").append(entry.getValue()).append("勝)");
        }
        return sb.toString();
    }

    static int roll(Random rnd) {
        return rnd.nextInt(6) + 1;
    }
}