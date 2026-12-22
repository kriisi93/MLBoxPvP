package hu.mlboxpvp.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Univerzális HEX + Legacy + MiniMessage színkonverter Adventure 5 / Paper 1.21.8-26.4 kompatibilitással.
 * Támogatja: &#RRGGBB, #RRGGBB, &a-&f/&l/&r és <gradient:#a:#b> formátumokat egyszerre.
 */
public final class ColorUtil {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern AMP_HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern BARE_HEX = Pattern.compile("(?<![<:#])#([0-9a-fA-F]{6})(?!>)");
    private static final Pattern LEGACY_CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

    private static final Map<Character, String> LEGACY_MAP = Map.ofEntries(
            Map.entry('0', "<black>"), Map.entry('1', "<dark_blue>"), Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"), Map.entry('4', "<dark_red>"), Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"), Map.entry('7', "<gray>"), Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"), Map.entry('a', "<green>"), Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"), Map.entry('d', "<light_purple>"), Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"), Map.entry('k', "<obfuscated>"), Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"), Map.entry('n', "<underlined>"), Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

    private ColorUtil() {}

    public static String toMiniMessage(String input) {
        if (input == null || input.isEmpty()) return "";
        // 1. &#RRGGBB -> <#RRGGBB>
        String out = AMP_HEX.matcher(input).replaceAll("<#$1>");
        // 2. Bare #RRGGBB (outside MiniMessage tags/gradients) -> <#RRGGBB>
        out = BARE_HEX.matcher(out).replaceAll("<#$1>");
        // 3. Legacy & codes -> MiniMessage tags
        Matcher m = LEGACY_CODE.matcher(out);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            char c = Character.toLowerCase(m.group(1).charAt(0));
            String replacement = LEGACY_MAP.getOrDefault(c, m.group(0));
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static Component parse(String input) {
        if (input == null || input.isEmpty()) return Component.empty();
        return MM.deserialize(toMiniMessage(input));
    }

    public static Component parseNoItalic(String input) {
        return parse(input).decoration(TextDecoration.ITALIC, false);
    }
}
