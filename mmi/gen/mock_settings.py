"""Mock-ups (PNG only, nothing for the unit): settings screen, its sub-menus,
and the engine page in several skins / accent colours / languages."""
import math
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFont

sys.path.insert(0, "/home/claude/src/p4/gen")
import gen_p3 as g  # noqa: E402

W, H, SS = 800, 298, 2
F = g.f
S = g.S
TEXT = (235, 238, 245)
DIM = (165, 173, 188)
HINT = (120, 128, 145)
NP = 5

ACCENTS = {
    "red": (215, 30, 40), "blue": (40, 130, 235), "green": (40, 190, 110),
    "orange": (245, 140, 30), "white": (225, 230, 238),
}
T = {
    "pl": {
        "settings": "USTAWIENIA", "accent": "Kolor akcentu", "skin": "Skórka", "lang": "Język",
        "back": "Wstecz", "red": "Czerwony", "blue": "Niebieski", "green": "Zielony",
        "orange": "Pomarańczowy", "white": "Biały", "audi": "Audi", "carbon": "Carbon",
        "black": "Czysta czerń", "pl": "Polski", "en": "English",
        "hint0": "klik: wejdź   ·   rolka: strona   ·   przytrzymaj: mapa",
        "hint1": "rolka: wybór   ·   klik: zatwierdź   ·   przytrzymaj: mapa",
        "engine": "SILNIK", "oil": "OLEJ SILNIKA", "cool": "PŁYN CHŁODZĄCY", "gbx": "OLEJ SKRZYNI",
        "boost": "DOŁADOWANIE bar", "rpm": "OBROTY /min", "speed": "PRĘDKOŚĆ km/h",
        "hintp": "rolka góra/dół: strona   ·   przytrzymaj: mapa",
    },
    "en": {
        "settings": "SETTINGS", "accent": "Accent colour", "skin": "Skin", "lang": "Language",
        "back": "Back", "red": "Red", "blue": "Blue", "green": "Green", "orange": "Orange",
        "white": "White", "audi": "Audi", "carbon": "Carbon", "black": "Pure black",
        "pl": "Polski", "en": "English",
        "hint0": "click: open   ·   roller: page   ·   hold: map",
        "hint1": "roller: select   ·   click: confirm   ·   hold: map",
        "engine": "ENGINE", "oil": "ENGINE OIL", "cool": "COOLANT", "gbx": "GEARBOX OIL",
        "boost": "BOOST bar", "rpm": "ENGINE rpm", "speed": "SPEED km/h",
        "hintp": "roller up/down: page   ·   hold: map",
    },
}


# carbon look; P4c had tow 7, base 10, hi 46, lo 30, sheen 0.45, tint (1, 1, 1.08)
CARBON = {"tow": 5, "base": 6, "hi": 17.0, "lo": 9.0, "sheen": 0.25, "tint": (0.92, 1.0, 1.18)}


def background(skin):
    if skin == "audi":
        return g.audi_background()
    w, h = W * SS, H * SS
    if skin == "black":
        return Image.new("RGBA", (w, h), (0, 0, 0, 255))
    # carbon: 2x2 twill weave, each tow shaded like a round fibre bundle,
    # horizontal and vertical tows catch the light differently, plus a soft
    # diagonal sheen across the whole screen
    import numpy as np
    c = int(CARBON['tow'] * SS)     # tow width in pixels on screen
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    i = (xx // c).astype(int)
    j = (yy // c).astype(int)
    horiz = ((i + j) // 2) % 2 == 0
    fx = (xx % c) / c
    fy = (yy % c) / c
    across = np.where(horiz, fy, fx)          # position across the tow
    along = np.where(horiz, fx, fy)           # position along the tow
    round_ = np.sin(across * np.pi) ** 0.8    # bright middle, dark edges
    level = np.where(horiz, CARBON['hi'], CARBON['lo'])  # the two directions differ
    v = CARBON['base'] + level * round_ * (0.85 + 0.15 * np.sin(along * np.pi))
    dx = (xx - w / 2) / (w / 2)
    dy = (yy - h * 0.3) / h
    v *= 1.1 - 0.4 * (dx * dx + dy * dy)
    sheen = np.exp(-((xx - w * 0.62) * 0.5 + (yy - h * 0.1)) ** 2 / (2 * (w * 0.16) ** 2))
    v = v * (1 + CARBON['sheen'] * sheen)
    v = np.clip(v, 0, 255)
    rgb = np.stack([v * CARBON['tint'][0], v * CARBON['tint'][1], v * CARBON['tint'][2]], axis=-1).clip(0, 255).astype(np.uint8)
    base = Image.fromarray(rgb, "RGB")
    return base.convert("RGBA")


def panel(im, x0, y0, x1, y1, accent, skin, bar=True, hi=False):
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    fill = (8, 11, 19, 205) if skin != "black" else (10, 10, 12, 255)
    if hi:
        fill = (28, 34, 48, 235) if skin != "black" else (26, 26, 30, 255)
    edge = (190, 200, 215, 95) if not hi else accent + (200,)
    d.rounded_rectangle(S(x0, y0, x1, y1), radius=4 * SS, fill=fill, outline=edge, width=SS)
    if skin != "black":
        for i in range(6):
            d.line(S(x0 + 2, y0 + 1 + i, x1 - 2, y0 + 1 + i), fill=(255, 255, 255, 6 - i), width=SS)
    if bar:
        d.rectangle(S(x0 + 1, y0, x0 + 26, y0 + 2), fill=accent + (255,))
    if hi:
        d.rectangle(S(x0 + 1, y0 + 4, x0 + 4, y1 - 4), fill=accent + (255,))
    im.alpha_composite(layer)


def frame(skin, accent, page, title):
    im = background(skin)
    d = ImageDraw.Draw(im)
    g.centred(d, 14, title, F("Inter-SemiBold.otf", 15), (205, 212, 225))
    for i in range(NP):
        cx = 400 + (i - (NP - 1) / 2) * 16
        if i == page - 1:
            d.rectangle(S(cx - 6, 41, cx + 6, 44), fill=accent)
        else:
            d.rectangle(S(cx - 4, 42, cx + 4, 43), fill=(110, 118, 135))
    d.text(S(170, 14), f"{page}/{NP}", fill=accent, font=F("Inter-Bold.otf", 15))
    return im


def done(im, hint):
    d = ImageDraw.Draw(im)
    g.centred(d, 244, hint, F("Inter-Medium.otf", 11), HINT)
    return im.convert("RGB").resize((W, H), Image.LANCZOS)


def menu(skin, accent_name, lang, title, rows, sel, hint, checked=None, crumb=None):
    """rows: list of (label, value or None, is_back)."""
    accent = ACCENTS[accent_name]
    t = T[lang]
    im = frame(skin, accent, 5, title)
    x0, x1, top, rh, gap = 200, 600, 56, 32, 4
    if crumb:
        d = ImageDraw.Draw(im)
        d.text(S(x0, top - 2), crumb, fill=DIM, font=F("Inter-SemiBold.otf", 11))
        top += 14
        rh = 24 if len(rows) > 4 else 28
        gap = 3 if len(rows) > 4 else 4
    for i, r in enumerate(rows):
        y = top + i * (rh + gap)
        panel(im, x0, y, x1, y + rh, accent, skin, bar=False, hi=(i == sel))
    d = ImageDraw.Draw(im)
    lab = F("Inter-SemiBold.otf", 15)
    val = F("Inter-Medium.otf", 13)
    for i, (label, value, back) in enumerate(rows):
        y = top + i * (rh + gap)
        cy = y + rh / 2
        col = TEXT if i == sel else (200, 206, 218)
        tx = x0 + 18
        if back:
            d.text(S(tx, cy - 10), "‹  " + label, fill=col, font=lab)
            continue
        if checked is not None:
            # colour swatch in the accent list
            if label in [t[k] for k in ACCENTS]:
                key = [k for k in ACCENTS if t[k] == label][0]
                d.rounded_rectangle(S(tx, cy - 6, tx + 12, cy + 6), radius=2 * SS, fill=ACCENTS[key])
                tx += 22
        d.text(S(tx, cy - 9.5), label, fill=col, font=lab)
        right = x1 - 16
        if value:
            vw = d.textlength(value + "  ›", font=val) / SS
            d.text(S(right - vw, cy - 8), value + "  ›", fill=DIM, font=val)
        if checked is not None and label == checked:
            d.text(S(right - 14, cy - 11), "✓", fill=accent, font=F("Inter-Bold.otf", 16))
    return done(im, hint)


def engine(skin, accent_name, lang):
    accent = ACCENTS[accent_name]
    t = T[lang]
    im = frame(skin, accent, 4, t["engine"])
    X0, TW, GAP = 163, 150, 12
    for i in range(3):
        x = X0 + i * (TW + GAP)
        panel(im, x, 54, x + TW, 178, accent, skin)
    panel(im, X0, 182, X0 + 3 * TW + 2 * GAP, 232, accent, skin, bar=False)
    d = ImageDraw.Draw(im)
    label, unit, small = F("Inter-SemiBold.otf", 12), F("Inter-Medium.otf", 16), F("Inter-SemiBold.otf", 11)
    big, mid = F("InterDisplay-Bold.otf", 52), F("InterDisplay-SemiBold.otf", 21)
    for i, (k, v) in enumerate((("oil", 96), ("cool", 90), ("gbx", 71))):
        x = X0 + i * (TW + GAP)
        cx = x + TW / 2
        lw = d.textlength(t[k], font=label) / SS
        d.text(S(cx - lw / 2, 64), t[k], fill=DIM, font=label)
        vw = d.textlength(str(v), font=big) / SS
        d.text(S(cx - vw / 2, 80), str(v), fill=TEXT, font=big)
        uw = d.textlength("°C", font=unit) / SS
        d.text(S(cx - uw / 2, 152), "°C", fill=DIM, font=unit)
    for cx, k, v in ((250, "boost", "1.4"), (400, "rpm", "2350"), (550, "speed", "0")):
        w = d.textlength(t[k], font=small) / SS
        d.text(S(cx - w / 2, 186), t[k], fill=DIM, font=small)
        w = d.textlength(v, font=mid) / SS
        d.text(S(cx - w / 2, 200), v, fill=TEXT, font=mid)
    for xs in (325, 475):
        d.line(S(xs, 190, xs, 226), fill=(80, 88, 105), width=SS)
    return done(im, t["hintp"])


def top_menu(skin, accent, lang, sel):
    t = T[lang]
    rows = [(t["accent"], t[accent], False), (t["skin"], t[skin], False),
            (t["lang"], t[lang], False), (t["back"], None, True)]
    return menu(skin, accent, lang, t["settings"], rows, sel, t["hint0"])


def sub(skin, accent, lang, what, sel):
    t = T[lang]
    keys = {"accent": list(ACCENTS), "skin": ["audi", "carbon", "black"], "lang": ["pl", "en"]}[what]
    cur = {"accent": accent, "skin": skin, "lang": lang}[what]
    rows = [(t[k], None, False) for k in keys] + [(t["back"], None, True)]
    crumb = t["settings"] + "  ›  " + t[what]
    return menu(skin, accent, lang, t["settings"], rows, sel, t["hint1"], checked=t[cur], crumb=crumb)


def sheet(items, cols, out, title):
    pad, lab = 24, 30
    rows = (len(items) + cols - 1) // cols
    sw, sh = W + pad, H + lab + pad
    im = Image.new("RGB", (pad + cols * sw, 64 + rows * sh), (240, 241, 244))
    d = ImageDraw.Draw(im)
    d.text((pad, 18), title, fill=(20, 22, 28), font=ImageFont.truetype(g.INTER + "Inter-Bold.otf", 26))
    fl = ImageFont.truetype(g.INTER + "Inter-SemiBold.otf", 17)
    for i, (cap, pic) in enumerate(items):
        x = pad + (i % cols) * sw
        y = 64 + (i // cols) * sh
        d.text((x, y + 4), cap, fill=(40, 44, 54), font=fl)
        im.paste(pic, (x, y + lab))
    im.save(out, optimize=True)


if __name__ == "__main__":
    out = sys.argv[1]
    flow = [
        ("1. Strona 5 „Ustawienia” – klik wchodzi do listy", top_menu("audi", "red", "pl", 0)),
        ("2. Kolor akcentu – rolka przesuwa, ✓ = obecny", sub("audi", "red", "pl", "accent", 1)),
        ("3. Po wyborze niebieskiego – zmiana od razu", sub("audi", "blue", "pl", "accent", 1)),
        ("4. Na końcu każdej listy „Wstecz”", sub("audi", "blue", "pl", "accent", 5)),
        ("5. Skórka", sub("carbon", "blue", "pl", "skin", 1)),
        ("6. Język", sub("audi", "red", "pl", "lang", 1)),
    ]
    sheet(flow, 2, out + "/podglad_1_menu.png", "ClusterMap – ekran ustawień (podgląd)")
    look = [
        ("Audi + czerwony (jak teraz)", engine("audi", "red", "pl")),
        ("Audi + biały", engine("audi", "white", "pl")),
        ("Carbon + niebieski", engine("carbon", "blue", "pl")),
        ("Carbon + pomarańczowy", engine("carbon", "orange", "pl")),
        ("Czysta czerń + zielony", engine("black", "green", "pl")),
        ("English: Audi + czerwony", engine("audi", "red", "en")),
        ("English: ustawienia", top_menu("black", "red", "en", 2)),
        ("English: Language", sub("black", "red", "en", "lang", 1)),
    ]
    sheet(look, 2, out + "/podglad_2_skorki.png", "ClusterMap – skórki, kolory i język (podgląd)")
