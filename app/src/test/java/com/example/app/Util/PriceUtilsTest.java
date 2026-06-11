package com.example.app.Util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Unit tests for {@link PriceUtils} discount + formatting helpers. These touch
 * only String/Math/Locale, so they run as plain host JVM tests.
 */
public class PriceUtilsTest {

    @Test
    public void noBadgeWhenThereIsNoDiscount() {
        // old_price absent (0) or not above current price ⇒ no badge.
        assertEquals("", PriceUtils.discountBadge(100.0, 0.0));
        assertEquals("", PriceUtils.discountBadge(100.0, 100.0));
        assertEquals("", PriceUtils.discountBadge(100.0, 80.0));
    }

    @Test
    public void computesDiscountPercentage() {
        assertEquals("-20%", PriceUtils.discountBadge(80.0, 100.0));
        assertEquals("-50%", PriceUtils.discountBadge(100.0, 200.0));
    }

    @Test
    public void formatsVndWithThousandsGroupingAndSuffix() {
        assertEquals("1.234.567₫", PriceUtils.format(1234567.0));
        assertEquals("0₫", PriceUtils.format(0.0));
    }
}
