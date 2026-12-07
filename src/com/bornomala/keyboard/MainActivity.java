package com.bornomala.keyboard;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Setup + settings screen: enable/select the keyboard, themes, photo
 * background, toggles, Bangla layout choice, text shortcuts, manual
 * currency rates, sticker maker and QR scan helper.
 */
public class MainActivity extends Activity {

    private static final int REQ_PHOTO_BG = 1;
    private static final int REQ_STICKER_PHOTO = 2;
    private static final int REQ_QR_SCAN = 3;
    private static final int REQ_MIC = 4;

    private static final int GREEN = 0xFF006A4E;
    private static final int INK = 0xFF1B2A24;
    private static final int MUTED = 0xFF5F7268;
    private static final int CARD = 0xFFFFFFFF;
    private static final int BG = 0xFFF4F7F5;

    private SharedPreferences prefs;
    private TextView statusText;
    private ScrollView scrollView;
    private View stickerSection;
    private View qrSection;
    private ImageView stickerPreview;
    private EditText stickerCaption;
    private Bitmap stickerBitmap;
    private File lastSticker;
    private TextView qrResult;
    private LinearLayout shortcutList;
    private EditText shortcutKey;
    private EditText shortcutValue;

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        buildUi();
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        if (intent.getBooleanExtra("request_mic", false)) {
            requestMic();
        }
        final String screen = intent.getStringExtra("screen");
        if (screen != null && scrollView != null) {
            scrollView.post(new Runnable() {
                public void run() {
                    View target = screen.equals("sticker") ? stickerSection
                            : screen.equals("qr") ? qrSection : null;
                    if (target != null) {
                        scrollView.smoothScrollTo(0, target.getTop());
                    }
                    if (screen.equals("qr")) startQrScan();
                }
            });
        }
    }

    private void requestMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},
                    REQ_MIC);
        } else {
            Toast.makeText(this, "Microphone permission already allowed",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------- UI helpers

    private TextView text(String s, int size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLineSpacing(0, 1.15f);
        return tv;
    }

    private LinearLayout card() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(CARD);
        col.setBackground(bg);
        col.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(14), dp(7), dp(14), dp(7));
        col.setLayoutParams(lp);
        return col;
    }

    private Button primaryButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(GREEN);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private Button secondaryButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(GREEN);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(0xFFE3F0E9);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private void addSwitch(LinearLayout parent, String label, final String key,
                           boolean defaultValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView tv = text(label, 15, INK, false);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);
        final Switch sw = new Switch(this);
        sw.setChecked(prefs.getBoolean(key, defaultValue));
        sw.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean(key, sw.isChecked()).apply();
            }
        });
        row.addView(sw);
        parent.addView(row);
    }

    // ------------------------------------------------------------- build

    private void buildUi() {
        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, dp(10), 0, dp(24));
        scrollView.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(14), dp(20), dp(6));
        header.addView(text("বর্ণমালা", 30, GREEN, true));
        header.addView(text("Bornomala Keyboard — বাংলা + English", 16, INK, true));
        header.addView(text(
                "Bangla and English typing, voice, emoji, clipboard, glide, "
                        + "calculator, writing fix and more — all on your phone.",
                13, MUTED, false));
        root.addView(header);

        // Setup card
        LinearLayout setup = card();
        setup.addView(text("Set up in 2 steps", 17, INK, true));
        statusText = text("", 13, MUTED, false);
        statusText.setPadding(0, dp(4), 0, dp(2));
        setup.addView(statusText);
        Button enable = primaryButton("Step 1 · Enable Bornomala Keyboard");
        enable.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            }
        });
        setup.addView(enable);
        Button select = primaryButton("Step 2 · Select Bornomala Keyboard");
        select.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                InputMethodManager imm = (InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showInputMethodPicker();
            }
        });
        setup.addView(select);
        Button mic = secondaryButton("Allow microphone for voice typing");
        mic.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { requestMic(); }
        });
        setup.addView(mic);
        EditText test = new EditText(this);
        test.setHint("Test typing here… এখানে লিখে দেখুন");
        test.setMinLines(2);
        test.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable testBg = new GradientDrawable();
        testBg.setCornerRadius(dp(12));
        testBg.setColor(0xFFF0F4F1);
        test.setBackground(testBg);
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        testLp.topMargin = dp(10);
        test.setLayoutParams(testLp);
        setup.addView(test);
        root.addView(setup);

        // Bangla layout card
        LinearLayout layoutCard = card();
        layoutCard.addView(text("Bangla layout", 17, INK, true));
        layoutCard.addView(text(
                "Direct: Bangla letters on the keys (কার row on top, "
                        + "long-press for আ ই ঈ and ঙ ঞ ণ ড় ঢ় য়).\n"
                        + "Avro phonetic: type English letters, get Bangla — "
                        + "ami = আমি, kemon = কেমন, bhalO = ভালো, "
                        + "bangladesh = বাংলাদেশ, Taka = টাকা.",
                13, MUTED, false));
        final Button layoutBtn = secondaryButton(layoutButtonLabel());
        layoutBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int cur = prefs.getInt(Prefs.KEY_BN_LAYOUT, Prefs.BN_DIRECT);
                int next = cur == Prefs.BN_DIRECT ? Prefs.BN_AVRO : Prefs.BN_DIRECT;
                prefs.edit().putInt(Prefs.KEY_BN_LAYOUT, next).apply();
                layoutBtn.setText(layoutButtonLabel());
            }
        });
        layoutCard.addView(layoutBtn);
        root.addView(layoutCard);

        // Theme card
        LinearLayout themeCard = card();
        themeCard.addView(text("Theme", 17, INK, true));
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.setPadding(0, dp(10), 0, dp(2));
        for (int i = 0; i < Prefs.THEMES.length; i++) {
            final int idx = i;
            TextView swatch = new TextView(this);
            swatch.setText(Prefs.THEMES[i].name.substring(0, 1));
            swatch.setGravity(Gravity.CENTER);
            swatch.setTextColor(Prefs.THEMES[i].accentText);
            swatch.setTypeface(Typeface.DEFAULT_BOLD);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(Prefs.THEMES[i].accent);
            swatch.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(42), dp(42));
            lp.setMargins(dp(4), 0, dp(4), 0);
            swatch.setLayoutParams(lp);
            swatch.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt(Prefs.KEY_THEME, idx).apply();
                    Toast.makeText(MainActivity.this,
                            Prefs.THEMES[idx].name + " theme selected",
                            Toast.LENGTH_SHORT).show();
                }
            });
            themeRow.addView(swatch);
        }
        themeCard.addView(themeRow);
        themeCard.addView(text(
                "Light · Dark · Bangladesh Green · Ocean · Purple · Sunset",
                12, MUTED, false));
        Button photo = secondaryButton("Use my photo as keyboard background");
        photo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickImage(REQ_PHOTO_BG);
            }
        });
        themeCard.addView(photo);
        Button removePhoto = secondaryButton("Remove photo background");
        removePhoto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean(Prefs.KEY_PHOTO_BG, false).apply();
                new File(getFilesDir(), "keyboard_bg.jpg").delete();
                Toast.makeText(MainActivity.this,
                        "Photo background removed", Toast.LENGTH_SHORT).show();
            }
        });
        themeCard.addView(removePhoto);
        root.addView(themeCard);

        // Settings card
        LinearLayout settings = card();
        settings.addView(text("Keyboard settings", 17, INK, true));
        addSwitch(settings, "Number row (always visible)", Prefs.KEY_NUMBER_ROW, true);
        addSwitch(settings, "Word suggestions", Prefs.KEY_SUGGESTIONS, true);
        addSwitch(settings, "Glide (swipe) typing", Prefs.KEY_GLIDE, true);
        addSwitch(settings, "Key sound", Prefs.KEY_SOUND, false);
        addSwitch(settings, "Vibration", Prefs.KEY_VIBRATE, true);
        addSwitch(settings, "Floating keyboard", "floating", false);
        addSwitch(settings, "Incognito (learn & store nothing)", "incognito", false);
        final Button oneHand = secondaryButton(oneHandLabel());
        oneHand.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int mode = (prefs.getInt("one_hand", 0) + 1) % 3;
                prefs.edit().putInt("one_hand", mode).apply();
                oneHand.setText(oneHandLabel());
            }
        });
        settings.addView(oneHand);
        root.addView(settings);

        // Shortcuts card
        LinearLayout shortcuts = card();
        shortcuts.addView(text("Text shortcuts", 17, INK, true));
        shortcuts.addView(text(
                "Type the shortcut and press space to expand it. "
                        + "Built in: ty, gm, gn, tc, brb, asap, insha, alham, salam.",
                13, MUTED, false));
        shortcutList = new LinearLayout(this);
        shortcutList.setOrientation(LinearLayout.VERTICAL);
        shortcuts.addView(shortcutList);
        refreshShortcutList();
        shortcutKey = new EditText(this);
        shortcutKey.setHint("Shortcut (e.g. addr)");
        shortcuts.addView(shortcutKey);
        shortcutValue = new EditText(this);
        shortcutValue.setHint("Full text (e.g. House 12, Road 5, Dhaka)");
        shortcuts.addView(shortcutValue);
        Button addShortcut = secondaryButton("Add shortcut");
        addShortcut.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String k = shortcutKey.getText().toString().trim().toLowerCase();
                String val = shortcutValue.getText().toString().trim();
                if (k.length() < 2 || val.length() == 0) {
                    Toast.makeText(MainActivity.this,
                            "Enter a shortcut and its full text",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                String raw = prefs.getString("shortcuts", "");
                prefs.edit().putString("shortcuts",
                        raw + k + "\t" + val + "\n").apply();
                shortcutKey.setText("");
                shortcutValue.setText("");
                refreshShortcutList();
                Toast.makeText(MainActivity.this, "Shortcut added",
                        Toast.LENGTH_SHORT).show();
            }
        });
        shortcuts.addView(addShortcut);
        root.addView(shortcuts);

        // Currency rates card
        LinearLayout currency = card();
        currency.addView(text("Currency rates (manual)", 17, INK, true));
        currency.addView(text(
                "BDT per 1 unit. These are your own saved rates, not live "
                        + "rates — update them when needed.",
                13, MUTED, false));
        final String[][] rateDefs = {
            {"rate_usd", "1 USD = ? BDT", "120"},
            {"rate_eur", "1 EUR = ? BDT", "130"},
            {"rate_gbp", "1 GBP = ? BDT", "152"},
            {"rate_inr", "1 INR = ? BDT", "1.4"},
            {"rate_sar", "1 SAR = ? BDT", "32"},
            {"rate_aed", "1 AED = ? BDT", "32.6"},
        };
        final EditText[] rateFields = new EditText[rateDefs.length];
        for (int i = 0; i < rateDefs.length; i++) {
            EditText field = new EditText(this);
            field.setHint(rateDefs[i][1]);
            field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                    | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            float cur = prefs.getFloat(rateDefs[i][0],
                    Float.parseFloat(rateDefs[i][2]));
            field.setText(String.valueOf(cur));
            rateFields[i] = field;
            currency.addView(field);
        }
        Button saveRates = secondaryButton("Save rates");
        saveRates.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                SharedPreferences.Editor editor = prefs.edit();
                for (int i = 0; i < rateDefs.length; i++) {
                    try {
                        float val = Float.parseFloat(
                                rateFields[i].getText().toString().trim());
                        if (val > 0) editor.putFloat(rateDefs[i][0], val);
                    } catch (NumberFormatException ignored) { }
                }
                editor.apply();
                Toast.makeText(MainActivity.this, "Rates saved",
                        Toast.LENGTH_SHORT).show();
            }
        });
        currency.addView(saveRates);
        root.addView(currency);

        // Sticker maker card
        LinearLayout sticker = card();
        stickerSection = sticker;
        sticker.addView(text("Sticker maker", 17, INK, true));
        sticker.addView(text(
                "Pick a photo, add a caption, save it as a sticker. "
                        + "Send it from the keyboard's sticker panel (⋯ → Stickers).",
                13, MUTED, false));
        stickerPreview = new ImageView(this);
        stickerPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                dp(180), dp(180));
        previewLp.gravity = Gravity.CENTER_HORIZONTAL;
        previewLp.topMargin = dp(10);
        stickerPreview.setLayoutParams(previewLp);
        stickerPreview.setBackgroundColor(0xFFE3F0E9);
        sticker.addView(stickerPreview);
        Button pickSticker = secondaryButton("Pick photo");
        pickSticker.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickImage(REQ_STICKER_PHOTO); }
        });
        sticker.addView(pickSticker);
        stickerCaption = new EditText(this);
        stickerCaption.setHint("Caption (optional)");
        sticker.addView(stickerCaption);
        Button saveSticker = primaryButton("Save sticker");
        saveSticker.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveSticker(); }
        });
        sticker.addView(saveSticker);
        Button shareSticker = secondaryButton("Share last sticker");
        shareSticker.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (lastSticker == null || !lastSticker.exists()) {
                    Toast.makeText(MainActivity.this,
                            "Save a sticker first", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("image/png");
                share.putExtra(Intent.EXTRA_STREAM,
                        StickerProvider.uriFor(lastSticker.getName()));
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(share, "Share sticker"));
            }
        });
        sticker.addView(shareSticker);
        root.addView(sticker);

        // QR card
        LinearLayout qr = card();
        qrSection = qr;
        qr.addView(text("QR scan", 17, INK, true));
        qr.addView(text(
                "Uses an installed QR scanner app. The scanned text is "
                        + "copied so you can insert it from the keyboard's "
                        + "clipboard panel.",
                13, MUTED, false));
        qrResult = text("", 14, INK, false);
        qrResult.setPadding(0, dp(8), 0, 0);
        qr.addView(qrResult);
        Button scan = secondaryButton("Scan QR code");
        scan.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startQrScan(); }
        });
        qr.addView(scan);
        root.addView(qr);

        // Help card
        LinearLayout help = card();
        help.addView(text("How to use", 17, INK, true));
        help.addView(text(
                "• Tap the language key (বাং / EN) to switch Bangla ⇄ English.\n"
                        + "• Swipe across letters for glide typing.\n"
                        + "• Long-press a key for its small hint character.\n"
                        + "• Slide on the spacebar to move the cursor.\n"
                        + "• Toolbar: 🎤 voice · 😊 emoji · 📋 clipboard · "
                        + "🧮 calculator · ✨ writing fix · ↩ undo · "
                        + "🕶 incognito · ⋯ more tools (translate, fancy font, "
                        + "handwriting, phrases, stickers, Bangla date, "
                        + "currency, password, case).\n"
                        + "• Writing fix and suggestions run on this phone. "
                        + "Translate uses the free MyMemory service and needs "
                        + "internet. Voice typing uses Android's speech service.\n"
                        + "• Not included: GIF search (needs a GIF service key) "
                        + "and built-in OCR (use Google Lens from ⋯ → OCR).",
                13, MUTED, false));
        root.addView(help);

        setContentView(scrollView);
        updateStatus();
    }

    private String layoutButtonLabel() {
        int cur = prefs.getInt(Prefs.KEY_BN_LAYOUT, Prefs.BN_DIRECT);
        return cur == Prefs.BN_DIRECT
                ? "Bangla layout: Direct (tap for Avro phonetic)"
                : "Bangla layout: Avro phonetic (tap for Direct)";
    }

    private String oneHandLabel() {
        int mode = prefs.getInt("one_hand", 0);
        return mode == 0 ? "One-hand mode: Off"
                : mode == 1 ? "One-hand mode: Left" : "One-hand mode: Right";
    }

    private void refreshShortcutList() {
        if (shortcutList == null) return;
        shortcutList.removeAllViews();
        String raw = prefs.getString("shortcuts", "");
        boolean any = false;
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t", 2);
            if (parts.length != 2) continue;
            any = true;
            TextView tv = text(parts[0] + "  →  " + parts[1], 14, INK, false);
            tv.setPadding(0, dp(3), 0, dp(3));
            shortcutList.addView(tv);
        }
        if (!any) {
            shortcutList.addView(text("No custom shortcuts yet.", 13, MUTED, false));
        }
    }

    private void updateStatus() {
        if (statusText == null) return;
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_INPUT_METHODS);
        String current = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean isEnabled = enabled != null && enabled.contains(getPackageName());
        boolean isCurrent = current != null && current.contains(getPackageName());
        if (isCurrent) {
            statusText.setText("✓ Bornomala is your current keyboard. "
                    + "Test it in the box below.");
        } else if (isEnabled) {
            statusText.setText("✓ Enabled. Now do Step 2 and select Bornomala.");
        } else {
            statusText.setText("Start with Step 1, then Step 2.");
        }
    }

    // ------------------------------------------------------------- actions

    private void pickImage(int requestCode) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(i, requestCode);
        } catch (Exception e) {
            Toast.makeText(this, "No photo picker found", Toast.LENGTH_SHORT).show();
        }
    }

    private Bitmap decodeUri(Uri uri, int maxSize) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in);
            if (in != null) in.close();
            if (bmp == null) return null;
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            if (Math.max(w, h) > maxSize) {
                float scale = (float) maxSize / Math.max(w, h);
                bmp = Bitmap.createScaledBitmap(bmp,
                        Math.round(w * scale), Math.round(h * scale), true);
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private void saveSticker() {
        if (stickerBitmap == null) {
            Toast.makeText(this, "Pick a photo first", Toast.LENGTH_SHORT).show();
            return;
        }
        int size = 512;
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawColor(Color.WHITE);
        // Centre-crop the photo into the square (leaving a white border).
        int border = 18;
        int inner = size - border * 2;
        float scale = Math.max((float) inner / stickerBitmap.getWidth(),
                (float) inner / stickerBitmap.getHeight());
        int dw = Math.round(stickerBitmap.getWidth() * scale);
        int dh = Math.round(stickerBitmap.getHeight() * scale);
        Rect dest = new Rect(border + (inner - dw) / 2, border + (inner - dh) / 2,
                border + (inner + dw) / 2, border + (inner + dh) / 2);
        canvas.save();
        canvas.clipRect(border, border, size - border, size - border);
        canvas.drawBitmap(stickerBitmap, null, dest, new Paint(Paint.FILTER_BITMAP_FLAG));
        canvas.restore();

        String caption = stickerCaption.getText().toString().trim();
        if (caption.length() > 0) {
            Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
            bar.setColor(GREEN);
            canvas.drawRect(border, size - border - 74, size - border,
                    size - border, bar);
            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(40);
            while (textPaint.measureText(caption) > inner - 24
                    && textPaint.getTextSize() > 18) {
                textPaint.setTextSize(textPaint.getTextSize() - 2);
            }
            canvas.drawText(caption, size / 2f, size - border - 26, textPaint);
        }

        File dir = StickerProvider.stickerDir(this);
        File file = new File(dir, "sticker_" + System.currentTimeMillis() + ".png");
        try {
            FileOutputStream fos = new FileOutputStream(file);
            out.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            lastSticker = file;
            Toast.makeText(this,
                    "Sticker saved. Send it from the keyboard: ⋯ → Stickers",
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not save sticker", Toast.LENGTH_SHORT).show();
        }
    }

    private void startQrScan() {
        Intent i = new Intent("com.google.zxing.client.android.SCAN");
        i.putExtra("SCAN_MODE", "QR_CODE_MODE");
        try {
            startActivityForResult(i, REQ_QR_SCAN);
        } catch (Exception e) {
            qrResult.setText("No QR scanner app found on this phone. "
                    + "Install a QR scanner, or use Google Lens to read the code, "
                    + "then copy the text and insert it from the clipboard panel.");
            Toast.makeText(this, "No QR scanner app found", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQ_PHOTO_BG) {
            Bitmap bmp = decodeUri(data.getData(), 1080);
            if (bmp == null) {
                Toast.makeText(this, "Could not read that photo",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "keyboard_bg.jpg"));
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos);
                fos.close();
                prefs.edit().putBoolean(Prefs.KEY_PHOTO_BG, true).apply();
                Toast.makeText(this, "Photo background set",
                        Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Could not save photo",
                        Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_STICKER_PHOTO) {
            stickerBitmap = decodeUri(data.getData(), 1024);
            if (stickerBitmap != null) {
                stickerPreview.setImageBitmap(stickerBitmap);
            } else {
                Toast.makeText(this, "Could not read that photo",
                        Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_QR_SCAN) {
            String contents = data.getStringExtra("SCAN_RESULT");
            if (contents != null && contents.length() > 0) {
                qrResult.setText(contents);
                ClipboardManager cm = (ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("qr", contents));
                }
                Toast.makeText(this,
                        "Copied. Insert it from the keyboard clipboard panel (📋)",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
