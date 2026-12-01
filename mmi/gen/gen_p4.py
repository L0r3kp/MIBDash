"""P4 files for the unit (everything else is drawn there):

skin0.yuv.gz  Audi: navy gradient with the perspective grid
skin1.yuv.gz  Carbon: 2x2 twill weave
skin2.yuv.gz  pure black
font.bin      glyph alphas, several fonts, Polish letters ('CMF1')

Backgrounds are 800x304 YUV 4:2:0 (BT.709, tv range), gzip'd.
font.bin: 'CMF1', u16 n, n x u16 chars (sorted), u8 fonts, per font:
u16 line height, then per char: u16 width (0 = not in this font),
s16 x offset, u16 advance in 1/16 px, width x height alpha bytes.
"""
import gzip
import struct
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, "/home/claude/src/p4/gen")
import gen_p3 as g  # noqa: E402
import mock_settings as m  # noqa: E402

INTER = g.INTER
FULL = ("".join(chr(c) for c in range(32, 127))
        + "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ°·›‹✓–„”…")
DIGITS = "0123456789-.:"
ICON_CHARS = "".join(chr(0xE000 + i) for i in range(10))


def icon_images():
    import icons
    out = {}
    for i, f in enumerate(icons.ALL):
        main, acc = f()
        out[chr(0xE000 + 2 * i)] = main
        out[chr(0xE001 + 2 * i)] = acc
    return out

# id: (file, px, charset) -- ids are used by Screen.java
FONTS = [
    ("Inter-SemiBold.otf", 15, FULL),        # 0 TITLE / list rows / game box
    ("Inter-SemiBold.otf", 12, FULL),        # 1 LABEL tile names
    ("Inter-Medium.otf", 16, FULL),          # 2 UNIT
    ("Inter-SemiBold.otf", 11, FULL),        # 3 SMALL labels, crumb
    ("Inter-Medium.otf", 11, FULL),          # 4 HINT
    ("Inter-Medium.otf", 13, FULL),          # 5 VALUE in lists
    ("InterDisplay-Bold.otf", 52, DIGITS),   # 6 BIG values
    ("InterDisplay-SemiBold.otf", 21, DIGITS),  # 7 MID values
    ("Inter-Bold.otf", 15, "0123456789/"),   # 8 PAGE number
    ("Inter-Bold.otf", 16, "✓"),             # 9 CHECK
    ("Inter-Bold.otf", 24, FULL),            # 10 HEAD main menu titles
    (None, 96, ICON_CHARS),                  # 11 ICON (icons.py), main + accent layers
    ("InterDisplay-Bold.otf", 40, DIGITS),   # 12 BIG2 values on the DPF page
]


def font_bin(path):
    chars = sorted(set("".join(c for _, _, c in FONTS)))
    out = bytearray(b"CMF1")
    out += struct.pack(">H", len(chars))
    for c in chars:
        out += struct.pack(">H", ord(c))
    out += struct.pack(">B", len(FONTS))
    for name, px, cs in FONTS:
        if name is None:
            imgs = icon_images()
            out += struct.pack(">H", px)
            for c in chars:
                if c not in imgs:
                    out += struct.pack(">HhH", 0, 0, 0)
                    continue
                im = imgs[c]
                out += struct.pack(">HhH", im.width, 0, im.width * 16)
                out += im.tobytes()
            continue
        font = ImageFont.truetype(INTER + name, px)
        asc, desc = font.getmetrics()
        h = asc + desc
        out += struct.pack(">H", h)
        for c in chars:
            if c not in cs:
                out += struct.pack(">HhH", 0, 0, 0)
                continue
            adv = font.getlength(c)
            l, t, r, b = font.getbbox(c)
            x0 = min(0, l)
            x1 = max(int(adv + 0.999), r)
            w = max(1, x1 - x0)
            im = Image.new("L", (w, h), 0)
            ImageDraw.Draw(im).text((-x0, 0), c, fill=255, font=font)
            out += struct.pack(">HhH", w, x0, int(round(adv * 16)))
            out += im.tobytes()
    open(path, "wb").write(out)
    return len(out)


def skins(outdir, preview=None):
    sizes = []
    for i, name in enumerate(("audi", "carbon", "black")):
        im = m.background(name).convert("RGB").resize((g.W, g.H), Image.LANCZOS)
        raw = g.to_yuv420(im)
        data = gzip.compress(raw, 9)
        open(f"{outdir}/skin{i}.yuv.gz", "wb").write(data)
        sizes.append(len(data))
        if preview:
            im.save(f"{preview}/skin{i}.png")
    return sizes


if __name__ == "__main__":
    out = sys.argv[1]
    print("skins", skins(out, sys.argv[2] if len(sys.argv) > 2 else None))
    print("font.bin", font_bin(f"{out}/font.bin"))
