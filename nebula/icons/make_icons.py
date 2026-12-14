"""Draws Nebula's icons from one set of shapes and writes them three ways:
the SVG sources (nebula/icons/*.svg), the Android VectorDrawables
(app/src/main/res/drawable/ic_nebula_*.xml) and, with --preview DIR, PNG
previews masked to a circle, so what you look at is what ships. With
--listing it also draws the store listing's icon.png (needs Pillow, numpy).

The mark is a two-armed swirl traced from the reference artwork
(reference.webp) by trace_reference.py into mark.json: per arm a cobalt
outer crescent, a bright band running cyan to ultraviolet to magenta-pink
and a thin violet crescent, round a pink core with a soft glow. The
themed (one-tint) icons use a slightly shrunk outline of each crescent, so
dark gaps keep them apart.

    python nebula/icons/make_icons.py [--listing] [--preview DIR]

Palette: inspired by Firefox Nightly's night colours (see PALETTE).
"""
import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SVG_DIR = ROOT / "nebula" / "icons"
DRAWABLE = ROOT / "app" / "src" / "main" / "res" / "drawable"

PALETTE = {
    "night": "#0A081C",       # space-navy backdrop
    "indigo": "#160D38",      # midnight indigo, the backdrop's lit centre
    "violet": "#592ACB",      # electric violet
    "ultraviolet": "#9059FF",
    "pink": "#FF4AA2",        # luminous magenta-pink
    "cobalt": "#0250BB",
    "cyan": "#00DDFF",
}
P = PALETTE
C = 54.0  # centre of the 108-unit adaptive icon box


# ---------------------------------------------------------------- geometry

def spiral_point(theta, r):
    th = math.radians(theta)
    return (C + r * math.cos(th), C + r * math.sin(th))


def circle(cx, cy, r):
    k = 0.5523 * r
    return ("raw", f"M{cx:.2f},{cy - r:.2f}"
            f"C{cx + k:.2f},{cy - r:.2f} {cx + r:.2f},{cy - k:.2f} {cx + r:.2f},{cy:.2f}"
            f"C{cx + r:.2f},{cy + k:.2f} {cx + k:.2f},{cy + r:.2f} {cx:.2f},{cy + r:.2f}"
            f"C{cx - k:.2f},{cy + r:.2f} {cx - r:.2f},{cy + k:.2f} {cx - r:.2f},{cy:.2f}"
            f"C{cx - r:.2f},{cy - k:.2f} {cx - k:.2f},{cy - r:.2f} {cx:.2f},{cy - r:.2f}Z")


def crescent_path(edges):
    """Two open curves, tip to tip and back, as cubic Beziers: smooth along
    each edge, a sharp corner at each tip."""
    d = f"M{edges[0][0][0]:.2f},{edges[0][0][1]:.2f}"
    for e in edges:
        n = len(e)
        for i in range(n - 1):
            p0, p1, p2, p3 = e[max(i - 1, 0)], e[i], e[i + 1], e[min(i + 2, n - 1)]
            c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
            c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
            d += f"C{c1[0]:.2f},{c1[1]:.2f} {c2[0]:.2f},{c2[1]:.2f} {p2[0]:.2f},{p2[1]:.2f}"
    return d + "Z"


def poly_path(points):
    return "M" + "L".join(f"{x:.2f},{y:.2f}" for x, y in points) + "Z"


def linear(p, q, *stops):
    return ("linear", p, q, stops)


def radial(cx, cy, r, *stops):
    return ("radial", (cx, cy), r, stops)


# ------------------------------------------------------------------- marks

MARK = json.loads((SVG_DIR / "mark.json").read_text(encoding="utf-8"))


def galaxy(scale=1.0, glow=True, mono=False):
    """The mark's shapes, back to front: (path data, fill, fill type),
    scaled about the icon's centre."""
    at = lambda p: (C + (p[0] - C) * scale, C + (p[1] - C) * scale)
    shapes = []
    if glow and not mono:
        shapes.append((circle(C, C, 16 * scale)[1],
                       radial(C, C, 16 * scale, (0, "#99FF4AA2"), (0.4, "#40FF4AA2"), (1, "#00FF4AA2")),
                       None))
    for layer in MARK["layers"]:
        edges = [[at(p) for p in e] for e in layer["mono" if mono else "fill"]]
        g = layer["gradient"]
        fill = "#FFFFFFFF" if mono else linear(at(g["from"]), at(g["to"]), *map(tuple, g["stops"]))
        shapes.append((crescent_path(edges), fill, None))
    r = MARK["core"]["r"] * scale
    shapes.append((circle(C, C, r)[1], "#FFFFFFFF" if mono else
                   P["pink"], None))
    return shapes


def gear_outline(teeth=8, r_tip=30.0, r_root=25.0, r_hole=19.0):
    """A gear with its tips and roots following their circles (so it reads
    as round, not cut from a polygon) and a round hole, even-odd."""
    pts = []
    pitch = 360 / teeth

    def arc(a0, a1, r, steps=4):
        return [spiral_point(a0 + (a1 - a0) * i / steps, r) for i in range(steps + 1)]

    for i in range(teeth):
        a = -90 + i * pitch
        pts += arc(a - 0.5 * pitch, a - 0.27 * pitch, r_root)
        pts += arc(a - 0.17 * pitch, a + 0.17 * pitch, r_tip)
        pts += arc(a + 0.27 * pitch, a + 0.5 * pitch, r_root)[:-1]
    return poly_path(pts) + " " + circle(C, C, r_hole)[1]


def gear(mono=False):
    fill = "#FFFFFFFF" if mono else linear((C - 28, C - 28), (C + 28, C + 28),
                                           (0, P["ultraviolet"]), (1, P["violet"]))
    shapes = [(gear_outline(), fill, "evenOdd")]
    # The small galaxy's glow lands after the gear, so it lights the hole.
    shapes += galaxy(scale=0.55, glow=not mono, mono=mono)
    return shapes


def background():
    return [("M0,0H108V108H0Z", radial(C, C, 76, (0, P["indigo"]), (1, P["night"])), None)]


# ----------------------------------------------------------------- writers

def argb(c):
    return c if len(c) == 9 else "#FF" + c[1:]


def svg_colour(c):
    """#AARRGGBB or #RRGGBB -> (#RRGGBB, opacity)."""
    if len(c) == 9:
        return "#" + c[3:], int(c[1:3], 16) / 255
    return c, 1.0


def write_svg(path, shapes, box=(0, 0, 108, 108)):
    defs, body = [], []
    for i, (d, fill, rule) in enumerate(shapes):
        attrs = f' fill-rule="evenodd"' if rule else ""
        if isinstance(fill, str):
            col, op = svg_colour(fill)
            paint = col + (f'" fill-opacity="{op:.2f}' if op < 1 else "")
        else:
            gid = f"g{i}"
            stops = "".join(
                f'<stop offset="{o}" stop-color="{svg_colour(c)[0]}"'
                + (f' stop-opacity="{svg_colour(c)[1]:.2f}"' if svg_colour(c)[1] < 1 else "") + "/>"
                for o, c in fill[3])
            if fill[0] == "linear":
                (x1, y1), (x2, y2) = fill[1], fill[2]
                defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" '
                            f'x1="{x1:.2f}" y1="{y1:.2f}" x2="{x2:.2f}" y2="{y2:.2f}">{stops}</linearGradient>')
            else:
                (cx, cy), r = fill[1], fill[2]
                defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" '
                            f'cx="{cx:.2f}" cy="{cy:.2f}" r="{r:.2f}">{stops}</radialGradient>')
            paint = f"url(#{gid})"
        body.append(f'  <path fill="{paint}"{attrs} d="{d}"/>')
    x, y, w, h = box
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x} {y} {w} {h}" width="{w}" height="{h}">']
    if defs:
        out.append("  <defs>" + "".join(defs) + "</defs>")
    out += body + ["</svg>", ""]
    path.write_text("\n".join(out), encoding="utf-8")


def write_vector(path, comment, shapes, viewport=108, size=108, shift=0):
    uses_aapt = any(not isinstance(f, str) for _, f, _ in shapes)
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             f"<!-- {comment}",
             "     Generated by nebula/icons/make_icons.py: change that, not this. -->",
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"']
    if uses_aapt:
        lines.append('    xmlns:aapt="http://schemas.android.com/aapt"')
    lines += [f'    android:width="{size}dp"', f'    android:height="{size}dp"',
              f'    android:viewportWidth="{viewport}"', f'    android:viewportHeight="{viewport}">']
    ind = "    "
    if shift:
        lines.append(f'    <group android:translateX="{shift}" android:translateY="{shift}">')
        ind = "        "
    for d, fill, rule in shapes:
        rule_attr = f' android:fillType="{rule}"' if rule else ""
        if isinstance(fill, str):
            lines.append(f'{ind}<path android:fillColor="{argb(fill)}"{rule_attr} android:pathData="{d}" />')
            continue
        lines.append(f'{ind}<path{rule_attr} android:pathData="{d}">')
        lines.append(f'{ind}    <aapt:attr name="android:fillColor">')
        if fill[0] == "linear":
            (x1, y1), (x2, y2) = fill[1], fill[2]
            lines.append(f'{ind}        <gradient android:type="linear" android:startX="{x1:.2f}" '
                         f'android:startY="{y1:.2f}" android:endX="{x2:.2f}" android:endY="{y2:.2f}">')
        else:
            (cx, cy), r = fill[1], fill[2]
            lines.append(f'{ind}        <gradient android:type="radial" android:centerX="{cx:.2f}" '
                         f'android:centerY="{cy:.2f}" android:gradientRadius="{r:.2f}">')
        for o, c in fill[3]:
            lines.append(f'{ind}            <item android:offset="{o}" android:color="{argb(c)}" />')
        lines += [f"{ind}        </gradient>", f"{ind}    </aapt:attr>", f"{ind}</path>"]
    if shift:
        lines.append("    </group>")
    lines += ["</vector>", ""]
    path.write_text("\n".join(lines), encoding="utf-8")


# ----------------------------------------------------------------- preview

def render(layers, px=512, mask_circle=True):
    """Rasterises shapes (same path data as shipped) with numpy + Pillow,
    cropped to the 72-unit circle a launcher actually shows."""
    import re
    import numpy as np
    from PIL import Image, ImageDraw

    ss = 3
    n = px * ss
    k = n / 72
    yy, xx = (np.mgrid[0:n, 0:n] + 0.5) / k + 18
    img = np.zeros((n, n, 4))

    def hexrgba(c):
        c = argb(c)
        return np.array([int(c[i:i + 2], 16) / 255 for i in (3, 5, 7, 1)])

    def subpaths(d):
        out, cur, pen = [], [], (0, 0)
        for cmd, args in re.findall(r"([MLCHVZ])([^MLCHVZ]*)", d):
            nums = [float(v) for v in re.findall(r"-?\d+\.?\d*", args)]
            if cmd == "M":
                if cur:
                    out.append(cur)
                pen = (nums[0], nums[1]); cur = [pen]
            elif cmd == "L":
                pen = (nums[0], nums[1]); cur.append(pen)
            elif cmd == "H":
                pen = (nums[0], pen[1]); cur.append(pen)
            elif cmd == "V":
                pen = (pen[0], nums[0]); cur.append(pen)
            elif cmd == "C":
                for j in range(0, len(nums), 6):
                    p0, p1, p2, p3 = pen, nums[j:j + 2], nums[j + 2:j + 4], nums[j + 4:j + 6]
                    for s in range(1, 13):
                        t = s / 12; u = 1 - t
                        cur.append(tuple(u ** 3 * p0[i] + 3 * u * u * t * p1[i] + 3 * u * t * t * p2[i] + t ** 3 * p3[i]
                                         for i in range(2)))
                    pen = tuple(p3)
        if cur:
            out.append(cur)
        return out

    for d, fill, _ in layers:
        mask = np.zeros((n, n), bool)
        for sp in subpaths(d):
            m = Image.new("L", (n, n), 0)
            ImageDraw.Draw(m).polygon([((x - 18) * k, (y - 18) * k) for x, y in sp], fill=255)
            mask ^= np.asarray(m) > 0
        if isinstance(fill, str):
            col = np.broadcast_to(hexrgba(fill), (n, n, 4))
        else:
            if fill[0] == "linear":
                (x1, y1), (x2, y2) = fill[1], fill[2]
                dx, dy = x2 - x1, y2 - y1
                t = ((xx - x1) * dx + (yy - y1) * dy) / (dx * dx + dy * dy)
            else:
                (cx, cy), r = fill[1], fill[2]
                t = np.hypot(xx - cx, yy - cy) / r
            t = np.clip(t, 0, 1)
            offs = [o for o, _ in fill[3]]
            cols = np.array([hexrgba(c) for _, c in fill[3]])
            col = np.stack([np.interp(t, offs, cols[:, i]) for i in range(4)], -1)
        a = col[..., 3:4] * mask[..., None]
        img[..., :3] = col[..., :3] * a + img[..., :3] * (1 - a)
        img[..., 3:4] = a + img[..., 3:4] * (1 - a)
    if mask_circle:
        r = np.hypot(xx - C, yy - C) <= 36
        img[..., 3] *= r
    out = Image.fromarray((img * 255).round().astype("uint8"), "RGBA")
    return out.resize((px, px), Image.LANCZOS)


# ----------------------------------------------------------------- listing

LISTING_ICON = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images" / "icon.png"


def write_listing_icon(layers, px=512, corner=0.22):
    """The icon F-Droid shows, on a plate with rounded corners."""
    from PIL import Image, ImageDraw
    ss = 4
    plate = Image.new("L", (px * ss, px * ss), 0)
    ImageDraw.Draw(plate).rounded_rectangle((0, 0, px * ss - 1, px * ss - 1), px * ss * corner, fill=255)
    icon = render(layers, px, mask_circle=False)
    icon.putalpha(plate.resize((px, px), Image.LANCZOS))
    icon.save(LISTING_ICON, optimize=True)


# -------------------------------------------------------------------- main

def main():
    fg, mono = galaxy(), galaxy(mono=True)
    gfg, gmono = gear(), gear(mono=True)
    bg = background()

    write_svg(SVG_DIR / "ic_launcher_foreground.svg", fg)
    write_svg(SVG_DIR / "ic_launcher_monochrome.svg", [(d, "#000000", r) for d, _, r in mono])
    write_svg(SVG_DIR / "ic_launcher_settings_foreground.svg", gfg)
    write_svg(SVG_DIR / "ic_launcher_settings_monochrome.svg", [(d, "#000000", r) for d, _, r in gmono])
    write_svg(SVG_DIR / "ic_launcher_background.svg", bg)

    write_vector(DRAWABLE / "ic_nebula_spiral.xml",
                 "The Nebula logo: a two-armed swirl of cobalt, cyan-to-pink and violet\n"
                 "     crescents round a glowing pink core, traced from nebula/icons/reference.webp,\n"
                 "     inside the adaptive icon's 66dp safe zone.", fg)
    write_vector(DRAWABLE / "ic_nebula_spiral_mono.xml",
                 "The swirl for themed icons, where only alpha counts: each crescent\n"
                 "     shrunk a little, and the core, in one tint; the gaps carry the shape.", mono)
    write_vector(DRAWABLE / "ic_nebula_gear.xml",
                 "Nebula Settings' icon: an ultraviolet gear with the Nebula swirl\n"
                 "     turning in its hole.", gfg)
    write_vector(DRAWABLE / "ic_nebula_gear_mono.xml",
                 "Nebula Settings' themed icon: the gear and its spiral in one tint.", gmono)
    write_vector(DRAWABLE / "ic_nebula_background.xml",
                 "The app icons' backdrop: midnight indigo glowing out of space navy.", bg)
    write_vector(DRAWABLE / "ic_nebula_onboarding_logo.xml",
                 "The welcome page's mark: the launcher icon's spiral with no plate,\n"
                 "     cropped to its 64-unit safe zone so the page shows through around it.",
                 fg, viewport=64, size=120, shift=-22)

    if "--listing" in sys.argv:
        write_listing_icon(bg + fg)

    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        render(bg + fg).save(out / "preview_launcher.png")
        render(bg + gfg).save(out / "preview_settings.png")
        render([(d, P["night"], None) for d, _, _ in bg] +
               [(d, "#FFC9B8FF", r) for d, _, r in mono]).save(out / "preview_mono.png")
        render([(d, P["night"], None) for d, _, _ in bg] +
               [(d, "#FFC9B8FF", r) for d, _, r in gmono]).save(out / "preview_settings_mono.png")
        render(bg + fg, px=48).save(out / "preview_48.png")


if __name__ == "__main__":
    main()
