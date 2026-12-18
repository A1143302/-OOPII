import java.util.Random;

/** 【設計模式 1：Strategy】不同的出題方式（數字/字母/混合）可互換 */
public interface PromptStrategy {
    char next();
}

class DigitPrompt implements PromptStrategy {
    private final Random r = new Random();
    public char next() { return (char) ('0' + r.nextInt(10)); }
}

class LetterPrompt implements PromptStrategy {
    private final Random r = new Random();
    public char next() { return (char) ('A' + r.nextInt(26)); }
}

class MixedPrompt implements PromptStrategy {
    private final Random r = new Random();
    private static final String POOL = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public char next() { return POOL.charAt(r.nextInt(POOL.length())); }
}

/** 【設計模式 2：Factory】依模式名稱建立對應的 Strategy */
class PromptFactory {
    static PromptStrategy create(String mode) {
        switch (mode) {
            case "digit":  return new DigitPrompt();
            case "letter": return new LetterPrompt();
            default:       return new MixedPrompt();
        }
    }
}
