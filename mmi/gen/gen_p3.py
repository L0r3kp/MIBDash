"""P3 roller menu test pages for the A6 C7 cockpit map window (800x298, 1:1).

page1.h264  TEMPERATURY with fixed sample values (layout from test D2)
page2.h264  big "2" test page
page3.h264  big "3" test page
Every page shows its number in the page dots and in the corner, so a photo
tells which page the roller reached. Each file is two intra (IDR) pictures:
the HMI sends a page whole, as often as it likes, over one player stream.
"""
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

W, H = 800, 298
FPS = 25
SS = 2
INTER = "/usr/share/fonts/opentype/inter/"
BG = (8, 10, 16)
PANEL = (22, 26, 36)
TEXT = (235, 238, 245)
DIM = (130, 138, 155)
TRACK = (48, 54, 68)
OK = (90, 200, 140)
ACCENT = [(90, 170, 255), (255, 170, 60), (190, 120, 255), (80, 220, 200)]
NPAGES = 4


def f(name, px):
    return ImageFont.truetype(INTER + name, int(px * SS))


def S(*v):
    return [x * SS for x in v]


def encode(im, out, frames=2):
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24",
           "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
           "-vf", "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p",
           "-c:v", "libx264", "-profile:v", "baseline", "-level", "3.1", "-preset", "slow",
           "-crf", "18", "-g", "1", "-keyint_min", "1", "-sc_threshold", "0", "-bf", "0",
           "-x264-params", "repeat-headers=1:colorprim=bt709:transfer=bt709:colormatrix=bt709:fullrange=off",
           "-f", "h264", out]
    p = subprocess.Popen(cmd, stdin=subprocess.PIPE)
    raw = im.tobytes()
    for _ in range(frames):
        p.stdin.write(raw)
    p.stdin.close()
    if p.wait():
        sys.exit("ffmpeg failed")


def centred(d, y, text, font, fill):
    w = d.textlength(text, font=font) / SS
    d.text(S(400 - w / 2, y), text, fill=fill, font=font)


# ---------------------------------------------------------------- Audi look
RED = (215, 30, 40)
LINE = (190, 200, 215)


def audi_background():
    """Dark blue gradient with a perspective floor grid, like the cluster's
    car view: lines converge to a point above the screen and fade towards
    the top and the sides."""
    import math
    w, h = W * SS, H * SS
    base = Image.new("RGB", (w, h))
    px = base.load()
    for y in range(h):
        t = y / (h - 1)
        top, bot = (38, 50, 72), (9, 12, 20)
        row = tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3))
        for x in range(w):
            # slight light in the middle, darker sides
            dx = abs(x - w / 2) / (w / 2)
            k = 1.0 - 0.35 * dx * dx
            px[x, y] = (int(row[0] * k), int(row[1] * k), int(row[2] * k))
    grid = Image.new("L", (w, h), 0)
    g = ImageDraw.Draw(grid)
    vx, vy = 400 * SS, -330 * SS
    for k in range(-14, 15):
        bx = 400 + k * 62
        g.line([(vx, vy), (bx * SS, 330 * SS)], fill=255, width=SS)
    y = 46.0
    step = 13.0
    while y < 300:
        g.line([(0, int(y * SS)), (w, int(y * SS))], fill=255, width=SS)
        y += step
        step *= 1.17
    # fade: transparent at the top, stronger near the bottom, weaker at the sides
    fade = Image.new("L", (w, h), 0)
    fp = fade.load()
    for yy in range(h):
        ty = min(1.0, max(0.0, (yy / SS - 40) / 220))
        for xx in range(w):
            dx = abs(xx - w / 2) / (w / 2)
            fp[xx, yy] = int(255 * 0.30 * ty * (1 - 0.6 * dx * dx))
    from PIL import ImageChops
    alpha = ImageChops.multiply(grid, fade)
    base.paste(Image.new("RGB", (w, h), LINE), (0, 0), alpha)
    return base.convert("RGBA")


def panel(im, x0, y0, x1, y1, accent=True):
    """Audi-like frame: dark translucent fill, thin light border, short red
    accent at the top left."""
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.rounded_rectangle(S(x0, y0, x1, y1), radius=4 * SS, fill=(8, 11, 19, 205),
                        outline=LINE + (95,), width=SS)
    # soft sheen at the top of the panel
    for i in range(6):
        d.line(S(x0 + 2, y0 + 1 + i, x1 - 2, y0 + 1 + i), fill=(255, 255, 255, 6 - i), width=SS)
    if accent:
        d.rectangle(S(x0 + 1, y0, x0 + 26, y0 + 2), fill=RED + (255,))
    im.alpha_composite(layer)


def frame(page, title):
    im = audi_background()
    d = ImageDraw.Draw(im)
    centred(d, 14, title, f("Inter-SemiBold.otf", 15), (205, 212, 225))
    for i in range(NPAGES):
        cx = 400 + (i - (NPAGES - 1) / 2) * 16
        if i == page - 1:
            d.rectangle(S(cx - 6, 41, cx + 6, 44), fill=RED)
        else:
            d.rectangle(S(cx - 4, 42, cx + 4, 43), fill=(110, 118, 135))
    return im, d


def page_temps():
    im, d = frame(1, "TEMPERATURY")
    label, big, unit = f("Inter-SemiBold.otf", 12), f("InterDisplay-Bold.otf", 50), f("Inter-Medium.otf", 18)
    tiles = [("OLEJ SILNIKA", 92), ("PŁYN CHŁODZĄCY", 89), ("OLEJ SKRZYNI", 74)]
    x0, tw, gap, top, bottom = 163, 150, 12, 58, 214
    for i, (name, v) in enumerate(tiles):
        x = x0 + i * (tw + gap)
        panel(im, x, top, x + tw, bottom)
    d = ImageDraw.Draw(im)
    for i, (name, v) in enumerate(tiles):
        x = x0 + i * (tw + gap)
        lw = d.textlength(name, font=label) / SS
        d.text(S(x + tw / 2 - lw / 2, top + 14), name, fill=DIM2, font=label)
        val = str(v)
        vw = d.textlength(val, font=big) / SS
        uw = d.textlength("°C", font=unit) / SS
        vx = x + tw / 2 - (vw + 4 + uw) / 2
        d.text(S(vx, top + 42), val, fill=TEXT, font=big)
        d.text(S(vx + vw + 4, top + 54), "°C", fill=DIM2, font=unit)
        bx0, bx1, by = x + 14, x + tw - 14, bottom - 26
        d.rectangle(S(bx0, by, bx1, by + 3), fill=(55, 62, 78))
        d.rectangle(S(bx0, by, bx0 + (bx1 - bx0) * (v - 20) / 120, by + 3), fill=(225, 230, 238))
    return finish(im, d, 1)


def page_big(n, title):
    im, d = frame(n, title)
    panel(im, 300, 54, 500, 214)
    d = ImageDraw.Draw(im)
    big = f("InterDisplay-Bold.otf", 110)
    centred(d, 58, str(n), big, TEXT)
    return finish(im, d, n)


def finish(im, d, n):
    tiny = f("Inter-Medium.otf", 11)
    centred(d, 240, "rolka góra/dół: strona   ·   przytrzymaj: mapa", tiny, (120, 128, 145))
    d.text(S(170, 14), f"{n}/{NPAGES}", fill=RED, font=f("Inter-Bold.otf", 15))
    return im.convert("RGB").resize((W, H), Image.LANCZOS)


DIM2 = (165, 173, 188)
LIVE_BIG = 64      # px, the three temperatures
LIVE_SMALL = 26    # px, the two counters
TILE_X0, TILE_W, TILE_GAP = 163, 150, 12


def page_live_bg():
    im, d = frame(4, "SILNIK  ·  na żywo (ESP32)")
    for i in range(3):
        x = TILE_X0 + i * (TILE_W + TILE_GAP)
        panel(im, x, 54, x + TILE_W, 178)
    panel(im, TILE_X0, 182, TILE_X0 + 3 * TILE_W + 2 * TILE_GAP, 232, accent=False)
    d = ImageDraw.Draw(im)
    label, unit, small = f("Inter-SemiBold.otf", 12), f("Inter-Medium.otf", 16), f("Inter-SemiBold.otf", 11)
    for i, name in enumerate(("OLEJ SILNIKA", "PŁYN CHŁODZĄCY", "OLEJ SKRZYNI")):
        x = TILE_X0 + i * (TILE_W + TILE_GAP)
        lw = d.textlength(name, font=label) / SS
        d.text(S(x + TILE_W / 2 - lw / 2, 64), name, fill=DIM2, font=label)
        uw = d.textlength("°C", font=unit) / SS
        d.text(S(x + TILE_W / 2 - uw / 2, 152), "°C", fill=DIM2, font=unit)
    for cx, name in ((250, "DOŁADOWANIE bar"), (400, "OBROTY /min"), (550, "PAKIETY ESP32")):
        w = d.textlength(name, font=small) / SS
        d.text(S(cx - w / 2, 186), name, fill=DIM2, font=small)
    for xs in (325, 475):
        d.line(S(xs, 190, xs, 226), fill=(80, 88, 105), width=SS)
    im2 = im.convert("RGB").resize((W, H), Image.LANCZOS)
    dd = ImageDraw.Draw(im2)
    tiny = ImageFont.truetype(INTER + "Inter-Medium.otf", 11)
    t = "rolka góra/dół: strona   ·   przytrzymaj: mapa"
    dd.text((400 - dd.textlength(t, font=tiny) / 2, 240), t, fill=(120, 128, 145), font=tiny)
    dd.text((170, 14), f"4/{NPAGES}", fill=RED, font=ImageFont.truetype(INTER + "Inter-Bold.otf", 15))
    return im2


BX, BY, CELL, COLS, ROWS = 160, 64, 16, 20, 10


def page_game_bg():
    im, d = frame(3, "TETRIS  ·  klocki lecą w prawo")
    panel(im, BX - 4, BY - 4, BX + COLS * CELL + 3, BY + ROWS * CELL + 3)
    panel(im, 506, BY - 4, 626, BY + ROWS * CELL + 3)
    d = ImageDraw.Draw(im)
    d.rectangle(S(BX, BY, BX + COLS * CELL - 1, BY + ROWS * CELL - 1), fill=(7, 9, 15))
    for x in range(COLS):
        for y in range(ROWS):
            x0, y0 = BX + x * CELL, BY + y * CELL
            d.rectangle(S(x0 + 1, y0 + 1, x0 + CELL - 2, y0 + CELL - 2), fill=(16, 20, 30))
    label = f("Inter-SemiBold.otf", 11)
    for y, name in ((66, "PUNKTY"), (116, "LINIE"), (166, "POZIOM")):
        w = d.textlength(name, font=label) / SS
        d.text(S(566 - w / 2, y), name, fill=DIM2, font=label)
    tiny = f("Inter-Medium.otf", 11)
    centred(d, 234, "rolka góra/dół: ruch   ·   klik: obrót   ·   przytrzymaj: mapa", tiny, (120, 128, 145))
    d.text(S(170, 14), f"3/{NPAGES}", fill=RED, font=f("Inter-Bold.otf", 15))
    return im.convert("RGB").resize((W, H), Image.LANCZOS)


def to_yuv420(im, h_pad=304):
    """BT.709 limited range, 800x304 (bottom rows padded with the background)."""
    import numpy as np
    a = np.asarray(im.convert("RGB"), dtype=np.float64) / 255.0
    pad = np.repeat(a[-1:, :, :], h_pad - a.shape[0], axis=0)
    a = np.concatenate([a, pad], axis=0)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    y = 0.2126 * r + 0.7152 * g + 0.0722 * b
    cb = (b - y) / 1.8556
    cr = (r - y) / 1.5748
    Y = np.clip(np.round(16 + 219 * y), 16, 235).astype(np.uint8)
    def sub(c):
        c = (c[0::2, 0::2] + c[1::2, 0::2] + c[0::2, 1::2] + c[1::2, 1::2]) / 4
        return np.clip(np.round(128 + 224 * c), 16, 240).astype(np.uint8)
    return Y.tobytes() + sub(cb).tobytes() + sub(cr).tobytes()


def atlas(path):
    """Glyph alphas for the digits the MMI draws: 'CMG1', sizes, glyphs."""
    import struct
    chars = "0123456789:-."
    out = bytearray(b"CMG1")
    sizes = [("InterDisplay-Bold.otf", LIVE_BIG), ("InterDisplay-SemiBold.otf", LIVE_SMALL)]
    out += struct.pack(">B", len(sizes))
    for name, px in sizes:
        font = ImageFont.truetype(INTER + name, px)
        asc, desc = font.getmetrics()
        h = asc + desc
        out += struct.pack(">HH", h, len(chars))
        for ch in chars:
            w = int(round(font.getlength(ch)))
            g = Image.new("L", (w, h), 0)
            ImageDraw.Draw(g).text((0, 0), ch, fill=255, font=font)
            out += struct.pack(">HH", ord(ch), w) + g.tobytes()
    # size 2: whole phrases for the game box, keyed by one letter
    sprites = [("S", "KLIKNIJ ROLKĘ: START"), ("G", "KONIEC GRY"), ("R", "REKORD")]
    font = ImageFont.truetype(INTER + "Inter-SemiBold.otf", 17)
    asc, desc = font.getmetrics()
    h = asc + desc
    out[4] = 3
    out += struct.pack(">HH", h, len(sprites))
    for key, text in sprites:
        w = int(round(font.getlength(text)))
        g = Image.new("L", (w, h), 0)
        ImageDraw.Draw(g).text((0, 0), text, fill=255, font=font)
        out += struct.pack(">HH", ord(key), w) + g.tobytes()
    open(path, "wb").write(out)


if __name__ == "__main__":
    out = sys.argv[1]
    pages = [page_temps(), page_big(2, "STRONA TESTOWA 2")]
    for i, im in enumerate(pages, 1):
        encode(im, f"{out}/page{i}.h264")
        if len(sys.argv) > 2:
            im.save(f"{sys.argv[2]}/page{i}.png")
    game = page_game_bg()
    open(f"{out}/page3.yuv", "wb").write(to_yuv420(game))
    if len(sys.argv) > 2:
        game.save(f"{sys.argv[2]}/page3_bg.png")
    live = page_live_bg()
    open(f"{out}/page4.yuv", "wb").write(to_yuv420(live))
    atlas(f"{out}/digits.bin")
    if len(sys.argv) > 2:
        live.save(f"{sys.argv[2]}/page4_bg.png")
