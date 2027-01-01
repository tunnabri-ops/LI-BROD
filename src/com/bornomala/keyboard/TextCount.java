package com.bornomala.keyboard;

/**
 * Word / character / sentence counting for the writing tools panel.
 * Counts Unicode code points (not UTF-16 units) so emoji and Bangla
 * conjuncts are not double-counted as characters. Sentence endings
 * include the Bangla danda (।) alongside . ! and ?. Pure Java so it
 * can be unit-tested on a desktop JVM.
 */
public final class TextCount {

    private TextCount() { }

    /** Number of Unicode code points, spaces included. */
    public static int characters(String s) {
        if (s == null) return 0;
        return s.codePointCount(0, s.length());
    }

    /** Number of code points excluding whitespace. */
    public static int charactersNoSpaces(String s) {
        if (s == null) return 0;
        int count = 0;
        for (int i = 0; i < s.length();) {
            int cp = s.codePointAt(i);
            if (!Character.isWhitespace(cp)) count++;
            i += Character.charCount(cp);
        }
        return count;
    }

    /** Whitespace-separated words; empty text counts as zero. */
    public static int words(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.length() == 0) return 0;
        return t.split("\\s+").length;
    }

    /**
     * Sentences: runs of text ending in . ! ? or ।. A trailing run
     * with no terminator still counts as one sentence when it contains
     * a letter or digit, so "hello" is 1 and "" is 0.
     */
    public static int sentences(String s) {
        if (s == null) return 0;
        int count = 0;
        boolean hasContent = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == '\u0964') {
                if (hasContent) {
                    count++;
                    hasContent = false;
                }
            } else if (Character.isLetterOrDigit(c)) {
                hasContent = true;
            }
        }
        if (hasContent) count++;
        return count;
    }

    /** Rough reading time in whole seconds at 200 words per minute. */
    public static int readingSeconds(String s) {
        int w = words(s);
        if (w == 0) return 0;
        return Math.max(1, (int) Math.round(w * 60.0 / 200.0));
    }
}
