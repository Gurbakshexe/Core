package exe.gurbaksh.core.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * The single place where all colour and text formatting is processed.
 *
 * <p>Accepted input (all formats may be mixed in one string):</p>
 * <ul>
 *   <li>HEX: {@code #RRGGBB}, {@code &#RRGGBB}, {@code <#RRGGBB>}, {@code &x&R&R&G&G&B&B}</li>
 *   <li>Legacy codes: {@code &0-9a-f}, {@code &k-o}, {@code &r} (also with the section sign)</li>
 *   <li>MiniMessage: {@code <red>}, {@code <bold>}, {@code <gradient:#FF0000:#0000FF>}, {@code <rainbow>}, ...</li>
 *   <li>Legacy gradient syntax kept for existing configs: {@code &#gradient(RRGGBB:RRGGBB)text&#end-gradient}</li>
 * </ul>
 *
 * <p>Legacy semantics are preserved: a legacy colour code resets active formatting, a legacy
 * format code does not. This class is pure text processing and never touches the Bukkit API,
 * so it is safe to call from any thread (including Folia region threads and async tasks).</p>
 *
 * <p>Do not pass untrusted player input to the formatting methods; run it through
 * {@link #escape(String)} first, otherwise players can inject MiniMessage tags.</p>
 */
public final class ColorUtils {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private static final Pattern LEGACY_GRADIENT = Pattern.compile(
            "[&\u00a7]#gradient\\(([0-9a-fA-F]{6}):([0-9a-fA-F]{6})\\)(.+?)[&\u00a7]#end-gradient");

    private static final String HEX_DIGITS = "0123456789abcdefABCDEF";

    private static final int CACHE_LIMIT = 2048;
    private static final int CACHE_MAX_KEY_LENGTH = 512;
    private static final ConcurrentHashMap<String, String> LEGACY_CACHE = new ConcurrentHashMap<>();

    private ColorUtils() {
    }

    /**
     * Converts any supported format to a legacy section-sign string (HEX is emitted as
     * {@code §x§R§R§G§G§B§B}). Use this only for APIs that still require a {@link String}.
     *
     * @param text the raw text, may be {@code null}
     * @return the coloured text, or an empty string for {@code null}
     */
    public static String color(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (!needsProcessing(text)) {
            return text;
        }
        boolean cacheable = text.length() <= CACHE_MAX_KEY_LENGTH;
        if (cacheable) {
            String cached = LEGACY_CACHE.get(text);
            if (cached != null) {
                return cached;
            }
        }
        String result = LEGACY.serialize(component(text));
        if (cacheable) {
            if (LEGACY_CACHE.size() >= CACHE_LIMIT) {
                LEGACY_CACHE.clear();
            }
            LEGACY_CACHE.put(text, result);
        }
        return result;
    }

    /**
     * Colours every line of a list.
     *
     * @param lines the raw lines, may be {@code null}
     * @return a new mutable list of coloured lines, never {@code null}
     */
    public static List<String> color(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(color(line));
        }
        return out;
    }

    /**
     * Parses any supported format into an Adventure component.
     *
     * @param text the raw text, may be {@code null}
     * @return the component, or {@link Component#empty()} for {@code null}
     */
    public static Component component(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        if (!needsProcessing(text)) {
            return Component.text(text);
        }
        try {
            return MINI.deserialize(toMiniMessage(text));
        } catch (RuntimeException ex) {
            return Component.text(stripFallback(text));
        }
    }

    /**
     * Parses every line of a list into components.
     *
     * @param lines the raw lines, may be {@code null}
     * @return a new mutable list of components, never {@code null}
     */
    public static List<Component> components(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return new ArrayList<>();
        }
        List<Component> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(component(line));
        }
        return out;
    }

    /**
     * Removes every colour and formatting code (legacy, HEX and MiniMessage tags).
     *
     * @param text the raw or already coloured text, may be {@code null}
     * @return plain text, or an empty string for {@code null}
     */
    public static String stripColors(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (!needsProcessing(text)) {
            return text;
        }
        return PLAIN.serialize(component(text));
    }

    /**
     * Converts a component to plain text.
     *
     * @param component the component, may be {@code null}
     * @return plain text, never {@code null}
     */
    public static String stripColors(Component component) {
        return component == null ? "" : PLAIN.serialize(component);
    }

    /**
     * Escapes MiniMessage tags in untrusted text so that it is displayed literally.
     * Legacy {@code &} codes in the text are not affected, strip them separately if needed.
     *
     * @param text untrusted text, may be {@code null}
     * @return text that is safe to embed in a formatted string
     */
    public static String escape(String text) {
        return text == null ? "" : MINI.escapeTags(text);
    }

    private static boolean needsProcessing(String text) {
        for (int i = 0, n = text.length(); i < n; i++) {
            char c = text.charAt(i);
            if (c == '&' || c == '\u00a7' || c == '<' || c == '#') {
                return true;
            }
        }
        return false;
    }

    private static String stripFallback(String text) {
        return text.replaceAll("[&\u00a7][0-9a-fA-FklmnorKLMNOR]", "")
                .replaceAll("[&\u00a7]?#[0-9a-fA-F]{6}", "")
                .replaceAll("</?[a-zA-Z_#:0-9.,!?-]+>", "");
    }

    /** Translates legacy, HEX and custom-gradient syntax into MiniMessage tags. */
    private static String toMiniMessage(String text) {
        Matcher gradient = LEGACY_GRADIENT.matcher(text);
        if (gradient.find()) {
            text = gradient.replaceAll(m -> "<gradient:#" + m.group(1) + ":#" + m.group(2) + ">"
                    + Matcher.quoteReplacement(m.group(3)) + "</gradient>");
        }
        StringBuilder out = new StringBuilder(text.length() + 16);
        int n = text.length();
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if ((c == '&' || c == '\u00a7') && i + 1 < n) {
                char next = text.charAt(i + 1);
                if (next == '#' && isHex(text, i + 2, 6)) {
                    appendHex(out, text.substring(i + 2, i + 8));
                    i += 8;
                    continue;
                }
                if ((next == 'x' || next == 'X') && isRepeatedHex(text, i + 2)) {
                    StringBuilder hex = new StringBuilder(6);
                    for (int k = 0; k < 6; k++) {
                        hex.append(text.charAt(i + 3 + k * 2));
                    }
                    appendHex(out, hex.toString());
                    i += 14;
                    continue;
                }
                String tag = legacyTag(Character.toLowerCase(next));
                if (tag != null) {
                    if (isColorCode(Character.toLowerCase(next))) {
                        out.append("<reset>");
                    }
                    out.append(tag);
                    i += 2;
                    continue;
                }
            } else if (c == '#' && isHex(text, i + 1, 6) && isBareHexBoundary(text, i)) {
                appendHex(out, text.substring(i + 1, i + 7));
                i += 7;
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static void appendHex(StringBuilder out, String hex) {
        out.append("<reset><#").append(hex).append('>');
    }

    private static boolean isHex(String text, int start, int length) {
        if (start + length > text.length()) {
            return false;
        }
        for (int i = start; i < start + length; i++) {
            if (HEX_DIGITS.indexOf(text.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isRepeatedHex(String text, int start) {
        if (start + 12 > text.length()) {
            return false;
        }
        for (int k = 0; k < 6; k++) {
            char marker = text.charAt(start + k * 2);
            if (marker != '&' && marker != '\u00a7') {
                return false;
            }
            if (HEX_DIGITS.indexOf(text.charAt(start + k * 2 + 1)) < 0) {
                return false;
            }
        }
        return true;
    }

    /** A bare {@code #RRGGBB} must not be part of a longer token, an entity or an existing tag. */
    private static boolean isBareHexBoundary(String text, int hashIndex) {
        if (hashIndex > 0) {
            char before = text.charAt(hashIndex - 1);
            if (Character.isLetterOrDigit(before) || before == '<' || before == ':' || before == '&'
                    || before == '\u00a7' || before == '/') {
                return false;
            }
        }
        int end = hashIndex + 7;
        return end >= text.length() || HEX_DIGITS.indexOf(text.charAt(end)) < 0
                && !Character.isLetterOrDigit(text.charAt(end));
    }

    private static boolean isColorCode(char code) {
        return (code >= '0' && code <= '9') || (code >= 'a' && code <= 'f');
    }

    private static String legacyTag(char code) {
        switch (code) {
            case '0': return "<black>";
            case '1': return "<dark_blue>";
            case '2': return "<dark_green>";
            case '3': return "<dark_aqua>";
            case '4': return "<dark_red>";
            case '5': return "<dark_purple>";
            case '6': return "<gold>";
            case '7': return "<gray>";
            case '8': return "<dark_gray>";
            case '9': return "<blue>";
            case 'a': return "<green>";
            case 'b': return "<aqua>";
            case 'c': return "<red>";
            case 'd': return "<light_purple>";
            case 'e': return "<yellow>";
            case 'f': return "<white>";
            case 'k': return "<obfuscated>";
            case 'l': return "<bold>";
            case 'm': return "<strikethrough>";
            case 'n': return "<underlined>";
            case 'o': return "<italic>";
            case 'r': return "<reset>";
            default: return null;
        }
    }
}
