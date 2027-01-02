#!/usr/bin/env python3
"""Deterministic, dependency-free generator for OpenWorld! icons, NSIS bitmaps and README art.

Uses only the Python standard library (writes PNG, 24-bit BMP and multi-size Windows ICO).
Run:  python3 packaging/make_assets.py
"""
import math
import os
import random
import struct
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(os.path.dirname(HERE), "assets")


def clamp(v, lo=0, hi=255):
    return lo if v < lo else hi if v > hi else int(v)


def hexrgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


def norm_color(c):
    if isinstance(c, int):
        return ((c >> 16) & 255, (c >> 8) & 255, c & 255)
    return tuple(c)


class Canvas:
    def __init__(self, w, h, bg=(0, 0, 0)):
        self.w = w
        self.h = h
        bg = norm_color(bg)
        self.px = [[bg for _ in range(w)] for _ in range(h)]

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y][x] = norm_color(c)

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.px[y][x]
        return (0, 0, 0)

    def rect(self, x, y, w, h, c):
        c = norm_color(c)
        for yy in range(max(0, y), min(self.h, y + h)):
            row = self.px[yy]
            for xx in range(max(0, x), min(self.w, x + w)):
                row[xx] = c

    def circle(self, cx, cy, r, c):
        c = norm_color(c)
        rr = r * r
        for y in range(int(cy - r), int(cy + r) + 2):
            for x in range(int(cx - r), int(cx + r) + 2):
                if (x - cx) ** 2 + (y - cy) ** 2 <= rr:
                    self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c, thick=1):
        c = norm_color(c)
        steps = int(max(abs(x1 - x0), abs(y1 - y0), 1))
        for i in range(steps + 1):
            t = i / steps
            x = int(round(x0 + (x1 - x0) * t))
            y = int(round(y0 + (y1 - y0) * t))
            r = thick // 2
            self.rect(x - r, y - r, thick, thick, c)

    def rounded_border(self, rad, bg, border, bw):
        for y in range(self.h):
            for x in range(self.w):
                dx = max(0, rad - 1 - x, x - (self.w - rad))
                dy = max(0, rad - 1 - y, y - (self.h - rad))
                d = math.hypot(dx, dy)
                if d > rad:
                    self.px[y][x] = norm_color(bg)
                elif d > rad - bw:
                    self.px[y][x] = norm_color(border)

    def scaled(self, nw, nh):
        out = Canvas(nw, nh)
        for y in range(nh):
            sy = y * self.h // nh
            for x in range(nw):
                sx = x * self.w // nw
                out.px[y][x] = self.px[sy][sx]
        return out

    def save_png(self, path):
        raw = bytearray()
        for row in self.px:
            raw.append(0)
            for r, g, b in row:
                raw.extend((r, g, b))
        def chunk(tag, data):
            return (struct.pack(">I", len(data)) + tag + data
                    + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))
        png = b"\x89PNG\r\n\x1a\n"
        png += chunk(b"IHDR", struct.pack(">IIBBBBB", self.w, self.h, 8, 2, 0, 0, 0))
        png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        png += chunk(b"IEND", b"")
        with open(path, "wb") as f:
            f.write(png)

    def save_bmp(self, path):
        stride = (self.w * 3 + 3) & ~3
        img_size = stride * self.h
        header = struct.pack("<2sIHHI", b"BM", 14 + 40 + img_size, 0, 0, 54)
        dib = struct.pack("<IiiHHIIiiII", 40, self.w, self.h, 1, 24, 0, img_size, 2835, 2835, 0, 0)
        body = bytearray()
        pad = b"\x00" * (stride - self.w * 3)
        for y in range(self.h - 1, -1, -1):
            row = bytearray()
            for r, g, b in self.px[y]:
                row.extend((b, g, r))
            body.extend(row)
            body.extend(pad)
        with open(path, "wb") as f:
            f.write(header + dib + body)


def save_ico(path, canvases):
    """Writes a Windows .ico with uncompressed 32-bit BGRA DIB entries (max NSIS compatibility)."""
    blobs = []
    for c in canvases:
        w, h = c.w, c.h
        mask_stride = ((w + 31) // 32) * 4
        img_size = w * h * 4 + mask_stride * h
        hdr = struct.pack("<IiiHHIIiiII", 40, w, h * 2, 1, 32, 0, img_size, 0, 0, 0, 0)
        xor = bytearray()
        for y in range(h - 1, -1, -1):
            for r, g, b in c.px[y]:
                xor.extend((b, g, r, 255))
        and_mask = b"\x00" * (mask_stride * h)
        blobs.append(hdr + bytes(xor) + and_mask)

    offset = 6 + 16 * len(canvases)
    entries = bytearray()
    body = bytearray()
    for c, blob in zip(canvases, blobs):
        entries.extend(struct.pack("<BBBBHHII",
                                   c.w if c.w < 256 else 0,
                                   c.h if c.h < 256 else 0,
                                   0, 0, 1, 32, len(blob), offset))
        body.extend(blob)
        offset += len(blob)
    header = struct.pack("<HHH", 0, 1, len(canvases))
    with open(path, "wb") as f:
        f.write(header + entries + body)


def draw_emblem(n):
    """Top-down emerald-island crest on a dark slate badge, drawn on an n x n pixel grid."""
    c = Canvas(n, n, hexrgb(0x0F1822))
    u = n / 16.0
    def R(x, y, w, h, col):
        c.rect(int(round(x * u)), int(round(y * u)), max(1, int(round(w * u))), max(1, int(round(h * u))), col)

    # Inner grass & sand & river basin (virtual 16x16 grid coords 1..15)
    R(1, 1, 14, 14, 0x5E9C3F)
    rng = random.Random(100 + n)
    greens = [0x6BA746, 0x7DBC4E, 0x55923A, 0x66A043]
    for _ in range(int(38 * (n / 32.0) ** 2) + 8):
        x = rng.uniform(1.2, 14.2)
        y = rng.uniform(1.2, 14.2)
        R(x, y, 0.7, 0.7, greens[rng.randrange(len(greens))])

    # Winding river from top-right to bottom-left with sandy banks
    river = [(13.5, 1), (13, 3), (11.5, 5), (10.5, 7), (8.5, 9), (6, 11), (4, 12.5), (2.5, 14), (1, 15)]
    for i in range(len(river) - 1):
        x0, y0 = river[i]
        x1, y1 = river[i + 1]
        for t in range(9):
            f = t / 8.0
            x = x0 + (x1 - x0) * f
            y = y0 + (y1 - y0) * f
            R(x - 2.3, y - 2.0, 4.6, 4.0, 0xDCC785)   # sand bank
    for i in range(len(river) - 1):
        x0, y0 = river[i]
        x1, y1 = river[i + 1]
        for t in range(9):
            f = t / 8.0
            x = x0 + (x1 - x0) * f
            y = y0 + (y1 - y0) * f
            R(x - 1.6, y - 1.4, 3.2, 2.8, 0x3A78C2)   # water
            R(x - 1.2, y - 1.0, 1.6, 0.5, 0x63A8E8)   # glint

    # Tree canopy shadow + layered top-down foliage + trunk heart
    tx, ty = 5.2, 5.0
    c.circle(int(tx * u), int(ty * u), int(3.5 * u), 0x2B5428)
    c.circle(int((tx - 0.3) * u), int((ty - 0.3) * u), int(3.1 * u), 0x3E8539)
    c.circle(int((tx - 0.6) * u), int((ty - 0.6) * u), int(2.2 * u), 0x57A848)
    c.circle(int((tx - 1.0) * u), int((ty - 1.0) * u), int(1.1 * u), 0x78C765)
    R(tx - 0.45, ty - 0.45, 0.9, 0.9, 0x6B4423)

    # Small sapling top-right
    c.circle(int(9.2 * u), int(3.1 * u), max(1, int(1.5 * u)), 0x3E8539)
    c.circle(int(8.9 * u), int(2.8 * u), max(1, int(0.9 * u)), 0x57A848)

    # Diamond gem sparkle on far bank (bottom-right)
    dx, dy = 12.2, 11.8
    R(dx - 1.3, dy - 0.45, 2.6, 0.9, 0x9BEAF7)
    R(dx - 0.45, dy - 1.3, 0.9, 2.6, 0x6ED6EE)
    R(dx - 0.4, dy - 0.4, 0.8, 0.8, 0xE8FCFF)

    # Sun glint top-left
    R(1.5, 1.5, 1.4, 1.4, 0xF4C95B)
    R(1.85, 1.85, 0.7, 0.7, 0xFFF2B2)

    # Crisp dark badge frame
    c.rounded_border(max(2, int(2.6 * u)), (0x0F, 0x18, 0x22), hexrgb(0x3B5570), max(1, int(0.42 * u)))
    # Fix transparent corners to solid dark so BMP/ICO have clean square corners on all Windows versions
    for y in range(n):
        for x in range(n):
            rad = 2.6 * u
            cx = min(max(x, rad), n - 1 - rad)
            cy = min(max(y, rad), n - 1 - rad)
            if (x - cx) ** 2 + (y - cy) ** 2 > rad * rad:
                c.px[y][x] = (0x0F, 0x18, 0x22)
    return c


FONT_5X7 = {
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "B": ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    "C": ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    "D": ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "F": ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    "G": ["01111", "10000", "10000", "10011", "10001", "10001", "01111"],
    "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    "I": ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    "J": ["00111", "00010", "00010", "00010", "10010", "10010", "01100"],
    "K": ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "M": ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "Q": ["01110", "10001", "10001", "10001", "10101", "10010", "01101"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    "V": ["10001", "10001", "10001", "10001", "10001", "01010", "00100"],
    "W": ["10001", "10001", "10001", "10101", "10101", "10101", "01010"],
    "X": ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    "Y": ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    "Z": ["11111", "00001", "00010", "00100", "01000", "10000", "11111"],
    "0": ["01110", "10011", "10101", "10101", "11001", "10001", "01110"],
    "1": ["00100", "01100", "00100", "00100", "00100", "00100", "01110"],
    "2": ["01110", "10001", "00001", "00010", "00100", "01000", "11111"],
    "3": ["11110", "00001", "00001", "01110", "00001", "00001", "11110"],
    "4": ["00010", "00110", "01010", "10010", "11111", "00010", "00010"],
    "5": ["11111", "10000", "11110", "00001", "00001", "10001", "01110"],
    "6": ["01110", "10000", "11110", "10001", "10001", "10001", "01110"],
    "7": ["11111", "00001", "00010", "00100", "01000", "01000", "01000"],
    "8": ["01110", "10001", "10001", "01110", "10001", "10001", "01110"],
    "9": ["01110", "10001", "10001", "01111", "00001", "00001", "01110"],
    "!": ["00100", "00100", "00100", "00100", "00100", "00000", "00100"],
    "-": ["00000", "00000", "00000", "11111", "00000", "00000", "00000"],
    ".": ["00000", "00000", "00000", "00000", "00000", "01100", "01100"],
    " ": ["00000"] * 7,
}


def draw_text(c, x, y, text, scale, col, shadow=None):
    cx = x
    for ch in text:
        glyph = FONT_5X7.get(ch.upper(), FONT_5X7[" "])
        for gy, row in enumerate(glyph):
            for gx, bit in enumerate(row):
                if bit == "1":
                    if shadow is not None:
                        c.rect(cx + gx * scale + scale, y + gy * scale + scale, scale, scale, shadow)
                    c.rect(cx + gx * scale, y + gy * scale, scale, scale, col)
        cx += 6 * scale


def make_wizard_bmp():
    w, h = 164, 314
    c = Canvas(w, h)
    for y in range(h):
        t = y / h
        if t < 0.55:
            k = t / 0.55
            col = tuple(clamp(a + (b - a) * k) for a, b in zip((13, 22, 38), (50, 74, 108)))
        else:
            k = (t - 0.55) / 0.45
            col = tuple(clamp(a + (b - a) * k) for a, b in zip((50, 74, 108), (182, 138, 92)))
        c.rect(0, y, w, 1, col)

    rng = random.Random(42)
    for _ in range(75):
        sx, sy = rng.randrange(0, w), rng.randrange(0, 135)
        br = rng.randrange(150, 245)
        c.set(sx, sy, (br, br, clamp(br - 15)))
        if br > 225:
            c.set(sx + 1, sy, (br, br, br))
    # Moon + halo
    c.circle(124, 54, 17, (74, 92, 122))
    c.circle(124, 54, 12, (238, 226, 182))
    c.circle(128, 50, 9, (56, 80, 114))

    def ridge(base, amp, freq, phase, col):
        for x in range(w):
            yy = base - amp * (0.5 + 0.5 * math.sin(x * freq + phase)) \
                 - amp * 0.45 * math.sin(x * freq * 2.3 + phase * 1.7)
            top = int(yy)
            c.rect(x, top, 1, h - top, col)
            return_y = top

    # Far highlands with snow caps
    for x in range(w):
        yy = 152 - 34 * (0.5 + 0.5 * math.sin(x * 0.045 + 1.2)) - 14 * math.sin(x * 0.11)
        top = int(yy)
        c.rect(x, top, 1, h - top, (42, 62, 88))
        if top < 126:
            c.rect(x, top, 1, max(2, int((130 - top) * 0.5)), (208, 222, 236))

    ridge(172, 22, 0.05, 0.4, (32, 52, 68))

    # Pine silhouettes along ridge
    def pine(x, y, height, col, trunk):
        c.rect(x - 1, y - 2, 2, 5, trunk)
        tiers = 4
        for i in range(tiers):
            ty = y - int(height * (i + 1) / (tiers + 0.6))
            tw = int(height * 0.55 * (1 - i / (tiers + 0.4)))
            th = max(2, height // 4)
            c.rect(x - tw // 2, ty, max(1, tw), th, col)

    for x in range(-4, w + 6, 9):
        yy = int(178 - 14 * math.sin(x * 0.06 + 0.8))
        c.rect(x - 8, yy, 18, h - yy, (36, 78, 52))
        pine(x, yy + 4, rng.randrange(20, 34), (22, 52, 36), (45, 32, 24))

    # Rolling foreground meadow
    for x in range(w):
        yy = int(224 + 12 * math.sin(x * 0.055 + 2.0) + 5 * math.sin(x * 0.14))
        c.rect(x, yy, 1, h - yy, (64, 122, 58))
        c.rect(x, yy, 1, 3, (96, 166, 76))

    # River winding toward viewer
    for y in range(210, h):
        t = (y - 210) / (h - 210)
        cx = int(84 + 26 * math.sin(t * 3.6) * t)
        rw = int(6 + 44 * t)
        c.rect(cx - rw - 3, y, 2 * (rw + 3), 1, (214, 193, 122))
        c.rect(cx - rw, y, 2 * rw, 1, (48, 114, 174))
        if y % 7 == 0:
            c.rect(cx - rw // 2, y, max(2, rw // 2), 1, (104, 176, 226))

    # Foreground trees & torch glows
    for x, y, ht in [(-4, 258, 52), (26, 246, 40), (142, 248, 46), (166, 262, 56)]:
        pine(x, y, ht, (20, 50, 32), (40, 28, 20))
        pine(x, y, ht - 6, (30, 68, 42), (40, 28, 20))
    for tx, ty in [(58, 262), (112, 270), (70, 292)]:
        c.circle(tx, ty, 7, (112, 142, 74))
        c.circle(tx, ty, 4, (240, 192, 96))
        c.rect(tx - 1, ty, 2, 5, (86, 56, 30))
        c.rect(tx, ty - 2, 1, 2, (255, 244, 190))

    # Bottom vignette
    for y in range(296, h):
        c.rect(0, y, w, 1, (16, 26, 34))
    c.rect(0, h - 1, w, 1, hexrgb(0x5CD68B))
    return c


def make_header_bmp():
    c = Canvas(150, 57, (0, 0, 0))
    for x in range(150):
        k = x / 150.0
        col = tuple(clamp(a + (b - a) * k) for a, b in zip((17, 29, 43), (34, 58, 76)))
        c.rect(x, 0, 1, 57, col)
    c.rect(0, 55, 150, 2, hexrgb(0x5CD68B))
    emb = draw_emblem(40)
    for y in range(40):
        for x in range(40):
            c.set(100 + x, 8 + y, emb.px[y][x])
    for x, y in [(90, 14), (92, 40), (145, 20)]:
        c.rect(x, y, 2, 2, hexrgb(0xF4C95B))
    return c


def make_banner():
    w, h = 1200, 300
    c = Canvas(w, h)
    for y in range(h):
        k = y / h
        col = tuple(clamp(a + (b - a) * k) for a, b in zip((11, 20, 32), (22, 42, 56)))
        c.rect(0, y, w, 1, col)

    # Subtle isometric-like top-down tile field across background
    rng = random.Random(7)
    tile = 24
    palette = [0x6BA746, 0x64A041, 0x74AE4B, 0x5F9B3D]
    for gy in range(0, h, tile):
        for gx in range(0, w, tile):
            c.rect(gx + 1, gy + 1, tile - 2, tile - 2, palette[rng.randrange(len(palette))])

    # River across right side
    for y in range(h):
        cx = int(990 + 90 * math.sin(y * 0.012))
        c.rect(cx - 92, y, 184, 1, (0xDC, 0xC7, 0x85))
        c.rect(cx - 74, y, 148, 1, (0x3A, 0x78, 0xC2))
        if y % 22 < 3:
            c.rect(cx - 50, y, 70, 2, (0x63, 0xA8, 0xE8))

    # Top-down trees on left/right edges
    def top_tree(cx, cy, r):
        c.circle(cx + 5, cy + 6, r, (0x35, 0x5C, 0x2A))
        c.circle(cx, cy, r, (0x2F, 0x6E, 0x33))
        c.circle(cx - 3, cy - 3, int(r * 0.78), (0x45, 0x8C, 0x3E))
        c.circle(cx - 6, cy - 6, int(r * 0.45), (0x64, 0xB4, 0x55))
        c.rect(cx - 4, cy - 4, 8, 8, (0x6B, 0x44, 0x23))

    for tx, ty, tr in [(50, 50, 38), (130, 32, 30), (40, 240, 42), (170, 272, 32), (240, 48, 28),
                       (1140, 45, 36), (1080, 255, 40), (330, 270, 28), (820, 40, 30), (870, 265, 30)]:
        top_tree(tx, ty, tr)

    # Soft dark panel for title legibility
    for y in range(52, 248):
        for x in range(170, 1030):
            dx = max(0, 28 - (x - 170), x - (1030 - 28))
            dy = max(0, 28 - (y - 52), y - (248 - 28))
            if dx * dx + dy * dy <= 28 * 28:
                c.px[y][x] = (14, 24, 36)
    # Border glow around panel
    for y in range(50, 250):
        for x in range(168, 1032):
            on_edge = (x in (168, 169, 1030, 1031) and 78 <= y <= 222) or (y in (50, 51, 248, 249) and 196 <= x <= 1004)
            if on_edge:
                c.px[y][x] = (92, 214, 139)

    # Mini emblem on banner left
    emb = draw_emblem(112)
    for y in range(112):
        for x in range(112):
            c.set(198 + x, 94 + y, emb.px[y][x])

    draw_text(c, 336, 96, "OPENWORLD!", 10, hexrgb(0xF4C95B), (8, 12, 18))
    draw_text(c, 340, 192, "TOP-DOWN 2D SANDBOX RPG", 4, hexrgb(0x9BE8B5))
    return c


def main():
    os.makedirs(OUT, exist_ok=True)
    master = draw_emblem(64)
    sizes = []
    for s in (16, 24, 32, 48, 64, 128, 256):
        if s == 16:
            sizes.append(draw_emblem(16))
        elif s == 24:
            sizes.append(draw_emblem(24))
        elif s <= 64:
            sizes.append(master.scaled(s, s) if s != 64 else master)
        else:
            sizes.append(draw_emblem(64).scaled(s, s))
    save_ico(os.path.join(OUT, "openworld.ico"), sizes)
    draw_emblem(256).save_png(os.path.join(OUT, "icon-256.png"))
    make_wizard_bmp().save_bmp(os.path.join(OUT, "wizard.bmp"))
    make_header_bmp().save_bmp(os.path.join(OUT, "header.bmp"))
    make_banner().save_png(os.path.join(OUT, "banner.png"))
    print("Generated installer & README assets in", OUT)


if __name__ == "__main__":
    main()
