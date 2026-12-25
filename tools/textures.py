"""Generates every texture Frostfall ships. Run: python tools/textures.py (needs pillow, numpy, scipy)."""
import json, math, pathlib, random
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
from scipy.ndimage import distance_transform_edt as edt

ROOT = pathlib.Path(__file__).parent
OUT = ROOT.parent / 'shared/resources/assets/frostfall'
EM, SS, SPREAD = 40, 6, 6          # glyph size in atlas px, supersampling, distance range in atlas px
ATLAS_W = 1024

def sdf(mask):
    """High-res boolean mask -> 8 bit distance field at atlas resolution."""
    d = edt(mask) - edt(~mask)
    h, w = (mask.shape[0] // SS) * SS, (mask.shape[1] // SS) * SS
    d = d[:h, :w].reshape(h // SS, SS, w // SS, SS).mean((1, 3)) / SS
    return np.clip((d / SPREAD * 0.5 + 0.5) * 255, 0, 255).astype(np.uint8)

# ---------------------------------------------------------------- icons (drawn on a 24x24 grid)
def icon(draw_fn):
    n = EM * SS
    pad = SPREAD * SS
    im = Image.new('L', (n + pad * 2, n + pad * 2), 0)
    d = ImageDraw.Draw(im)
    k = n / 24
    P = lambda x, y: (pad + x * k, pad + y * k)
    class G:
        def line(s, *pts, w=2.0):
            pts = [P(*p) for p in pts]
            d.line(pts, fill=255, width=round(w * k), joint='curve')
            r = w * k / 2
            for x, y in (pts[0], pts[-1]): d.ellipse((x - r, y - r, x + r, y + r), fill=255)
        def dot(s, x, y, r, f=255):
            a, b = P(x, y); r *= k; d.ellipse((a - r, b - r, a + r, b + r), fill=f)
        def ring(s, x, y, r, w=2.0): s.dot(x, y, r + w / 2); s.dot(x, y, r - w / 2, 0)
        def rect(s, x0, y0, x1, y1, r=2, f=255):
            d.rounded_rectangle((*P(x0, y0), *P(x1, y1)), r * k, fill=f)
        def box(s, x0, y0, x1, y1, r=3, w=2.0):
            s.rect(x0 - w/2, y0 - w/2, x1 + w/2, y1 + w/2, r + w/2); s.rect(x0 + w/2, y0 + w/2, x1 - w/2, y1 - w/2, max(r - w/2, .1), 0)
        def poly(s, *pts, f=255): d.polygon([P(*p) for p in pts], fill=f)
        def arc(s, x, y, r, a0, a1, w=2.0):
            pts = [(x + r * math.cos(math.radians(a)), y + r * math.sin(math.radians(a))) for a in np.linspace(a0, a1, 40)]
            s.line(*pts, w=w)
    draw_fn(G())
    return np.array(im) > 127

def i_flake(g):
    for a in range(6):
        c, s = math.cos(a * math.pi / 3 + math.pi / 6), math.sin(a * math.pi / 3 + math.pi / 6)
        p = lambda r, t=0: (12 + c * r - s * t, 12 + s * r + c * t)
        g.line((12, 12), p(9.6), w=1.7); g.line(p(5.6), p(8, 2.6), w=1.6); g.line(p(5.6), p(8, -2.6), w=1.6)
def i_menu(g): g.box(3, 4, 21, 20); g.line((3, 9), (21, 9)); g.line((7, 13.5), (13, 13.5)); g.line((7, 16.5), (10, 16.5))
def i_world(g): g.poly((1.5, 20), (9, 6), (16.5, 20)); g.poly((12.5, 20), (17, 11.5), (22.5, 20)); g.poly((6.9, 10), (9, 6), (11.1, 10), (9.9, 11.4), (9, 10.2), (8, 11.4), f=0); g.dot(18, 5.5, 2)
def i_hat(g): g.poly((5, 16), (12, 3.5), (18, 7), (19.5, 11), (17, 10), (19, 16)); g.rect(3, 15.5, 21, 20.5, 2.5); g.dot(20, 11.5, 2.2)
def i_hud(g): g.box(3, 4, 21, 20); g.rect(6, 7, 11, 10, 1); g.rect(13.5, 7, 18, 10, 1); g.rect(6, 14, 18, 17, 1)
def i_star(g): g.poly(*[(12 + (10 if i % 2 == 0 else 4.4) * math.sin(i * math.pi / 5), 12.8 - (10 if i % 2 == 0 else 4.4) * math.cos(i * math.pi / 5)) for i in range(10)])
def i_note(g): g.dot(7, 18, 3); g.dot(17, 16, 3); g.line((9.2, 18), (9.2, 6), (19.2, 4), (19.2, 16), w=2); g.line((9.2, 9), (19.2, 7), w=2)
def i_gift(g): g.box(4, 12, 20, 21, 2); g.box(2.5, 7.5, 21.5, 12, 1.5); g.line((12, 8), (12, 21)); g.arc(8.8, 5, 2.6, 60, 360); g.arc(15.2, 5, 2.6, -180, 120)
def i_search(g): g.ring(10.5, 10.5, 6.5); g.line((15.5, 15.5), (20.5, 20.5), w=2.4)
def i_gear(g):
    for a in range(8):
        c, s = math.cos(a * math.pi / 4), math.sin(a * math.pi / 4); g.line((12, 12), (12 + c * 9, 12 + s * 9), w=3.6)
    g.dot(12, 12, 7); g.dot(12, 12, 3, 0)
def i_close(g): g.line((6, 6), (18, 18), w=2.3); g.line((18, 6), (6, 18), w=2.3)
def i_check(g): g.line((5, 12.5), (10, 17.5), (19, 7), w=2.8)
def i_lock(g): g.arc(12, 9.5, 4.2, -180, 0, w=2.2); g.line((7.8, 9.5), (7.8, 13)); g.line((16.2, 9.5), (16.2, 13)); g.rect(5, 11.5, 19, 21, 2.5); g.dot(12, 16, 1.7, 0)
def i_right(g): g.line((9, 5.5), (15.5, 12), (9, 18.5), w=2.4)
def i_left(g): g.line((15, 5.5), (8.5, 12), (15, 18.5), w=2.4)
def i_down(g): g.line((5.5, 9), (12, 15.5), (18.5, 9), w=2.4)
def i_reset(g): g.arc(12, 12.5, 7.5, -60, 210, w=2.2); g.poly((13, 1.5), (19.5, 6), (13, 10))
def i_home(g): g.line((3, 12), (12, 4), (21, 12), w=2.2); g.poly((5.5, 11.5), (12, 5.8), (18.5, 11.5), (18.5, 20.5), (5.5, 20.5)); g.rect(10, 14.5, 14, 21, 1, 0)
def i_user(g): g.dot(12, 7.5, 4.4); g.rect(4, 14, 20, 27, 7); g.rect(2, 21.2, 22, 28, 0.1, 0)
def i_users(g): g.dot(8.5, 8, 3.8); g.dot(17, 9, 3); g.rect(14, 14.5, 23, 27, 4.5); g.rect(1, 13, 16, 27, 7.2, 0); g.rect(2, 14, 15, 27, 6); g.rect(0, 21, 24, 28, 0.1, 0)
def i_globe(g): g.ring(12, 12, 9); g.line((3, 12), (21, 12), w=1.8); g.arc(5, 12, 11.4, -50, 50, w=1.8); g.arc(19, 12, 11.4, 130, 230, w=1.8)
def i_power(g): g.arc(12, 13, 8, -55, 235, w=2.3); g.line((12, 3), (12, 12), w=2.3)
def i_palette(g): g.dot(12, 12, 10); g.dot(17.5, 18.5, 3.6, 0); [g.dot(x, y, 1.6, 0) for x, y in ((7, 12), (9.3, 7.2), (14.7, 7.2), (17.6, 11.4))]
def i_move(g):
    g.line((12, 4), (12, 20)); g.line((4, 12), (20, 12))
    for a in range(4):
        c, s = round(math.cos(a * math.pi / 2)), round(math.sin(a * math.pi / 2)); p = lambda r, t: (12 + c * r - s * t, 12 + s * r + c * t)
        g.poly(p(11, 0), p(6.8, 3.6), p(6.8, -3.6))
def i_thermo(g): g.line((12, 5), (12, 16), w=7); g.dot(12, 17.5, 5); g.line((12, 5), (12, 16), w=3.2); g.line((12, 5.4), (12, 9), w=3.4) ; g.rect(10.4, 4.6, 13.6, 10, 1.6, 0)
def i_clock(g): g.ring(12, 12, 9); g.line((12, 7), (12, 12.4), (15.8, 14.4))
def i_foot(g): g.rect(5, 3, 10.6, 12.6, 2.8); g.rect(5.4, 14, 10.2, 18, 2); g.rect(13.4, 7, 19, 16.6, 2.8); g.rect(13.8, 18, 18.6, 22, 2)
def i_breath(g): g.arc(14, 7.5, 3, -170, 90, w=2.1); g.line((3, 10.5), (14, 10.5), w=2.1); g.arc(17.5, 15.5, 2.6, -90, 160, w=2.1); g.line((3, 13), (17.5, 12.9), w=2.1); g.line((5, 17.2), (11, 17.2), w=2.1)
def i_eye(g): g.arc(12, 19, 12, -142, -38, w=2.1); g.arc(12, 5, 12, 38, 142, w=2.1); g.dot(12, 12, 3.2)
def i_wing(g):
    for i, (l, a) in enumerate(((19, -62), (18, -40), (15, -16), (11, 10))):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); g.line((3.5, 19 - i * .5), (3.5 + c * l, 19 + s * l), w=3.4)
def i_scarf(g): g.rect(4, 4, 20, 10, 3); g.poly((12, 9), (18.5, 9), (19.5, 19), (13.5, 19)); [g.line((x, 19), (x + .2, 21.6), w=1.1) for x in (14.2, 16.4, 18.6)]
def i_bulb(g): g.line((2, 5), (8, 7.5), (16, 7.5), (22, 5), w=1.7); [(g.rect(x - 1.6, 7, x + 1.6, 10.4, .6), g.dot(x, 14, 3), g.poly((x - 2.4, 15.6), (x + 2.4, 15.6), (x, 20.4))) for x in (7, 17)]
def i_tree(g): g.poly((12, 2), (17.5, 9), (6.5, 9)); g.poly((12, 6), (19.5, 15), (4.5, 15)); g.poly((12, 10.5), (21.5, 20), (2.5, 20)); g.rect(10.4, 19, 13.6, 23, .5)
def i_sword(g): g.line((20, 4), (9, 15), w=3); g.line((5.5, 12), (12, 18.5), w=2.2); g.line((8.5, 15.5), (4.5, 19.5), w=2.6)
def i_mods(g): g.box(4, 8, 16, 20, 2); g.dot(10, 7, 2.6); g.dot(17, 14, 2.6)
def i_spark(g):
    for x, y, r in ((10, 13, 9), (19, 5, 4.4)): g.poly(*[(x + (r if i % 2 == 0 else r * .27) * math.sin(i * math.pi / 4), y - (r if i % 2 == 0 else r * .27) * math.cos(i * math.pi / 4)) for i in range(8)])

ICONS = {k[2:]: v for k, v in globals().items() if k.startswith('i_')}

# ---------------------------------------------------------------- font atlas
CHARS = [chr(c) for c in range(33, 127)] + [chr(c) for c in range(0xA1, 0x100) if c != 0xAD] + list('–—‘’“”•…')
FONTS = {'body': ('Figtree.ttf', 500), 'bold': ('Figtree.ttf', 700), 'display': ('Unbounded.ttf', 600)}

def build_atlas():
    cells, meta = [], {'em': EM, 'spread': SPREAD, 'fonts': {}, 'icons': {}}
    pad = SPREAD * SS
    for name, (file, wght) in FONTS.items():
        f = ImageFont.truetype(str(ROOT / 'fonts' / file), EM * SS)
        f.set_variation_by_axes([wght])
        asc, desc = f.getmetrics()
        glyphs = {}
        meta['fonts'][name] = {'cap': -f.getbbox('H', anchor='ls')[1] / SS, 'space': f.getlength(' ') / SS, 'glyphs': glyphs}
        for ch in CHARS:
            x0, y0, x1, y1 = f.getbbox(ch, anchor='ls')
            if x1 <= x0: continue
            # snap to the supersampling grid so offsets stay exact
            x0, y0 = math.floor(x0 / SS) * SS, math.floor(y0 / SS) * SS
            w, h = math.ceil((x1 - x0) / SS) * SS + pad * 2, math.ceil((y1 - y0) / SS) * SS + pad * 2
            im = Image.new('L', (w, h), 0)
            ImageDraw.Draw(im).text((pad - x0, pad - y0), ch, font=f, fill=255, anchor='ls')
            cells.append((sdf(np.array(im) > 127), glyphs, str(ord(ch)), [(x0 - pad) / SS, (y0 - pad) / SS, f.getlength(ch) / SS]))
    for name, fn in ICONS.items():
        cells.append((sdf(icon(fn)), meta['icons'], name, None))
    cells.sort(key=lambda c: -c[0].shape[0])
    x = y = row = 0
    placed = []
    for c in cells:
        h, w = c[0].shape
        if x + w + 1 > ATLAS_W: x, y, row = 0, y + row + 1, 0
        placed.append((c, x, y)); x += w + 1; row = max(row, h)
    H = -(-(y + row) // 64) * 64
    a = np.zeros((H, ATLAS_W), np.uint8)
    for (img, dst, key, info), px, py in placed:
        h, w = img.shape
        a[py:py + h, px:px + w] = img
        dst[key] = [px, py, w, h] + ([round(v, 3) for v in info] if info else [])
    meta['size'] = [ATLAS_W, H]
    rgba = np.full((H, ATLAS_W, 4), 255, np.uint8); rgba[..., 3] = a
    Image.fromarray(rgba, 'RGBA').save(OUT / 'textures/gui/atlas.png', optimize=True)
    (OUT / 'glyphs.json').write_text(json.dumps(meta, separators=(',', ':')))
    print('atlas', ATLAS_W, H, len(placed))

# ---------------------------------------------------------------- particles (white, tinted in game)
def grid(n, ss=8):
    v = (np.arange(n * ss) + .5) / (n * ss) * 2 - 1
    return np.meshgrid(v, v)
def save_particle(name, a, n, ss=8):
    a = np.clip(a, 0, 1).reshape(n, ss, n, ss).mean((1, 3))
    rgba = np.full((n, n, 4), 255, np.uint8); rgba[..., 3] = (a * 255).astype(np.uint8)
    Image.fromarray(rgba, 'RGBA').save(OUT / f'textures/particle/{name}.png')
def seg(x, y, ax, ay, bx, by):
    t = np.clip(((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2), 0, 1)
    return np.hypot(x - ax - t * (bx - ax), y - ay - t * (by - ay))
def flake(n, arms, w):
    x, y = grid(n)
    ang = np.arctan2(y, x); r = np.hypot(x, y)
    k = np.pi / 3
    ang = np.abs((ang + k / 2) % k - k / 2)
    px, py = r * np.cos(ang), r * np.sin(ang)
    d = seg(px, py, 0, 0, .92, 0)
    for at, ln in arms: d = np.minimum(d, seg(px, py, at, 0, at + ln * .5, ln * .87))
    return np.clip((w - d) / .03 + .5, 0, 1)

def build_particles():
    save_particle('flake_0', flake(32, [(.42, .36), (.66, .24)], .055), 32)
    save_particle('flake_1', flake(32, [(.3, .3), (.52, .34), (.74, .18)], .05), 32)
    save_particle('flake_2', flake(32, [(.55, .4)], .075), 32)
    x, y = grid(16); r = np.hypot(x, y)
    save_particle('soft', np.clip(1 - r, 0, 1) ** 1.6, 16)
    save_particle('dot', np.clip((.8 - r) / .12, 0, 1), 16)
    x, y = grid(128); r = np.hypot(x, y)                # these get large in the world, so they need more pixels
    save_particle('glow', np.clip(1 - r, 0, 1) ** 2.6, 128)
    save_particle('ring', np.exp(-((r - .8) / .055) ** 2) + .25 * np.clip(1 - np.abs(r - .72) / .25, 0, 1) * (r < .86), 128)
    x, y = grid(32); r = np.hypot(x, y)
    a = np.abs(x) ** .5 + np.abs(y) ** .5
    save_particle('sparkle', np.clip((.95 - a) / .12, 0, 1) + np.clip(1 - r * 2.2, 0, 1), 32)
    rng = np.random.default_rng(7)
    x, y = grid(64); r = np.hypot(x, y)
    for i in range(3):                                  # breath puffs: a few merged soft blobs
        m = np.zeros_like(x)
        for _ in range(7):
            cx, cy, s = rng.uniform(-.38, .38), rng.uniform(-.38, .38), rng.uniform(.28, .5)
            m = 1 - (1 - m) * (1 - .55 * np.exp(-((x - cx) ** 2 + (y - cy) ** 2) / (s * s * .55)))
        save_particle(f'puff_{i}', m * np.clip((1 - r) * 2.4, 0, 1), 64)
    x, y = grid(32); r = np.hypot(x, y)
    # frost footprint: sole + heel filled with crystal veins
    def cap(cx, cy, hx, hy, rad):
        qx, qy = np.abs(x - cx) - hx + rad, np.abs(y - cy) - hy + rad
        return np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - rad
    d = np.minimum(cap(0, -.3, .36, .52, .33), cap(.02, .62, .27, .24, .2))
    veins = np.minimum.reduce([seg(x, y, 0, .85, 0, -.8)] + [seg(x, y, 0, t, s * .4, t - .28) for t in (.7, .35, .1, -.15, -.4) for s in (-1, 1)])
    body = np.clip(-d / .05, 0, 1)
    edge = np.clip(1 - np.abs(d + .03) / .07, 0, 1)
    save_particle('footprint', body * .38 + edge * .55 + body * np.clip((.035 - veins) / .03 + .5, 0, 1) * .6, 32)
    x, y = grid(64); r = np.hypot(x, y)
    # frost patch around the print
    crack = np.minimum.reduce([seg(x, y, 0, 0, math.cos(a) * l, math.sin(a) * l) for a, l in [(i * math.tau / 9 + rng.uniform(-.25, .25), rng.uniform(.6, .95)) for i in range(9)]])
    save_particle('frost', np.clip(1 - r, 0, 1) ** 1.2 * .45 + np.clip((.03 - crack) / .03 + .5, 0, 1) * np.clip(1 - r, 0, 1), 64)
    # festive shapes
    def paint(name, fn, n=32, ss=16):
        im = Image.new('RGBA', (n * ss, n * ss)); fn(ImageDraw.Draw(im), n * ss / 32); im.resize((n, n), Image.LANCZOS).save(OUT / f'textures/particle/{name}.png')
    def bauble(d, k):
        d.rectangle((13*k, 2*k, 19*k, 8*k), fill=(255, 222, 140)); d.ellipse((4*k, 6*k, 28*k, 30*k), fill=(200, 200, 200)); d.ellipse((5*k, 6.5*k, 26*k, 27.5*k), fill=(255,) * 3); d.ellipse((9*k, 10*k, 14*k, 15*k), fill=(255, 255, 255)); d.rectangle((4.6*k, 16.5*k, 27.4*k, 19.5*k), fill=(222, 222, 222))
    def gift(d, k):
        d.rounded_rectangle((4*k, 10*k, 28*k, 30*k), 2*k, fill=(255,)*3); d.rectangle((4*k, 10*k, 28*k, 14*k), fill=(215,)*3); d.rectangle((14*k, 10*k, 18*k, 30*k), fill=(255, 214, 110)); d.ellipse((7*k, 3*k, 16*k, 11*k), outline=(255, 214, 110), width=round(2.4*k)); d.ellipse((16*k, 3*k, 25*k, 11*k), outline=(255, 214, 110), width=round(2.4*k))
    def cane(d, k):
        im = Image.new('L', (int(32*k),)*2); m = ImageDraw.Draw(im); m.arc((8*k, 2*k, 24*k, 18*k), 180, 360, fill=255, width=round(5*k)); m.rectangle((19*k, 10*k, 24*k, 30*k), fill=255)
        st = Image.new('RGBA', im.size, (255, 255, 255, 255)); s = ImageDraw.Draw(st)
        for i in range(-6, 12): s.polygon([(0, (i*7)*k), (32*k, (i*7-14)*k), (32*k, (i*7-10.5)*k), (0, (i*7+3.5)*k)], fill=(226, 48, 62, 255))
        d._image.paste(st, (0, 0), im)
    def star(d, k): d.polygon([(16*k + (15 if i % 2 == 0 else 6.6)*k*math.sin(i*math.pi/5), 17*k - (15 if i % 2 == 0 else 6.6)*k*math.cos(i*math.pi/5)) for i in range(10)], fill=(255,)*3)
    paint('bauble', bauble); paint('gift', gift); paint('cane', cane); paint('star', star)

# ---------------------------------------------------------------- cosmetics sheet: 64x64, 16 px cells
def build_cosmetics():
    rng = random.Random(24)
    im = Image.new('RGBA', (64, 64)); px = im.load()
    def cell(cx, cy, fn):
        for v in range(16):
            for u in range(16): px[cx * 16 + u, cy * 16 + v] = fn(u, v)
    g = lambda b, a=255: (max(0, min(255, int(b))),) * 3 + (a,)
    def shade(base, amp): return lambda u, v: g(base + rng.uniform(-amp, amp))
    cell(0, 0, lambda u, v: g(232 + (8 if (u + v) % 4 == 0 else -6) + rng.uniform(-5, 5)))            # felt weave
    cell(1, 0, lambda u, v: g(244 + rng.choice((-20, -10, 0, 8, 11))))                                 # fluffy trim
    cell(2, 0, lambda u, v: g(255 if (v // 2 + abs(u % 4 - 2) // 1) % 2 else 214))                      # knit
    cell(3, 0, lambda u, v: g(250 if (v % 8) < 4 else 150))                                             # wide stripes
    cell(0, 1, lambda u, v: g(250) if (u + v) % 8 < 4 else (226, 60, 72, 255))                          # candy
    nordic = ['................', 'x..x..x..x..x..x', '.xx.xx.xx.xx.xx.', 'x..x..x..x..x..x', '................', '...x...x...x...x', '..xxx.xxx.xxx.xx', '...x...x...x...x']
    cell(1, 1, lambda u, v: g(255) if nordic[v % 8][u] == 'x' else g(150))                              # nordic
    cell(2, 1, lambda u, v: g(255) if (u // 4 + v // 4) % 2 else g(165))                                # checks
    cell(3, 1, lambda u, v: g(255, 255))                                                                # plain
    # feather: root at the left (u=0), tip at the right, alpha cut-out
    def feather(u, v):
        t = u / 15; half = 7.4 * math.sin((t * .84 + .12) * math.pi) ** .55
        dv = v - 7.5
        if abs(dv) > half: return (0, 0, 0, 0)
        if abs(dv) < .6: return g(255)
        return g(236 - abs(dv) * 6 - ((u + int(abs(dv))) % 3 == 0) * 18 + t * 14)
    cell(0, 2, feather)
    def ice(u, v):                                       # crystal shard, cut-out
        t = u / 15; half = 7.5 * min(t * 4 + .2, 1) * (1 - t) ** .6 + .3
        dv = v - 7.5
        if abs(dv) > half: return (0, 0, 0, 0)
        return g(255 - (dv > 0) * 42 - (abs(dv) > half - 1.2) * 26 + (u % 5 == 0) * 14)
    cell(1, 2, ice)
    cell(2, 2, lambda u, v: g(255) if (u in (3, 11) and v in (3, 4, 11, 12)) or (v in (3, 11) and u in (2, 4, 10, 12)) else g(196 + rng.uniform(-4, 4)))  # snow dots
    cell(3, 2, lambda u, v: g(255, 255 if (u % 3) != 2 else 0))                                         # fringe
    im.save(OUT / 'textures/entity/cosmetics.png')

def build_icon():
    n = 512
    y, x = np.mgrid[0:n, 0:n] / n
    top, bot = np.array([10, 18, 44]), np.array([34, 78, 122])
    img = (top + (bot - top) * y[..., None])
    for cx, amp, col, w in ((.34, .09, (72, 235, 190), .10), (.52, .12, (120, 150, 255), .13)):
        c = cx + amp * np.sin(x * 6.5 + cx * 9); b = np.exp(-((y - c) / w) ** 2) * (y < c + w) ; img += b[..., None] * np.array(col) * .55
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).convert('RGBA')
    m = Image.fromarray((icon(i_flake) * 255).astype(np.uint8)).resize((430, 430), Image.LANCZOS)
    glow = Image.new('L', (n, n)); glow.paste(m, (41, 41)); g2 = glow.filter(ImageFilter.GaussianBlur(16))
    im.paste(Image.new('RGBA', (n, n), (150, 225, 255, 255)), (0, 0), g2); im.paste(Image.new('RGBA', (n, n), (255, 255, 255, 255)), (0, 0), glow)
    mask = Image.new('L', (n, n)); ImageDraw.Draw(mask).rounded_rectangle((0, 0, n - 1, n - 1), 112, fill=255)
    out = Image.new('RGBA', (n, n)); out.paste(im, (0, 0), mask); out.resize((256, 256), Image.LANCZOS).save(OUT / 'icon.png')

if __name__ == '__main__':
    build_atlas(); build_particles(); build_cosmetics(); build_icon()
