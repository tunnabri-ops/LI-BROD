package com.bornomala.keyboard;

/**
 * Bangla/Latin digit conversion and South-Asian (lakh) grouping for
 * numbers shown by the keyboard tools, e.g. 1234567 -> "12,34,567"
 * or "১২,৩৪,৫৬৭". Pure Java so it can be unit-tested on a desktop JVM.
 */
public final class BanglaNumber {

    private BanglaNumber() { }

    /** Bangla digits (০-৯) in {@code s} become Latin digits (0-9). */
    public static String toLatinDigits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u09E6' && c <= '\u09EF') {
                sb.append((char) ('0' + c - '\u09E6'));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Group an integer with lakh-style commas: the last three digits
     * stay together, then groups of two (1,00,000 not 100,000).
     * A leading minus sign is kept; anything that is not an optional
     * minus followed by digits is returned unchanged.
     */
    public static String groupLakh(String digits) {
        if (digits == null) return "";
        String s = toLatinDigits(digits.trim());
        boolean negative = s.startsWith("-");
        String body = negative ? s.substring(1) : s;
        if (body.length() == 0) return digits;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c < '0' || c > '9') return digits;
        }
        if (body.length() <= 3) return (negative ? "-" : "") + body;
        StringBuilder sb = new StringBuilder();
        String head = body.substring(0, body.length() - 3);
        String tail = body.substring(body.length() - 3);
        int first = head.length() % 2;
        if (first == 1) {
            sb.append(head.charAt(0)).append(',');
        }
        for (int i = first; i < head.length(); i += 2) {
            sb.append(head, i, i + 2).append(',');
        }
        sb.append(tail);
        return (negative ? "-" : "") + sb.toString();
    }

    /** Lakh-grouped number written with Bangla digits. */
    public static String groupLakhBangla(String digits) {
        String grouped = groupLakh(digits);
        StringBuilder sb = new StringBuilder(grouped.length());
        for (int i = 0; i < grouped.length(); i++) {
            char c = grouped.charAt(i);
            if (c >= '0' && c <= '9') sb.append((char) ('\u09E6' + c - '0'));
            else sb.append(c);
        }
        return sb.toString();
    }
}
