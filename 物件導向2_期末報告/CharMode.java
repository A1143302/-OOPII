/** 題目字符模式：數字 / 字母 / 混合（對應 PromptStrategy 的三種出題方式） */
public enum CharMode {
    DIGIT("數字", "digit"),
    LETTER("字母", "letter"),
    MIXED("混合", "mixed");

    public final String label, key;

    CharMode(String label, String key) {
        this.label = label;
        this.key = key;
    }

    public static CharMode fromName(String s) {
        try { return valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return DIGIT; }
    }
}
