"""Line icons for the main menu, 96x96, as two alpha layers each:
main (drawn white on the unit) and accent (drawn in the accent colour).

car_main / car_acc        car side view + diagnostic pulse line
dice_main / dice_acc      two dice
gear_main / gear_acc      gear + wrench
"""
import math

from PIL import Image, ImageDraw

N = 96
K = 4                 # supersampling
S = N * K
LW = int(4.2 * K)     # line width


def new():
    im = Image.new("L", (S, S), 0)
    return im, ImageDraw.Draw(im)


def done(im):
    return im.resize((N, N), Image.LANCZOS)


def p(*xy):
    return [v * K for v in xy]


def car():
    im, d = new()
    # body outline: rear bumper -> trunk -> rear glass -> roof -> windscreen -> hood -> front
    pts = [(6, 62), (6, 52), (12, 46), (26, 44), (36, 31), (60, 30), (72, 43), (86, 46),
           (91, 52), (91, 62)]
    d.line([v * K for xy in pts for v in xy], fill=255, width=LW, joint="curve")
    # sill between the wheels, ends meet the arches
    d.line(p(31, 62, 64, 62), fill=255, width=LW)
    d.line(p(6, 62, 13, 62), fill=255, width=LW)
    d.line(p(82, 62, 91, 62), fill=255, width=LW)
    # wheel arches (open circles) and wheels
    for cx in (22, 73):
        d.arc(p(cx - 11, 51, cx + 11, 73), 180, 360, fill=255, width=LW)
        d.ellipse(p(cx - 8, 54, cx + 8, 70), outline=255, width=LW)
        d.ellipse(p(cx - 2, 60, cx + 2, 64), fill=255)
    # side window line
    d.line(p(38, 34, 41, 43, 68, 43), fill=255, width=int(2.6 * K))
    d.line(p(52, 33, 52, 43), fill=255, width=int(2.6 * K))
    acc, a = new()
    # pulse line under the car (diagnostics)
    pulse = [(4, 84), (30, 84), (36, 76), (42, 92), (48, 70), (54, 88), (58, 84), (92, 84)]
    a.line([v * K for xy in pulse for v in xy], fill=255, width=LW, joint="curve")
    return done(im), done(acc)


def die(d, cx, cy, size, angle, pips, pip_layer=None):
    """Rounded square rotated by angle, with pips (list of (u, v) in -1..1)."""
    r = size / 2
    ca, sa = math.cos(math.radians(angle)), math.sin(math.radians(angle))

    def tr(u, v):
        return (cx + (u * ca - v * sa)) * K, (cy + (u * sa + v * ca)) * K

    # rounded corners: sample the outline
    pts = []
    rc = r * 0.28
    for qx, qy, a0 in ((1, 1, 0), (-1, 1, 90), (-1, -1, 180), (1, -1, 270)):
        ox, oy = qx * (r - rc), qy * (r - rc)
        for k in range(0, 91, 10):
            t = math.radians(a0 + k)
            pts.append(tr(ox + rc * math.cos(t), oy + rc * math.sin(t)))
    pts.append(pts[0])
    d.polygon(pts, fill=0)
    d.line(pts, fill=255, width=LW, joint="curve")
    tgt = pip_layer if pip_layer is not None else d
    for u, v in pips:
        x, y = tr(u * r * 0.48, v * r * 0.48)
        pr = 4.2 * K
        tgt.ellipse((x - pr, y - pr, x + pr, y + pr), fill=255)


def dice():
    im, d = new()
    acc, a = new()
    # back die (five), tilted left
    die(d, 34, 40, 44, -14, [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)])
    # front die (three), tilted right, pips in accent; covers the back one
    die(d, 62, 62, 42, 12, [(-1, -1), (0, 0), (1, 1)], pip_layer=a)
    return done(im), done(acc)


def gear():
    im, d = new()
    cx, cy = 42, 50
    teeth, ro, ri = 8, 30, 23
    pts = []
    for i in range(teeth):
        a0 = 2 * math.pi * i / teeth
        w = math.pi / teeth
        for ang, rad in ((a0 - w * 0.95, ri), (a0 - w * 0.55, ro), (a0 + w * 0.55, ro), (a0 + w * 0.95, ri)):
            pts.append(((cx + rad * math.cos(ang)) * K, (cy + rad * math.sin(ang)) * K))
    pts.append(pts[0])
    d.line(pts, fill=255, width=LW, joint="curve")
    d.ellipse(p(cx - 9, cy - 9, cx + 9, cy + 9), outline=255, width=LW)
    acc, a = new()
    # wrench across, from bottom right to top left, in accent
    ang = math.radians(-45)
    ux, uy = math.cos(ang), math.sin(ang)       # along the handle (towards top right)
    vx, vy = -uy, ux
    x0, y0 = 30, 84                                # handle end (bottom left)
    x1, y1 = x0 + ux * 50, y0 + uy * 50            # where the jaw starts
    w = 5.5
    handle = [(x0 + vx * w, y0 + vy * w), (x1 + vx * w, y1 + vy * w),
              (x1 - vx * w, y1 - vy * w), (x0 - vx * w, y0 - vy * w)]
    # knock out the gear under the wrench so it reads on top
    pad = 4
    knock = [(x0 + vx * (w + pad) - ux * pad, y0 + vy * (w + pad) - uy * pad),
             (x1 + vx * (w + pad), y1 + vy * (w + pad)),
             (x1 - vx * (w + pad), y1 - vy * (w + pad)),
             (x0 - vx * (w + pad) - ux * pad, y0 - vy * (w + pad) - uy * pad)]
    d.polygon([(x * K, y * K) for x, y in knock], fill=0)
    hx, hy = x1 + ux * 9, y1 + uy * 9
    d.ellipse(p(hx - 17, hy - 17, hx + 17, hy + 17), fill=0)
    a.polygon([(x * K, y * K) for x, y in handle], fill=255)
    # round head with an open jaw
    a.ellipse(p(hx - 13, hy - 13, hx + 13, hy + 13), fill=255)
    jaw = [(hx - vx * 5.5, hy - vy * 5.5), (hx + vx * 5.5, hy + vy * 5.5),
           (hx + vx * 5.5 + ux * 16, hy + vy * 5.5 + uy * 16),
           (hx - vx * 5.5 + ux * 16, hy - vy * 5.5 + uy * 16)]
    a.polygon([(x * K, y * K) for x, y in jaw], fill=0)
    # round handle end
    a.ellipse(p(x0 - w, y0 - w, x0 + w, y0 + w), fill=255)
    return done(im), done(acc)


def faults():
    """Engine outline (check engine lamp) with a warning triangle in accent."""
    im, d = new()
    # engine block outline, as on the dashboard lamp
    body = [(14, 40), (24, 40), (24, 32), (34, 32), (34, 26), (58, 26), (58, 32), (64, 32),
            (70, 38), (76, 38), (76, 30), (84, 30), (84, 66), (76, 66), (76, 58), (70, 58),
            (62, 70), (28, 70), (24, 64), (14, 64), (14, 40)]
    d.line([v * K for xy in body for v in xy], fill=255, width=LW, joint="curve")
    d.line(p(6, 44, 6, 60), fill=255, width=LW)
    d.line(p(6, 52, 14, 52), fill=255, width=LW)
    d.line(p(40, 20, 52, 20), fill=255, width=LW)
    d.line(p(46, 20, 46, 26), fill=255, width=LW)
    acc, a = new()
    # warning triangle bottom right, knocked out of the engine
    tx, ty, ts = 66, 64, 30
    tri = [(tx, ty - ts * 0.87), (tx + ts / 2 + 0.0, ty + ts * 0.0), (tx - ts / 2, ty)]
    tri = [(tx, ty - 26), (tx + 16, ty + 2), (tx - 16, ty + 2)]
    big = [(tx, ty - 34), (tx + 22, ty + 7), (tx - 22, ty + 7)]
    d.polygon([(x * K, y * K) for x, y in big], fill=0)
    a.polygon([(x * K, y * K) for x, y in big], fill=255)
    a.polygon([(x * K, y * K) for x, y in tri], fill=0)
    a.line(p(tx, ty - 17, tx, ty - 6), fill=255, width=int(4 * K))
    a.ellipse(p(tx - 2.4, ty - 3.4, tx + 2.4, ty + 1.4), fill=255)
    return done(im), done(acc)


def stopwatch():
    """Stopwatch: dial with crown and button, hand and arc in accent."""
    im, d = new()
    cx, cy, r = 48, 54, 30
    d.ellipse(p(cx - r, cy - r, cx + r, cy + r), outline=255, width=LW)
    # crown on top, side button
    d.line(p(cx, cy - r, cx, cy - r - 8), fill=255, width=LW)
    d.line(p(cx - 8, cy - r - 10, cx + 8, cy - r - 10), fill=255, width=LW)
    a1 = math.radians(-45)
    d.line(p(cx + (r + 1) * math.sin(a1 + 1.57), cy - (r + 1) * math.cos(a1 + 1.57),
             cx + (r + 8) * math.sin(a1 + 1.57), cy - (r + 8) * math.cos(a1 + 1.57)), fill=255, width=LW)
    # ticks at 12, 3, 6, 9
    for k in range(4):
        ang = math.radians(90 * k)
        x0, y0 = cx + (r - 7) * math.sin(ang), cy - (r - 7) * math.cos(ang)
        x1, y1 = cx + (r - 2) * math.sin(ang), cy - (r - 2) * math.cos(ang)
        d.line(p(x0, y0, x1, y1), fill=255, width=int(3 * K))
    acc, a = new()
    # elapsed arc (12 -> about 4 o'clock) and the hand
    a.arc(p(cx - r + 9, cy - r + 9, cx + r - 9, cy + r - 9), -90, 30, fill=255, width=int(5 * K))
    ang = math.radians(120)
    a.line(p(cx, cy, cx + (r - 12) * math.sin(ang), cy - (r - 12) * math.cos(ang)), fill=255, width=LW)
    a.ellipse(p(cx - 4, cy - 4, cx + 4, cy + 4), fill=255)
    return done(im), done(acc)


# Order = icon numbers in font.bin (Screen.ICON): car 0, dice 1, gear 2, faults 3, stopwatch 4.
ALL = [car, dice, gear, faults, stopwatch]

if __name__ == "__main__":
    out = Image.new("RGB", (len(ALL) * 120, 120), (12, 16, 26))
    for i, f in enumerate(ALL):
        m, a = f()
        tile = Image.new("RGB", (N, N), (12, 16, 26))
        tile.paste(Image.new("RGB", (N, N), (235, 238, 245)), (0, 0), m)
        tile.paste(Image.new("RGB", (N, N), (215, 30, 40)), (0, 0), a)
        out.paste(tile, (12 + i * 120, 12))
    out = out.resize((out.width * 3, out.height * 3), Image.NEAREST)
    out.save("/tmp/icons.png")
