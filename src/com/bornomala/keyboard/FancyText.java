package com.bornomala.keyboard;

/**
 * Fancy font styles using Unicode mathematical / enclosed alphabets.
 * Works for Latin letters and digits; Bangla characters pass through
 * unchanged (Unicode has no fancy Bangla alphabet variants).
 * Pure Java so it can be unit-tested.
 */
public final class FancyText {

    private FancyText() { }

    public static final String[] STYLE_NAMES = {
        "𝐁𝐨𝐥𝐝", "𝐼𝑡𝑎𝑙𝑖𝑐", "𝑩𝒐𝒍𝒅 𝑰𝒕𝒂𝒍𝒊𝒄", "𝕄𝕠𝕟𝕠𝕤𝕡𝕒𝕔𝕖",
        "𝔻𝕠𝕦𝕓𝕝𝕖", "𝒮𝒸𝓇𝒾𝓅𝓉", "𝔉𝔯𝔞𝔨𝔱𝔲𝔯", "Ⓒⓘⓡⓒⓛⓔⓓ",
        "Ｆｕｌｌｗｉｄｔｈ", "Sᴍᴀʟʟ Cᴀᴘs", "🅱🅾🆇🅴🅳", "uʍop ǝpısdn"
    };

    // Mathematical alphanumeric ranges: [upperStart, lowerStart, digitStart]
    // -1 means the range does not exist for that style.
    private static final int[][] RANGES = {
        {0x1D400, 0x1D41A, 0x1D7CE}, // bold
        {0x1D434, 0x1D44E, -1},      // italic (h is U+210E, handled below)
        {0x1D468, 0x1D482, -1},      // bold italic
        {0x1D670, 0x1D68A, 0x1D7F6}, // monospace
        {0x1D538, 0x1D552, 0x1D7D8}, // double-struck (some letters in BMP)
        {0x1D49C, 0x1D4B6, -1},      // script (several letters in BMP)
        {0x1D504, 0x1D51E, -1},      // fraktur (some letters in BMP)
    };

    // Letters whose mathematical form lives in the BMP letterlike block.
    private static int bmpException(int style, char c) {
        if (style == 1 && c == 'h') return 0x210E;
        if (style == 4) { // double-struck
            switch (c) {
                case 'C': return 0x2102; case 'H': return 0x210D;
                case 'N': return 0x2115; case 'P': return 0x2119;
                case 'Q': return 0x211A; case 'R': return 0x211D;
                case 'Z': return 0x2124; default: return -1;
            }
        }
        if (style == 5) { // script
            switch (c) {
                case 'B': return 0x212C; case 'E': return 0x2130;
                case 'F': return 0x2131; case 'H': return 0x210B;
                case 'I': return 0x2110; case 'L': return 0x2112;
                case 'M': return 0x2133; case 'R': return 0x211B;
                case 'e': return 0x212F; case 'g': return 0x210A;
                case 'o': return 0x2134; default: return -1;
            }
        }
        if (style == 6) { // fraktur
            switch (c) {
                case 'C': return 0x212D; case 'H': return 0x210C;
                case 'I': return 0x2111; case 'R': return 0x211C;
                case 'Z': return 0x2128; default: return -1;
            }
        }
        return -1;
    }

    private static final String SMALL_CAPS =
            "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final String UPSIDE =
            "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz";

    public static String apply(String text, int style) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        if (style == 11) { // upside down: transform then reverse
            for (int i = text.length() - 1; i >= 0; i--) {
                char c = text.charAt(i);
                if (c >= 'a' && c <= 'z') sb.append(UPSIDE.charAt(c - 'a'));
                else if (c >= 'A' && c <= 'Z') sb.append(UPSIDE.charAt(c - 'A'));
                else if (c == '.') sb.append('˙');
                else if (c == '?') sb.append('¿');
                else if (c == '!') sb.append('¡');
                else sb.append(c);
            }
            return sb.toString();
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (style < RANGES.length) {
                int ex = bmpException(style, c);
                if (ex > 0) {
                    sb.appendCodePoint(ex);
                } else if (c >= 'A' && c <= 'Z') {
                    sb.appendCodePoint(RANGES[style][0] + (c - 'A'));
                } else if (c >= 'a' && c <= 'z') {
                    sb.appendCodePoint(RANGES[style][1] + (c - 'a'));
                } else if (c >= '0' && c <= '9' && RANGES[style][2] > 0) {
                    sb.appendCodePoint(RANGES[style][2] + (c - '0'));
                } else {
                    sb.append(c);
                }
            } else if (style == 7) { // circled
                if (c >= 'A' && c <= 'Z') sb.appendCodePoint(0x24B6 + (c - 'A'));
                else if (c >= 'a' && c <= 'z') sb.appendCodePoint(0x24D0 + (c - 'a'));
                else if (c >= '1' && c <= '9') sb.appendCodePoint(0x2460 + (c - '1'));
                else if (c == '0') sb.appendCodePoint(0x24EA);
                else sb.append(c);
            } else if (style == 8) { // fullwidth
                if (c >= 'A' && c <= 'Z') sb.appendCodePoint(0xFF21 + (c - 'A'));
                else if (c >= 'a' && c <= 'z') sb.appendCodePoint(0xFF41 + (c - 'a'));
                else if (c >= '0' && c <= '9') sb.appendCodePoint(0xFF10 + (c - '0'));
                else if (c == ' ') sb.append('\u3000');
                else sb.append(c);
            } else if (style == 9) { // small caps
                if (c >= 'a' && c <= 'z') sb.append(SMALL_CAPS.charAt(c - 'a'));
                else if (c >= 'A' && c <= 'Z') sb.append(SMALL_CAPS.charAt(c - 'A'));
                else sb.append(c);
            } else if (style == 10) { // boxed (negative squared, capitals only)
                if (c >= 'A' && c <= 'Z') sb.appendCodePoint(0x1F170 + (c - 'A'));
                else if (c >= 'a' && c <= 'z') sb.appendCodePoint(0x1F170 + (c - 'a'));
                else sb.append(c);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
