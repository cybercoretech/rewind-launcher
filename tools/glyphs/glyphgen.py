#!/usr/bin/env python3
"""Rewind glyph generator: one shape list per glyph -> the theme vector, the Retro 80s grid and the Retro 90s grid.

Every drawing is original, built from a few primitives (rounded rectangles, circles, polygons, thick lines) on Rewind's
24 x 24 glyph grid. A glyph is a list of parts painted in order; each part is solid shapes minus its holes, and a part
cuts a thin gap (``gap`` units) out of the parts painted before it, so overlapping shapes stay readable in one colour.

    python3 tools/glyphs/glyphgen.py NAME...        write the named glyphs (all defined glyphs when none are named)
    python3 tools/glyphs/glyphgen.py --sheet OUT.png NAME...   draw a review sheet instead

The vector uses nested <group> clip-paths for holes and gaps (a big rectangle wound one way, the cut wound the other),
so it renders the same on every Android version Rewind supports. The retro grids are the same shapes sampled into
16 x 16 and 32 x 32 cells in each era's palette; the 90s grid gets a one-cell black outline like icons of the time.
"""
import math
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DRAWABLE = os.path.join(ROOT, "feature/theme/src/main/res/drawable")
RETRO = os.path.join(ROOT, "feature/theme/src/main/assets/retro")

# ---------------------------------------------------------------- primitives


def _f(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


class R:
    """A rectangle with corner radius r."""

    def __init__(self, x0, y0, x1, y1, r=0.0):
        self.x0, self.y0, self.x1, self.y1 = min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1)
        self.r = max(0.0, min(r, (self.x1 - self.x0) / 2, (self.y1 - self.y0) / 2))

    def bbox(self):
        return self.x0, self.y0, self.x1, self.y1

    def grow(self, g):
        return R(self.x0 - g, self.y0 - g, self.x1 + g, self.y1 + g, self.r + g if self.r > 0 else 0)

    def contains(self, x, y):
        if not (self.x0 <= x <= self.x1 and self.y0 <= y <= self.y1):
            return False
        r = self.r
        if r <= 0:
            return True
        cx = min(max(x, self.x0 + r), self.x1 - r)
        cy = min(max(y, self.y0 + r), self.y1 - r)
        return (x - cx) ** 2 + (y - cy) ** 2 <= r * r

    def path(self, rev=False):
        x0, y0, x1, y1, r = self.x0, self.y0, self.x1, self.y1, self.r
        if r <= 0:
            pts = [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
            if rev:
                pts.reverse()
            return "M" + "L".join("%s %s" % (_f(a), _f(b)) for a, b in pts) + "Z"
        if not rev:
            return ("M%s %sH%sA%s %s 0 0 1 %s %sV%sA%s %s 0 0 1 %s %sH%sA%s %s 0 0 1 %s %sV%sA%s %s 0 0 1 %s %sZ" % (
                _f(x0 + r), _f(y0), _f(x1 - r), _f(r), _f(r), _f(x1), _f(y0 + r), _f(y1 - r), _f(r), _f(r), _f(x1 - r), _f(y1),
                _f(x0 + r), _f(r), _f(r), _f(x0), _f(y1 - r), _f(y0 + r), _f(r), _f(r), _f(x0 + r), _f(y0)))
        return ("M%s %sA%s %s 0 0 0 %s %sV%sA%s %s 0 0 0 %s %sH%sA%s %s 0 0 0 %s %sV%sA%s %s 0 0 0 %s %sZ" % (
            _f(x0 + r), _f(y0), _f(r), _f(r), _f(x0), _f(y0 + r), _f(y1 - r), _f(r), _f(r), _f(x0 + r), _f(y1),
            _f(x1 - r), _f(r), _f(r), _f(x1), _f(y1 - r), _f(y0 + r), _f(r), _f(r), _f(x1 - r), _f(y0)))


class C:
    """A circle."""

    def __init__(self, cx, cy, r):
        self.cx, self.cy, self.r = cx, cy, r

    def bbox(self):
        return self.cx - self.r, self.cy - self.r, self.cx + self.r, self.cy + self.r

    def grow(self, g):
        return C(self.cx, self.cy, self.r + g)

    def contains(self, x, y):
        return (x - self.cx) ** 2 + (y - self.cy) ** 2 <= self.r * self.r

    def path(self, rev=False):
        s = 0 if rev else 1
        cx, cy, r = self.cx, self.cy, self.r
        return "M%s %sA%s %s 0 1 %d %s %sA%s %s 0 1 %d %s %sZ" % (
            _f(cx - r), _f(cy), _f(r), _f(r), s, _f(cx + r), _f(cy), _f(r), _f(r), s, _f(cx - r), _f(cy))


class P:
    """A polygon (clockwise or not; paths are emitted in the winding asked for)."""

    def __init__(self, *pts):
        self.pts = [tuple(map(float, p)) for p in pts]

    def _area(self):
        a = 0.0
        for (x0, y0), (x1, y1) in zip(self.pts, self.pts[1:] + self.pts[:1]):
            a += x0 * y1 - x1 * y0
        return a / 2  # > 0 means clockwise on screen (y down)

    def bbox(self):
        xs = [p[0] for p in self.pts]
        ys = [p[1] for p in self.pts]
        return min(xs), min(ys), max(xs), max(ys)

    def grow(self, g):
        pts = self.pts if self._area() > 0 else self.pts[::-1]
        n = len(pts)
        out = []
        for i in range(n):
            px, py = pts[i - 1]
            cx, cy = pts[i]
            nx_, ny_ = pts[(i + 1) % n]
            # outward normals of the two edges meeting at this vertex (clockwise on screen: normal = (dy, -dx))
            def norm(ax, ay, bx, by):
                dx, dy = bx - ax, by - ay
                ln = math.hypot(dx, dy) or 1
                return dy / ln, -dx / ln
            n1 = norm(px, py, cx, cy)
            n2 = norm(cx, cy, nx_, ny_)
            bx, by = n1[0] + n2[0], n1[1] + n2[1]
            bl = math.hypot(bx, by) or 1
            bx, by = bx / bl, by / bl
            cos = max(0.35, bx * n1[0] + by * n1[1])
            out.append((cx + bx * g / cos, cy + by * g / cos))
        return P(*out)

    def contains(self, x, y):
        inside = False
        pts = self.pts
        j = len(pts) - 1
        for i in range(len(pts)):
            xi, yi = pts[i]
            xj, yj = pts[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / ((yj - yi) or 1e-9) + xi:
                inside = not inside
            j = i
        return inside

    def path(self, rev=False):
        cw = self._area() > 0
        pts = self.pts if cw != rev else self.pts[::-1]
        return "M" + "L".join("%s %s" % (_f(a), _f(b)) for a, b in pts) + "Z"


def L(x0, y0, x1, y1, w, caps=True):
    """A thick line from (x0, y0) to (x1, y1), with round caps unless caps is False: a list of primitives."""
    dx, dy = x1 - x0, y1 - y0
    ln = math.hypot(dx, dy) or 1
    nx, ny = -dy / ln * w / 2, dx / ln * w / 2
    body = P((x0 + nx, y0 + ny), (x1 + nx, y1 + ny), (x1 - nx, y1 - ny), (x0 - nx, y0 - ny))
    return [body, C(x0, y0, w / 2), C(x1, y1, w / 2)] if caps else [body]


def ring(cx, cy, r_out, r_in):
    """Solid circle and its hole, for Part(solids=..., holes=...)."""
    return C(cx, cy, r_out), C(cx, cy, r_in)


def _flat(items):
    out = []
    for it in items:
        if isinstance(it, (list, tuple)):
            out.extend(_flat(it))
        else:
            out.append(it)
    return out


class Part:
    """Solid shapes minus holes, in one colour. gap: how far this part cuts parts painted before it (vector only).
    vec=False makes a retro-only fill (glass, screens) that the white vector leaves out."""

    def __init__(self, color, *solids, holes=(), gap=1.0, vec=True, retro=True):
        self.color = color
        self.solids = _flat(solids)
        self.holes = _flat(holes)
        self.gap = gap
        self.vec = vec
        self.retro = retro

    def bbox(self):
        bs = [s.bbox() for s in self.solids]
        return min(b[0] for b in bs), min(b[1] for b in bs), max(b[2] for b in bs), max(b[3] for b in bs)

    def covers(self, x, y):
        return any(s.contains(x, y) for s in self.solids) and not any(h.contains(x, y) for h in self.holes)


def _overlap(a, b):
    return a[0] < b[2] and b[0] < a[2] and a[1] < b[3] and b[1] < a[3]


# ---------------------------------------------------------------- vector

BIG = "M-2 -2L26 -2L26 26L-2 26Z"
HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- Original glyph drawn for Rewind (GPL-3.0-or-later). 24 x 24 viewport, flat white fill, 2 units clear of every edge.
     Generated by tools/glyphs/glyphgen.py from its shape list; edit the list, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
"""


def vector_xml(parts):
    vparts = [p for p in parts if p.vec]
    body = []
    for i, p in enumerate(vparts):
        cuts = list(p.holes)
        for later in vparts[i + 1:]:
            if later.gap > 0:
                for s in later.solids:
                    g = s.grow(later.gap)
                    if _overlap(g.bbox(), p.bbox()):
                        cuts.append(g)
        indent = "    "
        lines = []
        for c in cuts:
            lines.append(indent + "<group>")
            lines.append(indent + '    <clip-path android:pathData="%s%s" />' % (BIG, c.path(rev=True)))
            indent += "    "
        data = "".join(s.path() for s in p.solids)
        lines.append(indent + '<path\n%s    android:fillColor="#FFFFFFFF"\n%s    android:pathData="%s" />' % (indent, indent, data))
        for _ in cuts:
            indent = indent[:-4]
            lines.append(indent + "</group>")
        body.extend(lines)
    return HEADER + "\n".join(body) + "\n</vector>\n"


def vector_mask(parts, size):
    """The vector's coverage (as the clip-path XML draws it) sampled at size x size: a set of (x, y)."""
    vparts = [p for p in parts if p.vec]
    out = set()
    s = 24.0 / size
    for py in range(size):
        for px in range(size):
            x, y = (px + 0.5) * s, (py + 0.5) * s
            for i, p in enumerate(vparts):
                if not p.covers(x, y):
                    continue
                cut = any(any(sol.grow(l.gap).contains(x, y) for sol in l.solids) for l in vparts[i + 1:] if l.gap > 0)
                if not cut:
                    out.add((px, py))
                    break
    return out


def _gap_losses(parts, size=96):
    """Parts that a later part's gap erases by more than three quarters (a gap grows whole solids and ignores their holes)."""
    vparts = [p for p in parts if p.vec]
    s = 24.0 / size
    out = []
    for i, p in enumerate(vparts):
        own = cut = 0
        for py in range(size):
            for px in range(size):
                x, y = (px + 0.5) * s, (py + 0.5) * s
                if p.covers(x, y):
                    own += 1
                    if any(any(sol.grow(l.gap).contains(x, y) for sol in l.solids) for l in vparts[i + 1:] if l.gap > 0):
                        cut += 1
        if own and cut * 4 > own * 3:
            out.append("part %d (%s) over 3/4 erased by a later gap" % (i, p.color))
    return out


def check_vector(name, parts):
    """GlyphAssetsTest's rules, checked here first: margin, coverage 12-60 %, span over 12 units; and gap losses."""
    size = 240
    m = vector_mask(parts, size)
    problems = _gap_losses(parts)
    if not m:
        return ["empty"]
    xs = [p[0] for p in m]
    ys = [p[1] for p in m]
    if min(xs) < 19 or min(ys) < 19 or max(xs) >= size - 19 or max(ys) >= size - 19:
        problems.append("touches the margin %d,%d..%d,%d" % (min(xs), min(ys), max(xs), max(ys)))
    pct = len(m) * 100.0 / (size * size)
    if pct <= 12.5:
        problems.append("too thin %.1f %%" % pct)
    if pct >= 59.5:
        problems.append("too heavy %.1f %%" % pct)
    if max(xs) - min(xs) <= 120 and max(ys) - min(ys) <= 120:
        problems.append("spans under 12 units")
    return problems


# ---------------------------------------------------------------- retro

ERA = {
    "80s": dict(cells=16, off=1.0, scale=14 / 24.0, outline=False),
    "90s": dict(cells=32, off=1.0, scale=30 / 24.0, outline=True),
}
# colour name -> palette digit, per era (80s: Rewind's 8-bit set; 90s: the 16-colour desktop set)
COLORS = {
    "black": ("0", "0"), "white": ("1", "1"), "grey": ("2", "3"), "silver": ("3", "2"), "red": ("4", "9"),
    "orange": ("5", "b"), "yellow": ("6", "b"), "green": ("7", "c"), "lime": ("8", "d"), "blue": ("9", "5"),
    "cyan": ("a", "7"), "purple": ("b", "e"), "pink": ("c", "f"), "brown": ("d", "8"), "tan": ("e", "a"),
    "teal": ("f", "6"), "navy": ("9", "4"), "maroon": ("d", "8"), "magenta": ("c", "f"), "olive": ("d", "a"),
}


def retro_grid(parts, era):
    e = ERA[era]
    n = e["cells"]
    k = 0 if era == "80s" else 1
    grid = [["." for _ in range(n)] for _ in range(n)]
    ss = 4
    rparts = [p for p in parts if p.retro]
    for cy in range(n):
        for cx in range(n):
            votes = {}
            for sy in range(ss):
                for sx in range(ss):
                    gx = cx + (sx + 0.5) / ss
                    gy = cy + (sy + 0.5) / ss
                    x = (gx - e["off"]) / e["scale"]
                    y = (gy - e["off"]) / e["scale"]
                    top = None
                    for p in rparts:
                        if p.covers(x, y):
                            top = p
                    key = COLORS[top.color][k] if top else "."
                    votes[key] = votes.get(key, 0) + 1
            best = max(votes.items(), key=lambda kv: kv[1])
            filled = sum(v for c, v in votes.items() if c != ".")
            if filled * 2 >= ss * ss:
                colored = {c: v for c, v in votes.items() if c != "."}
                grid[cy][cx] = max(colored.items(), key=lambda kv: kv[1])[0]
            else:
                grid[cy][cx] = "."
    if e["outline"]:
        add = []
        for y in range(n):
            for x in range(n):
                if grid[y][x] != ".":
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < n and 0 <= yy < n and grid[yy][xx] not in (".", "0"):
                        add.append((x, y))
                        break
        for x, y in add:
            grid[y][x] = "0"
    return "\n".join("".join(r) for r in grid) + "\n"


# ---------------------------------------------------------------- output


def write(name, parts):
    problems = check_vector(name, parts)
    if problems:
        print("%-16s PROBLEM: %s" % (name, "; ".join(problems)))
    with open(os.path.join(DRAWABLE, "rw_glyph_%s.xml" % name), "w") as f:
        f.write(vector_xml(parts))
    for era in ("80s", "90s"):
        with open(os.path.join(RETRO, era, "%s.txt" % name), "w") as f:
            f.write(retro_grid(parts, era))
    return not problems


PAL80 = [0x000000, 0xFFFFFF, 0x7A7A7A, 0xC8C8C8, 0xC0262D, 0xFF7A45, 0xFFD23F, 0x2E9E44, 0x8AE65C, 0x1F5FD1, 0x5EC8FF,
         0x7B3FC4, 0xFF5EC8, 0x7A4A24, 0xE8B48A, 0x134A52]
PAL90 = [0x000000, 0xFFFFFF, 0xC0C0C0, 0x808080, 0x000080, 0x0000FF, 0x008080, 0x00FFFF, 0x800000, 0xFF0000, 0x808000,
         0xFFFF00, 0x008000, 0x00FF00, 0x800080, 0xFF00FF]
PACKS = {  # glyph gradient stops and tile colour, approximating each pack for the review sheet
    "plain": (["#2b2b33", "#2b2b33"], "#e9e9ee"),
    "phosphor": (["#7dff8a", "#2fd14a"], "#04140a"),
    "neon": (["#ff5ec8", "#7b5cff"], "#1a0f2e"),
    "beveled": (["#000080", "#000080"], "#c0c0c0"),
}


def sheet(out, names, defs):
    from PIL import Image, ImageDraw
    cell = 72
    cols = 6  # four packs, 80s, 90s
    img = Image.new("RGB", (cols * cell + 120, len(names) * cell), "#202028")
    d = ImageDraw.Draw(img)
    for row, name in enumerate(names):
        parts = defs[name]
        y0 = row * cell
        d.text((4, y0 + cell // 2 - 6), name, fill="#ffffff")
        m = vector_mask(parts, 48)
        for i, (pack, (stops, tile)) in enumerate(PACKS.items()):
            x0 = 120 + i * cell
            d.rounded_rectangle((x0 + 6, y0 + 6, x0 + cell - 6, y0 + cell - 6), 12, fill=tile)
            a = tuple(int(stops[0][j:j + 2], 16) for j in (1, 3, 5))
            b = tuple(int(stops[1][j:j + 2], 16) for j in (1, 3, 5))
            for (px, py) in m:
                t = py / 48.0
                c = tuple(int(a[j] + (b[j] - a[j]) * t) for j in range(3))
                if pack == "phosphor" and py % 3 == 2:
                    continue
                img.putpixel((x0 + 12 + px, y0 + 12 + py), c)
        for j, era in enumerate(("80s", "90s")):
            x0 = 120 + (4 + j) * cell
            grid = retro_grid(parts, era).split("\n")
            n = ERA[era]["cells"]
            px_ = 60 // n
            tile = "#000000" if era == "80s" else "#c0c0c0"
            d.rectangle((x0 + 6, y0 + 6, x0 + 6 + n * px_, y0 + 6 + n * px_), fill=tile)
            pal = PAL80 if era == "80s" else PAL90
            for yy, line in enumerate(grid[:n]):
                for xx, ch in enumerate(line):
                    if ch == ".":
                        continue
                    v = pal["0123456789abcdef".index(ch)]
                    d.rectangle((x0 + 6 + xx * px_, y0 + 6 + yy * px_, x0 + 5 + (xx + 1) * px_, y0 + 5 + (yy + 1) * px_),
                                fill=((v >> 16) & 255, (v >> 8) & 255, v & 255))
    img.save(out)


def main(argv):
    sys.path.insert(0, os.path.dirname(__file__))
    from defs import GLYPHS
    out = None
    if argv[:1] == ["--sheet"]:
        out, argv = argv[1], argv[2:]
    names = argv or list(GLYPHS)
    missing = [n for n in names if n not in GLYPHS]
    if missing:
        sys.exit("not defined: %s" % ", ".join(missing))
    if out:
        sheet(out, names, GLYPHS)
        print("sheet", out)
        return
    ok = all([write(n, GLYPHS[n]) for n in names])
    print("wrote %d glyph(s)%s" % (len(names), "" if ok else " WITH PROBLEMS"))
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main(sys.argv[1:])
