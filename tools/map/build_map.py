#!/usr/bin/env python3
"""Build shared/src/commonMain/composeResources/files/map/countries.json from a Natural Earth GeoJSON."""

import json
import sys
from pathlib import Path

try:
    from shapely.geometry import shape
    from shapely import LineString
except ImportError:
    print("shapely not installed", file=sys.stderr)
    sys.exit(1)


def resolve_iso(feature: dict) -> str | None:
    """Return ISO2 country code from properties."""
    props = feature.get("properties", {})
    code = props.get("ISO_A2_EH") or props.get("ISO_A2")
    if code is None or code == "-99":
        name = props.get("NAME", "")
        if name in ("France", "Norway", "Kosovo"):
            return {"France": "FR", "Norway": "NO", "Kosovo": "XK"}[name]
        return None
    return str(code)


def simplify_ring(coords: list, tol: float = 0.15) -> list:
    """Simplify a closed ring with R-DP, round to 1 decimal, skip < 4 points."""
    if len(coords) < 4:
        return []
    ls = LineString(coords)
    simplified = ls.simplify(tolerance=tol, preserve_topology=True)
    if not simplified.is_valid:
        simplified = simplified.buffer(0)
    pts = list(simplified.coords)
    # round
    pts = [(round(c[0], 1), round(c[1], 1)) for c in pts]
    # unique consecutive
    if len(pts) >= 2:
        unique = [pts[0]]
        for c in pts[1:]:
            if c != unique[-1]:
                unique.append(c)
        pts = unique
    return pts if len(pts) >= 4 else []


def extract_rings(geom):
    """Extract exterior rings from a geometry (Polygon or MultiPolygon)."""
    rings = []
    if geom.geom_type == "Polygon":
        exterior = list(geom.exterior.coords)
        r = simplify_ring(exterior)
        if r:
            rings.append(r)
    elif geom.geom_type == "MultiPolygon":
        for part in geom.geoms:
            if part.geom_type == "Polygon":
                exterior = list(part.exterior.coords)
                r = simplify_ring(exterior)
                if r:
                    rings.append(r)
            elif part.geom_type == "MultiPolygon":
                for sub in part.geoms:
                    exterior = list(sub.exterior.coords)
                    r = simplify_ring(exterior)
                    if r:
                        rings.append(r)
    return rings


def process_geojson(path: str) -> dict:
    with open(path) as f:
        data = json.load(f)

    # Extract features list
    if isinstance(data, dict):
        raw_features = data.get("features", [])
        # Try to grab version from top-level properties
        version = data.get("properties", {}).get("VERSION", "")
        if not version:
            version = data.get("properties", {}).get("version", "")
    elif isinstance(data, list):
        raw_features = data
        version = ""
    else:
        raw_features = []
        version = ""

    countries = {}

    for feat in raw_features:
        if not isinstance(feat, dict):
            continue
        geom = feat.get("geometry")
        if geom is None:
            continue

        iso = resolve_iso(feat)
        if iso is None:
            continue

        try:
            geo = shape(geom)
        except Exception:
            continue

        if not geo.is_valid:
            geo = geo.buffer(0)

        if geo.geom_type in ("Polygon", "MultiPolygon"):
            rings = extract_rings(geo)
            if not rings:
                continue
            # keep every landmass (Alaska, Hawaii, archipelagos), largest first
            rings.sort(key=len, reverse=True)
            centroid = geo.centroid
            countries[iso] = {
                "name": feat.get("properties", {}).get("NAME", iso),
                "centroid": [round(centroid.x, 1), round(centroid.y, 1)],
                "polygons": [r for r in rings if len(r) >= 4],
            }
        # LineString/Point — skip

    result = {
        "source": "Natural Earth 1:110m Admin 0 – Countries (public domain)",
        "version": version,
        "countries": countries,
    }
    return result


def main():
    if len(sys.argv) < 3:
        print(f"Usage: {sys.argv[0]} <input.geojson> <output.json>", file=sys.stderr)
        sys.exit(1)
    input_path = sys.argv[1]
    output_path = sys.argv[2]
    result = process_geojson(input_path)
    out = Path(output_path)
    out.parent.mkdir(parents=True, exist_ok=True)
    with open(out, "w") as f:
        json.dump(result, f, separators=(",", ":"))
    print(f"Wrote {len(result['countries'])} countries to {output_path}")


if __name__ == "__main__":
    main()
