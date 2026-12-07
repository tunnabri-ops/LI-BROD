# Bornomala Keyboard

A complete Android keyboard (InputMethodService) for Bangla and English,
built with plain Java and the Android framework — no Gradle, no AndroidX,
no third-party libraries. APK size is about 125 KB.

Package: `com.bornomala.keyboard` · Version 1.0.0 · Min Android 7.0 (API 24)

## Install

1. Install `Bornomala-Keyboard.apk` (allow install from unknown sources if asked).
2. Open the app → **Step 1 · Enable Bornomala Keyboard** → turn it on.
3. **Step 2 · Select Bornomala Keyboard** → choose Bornomala.
4. Allow microphone permission if you want voice typing.

## Features

- **Bangla + English**, one-tap language switch on the bottom row.
  - Bangla **Direct** layout: kar (vowel signs) row on top, consonants in
    Bengali alphabetical order; long-press for independent vowels and
    ঙ ঞ ণ ড় ঢ় য় ক্ষ জ্ঞ; Shift shows ং ঃ ঁ ্ অ.
  - Bangla **Avro phonetic** layout: `ami` = আমি, `kemon` = কেমন,
    `bhalO` = ভালো, `bangladesh` = বাংলাদেশ, `Taka` = টাকা,
    `dhonybad` = ধন্যবাদ. Conjuncts form automatically.
- **Voice typing** (Android SpeechRecognizer, bn-BD / en-US following the
  current language, with partial results shown live).
- **Emoji panel** — 9 categories, ~900 emoji, recent row.
  GIF search is *not* included: it needs a GIF service API key, and no
  keyless source is reliable. The panel says so instead of faking results.
- **Themes** — Light, Dark, Bangladesh Green, Ocean, Purple, Sunset, plus
  your own photo as keyboard background.
- **Clipboard history** — last 30 copied texts, tap to paste,
  long-press to delete.
- **Glide typing** — swipe across letters (English and Bangla direct;
  in Avro mode the matched word is transliterated), with a visible trail
  and alternative candidates in the suggestion bar.
- **Word suggestions + next-word prediction** — bundled English/Bangla
  dictionaries, learns your words and word pairs locally on the phone.
  Nothing is learned in password fields or incognito mode.
- **Number row** — always visible (can be turned off in settings).
- **Writing fix** — on-device rule-based correction (spelling, spacing,
  punctuation, capitalisation, common Bangla/English typos) with
  Shorter / Longer rewrites. It is labelled "on-device" in the UI;
  there is no cloud AI behind it.
- **Undo** — restore accidentally deleted text (toolbar ↩).
- **Incognito mode** — nothing typed is learned or stored; clipboard
  capture and recent-emoji saving are paused.
- **Calculator panel** — full expression evaluator (+ − × ÷ % ^,
  parentheses, Bangla digits), insert result or expression.
- **Translate** Bangla ⇄ English via the free MyMemory service
  (internet required, anonymous free quota applies).
- **Fancy fonts** — 12 Unicode styles (bold, italic, script, circled,
  fullwidth, small caps, boxed, upside-down…; Latin letters/digits).
- **One-hand mode** (left/right) and **floating keyboard** mode.
- **Handwriting input** — draw one letter at a time; a $1 unistroke
  recogniser matches English letters, digits and common Bangla letters,
  with 5 candidates to tap.
- **Quick phrases** — built-in Bangla/English phrases, add your own from
  the current text, long-press to delete.
- **Text shortcuts** — type `ty` + space → "thank you" (built-ins plus
  your own, managed in app settings).
- **Spacebar cursor control** — slide left/right on the spacebar.
- **Sticker maker** — make a sticker from your photo with a caption in
  the app; send it from the keyboard sticker panel. Apps that support
  image insertion receive it directly (`commitContent`); others get a
  share sheet.
- **Google search** from the keyboard for the selected/last text.
- **Bangla date** insert (Bengali calendar + Gregorian date in Bangla),
  **currency converter** with manual editable rates (labelled as manual,
  never presented as live), **password generator**, **case converter**.
- Numeric keypad automatically for number/phone fields; password fields
  get no suggestions, learning or clipboard capture.

### Honest limitations

- **GIF search**: not included (needs a GIF API key).
- **OCR**: ML Kit is not bundled in this build environment, so there is
  no built-in OCR. ⋯ → OCR opens Google Lens; copy the recognised text
  and insert it from the clipboard panel.
- **QR scan**: no QR decoder library is bundled. ⋯ → QR uses an
  installed QR scanner app (ZXing intent); the result is copied for
  insertion from the clipboard panel. If no scanner is installed, the
  app says so and suggests Lens.
- **Writing fix** is local rules, not cloud AI grammar correction.
- **Translate** depends on the free MyMemory service and internet.
- **Currency rates** are manual values you edit in settings.
- Handwriting is a basic unistroke recogniser — one character at a time.

## Build

```sh
./build-apk.sh
```

Uses the shared toolchain in `../.android-toolchain`
(aapt2 + javac + d8 + zipalign + apksigner, debug-signed).

## Tests

Desktop JVM unit tests for the pure-Java engines:

```sh
javac -encoding UTF-8 -d /tmp/bk-test \
  src/com/bornomala/keyboard/{Avro,Dictionary,WritingFix,Calculator,FancyText,Tools,Handwriting}.java \
  tests/AvroTest.java tests/EngineTest.java
java -cp /tmp/bk-test AvroTest
java -cp /tmp/bk-test EngineTest
```

UI previews (rendered from the real layouts/themes) are in `previews/`,
regenerable with `python3 render-previews.py`.
