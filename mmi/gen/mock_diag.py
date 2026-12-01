"""Mock-ups (PNG only): vehicle data sub-pages DPF and fault codes,
fault detail, clear confirmation, DPF regeneration warning."""
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, "/home/claude/src/p4/gen")
import gen_p3 as g  # noqa: E402
import mock_settings as m  # noqa: E402

F, S = m.F, m.S
TEXT, DIM, HINT = m.TEXT, m.DIM, m.HINT
RED = (215, 30, 40)
AMBER = (245, 170, 40)
GREEN = (70, 200, 120)
SKIN = "audi"
ACC = m.ACCENTS["red"]


def frame(title, page=None, pages=3):
    im = m.background(SKIN)
    d = ImageDraw.Draw(im)
    g.centred(d, 14, title, F("Inter-SemiBold.otf", 15), (205, 212, 225))
    if page:
        for i in range(pages):
            cx = 400 + (i - (pages - 1) / 2) * 16
            if i == page - 1:
                d.rectangle(S(cx - 6, 41, cx + 6, 44), fill=ACC)
            else:
                d.rectangle(S(cx - 4, 42, cx + 4, 43), fill=(110, 118, 135))
        d.text(S(170, 14), f"{page}/{pages}", fill=ACC, font=F("Inter-Bold.otf", 15))
    else:
        d.rectangle(S(392, 41, 408, 43), fill=ACC)
    return im


def panel(im, x0, y0, x1, y1, bar=True, hi=False):
    m.panel(im, x0, y0, x1, y1, ACC, SKIN, bar=bar, hi=hi)


def ctext(d, cx, y, t, font, fill):
    w = d.textlength(t, font=font) / m.SS
    d.text(S(cx - w / 2, y), t, fill=fill, font=font)


def rtext(d, rx, y, t, font, fill):
    w = d.textlength(t, font=font) / m.SS
    d.text(S(rx - w, y), t, fill=fill, font=font)


def dpf(regen=False):
    im = frame("DPF", 2)
    X0, TW, GAP = 163, 150, 12
    for i in range(3):
        x = X0 + i * (TW + GAP)
        panel(im, x, 54, x + TW, 136)
    panel(im, X0, 140, X0 + 3 * TW + 2 * GAP, 178, bar=False)
    panel(im, X0, 182, X0 + 3 * TW + 2 * GAP, 232, bar=False)
    d = ImageDraw.Draw(im)
    lab, big, unit = F("Inter-SemiBold.otf", 12), F("InterDisplay-Bold.otf", 40), F("Inter-Medium.otf", 14)
    small, mid = F("Inter-SemiBold.otf", 11), F("InterDisplay-SemiBold.otf", 21)
    tiles = [("SADZA OBLICZONA", "18.4", "g"), ("SADZA ZMIERZONA", "16.9", "g"), ("OD WYPALANIA", "286", "km")]
    if regen:
        tiles = [("SADZA OBLICZONA", "9.7", "g"), ("SADZA ZMIERZONA", "11.2", "g"), ("OD WYPALANIA", "0", "km")]
    for i, (name, v, u) in enumerate(tiles):
        cx = X0 + i * (TW + GAP) + TW / 2
        ctext(d, cx, 62, name, lab, DIM)
        vw = d.textlength(v, font=big) / m.SS
        uw = d.textlength(u, font=unit) / m.SS
        x = cx - (vw + 4 + uw) / 2
        d.text(S(x, 78), v, fill=TEXT, font=big)
        d.text(S(x + vw + 4, 100), u, fill=DIM, font=unit)
    # fill bar with the regeneration threshold
    bx0, bx1, by = X0 + 16, X0 + 260, 156
    fill = 0.40 if regen else 0.74
    d.text(S(X0 + 16, 143), "ZAPEŁNIENIE", fill=DIM, font=small)
    d.rectangle(S(bx0, by, bx1, by + 8), fill=(45, 52, 68))
    col = AMBER if regen else (TEXT if fill < 0.85 else RED)
    d.rectangle(S(bx0, by, bx0 + (bx1 - bx0) * fill, by + 8), fill=col)
    tx = bx0 + (bx1 - bx0) * 0.92
    d.rectangle(S(tx, by - 3, tx + 1, by + 11), fill=RED)
    d.text(S(bx1 + 10, 147), f"{int(fill * 100)} %", fill=TEXT, font=F("InterDisplay-SemiBold.otf", 20))
    st = "WYPALANIE 62 %" if regen else "Brak regeneracji"
    rtext(d, X0 + 3 * TW + 2 * GAP - 14, 150, st, F("Inter-SemiBold.otf", 13), AMBER if regen else DIM)
    for cx, name, v in ((250, "RÓŻNICA CIŚNIEŃ mbar", "42" if not regen else "18"),
                        (400, "TEMP. PRZED DPF °C", "312" if not regen else "618"),
                        (550, "POPIÓŁ g", "21")):
        ctext(d, cx, 186, name, small, DIM)
        ctext(d, cx, 200, v, mid, TEXT)
    for xs in (325, 475):
        d.line(S(xs, 190, xs, 226), fill=(80, 88, 105), width=m.SS)
    return m.done(im, "rolka: SILNIK · DPF · BŁĘDY   ·   klik: menu   ·   przytrzymaj: mapa")


def errors_card():
    im = frame("BŁĘDY SILNIKA", 3)
    panel(im, 200, 56, 600, 216)
    d = ImageDraw.Draw(im)
    d.text(S(222, 70), "3", fill=TEXT, font=F("InterDisplay-Bold.otf", 52))
    d.text(S(262, 82), "zapisane błędy", fill=TEXT, font=F("Inter-SemiBold.otf", 17))
    d.text(S(262, 104), "1 aktywny  ·  2 zapamiętane", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(222, 136), "Ostatni odczyt: 21:40", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(222, 182), "Otwórz listę  ›", fill=ACC, font=F("Inter-SemiBold.otf", 15))
    return m.done(im, "rolka: SILNIK · DPF · BŁĘDY   ·   klik: otwórz   ·   przytrzymaj: mapa")


ROWS = [("P0401", "Niewystarczający przepływ EGR", "aktywny", RED),
        ("P2002", "Sprawność filtra DPF poniżej progu", "zapamiętany", AMBER),
        ("P0380", "Świece żarowe – obwód A", "zapamiętany", AMBER)]


def err_list(sel, moving=False):
    im = frame("BŁĘDY SILNIKA")
    items = len(ROWS) + 3
    top, rh, step = 54, 24, 28
    for i in range(items):
        y = top + i * step
        panel(im, 200, y, 600, y + rh, bar=False, hi=(i == sel))
    d = ImageDraw.Draw(im)
    f15, f12 = F("Inter-SemiBold.otf", 15), F("Inter-Medium.otf", 12)
    for i in range(items):
        y = top + i * step
        cy = y + rh / 2
        col = TEXT if i == sel else (200, 206, 218)
        if i < len(ROWS):
            code, desc, st, c = ROWS[i]
            d.ellipse(S(214, cy - 3, 220, cy + 3), fill=c)
            d.text(S(228, cy - 9.5), code, fill=col, font=f15)
            d.text(S(290, cy - 7.5), desc, fill=DIM, font=f12)
            rtext(d, 586, cy - 7.5, "›", f12, DIM)
        elif i == len(ROWS):
            d.text(S(218, cy - 9.5), "↻  Odczytaj ponownie", fill=col, font=f15)
        elif i == len(ROWS) + 1:
            if moving:
                d.text(S(218, cy - 9.5), "Kasuj błędy", fill=(110, 118, 135), font=f15)
                rtext(d, 586, cy - 7.5, "tylko na postoju", f12, (110, 118, 135))
            else:
                d.text(S(218, cy - 9.5), "Kasuj błędy", fill=col, font=f15)
        else:
            d.text(S(218, cy - 9.5), "‹  Wstecz", fill=col, font=f15)
    return m.done(im, "rolka: wybór   ·   klik: zatwierdź   ·   przytrzymaj: mapa")


def err_detail():
    im = frame("BŁĘDY SILNIKA  ›  P0401")
    panel(im, 170, 52, 630, 198)
    panel(im, 200, 204, 600, 228, bar=False, hi=True)
    d = ImageDraw.Draw(im)
    d.text(S(188, 60), "P0401", fill=TEXT, font=F("InterDisplay-Bold.otf", 28))
    # status chip
    d.rounded_rectangle(S(282, 66, 352, 84), radius=3 * m.SS, fill=RED)
    ctext(d, 317, 67.5, "AKTYWNY", F("Inter-Bold.otf", 11), (255, 255, 255))
    d.text(S(188, 96), "Niewystarczający przepływ recyrkulacji spalin (EGR)", fill=TEXT, font=F("Inter-SemiBold.otf", 14))
    d.text(S(188, 116), "Rodzaj usterki: sygnał za niski", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(188, 134), "Wystąpił 3 razy  ·  przebieg 214 530 km", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.line(S(188, 156, 612, 156), fill=(60, 68, 85), width=m.SS)
    small, mid = F("Inter-SemiBold.otf", 10), F("InterDisplay-SemiBold.otf", 16)
    d.text(S(188, 166), "W chwili błędu:", fill=(130, 138, 155), font=F("Inter-Medium.otf", 11))
    for cx, name, v in ((330, "OBROTY /min", "1850"), (450, "PŁYN °C", "88"), (565, "PRĘDKOŚĆ km/h", "62")):
        ctext(d, cx, 160, name, small, DIM)
        ctext(d, cx, 174, v, mid, TEXT)
    d.text(S(218, 207), "‹  Wstecz", fill=TEXT, font=F("Inter-SemiBold.otf", 15))
    return m.done(im, "klik: wstecz do listy   ·   przytrzymaj: mapa")


def confirm():
    im = frame("BŁĘDY SILNIKA  ›  KASOWANIE")
    panel(im, 200, 56, 600, 146)
    panel(im, 200, 154, 600, 182, bar=False, hi=True)
    panel(im, 200, 188, 600, 216, bar=False)
    d = ImageDraw.Draw(im)
    d.text(S(220, 66), "Skasować wszystkie błędy silnika?", fill=TEXT, font=F("Inter-SemiBold.otf", 16))
    d.text(S(220, 92), "Auto stoi – silnik może pracować.", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(220, 110), "Gotowość diagnostyczna (readiness) zostanie", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(220, 126), "wyzerowana – po kasowaniu trzeba pojeździć.", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(218, 159), "Nie", fill=TEXT, font=F("Inter-SemiBold.otf", 15))
    d.text(S(218, 193), "Tak, skasuj", fill=(200, 206, 218), font=F("Inter-SemiBold.otf", 15))
    return m.done(im, "rolka: wybór   ·   klik: zatwierdź   ·   przytrzymaj: mapa")


def result():
    im = frame("BŁĘDY SILNIKA  ›  KASOWANIE")
    panel(im, 200, 70, 600, 186)
    d = ImageDraw.Draw(im)
    d.ellipse(S(222, 92, 262, 132), outline=GREEN, width=3 * m.SS)
    d.line(S(232, 112, 240, 120, 253, 103), fill=GREEN, width=3 * m.SS)
    d.text(S(280, 90), "Błędy skasowane", fill=TEXT, font=F("Inter-SemiBold.otf", 17))
    d.text(S(280, 114), "Ponowny odczyt: 0 błędów", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.text(S(222, 152), "Za chwilę powrót do listy", fill=(110, 118, 135), font=F("Inter-Medium.otf", 12))
    return m.done(im, "przytrzymaj: mapa")


def warning():
    im = m.background(SKIN)
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.rounded_rectangle(S(176, 60, 623, 214), radius=6 * m.SS, fill=(14, 10, 6, 235),
                         outline=AMBER + (220,), width=2 * m.SS)
    im.alpha_composite(layer)
    d = ImageDraw.Draw(im)
    # flame-ish DPF symbol: box with dots
    d.rounded_rectangle(S(204, 98, 268, 146), radius=6 * m.SS, outline=AMBER, width=3 * m.SS)
    for x in range(214, 262, 10):
        for y in (110, 122, 134):
            d.ellipse(S(x, y, x + 4, y + 4), fill=AMBER)
    d.text(S(292, 82), "WYPALANIE DPF", fill=AMBER, font=F("Inter-Bold.otf", 24))
    d.text(S(292, 116), "Nie gaś silnika – jedź dalej, jeśli możesz", fill=TEXT, font=F("Inter-SemiBold.otf", 14))
    d.text(S(292, 136), "Sadza 18.4 g  ·  przed DPF 540 °C", fill=DIM, font=F("Inter-Medium.otf", 13))
    d.rectangle(S(292, 172, 590, 178), fill=(60, 50, 30))
    d.rectangle(S(292, 172, 292 + 298 * 0.15, 178), fill=AMBER)
    d.text(S(292, 184), "15 %", fill=DIM, font=F("Inter-Medium.otf", 11))
    return m.done(im, "znika samo po 8 s   ·   przytrzymaj: mapa")


if __name__ == "__main__":
    out = sys.argv[1]
    items = [
        ("1. PARAMETRY AUTA → DPF (rolka: Silnik · DPF · Błędy)", dpf()),
        ("2. DPF w trakcie wypalania", dpf(True)),
        ("3. BŁĘDY: podsumowanie, klik otwiera listę", errors_card()),
        ("4. Lista błędów (klik na kod = szczegóły)", err_list(0)),
        ("5. Szczegóły błędu", err_detail()),
        ("6. Lista podczas jazdy: kasowanie zablokowane", err_list(4, moving=True)),
        ("7. Potwierdzenie kasowania (domyślnie „Nie”)", confirm()),
        ("8. Wynik kasowania", result()),
        ("9. Ostrzeżenie o wypalaniu (okno mapy, też bez menu)", warning()),
    ]
    m.sheet(items, 2, out + "/podglad_diagnostyka.png", "ClusterMap – DPF i błędy silnika (podgląd, dane przykładowe)")
