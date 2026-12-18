/**
 * 難度（遊戲模式）：
 *   普通   = 一般賽，沒有岩石，電腦較慢，按錯硬直 0.5 秒
 *   障礙賽 = 路上有 3 塊岩石、各連按 3 下才能擊碎，電腦較快，按錯硬直 1 秒
 * 題目用哪種字符（數字/字母/混合）另外由 CharMode 決定。
 */
public enum Difficulty {
    //      名稱    電腦最短ms 電腦浮動ms 失誤1/N 硬直ms 有障礙
    NORMAL("普通", 900, 900, 4, 500, new int[0], 0),
    HARD  ("障礙賽", 450, 500, 10, 1000, new int[]{4, 8, 12}, 3);

    public final String label;
    public final int botMinMs, botSpanMs, botMistakeOneIn, penaltyMs;
    public final boolean obstacles;
    public final int[] rockBase;      // 岩石的基準位置（每局會左右隨機 ±1 格）
    public final int obHits;          // 擊碎一塊岩石要連按幾次

    Difficulty(String label, int botMinMs, int botSpanMs, int botMistakeOneIn, int penaltyMs, int[] rockBase, int obHits) {
        this.label = label;
        this.botMinMs = botMinMs;
        this.botSpanMs = botSpanMs;
        this.botMistakeOneIn = botMistakeOneIn;
        this.penaltyMs = penaltyMs;
        this.rockBase = rockBase;
        this.obstacles = rockBase.length > 0;
        this.obHits = obHits;
    }

    public static Difficulty fromName(String s) {
        try { return valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return NORMAL; }
    }
}
