package com.bornomala.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Keyboard layouts. A Key has a label, an output string (what gets typed)
 * or an action code, a relative width weight, and an optional long-press
 * alternative output.
 */
public final class Layouts {

    private Layouts() { }

    public static final int ACT_NONE = 0;
    public static final int ACT_SHIFT = 1;
    public static final int ACT_BACKSPACE = 2;
    public static final int ACT_ENTER = 3;
    public static final int ACT_SPACE = 4;
    public static final int ACT_LANG = 5;
    public static final int ACT_SYMBOLS = 6;
    public static final int ACT_ALPHA = 7;
    public static final int ACT_EMOJI = 8;

    public static final class Key {
        public String label;
        public String output;     // text to insert (null for action keys)
        public String alt;        // long-press output, may be null
        public int action = ACT_NONE;
        public float weight = 1f;
        public boolean special;   // drawn with the special-key colour
        public boolean accent;    // drawn with the accent colour (enter)
        // Bounds, filled in by KeyboardView during layout.
        public float left, top, right, bottom;

        Key(String label, String output) {
            this.label = label;
            this.output = output;
        }

        Key(String label, String output, String alt) {
            this.label = label;
            this.output = output;
            this.alt = alt;
        }

        static Key action(String label, int action, float weight, boolean special) {
            Key k = new Key(label, null);
            k.action = action;
            k.weight = weight;
            k.special = special;
            return k;
        }

        boolean contains(float x, float y) {
            return x >= left && x < right && y >= top && y < bottom;
        }
    }

    private static List<Key> row(String labels, String alts) {
        List<Key> r = new ArrayList<Key>();
        String[] ls = labels.split(" ");
        String[] as = alts == null ? null : alts.split(" ");
        for (int i = 0; i < ls.length; i++) {
            String alt = (as != null && i < as.length && !as[i].equals("-")) ? as[i] : null;
            r.add(new Key(ls[i], ls[i], alt));
        }
        return r;
    }

    private static List<Key> bottomRow(String langLabel, String spaceLabel,
                                       String punct, String punctAlt, boolean symbols) {
        List<Key> r = new ArrayList<Key>();
        r.add(Key.action(symbols ? "ABC" : "?123",
                symbols ? ACT_ALPHA : ACT_SYMBOLS, 1.4f, true));
        r.add(Key.action("😊", ACT_EMOJI, 1.0f, true));
        r.add(Key.action(langLabel, ACT_LANG, 1.2f, true));
        Key space = Key.action(spaceLabel, ACT_SPACE, 4.2f, false);
        r.add(space);
        r.add(new Key(punct, punct, punctAlt));
        Key enter = Key.action("↵", ACT_ENTER, 1.6f, true);
        enter.accent = true;
        r.add(enter);
        return r;
    }

    private static Key shiftKey(String label) {
        return Key.action(label, ACT_SHIFT, 1.5f, true);
    }

    private static Key backspaceKey() {
        return Key.action("⌫", ACT_BACKSPACE, 1.5f, true);
    }

    /** English QWERTY. {@code caps} renders letter labels in upper case. */
    public static List<List<Key>> english(boolean numberRow, boolean caps) {
        List<List<Key>> rows = new ArrayList<List<Key>>();
        if (numberRow) rows.add(row("1 2 3 4 5 6 7 8 9 0", null));
        String top = caps ? "Q W E R T Y U I O P" : "q w e r t y u i o p";
        rows.add(row(top, "! @ # $ % ^ & * ( )"));
        String mid = caps ? "A S D F G H J K L" : "a s d f g h j k l";
        List<Key> midRow = row(mid, "- _ = + [ ] { } ;");
        // Pad the middle row so keys stay centred like a real keyboard.
        midRow.add(0, spacer(0.5f));
        midRow.add(spacer(0.5f));
        rows.add(midRow);
        String bot = caps ? "Z X C V B N M" : "z x c v b n m";
        List<Key> botRow = new ArrayList<Key>();
        botRow.add(shiftKey(caps ? "⇪" : "⇧"));
        botRow.addAll(row(bot, ": ' \" < > / ?"));
        botRow.add(backspaceKey());
        rows.add(botRow);
        rows.add(bottomRow("বাং", "English", ".", ",", false));
        return rows;
    }

    private static Key spacer(float w) {
        Key k = new Key("", null);
        k.weight = w;
        k.action = ACT_NONE;
        return k;
    }

    /**
     * Direct Bangla layout: vowel signs (kar) on the top letter row,
     * consonants grouped in Bengali alphabetical order below. Long-press a
     * kar key for the independent vowel; long-press consonants for ঙ ঞ ণ
     * ড় ঢ় য় ক্ষ জ্ঞ. Shift shows ং ঃ ঁ ্ অ and punctuation.
     */
    public static List<List<Key>> banglaDirect(boolean numberRow, boolean shifted) {
        List<List<Key>> rows = new ArrayList<List<Key>>();
        if (numberRow) rows.add(row("১ ২ ৩ ৪ ৫ ৬ ৭ ৮ ৯ ০", "1 2 3 4 5 6 7 8 9 0"));
        if (!shifted) {
            rows.add(row("া ি ী ু ূ ৃ ে ৈ ো ৌ", "আ ই ঈ উ ঊ ঋ এ ঐ ও ঔ"));
        } else {
            rows.add(row("অ ং ঃ ঁ ্ আ ই উ এ ও", "ঔ - - - - ঈ ঊ ঋ ঐ ঔ"));
        }
        rows.add(row("ক খ গ ঘ চ ছ জ ঝ ট ঠ", "ক্ষ - - ঙ - - জ্ঞ ঞ - ণ"));
        rows.add(row("ড ঢ ত থ দ ধ ন প ফ ব", "ড় ঢ় - - - - - - - ভ"));
        List<Key> botRow = new ArrayList<Key>();
        botRow.add(shiftKey(shifted ? "⇪" : "⇧"));
        botRow.addAll(row("ভ ম য র ল শ ষ স হ", "- - য় ড় - - - - -"));
        botRow.add(backspaceKey());
        rows.add(botRow);
        rows.add(bottomRow("EN", "বাংলা", "।", ",", false));
        return rows;
    }

    /** Avro phonetic: QWERTY keys, typed letters become Bangla. */
    public static List<List<Key>> banglaAvro(boolean numberRow, boolean caps) {
        List<List<Key>> rows = new ArrayList<List<Key>>();
        if (numberRow) {
            List<Key> nums = new ArrayList<Key>();
            String bn = "১২৩৪৫৬৭৮৯০";
            String en = "1234567890";
            for (int i = 0; i < 10; i++) {
                // Label Bangla digit, output Latin digit so the composing
                // word transliterates it; long-press gives Latin digit too.
                nums.add(new Key(String.valueOf(bn.charAt(i)),
                        String.valueOf(en.charAt(i))));
            }
            rows.add(nums);
        }
        String top = caps ? "Q W E R T Y U I O P" : "q w e r t y u i o p";
        rows.add(row(top, "! @ # $ % ^ & * ( )"));
        String mid = caps ? "A S D F G H J K L" : "a s d f g h j k l";
        List<Key> midRow = row(mid, "- _ = + [ ] { } ;");
        midRow.add(0, spacer(0.5f));
        midRow.add(spacer(0.5f));
        rows.add(midRow);
        String bot = caps ? "Z X C V B N M" : "z x c v b n m";
        List<Key> botRow = new ArrayList<Key>();
        botRow.add(shiftKey(caps ? "⇪" : "⇧"));
        botRow.addAll(row(bot, ": ' \" < > / ?"));
        botRow.add(backspaceKey());
        rows.add(botRow);
        rows.add(bottomRow("EN", "বাংলা · Avro", "।", ",", false));
        return rows;
    }

    /** Symbols page, shared by both languages. */
    public static List<List<Key>> symbols(boolean bangla) {
        List<List<Key>> rows = new ArrayList<List<Key>>();
        rows.add(row(bangla ? "১ ২ ৩ ৪ ৫ ৬ ৭ ৮ ৯ ০" : "1 2 3 4 5 6 7 8 9 0", null));
        rows.add(row("! @ # $ % ^ & * ( )", null));
        rows.add(row("- _ = + [ ] { } ; :", null));
        List<Key> botRow = new ArrayList<Key>();
        botRow.add(Key.action("~", ACT_NONE, 1.5f, true));
        botRow.get(0).output = "~";
        botRow.get(0).alt = "`";
        botRow.addAll(row("' \" < > / ? , .", null));
        botRow.add(backspaceKey());
        rows.add(botRow);
        rows.add(bottomRow(bangla ? "EN" : "বাং",
                bangla ? "বাংলা" : "English", bangla ? "।" : ".", ",", true));
        return rows;
    }

    /** Numeric pad for number / phone fields. */
    public static List<List<Key>> numeric(boolean phone) {
        List<List<Key>> rows = new ArrayList<List<Key>>();
        rows.add(row("1 2 3", phone ? "- - -" : "- - -"));
        rows.add(row("4 5 6", null));
        rows.add(row("7 8 9", null));
        List<Key> last = new ArrayList<Key>();
        last.add(new Key(phone ? "+" : ".", phone ? "+" : ".", phone ? "*" : ","));
        last.add(new Key("0", "0", phone ? "#" : null));
        last.add(backspaceKey());
        rows.add(last);
        List<Key> bottom = new ArrayList<Key>();
        bottom.add(Key.action("ABC", ACT_ALPHA, 1.4f, true));
        bottom.add(Key.action(" ", ACT_SPACE, 3.0f, false));
        Key enter = Key.action("↵", ACT_ENTER, 1.6f, true);
        enter.accent = true;
        bottom.add(enter);
        rows.add(bottom);
        return rows;
    }
}
