"""Logo concepts for Word of the World (#334): shape definitions shared by every output.

All geometry lives on the 108 x 108 adaptive-icon canvas. The foreground stays inside the 66 dp safe zone
(circle of radius 33 around (54, 54)); `check_safe_zone` in build.py verifies the sampled points.
Colours come from ui/theme/Theme.kt and ui/theme/ContinentPalette.kt only.
"""

import math

# Brand palette (Theme.kt / ContinentPalette.kt)
PRIMARY = "#00694F"
PRIMARY_CONTAINER = "#B8F0D6"
ASIA_TEAL = "#0F7C6B"
PRIMARY_DARK = "#005139"
SECONDARY = "#4F578A"
SECONDARY_DARK = "#20285A"
SECONDARY_LIGHT = "#C0C5FF"
EUROPE_INDIGO = "#3B3F9A"
TERTIARY = "#B4532F"
TERTIARY_LIGHT = "#FFB59C"
TERTIARY_CONTAINER = "#FFDBCF"
TERTIARY_DARK = "#7B3118"
AFRICA_AMBER = "#C98A1E"
WHITE = "#FFFFFF"
CREAM = "#FFF6F1"


def circle(cx, cy, r):
    return f"M{cx - r:g},{cy:g} A{r:g},{r:g} 0 1,0 {cx + r:g},{cy:g} A{r:g},{r:g} 0 1,0 {cx - r:g},{cy:g} Z"


def fmt(v):
    return f"{v:.2f}".rstrip("0").rstrip(".")


# ---------------------------------------------------------------------------------------------------------------
# Concept 1: Talking globe. A speech bubble that is also a globe: words spoken all around the world.
# ---------------------------------------------------------------------------------------------------------------
def _bubble_path():
    # Circle r=23 at (55,50) with a tail sweeping down-left to (34,79).
    cx, cy, r = 55, 50, 23
    a1, a2 = math.radians(118), math.radians(150)  # tail leaves the circle between these angles (y down)
    p1 = (cx + r * math.cos(a1), cy + r * math.sin(a1))
    p2 = (cx + r * math.cos(a2), cy + r * math.sin(a2))
    tip = (35, 78)
    return (
        f"M{fmt(p1[0])},{fmt(p1[1])} "
        f"A{r},{r} 0 1,0 {fmt(p2[0])},{fmt(p2[1])} "
        f"C37,63 37,72 {tip[0]},{tip[1]} "
        f"C41,76 44,73 {fmt(p1[0])},{fmt(p1[1])} Z"
    )


_GLOBE_LINES = [
    # meridians
    "M55,27 C43,33 43,67 55,73",
    "M55,27 C67,33 67,67 55,73",
    "M55,27 L55,73",
    # equator and parallels
    "M32,50 L78,50",
    "M36,38 C47,42 63,42 74,38",
    "M36,62 C47,58 63,58 74,62",
]

CONCEPT_1 = {
    "id": "concept-1",
    "name": "Talking Globe",
    "idea": "A speech bubble that is also a globe: words spoken all around the world.",
    "bg": {"from": ASIA_TEAL, "to": PRIMARY_DARK},
    "fg": [
        {"d": _bubble_path(), "fill": WHITE},
        {
            "group_clip": circle(55, 50, 23),
            "children": [
                {"d": p, "stroke": PRIMARY, "sw": 2.4, "cap": "round"} for p in _GLOBE_LINES
            ],
        },
        # the "day" dot: a terracotta pin where today's word comes from
        {"d": circle(64, 44, 4.2), "fill": TERTIARY},
    ],
    "mono": [
        {"d": _bubble_path(), "stroke": WHITE, "sw": 3.2, "join": "round"},
        {
            "group_clip": circle(55, 50, 23),
            "children": [{"d": p, "stroke": WHITE, "sw": 2.4, "cap": "round"} for p in _GLOBE_LINES],
        },
        {"d": circle(64, 44, 4.6), "fill": WHITE},
    ],
}

# ---------------------------------------------------------------------------------------------------------------
# Concept 2: Orbit W. A hand-drawn "W" with a word circling it like a moon: one new word orbits each day.
# ---------------------------------------------------------------------------------------------------------------
_ORBIT_RX, _ORBIT_RY, _ORBIT_ROT = 30, 10, -20


def _orbit_point(t_deg):
    t, a = math.radians(t_deg), math.radians(_ORBIT_ROT)
    lx, ly = _ORBIT_RX * math.cos(t), _ORBIT_RY * math.sin(t)
    return 54 + lx * math.cos(a) - ly * math.sin(a), 54 + lx * math.sin(a) + ly * math.cos(a)


_L = _orbit_point(180)
_R = _orbit_point(0)
_ORBIT_BACK = f"M{fmt(_L[0])},{fmt(_L[1])} A{_ORBIT_RX},{_ORBIT_RY} {_ORBIT_ROT} 0,1 {fmt(_R[0])},{fmt(_R[1])}"
_ORBIT_FRONT = f"M{fmt(_L[0])},{fmt(_L[1])} A{_ORBIT_RX},{_ORBIT_RY} {_ORBIT_ROT} 0,0 {fmt(_R[0])},{fmt(_R[1])}"
_W = "M35,39 L44,69 L54,46 L64,69 L73,39"
_MOON = _orbit_point(150)

CONCEPT_2 = {
    "id": "concept-2",
    "name": "Orbit W",
    "idea": "A bold W with today's word circling it like a moon: a new word every day.",
    "bg": {"from": EUROPE_INDIGO, "to": SECONDARY_DARK},
    "fg": [
        {"d": _ORBIT_BACK, "stroke": SECONDARY_LIGHT, "sw": 2.6, "cap": "round", "alpha": 0.75},
        {"d": _W, "stroke": WHITE, "sw": 7.5, "cap": "round", "join": "round"},
        {"d": _ORBIT_FRONT, "stroke": SECONDARY_LIGHT, "sw": 2.6, "cap": "round"},
        {"d": circle(_MOON[0], _MOON[1], 5), "fill": TERTIARY_LIGHT},
    ],
    "mono": [
        {"d": _ORBIT_BACK, "stroke": WHITE, "sw": 2.6, "cap": "round"},
        {"d": _W, "stroke": WHITE, "sw": 7.5, "cap": "round", "join": "round"},
        {"d": _ORBIT_FRONT, "stroke": WHITE, "sw": 2.6, "cap": "round"},
        {"d": circle(_MOON[0], _MOON[1], 5), "fill": WHITE},
    ],
}


# ---------------------------------------------------------------------------------------------------------------
# Concept 3: Word stamp. A perforated postage stamp holding a quote mark: every word is a stamp in your passport.
# ---------------------------------------------------------------------------------------------------------------
def _stamp_path(x0, y0, x1, y1, r=1.9, n_x=5, n_y=6):
    """Rectangle with semicircular perforations bitten out of every edge (clockwise, holes curve inward)."""

    def edge(ax, ay, bx, by, n):
        out = []
        length = math.hypot(bx - ax, by - ay)
        ux, uy = (bx - ax) / length, (by - ay) / length
        step = length / n
        for i in range(n):
            c = (i + 0.5) * step
            s, e = c - r, c + r
            out.append(f"L{fmt(ax + ux * s)},{fmt(ay + uy * s)}")
            # sweep 0 = counter-clockwise on screen = bites inward for a clockwise outline
            out.append(f"A{r},{r} 0 0,0 {fmt(ax + ux * e)},{fmt(ay + uy * e)}")
        out.append(f"L{fmt(bx)},{fmt(by)}")
        return out

    parts = [f"M{x0},{y0}"]
    parts += edge(x0, y0, x1, y0, n_x)
    parts += edge(x1, y0, x1, y1, n_y)
    parts += edge(x1, y1, x0, y1, n_x)
    parts += edge(x0, y1, x0, y0, n_y)
    return " ".join(parts) + " Z"


def _quote(cx, cy):
    """An opening quote glyph (two paths): round blob plus a tail rising to the upper right."""
    return [
        circle(cx, cy, 5.2),
        f"M{fmt(cx - 5.2)},{fmt(cy)} C{fmt(cx - 5.2)},{fmt(cy - 8)} {fmt(cx - 1)},{fmt(cy - 12.5)} "
        f"{fmt(cx + 5)},{fmt(cy - 14)} L{fmt(cx + 5.6)},{fmt(cy - 11.4)} "
        f"C{fmt(cx + 1.4)},{fmt(cy - 10)} {fmt(cx - 1)},{fmt(cy - 7.5)} {fmt(cx)},{fmt(cy - 5.2)} Z",
    ]


_STAMP = _stamp_path(35, 31, 73, 77)
_FRAME = "M40.5,36.5 L67.5,36.5 L67.5,71.5 L40.5,71.5 Z"
_QUOTES = _quote(48, 52) + _quote(60.5, 52)
_BAR_1 = "M45,62 L63,62"
_BAR_2 = "M45,67 L56,67"
_ROT = {"rotation": -8, "pivot": (54, 54)}

CONCEPT_3 = {
    "id": "concept-3",
    "name": "Word Stamp",
    "idea": "A stamp holding a quote mark: each day's word is a stamp for your passport.",
    "bg": {"from": TERTIARY, "to": AFRICA_AMBER},
    "fg": [
        {
            **_ROT,
            "children": [
                {"d": _STAMP, "fill": CREAM},
                {"d": _FRAME, "stroke": TERTIARY, "sw": 1.1, "alpha": 0.55},
                *[{"d": q, "fill": TERTIARY} for q in _QUOTES],
                {"d": _BAR_1, "stroke": TERTIARY_DARK, "sw": 2.6, "cap": "round"},
                {"d": _BAR_2, "stroke": TERTIARY_LIGHT, "sw": 2.6, "cap": "round"},
            ],
        }
    ],
    "mono": [
        {
            **_ROT,
            "children": [
                {"d": _STAMP, "stroke": WHITE, "sw": 2.6, "join": "round"},
                *[{"d": q, "fill": WHITE} for q in _QUOTES],
                {"d": _BAR_1, "stroke": WHITE, "sw": 2.6, "cap": "round"},
                {"d": _BAR_2, "stroke": WHITE, "sw": 2.6, "cap": "round"},
            ],
        }
    ],
}

CONCEPTS = [CONCEPT_1, CONCEPT_2, CONCEPT_3]
