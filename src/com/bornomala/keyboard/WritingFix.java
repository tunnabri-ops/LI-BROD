package com.bornomala.keyboard;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Local, rule-based writing correction. There is no cloud AI here: this
 * fixes capitalisation, spacing, punctuation, repeated words and a list of
 * common English/Bangla typos, and can shorten or expand text with
 * deterministic rewrites. It is labelled honestly in the UI as
 * "Writing fix (on-device)".
 *
 * Pure Java so it can be unit-tested on a desktop JVM.
 */
public final class WritingFix {

    private WritingFix() { }

    private static final Map<String, String> TYPOS = new LinkedHashMap<String, String>();
    static {
        // English
        TYPOS.put("teh", "the"); TYPOS.put("recieve", "receive");
        TYPOS.put("adress", "address"); TYPOS.put("seperate", "separate");
        TYPOS.put("definately", "definitely"); TYPOS.put("goverment", "government");
        TYPOS.put("enviroment", "environment"); TYPOS.put("occured", "occurred");
        TYPOS.put("untill", "until"); TYPOS.put("wich", "which");
        TYPOS.put("thier", "their"); TYPOS.put("freind", "friend");
        TYPOS.put("langauge", "language"); TYPOS.put("keybord", "keyboard");
        TYPOS.put("mobail", "mobile"); TYPOS.put("tommorow", "tomorrow");
        TYPOS.put("yestarday", "yesterday"); TYPOS.put("becouse", "because");
        TYPOS.put("becuase", "because"); TYPOS.put("writting", "writing");
        TYPOS.put("comming", "coming"); TYPOS.put("goverment", "government");
        TYPOS.put("bangladash", "Bangladesh"); TYPOS.put("banglasesh", "Bangladesh");
        TYPOS.put("dont", "don't"); TYPOS.put("cant", "can't");
        TYPOS.put("wont", "won't"); TYPOS.put("didnt", "didn't");
        TYPOS.put("doesnt", "doesn't"); TYPOS.put("isnt", "isn't");
        TYPOS.put("arent", "aren't"); TYPOS.put("havent", "haven't");
        TYPOS.put("im", "I'm"); TYPOS.put("ive", "I've");
        TYPOS.put("thats", "that's"); TYPOS.put("whats", "what's");
        TYPOS.put("lets", "let's"); TYPOS.put("pls", "please");
        TYPOS.put("plz", "please"); TYPOS.put("thnx", "thanks");
        TYPOS.put("tnx", "thanks"); TYPOS.put("u", "you");
        TYPOS.put("ur", "your"); TYPOS.put("msg", "message");
        TYPOS.put("btw", "by the way");
        // Bangla common misspellings
        TYPOS.put("তুমাকে", "তোমাকে"); TYPOS.put("আমাকেে", "আমাকে");
        TYPOS.put("ভাল আছি", "ভালো আছি"); TYPOS.put("ভাল আছেন", "ভালো আছেন");
        TYPOS.put("ভাল আছো", "ভালো আছো"); TYPOS.put("কেমন আছ", "কেমন আছো");
        TYPOS.put("ইনশাল্লাহ", "ইনশাআল্লাহ"); TYPOS.put("আলহামদুলিল্লা", "আলহামদুলিল্লাহ");
        TYPOS.put("আসসালামুআলাইকুম", "আসসালামু আলাইকুম");
        TYPOS.put("ধন্যবাদ।।", "ধন্যবাদ।"); TYPOS.put("করতেছি", "করছি");
        TYPOS.put("যাইতেছি", "যাচ্ছি"); TYPOS.put("খাইতেছি", "খাচ্ছি");
        TYPOS.put("বাংলাদেস", "বাংলাদেশ"); TYPOS.put("ঢাকায়ে", "ঢাকায়");
        TYPOS.put("স্কুলেে", "স্কুলে"); TYPOS.put("বাসায়ে", "বাসায়");
    }

    private static String applyTypos(String text) {
        for (Map.Entry<String, String> e : TYPOS.entrySet()) {
            String from = e.getKey();
            // Multi-word / Bangla entries: plain replacement.
            if (from.contains(" ") || from.charAt(0) > 127) {
                text = text.replace(from, e.getValue());
            } else {
                Pattern p = Pattern.compile("(?i)\\b" + Pattern.quote(from) + "\\b");
                Matcher m = p.matcher(text);
                StringBuffer sb = new StringBuffer();
                while (m.find()) {
                    String found = m.group();
                    String repl = e.getValue();
                    if (Character.isUpperCase(found.charAt(0))
                            && Character.isLowerCase(repl.charAt(0))) {
                        repl = Character.toUpperCase(repl.charAt(0)) + repl.substring(1);
                    }
                    m.appendReplacement(sb, Matcher.quoteReplacement(repl));
                }
                m.appendTail(sb);
                text = sb.toString();
            }
        }
        return text;
    }

    /** Fix spacing, punctuation, capitalisation and common typos. */
    public static String fix(String input) {
        if (input == null) return "";
        String t = input.trim();
        if (t.length() == 0) return t;

        t = applyTypos(t);

        // Collapse repeated spaces / blank lines.
        t = t.replaceAll("[ \\t]+", " ");
        t = t.replaceAll("\\n{3,}", "\n\n");
        // No space before punctuation, one space after.
        t = t.replaceAll("\\s+([,.!?;:।])", "$1");
        t = t.replaceAll("([,.!?;:।])([^\\s\\d\"')\\]])", "$1 $2");
        // Repeated punctuation: "!!!" -> "!", "..." stays as ellipsis.
        t = t.replaceAll("!{2,}", "!").replaceAll("\\?{2,}", "?");
        t = t.replaceAll("।{2,}", "।");
        // Repeated word: "the the" -> "the" (case-insensitive, Latin + Bangla).
        t = t.replaceAll("(?i)\\b(\\S+)\\s+\\1\\b", "$1");
        // Standalone "i" -> "I".
        t = t.replaceAll("\\bi\\b", "I");
        // Capitalise sentence starts (Latin letters).
        StringBuilder sb = new StringBuilder(t);
        boolean capNext = true;
        for (int i = 0; i < sb.length(); i++) {
            char ch = sb.charAt(i);
            if (capNext && ch >= 'a' && ch <= 'z') {
                sb.setCharAt(i, Character.toUpperCase(ch));
                capNext = false;
            } else if (ch == '.' || ch == '!' || ch == '?' || ch == '।' || ch == '\n') {
                capNext = true;
            } else if (!Character.isWhitespace(ch)) {
                capNext = false;
            }
        }
        t = sb.toString().trim();
        // Ensure a final full stop for a plain statement sentence.
        if (t.length() > 2 && Character.isLetter(t.charAt(t.length() - 1))) {
            char last = t.charAt(t.length() - 1);
            boolean bangla = last >= '\u0980' && last <= '\u09FF';
            t = t + (bangla ? "।" : ".");
        }
        return t;
    }

    private static final String[][] SHORTEN = {
        {"in order to", "to"}, {"due to the fact that", "because"},
        {"at this point in time", "now"}, {"in the event that", "if"},
        {"a large number of", "many"}, {"is able to", "can"},
        {"are able to", "can"}, {"has the ability to", "can"},
        {"in spite of the fact that", "although"},
        {"with regard to", "about"}, {"in relation to", "about"},
        {"for the purpose of", "for"}, {"in the near future", "soon"},
        {"each and every", "each"}, {"first and foremost", "first"},
        {"আসলে বলতে গেলে", ""}, {"মানে হচ্ছে", ""},
    };

    private static final String[] FILLERS = {
        "very", "really", "just", "actually", "basically", "literally",
        "simply", "quite", "rather", "somewhat", "আসলে", "মানে"
    };

    /** Shorter version: drop filler words and wordy phrases, then fix. */
    public static String shorter(String input) {
        if (input == null) return "";
        String t = " " + input.trim() + " ";
        for (String[] pair : SHORTEN) {
            t = t.replaceAll("(?i)" + Pattern.quote(pair[0]), pair[1]);
        }
        for (String f : FILLERS) {
            if (f.charAt(0) > 127) {
                t = t.replace(" " + f + " ", " ");
            } else {
                t = t.replaceAll("(?i)\\s" + f + "\\s", " ");
            }
        }
        return fix(t.trim());
    }

    private static final String[][] EXPAND = {
        {"e.g.", "for example"}, {"i.e.", "that is"}, {"etc.", "and so on"},
        {"pls", "please"}, {"plz", "please"}, {"thanks", "thank you very much"},
        {"ok", "okay"}, {"asap", "as soon as possible"},
        {"btw", "by the way"}, {"info", "information"},
        {"ধন্যবাদ", "অনেক ধন্যবাদ"},
    };

    /**
     * Longer / more polite version: expand abbreviations and contractions
     * and add a polite closing when the text is a request. Deterministic
     * local rewrite — it does not invent new facts.
     */
    public static String longer(String input) {
        if (input == null) return "";
        String t = input.trim();
        for (String[] pair : EXPAND) {
            if (pair[0].charAt(0) > 127) {
                if (!t.contains(pair[1])) t = t.replace(pair[0], pair[1]);
            } else {
                t = t.replaceAll("(?i)\\b" + Pattern.quote(pair[0]) + "\\b", pair[1]);
            }
        }
        t = t.replaceAll("(?i)\\bdon't\\b", "do not")
             .replaceAll("(?i)\\bcan't\\b", "cannot")
             .replaceAll("(?i)\\bwon't\\b", "will not")
             .replaceAll("(?i)\\bI'm\\b", "I am")
             .replaceAll("(?i)\\bit's\\b", "it is")
             .replaceAll("(?i)\\bthat's\\b", "that is");
        t = fix(t);
        String lower = t.toLowerCase();
        boolean bangla = false;
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= '\u0980' && ch <= '\u09FF') { bangla = true; break; }
        }
        if (!bangla && (lower.contains("please") || lower.startsWith("can you")
                || lower.startsWith("could you"))) {
            if (!lower.contains("thank")) {
                t = t + " Thank you for your time and help.";
            }
        }
        if (bangla && (t.contains("দয়া করে") || t.contains("অনুগ্রহ"))) {
            if (!t.contains("ধন্যবাদ")) {
                t = t + " আপনার সাহায্যের জন্য অনেক ধন্যবাদ।";
            }
        }
        return t;
    }
}
