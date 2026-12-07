package com.bornomala.keyboard;

import java.security.SecureRandom;
import java.util.Calendar;

/**
 * Bangla date, case conversion and password generation.
 * Pure Java so it can be unit-tested.
 */
public final class Tools {

    private Tools() { }

    public static String banglaDigits(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append((char) ('\u09E6' + c - '0'));
            else sb.append(c);
        }
        return sb.toString();
    }

    private static final String[] BN_MONTHS = {
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
    };
    private static final String[] BN_WEEKDAYS = {
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    };
    private static final String[] EN_MONTHS_BN = {
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    };

    // Revised Bengali calendar (Bangladesh): each Bengali month starts on
    // a fixed Gregorian date. {gregorianMonth(1-12), gregorianDay} for
    // Boishakh..Choitro.
    private static final int[][] BN_MONTH_START = {
        {4, 14}, {5, 15}, {6, 15}, {7, 16}, {8, 16}, {9, 16},
        {10, 17}, {11, 16}, {12, 16}, {1, 15}, {2, 14}, {3, 15}
    };

    /** Bengali calendar date for a Gregorian date, e.g. "২৩ অগ্রহায়ণ ১৪৩৩ বঙ্গাব্দ". */
    public static String bengaliDate(Calendar cal) {
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);

        // Find the most recent Bengali month start on or before today,
        // considering month starts in both this and last Gregorian year.
        Calendar today0 = Calendar.getInstance();
        today0.set(year, month - 1, day, 0, 0, 0);
        today0.set(Calendar.MILLISECOND, 0);
        int bnMonth = 0;
        Calendar start = null;
        for (int y = year - 1; y <= year; y++) {
            for (int i = 0; i < 12; i++) {
                Calendar cand = Calendar.getInstance();
                cand.set(y, BN_MONTH_START[i][0] - 1, BN_MONTH_START[i][1], 0, 0, 0);
                cand.set(Calendar.MILLISECOND, 0);
                if (!cand.after(today0)
                        && (start == null || cand.after(start))) {
                    start = cand;
                    bnMonth = i;
                }
            }
        }
        boolean beforeBoishakh = month < 4 || (month == 4 && day < 14);
        int bnYear = beforeBoishakh ? year - 594 : year - 593;
        Calendar today = today0;
        long diffDays = (today.getTimeInMillis() - start.getTimeInMillis())
                / (24L * 60 * 60 * 1000);
        int bnDay = (int) diffDays + 1;
        return banglaDigits(bnDay + " " + BN_MONTHS[bnMonth] + " " + bnYear)
                + " বঙ্গাব্দ";
    }

    /** Gregorian date written in Bangla, e.g. "সোমবার, ৭ ডিসেম্বর ২০২৬". */
    public static String gregorianDateBn(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1; // Sunday = 0
        return BN_WEEKDAYS[dow] + ", " + banglaDigits(
                cal.get(Calendar.DAY_OF_MONTH) + " "
                        + EN_MONTHS_BN[cal.get(Calendar.MONTH)] + " "
                        + cal.get(Calendar.YEAR));
    }

    // ------------------------------------------------------------ case

    public static String upper(String s) { return s == null ? "" : s.toUpperCase(); }
    public static String lower(String s) { return s == null ? "" : s.toLowerCase(); }

    public static String title(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        boolean cap = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                cap = true;
                sb.append(c);
            } else if (cap) {
                sb.append(Character.toUpperCase(c));
                cap = false;
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    public static String sentence(String s) {
        if (s == null) return "";
        String t = s.toLowerCase();
        StringBuilder sb = new StringBuilder(t);
        boolean cap = true;
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (cap && Character.isLetter(c)) {
                sb.setCharAt(i, Character.toUpperCase(c));
                cap = false;
            } else if (c == '.' || c == '!' || c == '?' || c == '।') {
                cap = true;
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ password

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generatePassword(int length, boolean symbols) {
        String lower = "abcdefghijkmnpqrstuvwxyz";
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String digits = "23456789";
        String syms = "!@#$%^&*()-_=+";
        String all = lower + upper + digits + (symbols ? syms : "");
        StringBuilder sb = new StringBuilder();
        // Guarantee at least one of each class.
        sb.append(lower.charAt(RANDOM.nextInt(lower.length())));
        sb.append(upper.charAt(RANDOM.nextInt(upper.length())));
        sb.append(digits.charAt(RANDOM.nextInt(digits.length())));
        if (symbols) sb.append(syms.charAt(RANDOM.nextInt(syms.length())));
        while (sb.length() < length) {
            sb.append(all.charAt(RANDOM.nextInt(all.length())));
        }
        // Shuffle.
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }
}
