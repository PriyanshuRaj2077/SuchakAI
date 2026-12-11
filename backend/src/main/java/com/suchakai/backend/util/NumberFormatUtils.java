package com.suchakai.backend.util;

/**
 * Shared Indian numbering system formatting utility (lakhs/crores 2-2-3 grouping).
 */
public final class NumberFormatUtils {

    private NumberFormatUtils() {
    }

    public static String formatIndianNumber(int value) {
        if (value < 0) {
            return "-" + formatIndianNumber(-value);
        }
        String digits = Integer.toString(value);
        int len = digits.length();
        if (len <= 3) {
            return digits;
        }
        StringBuilder sb = new StringBuilder();
        int firstGroup = len - 3;
        for (int i = 0; i < firstGroup; i++) {
            sb.append(digits.charAt(i));
            int remaining = firstGroup - 1 - i;
            if (remaining > 0 && remaining % 2 == 0) {
                sb.append(',');
            }
        }
        sb.append(',').append(digits, firstGroup, len);
        return sb.toString();
    }
}
