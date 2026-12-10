"""Traces the Nebula mark out of the reference artwork (reference.webp) into
mark.json, which make_icons.py draws the icons from.

The reference is a two-armed swirl: per arm a cobalt outer crescent, a
bright band running cyan to ultraviolet to magenta-pink, and a thin violet
crescent, round a pink core. This finds each crescent as a region of smooth
colour, then lets them grow back over the edges between them (a watershed)
so neighbours share one boundary, as in the artwork. It makes each pair
exactly symmetric under a half turn and traces each crescent as two smooth
curves, its outer and inner edge, meeting in sharp tips. Each crescent gets
a linear gradient fitted to its colours, snapped to the Nebula palette.

Needs OpenCV (pip install opencv-python). Run it only when the reference
changes; make_icons.py needs nothing but the json.

    python nebula/icons/trace_reference.py
"""
import json
import math
from pathlib import Path

import cv2
import numpy as np

HERE = Path(__file__).resolve().parent
N = 1000                 # working resolution
MARK_RADIUS = 28.5       # the traced mark's furthest point, in icon units: the
                         # reference's margin inside the 36-unit circle a launcher shows
EDGE_POINTS = 22         # points per crescent edge
SMOOTH = 14              # smoothing along an edge, in samples (~1.5 px each)
OVERLAP = 2              # pixels each crescent reaches under its neighbours
PALETTE = {  # Firefox Nightly-inspired, as in make_icons.PALETTE
    "violet": "#592ACB", "ultraviolet": "#9059FF", "pink": "#FF4AA2",
    "cobalt": "#0250BB", "cyan": "#00DDFF",
}


def regions(img):
    """Seeds of the crescents and the core: regions of smooth colour, cut
    apart by colour edges and the dark sky."""
    lab = cv2.cvtColor(img, cv2.COLOR_BGR2LAB).astype(float)
    g = sum(np.hypot(cv2.Sobel(lab[..., c], cv2.CV_64F, 1, 0, ksize=3),
                     cv2.Sobel(lab[..., c], cv2.CV_64F, 0, 1, ksize=3)) for c in range(3))
    dark = cv2.cvtColor(img, cv2.COLOR_BGR2HSV)[..., 2] < 70
    solid = ~dark & (g < np.percentile(g, 85))
    n, lbl, stats, _ = cv2.connectedComponentsWithStats(solid.astype(np.uint8), connectivity=4)
    return [(lbl == i).astype(np.uint8) for i in range(1, n) if stats[i, 4] > N * N * 0.008]


def partition(img, seeds):
    """Grows the seeds (and the sky) over the edges between them, so every
    crescent meets its neighbour along one shared boundary."""
    markers = np.zeros((N, N), np.int32)
    sky = cv2.cvtColor(img, cv2.COLOR_BGR2HSV)[..., 2] < 45
    markers[sky] = len(seeds) + 1
    for i, m in enumerate(seeds):
        markers[cv2.erode(m, np.ones((3, 3), np.uint8)) > 0] = i + 1
    cv2.watershed(cv2.GaussianBlur(img, (0, 0), 1.5), markers)
    out = []
    for i in range(len(seeds)):
        m = (markers == i + 1).astype(np.uint8)
        cs, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
        filled = np.zeros_like(m)
        cv2.drawContours(filled, [max(cs, key=cv2.contourArea)], -1, 1, -1)
        out.append(filled)
    return out


def roundness(mask):
    """4*pi*area / perimeter**2: 1 for a circle, small for a crescent."""
    c = max(cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)[0], key=cv2.contourArea)
    return 4 * math.pi * cv2.contourArea(c) / cv2.arcLength(c, True) ** 2


def symmetrise(masks, centre):
    """Pairs each crescent with its partner a half turn away and replaces
    both with their average, so the two arms match exactly."""
    rot = cv2.getRotationMatrix2D(centre, 180, 1.0)
    turn = lambda m: cv2.warpAffine(m.astype(np.float32), rot, (N, N))
    used, out = set(), []
    for i, m in enumerate(masks):
        if i in used:
            continue
        mt = turn(m)
        j = max((k for k in range(len(masks)) if k != i and k not in used),
                key=lambda k: (mt * masks[k]).sum() / (mt + masks[k] > 0).sum())
        used |= {i, j}
        avg = cv2.GaussianBlur((m + turn(masks[j])) / 2, (0, 0), 2) > 0.5
        out.append((avg.astype(np.uint8), (turn(avg) > 0.5).astype(np.uint8), i, j))
    return out


def outline(mask, grow=0):
    """A crescent's outline, `grow` pixels outward (negative: inward), as
    its two edges: smooth curves from one tip to the other, so the tips stay
    sharp however much the edges are smoothed."""
    if grow:
        k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * abs(grow) + 1,) * 2)
        mask = cv2.dilate(mask, k) if grow > 0 else cv2.erode(mask, k)
    cs, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    c = resample(max(cs, key=cv2.contourArea)[:, 0, :].astype(float), 1000, closed=True)
    n = len(c)
    # The tips: where the outline turns furthest within a short window.
    w = 15
    v1 = c - np.roll(c, w, 0)
    v2 = np.roll(c, -w, 0) - c
    turning = np.arccos(np.clip((v1 * v2).sum(1) / np.hypot(*v1.T) / np.hypot(*v2.T), -1, 1))
    t1 = int(np.argmax(turning))
    far = np.minimum(np.abs(np.arange(n) - t1), n - np.abs(np.arange(n) - t1)) > n // 4
    t2 = int(np.argmax(np.where(far, turning, -1)))
    a, b = sorted((t1, t2))
    edges = [c[a:b + 1], np.r_[c[b:], c[:a + 1]]]
    return [resample(smooth_open(e), EDGE_POINTS) for e in edges]


def resample(c, count, closed=False):
    """`count` points evenly spaced along a polyline."""
    pts = np.r_[c, c[:1]] if closed else c
    seg = np.r_[0, np.cumsum(np.hypot(*np.diff(pts, axis=0).T))]
    s = np.linspace(0, seg[-1], count, endpoint=not closed)
    return np.c_[np.interp(s, seg, pts[:, 0]), np.interp(s, seg, pts[:, 1])]


def smooth_open(e):
    """Gaussian smoothing along an open curve with both ends pinned: the
    curve is extended by its point reflection through each end, which keeps
    the ends where they are and the curve's direction there."""
    p = 3 * SMOOTH
    e = resample(e, max(len(e), 2 * p + 2))
    padded = np.r_[2 * e[0] - e[p:0:-1], e, 2 * e[-1] - e[-2:-p - 2:-1]]
    k = np.exp(-0.5 * (np.arange(-p, p + 1) / SMOOTH) ** 2)
    k /= k.sum()
    return np.c_[[np.convolve(padded[:, i], k, "valid") for i in range(2)]].T


def hex_to_rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float)


def snap(rgb):
    lab = lambda c: cv2.cvtColor(np.uint8([[c]]), cv2.COLOR_RGB2LAB)[0, 0].astype(float)
    return min(PALETTE.values(), key=lambda h: np.linalg.norm(lab(hex_to_rgb(h)) - lab(rgb)))


def gradient(img, mask):
    """Direction of fastest colour change across the crescent, and the
    palette colours met along it."""
    ys, xs = np.nonzero(mask)
    rgb = img[ys, xs][:, ::-1].astype(float)
    A = np.c_[xs, ys, np.ones_like(xs)]
    coef, *_ = np.linalg.lstsq(A, rgb, rcond=None)
    _, _, vt = np.linalg.svd(coef[:2].T)
    d = vt[0]
    t = xs * d[0] + ys * d[1]
    lo, hi = np.percentile(t, [3, 97])
    stops = []
    for k in range(5):
        sel = (t >= lo + (hi - lo) * k / 5) & (t <= lo + (hi - lo) * (k + 1) / 5)
        colour = snap(rgb[sel].mean(0))
        if not stops or stops[-1][1] != colour:
            stops.append(((k + 0.5) / 5, colour))
    if len(stops) == 1:
        stops = [(0, stops[0][1]), (1, stops[0][1])]
    else:
        stops[0] = (0, stops[0][1]); stops[-1] = (1, stops[-1][1])
    centre = np.array([xs.mean(), ys.mean()])
    proj_c = centre @ d
    p1 = centre + d * (lo - proj_c)
    p2 = centre + d * (hi - proj_c)
    return p1, p2, stops


def main():
    img = cv2.resize(cv2.imread(str(HERE / "reference.webp")), (N, N), interpolation=cv2.INTER_AREA)
    seeds = regions(img)
    core_i = max(range(len(seeds)), key=lambda i: roundness(seeds[i]))  # the core is the roundest
    core = seeds[core_i]
    ys, xs = np.nonzero(core)
    cx, cy = xs.mean(), ys.mean()
    core_r = math.sqrt(core.sum() / math.pi)
    masks = [m for i, m in enumerate(partition(img, seeds)) if i != core_i]
    pairs = symmetrise(masks, (float(cx), float(cy)))
    reach = max(np.hypot(*(np.vstack(outline(a)).T - np.c_[[cx, cy]])).max() for a, _, _, _ in pairs)
    s = MARK_RADIUS / reach
    to_icon = lambda p: [[round(54 + (x - cx) * s, 2), round(54 + (y - cy) * s, 2)] for x, y in p]

    layers = []
    for a, b, i, j in pairs:
        for m, src in ((a, masks[i]), (b, masks[j])):
            p1, p2, stops = gradient(img, src)
            layers.append({
                "area": int(m.sum()),
                "fill": [to_icon(e) for e in outline(m, grow=OVERLAP)],
                "mono": [to_icon(e) for e in outline(m, grow=-5)],
                "gradient": {"from": to_icon([p1])[0], "to": to_icon([p2])[0], "stops": stops},
            })
    layers.sort(key=lambda l: -l["area"])  # biggest crescents at the back
    for l in layers:
        del l["area"]
    out = {"core": {"r": round(core_r * s, 2)}, "layers": layers}
    (HERE / "mark.json").write_text(json.dumps(out, indent=1), encoding="utf-8")
    for l in layers:
        print(l["gradient"]["stops"])
    print("core r", out["core"]["r"])


if __name__ == "__main__":
    main()
