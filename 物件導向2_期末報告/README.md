# 愛爬才會贏 v8（Java Swing + Socket，像素風介面）

## 遊戲流程
登入畫面（選角色、選題目字符、選普通/困難）→ 倒數 5 秒 → 比賽 → 恭喜畫面 / 失敗畫面 → 再玩一局 / 換模式（回登入畫面重選）/ 結束遊戲

## 編譯
    javac -encoding UTF-8 *.java

## 執行（單機：1 位真人 + 3 位電腦）
    終端機 1：java GameServer
    終端機 2：java GameClient
Server 只要開一次，可以一直玩下一局。埠號預設 6789，可用第二個參數修改：
`java GameServer 1 7000`、`java GameClient localhost 7000`

## 多人連線
    Server 電腦：java GameServer 2          （2 = 每局需要幾位真人，最多 4）
    每位玩家：   java GameClient <Server的IP>
- 同一局的「題目字符」與「模式」以「第一位進來的玩家」選的為準。
- 所有真人都按「再玩一局」後才會開始下一局。

## 玩法與規則（對應期中提案）
**1. 多元字符** — 登入畫面選「數字題 / 字母題 / 混合題」
- 數字題：只出 0~9　字母題：只出 A~Z　混合題：數字與字母一起出（Strategy 模式）

**2. 兩種模式**
- 普通模式 ＝ 一般賽：沒有岩石，電腦較慢（約 0.9~1.8 秒/鍵），按錯硬直 0.5 秒。
- 障礙賽：路上有 3 塊岩石（落在第 3~5、7~9、11~13 格），要對著岩石**連按 3 次**（上方小紅方塊是剩餘次數）才能擊碎、繼續爬；
  擊碎過的岩石不會再擋路。電腦較快（約 0.45~0.95 秒/鍵），按錯硬直 1 秒。四條跑道的岩石位置相同，每局隨機。

**3. 按錯的處理（硬直）**
- 按錯 → **硬直**：普通模式 0.5 秒、困難模式 1 秒，這段時間按任何鍵都無效，高度不會下降。
- 畫面上**不會寫任何字**，只用視覺提示：角色變半透明、頭上轉出三顆星星、下方提示框變灰並出現縮短的倒數條、卡片上的字變灰。
- 擊碎岩石途中按錯一樣硬直，已經打的次數保留。

第一個爬到頂端（15 格 = 225 m）的人獲勝。

## 電腦玩家難度（Difficulty.java，可自行調整）
| | 普通 | 障礙賽 |
|---|---|---|
| 電腦速度 | 0.9～1.8 秒/鍵 | 0.45～0.95 秒/鍵 |
| 電腦失誤率 | 1/4 | 1/10 |
| 按錯硬直 | 0.5 秒 | 1 秒 |
| 障礙岩石 | 無 | 3 塊 × 3 下 |

## 換成自己的角色圖片
在執行資料夾放 `images/char0.png` ~ `char3.png`（正方形、透明背景最佳，建議像素風）。
沒有圖片時用程式畫的像素角色（貓咪、狐狸、小熊、兔兔）。`java CharacterArt` 可重新輸出預設圖當範本。
角色名稱在 `CharacterArt.java` 的 `NAMES`。

## 檔案
- GameServer.java：Server、ClientHandler、Bot（含通訊協定說明）
- GameState.java：遊戲規則與狀態（Singleton + Observer）
- PromptStrategy.java：出題策略（Strategy + Factory）
- CharMode.java：字符模式（數字/字母/混合）　Difficulty.java：普通/困難參數
- GameClient.java：視窗框架、Socket 連線、畫面切換
- LoginPanel / GamePanel / ResultPanel：三個畫面
- PixelButton / Scenery / CharacterArt / Ui：像素風按鈕、背景、角色、共用繪圖
- TestClient.java：無畫面測試客戶端（`java TestClient HARD 2 450 MIXED`）

## 通訊協定
Client→Server：JOIN <角色0-3> <NORMAL|HARD> <DIGIT|LETTER|MIXED> | KEY <字元> | AGAIN | QUIT
Server→Client：WELCOME <跑道> <難度> <字符模式> | LOBBY <文字> | COUNT <5..1> | GO |
               STATE <高度> <提示> <按錯次數> <勝者> <角色> <是否真人> <岩石位置|-> <擊碎進度> <已擊碎遮罩> <硬直剩餘ms> |
               RESULT <勝者跑道> | FULL

## 設計模式
Strategy（出題）、Factory（建立出題策略）、Singleton（GameState）、Observer（狀態推送給每位玩家）

## 小提醒
玩的時候請把輸入法切成英文。比賽中不用點視窗，直接按鍵即可。
