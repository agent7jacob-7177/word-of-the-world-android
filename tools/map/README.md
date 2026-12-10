# Map Asset Builder

## Source

- **URL**: https://github.com/nvkelso/natural-earth-vector/blob/master/geojson/ne_110m_admin_0_countries.geojson
- **Dataset**: Natural Earth 1:110m Admin 0 Countries
- **License**: Public Domain (see https://www.naturalearthdata.com/about/terms-of-use/)

## How to Rebuild

```bash
# 1. Download the GeoJSON
mkdir -p /tmp/ne
curl -sL -o /tmp/ne/countries.geojson \
  https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_110m_admin_0_countries.geojson

# 2. Run the builder
python3 tools/map/build_map.py /tmp/ne/countries.geojson shared/src/commonMain/composeResources/files/map/countries.json
```

## Output

`shared/src/commonMain/composeResources/files/map/countries.json` — compact JSON with:

| Field        | Description                                  |
|-------------|----------------------------------------------|
| `source`    | Attribution string                           |
| `version`   | VERSION property from GeoJSON (if present)   |
| `countries` | Map of ISO2 code → {name, centroid, polygons} |

Each country has a single simplified outer-ring polygon (largest ring by point count).

## Dependencies

- Python 3.10+
- shapely
