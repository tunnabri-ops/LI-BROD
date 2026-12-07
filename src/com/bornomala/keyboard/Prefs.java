package com.bornomala.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

/** Settings + theme palettes, shared by the setup screen and the keyboard. */
public final class Prefs {

    public static final String NAME = "bornomala";

    public static final String KEY_THEME = "theme";            // int index
    public static final String KEY_PHOTO_BG = "photo_bg";      // boolean
    public static final String KEY_NUMBER_ROW = "number_row";  // boolean
    public static final String KEY_SUGGESTIONS = "suggestions";// boolean
    public static final String KEY_SOUND = "sound";            // boolean
    public static final String KEY_VIBRATE = "vibrate";        // boolean
    public static final String KEY_GLIDE = "glide";            // boolean
    public static final String KEY_BN_LAYOUT = "bn_layout";    // 0 direct, 1 avro
    public static final String KEY_LANG = "lang";              // 0 en, 1 bn
    public static final String KEY_CLIPBOARD = "clipboard";    // stored clips
    public static final String KEY_RECENT_EMOJI = "recent_emoji";
    public static final String KEY_LEARNED = "learned_words";
    public static final String KEY_BIGRAMS = "learned_bigrams";

    public static final int BN_DIRECT = 0;
    public static final int BN_AVRO = 1;

    private Prefs() { }

    public static SharedPreferences get(Context ctx) {
        return ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static final class Theme {
        public final String name;
        public final int bg;          // keyboard background
        public final int keyBg;       // normal key
        public final int keySpecial;  // shift / backspace / enter
        public final int keyPressed;
        public final int text;
        public final int hint;        // small long-press hint
        public final int accent;      // enter key, active states
        public final int accentText;
        public final int barBg;       // suggestion / toolbar background
        public final boolean dark;

        Theme(String name, int bg, int keyBg, int keySpecial, int keyPressed,
              int text, int hint, int accent, int accentText, int barBg, boolean dark) {
            this.name = name;
            this.bg = bg;
            this.keyBg = keyBg;
            this.keySpecial = keySpecial;
            this.keyPressed = keyPressed;
            this.text = text;
            this.hint = hint;
            this.accent = accent;
            this.accentText = accentText;
            this.barBg = barBg;
            this.dark = dark;
        }
    }

    private static int c(String hex) { return Color.parseColor(hex); }

    public static final Theme[] THEMES = new Theme[] {
        new Theme("Light", c("#ECEFF1"), c("#FFFFFF"), c("#CFD8DC"), c("#B0BEC5"),
                c("#263238"), c("#90A4AE"), c("#006A4E"), c("#FFFFFF"), c("#F5F7F8"), false),
        new Theme("Dark", c("#16181D"), c("#2A2E37"), c("#1F2229"), c("#3D434F"),
                c("#ECEFF1"), c("#7A828F"), c("#00A676"), c("#FFFFFF"), c("#1C1F26"), true),
        new Theme("Bangladesh Green", c("#E3F0E9"), c("#FFFFFF"), c("#C4DED2"), c("#9CC8B2"),
                c("#123B2C"), c("#6E9B86"), c("#006A4E"), c("#FFFFFF"), c("#EDF5F0"), false),
        new Theme("Ocean", c("#0E2233"), c("#1B3A52"), c("#132C40"), c("#27506F"),
                c("#E6F2FA"), c("#7FA6BE"), c("#0E9BD8"), c("#FFFFFF"), c("#12293D"), true),
        new Theme("Purple", c("#221A33"), c("#372C52"), c("#2A2142"), c("#4A3C6E"),
                c("#F0EAFB"), c("#A294C4"), c("#8B5CF6"), c("#FFFFFF"), c("#281F3D"), true),
        new Theme("Sunset", c("#FFF0E6"), c("#FFFFFF"), c("#FFDCC4"), c("#FFBE94"),
                c("#4A2A18"), c("#C08B66"), c("#F4511E"), c("#FFFFFF"), c("#FFF6EE"), false),
    };

    public static Theme theme(Context ctx) {
        int i = get(ctx).getInt(KEY_THEME, 2);
        if (i < 0 || i >= THEMES.length) i = 0;
        return THEMES[i];
    }
}
