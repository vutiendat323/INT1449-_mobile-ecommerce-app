package com.example.app.Util;

import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.text.style.SuperscriptSpan;

import java.util.Locale;

/**
 * Centralised price formatting — use these methods everywhere to ensure
 * consistent VND ("1.234₫") display across adapters and fragments.
 *
 * VND has no sub-unit, so amounts are rounded to whole đồng and grouped with
 * "." as the Vietnamese thousands separator. The currency symbol "₫" is a
 * suffix (đúng quy ước Việt Nam), unlike the previous "$" prefix.
 */
public final class PriceUtils {

    private PriceUtils() {}

    private static final String CURRENCY = "₫";

    /** Group thousands with ".": 1234567 -> "1.234.567". */
    private static String grouped(double price) {
        return String.format(Locale.US, "%,.0f", price).replace(',', '.');
    }

    /**
     * Plain string: "1.234₫"
     * Use for TextViews that don't need a styled currency symbol.
     */
    public static String format(double price) {
        return grouped(price) + CURRENCY;
    }

    /**
     * SpannableString with a small superscript "₫" suffix.
     * Use for prominent price displays (cart, product card, checkout total).
     */
    public static SpannableString formatSpannable(double price) {
        String number = grouped(price);
        String text = number + CURRENCY;
        SpannableString ss = new SpannableString(text);
        // Stylize only the trailing "₫" symbol (after the number).
        ss.setSpan(new RelativeSizeSpan(0.65f), number.length(), text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new SuperscriptSpan(),       number.length(), text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ss;
    }

    /**
     * Plain string with discount badge: "-30%" if old_price > price, else "".
     */
    public static String discountBadge(double price, double oldPrice) {
        if (oldPrice <= 0 || oldPrice <= price) return "";
        int pct = (int) Math.round((1.0 - price / oldPrice) * 100);
        return "-" + pct + "%";
    }
}
