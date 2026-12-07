package com.bornomala.keyboard;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ClipDescription;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.inputmethod.InputContentInfo;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Calendar;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Bornomala Keyboard: Bangla (direct layout + Avro phonetic) and English
 * input method with suggestions, glide typing, voice typing, emoji,
 * clipboard history, calculator, on-device writing fix, undo and an
 * incognito mode that learns and stores nothing.
 */
public class KeyboardService extends InputMethodService
        implements KeyboardView.Listener {

    private static final int PANEL_NONE = 0;
    private static final int PANEL_EMOJI = 1;
    private static final int PANEL_CLIPBOARD = 2;
    private static final int PANEL_CALC = 3;
    private static final int PANEL_FIX = 4;
    private static final int PANEL_MENU = 5;
    private static final int PANEL_TRANSLATE = 6;
    private static final int PANEL_FANCY = 7;
    private static final int PANEL_HANDWRITING = 8;
    private static final int PANEL_PHRASES = 9;
    private static final int PANEL_SHORTCUTS = 10;
    private static final int PANEL_STICKER = 11;
    private static final int PANEL_TOOLS = 12;
    private static final int PANEL_INFO = 13;

    private SharedPreferences prefs;
    private Prefs.Theme theme;
    private Bitmap photoBg;

    private LinearLayout root;
    private LinearLayout suggestionBar;
    private LinearLayout toolbar;
    private KeyboardView keyboardView;
    private FrameLayout panelContainer;

    private boolean bangla;          // current language
    private int bnLayout;            // Prefs.BN_DIRECT / BN_AVRO
    private boolean symbolsMode;
    private boolean numericMode;
    private boolean phoneMode;
    private boolean passwordField;
    private boolean noSuggestionsField;
    private boolean emailOrUrlField;
    private int capsState;           // 0 off, 1 one-shot, 2 lock
    private boolean bnShifted;
    private long lastShiftTime;
    private int panel = PANEL_NONE;
    private boolean incognito;

    private final StringBuilder currentWord = new StringBuilder();
    private String prevWord;
    private String glideReplace;     // last glide-committed word (+space)
    private List<String> currentSuggestions = new ArrayList<String>();
    private String barMessage;

    private final ArrayDeque<String> undoStack = new ArrayDeque<String>();
    private final List<String> clipboardItems = new ArrayList<String>();
    private ClipboardManager clipboardManager;
    private ClipboardManager.OnPrimaryClipChangedListener clipListener;

    private SpeechRecognizer recognizer;
    private boolean listening;

    private String calcExpr = "";
    private TextView calcDisplay;
    private TextView calcPreview;

    private String fixSource = "";
    private String fixResult = "";
    private boolean fixHadSelection;
    private TextView fixPreview;

    private int emojiCategory;
    private int learnCounter;
    private long photoBgModified;
    private String infoTitle = "";
    private String infoBody = "";
    private String infoButtonLabel;
    private Runnable infoButtonAction;
    private String translateResult = "";
    private TextView translatePreview;
    private String currencyAmount = "";
    private int currencyPair;
    private TextView currencyDisplay;
    private int passwordLength = 16;
    private boolean passwordSymbols = true;
    private String generatedPassword = "";
    private TextView passwordDisplay;
    private HandwritingView handwritingView;
    private LinearLayout handwritingCandidates;

    // ------------------------------------------------------------- lifecycle

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = Prefs.get(this);
        bangla = prefs.getInt(Prefs.KEY_LANG, 1) == 1;
        bnLayout = prefs.getInt(Prefs.KEY_BN_LAYOUT, Prefs.BN_DIRECT);
        incognito = prefs.getBoolean("incognito", false);
        loadLearned();
        loadClipboard();
        clipboardManager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipListener = new ClipboardManager.OnPrimaryClipChangedListener() {
            public void onPrimaryClipChanged() {
                captureClipboard();
            }
        };
        if (clipboardManager != null) {
            clipboardManager.addPrimaryClipChangedListener(clipListener);
        }
    }

    @Override
    public void onDestroy() {
        if (clipboardManager != null && clipListener != null) {
            clipboardManager.removePrimaryClipChangedListener(clipListener);
        }
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public View onCreateInputView() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        suggestionBar = new LinearLayout(this);
        suggestionBar.setOrientation(LinearLayout.HORIZONTAL);
        suggestionBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        root.addView(suggestionBar);

        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));
        root.addView(toolbar);

        keyboardView = new KeyboardView(this);
        keyboardView.setListener(this);
        keyboardView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(keyboardView);

        panelContainer = new FrameLayout(this);
        panelContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(330)));
        panelContainer.setVisibility(View.GONE);
        root.addView(panelContainer);

        reloadSettings();
        refreshAll();
        return root;
    }

    @Override
    public void onStartInput(EditorInfo info, boolean restarting) {
        super.onStartInput(info, restarting);
        currentWord.setLength(0);
        prevWord = null;
        glideReplace = null;
        barMessage = null;
        panel = PANEL_NONE;

        int type = info.inputType;
        int cls = type & InputType.TYPE_MASK_CLASS;
        int variation = type & InputType.TYPE_MASK_VARIATION;
        passwordField = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        noSuggestionsField = (type & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
                || passwordField;
        emailOrUrlField = variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || variation == InputType.TYPE_TEXT_VARIATION_URI;
        numericMode = cls == InputType.TYPE_CLASS_NUMBER
                || cls == InputType.TYPE_CLASS_PHONE
                || cls == InputType.TYPE_CLASS_DATETIME;
        phoneMode = cls == InputType.TYPE_CLASS_PHONE;
        symbolsMode = false;
        bnShifted = false;
        capsState = 0;
        if (!bangla && !numericMode && !emailOrUrlField && !passwordField
                && (type & InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0) {
            capsState = 1;
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        reloadSettings();
        captureClipboard();
        refreshAll();
    }

    @Override
    public void onFinishInput() {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.finishComposingText();
        currentWord.setLength(0);
        super.onFinishInput();
    }

    private void reloadSettings() {
        theme = Prefs.theme(this);
        bnLayout = prefs.getInt(Prefs.KEY_BN_LAYOUT, Prefs.BN_DIRECT);
        incognito = prefs.getBoolean("incognito", false);
        if (prefs.getBoolean(Prefs.KEY_PHOTO_BG, false)) {
            File f = new File(getFilesDir(), "keyboard_bg.jpg");
            if (f.exists() && f.lastModified() != photoBgModified) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = 2;
                photoBg = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
                photoBgModified = f.lastModified();
            }
        } else {
            photoBg = null;
            photoBgModified = 0;
        }
        if (keyboardView != null) {
            keyboardView.setGlideEnabled(prefs.getBoolean(Prefs.KEY_GLIDE, true));
        }
        if (root != null) root.setBackgroundColor(theme.barBg);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ------------------------------------------------------------- layout/UI

    private List<List<Layouts.Key>> currentLayout() {
        boolean numberRow = prefs.getBoolean(Prefs.KEY_NUMBER_ROW, true);
        if (numericMode) return Layouts.numeric(phoneMode);
        if (symbolsMode) return Layouts.symbols(bangla);
        if (!bangla) return Layouts.english(numberRow, capsState > 0);
        if (bnLayout == Prefs.BN_AVRO) {
            return Layouts.banglaAvro(numberRow, capsState > 0);
        }
        return Layouts.banglaDirect(numberRow, bnShifted);
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        applyWindowMode();
    }

    private void applyWindowMode() {
        try {
            if (getWindow() == null || getWindow().getWindow() == null) return;
            android.view.Window window = getWindow().getWindow();
            WindowManager.LayoutParams lp = window.getAttributes();
            int screenW = getResources().getDisplayMetrics().widthPixels;
            if (prefs.getBoolean("floating", false)) {
                lp.width = (int) (screenW * 0.94f);
                lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                lp.y = dp(30);
            } else {
                lp.width = WindowManager.LayoutParams.MATCH_PARENT;
                lp.gravity = Gravity.BOTTOM;
                lp.y = 0;
            }
            window.setAttributes(lp);
        } catch (Exception ignored) { }
    }

    private void refreshAll() {
        if (root == null) return;
        root.setBackgroundColor(theme.barBg);
        int oneHand = prefs.getInt("one_hand", 0);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int shrink = (int) (screenW * 0.20f);
        root.setPadding(oneHand == 2 ? shrink : 0, 0,
                oneHand == 1 ? shrink : 0, 0);
        applyWindowMode();
        keyboardView.setLayout(currentLayout(), theme, photoBg);
        keyboardView.setVisibility(panel == PANEL_NONE ? View.VISIBLE : View.GONE);
        panelContainer.setVisibility(panel == PANEL_NONE ? View.GONE : View.VISIBLE);
        buildToolbar();
        updateSuggestionBar();
        if (panel != PANEL_NONE) buildPanel();
    }

    private TextView barButton(String label, int textSize, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(textSize);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(theme.text);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(6), dp(4), dp(6));
        return tv;
    }

    private void buildToolbar() {
        toolbar.removeAllViews();
        toolbar.setBackgroundColor(theme.barBg);
        String[][] items = {
            {"😊", "emoji"}, {"📋", "clip"}, {"🎤", "voice"}, {"✨", "fix"},
            {"🧮", "calc"}, {"↩", "undo"}, {incognito ? "🕶" : "👁", "incognito"},
            {"⋯", "menu"}, {"⚙", "settings"}
        };
        for (final String[] item : items) {
            TextView tv = barButton(item[0], 17, false);
            if (item[1].equals("incognito") && incognito) {
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(14));
                bg.setColor(theme.accent);
                tv.setBackground(bg);
                tv.setTextColor(theme.accentText);
            }
            if (item[1].equals("undo") && undoStack.isEmpty()) {
                tv.setAlpha(0.35f);
            }
            if (item[1].equals("voice") && listening) {
                tv.setTextColor(theme.accent);
            }
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    onToolbar(item[1]);
                }
            });
            toolbar.addView(tv);
        }
    }

    private void onToolbar(String action) {
        feedback();
        if (action.equals("emoji")) {
            panel = panel == PANEL_EMOJI ? PANEL_NONE : PANEL_EMOJI;
        } else if (action.equals("clip")) {
            captureClipboard();
            panel = panel == PANEL_CLIPBOARD ? PANEL_NONE : PANEL_CLIPBOARD;
        } else if (action.equals("calc")) {
            panel = panel == PANEL_CALC ? PANEL_NONE : PANEL_CALC;
        } else if (action.equals("fix")) {
            openFixPanel();
            return;
        } else if (action.equals("voice")) {
            startVoice();
            return;
        } else if (action.equals("undo")) {
            doUndo();
            return;
        } else if (action.equals("incognito")) {
            incognito = !incognito;
            prefs.edit().putBoolean("incognito", incognito).apply();
            barMessage = incognito
                    ? "🕶 Incognito on — nothing is learned or stored"
                    : "Incognito off";
        } else if (action.equals("menu")) {
            panel = panel == PANEL_MENU ? PANEL_NONE : PANEL_MENU;
        } else if (action.equals("settings")) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        refreshAll();
    }

    private boolean suggestionsOn() {
        return prefs.getBoolean(Prefs.KEY_SUGGESTIONS, true)
                && !noSuggestionsField && !numericMode;
    }

    private void updateSuggestionBar() {
        suggestionBar.removeAllViews();
        suggestionBar.setBackgroundColor(theme.barBg);
        if (!suggestionsOn()) {
            suggestionBar.setVisibility(View.GONE);
            return;
        }
        suggestionBar.setVisibility(View.VISIBLE);

        if (barMessage != null) {
            TextView tv = barButton(barMessage, 13, false);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT));
            suggestionBar.addView(tv);
            return;
        }

        List<String> words;
        if (glideReplace != null && currentWord.length() == 0) {
            words = currentSuggestions;
        } else if (currentWord.length() > 0) {
            String prefix = displayWord();
            words = Dictionary.suggest(prefix, bangla, 3);
            currentSuggestions = words;
        } else {
            words = Dictionary.predictNext(prevWord, bangla, 3);
            currentSuggestions = words;
        }
        if (words.isEmpty()) {
            TextView tv = barButton(incognito ? "🕶 Incognito" : "", 13, false);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT));
            suggestionBar.addView(tv);
            return;
        }
        for (final String word : words) {
            TextView tv = barButton(word, 16, true);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    pickSuggestion(word);
                }
            });
            suggestionBar.addView(tv);
        }
    }

    private void pickSuggestion(String word) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (glideReplace != null && currentWord.length() == 0) {
            ic.deleteSurroundingText(glideReplace.length(), 0);
            glideReplace = null;
        } else {
            ic.finishComposingText();
            currentWord.setLength(0);
        }
        ic.commitText(word + " ", 1);
        learnWord(word);
        prevWord = word;
        barMessage = null;
        updateSuggestionBar();
        buildToolbar();
    }

    // ------------------------------------------------------------- typing

    private String displayWord() {
        if (bangla && bnLayout == Prefs.BN_AVRO) {
            return Avro.transliterate(currentWord.toString());
        }
        return currentWord.toString();
    }

    private void feedback() {
        if (prefs.getBoolean(Prefs.KEY_VIBRATE, true)) {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) {
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(16,
                            VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    v.vibrate(16);
                }
            }
        }
        if (prefs.getBoolean(Prefs.KEY_SOUND, false)) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) {
                am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.4f);
            }
        }
    }

    public void onKey(Layouts.Key key) {
        feedback();
        barMessage = null;
        switch (key.action) {
            case Layouts.ACT_SHIFT:
                onShift();
                break;
            case Layouts.ACT_BACKSPACE:
                onBackspace();
                break;
            case Layouts.ACT_ENTER:
                onEnter();
                break;
            case Layouts.ACT_SPACE:
                onSpace();
                break;
            case Layouts.ACT_LANG:
                commitCurrentWord(false);
                bangla = !bangla;
                prefs.edit().putInt(Prefs.KEY_LANG, bangla ? 1 : 0).apply();
                symbolsMode = false;
                capsState = 0;
                bnShifted = false;
                refreshAll();
                break;
            case Layouts.ACT_SYMBOLS:
                symbolsMode = true;
                refreshAll();
                break;
            case Layouts.ACT_ALPHA:
                symbolsMode = false;
                numericMode = false;
                refreshAll();
                break;
            case Layouts.ACT_EMOJI:
                panel = PANEL_EMOJI;
                refreshAll();
                break;
            default:
                if (key.output != null) insertOutput(key.output);
                break;
        }
    }

    public void onLongPressKey(Layouts.Key key) {
        feedback();
        if (key.alt != null) insertOutput(key.alt);
    }

    private void onShift() {
        if (bangla && bnLayout == Prefs.BN_DIRECT && !symbolsMode) {
            bnShifted = !bnShifted;
        } else {
            long now = System.currentTimeMillis();
            if (capsState == 1 && now - lastShiftTime < 450) {
                capsState = 2; // caps lock
            } else if (capsState == 0) {
                capsState = 1;
            } else {
                capsState = 0;
            }
            lastShiftTime = now;
        }
        refreshAll();
    }

    private boolean isWordChar(String out) {
        if (out.length() != 1) {
            // Bangla conjunct keys like ক্ষ / জ্ঞ count as word characters.
            return bangla && bnLayout == Prefs.BN_DIRECT;
        }
        char c = out.charAt(0);
        if (Character.isLetter(c)) return true;
        if (bangla && c >= '\u0980' && c <= '\u09FF') return true;
        if (c == '\'' && currentWord.length() > 0) return true;
        if (Character.isDigit(c) && currentWord.length() > 0) return true;
        return false;
    }

    private void insertOutput(String out) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        glideReplace = null;
        if (passwordField || numericMode || !suggestionsOn() || !isWordChar(out)) {
            commitCurrentWord(false);
            ic.commitText(out, 1);
            if (out.equals(".") || out.equals("!") || out.equals("?")
                    || out.equals("।")) {
                prevWord = null;
                if (!bangla && !emailOrUrlField) capsState = 1;
                refreshAll();
                return;
            }
        } else {
            currentWord.append(out);
            ic.setComposingText(displayWord(), 1);
        }
        if (capsState == 1 && (!bangla || bnLayout == Prefs.BN_AVRO)) {
            capsState = 0;
            refreshAll();
            return;
        }
        if (bnShifted && bangla && bnLayout == Prefs.BN_DIRECT) {
            bnShifted = false;
            refreshAll();
            return;
        }
        updateSuggestionBar();
    }

    /** Commit the composing word (if any). Returns the committed word. */
    private String commitCurrentWord(boolean learn) {
        InputConnection ic = getCurrentInputConnection();
        if (currentWord.length() == 0) return null;
        String word = displayWord();
        currentWord.setLength(0);
        if (ic != null) {
            ic.finishComposingText();
            // finishComposingText keeps the composing text as-is; if the
            // display form differs (Avro) it is already the display form.
        }
        if (learn) learnWord(word);
        return word;
    }

    private void learnWord(String word) {
        if (incognito || passwordField || word == null) return;
        Dictionary.learn(word, bangla, prevWord);
        if (++learnCounter % 10 == 0) saveLearned();
    }

    private void onSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        glideReplace = null;
        if (currentWord.length() > 0) {
            String raw = currentWord.toString();
            String expansion = shortcutExpansion(raw);
            if (expansion != null && !passwordField) {
                currentWord.setLength(0);
                ic.finishComposingText();
                // Replace the composing shortcut with its expansion.
                ic.deleteSurroundingText(displayWordLength(raw), 0);
                ic.commitText(expansion + " ", 1);
                prevWord = null;
                updateSuggestionBar();
                return;
            }
            String word = commitCurrentWord(true);
            prevWord = word;
            ic.commitText(" ", 1);
        } else {
            // Double-space becomes ". " in English text fields.
            CharSequence before = ic.getTextBeforeCursor(2, 0);
            if (!bangla && !emailOrUrlField && !passwordField && before != null
                    && before.length() == 2
                    && Character.isLetter(before.charAt(0))
                    && before.charAt(1) == ' ') {
                ic.deleteSurroundingText(1, 0);
                ic.commitText(". ", 1);
                prevWord = null;
                capsState = 1;
                refreshAll();
                return;
            }
            ic.commitText(" ", 1);
        }
        updateSuggestionBar();
    }

    private void onEnter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitCurrentWord(true);
        prevWord = null;
        EditorInfo info = getCurrentInputEditorInfo();
        int action = info != null ? info.imeOptions & EditorInfo.IME_MASK_ACTION : 0;
        boolean noEnterAction = info != null
                && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE
                && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action);
        } else {
            ic.commitText("\n", 1);
            if (!bangla && !emailOrUrlField) capsState = 1;
            refreshAll();
            return;
        }
        updateSuggestionBar();
    }

    private void onBackspace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        glideReplace = null;
        if (currentWord.length() > 0) {
            int len = currentWord.length();
            int del = Character.charCount(currentWord.codePointBefore(len));
            String deleted = displayWord();
            currentWord.delete(len - del, len);
            if (currentWord.length() == 0) {
                ic.setComposingText("", 1);
                ic.finishComposingText();
                pushUndo(deleted);
            } else {
                ic.setComposingText(displayWord(), 1);
            }
        } else {
            CharSequence before = ic.getTextBeforeCursor(4, 0);
            if (before != null && before.length() > 0) {
                int del = Character.charCount(
                        Character.codePointBefore(before, before.length()));
                pushUndo(before.subSequence(before.length() - del,
                        before.length()).toString());
                ic.deleteSurroundingText(del, 0);
            } else {
                ic.deleteSurroundingText(1, 0);
            }
        }
        updateSuggestionBar();
        buildToolbar();
    }

    private void pushUndo(String deleted) {
        if (deleted == null || deleted.length() == 0) return;
        undoStack.push(deleted);
        while (undoStack.size() > 30) undoStack.removeLast();
    }

    private void doUndo() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || undoStack.isEmpty()) return;
        commitCurrentWord(false);
        String restore = undoStack.pop();
        ic.commitText(restore, 1);
        barMessage = null;
        refreshAll();
    }

    public void onGlide(String path) {
        feedback();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (bangla && bnLayout == Prefs.BN_AVRO) {
            // Glide over QWERTY in Avro mode: match the English-spelled
            // word, then transliterate it to Bangla.
            List<String> en = Dictionary.glideMatch(path, false, 3);
            commitCurrentWord(false);
            if (!en.isEmpty()) {
                String bn = Avro.transliterate(en.get(0));
                ic.commitText(bn + " ", 1);
                learnWord(bn);
                prevWord = bn;
            } else {
                String bn = Avro.transliterate(
                        String.valueOf(path.charAt(0))
                                + path.charAt(path.length() - 1));
                ic.commitText(bn + " ", 1);
                prevWord = bn;
            }
            updateSuggestionBar();
            return;
        }
        List<String> candidates = Dictionary.glideMatch(path, bangla, 3);
        commitCurrentWord(false);
        if (candidates.isEmpty()) {
            // Fall back to the first and last letters so the swipe is
            // never silently lost.
            String fallback = String.valueOf(path.charAt(0))
                    + path.charAt(path.length() - 1);
            ic.commitText(fallback + " ", 1);
            prevWord = fallback;
            currentSuggestions = new ArrayList<String>();
            glideReplace = null;
        } else {
            String best = candidates.get(0);
            if (!bangla && capsState > 0 && best.length() > 0) {
                best = Character.toUpperCase(best.charAt(0)) + best.substring(1);
                if (capsState == 1) capsState = 0;
            }
            ic.commitText(best + " ", 1);
            learnWord(best);
            prevWord = best;
            glideReplace = best + " ";
            currentSuggestions = candidates;
        }
        refreshAll();
    }

    // ------------------------------------------------------------- panels

    private TextView panelButton(String label, int textSize) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(textSize);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(theme.text);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(8));
        bg.setColor(theme.keyBg);
        tv.setBackground(bg);
        tv.setPadding(dp(6), dp(8), dp(6), dp(8));
        return tv;
    }

    private LinearLayout panelHeader(String title) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = barButton("⌨ ABC", 14, true);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(84),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                panel = PANEL_NONE;
                refreshAll();
            }
        });
        header.addView(back);
        TextView tv = barButton(title, 14, true);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(tv);
        TextView bs = barButton("⌫", 18, false);
        bs.setLayoutParams(new LinearLayout.LayoutParams(dp(56),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        bs.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                onBackspace();
            }
        });
        header.addView(bs);
        return header;
    }

    private void buildPanel() {
        panelContainer.removeAllViews();
        panelContainer.setBackgroundColor(theme.bg);
        if (panel == PANEL_EMOJI) buildEmojiPanel();
        else if (panel == PANEL_CLIPBOARD) buildClipboardPanel();
        else if (panel == PANEL_CALC) buildCalcPanel();
        else if (panel == PANEL_FIX) buildFixPanel();
        else if (panel == PANEL_MENU) buildMenuPanel();
        else if (panel == PANEL_TRANSLATE) buildTranslatePanel();
        else if (panel == PANEL_FANCY) buildFancyPanel();
        else if (panel == PANEL_HANDWRITING) buildHandwritingPanel();
        else if (panel == PANEL_PHRASES) buildPhrasesPanel();
        else if (panel == PANEL_SHORTCUTS) buildShortcutsPanel();
        else if (panel == PANEL_STICKER) buildStickerPanel();
        else if (panel == PANEL_TOOLS) buildToolsPanel();
        else if (panel == PANEL_INFO) buildInfoPanel();
    }

    private void buildEmojiPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Emoji"));

        LinearLayout cats = new LinearLayout(this);
        cats.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < EmojiData.CATEGORY_ICONS.length; i++) {
            final int idx = i;
            TextView tv = barButton(EmojiData.CATEGORY_ICONS[i], 18, false);
            if (i == emojiCategory) {
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
                bg.setColor(theme.keySpecial);
                tv.setBackground(bg);
            }
            tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    emojiCategory = idx;
                    buildPanel();
                }
            });
            cats.addView(tv);
        }
        col.addView(cats);

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        List<String> recent = loadRecentEmoji();
        if (!recent.isEmpty() && !incognito) {
            TextView label = barButton("Recent", 12, true);
            label.setGravity(Gravity.CENTER_VERTICAL);
            content.addView(label);
            content.addView(emojiGrid(recent));
        }
        content.addView(emojiGrid(java.util.Arrays.asList(
                EmojiData.CATEGORIES[emojiCategory])));

        TextView note = barButton(
                "GIF search is not included in this build (it needs a GIF service key).",
                11, false);
        note.setTextColor(theme.hint);
        content.addView(note);

        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    private GridLayout emojiGrid(List<String> emojis) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(8);
        for (final String emoji : emojis) {
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTextSize(24);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(6), 0, dp(6));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        commitCurrentWord(false);
                        ic.commitText(emoji, 1);
                    }
                    saveRecentEmoji(emoji);
                }
            });
            grid.addView(tv);
        }
        return grid;
    }

    private List<String> loadRecentEmoji() {
        List<String> out = new ArrayList<String>();
        try {
            JSONArray arr = new JSONArray(
                    prefs.getString(Prefs.KEY_RECENT_EMOJI, "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
        } catch (Exception ignored) { }
        return out;
    }

    private void saveRecentEmoji(String emoji) {
        if (incognito) return;
        List<String> recent = loadRecentEmoji();
        recent.remove(emoji);
        recent.add(0, emoji);
        while (recent.size() > 24) recent.remove(recent.size() - 1);
        prefs.edit().putString(Prefs.KEY_RECENT_EMOJI,
                new JSONArray(recent).toString()).apply();
    }

    private void buildClipboardPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader(incognito
                ? "Clipboard (incognito: not capturing)" : "Clipboard"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));

        if (clipboardItems.isEmpty()) {
            TextView tv = barButton(
                    "Nothing copied yet. Copy any text and it will appear here.",
                    13, false);
            tv.setTextColor(theme.hint);
            content.addView(tv);
        }
        for (final String item : clipboardItems) {
            TextView tv = panelButton(item, 14);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            tv.setMaxLines(2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        commitCurrentWord(false);
                        ic.commitText(item, 1);
                    }
                    panel = PANEL_NONE;
                    refreshAll();
                }
            });
            tv.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    clipboardItems.remove(item);
                    saveClipboard();
                    buildPanel();
                    return true;
                }
            });
            content.addView(tv);
        }
        if (!clipboardItems.isEmpty()) {
            TextView clear = panelButton("Clear all", 13);
            clear.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    clipboardItems.clear();
                    saveClipboard();
                    buildPanel();
                }
            });
            content.addView(clear);
            TextView hint = barButton("Long-press an item to delete it.", 11, false);
            hint.setTextColor(theme.hint);
            content.addView(hint);
        }
        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    private void buildCalcPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8), dp(4), dp(8), dp(8));
        col.addView(panelHeader("Calculator"));

        calcDisplay = barButton(calcExpr.length() == 0 ? "0" : calcExpr, 24, true);
        calcDisplay.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        calcDisplay.setPadding(dp(10), dp(4), dp(10), dp(0));
        col.addView(calcDisplay);
        calcPreview = barButton("", 15, false);
        calcPreview.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        calcPreview.setTextColor(theme.hint);
        calcPreview.setPadding(dp(10), 0, dp(10), dp(4));
        col.addView(calcPreview);
        updateCalcPreview();

        String[][] rows = {
            {"C", "(", ")", "÷"},
            {"7", "8", "9", "×"},
            {"4", "5", "6", "−"},
            {"1", "2", "3", "+"},
            {"0", ".", "%", "="},
        };
        for (String[] row : rows) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (final String label : row) {
                TextView tv = panelButton(label, 18);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, dp(40), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                tv.setLayoutParams(lp);
                if (label.equals("=")) {
                    GradientDrawable bg = new GradientDrawable();
                    bg.setCornerRadius(dp(8));
                    bg.setColor(theme.accent);
                    tv.setBackground(bg);
                    tv.setTextColor(theme.accentText);
                }
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        feedback();
                        onCalcKey(label);
                    }
                });
                r.addView(tv);
            }
            col.addView(r);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView insert = panelButton("Insert result", 14);
        insert.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        insert.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    String result = Calculator.format(Calculator.evaluate(calcExpr));
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        commitCurrentWord(false);
                        ic.commitText(result, 1);
                    }
                    panel = PANEL_NONE;
                    refreshAll();
                } catch (Calculator.CalcException e) {
                    Toast.makeText(KeyboardService.this,
                            "Enter a valid calculation first",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        actions.addView(insert);
        TextView insertExpr = panelButton("Insert expression = result", 14);
        insertExpr.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        insertExpr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    String result = Calculator.format(Calculator.evaluate(calcExpr));
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        commitCurrentWord(false);
                        ic.commitText(calcExpr + " = " + result, 1);
                    }
                    panel = PANEL_NONE;
                    refreshAll();
                } catch (Calculator.CalcException e) {
                    Toast.makeText(KeyboardService.this,
                            "Enter a valid calculation first",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        actions.addView(insertExpr);
        col.addView(actions);
        panelContainer.addView(col);
    }

    private void onCalcKey(String label) {
        if (label.equals("C")) {
            calcExpr = "";
        } else if (label.equals("=")) {
            try {
                calcExpr = Calculator.format(Calculator.evaluate(calcExpr));
            } catch (Calculator.CalcException e) {
                calcPreview.setText(e.getMessage());
                return;
            }
        } else {
            calcExpr = calcExpr + label;
        }
        calcDisplay.setText(calcExpr.length() == 0 ? "0" : calcExpr);
        updateCalcPreview();
    }

    private void updateCalcPreview() {
        if (calcPreview == null) return;
        if (calcExpr.length() == 0) {
            calcPreview.setText("");
            return;
        }
        try {
            calcPreview.setText("= " + Calculator.format(
                    Calculator.evaluate(calcExpr)));
        } catch (Calculator.CalcException e) {
            calcPreview.setText("");
        }
    }

    private void openFixPanel() {
        InputConnection ic = getCurrentInputConnection();
        fixSource = "";
        fixHadSelection = false;
        if (ic != null) {
            CharSequence selected = ic.getSelectedText(0);
            if (selected != null && selected.length() > 0) {
                fixSource = selected.toString();
                fixHadSelection = true;
            } else {
                commitCurrentWord(false);
                CharSequence before = ic.getTextBeforeCursor(500, 0);
                if (before != null) {
                    String text = before.toString();
                    int cut = Math.max(text.lastIndexOf('\n'),
                            Math.max(text.lastIndexOf("। "),
                                    Math.max(text.lastIndexOf(". "),
                                            Math.max(text.lastIndexOf("! "),
                                                    text.lastIndexOf("? ")))));
                    fixSource = (cut >= 0 ? text.substring(cut + 1) : text).trim();
                    // Keep the exact slice length for replacement: store
                    // the untrimmed tail length via a leading-space count.
                    String tail = cut >= 0 ? text.substring(cut + 1) : text;
                    int leading = 0;
                    while (leading < tail.length()
                            && Character.isWhitespace(tail.charAt(leading))) {
                        leading++;
                    }
                    fixSource = tail.substring(leading);
                }
            }
        }
        fixResult = fixSource.length() == 0 ? "" : WritingFix.fix(fixSource);
        panel = PANEL_FIX;
        refreshAll();
    }

    private void buildFixPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8), dp(4), dp(8), dp(8));
        col.addView(panelHeader("Writing fix · on-device"));

        TextView note = barButton(
                "Fixes spelling, spacing and punctuation on this phone. "
                        + "No cloud AI is used.", 11, false);
        note.setTextColor(theme.hint);
        note.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(note);

        ScrollView scroll = new ScrollView(this);
        fixPreview = panelButton(fixSource.length() == 0
                ? "Select some text, or type a sentence first, then open Writing fix."
                : fixResult, 15);
        fixPreview.setGravity(Gravity.TOP);
        fixPreview.setMinHeight(dp(86));
        scroll.addView(fixPreview);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);

        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        String[][] modeButtons = {
            {"Fix", "fix"}, {"Shorter", "shorter"}, {"Longer", "longer"}
        };
        for (final String[] mb : modeButtons) {
            TextView tv = panelButton(mb[0], 14);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(42), 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    if (fixSource.length() == 0) return;
                    if (mb[1].equals("fix")) fixResult = WritingFix.fix(fixSource);
                    else if (mb[1].equals("shorter")) fixResult = WritingFix.shorter(fixSource);
                    else fixResult = WritingFix.longer(fixSource);
                    fixPreview.setText(fixResult);
                }
            });
            modes.addView(tv);
        }
        col.addView(modes);

        TextView apply = panelButton("Apply", 15);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(8));
        bg.setColor(theme.accent);
        apply.setBackground(bg);
        apply.setTextColor(theme.accentText);
        apply.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        apply.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                InputConnection ic = getCurrentInputConnection();
                if (ic == null || fixSource.length() == 0) return;
                if (!fixHadSelection) {
                    ic.deleteSurroundingText(fixSource.length(), 0);
                }
                ic.commitText(fixResult, 1);
                panel = PANEL_NONE;
                refreshAll();
            }
        });
        col.addView(apply);
        panelContainer.addView(col);
    }

    // ------------------------------------------------------------- voice

    private void startVoice() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,
                    "Allow microphone permission for voice typing",
                    Toast.LENGTH_LONG).show();
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("request_mic", true);
            startActivity(i);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            barMessage = "Voice typing is not available on this phone";
            updateSuggestionBar();
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle params) {
                    listening = true;
                    barMessage = bangla ? "🎤 শুনছি… বলুন" : "🎤 Listening… speak now";
                    updateSuggestionBar();
                    buildToolbar();
                }
                public void onBeginningOfSpeech() { }
                public void onRmsChanged(float rmsdB) { }
                public void onBufferReceived(byte[] buffer) { }
                public void onEndOfSpeech() {
                    listening = false;
                    buildToolbar();
                }
                public void onError(int error) {
                    listening = false;
                    barMessage = error == SpeechRecognizer.ERROR_NO_MATCH
                            ? "Could not hear that — try again"
                            : "Voice typing error (" + error + ")";
                    updateSuggestionBar();
                    buildToolbar();
                }
                public void onResults(Bundle results) {
                    listening = false;
                    ArrayList<String> texts = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    barMessage = null;
                    if (texts != null && !texts.isEmpty()) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) {
                            commitCurrentWord(false);
                            ic.commitText(texts.get(0) + " ", 1);
                        }
                    }
                    updateSuggestionBar();
                    buildToolbar();
                }
                public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> texts = partialResults.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (texts != null && !texts.isEmpty()) {
                        barMessage = "🎤 " + texts.get(0);
                        updateSuggestionBar();
                    }
                }
                public void onEvent(int eventType, Bundle params) { }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, bangla ? "bn-BD" : "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                bangla ? "bn-BD" : "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        try {
            recognizer.startListening(intent);
        } catch (Exception e) {
            barMessage = "Voice typing could not start";
            updateSuggestionBar();
        }
    }

    // ------------------------------------------------- extra feature panels

    public void onSpaceSwipe(int steps) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || steps == 0) return;
        commitCurrentWord(false);
        int keyCode = steps > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT
                : KeyEvent.KEYCODE_DPAD_LEFT;
        for (int i = 0; i < Math.abs(steps); i++) {
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        }
    }

    private int displayWordLength(String raw) {
        if (bangla && bnLayout == Prefs.BN_AVRO) {
            return Avro.transliterate(raw).length();
        }
        return raw.length();
    }

    /** Selected text, or the last sentence before the cursor. */
    private String captureSourceText() {
        InputConnection ic = getCurrentInputConnection();
        fixHadSelection = false;
        if (ic == null) return "";
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            fixHadSelection = true;
            return selected.toString();
        }
        commitCurrentWord(false);
        CharSequence before = ic.getTextBeforeCursor(500, 0);
        if (before == null) return "";
        String text = before.toString();
        int cut = Math.max(text.lastIndexOf('\n'),
                Math.max(text.lastIndexOf("। "),
                        Math.max(text.lastIndexOf(". "),
                                Math.max(text.lastIndexOf("! "),
                                        text.lastIndexOf("? ")))));
        String tail = cut >= 0 ? text.substring(cut + 1) : text;
        int leading = 0;
        while (leading < tail.length()
                && Character.isWhitespace(tail.charAt(leading))) {
            leading++;
        }
        return tail.substring(leading);
    }

    private void applyReplacement(String source, String result) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (!fixHadSelection && source.length() > 0) {
            ic.deleteSurroundingText(source.length(), 0);
        }
        ic.commitText(result, 1);
        panel = PANEL_NONE;
        refreshAll();
    }

    private void insertAtCursor(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitCurrentWord(false);
        ic.commitText(text, 1);
        panel = PANEL_NONE;
        refreshAll();
    }

    private void buildMenuPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("More tools"));
        ScrollView scroll = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        String[][] items = {
            {"🌐", "Translate", "translate"},
            {"✨", "Writing fix", "fix"},
            {"𝔽", "Fancy font", "fancy"},
            {"✍️", "Handwriting", "handwriting"},
            {"💬", "Phrases", "phrases"},
            {"⚡", "Shortcuts", "shortcuts"},
            {"🖼️", "Stickers", "sticker"},
            {"🔍", "Google search", "search"},
            {"📷", "OCR / Lens", "ocr"},
            {"▦", "QR scan", "qr"},
            {"📅", "Bangla date", "tools"},
            {"💱", "Currency", "tools"},
            {"🔑", "Password", "tools"},
            {"Aa", "Case", "tools"},
            {"↩", "Undo", "undo"},
            {incognito ? "🕶" : "👁", "Incognito", "incognito"},
            {"🤏", "One-hand", "onehand"},
            {"🪟", "Floating", "floating"},
            {"🎤", "Voice", "voice"},
            {"⚙", "Settings", "settings"},
        };
        for (final String[] item : items) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            TextView icon = barButton(item[0], 22, false);
            TextView label = barButton(item[1], 11, false);
            cell.addView(icon);
            cell.addView(label);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(2), dp(4), dp(2), dp(4));
            cell.setLayoutParams(lp);
            cell.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    onMenuItem(item[2]);
                }
            });
            grid.addView(cell);
        }
        scroll.addView(grid);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    private void onMenuItem(String action) {
        if (action.equals("translate")) {
            fixSource = captureSourceText();
            translateResult = "";
            panel = PANEL_TRANSLATE;
        } else if (action.equals("fix")) {
            openFixPanel();
            return;
        } else if (action.equals("fancy")) {
            fixSource = captureSourceText();
            panel = PANEL_FANCY;
        } else if (action.equals("handwriting")) {
            panel = PANEL_HANDWRITING;
        } else if (action.equals("phrases")) {
            panel = PANEL_PHRASES;
        } else if (action.equals("shortcuts")) {
            panel = PANEL_SHORTCUTS;
        } else if (action.equals("sticker")) {
            panel = PANEL_STICKER;
        } else if (action.equals("tools")) {
            panel = PANEL_TOOLS;
        } else if (action.equals("search")) {
            openSearchPanel();
            return;
        } else if (action.equals("ocr")) {
            openOcrPanel();
            return;
        } else if (action.equals("qr")) {
            openQrPanel();
            return;
        } else if (action.equals("undo")) {
            doUndo();
            return;
        } else if (action.equals("incognito")) {
            onToolbar("incognito");
            panel = PANEL_MENU;
            refreshAll();
            return;
        } else if (action.equals("onehand")) {
            int mode = (prefs.getInt("one_hand", 0) + 1) % 3;
            prefs.edit().putInt("one_hand", mode).apply();
            barMessage = mode == 0 ? "One-hand mode off"
                    : mode == 1 ? "One-hand: left" : "One-hand: right";
            panel = PANEL_NONE;
        } else if (action.equals("floating")) {
            boolean on = !prefs.getBoolean("floating", false);
            prefs.edit().putBoolean("floating", on).apply();
            barMessage = on ? "Floating keyboard on" : "Floating keyboard off";
            panel = PANEL_NONE;
        } else if (action.equals("voice")) {
            panel = PANEL_NONE;
            refreshAll();
            startVoice();
            return;
        } else if (action.equals("settings")) {
            onToolbar("settings");
            return;
        }
        refreshAll();
    }

    private void buildInfoPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10), dp(4), dp(10), dp(10));
        col.addView(panelHeader(infoTitle));
        TextView body = barButton(infoBody, 14, false);
        body.setGravity(Gravity.TOP);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(body);
        if (infoButtonLabel != null) {
            TextView btn = panelButton(infoButtonLabel, 15);
            btn.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    if (infoButtonAction != null) infoButtonAction.run();
                }
            });
            col.addView(btn);
        }
        panelContainer.addView(col);
    }

    private void showInfo(String title, String body, String buttonLabel,
                          Runnable action) {
        infoTitle = title;
        infoBody = body;
        infoButtonLabel = buttonLabel;
        infoButtonAction = action;
        panel = PANEL_INFO;
        refreshAll();
    }

    private void openSearchPanel() {
        final String query = captureSourceText().trim();
        if (query.length() == 0) {
            showInfo("Google search",
                    "Select some text, or type a sentence first, then open "
                            + "Google search. The text will be searched on Google.",
                    null, null);
            return;
        }
        showInfo("Google search", "Search Google for:\n\n" + query,
                "Search on Google", new Runnable() {
                    public void run() {
                        try {
                            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                                    "https://www.google.com/search?q="
                                            + URLEncoder.encode(query, "UTF-8")));
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                        } catch (Exception e) {
                            Toast.makeText(KeyboardService.this,
                                    "No browser found", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void openOcrPanel() {
        showInfo("OCR (text from image)",
                "On-device OCR (ML Kit) is not bundled in this build, so the "
                        + "keyboard cannot read text from a photo by itself.\n\n"
                        + "Google Lens on your phone can do it: open Lens, point "
                        + "it at the text, copy the result, then paste it here "
                        + "from the clipboard panel (📋).",
                "Open Google Lens", new Runnable() {
                    public void run() {
                        Intent lens = getPackageManager()
                                .getLaunchIntentForPackage("com.google.ar.lens");
                        if (lens == null) {
                            lens = new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("https://lens.google.com/"));
                        }
                        lens.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            startActivity(lens);
                        } catch (Exception e) {
                            Toast.makeText(KeyboardService.this,
                                    "Google Lens is not available on this phone",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void openQrPanel() {
        showInfo("QR scan",
                "QR decoding is not bundled in this build. If a QR scanner "
                        + "app is installed, Bornomala can use it: scan the code, "
                        + "the text is copied, then insert it from the clipboard "
                        + "panel (📋).",
                "Scan QR code", new Runnable() {
                    public void run() {
                        Intent i = new Intent(KeyboardService.this,
                                MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        i.putExtra("screen", "qr");
                        startActivity(i);
                    }
                });
    }

    // ---------------------------------------------------------- translate

    private boolean containsBangla(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0980' && c <= '\u09FF') return true;
        }
        return false;
    }

    private void buildTranslatePanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8), dp(4), dp(8), dp(8));
        final boolean toEnglish = containsBangla(fixSource);
        col.addView(panelHeader(toEnglish
                ? "Translate · বাংলা → English" : "Translate · English → বাংলা"));

        TextView source = panelButton(fixSource.length() == 0
                ? "Select text or type a sentence first, then open Translate."
                : fixSource, 14);
        source.setGravity(Gravity.TOP);
        source.setMaxLines(3);
        col.addView(source);

        ScrollView scroll = new ScrollView(this);
        translatePreview = panelButton(translateResult.length() == 0
                ? "Translation will appear here (free MyMemory service, "
                        + "internet needed)." : translateResult, 15);
        translatePreview.setGravity(Gravity.TOP);
        translatePreview.setMinHeight(dp(70));
        scroll.addView(translatePreview);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView go = panelButton("Translate", 15);
        go.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                runTranslate(toEnglish);
            }
        });
        actions.addView(go);
        TextView apply = panelButton("Replace with translation", 15);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(8));
        bg.setColor(theme.accent);
        apply.setBackground(bg);
        apply.setTextColor(theme.accentText);
        apply.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        apply.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                if (translateResult.length() > 0) {
                    applyReplacement(fixSource, translateResult);
                } else {
                    Toast.makeText(KeyboardService.this,
                            "Translate first", Toast.LENGTH_SHORT).show();
                }
            }
        });
        actions.addView(apply);
        col.addView(actions);
        panelContainer.addView(col);
    }

    private void runTranslate(final boolean toEnglish) {
        if (fixSource.trim().length() == 0) return;
        translatePreview.setText("Translating…");
        final String text = fixSource.trim();
        new Thread(new Runnable() {
            public void run() {
                String result = null;
                String error = null;
                HttpURLConnection conn = null;
                try {
                    String pair = toEnglish ? "bn|en" : "en|bn";
                    URL url = new URL("https://api.mymemory.translated.net/get?q="
                            + URLEncoder.encode(text, "UTF-8")
                            + "&langpair=" + pair);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    JSONObject json = new JSONObject(sb.toString());
                    JSONObject data = json.getJSONObject("responseData");
                    result = data.getString("translatedText");
                } catch (Exception e) {
                    error = "Translation failed. Check internet and try again.";
                } finally {
                    if (conn != null) conn.disconnect();
                }
                final String finalResult = result;
                final String finalError = error;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    public void run() {
                        if (finalResult != null && finalResult.length() > 0) {
                            translateResult = finalResult;
                            if (translatePreview != null) {
                                translatePreview.setText(finalResult);
                            }
                        } else if (translatePreview != null) {
                            translatePreview.setText(finalError);
                        }
                    }
                });
            }
        }).start();
    }

    // ---------------------------------------------------------- fancy font

    private void buildFancyPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Fancy font"));
        if (fixSource.trim().length() == 0) {
            TextView tv = barButton(
                    "Select text or type a sentence first, then open Fancy font. "
                            + "Styles work on English letters and digits.",
                    13, false);
            tv.setTextColor(theme.hint);
            col.addView(tv);
            panelContainer.addView(col);
            return;
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));
        for (int i = 0; i < FancyText.STYLE_NAMES.length; i++) {
            final String styled = FancyText.apply(fixSource.trim(), i);
            TextView tv = panelButton(styled, 16);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            tv.setMaxLines(2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    applyReplacement(fixSource, styled);
                }
            });
            content.addView(tv);
        }
        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    // ---------------------------------------------------------- handwriting

    private void buildHandwritingPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Handwriting · one letter at a time"));

        handwritingCandidates = new LinearLayout(this);
        handwritingCandidates.setOrientation(LinearLayout.HORIZONTAL);
        handwritingCandidates.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        TextView hint = barButton("Draw a letter below", 13, false);
        hint.setTextColor(theme.hint);
        handwritingCandidates.addView(hint);
        col.addView(handwritingCandidates);

        handwritingView = new HandwritingView(this);
        handwritingView.setColors(theme.text, theme.hint);
        handwritingView.setBackgroundColor(theme.keyBg);
        handwritingView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        handwritingView.setListener(new HandwritingView.Listener() {
            public void onStroke(List<String> candidates) {
                showHandwritingCandidates(candidates);
            }
        });
        col.addView(handwritingView);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        String[][] buttons = {{"Clear", "clear"}, {"Space", "space"}, {"⌫", "back"}};
        for (final String[] b : buttons) {
            TextView tv = panelButton(b[0], 14);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    if (b[1].equals("clear")) {
                        handwritingView.clear();
                    } else if (b[1].equals("space")) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(" ", 1);
                    } else {
                        onBackspace();
                    }
                }
            });
            actions.addView(tv);
        }
        col.addView(actions);
        panelContainer.addView(col);
    }

    private void showHandwritingCandidates(List<String> candidates) {
        handwritingCandidates.removeAllViews();
        if (candidates.isEmpty()) {
            TextView tv = barButton("Could not read that — draw again", 13, false);
            tv.setTextColor(theme.hint);
            handwritingCandidates.addView(tv);
            return;
        }
        for (final String cand : candidates) {
            TextView tv = panelButton(cand, 20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    InputConnection ic = getCurrentInputConnection();
                    if (ic != null) {
                        commitCurrentWord(false);
                        ic.commitText(cand, 1);
                    }
                    handwritingView.clear();
                }
            });
            handwritingCandidates.addView(tv);
        }
    }

    // ---------------------------------------------------------- phrases

    private List<String> loadPhrases() {
        List<String> out = new ArrayList<String>();
        String raw = prefs.getString("quick_phrases", null);
        if (raw == null) {
            String[] defaults = {
                "আসসালামু আলাইকুম", "ধন্যবাদ", "কেমন আছেন?", "আমি ভালো আছি",
                "একটু অপেক্ষা করুন", "আমি আসছি", "পরে কথা হবে", "ইনশাআল্লাহ",
                "Hello", "Thank you", "Please wait", "On my way",
                "Call me when you are free", "Sorry for the late reply"
            };
            for (String d : defaults) out.add(d);
            return out;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
        } catch (Exception ignored) { }
        return out;
    }

    private void savePhrases(List<String> phrases) {
        prefs.edit().putString("quick_phrases",
                new JSONArray(phrases).toString()).apply();
    }

    private void buildPhrasesPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Quick phrases"));
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));
        final List<String> phrases = loadPhrases();
        for (final String phrase : phrases) {
            TextView tv = panelButton(phrase, 15);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    insertAtCursor(phrase + " ");
                }
            });
            tv.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    phrases.remove(phrase);
                    savePhrases(phrases);
                    buildPanel();
                    return true;
                }
            });
            content.addView(tv);
        }
        TextView add = panelButton("+ Add current text as phrase", 14);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String text = captureSourceText().trim();
                if (text.length() == 0) {
                    Toast.makeText(KeyboardService.this,
                            "Type or select text first", Toast.LENGTH_SHORT).show();
                    return;
                }
                phrases.add(0, text);
                savePhrases(phrases);
                buildPanel();
            }
        });
        content.addView(add);
        TextView hint = barButton("Long-press a phrase to delete it.", 11, false);
        hint.setTextColor(theme.hint);
        content.addView(hint);
        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    // ---------------------------------------------------------- shortcuts

    private java.util.Map<String, String> loadShortcuts() {
        java.util.Map<String, String> map =
                new java.util.LinkedHashMap<String, String>();
        map.put("ty", "thank you");
        map.put("gm", "good morning");
        map.put("gn", "good night");
        map.put("tc", "take care");
        map.put("brb", "be right back");
        map.put("asap", "as soon as possible");
        map.put("insha", "ইনশাআল্লাহ");
        map.put("alham", "আলহামদুলিল্লাহ");
        map.put("salam", "আসসালামু আলাইকুম");
        String raw = prefs.getString("shortcuts", "");
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t", 2);
            if (parts.length == 2) map.put(parts[0], parts[1]);
        }
        return map;
    }

    private String shortcutExpansion(String word) {
        if (word == null || word.length() < 2) return null;
        return loadShortcuts().get(word.toLowerCase());
    }

    private void buildShortcutsPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Text shortcuts"));
        TextView note = barButton(
                "Type the shortcut and press space — it expands automatically. "
                        + "Add your own in the Bornomala app settings.",
                12, false);
        note.setTextColor(theme.hint);
        col.addView(note);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));
        for (Map.Entry<String, String> e : loadShortcuts().entrySet()) {
            final String expansion = e.getValue();
            TextView tv = panelButton(e.getKey() + "  →  " + expansion, 14);
            tv.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    insertAtCursor(expansion + " ");
                }
            });
            content.addView(tv);
        }
        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    // ---------------------------------------------------------- stickers

    private void buildStickerPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Stickers"));
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));

        TextView create = panelButton("+ Create sticker from photo", 15);
        create.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(KeyboardService.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                i.putExtra("screen", "sticker");
                startActivity(i);
            }
        });
        content.addView(create);

        File dir = StickerProvider.stickerDir(this);
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            TextView tv = barButton(
                    "No stickers yet. Create one from your photo, then tap it "
                            + "here to send it in chat apps that support image "
                            + "insertion.", 13, false);
            tv.setTextColor(theme.hint);
            content.addView(tv);
        } else {
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(4);
            for (final File f : files) {
                if (!f.getName().endsWith(".png")) continue;
                android.widget.ImageView iv = new android.widget.ImageView(this);
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                iv.setImageBitmap(bmp);
                iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(72);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                iv.setLayoutParams(lp);
                iv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        feedback();
                        sendSticker(f);
                    }
                });
                iv.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        f.delete();
                        buildPanel();
                        return true;
                    }
                });
                grid.addView(iv);
            }
            content.addView(grid);
            TextView hint = barButton(
                    "Tap to send. Long-press to delete. If the app does not "
                            + "support sticker insertion, a share sheet opens.",
                    11, false);
            hint.setTextColor(theme.hint);
            content.addView(hint);
        }
        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    private void sendSticker(File f) {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        boolean supported = false;
        if (info != null && info.contentMimeTypes != null) {
            for (String mime : info.contentMimeTypes) {
                if (mime.equals("image/png") || mime.equals("image/*")) {
                    supported = true;
                    break;
                }
            }
        }
        Uri uri = StickerProvider.uriFor(f.getName());
        if (supported && ic != null
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            InputContentInfo content = new InputContentInfo(uri,
                    new ClipDescription("sticker",
                            new String[]{"image/png"}), null);
            boolean ok = ic.commitContent(content,
                    InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                    null);
            if (ok) {
                panel = PANEL_NONE;
                refreshAll();
                return;
            }
        }
        // Fallback: share sheet.
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("image/png");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            Intent chooser = Intent.createChooser(share, "Send sticker");
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(this, "No app can receive this sticker",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------- tools panel

    private static final String[][] CURRENCIES = {
        {"USD", "BDT"}, {"BDT", "USD"}, {"EUR", "BDT"}, {"GBP", "BDT"},
        {"INR", "BDT"}, {"SAR", "BDT"}, {"AED", "BDT"}, {"BDT", "INR"}
    };

    private float manualRate(String from, String to) {
        // Manual rates stored in settings. Defaults are starting values
        // only — the user edits them; they are never presented as live.
        float usd = prefs.getFloat("rate_usd", 120f);
        float eur = prefs.getFloat("rate_eur", 130f);
        float gbp = prefs.getFloat("rate_gbp", 152f);
        float inr = prefs.getFloat("rate_inr", 1.4f);
        float sar = prefs.getFloat("rate_sar", 32f);
        float aed = prefs.getFloat("rate_aed", 32.6f);
        java.util.Map<String, Float> toBdt =
                new java.util.HashMap<String, Float>();
        toBdt.put("USD", usd); toBdt.put("EUR", eur); toBdt.put("GBP", gbp);
        toBdt.put("INR", inr); toBdt.put("SAR", sar); toBdt.put("AED", aed);
        toBdt.put("BDT", 1f);
        Float f = toBdt.get(from);
        Float t = toBdt.get(to);
        if (f == null || t == null || t == 0) return 0;
        return f / t;
    }

    private void buildToolsPanel() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(panelHeader("Tools"));
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(8));

        // Bangla date
        final String bnDate = Tools.bengaliDate(Calendar.getInstance());
        final String gregDate = Tools.gregorianDateBn(Calendar.getInstance());
        content.addView(sectionLabel("📅 Bangla date — tap to insert"));
        content.addView(toolRow(bnDate, new Runnable() {
            public void run() { insertAtCursor(bnDate); }
        }));
        content.addView(toolRow(gregDate, new Runnable() {
            public void run() { insertAtCursor(gregDate); }
        }));

        // Currency converter (manual rate)
        content.addView(sectionLabel("💱 Currency converter (manual rate)"));
        final String[] pair = CURRENCIES[currencyPair % CURRENCIES.length];
        final float rate = manualRate(pair[0], pair[1]);
        currencyDisplay = panelButton(currencyText(pair, rate), 16);
        currencyDisplay.setGravity(Gravity.CENTER);
        content.addView(currencyDisplay);
        LinearLayout digitRow = new LinearLayout(this);
        digitRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] digits = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", ".", "⌫"};
        for (final String d : digits) {
            TextView tv = panelButton(d, 15);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    if (d.equals("⌫")) {
                        if (currencyAmount.length() > 0) {
                            currencyAmount = currencyAmount.substring(
                                    0, currencyAmount.length() - 1);
                        }
                    } else if (currencyAmount.length() < 12) {
                        currencyAmount = currencyAmount + d;
                    }
                    currencyDisplay.setText(currencyText(pair, rate));
                }
            });
            digitRow.addView(tv);
        }
        content.addView(digitRow);
        LinearLayout currencyActions = new LinearLayout(this);
        currencyActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView swap = panelButton("⇄ " + pair[0] + "→" + pair[1], 14);
        swap.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        swap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                currencyPair = (currencyPair + 1) % CURRENCIES.length;
                buildPanel();
            }
        });
        currencyActions.addView(swap);
        TextView insertConv = panelButton("Insert result", 14);
        insertConv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        insertConv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                insertAtCursor(currencyText(pair, rate));
            }
        });
        currencyActions.addView(insertConv);
        content.addView(currencyActions);
        TextView rateNote = barButton(
                "Manual rate: 1 " + pair[0] + " = "
                        + trimNumber(rate) + " " + pair[1]
                        + ". Edit rates in Bornomala app settings — "
                        + "this is not a live rate.", 11, false);
        rateNote.setTextColor(theme.hint);
        content.addView(rateNote);

        // Password generator
        content.addView(sectionLabel("🔑 Password generator"));
        passwordDisplay = panelButton(generatedPassword.length() == 0
                ? "Tap Generate" : generatedPassword, 16);
        passwordDisplay.setGravity(Gravity.CENTER);
        content.addView(passwordDisplay);
        LinearLayout pwActions = new LinearLayout(this);
        pwActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView gen = panelButton("Generate (" + passwordLength
                + (passwordSymbols ? ", symbols" : "") + ")", 14);
        gen.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        gen.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                generatedPassword = Tools.generatePassword(
                        passwordLength, passwordSymbols);
                passwordDisplay.setText(generatedPassword);
            }
        });
        pwActions.addView(gen);
        TextView pwOpts = panelButton("Length/symbols", 14);
        pwOpts.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        pwOpts.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (passwordLength == 12) passwordLength = 16;
                else if (passwordLength == 16) passwordLength = 20;
                else if (passwordLength == 20) {
                    passwordLength = 12;
                    passwordSymbols = !passwordSymbols;
                }
                buildPanel();
            }
        });
        pwActions.addView(pwOpts);
        TextView pwInsert = panelButton("Insert", 14);
        pwInsert.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        pwInsert.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (generatedPassword.length() > 0) {
                    insertAtCursor(generatedPassword);
                }
            }
        });
        pwActions.addView(pwInsert);
        content.addView(pwActions);

        // Case converter
        content.addView(sectionLabel("Aa Case converter (selected / last sentence)"));
        LinearLayout caseRow = new LinearLayout(this);
        caseRow.setOrientation(LinearLayout.HORIZONTAL);
        String[][] cases = {
            {"UPPER", "upper"}, {"lower", "lower"},
            {"Title Case", "title"}, {"Sentence case", "sentence"}
        };
        for (final String[] c : cases) {
            TextView tv = panelButton(c[0], 13);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    feedback();
                    String source = captureSourceText();
                    if (source.trim().length() == 0) {
                        Toast.makeText(KeyboardService.this,
                                "Select text or type a sentence first",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String result;
                    if (c[1].equals("upper")) result = Tools.upper(source);
                    else if (c[1].equals("lower")) result = Tools.lower(source);
                    else if (c[1].equals("title")) result = Tools.title(source);
                    else result = Tools.sentence(source);
                    applyReplacement(source, result);
                }
            });
            caseRow.addView(tv);
        }
        content.addView(caseRow);

        scroll.addView(content);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(scroll);
        panelContainer.addView(col);
    }

    private TextView sectionLabel(String text) {
        TextView tv = barButton(text, 13, true);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setPadding(dp(2), dp(10), dp(2), dp(4));
        return tv;
    }

    private TextView toolRow(String label, final Runnable action) {
        TextView tv = panelButton(label, 15);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                feedback();
                action.run();
            }
        });
        return tv;
    }

    private String trimNumber(float v) {
        if (v == Math.floor(v)) return String.valueOf((long) v);
        return String.format(java.util.Locale.US, "%.2f", v);
    }

    private String currencyText(String[] pair, float rate) {
        double amount = 0;
        try {
            amount = currencyAmount.length() == 0 ? 0
                    : Double.parseDouble(currencyAmount);
        } catch (NumberFormatException ignored) { }
        double converted = amount * rate;
        return (currencyAmount.length() == 0 ? "0" : currencyAmount)
                + " " + pair[0] + " = "
                + String.format(java.util.Locale.US, "%,.2f", converted)
                + " " + pair[1];
    }


    // ------------------------------------------------------------- storage

    private void captureClipboard() {
        if (incognito || clipboardManager == null) return;
        try {
            ClipData clip = clipboardManager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            if (text == null) return;
            String item = text.toString().trim();
            if (item.length() == 0 || item.length() > 2000) return;
            if (!clipboardItems.isEmpty() && clipboardItems.get(0).equals(item)) return;
            clipboardItems.remove(item);
            clipboardItems.add(0, item);
            while (clipboardItems.size() > 30) {
                clipboardItems.remove(clipboardItems.size() - 1);
            }
            saveClipboard();
        } catch (Exception ignored) {
            // Clipboard access can be restricted; the panel still works
            // with whatever was captured while the keyboard was open.
        }
    }

    private void loadClipboard() {
        clipboardItems.clear();
        try {
            JSONArray arr = new JSONArray(prefs.getString(Prefs.KEY_CLIPBOARD, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                clipboardItems.add(arr.getString(i));
            }
        } catch (Exception ignored) { }
    }

    private void saveClipboard() {
        prefs.edit().putString(Prefs.KEY_CLIPBOARD,
                new JSONArray(clipboardItems).toString()).apply();
    }

    private void loadLearned() {
        loadWordMap(prefs.getString(Prefs.KEY_LEARNED + "_en", ""),
                Dictionary.learnedEn);
        loadWordMap(prefs.getString(Prefs.KEY_LEARNED + "_bn", ""),
                Dictionary.learnedBn);
        String raw = prefs.getString(Prefs.KEY_BIGRAMS, "");
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t");
            if (parts.length != 3) continue;
            try {
                Map<String, Integer> next = Dictionary.bigrams.get(parts[0]);
                if (next == null) {
                    next = new java.util.HashMap<String, Integer>();
                    Dictionary.bigrams.put(parts[0], next);
                }
                next.put(parts[1], Integer.parseInt(parts[2]));
            } catch (NumberFormatException ignored) { }
        }
    }

    private void loadWordMap(String raw, Map<String, Integer> into) {
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\t");
            if (parts.length != 2) continue;
            try {
                into.put(parts[0], Integer.parseInt(parts[1]));
            } catch (NumberFormatException ignored) { }
        }
    }

    private String saveWordMap(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            if (count++ >= 600) break;
            sb.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        }
        return sb.toString();
    }

    private void saveLearned() {
        StringBuilder bg = new StringBuilder();
        int count = 0;
        for (Map.Entry<String, Map<String, Integer>> e
                : Dictionary.bigrams.entrySet()) {
            for (Map.Entry<String, Integer> n : e.getValue().entrySet()) {
                if (count++ >= 1000) break;
                bg.append(e.getKey()).append('\t').append(n.getKey())
                        .append('\t').append(n.getValue()).append('\n');
            }
        }
        prefs.edit()
                .putString(Prefs.KEY_LEARNED + "_en",
                        saveWordMap(Dictionary.learnedEn))
                .putString(Prefs.KEY_LEARNED + "_bn",
                        saveWordMap(Dictionary.learnedBn))
                .putString(Prefs.KEY_BIGRAMS, bg.toString())
                .apply();
    }
}
