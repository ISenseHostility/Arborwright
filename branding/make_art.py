#!/usr/bin/env python3
"""Draws all of Arborwright's animated pixel art and its 16x16 textures. Needs Pillow and numpy.

    python3 branding/make_art.py [output folder] [name ...]

The trees are built the way the mod builds them: limbs first, then clumps of leaves on the limbs, each clump lit from
the upper left. A hologram is the same tree with its light mapped to blue, so what you preview is what you get.
"""
import math
import pathlib
import sys

import numpy as np
from PIL import GifImagePlugin, Image

TAU = 2 * math.pi
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0


def ramp(*colors):
    return np.array([[int(c[i:i + 2], 16) for i in (0, 2, 4)] for c in colors], dtype=np.uint8)


# Each material goes from shade to sun. The shades lean to blue and the lights to yellow.
WILLOW = ramp('12302f', '1d4c35', '30703a', '549a3c', '86c040', 'bddb52', 'eef58c')
OAK = ramp('122b30', '1b4334', '2a6138', '46853d', '72aa44', 'a9cc58', 'dbea8c')
SPRUCE = ramp('0e222e', '143640', '1d4d4b', '2e6a58', '4b8a66', '7fb07a')
RED = ramp('34102a', '64182f', '9c262f', 'd03f31', 'ef6b3b', 'fda35a', 'ffd592')
ORANGE = ramp('43181f', '7d2a1f', 'b84a20', 'e37424', 'f9a035', 'ffcb58', 'fff0a4')
GOLDEN = ramp('47251b', '82471a', 'bd771f', 'e6a62b', 'f8cd45', 'ffe97a', 'fffac8')
CHERRY = ramp('451b45', '7a2f63', 'b34c84', 'de75a5', 'f4a3c3', 'fccddd', 'fff3f5')
BARK = ramp('1c1420', '332128', '523530', '78533f', '9f764f', 'c9a26f')
DARKBARK = ramp('1b1222', '2f1c2e', '4a2d3a', '6a4349', '8f6259', 'b98a70')
HOLO = ramp('1f5fae', '2f8ad8', '4db4f2', '86dbfc', 'c4f3ff', 'ffffff')


class Art:
    """A small picture: its colors, and which of its pixels are there at all."""

    def __init__(self, w, h, fill=None):
        self.w, self.h = w, h
        self.rgb = np.zeros((h, w, 3), dtype=np.uint8)
        self.on = np.zeros((h, w), dtype=bool)
        if fill is not None:
            self.rgb[:], self.on[:] = fill, True

    def dot(self, x, y, color):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.rgb[y, x], self.on[y, x] = color, True

    def dots(self, x, y, colors):
        """Many dots at once. Later ones cover earlier ones."""
        x, y = np.asarray(x).astype(int), np.asarray(y).astype(int)
        ok = (x >= 0) & (x < self.w) & (y >= 0) & (y < self.h)
        self.rgb[y[ok], x[ok]] = colors[ok] if getattr(colors, 'ndim', 1) == 2 else colors
        self.on[y[ok], x[ok]] = True

    def paste(self, other, x, y):
        x, y = int(round(x)), int(round(y))
        x0, y0, x1, y1 = max(x, 0), max(y, 0), min(x + other.w, self.w), min(y + other.h, self.h)
        if x0 >= x1 or y0 >= y1:
            return
        part = (slice(y0 - y, y1 - y), slice(x0 - x, x1 - x))
        on = other.on[part]
        self.rgb[y0:y1, x0:x1][on] = other.rgb[part][on]
        self.on[y0:y1, x0:x1] |= on


# ------------------------------------------------------------------------------------------------------------ trees

# Leaves are drawn as little marks of two to five pixels, never as single ones: that is what keeps foliage from turning to noise.
MARKS = [((0, 0), (1, 0), (2, 0), (1, 1)), ((0, 0), (1, 0), (1, 1), (2, 1)), ((1, 0), (2, 0), (0, 1), (1, 1)),
         ((0, 0), (0, 1), (1, 1)), ((0, 0), (1, 0), (0, 1)), ((1, 0), (0, 1), (1, 1), (2, 1)), ((0, 0), (1, 0), (2, 0), (3, 1))]


def tidy(level):
    """Gives a pixel that matches none of its neighbors the color next to it."""
    padded = np.pad(level, 1, constant_values=-1)
    around = np.stack([padded[:-2, 1:-1], padded[2:, 1:-1], padded[1:-1, :-2], padded[1:-1, 2:]])
    alone = (level >= 0) & ~(around == level).any(0)
    pick = np.sort(around, axis=0)[2]
    return np.where(alone & (pick >= 0), pick, level)


def clump(rx, ry, colors, seed, lift=0.0, light=(-0.5, -0.86)):
    """A cushion of leaves."""
    rng = np.random.default_rng(seed)
    w, h = int(rx * 2 + 9), int(ry * 2 + 9)
    cx, cy = w / 2, h / 2
    level = np.full((h, w), -1)
    yy, xx = np.mgrid[0:h, 0:w]
    bumps = rng.random(3) * TAU
    marks = []
    for gy in np.arange(-ry, ry + 0.1, 1.84):
        for gx in np.arange(-rx, rx + 0.1, 2.3):
            x, y = gx + rng.uniform(-1, 1) * 1.15, gy + rng.uniform(-1, 1) * 1.03
            angle = math.atan2(y / ry, x / rx)
            edge = 0.93 + 0.08 * math.sin(3 * angle + bumps[0]) + 0.06 * math.sin(7 * angle + bumps[1])
            d = math.hypot(x / rx, y / ry) / edge
            if d > 1:
                continue
            up = math.sqrt(max(0.0, 1 - d * d))
            lit = (x / rx * light[0] + y / ry * light[1]) * 0.72 + up * 0.22
            marks.append((0.36 + lift + lit * 0.62 + rng.normal() * 0.035, x, y, rng.integers(len(MARKS))))
    inner = ((xx + 0.5 - cx) / rx) ** 2 + ((yy + 0.5 - cy) / ry) ** 2 < 0.72
    top = len(colors) - 1
    under = 0.26 + lift + 0.62 * 0.72 * ((xx + 0.5 - cx) / rx * light[0] + (yy + 0.5 - cy) / ry * light[1])
    level[inner] = np.clip(np.round(under * top), 0, top).astype(int)[inner]
    for shade, x, y, kind in sorted(marks):
        value = int(np.clip(round(shade * top), 0, top))
        for dx, dy in MARKS[kind]:
            px, py = int(cx + x + dx - 1), int(cy + y + dy - 0.5)
            if 0 <= px < w and 0 <= py < h:
                level[py, px] = value
    level = tidy(tidy(level))
    art = Art(w, h)
    art.on = level >= 0
    art.rgb[art.on] = colors[level[art.on]]
    return art


def limb(art, points, thick, thin, colors):
    """A tapering branch through the given points, lit on its left side."""
    points = np.array(points, dtype=float)
    path = []
    for i in range(len(points) - 1):
        before, a, b, after = points[max(i - 1, 0)], points[i], points[i + 1], points[min(i + 2, len(points) - 1)]
        for t in np.linspace(0, 1, 24, endpoint=False):
            # A Catmull-Rom curve, so limbs bend instead of having corners.
            path.append(0.5 * (2 * a + (b - before) * t + (2 * before - 5 * a + 4 * b - after) * t ** 2 + (3 * a - before - 3 * b + after) * t ** 3))
    path.append(points[-1])
    path = np.array(path)
    yy, xx = np.mgrid[0:art.h, 0:art.w]
    best = np.full((art.h, art.w), 9.0)
    side = np.zeros((art.h, art.w))
    for i, (x, y) in enumerate(path):
        r = thick + (thin - thick) * (i / len(path)) ** 0.8
        x0, x1, y0, y1 = int(max(x - r - 1, 0)), int(min(x + r + 2, art.w)), int(max(y - r - 1, 0)), int(min(y + r + 2, art.h))
        if x0 >= x1 or y0 >= y1:
            continue
        dx, dy = xx[y0:y1, x0:x1] + 0.5 - x, yy[y0:y1, x0:x1] + 0.5 - y
        d = np.hypot(dx, dy) / max(r, 0.5)
        near = d < np.minimum(best[y0:y1, x0:x1], 1.0)
        best[y0:y1, x0:x1][near] = d[near]
        side[y0:y1, x0:x1][near] = ((-dx * 0.8 - dy * 0.5) / max(r, 0.8))[near]
    on = best < 1
    grain = ((xx * 2 + np.floor(yy / 3) * 3) % 7 == 0) * -0.14
    level = np.clip(np.floor((0.42 + side * 0.48 + grain) * len(colors)), 0, len(colors) - 1).astype(int)
    art.rgb[on] = colors[level[on]]
    art.on |= on


class Tree:
    """Parts from back to front, around a foot at the middle of the bottom edge. Each part moves with the wind on its own."""

    def __init__(self, w, h, size=1.0):
        self.w, self.h, self.size, self.parts = int(w * size) // 2 * 2, int(h * size) + 1, size, []

    def wood(self, limbs, roots, colors):
        """Limbs are (points, thick, thin). roots are (x of the trunk, how far each root reaches)."""
        art, k = Art(self.w, self.h), self.size
        middle, reach = roots
        limbs = limbs + [([(middle, -7), (middle + dx * 0.6, -2), (middle + dx, 0)], 2.6, 0.8) for dx in reach]
        for points, thick, thin in limbs:
            limb(art, [(self.w // 2 + x * k, self.h + y * k) for x, y in points], max(thick * k, 0.9), max(thin * k, 0.7), colors)
        self.parts.append(('art', art, 0, 0, 0.0, 0.0))

    def leaves(self, x, y, rx, ry, colors, seed, lift=0.0, flex=0.6):
        x, y, rx, ry = (v * self.size for v in (x, y, rx, ry))
        art = clump(max(rx, 2), max(ry, 2), colors, seed, lift)
        self.parts.append(('art', art, self.w // 2 + x - art.w / 2, self.h + y - art.h / 2, flex, x / 40.0 + y / 70.0))

    def strands(self, x, y, rx, ry, colors, seed, drop, lift=0.0, floor=-4, start=-0.05):
        """Hair that falls from a cushion of leaves. It hangs in locks, each light on the left and dark on the right."""
        rng = np.random.default_rng(seed)
        x, y, rx, ry, drop = (v * self.size for v in (x, y, rx, ry, drop))
        rows = []
        left = -rx
        while left < rx:
            wide = int(rng.integers(3, 6))
            u = float(np.clip((left + wide / 2) / rx, -0.98, 0.98))
            tone = 0.47 + lift - u * 0.15 + rng.choice((-0.09, 0.0, 0.07))
            long = drop * (0.68 + 0.32 * rng.random()) * (0.86 + 0.14 * abs(u))
            high = rng.integers(0, 3)
            for c in range(wide):
                across = c / (wide - 1)
                by = self.h + y + ry * start + ry * 0.34 * math.sqrt(1 - u * u) + high + (c * 7 + int(left)) % 3
                length = int(min(long * (1 - 0.5 * abs(across - 0.45)) - rng.integers(0, 4), self.h + floor - rng.integers(0, 4) - by))
                for i in range(max(length, 0)):
                    fall = i / length
                    shade = tone + (0.13, 0.05, -0.06, -0.15, -0.2)[int(across * 4)] - 0.2 * fall + max(0, 0.16 - i * 0.03) + (0.14 if fall > 0.82 and across < 0.7 else 0)
                    rows.append((self.w // 2 + x + left + c, by + i, fall, i, self.w // 2 + x + left, 0, tone, shade))
                    if fall > 0.4 and (i + c * 2) % 5 < 2 and c in (0, wide - 1):
                        rows.append((self.w // 2 + x + left + c, by + i, fall, i, self.w // 2 + x + left, -1 if c == 0 else 1, tone, shade))
            left += wide
        rows.sort(key=lambda r: r[6])
        data = np.array(rows).reshape(-1, 8)
        top = len(colors) - 1
        self.parts.append(('strands', data[:, :6], colors[np.clip(np.round(data[:, 7] * top), 0, top).astype(int)], 0, 0, 0))

    def draw(self, turn=0.0, swing=1.0, gust=0.0):
        """turn runs from 0 to 1 over one breath of wind. gust leans everything that hangs to one side."""
        art = Art(self.w, self.h)
        for kind, a, b, c, flex, phase in self.parts:
            if kind == 'art':
                art.paste(a, b + flex * swing * math.sin(TAU * (turn - phase)) + flex * gust * 0.5, c + 0.4 * flex * math.sin(TAU * (turn - phase) + 1))
            else:
                # A lock moves as one, and the wind reaches one lock after the other.
                x, y, fall, i, lock, leaf = a.T
                wave = np.sin(TAU * (turn - lock / 70.0 - i / 60.0)) * 2.2 * swing + 0.7 * np.sin(TAU * (2 * turn - lock / 31.0)) * swing + gust * 4
                art.dots(np.round(x + fall ** 1.3 * wave) + leaf, y, b)
        return art


# Cushions are (x, y, half width, half height, lift), and a willow's also say how far their hair falls.
TREES = {
    # A dome with curtains on both sides of an open middle.
    'willow': dict(size=(128, 104), colors=WILLOW, bark=BARK, seed=4, back=[(-2, -66, 40, 20, -0.12)],
                   curtains=[(-26, -64, 27, 10, 40, -0.34), (27, -64, 27, 10, 40, -0.36)],
                   limbs=[([(-2, -2), (-3, -16), (2, -32), (-2, -56)], 5.5, 3), ([(1, -30), (12, -42), (22, -54)], 3, 1),
                          ([(-1, -34), (-10, -44), (-18, -56)], 3, 1)],
                   roots=(-2, (-10, -6, 7, 12)),
                   front=[(1, -88, 24, 13, 0.07, 16), (-28, -77, 20, 12, 0.04, 54), (29, -75, 20, 12, -0.05, 54),
                          (-47, -61, 13, 10, 0.01, 52), (48, -59, 13, 10, -0.09, 52), (-13, -69, 17, 11, 0.03, 25), (14, -65, 16, 10, -0.03, 23)]),
    # A broad dome on a forked trunk.
    'maple': dict(size=(118, 98), colors=ORANGE, bark=BARK, seed=11, back=[(-22, -50, 24, 13, -0.3), (22, -48, 24, 13, -0.34), (0, -56, 28, 16, -0.3)],
                  limbs=[([(2, -2), (3, -12), (-1, -24), (2, -40)], 5.4, 2.4), ([(1, -18), (-8, -27), (-19, -33), (-28, -46)], 3.4, 1.2),
                         ([(1, -22), (13, -27), (22, -36), (27, -46)], 3.4, 1.2)],
                  roots=(2, (-13, -6, 6, 11)),
                  front=[(1, -83, 23, 14, 0.08), (-25, -73, 21, 14, 0.05), (27, -71, 21, 14, -0.05), (-42, -54, 15, 12, 0.02),
                         (43, -52, 15, 12, -0.09), (2, -66, 22, 14, 0.02), (-22, -50, 18, 11, 0.01), (23, -48, 18, 11, -0.06)]),
    # Flat cushions on a trunk that leans out and comes back.
    'cherry': dict(size=(122, 92), colors=CHERRY, bark=DARKBARK, seed=23, back=[(-20, -58, 24, 9, -0.3), (22, -60, 22, 9, -0.34)],
                   limbs=[([(-6, -2), (-5, -12), (4, -24), (2, -40), (-4, -62)], 4.8, 1.8), ([(3, -26), (16, -36), (32, -46)], 3, 1),
                          ([(2, -36), (-14, -44), (-32, -48)], 2.8, 1)],
                   roots=(-6, (-10, -5, 6, 12)),
                   front=[(4, -78, 25, 12, 0.07), (-25, -68, 21, 11, 0.05), (31, -66, 20, 11, -0.04), (-42, -52, 16, 9, 0.02),
                          (45, -50, 14, 9, -0.07), (3, -62, 18, 10, 0.02), (-18, -50, 13, 7, 0.0), (24, -51, 13, 7, -0.04)]),
    # Leans to one side, so you can tell when it turns.
    'oak': dict(size=(112, 88), colors=OAK, bark=BARK, seed=31, back=[(8, -52, 22, 9, -0.3), (32, -44, 14, 7, -0.34)],
                limbs=[([(-14, -2), (-15, -13), (-6, -26), (4, -36), (8, -56)], 5.4, 2), ([(-5, -28), (-16, -38), (-28, -42)], 3, 1),
                       ([(2, -33), (18, -36), (34, -42)], 3, 1)],
                roots=(-14, (-12, -6, 7, 13)),
                front=[(12, -74, 23, 12, 0.07), (-10, -64, 17, 10, 0.05), (36, -62, 17, 11, -0.03), (-32, -46, 14, 8, 0.03),
                       (16, -58, 18, 10, 0.0), (42, -46, 12, 7, -0.07)]),
}


def grow(kind, size=1.0, colors=None, seed=0):
    plan = TREES[kind]
    colors, seed = plan['colors'] if colors is None else colors, plan['seed'] + seed
    tree = Tree(*plan['size'], size)
    for i, (x, y, rx, ry, lift) in enumerate(plan['back']):
        tree.leaves(x, y, rx, ry, colors[:5], seed + 50 + i, lift)
    for i, (x, y, rx, ry, drop, lift) in enumerate(plan.get('curtains', ())):
        tree.strands(x, y, rx, ry, colors, seed + 60 + i, drop, lift)
    tree.wood(plan['limbs'], plan['roots'], plan['bark'])
    for i, (x, y, rx, ry, lift, *drop) in enumerate(plan['front']):
        tree.leaves(x, y, rx, ry, colors, seed + i, lift)
        if drop:
            tree.strands(x, y, rx - 1, ry, colors, seed + 20 + i, drop[0], lift)
    return tree


def spruce(h=40, wide=11, colors=SPRUCE, seed=0, tiers=5):
    """Skirts of needles, each in the shade of the one above."""
    rng = np.random.default_rng(seed)
    art = Art(wide * 2 + 5, h)
    cx, top = art.w // 2, len(colors) - 1
    crown_h = h - max(2, h // 12)
    for y in range(crown_h, h):
        for dx in (-1, 0, 1)[: 2 if h < 30 else 3]:
            art.dot(cx + dx, y, colors[0])
    edges = crown_h * (np.arange(1, tiers + 1) / tiers) ** 0.86
    before = 0.0
    for n, edge in enumerate(edges):
        full = wide * (0.2 + 0.8 * (n + 1) / tiers) * rng.uniform(0.9, 1.08)
        start = before * 0.9 if n else 0
        for y in range(int(start), int(edge) + 1):
            part = min(max((y - start) / max(edge - start, 1), 0), 1)
            half = full * (0.16 + 0.84 * part ** 0.9) if n else full * part
            for side in (-1, 1):
                reach = int(round(half + rng.uniform(-0.8, 0.8) * (part > 0.3)))
                for d in range(0 if side > 0 else 1, reach + 1):
                    # Needle tips droop, so the lower edge of each skirt is ragged.
                    if y > edge - 1.5 and (d * 5 + n * 3) % 4 == 0:
                        continue
                    across = side * d / max(full, 1)
                    shade = 0.2 + 0.5 * part - 0.3 * across + 0.12 * ((d * 2 + y) % 5 == 0) - (0.22 if part < 0.25 and n else 0)
                    art.dot(cx + side * d, y, colors[int(np.clip(round(shade * top), 0, top))])
        before = edge
    return art


# ------------------------------------------------------------------------------------------------------------ scenery

SKY = ramp('3b78bd', '4f90cf', '6aa9db', '8dc3e4', 'b3dbe8', 'd9ecdf', 'f8efcf')
CLOUD = ramp('9dbfe0', 'bcd3ea', 'dbe6f0', 'f4f3ef', 'ffffff')
GRASS = ramp('16323a', '1f4b3a', '2f6b3a', '4c9140', '7fb948', 'b9dc5c')
SOIL = ramp('231a26', '3a2830', '563a36', '77533f')
WATER = ramp('1d5580', '276a95', '3985aa', '58a6bf', '8fd0d6', 'e9fff4')
FAR = ramp('6a9cc6', '7eadd0', '93bedb', 'bdd6e4', 'eef3ec')
HAZE = ramp('3f7f94', '4c9099', '5fa5a0', '7cbca8')
MIST = ramp('235a6b', '2c6c73', '3b8079', '559a82', '7cb790')
INK = np.array([18, 26, 40], dtype=np.uint8)
CRYSTAL = ramp('1f7a4a', '3fc55e', '9df27c', 'f2ffd0')


def mix(a, b, part):
    return np.round(np.asarray(a, dtype=float) * (1 - part) + np.asarray(b, dtype=float) * part).astype(np.uint8)


def grid(w, h):
    yy, xx = np.mgrid[0:h, 0:w]
    return xx, yy, np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]


def shade(level, colors, dither, soft=0.5):
    """Snaps levels from 0 to 1 to a ramp. Only where two colors meet, soft parts of a step are dithered."""
    level = np.clip(level, 0, 1) * (len(colors) - 1)
    low = np.minimum(np.floor(level), len(colors) - 2)
    up = (level - low - 0.5) / soft + 0.5 > dither + 0.03
    return colors[(low + up).astype(int)]


def cloud(art, x, y, puffs, time, period, seed, colors=CLOUD):
    """Puffs that swell and shrink out of step, so a cloud lives without having to leave."""
    xx, yy, dither = grid(art.w, art.h)
    top = np.full((art.h, art.w), -1.0)
    rng = np.random.default_rng(seed)
    for px, py, r in puffs:
        a, b = rng.random(2)
        r = r + 0.8 * math.sin(TAU * (time / period + a))
        cx, cy = x + px + 2 * math.sin(TAU * (time / period + b)), y + py
        dx, dy = (xx + 0.5 - cx) / r, (yy + 0.5 - cy) / r
        inside = (dx * dx + dy * dy < 1) & (yy < y)
        lit = 0.66 - dy * 0.55 - dx * 0.38
        # Puffs further down the list stand in front, and their lit tops cut into the shade of those behind.
        top = np.where(inside, np.clip(lit, 0.05, 1), top)
    on = top >= 0
    art.rgb[on] = shade(top - np.clip(4 - (y - yy), 0, 4) * 0.09, colors, dither, 0.35)[on]


def hill(art, line, colors, steep=26.0):
    """Fills everything under a line of heights, lit along its top."""
    xx, yy, dither = grid(art.w, art.h)
    depth = yy - np.array([line(x) for x in range(art.w)])[None, :]
    on = depth >= 0
    art.rgb[on] = shade(0.9 - depth / steep, colors, dither)[on]
    art.on |= on


def peaks(art, tops, colors, base):
    """Far mountains: the side to the sun is light, the other one dark, and both fade into the mist below."""
    xx, yy, dither = grid(art.w, art.h)
    for x, y, slope in tops:
        down = yy - y
        ridge = x + np.round(2.5 * np.sin(down * 0.45) + down * 0.25)
        on = down > np.abs(xx - x) * slope + np.round(1.2 * np.sin(xx * 0.9))
        sun = xx < ridge
        level = np.where(sun, 0.34, 0.0) + np.clip(down / (base - y), 0, 1) ** 2 * np.where(sun, 0.3, 0.42)
        snow = down < 8 + 2 * np.sin(xx * 1.1) + 1.5 * np.sin(xx * 0.5)
        color = np.where(snow[..., None], colors[np.where(sun, 4, 3)], shade(level, colors[:4], dither))
        art.rgb[on] = color[on]
        art.on |= on


def forest(art, line, colors, seed, step, height, wide, where=None, tiers=4):
    """A row of spruces along a line of heights."""
    rng = np.random.default_rng(seed)
    x = -3.0
    while x < art.w + 4:
        if where is None or where(x):
            h = int(height * rng.uniform(0.7, 1.2))
            tree = spruce(h, max(2, int(round(wide * h / height))), colors, int(rng.integers(1e6)), tiers)
            art.paste(tree, x - tree.w // 2, line(x) - h + 3)
        x += step * rng.uniform(0.6, 1.4)


BEAT = 5


def mirror(art, on, edge, time, period, squash=1.7, tint=(36, 98, 140), part=0.46, calm=2):
    """Water shows what stands above its far edge, upside down and shaken by ripples."""
    xx, yy, _ = grid(art.w, art.h)
    edge = np.broadcast_to(np.asarray(edge), (art.w,))[None, :]
    # New ripples only every few frames: water looks calmer that way, and the file stays small.
    beat = time // (BEAT * calm) * BEAT * calm / period * TAU
    wobble = np.round(np.sin(yy * 1.9 + beat * 8 / calm) * np.clip(0.6 + (yy - edge) / 9, 0, 2.2)).astype(int)
    sx = np.clip(xx + wobble, 0, art.w - 1)
    sy = np.clip((edge - 1 - (yy - edge) * squash).astype(int), 0, art.h - 1)
    art.rgb[on] = mix(art.rgb[sy, sx], tint, part)[on]


def glints(art, on, top, time, period, count=60, seed=5):
    """Dashes of sky on the water. They are longer and further apart close by."""
    rng = np.random.default_rng(seed)
    for _ in range(count):
        part = rng.random() ** 0.8
        y, x, phase, size = int(top + 1 + part * (art.h - top - 2)), rng.random() * art.w, rng.random(), 3 + part * 11
        bright = rng.random() < 0.5
        wave = math.sin(TAU * (time // BEAT * BEAT / period * 3 + phase))
        length = int(size * wave)
        for dx in range(-length // 2, length // 2 + 1) if length > 1 else ():
            px = int(x + dx)
            if 0 <= px < art.w and on[y, px]:
                art.rgb[y, px] = WATER[5 if wave > 0.9 and bright else 4 if wave > 0.5 else 3]


def turf(art, line, x0, x1, seed, under=None, soil=3):
    """A bank of grass with a ragged lip. Without soil it is all meadow, with strokes of taller grass."""
    rng = np.random.default_rng(seed)
    for x in range(max(0, int(x0)), min(art.w, int(x1))):
        top = int(round(line(x)))
        bottom = art.h if under is None else int(under(x))
        drip = (2, 3, 4, 3, 5, 3, 2, 4)[x * 3 % 8]
        for y in range(top, min(bottom, art.h)):
            d = y - top
            if d < drip + 2:
                color = GRASS[5 if d == 0 else 4 if d < 2 else 3 if d < drip else 2]
            elif soil:
                color = SOIL[3 if (x * 5 + y * 7) % 13 == 0 else 2 if d < drip + 4 else 1 if d < drip + 2 + soil * 2 else 0]
            else:
                color = GRASS[2 if d < drip + 9 else 1]
            art.dot(x, y, color)
    if not soil:
        strokes = []
        for _ in range(int((x1 - x0) * 1.1)):
            x = rng.uniform(x0, x1)
            strokes.append((line(x) + 6 + rng.random() * 18, x, rng.integers(2, 5), rng.integers(2)))
        for y, x, size, lean in sorted(strokes):
            deep = y - line(x)
            tone = 4 if deep < 8 else 3 if deep < 16 else 2
            for i in range(size):
                if art.on[min(int(y) - i, art.h - 1), min(int(x), art.w - 1)]:
                    art.dot(x + (lean if i == size - 1 else 0), y - i, GRASS[tone if i >= size - 2 else tone - 1])
                    art.dot(x + 1 - lean * 2, y - i // 2, GRASS[tone - 1])


PETALS = ramp('fff4d6', 'f6a0c4', 'ffd45c', 'b9a4f4')


def plants(art, line, x0, x1, seed, time, period, flowers=0.06, tufts=0.25):
    """Tufts that bend in the wind, and a few flowers."""
    rng = np.random.default_rng(seed)
    for _ in range(int((x1 - x0) * tufts)):
        x, size, tone = rng.uniform(x0 + 1, x1 - 1), rng.integers(2, 5), rng.integers(3, 6)
        lean = round(0.8 * math.sin(TAU * (time / period * 4 - x / 60)))
        for i in range(size):
            art.dot(x + (lean if i > size // 2 else 0), line(x) - i, GRASS[tone if i else 3])
    for _ in range(int((x1 - x0) * flowers)):
        x, size, color = rng.uniform(x0 + 3, x1 - 3), rng.integers(3, 6), PETALS[rng.integers(4)]
        lean = round(0.8 * math.sin(TAU * (time / period * 4 - x / 60)))
        y = int(round(line(x))) - size
        for i in range(size):
            art.dot(x + (lean if i > 1 else 0), y + size - i, GRASS[3])
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            art.dot(int(x) + lean + dx, y + dy, color)
        art.dot(int(x) + lean, y, (232, 140, 48))


def reeds(art, spots, time, period):
    """Cattails. Each spot is x, y of the foot and a height."""
    for x, y, tall in spots:
        sway = 1.3 * math.sin(TAU * (time / period * 4 - x / 60))
        for side in (-1, 1):
            for i in range(int(tall * 0.6)):
                art.dot(x + side * (i / 4) ** 1.2 + sway * (i / tall) ** 2, y - i, GRASS[3 if side < 0 else 2])
        for i in range(tall):
            bend = round(sway * (i / tall) ** 2)
            art.dot(x + bend, y - i, GRASS[4 if i < tall - 7 else 3])
            if tall - 6 <= i < tall - 1:
                art.dot(x + bend, y - i, (148, 88, 52))
                art.dot(x + 1 + bend, y - i, (94, 52, 40))


CABIN = """
..........rr......
..........kR......
......aa..kR......
.....AAAa.kR......
....AAAAAakR......
...AAAAAAAaa......
..AAAAAAAAAaa.....
.AAAAAAAAAAAaa....
aaaaaaaaaaaaaaa...
..lwwwlwwdwwwd....
..lwyYlwkkkwwd....
..lwYYlwkkkwwd....
..llllllkkkldd....
..lwwwwwkkkwwd....
"""
CABIN_COLORS = {k: ramp(v)[0] for k, v in {'a': '6b2f33', 'A': 'a84a3c', 'r': 'c9b7a8', 'R': '8a7b80', 'k': '33222e', 'l': 'c08a56',
                                           'w': '9a6a46', 'd': '6a4438', 'y': 'fff0a0', 'Y': 'ffc95c'}.items()}


def cabin(art, x, y, time, period):
    """Somebody lives on the far shore. Feet at y."""
    for i in range(7):
        age = ((time / period * 5) + i / 7) % 1
        size = 1 + age * 1.7
        cx, cy = x + 11 + age * 9 + 1.5 * math.sin(TAU * (age + i / 7)), y - 15 - age * 17
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                if dx * dx + dy * dy <= size * size and BAYER[int(cy + dy) % 4, int(cx + dx) % 4] < 1.35 * (1 - age):
                    art.dot(cx + dx, cy + dy, CLOUD[3 if dx + dy < 1 else 2])
    stamp(art, CABIN, x, y - 14, CABIN_COLORS)


def butterfly(art, x, y, time, period, color, seed):
    a, b = np.random.default_rng(seed).random(2)
    x += 13 * math.sin(TAU * (time / period + a)) + 4 * math.sin(TAU * (time / period * 3 + b))
    y += 5 * math.sin(TAU * (time / period * 2 + b)) + 2 * math.sin(TAU * (time / period * 5 + a))
    art.dot(x, y, INK)
    if time // 2 % 2:
        for dx, dy in ((-1, -1), (1, -1), (-1, 0), (1, 0), (-2, -1), (2, -1)):
            art.dot(x + dx, y + dy, color)
    else:
        art.dot(x, y - 1, color)
        art.dot(x + 1, y - 1, color)


# ------------------------------------------------------------------------------------------------------- the arborwright

WRIGHT = '''
......CCc......
.....CCcccc....
....CCcccccd...
....Ccccccccd..
...CCccckkkkd..
...Ccccksssss..
...Ccccksesse..
...CccckSssss..
....cccdSsss...
....LLlllllm...
...LLllllllmm..
..LlLlmllmlmm..
..CCmccmcmdd...
..CCcccccccd...
..CCccccccdd...
..CCccccccdd...
.CCcccccccddd..
.CCcccccccddd..
.CCccccccdddd..
.Ccccccccdddd..
..dccccddddd...
'''
FEET = '....bbb.bbb....\n....kbbb.kbbb..'
DRESS = {'C': 'ee8a4a', 'c': 'cf5b36', 'd': '93342f', 'k': '2a1822', 's': 'ffd7a8', 'S': 'e2a577', 'e': '2a1822',
         'L': 'b9dc5c', 'l': '6fae45', 'm': '2f6b3a', 'b': '5c3b30'}
DRESS = {k: ramp(v)[0] for k, v in DRESS.items()}


def stamp(art, text, x, y, colors):
    for dy, row in enumerate(text.strip('\n').split('\n')):
        for dx, key in enumerate(row):
            if key in colors:
                art.dot(x + dx, y + dy, colors[key])


def staff(art, x0, y0, x1, y1, pulse=0.0):
    """Gnarled wood from (x0, y0) up to a leaf of green crystal at (x1, y1)."""
    steps = int(max(abs(x1 - x0), abs(y1 - y0)))
    for i in range(steps + 1):
        t = i / steps
        knot = round(0.7 * math.sin(t * 9))
        x, y = round(x0 + (x1 - x0) * t) + (knot if abs(y1 - y0) > abs(x1 - x0) else 0), round(y0 + (y1 - y0) * t)
        band = 0.30 < t < 0.36 or 0.72 < t < 0.78
        art.dot(x, y, (122, 108, 116) if band else BARK[4])
        art.dot(x + 1, y + (0 if abs(y1 - y0) > abs(x1 - x0) else 1), (52, 46, 56) if band else BARK[1])
    for dx, dy, c in ((0, -4, 3), (-1, -3, 2), (0, -3, 3), (1, -3, 1), (-1, -2, 3), (0, -2, 2), (1, -2, 1), (-1, -1, 2), (0, -1, 2),
                      (1, -1, 1), (2, -2, 0), (-2, -2, 1), (-2, -1, 1), (0, 0, 0), (2, -1, 0), (-1, 0, 0), (1, 0, 0), (-3, 0, 4), (3, 0, 5)):
        art.dot(round(x1) + dx, round(y1) + dy, CRYSTAL[c] if c < 4 else BARK[c - 1 - (c == 5) * 2])
    halo(art, x1, y1 - 2, 7 + 2 * pulse, CRYSTAL[2], 0.5 + 0.4 * pulse)


def halo(art, x, y, r, color, strength=0.6):
    """Light in the air, as a dither that thins out."""
    xx, yy, dither = grid(art.w, art.h)
    d = np.hypot(xx - x, yy - y)
    on = (d < r) & (d > 3) & (dither < (1 - d / r) * strength)
    art.rgb[on] = color


def arborwright(art, x, y, pose, time, period, pulse=0.0, tool='staff'):
    """Feet at (x, y). pose runs from 0 (at rest) over 1 (pointing) to 2 (click). Returns where the magic comes from."""
    breath = 1 if math.sin(TAU * time / period * 4) > 0.35 and pose < 0.5 else 0
    lean = 1 if pose > 1.4 else 0
    left, top = x - 7, y - 22
    stamp(art, FEET, left, y - 2, DRESS)
    stamp(art, WRIGHT, left + lean, top + breath, DRESS)
    if breath:
        for dx in range(3, 12):
            art.dot(left + dx, y - 3, DRESS['d'])
    up = min(pose, 1.0)
    hand = (round(x + 7 + 3 * up + 2 * lean), round(top + 13 - 2 * up) + breath)
    tip = (round(x + 7 + 15 * up + 3 * lean), round(top - 2 + 2 * up + 2 * lean))
    if tool == 'staff':
        staff(art, x + 8 - up + lean, y - 1 - 5 * up, *tip, pulse)
    shoulder = x + 2
    for ax in range(shoulder, hand[0] + 2):
        ay = top + 12 + breath + round((hand[1] - top - 12 - breath) * (ax - shoulder) / (hand[0] - shoulder))
        sleeve = ax < hand[0]
        for dy, key in ((0, 'C' if sleeve else 's'), (1, 'c' if sleeve else 'S'), (2, 'd' if sleeve else None)):
            if key:
                art.dot(ax, ay + dy, DRESS[key])
    if tool == 'pouch':
        tip = (hand[0] + 2, hand[1])
        for dx, dy, c in ((0, -1, 2), (1, -1, 3), (0, 0, 1), (1, 0, 2), (2, 0, 1), (-1, 0, 1)) if pose > 0.3 else ():
            art.dot(hand[0] + dx, hand[1] + dy - 1, CRYSTAL[c])
        return tip
    return tip[0], tip[1] - 2


# ------------------------------------------------------------------------------------------------------------- lettering

LETTERS = {
    'A': '..###..|.#####.|###.###|##...##|##...##|#######|#######|##...##|##...##|##...##',
    'R': '######.|#######|##...##|##...##|#######|######.|##.##..|##..##.|##...##|##...##',
    'B': '######.|#######|##...##|##..###|######.|######.|##..###|##...##|#######|######.',
    'O': '.#####.|#######|##...##|##...##|##...##|##...##|##...##|##...##|#######|.#####.',
    'W': '##.....##|##.....##|##.....##|##..#..##|##.###.##|##.###.##|#########|####.####|###...###|##.....##',
    'I': '####|####|.##.|.##.|.##.|.##.|.##.|.##.|####|####',
    'G': '.#####.|#######|##...##|##.....|##.....|##.####|##.####|##...##|#######|.#####.',
    'H': '##...##|##...##|##...##|##...##|#######|#######|##...##|##...##|##...##|##...##',
    'T': '########|########|...##...|...##...|...##...|...##...|...##...|...##...|...##...|...##...',
}
SMALL = {
    'A': '###|#.#|###|#.#|#.#', 'C': '###|#..|#..|#..|###', 'D': '##.|#.#|#.#|#.#|##.', 'E': '###|#..|##.|#..|###', 'F': '###|#..|##.|#..|#..',
    'G': '###|#..|#.#|#.#|###', 'H': '#.#|#.#|###|#.#|#.#', 'I': '#|#|#|#|#', 'K': '#.#|#.#|##.|#.#|#.#', 'L': '#..|#..|#..|#..|###',
    'N': '#..#|##.#|#.##|#..#|#..#', 'O': '###|#.#|#.#|#.#|###', 'P': '###|#.#|###|#..|#..', 'R': '##.|#.#|##.|#.#|#.#', 'S': '###|#..|###|..#|###',
    'T': '###|.#.|.#.|.#.|.#.', 'W': '#...#|#...#|#.#.#|##.##|#...#', 'Y': '#.#|#.#|.#.|.#.|.#.', ',': '..|..|..|.#|#.', ' ': '..|..|..|..|..', 'V': '#.#|#.#|#.#|#.#|.#.',
    'M': '#...#|##.##|#.#.#|#...#|#...#', 'B': '##.|#.#|##.|#.#|##.', 'U': '#.#|#.#|#.#|#.#|###', '.': '.|.|.|.|#',
}
LEAFY = ramp('fffbe0', 'f6f4a6', 'd8e86a', 'a9d04e', '74ad42', '458a41', '2c6a42')


def written(text, font, gap):
    """The cells of a line of text and its width."""
    cells, x = [], 0
    for letter in text:
        rows = font[letter].split('|')
        cells += [(x + c, r) for r, row in enumerate(rows) for c, mark in enumerate(row) if mark == '#']
        x += len(rows[0]) + gap
    return cells, x - gap


def title(art, text, x, y, time, size=2):
    """Letters like young leaves: bright on top, deep green below, with an edge of light, and a glint once per loop."""
    cells, width = written(text, LETTERS, 1)
    face = np.zeros((art.h, art.w), dtype=bool)
    for cx, cy in cells:
        face[y + cy * size:y + (cy + 1) * size, x + cx * size:x + (cx + 1) * size] = True
    def moved(mask, dx, dy):
        return np.roll(mask, (dy, dx), (0, 1))
    line = face.copy()
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            line |= moved(face, dx, dy)
    shadow = line | moved(line, 1, 1) | moved(line, 1, 2) | moved(line, 2, 3)
    art.rgb[shadow] = (12, 24, 40)
    art.rgb[line] = (22, 50, 52)
    xx, yy, dither = grid(art.w, art.h)
    tall = 10 * size
    level = np.clip((yy - y) / (tall - 1), 0, 1) * 5.6
    color = LEAFY[np.clip(np.floor(level + dither * 0.6), 0, 6).astype(int)]
    art.rgb[face] = color[face]
    step = LEAFY[np.clip(np.floor(level - 1.4), 0, 6).astype(int)]
    edge = face & ~moved(face, 0, 1)
    art.rgb[edge] = step[edge]
    art.rgb[face & ~moved(face, 0, -1)] = mix(LEAFY[6], (22, 50, 52), 0.25)
    glint = xx + yy - y - x - time
    art.rgb[face & (((glint >= 0) & (glint < 6)) | ((glint >= 9) & (glint < 11)))] = (255, 255, 255)
    return width * size


def label(art, text, x, y, color, shadow):
    cells, width = written(text, SMALL, 1)
    for dx, dy in ((1, 1), (0, 1), (1, 0), (-1, 0), (0, -1), (-1, 1), (-1, -1), (1, -1), (0, 2), (1, 2)):
        for cx, cy in cells:
            art.dot(x + cx + dx, y + cy + dy, shadow)
    for cx, cy in cells:
        art.dot(x + cx, y + cy, color)
    return width


# --------------------------------------------------------------------------------------------------------------- magic

def hologram(art, tree, x, y, time, build=1.0, flicker=True, gaps=0.45, lines=False):
    """The tree as light: blue, lined, and see-through. build lets it rise from the ground."""
    x, y = int(round(x)), int(round(y))
    x0, y0, x1, y1 = max(x, 0), max(y, 0), min(x + tree.w, art.w), min(y + tree.h, art.h)
    part = (slice(y0 - y, y1 - y), slice(x0 - x, x1 - x))
    on, light = tree.on[part], tree.rgb[part] @ np.array([0.3, 0.55, 0.15]) / 255
    low, high = np.percentile(light[on], (4, 97)) if on.any() else (0, 1)
    light = np.clip((light - low) / (high - low), 0, 1)
    yy, xx = np.mgrid[y0:y1, x0:x1]
    dither = BAYER[yy % 4, xx % 4]
    whole = np.pad(tree.on, 1)
    inner = (whole[:-2, 1:-1] & whole[2:, 1:-1] & whole[1:-1, :-2] & whole[1:-1, 2:])[part]
    rim = on & ~inner
    level = 0.06 + light * 0.74 + rim * 0.34
    level -= ((yy - time // 3) % 4 == 0) * 0.16
    level += np.clip(1 - np.abs((yy - y + time // 3 * 8) % 128 - 20) / 5.0, 0, 1) * 0.35
    if flicker and time % 13 == 4:
        level -= 0.16
    clear = ~rim & ((dither < gaps) | (lines & ((yy - time // 3) % 4 == 0)))
    rows = (tree.h - (yy - y)) / tree.h
    on = on & (rows < build)
    level += np.clip(1 - (build - rows) * 12, 0, 1) * (build < 1) * 0.6
    color = shade(level, HOLO, dither, 0.3)
    see = on & ~clear
    art.rgb[y0:y1, x0:x1][see] = color[see]


def beam(art, x0, y0, x1, y1, time):
    """Sparks that run from the crystal to the foot of the hologram."""
    for i in range(9):
        t = (i / 9 + time * 0.045) % 1
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - 10 * math.sin(math.pi * t)
        art.dot(x, y, HOLO[5 if i % 3 else 4])
        if i % 3 == 0:
            art.dot(x - 1, y, HOLO[3])


def ring(art, x, y, r, time):
    """The mark on the ground where the tree will stand."""
    for i in range(int(r * 5)):
        angle = i / int(r * 5) * TAU
        if (i + time // 2) % 8 < 5:
            art.dot(x + r * math.cos(angle), y + r * 0.16 * math.sin(angle), HOLO[4 if math.sin(angle) > 0 else 3])


def flash(art, tree, x, y, color):
    shape = Art(tree.w, tree.h)
    shape.on, shape.rgb[:] = tree.on, color
    art.paste(shape, x, y)


def leaf(art, x, y, age, color, dark):
    """A falling leaf turns over as it goes."""
    spin = int(age) // 3 % 4
    art.dot(x, y, color)
    art.dot(x + (1, 1, 0, -1)[spin], y + (0, 1, 1, 1)[spin], dark if spin % 2 else color)
    if spin == 0:
        art.dot(x + 1, y - 1, color)


def spark(art, x, y, age, color):
    """A star that opens and closes over five frames."""
    if 0 <= age < 5:
        size = (0, 1, 2, 1, 0)[int(age)]
        for i in range(-size, size + 1):
            art.dot(x + i, y, color)
            art.dot(x, y + i, color)


def burst(art, x, y, rx, ry, age, colors, seed, count=70, floor=None):
    """Leaves and stars that fly off when a tree turns real."""
    rng = np.random.default_rng(seed)
    for i in range(count):
        angle, out, life, spin = rng.random() * TAU, rng.uniform(0.75, 1.05), rng.uniform(12, 30), rng.integers(12)
        speed, tone, late = rng.uniform(1.2, 4.2), rng.integers(3, 6), rng.integers(0, 7)
        slow = 5 * (1 - math.exp(-age / 5))
        px = x + math.cos(angle) * (rx * out + speed * slow) + 2 * math.sin(age / 4 + spin)
        py = y + math.sin(angle) * (ry * out + speed * slow) + 0.05 * age * age
        if i < count // 5:
            spark(art, x + math.cos(angle) * rx * out * 1.1, y + math.sin(angle) * ry * out * 1.1, age - late, HOLO[5])
        elif age <= life and (floor is None or py < floor):
            leaf(art, px, py, age + spin, colors[tone], colors[tone - 1])
            if age < life * 0.5:
                art.dot(px, py + 1, colors[tone - 1])
                art.dot(px - 1, py, colors[tone])


def drifting(art, x, y, rx, ry, now, colors, seed, count, first, last, floor):
    """Single leaves that let go of the crown now and then. floor tells how far down they may fall at a given x."""
    rng = np.random.default_rng(seed)
    for _ in range(count):
        born, px, py = rng.uniform(first, last), x + rng.uniform(-1, 1) * rx, y + rng.uniform(0.1, 1) * ry
        drift, spin, tone = rng.uniform(-0.5, 0.2), rng.integers(12), rng.integers(3, 6)
        age = now - born
        if age < 0:
            continue
        ground = floor(px + drift * age)
        py = py + 1.15 * age
        if py < ground:
            leaf(art, px + drift * age + 2.5 * math.sin(age / 5 + spin), py, age + spin, colors[tone], colors[tone - 1])
        elif py < ground + 30:
            art.dot(px + drift * (ground - py + 1.15 * age) / 1.15, ground, colors[tone])


def dissolve(art, tree, x, y, part, seed=1):
    """Takes a tree back: it breaks into blocks of light that rise and go out."""
    x, y = int(round(x)), int(round(y))
    rng = np.random.default_rng(seed)
    size = 2
    noise = np.kron(rng.random((tree.h // size + 1, tree.w // size + 1)), np.ones((size, size)))[:tree.h, :tree.w]
    yy, xx = np.mgrid[0:tree.h, 0:tree.w]
    when = (0.55 * noise + 0.45 * (1 - yy / tree.h)) * 0.72
    stay = Art(tree.w, tree.h)
    stay.on, stay.rgb = tree.on & (when > part), tree.rgb
    art.paste(stay, x, y)
    age = (part - when) / 0.28
    going = tree.on & (age >= 0) & (age < 1)
    gy, gx = np.nonzero(going)
    a = age[going]
    art.dots(x + gx, y + gy - np.round(a * a * 9).astype(int) // 2 * 2, HOLO[np.clip(5 - np.floor(a * 5), 1, 5).astype(int)])


# --------------------------------------------------------------------------------------------------------------- saving

def encode(out, images, clear, duration, disposal):
    """Pillow would redraw whole frames that have see-through parts, so the file is put together here."""
    for part in GifImagePlugin.getheader(images[0], info={'loop': 0, 'version': b'89a'})[0]:
        out.write(part)
    out.write(b'\x21\xff\x0bNETSCAPE2.0\x03\x01\x00\x00\x00')
    for i, image in enumerate(images):
        box = (0, 0, *image.size)
        if i and disposal == 1:
            box = Image.fromarray((np.asarray(image) != clear).astype(np.uint8)).getbbox() or (0, 0, 1, 1)
        for part in GifImagePlugin.getdata(image.crop(box), box[:2], duration=duration, transparency=clear, disposal=disposal, include_color_table=False):
            out.write(part)
    out.write(b';')


def save(frames, path, scale, duration=80, most=255):
    """One palette for all frames, and per frame only the pixels that changed: both keep the files small."""
    code = np.array([65536, 256, 1])
    arts = [f if isinstance(f, Art) else None for f in frames]
    keys = [f.rgb.astype(int) @ code for f in arts]
    seen, counts = np.unique(np.concatenate([k[f.on].ravel() for k, f in zip(keys, arts)]), return_counts=True)
    order = np.argsort(-counts)
    kept = np.sort(seen[order[:most]])
    colors = np.stack([kept >> 16, kept >> 8 & 255, kept & 255], axis=1)
    # Rare mixtures become the closest color that is in the palette.
    lookup = np.zeros(len(seen), dtype=np.uint8)
    for i, key in enumerate(seen):
        color = np.array([key >> 16, key >> 8 & 255, key & 255])
        lookup[i] = np.argmin((((colors - color) * (0.55, 0.77, 0.33)) ** 2).sum(1))
    clear, images, before = len(colors), [], None
    hollow = not all(f.on.all() for f in arts)
    for key, f in zip(keys, arts):
        index = np.where(f.on, lookup[np.clip(np.searchsorted(seen, key), 0, len(seen) - 1)], clear).astype(np.uint8)
        changed = index if before is None or hollow else np.where(index == before, clear, index).astype(np.uint8)
        before = index
        image = Image.fromarray(changed).resize((f.w * scale, f.h * scale), Image.NEAREST)
        image.putpalette(colors.astype(np.uint8).tobytes() + b'\0\0\0')
        images.append(image)
    with open(path, 'wb') as out:
        encode(out, images, clear, duration, 2 if hollow else 1)
    print(f'{path}: {len(frames)} frames, {len(seen)} -> {len(colors)} colors, {pathlib.Path(path).stat().st_size // 1024} KB')


# ---------------------------------------------------------------------------------------------------------- the pieces

def ease(value):
    value = max(0.0, min(1.0, value))
    return value * value * (3 - 2 * value)


def smooth(x, a, b):
    return ease((x - a) / (b - a))


RAISE, CLICK, UNDO = 4, 26, 55


def show(art, tree, x, y, now, turn, time, colors, length, floor, seed=0):
    """One tree from hologram to real and back. now counts frames in this act, and the act takes length frames."""
    foot = (x - tree.w / 2, y - tree.h)
    if now < RAISE or now >= length:
        return
    if now < CLICK:
        ring(art, x, y, 15, time)
        hologram(art, tree.draw(turn), *foot, time, build=(now - RAISE + 1) / 11)
        return
    age = now - CLICK
    gust = 1.3 * math.exp(-age / 7) * math.cos(age // 2 * 1.5)
    if now >= UNDO:
        dissolve(art, tree.draw(turn), *foot, (now - UNDO + 0.5) / (length - UNDO))
        return
    shape = tree.draw(turn, gust=gust)
    if age == 0:
        flash(art, shape, *foot, HOLO[5])
    else:
        art.paste(shape, *foot)
        if age == 1:
            xx, yy, dither = grid(art.w, art.h)
            light = Art(shape.w, shape.h)
            light.rgb[:], light.on = HOLO[5], shape.on & (np.tile(BAYER, (40, 40))[:shape.h, :shape.w] < 0.5)
            art.paste(light, *foot)
    burst(art, x, y - tree.h * 0.58, tree.w * 0.42, tree.h * 0.34, age, colors, seed, floor=y + 8)
    drifting(art, x, y - tree.h * 0.5, tree.w * 0.42, tree.h * 0.25, now, colors, seed + 1, 16 if colors is not WILLOW else 7, CLICK + 8, UNDO, floor)


def pose_at(now):
    if now < CLICK - 2:
        return smooth(now, 0, 5)
    return 2.0 if now < CLICK + 3 else 2 * (1 - smooth(now, CLICK + 2, CLICK + 9))


def banner(act=64):
    w, h, count, shore, tx = 320, 128, act * 2, 86, 252
    far = Art(w, h)
    peaks(far, ((126, 53, 0.9), (164, 51, 0.9), (76, 47, 0.7), (104, 56, 0.9), (206, 42, 0.8), (-6, 50, 0.8)), FAR, 78)
    def high(x):
        return 73 - 9 * math.sin(x / 70 + 3.6) - 3 * math.sin(x / 21)
    def low(x):
        return 81 - max(0, (x - 180) * 0.16) - max(0, (36 - x) * 0.25) - 1.5 * math.sin(x / 15)
    hill(far, high, HAZE)
    forest(far, high, HAZE, 3, 6, 14, 4)
    hill(far, low, MIST[:4])
    forest(far, low, MIST, 4, 8, 25, 6, where=lambda x: not 40 < x < 84)
    forest(far, low, MIST, 9, 9, 34, 8, where=lambda x: x > 196)
    back = backdrop(w, h, SKY, shore)

    def bank(x):
        return 107 + 1.6 * math.sin(x / 19) + 24 * ease((x - 168) / 38)
    def isle(x):
        return 107 - 2 * math.cos((x - tx) / 30) + 0.25 * max(0, abs(x - tx) - 50) ** 1.3
    def under(x):
        return max(113 + 1.5 * math.sin(x / 7) - 0.14 * max(0, abs(x - tx) - 36), isle(x) + 1)
    near = Art(w, h)
    turf(near, bank, 0, 206, 7, soil=0)
    land = Art(w, h)
    turf(land, isle, tx - 62, tx + 62, 3, under=under)
    xx, yy, _ = grid(w, h)
    front = (yy >= np.array([under(x) for x in range(w)])) & (xx > tx - 62)
    trees = ((grow('willow'), WILLOW), (grow('maple'), ORANGE))
    frames = []
    for frame in range(count):
        # The loop starts with a finished willow, because a still of this banner shows the first frame.
        time = (frame + 40) % count
        now, (tree, colors) = time % act, trees[time // act]
        slow = frame // 3 * 3
        art = Art(w, h)
        art.paste(back, 0, 0)
        cloud(art, 26, 68, ((-30, -2, 8), (-12, -7, 12), (6, -9, 14), (22, -3, 10), (-22, 0, 9), (-4, -1, 10), (14, 0, 9), (34, 0, 6)), slow, count, 1)
        cloud(art, 206, 38, ((-18, -1, 7), (-4, -8, 11), (10, -6, 11), (24, -1, 8), (-10, 0, 7), (4, 0, 8), (15, 0, 7)), slow, count, 2)
        cloud(art, 306, 30, ((-16, 0, 6), (-4, -5, 9), (10, -3, 9), (3, 0, 7)), slow, count, 3)
        art.paste(far, 0, 0)
        cabin(art, 52, 86, frame, count)
        lake = yy >= shore
        mirror(art, lake, shore, frame, count)
        for x in range(w):
            if math.sin(x / 5) + math.sin(x / 2.3 + 7) > -0.5:
                art.rgb[shore, x] = WATER[3 if math.sin(x / 9) > -0.3 else 4]
        glints(art, lake, shore, frame, count, 46)
        art.paste(land, 0, 0)
        plants(art, isle, tx - 54, tx + 54, 5, slow, count)
        show(art, tree, tx, 107, now, slow / count * 4, time, colors, act, isle, seed=time // act * 9)
        mirror(art, front, [under(x) for x in range(w)], frame, count, 2.1, (30, 84, 126), 0.5, 1)
        glints(art, front, 112, frame, count, 26, 8)
        pose = pose_at(now)
        art.paste(near, 0, 0)
        reeds(art, ((186, 118, 17), (191, 122, 20), (196, 126, 15)), frame, count)
        plants(art, bank, 0, 180, 7, slow, count)
        tip = arborwright(art, 146, round(bank(146)) + 1, pose, frame, count, 1 if CLICK - 1 <= now < CLICK + 4 else smooth(now, 0, 5) * (now < CLICK) * (0.6 + 0.4 * math.sin(time)))
        if RAISE - 1 <= now < CLICK:
            beam(art, *tip, tx - 4, 100, time)
        if CLICK <= now < CLICK + 3:
            halo(art, *tip, 16 + 4 * (now - CLICK), HOLO[5], 1.2)
        butterfly(art, 104, 92, frame, count, PETALS[2], 1)
        butterfly(art, 30, 96, frame, count, PETALS[3], 2)
        title(art, 'ARBORWRIGHT', 8, 9, frame * 5 - 60)
        label(art, 'HANDCRAFTED TREES, ONE CLICK AWAY', 24, 37, (255, 246, 214), (22, 42, 58))
        frames.append(art)
    return frames, 4


DUSK = ramp('2c3a78', '4a4c94', '7664aa', 'ad7fb2', 'e3a0a6', 'ffc79a', 'ffe8b4')
PEACH = ramp('8a6fae', 'b887b4', 'e0a3ac', 'f9c6a4', 'ffe3b6')
EVENING = ramp('3a3f78', '4d4f88', '665f98', '8a76a6')
NIGHTFALL = ramp('1c2f4c', '264560', '335c6e', '467a78', '6a9a80')
HARVEST = ramp('6f9fc8', '93b6cf', 'b9cbcb', 'dcd8bb', 'f6dfa6', 'ffe9b0')
RUSSET = ramp('8f6a63', 'ad7d66', 'c9956b', 'dfb078', 'eecb90')
MOSS = ramp('3f5f5c', '4f7663', '688c68', '8aa570', 'afbd7c')
SAPLING = """
....PP.......
..PPPpp.PP...
.PPppppPPpp..
.PpppqPpppp..
..qpPPppppq..
...pppqqpq...
....qkqk.....
......kk.....
......k......
.....kk......
......k......
"""


def backdrop(w, h, colors, horizon):
    xx, yy, dither = grid(w, h)
    art = Art(w, h, (0, 0, 0))
    art.rgb[:] = shade(yy / horizon * 1.05 + (1 - xx / w) * 0.15 - 0.1, colors, dither, 0.34)
    return art


def squeeze(art, part):
    """Turns a picture around its upright axis. part runs from 1 over 0 (seen from the side) to -1 (from behind)."""
    part = part if abs(part) > 0.12 else math.copysign(0.12, part or 1)
    source = np.round(art.w / 2 + (np.arange(art.w) + 0.5 - art.w / 2) / part - 0.5).astype(int)
    ok = (source >= 0) & (source < art.w)
    out = Art(art.w, art.h)
    out.rgb[:, ok], out.on[:, ok] = art.rgb[:, source[ok]], art.on[:, source[ok]]
    return out


def verdant_bone_meal(count=100):
    """A pinch of green dust on a sapling, and a moment later there is a cherry tree."""
    w, h, ground, tx = 176, 96, 84, 112
    toss, whoosh, gone = 12, 34, 88
    def line(x):
        return ground + 1.2 * math.sin(x / 17)
    def rise(x):
        return 62 - 7 * math.sin(x / 40 + 2.2)
    def near(x):
        return 74 - 5 * math.sin(x / 33 + 5)
    still = backdrop(w, h, SKY, 74)
    hills = Art(w, h)
    peaks(hills, ((30, 42, 0.8), (74, 50, 0.9), (150, 40, 0.75)), FAR, 72)
    hill(hills, rise, HAZE)
    forest(hills, rise, HAZE, 5, 7, 15, 4)
    hill(hills, near, MIST[1:])
    forest(hills, near, MIST, 8, 10, 24, 6, where=lambda x: x < 34 or x > 160)
    land = Art(w, h)
    turf(land, line, 0, w, 4, soil=0)
    sizes = (0.14, 0.26, 0.44, 0.64, 0.8, 0.9, 0.87, 0.83)
    steps = [grow('cherry', size) for size in sizes] + [grow('cherry', 0.85)]
    pinks = {'P': CHERRY[5], 'p': CHERRY[3], 'q': CHERRY[2], 'k': DARKBARK[2]}

    def scene(now, frame):
        art = Art(w, h)
        art.paste(still, 0, 0)
        cloud(art, 34, 34, ((-20, 0, 7), (-8, -6, 11), (8, -7, 12), (22, -1, 8), (-12, 0, 7), (2, 0, 8), (13, 0, 7)), frame // 2 * 2, count, 4)
        cloud(art, 166, 26, ((-16, 0, 6), (-4, -5, 9), (10, -3, 9), (3, 0, 7)), frame // 2 * 2, count, 5)
        art.paste(hills, 0, 0)
        age = now - whoosh
        if -2 <= age < 9:
            # A column of light shoots up first.
            xx, yy, dither = grid(w, h)
            wide = (5, 9, 16, 22, 26, 24, 20, 15, 10, 6, 3)[int(age) + 2]
            glow = (np.abs(xx - tx) < wide) & (yy < ground) & (dither < 1.1 - np.abs(xx - tx) / wide * 0.8 - max(age, 0) * 0.07)
            art.rgb[glow] = CRYSTAL[3]
            art.rgb[glow & (np.abs(xx - tx) > wide * 0.55)] = CRYSTAL[2]
        art.paste(land, 0, 0)
        if age < 0:
            shake = (now > toss + 11) * round(math.sin(now * 2.4))
            stamp(art, SAPLING, tx - 6 + shake, ground - 10, pinks)
        else:
            tree = steps[min(int(age), len(steps) - 1)]
            shape = tree.draw(frame // 2 * 2 / count * 3, gust=math.exp(-age / 9) * math.cos(age * 0.9) if age > 4 else 0)
            x, y = tx - shape.w / 2, ground + 2 - shape.h
            if age < 3:
                flash(art, shape, x, y, HOLO[5] if age < 2 else CHERRY[6])
            else:
                art.paste(shape, x, y)
            if age >= 3:
                burst(art, tx, ground - 46, 46, 24, age - 3, CHERRY, 3, 64, ground + 6)
            drifting(art, tx, ground - 44, 46, 16, now, CHERRY, 5, 26, whoosh + 10, gone + 10, lambda x: ground + 3)
        plants(art, line, 0, w, 6, frame // 2 * 2, count)
        hand = arborwright(art, 40, round(line(40)) + 1, smooth(now, toss - 5, toss) * (1 - smooth(now, whoosh - 4, whoosh + 2)), frame, count, tool='pouch')
        for i in range(70):
            # The dust flies in a bow and sparkles where it lands.
            part = (now - toss - i * 0.16) / 9
            if 0 <= part < 1:
                x = hand[0] + (tx - hand[0] + (i * 7 % 17 - 8)) * part
                y = hand[1] + (ground - 6 - hand[1]) * part - (20 + i * 5 % 11) * math.sin(math.pi * part)
                art.dot(x, y, CRYSTAL[3 if i % 4 == 0 else 2])
                art.dot(x - 1, y, CRYSTAL[2 if i % 4 == 0 else 1])
                art.dot(x - 1, y + 1, CRYSTAL[1 if i % 4 == 0 else 0])
            if i < 16:
                spark(art, tx - 10 + i * 7 % 21, ground - 1 - i * 5 % 16, now - toss - 8 - i * 0.8, CRYSTAL[2 + i % 2])
        return art

    frames = []
    for frame in range(count):
        now = (frame + 56) % count
        art = scene(now, frame)
        if now >= gone:
            # A gust full of petals carries the tree away, and behind it everything is as it was.
            rng = np.random.default_rng(8)
            part = (now - gone + 1) / (count - gone + 1)
            before = scene(now - count, frame)
            edge = -24 + part * (w + 48)
            rows = edge - np.abs(np.arange(h) - 40) * 0.25 + 4 * np.sin(np.arange(h) * 0.5)
            art.rgb = np.where((np.arange(w)[None, :] < rows[:, None])[..., None], before.rgb, art.rgb)
            for _ in range(430):
                y, off, tone = rng.integers(0, h), rng.normal() * 11, rng.integers(2, 6)
                x = rows[y] + off
                for dx, dy in MARKS[rng.integers(len(MARKS))]:
                    art.dot(x + dx, y + dy, CHERRY[tone])
        frames.append(art)
    return frames, 3


def staff_scene(count=116):
    """The hologram goes where you point, turns when you ask it to, and a click makes it a tree."""
    w, h, ground = 176, 96, 84
    turn, click, undo = 32, 54, 104
    def line(x):
        return ground + 1.5 * math.sin(x / 21 + 1)
    def rise(x):
        return 60 - 6 * math.sin(x / 36 + 0.5)
    def near(x):
        return 74 - 6 * math.sin(x / 41 + 3.6)
    still = backdrop(w, h, DUSK, 72)
    for x, y in ((18, 9), (47, 17), (70, 6), (96, 13), (121, 5), (149, 15), (168, 8), (33, 27), (84, 24)):
        still.dot(x, y, DUSK[6])
    hills = Art(w, h)
    hill(hills, rise, EVENING)
    forest(hills, rise, EVENING, 15, 7, 16, 4)
    hill(hills, near, NIGHTFALL[:4])
    forest(hills, near, NIGHTFALL, 18, 9, 27, 7)
    land = Art(w, h)
    turf(land, line, 0, w, 14, soil=0)
    tree = grow('oak', 0.86)
    frames = []
    for frame in range(count):
        now = (frame + 66) % count
        slow = frame // 2 * 2
        art = Art(w, h)
        art.paste(still, 0, 0)
        cloud(art, 128, 40, ((-20, 0, 6), (-8, -4, 9), (7, -5, 10), (21, -1, 7), (0, 0, 7)), slow, count, 6, PEACH)
        art.paste(hills, 0, 0)
        art.paste(land, 0, 0)
        # Where the player looks: a wide sweep to the right, back a bit, then still.
        x = 88 + 44 * smooth(now, 8, 18) - 20 * smooth(now, 23, 30)
        foot = (round(x) - tree.w / 2, ground + 2 - tree.h)
        facing = math.cos(math.pi * (smooth(now, turn, turn + 6) + smooth(now, turn + 10, turn + 16)))
        shape = tree.draw(slow / count * 3, gust=1.2 * math.exp(-(now - click) / 7) * math.cos((now - click) * 0.8) if now > click else 0)
        if 2 <= now < click:
            ring(art, round(x), ground + 1, 13, now)
            hologram(art, squeeze(shape, facing), *foot, frame, build=(now - 1) / 7)
        elif now == click:
            flash(art, shape, *foot, HOLO[5])
        elif click < now < undo:
            art.paste(shape, *foot)
            burst(art, x, ground - 40, 42, 22, now - click - 1, OAK, 12, 60, ground + 6)
            drifting(art, x, ground - 42, 40, 14, now, OAK, 6, 8, click + 8, undo, lambda x: ground + 3)
        elif now >= undo:
            dissolve(art, shape, *foot, (now - undo + 0.5) / (count - undo))
        plants(art, line, 0, w, 16, slow, count)
        pose = smooth(now, -2, 4) if now < click - 2 else 2.0 if now < click + 3 else 2 * (1 - smooth(now, click + 2, click + 9))
        tip = arborwright(art, 28, round(line(28)) + 1, pose, frame, count, 1 if click - 1 <= now < click + 4 else 0.5 * (now < click))
        if 1 <= now < click:
            beam(art, *tip, x - 3, ground - 2, now)
        if click <= now < click + 3:
            halo(art, *tip, 14 + 4 * (now - click), HOLO[5], 1.2)
        for i, (fx, fy) in enumerate(((60, 74), (150, 70), (112, 79), (12, 66), (166, 78))):
            # Fireflies
            if math.sin(TAU * (frame / count * 4 + i * 0.37)) > 0:
                px = fx + 6 * math.sin(TAU * (frame / count + i * 0.2))
                art.dot(px, fy + 3 * math.sin(TAU * (frame / count * 2 + i * 0.3)), DUSK[6])
        frames.append(art)
    return frames, 3


def autumn(count=80):
    """Three maples, three colors, and the leaves they have dropped."""
    w, h, ground = 176, 96, 82
    def line(x):
        return ground + 1.3 * math.sin(x / 23 + 2)
    def rise(x):
        return 60 - 6 * math.sin(x / 36 + 4)
    def near(x):
        return 73 - 4 * math.sin(x / 30 + 1)
    still = backdrop(w, h, HARVEST, 70)
    hills = Art(w, h)
    peaks(hills, ((18, 40, 0.8), (104, 44, 0.9), (168, 36, 0.8)), ramp('93a9b8', 'a8b9bf', 'bfcac5', 'e9e6d2', 'fbf3dc'), 72)
    hill(hills, rise, RUSSET[2:])
    rng = np.random.default_rng(2)
    for x in range(-4, w + 6, 8):
        hills.paste(clump(rng.uniform(5, 8), rng.uniform(4, 6), RUSSET, x + 9, 0.06), x - 10, rise(x) - 11)
    hill(hills, near, MOSS[1:])
    forest(hills, near, MOSS, 4, 13, 22, 6)
    land = Art(w, h)
    turf(land, line, 0, w, 24, soil=0)
    spots = ((34, ground + 1, 0.68, RED, 0), (143, ground + 1, 0.7, GOLDEN, 7), (89, ground + 5, 0.86, ORANGE, 0))
    trees = [(x, y, grow('maple', size, colors, seed), colors) for x, y, size, colors, seed in spots]
    for _ in range(420):
        # Litter lies thickest under the tree it came from.
        x, y, size, colors, _ = spots[rng.integers(3)]
        px, py = x + rng.normal() * 24 * size, ground + 2 + rng.random() ** 1.3 * 13
        tone = rng.integers(2, 6)
        for dx, dy in MARKS[rng.integers(3, 5)][:rng.integers(2, 4)]:
            land.dot(px + dx, max(py + dy, line(px) + 1), colors[tone])
    falls = [(rng.integers(3), rng.random(), rng.uniform(-1, 1), rng.uniform(0, 1), rng.integers(12), rng.integers(3, 6)) for _ in range(84)]
    frames = []
    for frame in range(count):
        slow = frame // 2 * 2
        art = Art(w, h)
        art.paste(still, 0, 0)
        cloud(art, 66, 26, ((-22, 0, 6), (-9, -4, 9), (7, -5, 10), (22, -1, 7), (0, 0, 7)), slow, count, 7)
        art.paste(hills, 0, 0)
        art.paste(land, 0, 0)
        for i, (x, y, tree, _) in enumerate(trees):
            art.paste(tree.draw(slow / count * 2 + i * 0.3), x - tree.w / 2, y - tree.h)
        arborwright(art, 116, ground + 6, 0, frame, count)
        for which, start, across, down, spin, tone in falls:
            x, y, tree, colors = trees[which]
            age = (frame + start * count) % count
            px, py = x + across * tree.w * 0.42 - age * 0.12, y - tree.h * 0.55 + down * tree.h * 0.2 + age * 0.95
            rest = ground + 3 + spin % 8
            if py < rest:
                leaf(art, px + 3 * math.sin(age / 6 + spin), py, age + spin, colors[tone], colors[tone - 1])
            elif age < count - 6:
                art.dot(px + (py - rest) * 0.12, rest, colors[tone])
                art.dot(px + (py - rest) * 0.12 + 1, rest, colors[tone - 1])
        frames.append(art)
    return frames, 3


def logo(size=64, count=48):
    """One willow: real on one side of the line of light, hologram on the other."""
    night = ramp('0d1b33', '122a47', '18405c', '20606f', '33867c', '63b389')
    frame_colors = ramp('1c1420', '4a2f33', '7a5240', 'b07f52')
    xx, yy, dither = grid(size, size)
    d = np.hypot(xx - 31.5, (yy - 30) * 1.05)
    still = Art(size, size, (0, 0, 0))
    still.rgb[:] = shade(0.95 - d / 42, night, dither)
    tree = grow('willow', 0.45)
    frames = []
    for time in range(count):
        art = Art(size, size)
        art.paste(still, 0, 0)
        for i in range(12):
            sx, sy, phase = 6 + i * 23 % 53, 5 + i * 17 % 30, i * 0.29
            if math.sin(TAU * (time / count * 2 + phase)) > 0.2:
                art.dot(sx, sy, night[5])
        for x in range(size):
            top = 54 - round(2.4 * math.cos((x - 31.5) / 17))
            for y in range(top, size):
                art.dot(x, y, GRASS[5 if y == top else 4 if y == top + 1 else 3 if y < top + 4 + x * 3 % 2 else 2])
        shape = tree.draw(time // 2 * 2 / count)
        left, top = 32 - shape.w // 2, 54 - shape.h
        middle = 32 + 9 * math.sin(TAU * time / count)
        seam = middle - (yy - 32) * 0.22
        real, light = Art(size, size), Art(size, size)
        real.rgb[:], real.on[:] = art.rgb, True
        light.rgb[:], light.on[:] = art.rgb, True
        real.paste(shape, left, top)
        hologram(light, shape, left, top, time, flicker=False, gaps=-1, lines=True)
        art.rgb = np.where((xx < seam)[..., None], real.rgb, light.rgb)
        beside = np.abs(xx - np.round(seam))
        art.rgb[(beside == 0) & (yy < 56)] = HOLO[5]
        art.rgb[(beside == 1) & (yy < 56) & (dither < 0.5)] = HOLO[4]
        for i in range(8):
            age = (time / count * 3 + i / 8) % 1
            py = 54 - age * 48
            art.dot(middle - (py - 32) * 0.22 + 3 + 5 * age * (i % 3), py, HOLO[4 if age < 0.6 else 3])
        for i in range(size):
            for a, tone in ((0, 0), (1, 3), (2, 2), (3, 0)):
                for px, py, c in ((i, a, tone), (a, i, tone), (i, size - 1 - a, 1 if tone == 3 else tone - (tone == 2)), (size - 1 - a, i, 1 if tone == 3 else tone - (tone == 2))):
                    if a <= i < size - a:
                        art.dot(px, py, frame_colors[c])
        for cx in (0, size - 1):
            for cy in (0, size - 1):
                art.on[cy, cx] = False
        frames.append(art)
    return frames, 8


def divider(count=48):
    """A vine through all seasons. It sways, its ends meet, and it can stand on any page color."""
    w, h = 320, 8
    rng = np.random.default_rng(6)
    seasons = (WILLOW, OAK, GOLDEN, ORANGE, RED, CHERRY, OAK, WILLOW)
    shapes = ('..ll|.lmd|md..', '.ll.|lmmd|.md.', 'll..|lmm.|.dmd', '.l..|lmd.|.d..')
    spots, x = [], 1
    while x < w - 5:
        place = min(x / w * (len(seasons) - 1) + rng.random() * 0.8, len(seasons) - 1)
        spots.append((x, len(spots) % 2, seasons[int(place)], shapes[rng.integers(4)].split('|')))
        x += int(rng.integers(4, 7))
    def stem(px):
        return 3 + (math.sin(TAU * px / 64) > 0)
    frames = []
    for time in range(count):
        art = Art(w, h)
        for px in range(w):
            art.dot(px, stem(px), BARK[4] if px % 9 else BARK[3])
            art.dot(px, stem(px) + 1, BARK[2])
        for px, below, colors, rows in spots:
            sway = round(0.9 * math.sin(TAU * (2 * time / count - px / 80)))
            tones = {'l': colors[5 if not below else 4], 'm': colors[4 if not below else 3], 'd': colors[2]}
            for r, row in enumerate(rows):
                for c, key in enumerate(row):
                    if key != '.':
                        art.dot(px + c + (sway if r == 0 else 0), stem(px) + (4 - r if below else r - 3), tones[key])
        frames.append(art)
    return frames, 3


# ------------------------------------------------------------------------------------------------------- game textures

ITEMS = {
    'item/verdant_bone_meal': ("""
................
..........s.....
.........sws....
....s.....s.....
................
.......oo.......
......owlo......
.....olwlmo.....
....olwllmdo....
...omllwlmmdo...
..olwlmlllwldo..
.omlllmlwllmmdo.
.odmlmllmlmmddo.
.oddmmdmmdmdddo.
..ooddddddddoo..
....oooooooo....
""", {'o': '17402f', 'd': '2f8a4a', 'm': '5cc75e', 'l': 'a2ec84', 'w': 'efffdc', 's': 'c9ffb0'}),
    'item/staff': ("""
............eeee
.......oo..eggve
......oBo.egsvde
......oBo.egvdde
......oBAoevdde.
.......oBAeeee..
........oBAo....
.......nNbAAo...
......nMNkoAAAo.
.....oNnko.ooo..
....oBAko.......
...oBAko........
..nMNko.........
.nNnko..........
oBAko...........
oboo............
""", {'o': '20151d', 'k': '33222c', 'b': '4a3038', 'B': 'a07a50', 'A': '6e4a3c', 'n': '37323a', 'N': '625a66', 'M': 'a39aa6',
      'e': '12503a', 'd': '2fae57', 'g': '6fe06a', 'v': 'c6ff9e', 's': 'ffffff'}),
    'block/willow_sapling': ("""
................
......lll.......
....lLLLLLl.....
...lLmLLmLLl....
..lLmLdLLmLLm...
..LLdLmkdLmLd...
..Lm.Ldk.LdmL...
.lL..mLk.mL.Ll..
.Lm.l.mk.L..mL..
.m.lL.dk.mLl.d..
.L.Lm..k..Lm.L..
.d.m...kb.m..m..
...L...kb.d.L...
...d...kb...d...
......kkb.......
......kkbb......
""", {'l': 'bddb52', 'L': '86c040', 'm': '549a3c', 'd': '30703a', 'k': '9f764f', 'b': '523530'}),
    'block/maple_sapling': ("""
......r.........
....r.Rr.r......
....RrRRRr......
.....RRDR...o...
.o.rRRkRRr.oOo..
oOo..rkD..oOOOo.
.OOo..k..bQOOq..
oOOOo.k.kb.q....
.qOQkbkkb.......
..q..kkb........
......kb........
......kb........
......kb........
......kb........
......kb........
.....kkbb.......
""", {'r': 'ef6b3b', 'R': 'd03f31', 'D': '9c262f', 'o': 'ffcb58', 'O': 'f9a035', 'Q': 'e37424', 'q': 'b84a20', 'k': '9f764f', 'b': '523530'}),
}


# Leaves big enough to have a shape: a is the sunny side, b the other one.
LOBED = ('..a..|a.a.b|aaabb|.abb.|..b..', '.a.a.|.aaa.|aaabb|..bb.|.b...', 'a..a.|aaaa.|.aabb|.abb.|...b.', '.a..|aaab|.abb|..b.')
NARROW = ('a.|aa|ab|ab|.b', '.a|aa|ab|ab|b.', 'a.|ab|ab|.b', '.a|ab|ab|b.')


def leaf_tile(colors, shapes, seed, layers):
    """A block of leaves that repeats in every direction. Whole leaves lie on darker ones, and the gaps stay open.

    layers says how many leaves there are of each tone, from the bottom up.
    """
    rng = np.random.default_rng(seed)
    level = np.full((16, 16), -1)
    for tone, count in layers:
        for _ in range(count):
            x, y = rng.integers(0, 16, 2)
            for dy, row in enumerate(shapes[rng.integers(len(shapes))].split('|')):
                for dx, key in enumerate(row):
                    if key != '.':
                        level[(y + dy) % 16, (x + dx) % 16] = tone + (key == 'a')
    art = Art(16, 16)
    art.on = level >= 0
    art.rgb[art.on] = colors[level[art.on]]
    return art


def strand_tile(tip):
    """Thin shoots that hang through the block. Everything repeats every 16 rows, so blocks join up without a seam."""
    art = Art(16, 16)
    for x, phase, tone, end in ((1, 0, 3, 12), (5, 3, 4, 15), (9, 6, 2, 10), (13, 1, 3, 14)):
        for y in range(end if tip else 16):
            beat = (y + phase) % 8
            last = tip and y >= end - 2
            art.dot(x, y, WILLOW[tone + 1 if last else tone - (beat in (3, 7))])
            # Small leaves, on one side and then on the other.
            if not last and beat in (0, 1, 4, 5):
                art.dot(x + (1 if beat < 2 else -1), y, WILLOW[tone + (beat in (0, 4))])
    return art


def textures(folder):
    """What the game itself shows, 16 by 16 pixels each."""
    made = {}
    for name, (rows, colors) in ITEMS.items():
        made[name] = Art(16, 16)
        stamp(made[name], rows, 0, 0, {key: ramp(value)[0] for key, value in colors.items()})
    # These seeds spread the leaves and the gaps so evenly that no pattern shows on a big wall.
    made['block/willow_leaves'] = leaf_tile(WILLOW, NARROW, 13042, ((1, 12), (2, 12), (3, 8), (4, 2)))
    for color, colors in (('red', RED), ('orange', ORANGE), ('golden', GOLDEN)):
        made[f'block/{color}_maple_leaves'] = leaf_tile(colors, LOBED, 15011, ((1, 7), (2, 6), (3, 5)))
    made['block/willow_strands'], made['block/willow_strands_tip'] = strand_tile(False), strand_tile(True)
    for name, art in made.items():
        path = folder / 'textures' / f'{name}.png'
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(np.dstack([art.rgb * art.on[..., None], art.on.astype(np.uint8) * 255])).save(path, optimize=True)
        print(f'{path}: {art.on.mean():.0%} covered')


ART = {'banner': banner, 'logo': logo, 'divider': divider, 'verdant-bone-meal': verdant_bone_meal, 'staff': staff_scene, 'autumn': autumn}

if __name__ == '__main__':
    folder = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else pathlib.Path(__file__).parent)
    folder.mkdir(parents=True, exist_ok=True)
    for name in sys.argv[2:] or [*ART, 'textures']:
        if name == 'textures':
            textures(folder)
            continue
        frames, scale = ART[name]()
        save(frames, folder / f'{name}.gif', scale)
        if name == 'logo':
            still = frames[3]
            still = Image.fromarray(np.dstack([still.rgb, still.on.astype(np.uint8) * 255]))
            still.resize((512, 512), Image.NEAREST).save(folder / 'logo.png', optimize=True)
