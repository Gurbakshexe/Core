package exe.gurbaksh.core.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompactNumberTest {
    @Test
    void smallNumbers() {
        assertEquals("0", CompactNumber.format(0.0));
        assertEquals("999", CompactNumber.format(999.0));
        assertEquals("0.5", CompactNumber.format(0.5));
    }

    @Test
    void suffixes() {
        assertEquals("1k", CompactNumber.format(1000.0));
        assertEquals("1.5k", CompactNumber.format(1500.0));
        assertEquals("2.5m", CompactNumber.format(2_500_000.0));
    }

    @Test
    void nonFiniteValuesDoNotThrow() {
        assertEquals("NaN", CompactNumber.format(Double.NaN));
        assertEquals("Infinity", CompactNumber.format(Double.POSITIVE_INFINITY));
    }
}
