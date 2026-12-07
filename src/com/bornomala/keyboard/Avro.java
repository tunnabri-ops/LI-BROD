package com.bornomala.keyboard;

import java.util.HashMap;
import java.util.Map;

/**
 * Avro-style phonetic transliteration: Latin letters typed on a QWERTY
 * layout are converted to Bangla, following the conventions Bangla users
 * already know from Avro Phonetic (ami = আমি, kemon = কেমন, bhalO = ভালো,
 * bangla = বাংলা, T = ট, D = ড, N = ণ, O = ও/ো, I = ঈ/ী, U = ঊ/ূ).
 *
 * Pure Java (no Android imports) so it can be unit-tested on a desktop JVM.
 */
public final class Avro {

    private Avro() { }

    // Multi-letter consonant tokens, longest match first.
    private static final Map<String, String> CONS2 = new HashMap<String, String>();
    private static final Map<Character, String> CONS1 = new HashMap<Character, String>();
    // Independent vowels (word start / after a vowel).
    private static final Map<String, String> VOWEL_IND = new HashMap<String, String>();
    // Dependent vowel signs (kar) after a consonant. Empty = inherent অ.
    private static final Map<String, String> VOWEL_DEP = new HashMap<String, String>();

    static {
        CONS2.put("kh", "খ"); CONS2.put("gh", "ঘ"); CONS2.put("ng", "ঙ");
        CONS2.put("ch", "চ"); CONS2.put("Ch", "ছ"); CONS2.put("jh", "ঝ");
        CONS2.put("Th", "ঠ"); CONS2.put("Dh", "ঢ"); CONS2.put("th", "থ");
        CONS2.put("dh", "ধ"); CONS2.put("ph", "ফ"); CONS2.put("bh", "ভ");
        CONS2.put("sh", "শ"); CONS2.put("Sh", "ষ"); CONS2.put("rh", "ড়");
        CONS2.put("Rh", "ঢ়"); CONS2.put("yh", "য়"); CONS2.put("Ng", "ঙ");
        CONS2.put("kkh", "ক্ষ");

        CONS1.put('k', "ক"); CONS1.put('g', "গ"); CONS1.put('c', "চ");
        CONS1.put('j', "জ"); CONS1.put('T', "ট"); CONS1.put('D', "ড");
        CONS1.put('N', "ণ"); CONS1.put('t', "ত"); CONS1.put('d', "দ");
        CONS1.put('n', "ন"); CONS1.put('p', "প"); CONS1.put('f', "ফ");
        CONS1.put('b', "ব"); CONS1.put('v', "ভ"); CONS1.put('m', "ম");
        CONS1.put('z', "য"); CONS1.put('y', "য়"); CONS1.put('r', "র");
        CONS1.put('l', "ল"); CONS1.put('s', "স"); CONS1.put('S', "শ");
        CONS1.put('h', "হ"); CONS1.put('q', "ক"); CONS1.put('x', "ক্স");
        CONS1.put('w', "ওয়");

        VOWEL_IND.put("a", "আ"); VOWEL_IND.put("A", "আ");
        VOWEL_IND.put("i", "ই"); VOWEL_IND.put("I", "ঈ");
        VOWEL_IND.put("u", "উ"); VOWEL_IND.put("U", "ঊ");
        VOWEL_IND.put("e", "এ"); VOWEL_IND.put("E", "এ");
        VOWEL_IND.put("o", "অ"); VOWEL_IND.put("O", "ও");
        VOWEL_IND.put("oi", "ঐ"); VOWEL_IND.put("ou", "ঔ");
        VOWEL_IND.put("ri", "ঋ");

        VOWEL_DEP.put("a", "া"); VOWEL_DEP.put("A", "া");
        VOWEL_DEP.put("i", "ি"); VOWEL_DEP.put("I", "ী");
        VOWEL_DEP.put("u", "ু"); VOWEL_DEP.put("U", "ূ");
        VOWEL_DEP.put("e", "ে"); VOWEL_DEP.put("E", "ে");
        VOWEL_DEP.put("o", "");  VOWEL_DEP.put("O", "ো");
        VOWEL_DEP.put("oi", "ৈ"); VOWEL_DEP.put("ou", "ৌ");
        VOWEL_DEP.put("ri", "ৃ");
    }

    private static boolean isVowelStart(char c) {
        return "aAiIuUeEoO".indexOf(c) >= 0;
    }

    /** Length of the consonant token starting at i, or 0 if none. */
    private static int consLen(String s, int i, String[] out) {
        if (i + 3 <= s.length()) {
            String t = s.substring(i, i + 3);
            if (CONS2.containsKey(t)) { out[0] = CONS2.get(t); return 3; }
        }
        if (i + 2 <= s.length()) {
            String t = s.substring(i, i + 2);
            // "ri" is the vowel ঋ/ৃ, not র + ি, when it follows a consonant
            // or starts a word; handled by caller before consonant match.
            if (CONS2.containsKey(t)) { out[0] = CONS2.get(t); return 2; }
        }
        String v = CONS1.get(s.charAt(i));
        if (v != null) { out[0] = v; return 1; }
        return 0;
    }

    /** Length of the vowel token starting at i, or 0 if none. */
    private static int vowelLen(String s, int i, String[] out, boolean dependent) {
        if (i + 2 <= s.length()) {
            String t = s.substring(i, i + 2);
            Map<String, String> m = dependent ? VOWEL_DEP : VOWEL_IND;
            if ((t.equals("oi") || t.equals("ou") || t.equals("ri")) && m.containsKey(t)) {
                out[0] = m.get(t);
                return 2;
            }
        }
        char c = s.charAt(i);
        if (isVowelStart(c)) {
            out[0] = (dependent ? VOWEL_DEP : VOWEL_IND).get(String.valueOf(c));
            return 1;
        }
        return 0;
    }

    /**
     * Transliterate one word (letters only; digits and punctuation are
     * passed through, digits become Bangla digits).
     */
    public static String transliterate(String input) {
        if (input == null || input.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        String[] holder = new String[1];
        int i = 0;
        boolean prevConsonant = false; // last emitted token was a bare consonant
        boolean afterFola = false;     // last token was য-ফলা (্য)
        while (i < input.length()) {
            char c = input.charAt(i);

            if (c >= '0' && c <= '9') {
                sb.append((char) ('\u09E6' + (c - '0'))); // ০-৯
                i++;
                prevConsonant = false;
                continue;
            }
            if (c == '`') { // Avro escape: next char literal
                if (i + 1 < input.length()) sb.append(input.charAt(i + 1));
                i += 2;
                prevConsonant = false;
                continue;
            }
            if (c == '^') { sb.append('ঁ'); i++; prevConsonant = false; continue; }
            if (c == ':') { sb.append('ঃ'); i++; prevConsonant = false; continue; }

            // ঋ / ৃ : "ri" right after a consonant is the kar, at word
            // start it is the independent vowel. But "ami"-style words
            // never start a syllable with ri after a vowel sign, and a
            // real র+ি (e.g. "pori" = পরি) must stay পরি, so only treat
            // "rri" as ৃ after a consonant, and bare "ri" at word start
            // as ঋ when followed by a consonant or end of word.
            if (prevConsonant && input.startsWith("rri", i)) {
                sb.append('ৃ');
                i += 3;
                prevConsonant = false;
                continue;
            }

            // Vowel?
            int vlen = vowelLen(input, i, holder, prevConsonant || afterFola);
            // Avoid swallowing "ri" as ঋ in the middle of a word.
            if (vlen == 2 && input.startsWith("ri", i) && sb.length() > 0) {
                vlen = 0;
            }
            if (vlen > 0 && (prevConsonant || afterFola || !isConsonantAt(input, i))) {
                sb.append(holder[0]);
                i += vlen;
                prevConsonant = false;
                afterFola = false;
                continue;
            }

            // য-ফলা: y right after a consonant is ্য (dhonnybad = ধন্যবাদ),
            // not য়.
            if (prevConsonant && c == 'y') {
                sb.append("্য");
                i++;
                prevConsonant = false;
                afterFola = true; // following vowel takes its kar, but a
                                  // following consonant takes no hasant
                continue;
            }

            // Consonant?
            int clen = consLen(input, i, holder);
            if (clen > 0) {
                String cons = holder[0];
                int next = i + clen;
                // "ng" before another consonant or at word end after a
                // vowel sign is ং (bangla = বাংলা), but "ng" starting a
                // syllable with its own vowel is ঙ (anga... handled by
                // lookahead: ng + vowel = ঙ).
                boolean ngAsAnusvara = false;
                if (input.startsWith("ng", i) || input.startsWith("Ng", i)) {
                    boolean nextIsVowel = next < input.length()
                            && isVowelStart(input.charAt(next));
                    if (!nextIsVowel && sb.length() > 0) ngAsAnusvara = true;
                }
                if (prevConsonant) {
                    // Consonant cluster: previous consonant takes hasant,
                    // unless this is ং which attaches directly.
                    if (!ngAsAnusvara) sb.append('্');
                }
                sb.append(ngAsAnusvara ? "ং" : cons);
                i = next;
                prevConsonant = !ngAsAnusvara;
                afterFola = false;
                continue;
            }

            // Unknown character: pass through.
            sb.append(c);
            i++;
            prevConsonant = false;
        }
        return sb.toString();
    }

    private static boolean isConsonantAt(String s, int i) {
        String[] h = new String[1];
        return consLen(s, i, h) > 0;
    }
}
