package com.harvestlink.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UtilTest {
    @Test
    public void parse_validNumber() {
        assertEquals(12.5, Util.parse("12.5"), 0.001);
    }

    @Test
    public void parse_invalidTextReturnsMinusOne() {
        assertEquals(-1, Util.parse("abc"), 0.001);
        assertEquals(-1, Util.parse(""), 0.001);
    }

    @Test
    public void total_multipliesKgByPrice() {
        assertEquals(400.0, Util.total(10, 40), 0.001);
    }

    @Test
    public void plain_dropsTrailingZero() {
        assertEquals("50", Util.plain(50.0));
        assertEquals("12.5", Util.plain(12.5));
    }

    @Test
    public void peso_formatsTwoDecimals() {
        assertEquals("\u20B140.00", Util.peso(40));
    }
}
