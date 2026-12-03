"""Build the #334 logo concepts: SVG masters, adaptive-icon vector drawables, mocks and the comparison board.

Run from the repo root:
    uv run --with playwright python docs/design/logo/tools/build.py

Writes docs/design/logo/concept-{1,2,3}/ and docs/design/logo/board.png. Uses only hand-written vector paths
(tools/concepts.py) and the brand palette; nothing is downloaded. Checks that every foreground and monochrome layer
stays inside the 66 dp safe zone and that no board text overflows its box.
"""

import base64
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).parent))
from concepts import CONCEPTS  # noqa: E402

OUT = pathlib.Path(__file__).resolve().parent.parent
SAFE_RADIUS = 33.0

# ---------------------------------------------------------------------------------------------------------------
# Shape model -> SVG / Android vector drawable
# ---------------------------------------------------------------------------------------------------------------
_clip_counter = [0]


def _svg_shapes(shapes, colour=None):
    out = []
    for s in shapes:
        if "children" in s:
            inner = _svg_shapes(s["children"], colour)
            if "group_clip" in s:
                _clip_counter[0] += 1
                cid = f"clip{_clip_counter[0]}"
                out.append(f'<clipPath id="{cid}"><path d="{s["group_clip"]}"/></clipPath>')
                out.append(f'<g clip-path="url(#{cid})">{inner}</g>')
            else:
                px, py = s["pivot"]
                out.append(f'<g transform="rotate({s["rotation"]} {px} {py})">{inner}</g>')
            continue
        alpha = s.get("alpha", 1)
        if "fill" in s:
            out.append(f'<path d="{s["d"]}" fill="{colour or s["fill"]}" fill-opacity="{alpha}"/>')
        else:
            out.append(
                f'<path d="{s["d"]}" fill="none" stroke="{colour or s["stroke"]}" stroke-width="{s["sw"]}" '
                f'stroke-linecap="{s.get("cap", "butt")}" stroke-linejoin="{s.get("join", "miter")}" '
                f'stroke-opacity="{alpha}"/>'
            )
    return "".join(out)


def _svg_background(bg, gid):
    return (
        f'<defs><linearGradient id="{gid}" x1="0" y1="0" x2="108" y2="108" gradientUnits="userSpaceOnUse">'
        f'<stop offset="0" stop-color="{bg["from"]}"/><stop offset="1" stop-color="{bg["to"]}"/>'
        f"</linearGradient></defs>"
        f'<rect width="108" height="108" fill="url(#{gid})"/>'
        # soft light blob, like GradientHero's drifting highlights
        f'<circle cx="30" cy="26" r="34" fill="#FFFFFF" fill-opacity="0.08"/>'
    )


def svg_doc(body, view="0 0 108 108", size=None):
    attrs = f' width="{size}" height="{size}"' if size else ""
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{view}"{attrs}>{body}</svg>'


def _argb(hex_colour, alpha=1.0):
    return f"#{round(alpha * 255):02X}{hex_colour.lstrip('#').upper()}"


def _vd_shapes(shapes, indent="    "):
    out = []
    for s in shapes:
        if "children" in s:
            if "group_clip" in s:
                out.append(f"{indent}<group>")
                out.append(f'{indent}    <clip-path android:pathData="{s["group_clip"]}" />')
            else:
                px, py = s["pivot"]
                out.append(
                    f'{indent}<group android:rotation="{s["rotation"]}" android:pivotX="{px}" android:pivotY="{py}">'
                )
            out += _vd_shapes(s["children"], indent + "    ")
            out.append(f"{indent}</group>")
            continue
        alpha = s.get("alpha", 1)
        attrs = [f'android:pathData="{s["d"]}"']
        if "fill" in s:
            attrs.append(f'android:fillColor="{_argb(s["fill"])}"')
            if alpha != 1:
                attrs.append(f'android:fillAlpha="{alpha}"')
        else:
            attrs += [
                f'android:strokeColor="{_argb(s["stroke"])}"',
                f'android:strokeWidth="{s["sw"]}"',
            ]
            if "cap" in s:
                attrs.append(f'android:strokeLineCap="{s["cap"]}"')
            if "join" in s:
                attrs.append(f'android:strokeLineJoin="{s["join"]}"')
            if alpha != 1:
                attrs.append(f'android:strokeAlpha="{alpha}"')
        sep = f"\n{indent}    "
        out.append(f"{indent}<path{sep}{sep.join(attrs)} />")
    return out


_VD_HEAD = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    "<!-- {comment} -->\n"
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"{extra_ns}\n'
    '    android:width="108dp"\n    android:height="108dp"\n'
    '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
)


def vd_layer(shapes, comment):
    return _VD_HEAD.format(comment=comment, extra_ns="") + "\n".join(_vd_shapes(shapes)) + "\n</vector>\n"


def vd_background(bg, comment):
    return (
        _VD_HEAD.format(comment=comment, extra_ns='\n    xmlns:aapt="http://schemas.android.com/aapt"')
        + '    <path android:pathData="M0,0 L108,0 L108,108 L0,108 Z">\n'
        + '        <aapt:attr name="android:fillColor">\n'
        + '            <gradient android:type="linear" android:startX="0" android:startY="0"\n'
        + '                android:endX="108" android:endY="108">\n'
        + f'                <item android:offset="0" android:color="{_argb(bg["from"])}" />\n'
        + f'                <item android:offset="1" android:color="{_argb(bg["to"])}" />\n'
        + "            </gradient>\n        </aapt:attr>\n    </path>\n"
        + '    <path\n        android:pathData="M-4,26 A34,34 0 1,0 64,26 A34,34 0 1,0 -4,26 Z"\n'
        + '        android:fillColor="#FFFFFFFF"\n        android:fillAlpha="0.08" />\n'
        + "</vector>\n"
    )


# ---------------------------------------------------------------------------------------------------------------
# Mock helpers (HTML with inline SVG)
# ---------------------------------------------------------------------------------------------------------------
def _superellipse(n=4.0, steps=96):
    import math

    pts = []
    for i in range(steps):
        t = 2 * math.pi * i / steps
        c, s = math.cos(t), math.sin(t)
        x = 54 + 36 * math.copysign(abs(c) ** (2 / n), c)
        y = 54 + 36 * math.copysign(abs(s) ** (2 / n), s)
        pts.append(f"{x:.2f},{y:.2f}")
    return "M" + " L".join(pts) + " Z"


MASKS = {
    "circle": "M18,54 A36,36 0 1,0 90,54 A36,36 0 1,0 18,54 Z",
    "squircle": _superellipse(),
    "rounded square": "M31,18 H77 A13,13 0 0 1 90,31 V77 A13,13 0 0 1 77,90 H31 A13,13 0 0 1 18,77 V31 A13,13 0 0 1 31,18 Z",
}


def masked_icon(layers_svg, mask, px):
    """layers_svg: SVG body on the 108 canvas. Shows the 72 dp viewport clipped to the launcher mask."""
    _clip_counter[0] += 1
    cid = f"mask{_clip_counter[0]}"
    body = f'<clipPath id="{cid}"><path d="{MASKS[mask]}"/></clipPath><g clip-path="url(#{cid})">{layers_svg}</g>'
    return svg_doc(body, view="18 18 72 72", size=px)


def concept_layers(c, themed=None):
    if themed:
        bg, fg = themed
        return f'<rect width="108" height="108" fill="{bg}"/>' + _svg_shapes(c["mono"], colour=fg)
    _clip_counter[0] += 1
    return _svg_background(c["bg"], f"g{_clip_counter[0]}") + _svg_shapes(c["fg"])


# Generic placeholder apps: simple glyphs drawn here, no real brands. Each returns an SVG body on the 108 canvas.
def _ph(bg, glyph):
    return lambda fg=None, bgc=None: f'<rect width="108" height="108" fill="{bgc or bg[0]}"/>' + glyph(fg or bg[1])


PLACEHOLDERS = {
    "Camera": _ph(
        ("#56606B", "#FFFFFF"),
        lambda c: f'<rect x="33" y="40" width="42" height="30" rx="6" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<circle cx="54" cy="55" r="8" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<rect x="45" y="35" width="14" height="6" rx="2" fill="{c}"/>',
    ),
    "Mail": _ph(
        ("#D8574B", "#FFFFFF"),
        lambda c: f'<rect x="33" y="40" width="42" height="29" rx="4" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M34,42 L54,57 L74,42" fill="none" stroke="{c}" stroke-width="3.5" stroke-linejoin="round"/>',
    ),
    "Clock": _ph(
        ("#F2F2F2", "#30343A"),
        lambda c: f'<circle cx="54" cy="54" r="20" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M54,42 V54 L62,59" fill="none" stroke="{c}" stroke-width="3.5" stroke-linecap="round"/>',
    ),
    "Calendar": _ph(
        ("#3C78D8", "#FFFFFF"),
        lambda c: f'<rect x="35" y="37" width="38" height="36" rx="5" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M35,47 H73 M44,33 V40 M64,33 V40" stroke="{c}" stroke-width="3.5" stroke-linecap="round"/>'
        + "".join(
            f'<circle cx="{x}" cy="{y}" r="2.2" fill="{c}"/>' for x in (45, 54, 63) for y in (56, 64)
        ),
    ),
    "Notes": _ph(
        ("#F4C542", "#4A3B12"),
        lambda c: f'<rect x="37" y="33" width="34" height="42" rx="4" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M44,45 H64 M44,54 H64 M44,63 H57" stroke="{c}" stroke-width="3.5" stroke-linecap="round"/>',
    ),
    "Music": _ph(
        ("#E0457B", "#FFFFFF"),
        lambda c: f'<circle cx="46" cy="66" r="6" fill="{c}"/><circle cx="66" cy="62" r="6" fill="{c}"/>'
        f'<path d="M51,66 V40 L71,36 V62" fill="none" stroke="{c}" stroke-width="3.5" stroke-linejoin="round"/>',
    ),
    "Photos": _ph(
        ("#FFFFFF", "#2F8F5B"),
        lambda c: f'<rect x="33" y="37" width="42" height="34" rx="5" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M36,68 L48,54 L56,62 L62,56 L72,68" fill="none" stroke="{c}" stroke-width="3.5" '
        f'stroke-linejoin="round"/><circle cx="63" cy="46" r="3.5" fill="{c}"/>',
    ),
    "Settings": _ph(
        ("#7A8691", "#FFFFFF"),
        lambda c: f'<circle cx="54" cy="54" r="15" fill="none" stroke="{c}" stroke-width="7" '
        f'stroke-dasharray="5.9 5.9"/><circle cx="54" cy="54" r="11" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<circle cx="54" cy="54" r="4" fill="{c}"/>',
    ),
    "Messages": _ph(
        ("#2E9CDB", "#FFFFFF"),
        lambda c: f'<path d="M34,40 Q34,35 39,35 H69 Q74,35 74,40 V60 Q74,65 69,65 H48 L38,73 V65 Q34,65 34,60 Z" '
        f'fill="none" stroke="{c}" stroke-width="3.5" stroke-linejoin="round"/>',
    ),
    "Files": _ph(
        ("#F08A24", "#FFFFFF"),
        lambda c: f'<path d="M33,40 Q33,36 37,36 H48 L53,41 H71 Q75,41 75,45 V68 Q75,72 71,72 H37 Q33,72 33,68 Z" '
        f'fill="none" stroke="{c}" stroke-width="3.5" stroke-linejoin="round"/>',
    ),
    "Phone": _ph(
        ("#34A853", "#FFFFFF"),
        lambda c: f'<rect x="42" y="32" width="24" height="44" rx="5" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M50,69 H58" stroke="{c}" stroke-width="3.5" stroke-linecap="round"/>',
    ),
    "Compass": _ph(
        ("#6A5ACD", "#FFFFFF"),
        lambda c: f'<circle cx="54" cy="54" r="20" fill="none" stroke="{c}" stroke-width="3.5"/>'
        f'<path d="M61,47 L57,57 L47,61 L51,51 Z" fill="{c}"/>',
    ),
}

APP_LABEL = "Word of the World"


def _app_cell(svg, label, text_colour):
    return (
        f'<div class="app">{svg}<div class="lbl" style="color:{text_colour}">{label}</div></div>'
    )


def home_screen(c, dark):
    wall = (
        "radial-gradient(circle at 20% 15%, #FFE3D3 0, transparent 45%),"
        "radial-gradient(circle at 85% 70%, #CFE6F7 0, transparent 50%),"
        "linear-gradient(160deg, #F6EEE6, #DCE9F2)"
        if not dark
        else "radial-gradient(circle at 25% 20%, #2B3E6B 0, transparent 45%),"
        "radial-gradient(circle at 80% 75%, #1E4A47 0, transparent 50%),"
        "linear-gradient(160deg, #0E1428, #111F2C)"
    )
    ink = "#1B1B1F" if not dark else "#F2F0F4"
    mask = "circle"

    def ph(name):
        return _app_cell(masked_icon(PLACEHOLDERS[name](), mask, 48), name, ink)

    ours = _app_cell(masked_icon(concept_layers(c), mask, 48), APP_LABEL, ink)
    row1 = [ph("Calendar"), ours, ph("Photos"), ph("Notes")]
    row2 = [ph("Clock"), ph("Files"), ph("Music"), ph("Compass")]
    dock = [ph("Phone"), ph("Messages"), ph("Mail"), ph("Camera")]
    status = (
        f'<div class="status" style="color:{ink}"><span>9:41</span>'
        f'<svg width="44" height="12" viewBox="0 0 44 12"><path d="M2,10 L12,1 V10 Z" fill="{ink}"/>'
        f'<rect x="18" y="2" width="20" height="9" rx="2" fill="none" stroke="{ink}" stroke-width="1.4"/>'
        f'<rect x="20" y="4" width="13" height="5" rx="1" fill="{ink}"/><rect x="39" y="4.5" width="2" height="4" '
        f'fill="{ink}"/></svg></div>'
    )
    widget = (
        f'<div class="widget" style="color:{ink}"><div class="big">9:41</div>'
        f'<div class="date">Wednesday, 2 December</div></div>'
    )
    search_bg = "rgba(255,255,255,0.75)" if not dark else "rgba(255,255,255,0.12)"
    search = (
        f'<div class="search" style="background:{search_bg}"><svg width="18" height="18" viewBox="0 0 18 18">'
        f'<circle cx="7.5" cy="7.5" r="5.5" fill="none" stroke="{ink}" stroke-width="2"/>'
        f'<path d="M11.5,11.5 L16,16" stroke="{ink}" stroke-width="2" stroke-linecap="round"/></svg></div>'
    )
    return (
        f'<div class="phone" style="background:{wall}">{status}{widget}'
        f'<div class="grid">{"".join(row1)}{"".join(row2)}</div>'
        f'<div class="dock">{"".join(dock)}</div>{search}'
        f'<div class="navbar" style="background:{ink}"></div></div>'
    )


THEMED = {
    "light": {"surface": "#EEF3EF", "bg": "#CFE8DA", "fg": "#0F3B2B", "ink": "#1B1B1F"},
    "dark": {"surface": "#141A18", "bg": "#22332B", "fg": "#B8F0D6", "ink": "#E4E2E6"},
}


def themed_strip(c, mode):
    t = THEMED[mode]
    cells = [_app_cell(masked_icon(concept_layers(c, (t["bg"], t["fg"])), "circle", 64), APP_LABEL, t["ink"])]
    for name in ("Calendar", "Photos", "Messages"):
        cells.append(
            _app_cell(masked_icon(PLACEHOLDERS[name](fg=t["fg"], bgc=t["bg"]), "circle", 64), name, t["ink"])
        )
    return (
        f'<div class="themed" style="background:{t["surface"]}"><div class="tlabel" style="color:{t["ink"]}">'
        f"Themed icon · {mode}</div><div class=\"trow\">{''.join(cells)}</div></div>"
    )


CSS = """
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: 'Roboto', 'Noto Sans', 'DejaVu Sans', sans-serif; background: #F7F5FA; color: #1B1B1F; }
.board { width: 2400px; padding: 48px 20px 40px; }
.title { font-size: 40px; font-weight: 800; padding: 0 20px; color: #00694F; }
.subtitle { font-size: 19px; color: #44464F; padding: 8px 20px 32px; }
.cols { display: flex; gap: 30px; justify-content: center; }
.col { width: 760px; background: #FFFFFF; border-radius: 28px; padding: 28px 10px 24px; box-shadow: 0 2px 10px rgba(0,0,0,0.06); }
.head { padding: 0 0 18px; text-align: center; }
.name { font-size: 30px; font-weight: 800; white-space: nowrap; overflow: hidden; }
.idea { font-size: 18px; color: #44464F; margin-top: 6px; white-space: nowrap; overflow: hidden; }
.num { color: #B4532F; }
.top { display: flex; align-items: center; justify-content: center; gap: 30px; height: 230px; }
.hero svg { display: block; filter: drop-shadow(0 6px 14px rgba(0,0,0,0.18)); }
.masks { display: flex; gap: 22px; }
.mask { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.mask svg { filter: drop-shadow(0 2px 4px rgba(0,0,0,0.18)); }
.caption { font-size: 13px; color: #44464F; white-space: nowrap; }
.section { font-size: 14px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase; color: #75777F;
  text-align: center; margin: 14px 0 10px; }
.phones { display: flex; gap: 20px; justify-content: center; }
.phone { position: relative; width: 360px; height: 740px; border-radius: 34px; overflow: hidden;
  border: 6px solid #1B1B1F; }
.status { display: flex; justify-content: space-between; align-items: center; padding: 12px 22px 0; font-size: 14px;
  font-weight: 600; }
.widget { padding: 56px 24px 0; }
.widget .big { font-size: 64px; font-weight: 300; line-height: 1; }
.widget .date { font-size: 16px; margin-top: 8px; font-weight: 500; }
.grid { position: absolute; left: 0; right: 0; bottom: 190px; display: grid; grid-template-columns: repeat(4, 1fr);
  row-gap: 18px; padding: 0 10px; }
.dock { position: absolute; left: 0; right: 0; bottom: 104px; display: grid; grid-template-columns: repeat(4, 1fr);
  padding: 0 10px; }
.dock .lbl { display: none; }
.app { display: flex; flex-direction: column; align-items: center; gap: 6px; min-width: 0; }
.app svg { display: block; }
.lbl { font-size: 12px; width: 76px; text-align: center; white-space: nowrap; overflow: hidden;
  text-overflow: ellipsis; }
.search { position: absolute; left: 24px; right: 24px; bottom: 36px; height: 48px; border-radius: 24px;
  display: flex; align-items: center; padding-left: 18px; }
.navbar { position: absolute; left: 50%; bottom: 12px; width: 110px; height: 4px; margin-left: -55px;
  border-radius: 2px; opacity: 0.6; }
.themes { display: flex; gap: 20px; justify-content: center; }
.themed { width: 360px; border-radius: 22px; padding: 14px 6px 16px; }
.tlabel { font-size: 13px; font-weight: 600; text-align: center; margin-bottom: 12px; }
.trow { display: grid; grid-template-columns: repeat(4, 1fr); }
.themed .lbl { width: 82px; }
"""


def column(i, c):
    hero = masked_icon(concept_layers(c), "squircle", 200)
    masks = "".join(
        f'<div class="mask">{masked_icon(concept_layers(c), m, 96)}<div class="caption">{m}</div></div>'
        for m in MASKS
    )
    return (
        f'<div class="col" id="{c["id"]}">'
        f'<div class="head"><div class="name"><span class="num">{i}</span> · {c["name"]}</div>'
        f'<div class="idea">{c["idea"]}</div></div>'
        f'<div class="top"><div class="hero">{hero}</div><div><div class="masks">{masks}</div>'
        f'<div class="caption" style="text-align:center;margin-top:10px">launcher masks · 48 dp shown at 2×</div>'
        f"</div></div>"
        f'<div class="section">Home screen · 48 dp · light and dark wallpaper</div>'
        f'<div class="phones">{home_screen(c, False)}{home_screen(c, True)}</div>'
        f'<div class="section">Themed (monochrome) icon</div>'
        f'<div class="themes">{themed_strip(c, "light")}{themed_strip(c, "dark")}</div>'
        f"</div>"
    )


def board_html():
    cols = "".join(column(i + 1, c) for i, c in enumerate(CONCEPTS))
    return (
        f"<!doctype html><html><head><meta charset='utf-8'><style>{CSS}</style></head><body>"
        f'<div class="board"><div class="title">Word of the World · logo concepts</div>'
        f'<div class="subtitle">Task #334 · three directions to pick from · hand-drawn vector paths in the app palette '
        f"(green, slate-indigo, terracotta) · Android adaptive icon with a monochrome layer for themed icons</div>"
        f'<div class="cols">{cols}</div></div></body></html>'
    )


# ---------------------------------------------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------------------------------------------
SAFE_CHECK_JS = """
async ([src, safe]) => {
  const img = new Image();
  img.src = src;
  await img.decode();
  const n = 432, k = n / 108;
  const cv = document.createElement('canvas'); cv.width = n; cv.height = n;
  const ctx = cv.getContext('2d'); ctx.drawImage(img, 0, 0, n, n);
  const d = ctx.getImageData(0, 0, n, n).data;
  let worst = 0;
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
    if (d[(y * n + x) * 4 + 3] > 8) {
      const r = Math.hypot((x + 0.5) / k - 54, (y + 0.5) / k - 54);
      if (r > worst) worst = r;
    }
  }
  return worst;
}
"""

OVERFLOW_JS = """
() => [...document.querySelectorAll('.name, .idea, .caption')]
  .filter(e => e.scrollWidth > e.clientWidth + 1).map(e => e.textContent)
  .concat([...document.querySelectorAll('.col, .phone, .themed')]
    .filter(e => { const r = e.getBoundingClientRect(); return r.left < 0 || r.right > 2400; })
    .map(e => 'box past the board edge: ' + (e.id || e.className)))
"""


def main():
    from playwright.sync_api import sync_playwright

    for c in CONCEPTS:
        d = OUT / c["id"]
        d.mkdir(parents=True, exist_ok=True)
        name = c["name"]
        _clip_counter[0] = 0
        (d / "logo.svg").write_text(svg_doc(_svg_background(c["bg"], "bg") + _svg_shapes(c["fg"]), size=512) + "\n")
        (d / "layer_background.svg").write_text(svg_doc(_svg_background(c["bg"], "bg"), size=108) + "\n")
        (d / "layer_foreground.svg").write_text(svg_doc(_svg_shapes(c["fg"]), size=108) + "\n")
        (d / "layer_monochrome.svg").write_text(svg_doc(_svg_shapes(c["mono"], colour="#000000"), size=108) + "\n")
        (d / "ic_launcher_background.xml").write_text(vd_background(c["bg"], f"{name}: adaptive icon background"))
        (d / "ic_launcher_foreground.xml").write_text(
            vd_layer(c["fg"], f"{name}: adaptive icon foreground, inside the 66dp safe zone of the 108dp canvas")
        )
        (d / "ic_launcher_monochrome.xml").write_text(
            vd_layer(c["mono"], f"{name}: monochrome layer for themed icons (tinted by the system)")
        )

    html = board_html()
    (OUT / "tools" / "board.html").write_text(html)

    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(viewport={"width": 2400, "height": 1200}, device_scale_factor=1)
        page.set_content(html)
        problems = page.evaluate(OVERFLOW_JS)
        if problems:
            raise SystemExit(f"text overflows its box: {problems}")
        for c in CONCEPTS:
            for layer in ("layer_foreground.svg", "layer_monochrome.svg"):
                src = "data:image/svg+xml;base64," + base64.b64encode((OUT / c["id"] / layer).read_bytes()).decode()
                worst = page.evaluate(SAFE_CHECK_JS, [src, SAFE_RADIUS])
                status = "ok" if worst <= SAFE_RADIUS else "OUTSIDE SAFE ZONE"
                print(f"{c['id']}/{layer}: furthest ink {worst:.1f} dp from centre (limit {SAFE_RADIUS}) {status}")
                if worst > SAFE_RADIUS:
                    raise SystemExit(1)
        page.screenshot(path=str(OUT / "board.png"), full_page=True)

        hi = browser.new_page(viewport={"width": 2400, "height": 1200}, device_scale_factor=2)
        hi.set_content(html)
        for c in CONCEPTS:
            hi.locator(f"#{c['id']}").screenshot(path=str(OUT / c["id"] / "mock.png"))
        browser.close()
    print("wrote", OUT / "board.png")


if __name__ == "__main__":
    main()
