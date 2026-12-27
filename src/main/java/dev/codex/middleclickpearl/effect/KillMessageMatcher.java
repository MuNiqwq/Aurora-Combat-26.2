package dev.codex.middleclickpearl.effect;

import java.text.Normalizer;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Reads server result messages only; player chat is deliberately not subscribed. */
public final class KillMessageMatcher {
    public enum Result { NONE, MINE, OTHER, DEATH }
    private static final String V = "\uE000", S = "\uE001";
    private static final String RANK = "(?:\\[[^\\]\\r\\n]{0,24}\\]\\s*){0,3}";
    private static final String EN_KILL = "(?:killed|slain|eliminated|defeated|knocked|pushed|thrown)";
    private static final String ZH_KILL = "(?:击杀|杀死|击败|斩杀|淘汰|终结|击落|推入|打入|打下|踢入)";

    public static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).replaceAll("§[0-9a-fk-orxA-FK-ORX]", "")
                .replaceAll("[\\u200B-\\u200F\\u2060-\\u206F\\uFEFF]", "").replaceAll("\\s+", " ").trim();
    }
    private static String argument(Object arg) { return plain(arg instanceof Component t ? t.getString() : String.valueOf(arg)); }
    private static boolean same(String a, String b) { return plain(a).equalsIgnoreCase(plain(b)); }
    private static boolean has(String text, String regex) { return Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text).find(); }
    private static String namePattern(String name) { return "(?<![A-Za-z0-9_])" + Pattern.quote(plain(name)) + "(?![A-Za-z0-9_])"; }
    public static boolean mentions(String text, String name) { return has(plain(text), namePattern(name)); }
    public static boolean victory(Component text) {
        return has(plain(text.getString()), "^(?:victory|you win|you won|胜利|勝利|你赢了|你获胜了?)[!！.。 ]*$");
    }
    public static boolean defeat(Component text) {
        return has(plain(text.getString()), "^(?:defeat|you lose|you lost|draw|失败|失敗|战败|戰敗|败北|你输了|平局)[!！.。 ]*$");
    }

    private static Result translated(Component text, String victim, String self, int depth) {
        if (depth > 16) { return Result.NONE; }
        if (text.getContents() instanceof TranslatableContents t &&
                (t.getKey().startsWith("death.attack.") || t.getKey().startsWith("death.fell."))) {
            Object[] args = t.getArgs();
            if (args.length > 0 && same(argument(args[0]), victim)) {
                if (args.length > 1) { return same(argument(args[1]), self) ? Result.MINE : Result.OTHER; }
                return Result.DEATH;
            }
        }
        for (Component child : text.getSiblings()) {
            Result result = translated(child, victim, self, depth + 1);
            if (result != Result.NONE) { return result; }
        }
        return Result.NONE;
    }

    public static Result match(Component message, String victim, String self, boolean personal) {
        if (message == null || same(victim, self)) { return Result.NONE; }
        Result structured = translated(message, victim, self, 0);
        if (structured != Result.NONE) { return structured; }
        String text = plain(message.getString());
        if (text.length() > 4096 || !mentions(text, victim) || has(text, "^<[^>]{1,32}>|私聊|whisper")) { return Result.NONE; }
        text = text.replaceAll(namePattern(victim), V).replaceAll(namePattern(self), S);
        String actor = "(?:" + S + "|(?<![A-Za-z0-9_])you(?![A-Za-z0-9_]))", zhActor = "(?:" + S + "|你|您)";
        if (has(text, V + "\\s+(?:was\\s+)?" + EN_KILL + "\\s+(?:into the void\\s+)?by\\s+" + RANK + actor)
                || has(text, actor + "\\s+(?:have\\s+|has\\s+)?(?:successfully\\s+)?" + EN_KILL + "\\s+" + RANK + V)
                || has(text, V + "\\s+fell (?:into the void|out of the world) while (?:escaping|fighting)\\s+" + RANK + actor)
                || has(text, V + "\\s*(?:被|让)\\s*" + RANK + zhActor + "[^.!。;；\\r\\n]{0,24}" + ZH_KILL)
                || has(text, zhActor + "\\s*(?:成功|已经|已)?\\s*" + ZH_KILL + "(?:了)?\\s*" + RANK + V)) {
            return Result.MINE;
        }
        if (personal && has(text, "(?:击杀成功|击杀|击败|eliminated|kill confirmed)\\s*[:：!！-]?\\s*" + V)) { return Result.MINE; }
        if (has(text, V + "\\s*(?:被|让)") || has(text, V + "\\s+(?:was\\s+)?" + EN_KILL + "\\s+.*?\\bby\\b")
                || has(text, V + "\\s+fell (?:into the void|out of the world) while (?:escaping|fighting)\\s+")
                || has(text, EN_KILL + "\\s+" + RANK + V) || has(text, ZH_KILL + "了?\\s*" + RANK + V)) { return Result.OTHER; }
        if (has(text, V + "\\s+(?:fell (?:out of the world|into the void|to (?:their|his|her) death)|died)\\b")
                || has(text, V + "\\s*(?:掉入|坠入|跌入|落入|掉出|摔死|死亡|死了)[^.!。;；]{0,12}")) { return Result.DEATH; }
        return Result.NONE;
    }
    private KillMessageMatcher() { }
}
