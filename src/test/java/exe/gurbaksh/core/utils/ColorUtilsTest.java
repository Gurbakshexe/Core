package exe.gurbaksh.core.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ColorUtilsTest {
    @Test
    void nullAndEmptyBecomeEmpty() {
        assertEquals("", ColorUtils.color((String)null));
        assertEquals("", ColorUtils.color(""));
        assertEquals("", ColorUtils.stripColors((String)null));
    }

    @Test
    void plainTextIsUnchanged() {
        assertEquals("Hello world", ColorUtils.color("Hello world"));
        assertEquals("Hello world", ColorUtils.stripColors("Hello world"));
    }

    @Test
    void legacyCodesAreStripped() {
        assertEquals("Hello", ColorUtils.stripColors("&aHello"));
        assertEquals("Hello", ColorUtils.stripColors("&l&6Hello"));
    }

    @Test
    void hexFormatsAreStripped() {
        assertEquals("Hi", ColorUtils.stripColors("&#FF0000Hi"));
        assertEquals("Hi", ColorUtils.stripColors("<#00ff00>Hi"));
    }

    @Test
    void miniMessageIsStripped() {
        assertEquals("Hi", ColorUtils.stripColors("<gradient:#ff0000:#0000ff>Hi</gradient>"));
        assertEquals("Hi", ColorUtils.stripColors("<rainbow>Hi</rainbow>"));
    }

    @Test
    void legacyColourProducesSectionCodes() {
        String out = ColorUtils.color("&aHi");
        assertTrue(out.startsWith("§a"), out);
        assertTrue(out.contains("Hi"), out);
    }

    @Test
    void hexColourProducesHexSectionCodes() {
        String out = ColorUtils.color("&#FF0000Hi");
        assertTrue(out.contains("§x"), out);
        assertEquals("Hi", ColorUtils.stripColors(out));
    }
}
