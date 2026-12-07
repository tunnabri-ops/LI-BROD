#!/usr/bin/env python3
"""Render UI preview images of the Bornomala keyboard.

These previews mirror the real layouts, themes, suggestion bar and
toolbar implemented in the Android app (Layouts.java / Prefs.java),
drawn with PIL so the user can see the design before installing.
"""
import os
from PIL import Image, ImageDraw, ImageFont

BN_FONT = "/usr/share/fonts/truetype/noto/NotoSansBengali-SemiBold.ttf"
BN_FONT_R = "/usr/share/fonts/truetype/noto/NotoSansBengali-Regular.ttf"
EN_FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
EN_FONT_R = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
EMOJI_FONT = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "previews")
os.makedirs(OUT, exist_ok=True)

W = 1080


def font(path, size):
    return ImageFont.truetype(path, size)


def text_w(draw, s, f):
    b = draw.textbbox((0, 0), s, font=f)
    return b[2] - b[0], b[3] - b[1], b


def draw_center(draw, cx, cy, s, f, fill):
    w, h, b = text_w(draw, s, f)
    draw.text((cx - w / 2 - b[0], cy - h / 2 - b[1]), s, font=f, fill=fill)


def is_bangla(s):
    return any("\u0980" <= ch <= "\u09ff" for ch in s)


def key_font(label, size=52):
    if label == "।":
        return font(EN_FONT_R, size)
    if is_bangla(label):
        return font(BN_FONT, size)
    return font(EN_FONT_R, size)


def paste_emoji(img, cx, cy, icon, target=62):
    layer = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    try:
        ld.text((8, 8), icon, font=font(EMOJI_FONT, 109), embedded_color=True)
    except Exception:
        return False
    layer = layer.resize((target, target), Image.LANCZOS)
    img.paste(layer, (int(cx - target / 2), int(cy - target / 2)), layer)
    return True


def draw_keyboard(rows, theme, suggestions, toolbar_icons, filename,
                  glide_points=None, app_bar=None):
    row_h = 148
    sug_h = 112
    tool_h = 104
    app_h = 300 if app_bar else 0
    H = app_h + sug_h + tool_h + row_h * len(rows) + 24
    img = Image.new("RGB", (W, H), theme["bar"])
    d = ImageDraw.Draw(img, "RGBA")

    y = 0
    if app_bar:
        d.rectangle([0, 0, W, app_h], fill=(245, 247, 245))
        d.rectangle([0, 0, W, 120], fill=(0, 106, 78))
        draw_center(d, 200, 60, app_bar[0],
                    font(BN_FONT if is_bangla(app_bar[0]) else EN_FONT, 44),
                    (255, 255, 255))
        # chat bubble with typed text
        bubble = app_bar[1]
        bf = font(BN_FONT_R if is_bangla(bubble) else EN_FONT_R, 46)
        bw, bh, _ = text_w(d, bubble, bf)
        x1 = W - 60 - bw - 56
        d.rounded_rectangle([x1, 160, W - 60, 160 + bh + 52], radius=36,
                            fill=(220, 242, 231))
        draw_center(d, (x1 + W - 60) / 2, 160 + (bh + 52) / 2, bubble, bf,
                    (27, 42, 36))
        y = app_h

    # Suggestion chips
    d.rectangle([0, y, W, y + sug_h], fill=theme["bar"])
    chip_w = (W - 48) / 3
    for i, s in enumerate(suggestions):
        x0 = 16 + i * (chip_w + 8)
        d.rounded_rectangle([x0, y + 16, x0 + chip_w, y + sug_h - 16],
                            radius=40, fill=theme["key"])
        draw_center(d, x0 + chip_w / 2, y + sug_h / 2, s,
                    font(BN_FONT if is_bangla(s) else EN_FONT, 46),
                    theme["text"])
    y += sug_h

    # Toolbar
    d.rectangle([0, y, W, y + tool_h], fill=theme["bar"])
    slot = W / len(toolbar_icons)
    for i, icon in enumerate(toolbar_icons):
        cx = slot * i + slot / 2
        if icon in ("⋯",):
            draw_center(d, cx, y + tool_h / 2, icon, font(EN_FONT, 64),
                        theme["text"])
        elif not paste_emoji(img, cx, y + tool_h / 2, icon, 64):
            draw_center(d, cx, y + tool_h / 2, icon, font(EN_FONT, 52),
                        theme["text"])
    y += tool_h

    # Keys
    d.rectangle([0, y, W, H], fill=theme["bg"])
    key_centers = {}
    for r, row in enumerate(rows):
        total = sum(k[1] for k in row)
        x = 10
        usable = W - 20
        for label, weight, kind in row:
            kw = usable * weight / total
            if label:
                fill = theme["accent"] if kind == "accent" else \
                    theme["special"] if kind == "special" else theme["key"]
                d.rounded_rectangle(
                    [x + 5, y + r * row_h + 6, x + kw - 5,
                     y + (r + 1) * row_h - 6],
                    radius=22, fill=fill)
                color = (255, 255, 255) if kind == "accent" else theme["text"]
                size = 50 if len(label) <= 2 else 34
                if label == "।":
                    d.line([x + kw / 2, y + r * row_h + row_h / 2 - 26,
                            x + kw / 2, y + r * row_h + row_h / 2 + 26],
                           fill=color, width=7)
                else:
                    draw_center(d, x + kw / 2, y + r * row_h + row_h / 2,
                                label, key_font(label, size), color)
                key_centers[label] = (x + kw / 2, y + r * row_h + row_h / 2)
            x += kw

    if glide_points:
        pts = [key_centers[p] for p in glide_points if p in key_centers]
        if len(pts) > 1:
            d.line(pts, fill=theme["accent"] + (190,), width=16, joint="curve")
            for px, py in pts:
                d.ellipse([px - 13, py - 13, px + 13, py + 13],
                          fill=theme["accent"] + (220,))

    path = os.path.join(OUT, filename)
    img.save(path)
    print(path, img.size)
    return path


def K(label, weight=1, kind="key"):
    return (label, weight, kind)


DARK = {"bg": (22, 24, 29), "key": (42, 46, 55), "special": (31, 34, 41),
        "text": (236, 239, 241), "accent": (0, 166, 118), "bar": (28, 31, 38)}
LIGHT = {"bg": (227, 240, 233), "key": (255, 255, 255),
         "special": (196, 222, 210), "text": (18, 59, 44),
         "accent": (0, 106, 78), "bar": (237, 245, 240)}

# 1. Dark Bangla direct layout
bn_rows = [
    [K(c) for c in "১২৩৪৫৬৭৮৯০"],
    [K(c) for c in ["া", "ি", "ী", "ু", "ূ", "ৃ", "ে", "ৈ", "ো", "ৌ"]],
    [K(c) for c in "কখগঘচছজঝটঠ"],
    [K(c) for c in "ডঢতথদধনপফব"],
    [K("⇧", 1.5, "special")] + [K(c) for c in "ভমযরলশষসহ"]
    + [K("⌫", 1.5, "special")],
    [K("?123", 1.4, "special"), K("😊", 1, "special"), K("EN", 1.2, "special"),
     K("বাংলা", 4.2), K("।"), K("↵", 1.6, "accent")],
]
draw_keyboard(bn_rows, DARK, ["ভালোবাসা", "ভালোবাসি", "ভালো"],
              ["🎤", "😊", "📋", "🧮", "✨", "↩", "🕶", "⋯", "⚙"],
              "preview-1-bangla-dark.png",
              app_bar=("বর্ণমালা", "কেমন আছো? আমি ভালো"))

# 2. Light English with glide trail
en_rows = [
    [K(c) for c in "1234567890"],
    [K(c) for c in "qwertyuiop"],
    [K("", 0.5)] + [K(c) for c in "asdfghjkl"] + [K("", 0.5)],
    [K("⇧", 1.5, "special")] + [K(c) for c in "zxcvbnm"]
    + [K("⌫", 1.5, "special")],
    [K("?123", 1.4, "special"), K("😊", 1, "special"), K("বাং", 1.2, "special"),
     K("English", 4.2), K("."), K("↵", 1.6, "accent")],
]
draw_keyboard(en_rows, LIGHT, ["hello", "help", "hell"],
              ["🎤", "😊", "📋", "🧮", "✨", "↩", "🕶", "⋯", "⚙"],
              "preview-2-english-light-glide.png",
              glide_points=["h", "e", "l", "l", "o"],
              app_bar=("Bornomala", "hello, how are you?"))

# 3. More-tools menu panel (dark)
menu_items = [
    ("🌐", "Translate"), ("✨", "Writing fix"), ("𝔽", "Fancy font"),
    ("✍️", "Handwriting"), ("💬", "Phrases"), ("⚡", "Shortcuts"),
    ("🖼️", "Stickers"), ("🔍", "Search"), ("📷", "OCR / Lens"),
    ("▦", "QR scan"), ("📅", "Bangla date"), ("💱", "Currency"),
    ("🔑", "Password"), ("Aa", "Case"), ("↩", "Undo"),
    ("🕶", "Incognito"), ("🤏", "One-hand"), ("🪟", "Floating"),
    ("🎤", "Voice"), ("⚙", "Settings"),
]
cols = 4
cell_w = W / cols
cell_h = 190
rows_n = (len(menu_items) + cols - 1) // cols
H = 120 + rows_n * cell_h + 30
img = Image.new("RGB", (W, H), DARK["bg"])
d = ImageDraw.Draw(img, "RGBA")
d.rectangle([0, 0, W, 120], fill=DARK["bar"])
draw_center(d, 150, 60, "⌨ ABC", font(EN_FONT, 40), DARK["text"])
draw_center(d, W / 2 + 60, 60, "More tools", font(EN_FONT, 44), DARK["text"])
for i, (icon, label) in enumerate(menu_items):
    cx = (i % cols) * cell_w + cell_w / 2
    cy = 120 + (i // cols) * cell_h + cell_h / 2
    if icon in ("𝔽", "▦", "Aa"):
        draw_center(d, cx, cy - 34, icon, font(EN_FONT, 60), DARK["text"])
    elif not paste_emoji(img, cx, cy - 34, icon, 76):
        draw_center(d, cx, cy - 34, icon, font(EN_FONT, 56), DARK["text"])
    draw_center(d, cx, cy + 52, label, font(EN_FONT_R, 34), DARK["text"])
path = os.path.join(OUT, "preview-3-more-tools-menu.png")
img.save(path)
print(path, img.size)
