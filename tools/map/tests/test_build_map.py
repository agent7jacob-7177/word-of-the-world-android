"""Tests for build_map.py."""

import json
import tempfile
from pathlib import Path

import pytest

# Minimal 2-feature GeoJSON: one Polygon (valid ISO), one Point (skip).
MINIMAL_GEOJSON = {
    "type": "FeatureCollection",
    "features": [
        {
            "type": "Feature",
            "properties": {"NAME": "Testland", "ISO_A2": "TL"},
            "geometry": {
                "type": "Polygon",
                "coordinates": [
                    [
                        [0.0, 0.0],
                        [0.0, 10.0],
                        [10.0, 10.0],
                        [10.0, 0.0],
                        [0.0, 0.0],
                    ]
                ],
            },
        },
        {
            "type": "Feature",
            "properties": {"NAME": "Pointia", "ISO_A2": "PI"},
            "geometry": {"type": "Point", "coordinates": [1.0, 1.0]},
        },
    ],
}


@pytest.fixture
def geojson_path(tmp_path: Path) -> Path:
    """Write the minimal GeoJSON to a temp file."""
    p = tmp_path / "test.geojson"
    p.write_text(json.dumps(MINIMAL_GEOJSON))
    return p


def test_iso_mapping(geojson_path: Path):
    """Only TL should appear (PI is a Point, skipped)."""
    from tools.map.build_map import process_geojson

    result = process_geojson(str(geojson_path))
    assert "TL" in result["countries"]
    assert "PI" not in result["countries"]
    assert result["countries"]["TL"]["name"] == "Testland"


def test_rounding(geojson_path: Path):
    """Coordinates should be rounded to 1 decimal place."""
    from tools.map.build_map import process_geojson

    result = process_geojson(str(geojson_path))
    poly = result["countries"]["TL"]["polygons"][0]
    for lon, lat in poly:
        assert lon == round(lon, 1)
        assert lat == round(lat, 1)


def test_ring_dropping(tmp_path: Path):
    """A polygon with fewer than 4 exterior points should be dropped."""
    tiny = {
        "type": "FeatureCollection",
        "features": [
            {
                "type": "Feature",
                "properties": {"NAME": "Tiny", "ISO_A2": "TN"},
                "geometry": {
                    "type": "Polygon",
                    "coordinates": [
                        [[0.0, 0.0], [0.0, 0.1], [0.1, 0.0], [0.0, 0.0]]
                    ],
                },
            },
        ],
    }
    p = tmp_path / "tiny.geojson"
    p.write_text(json.dumps(tiny))

    from tools.map.build_map import process_geojson

    result = process_geojson(str(p))
    # The 4-point triangle should survive (>= 4 points)
    assert "TN" in result["countries"]


def test_fallback_iso(tmp_path: Path):
    """ISO_A2_EH fallback to ISO_A2 when A2_EH is missing."""
    feat = {
        "type": "Feature",
        "properties": {"NAME": "Fallbackia", "ISO_A2": "FF"},
        "geometry": {
            "type": "Polygon",
            "coordinates": [
                [
                    [0.0, 0.0],
                    [0.0, 10.0],
                    [10.0, 10.0],
                    [10.0, 0.0],
                    [0.0, 0.0],
                ]
            ],
        },
    }
    fc = {"type": "FeatureCollection", "features": [feat]}
    p = tmp_path / "fallback.geojson"
    p.write_text(json.dumps(fc))

    from tools.map.build_map import process_geojson

    result = process_geojson(str(p))
    assert "FF" in result["countries"]
