#!/usr/bin/env python3
"""Draft word content from raw Wiktionary/Wikipedia data.

For each wordlist row that has a raw JSON file and no existing output word file
(or --force is given), build a prompt, POST to an LLM endpoint, parse the JSON
response, force-correct certain fields, validate against the schema, and write
the result to the output directory.

Usage:
    python3 tools/content/draft.py --wordlist FILE --raw DIR --out DIR
    python3 tools/content/draft.py --wordlist FILE --raw DIR --out DIR --ids A B C
    python3 tools/content/draft.py --wordlist FILE --raw DIR --out DIR --force
    python3 tools/content/draft.py --wordlist FILE --raw DIR --out DIR --renormalize
"""
from __future__ import annotations

import argparse
import csv
import json
import os
import re
import sys
import urllib.parse
import urllib.request

import jsonschema

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import content_rules  # noqa: E402

# ---------------------------------------------------------------------------
# Constants
# ---------------------------------------------------------------------------

SCHEMA = json.loads(
    open(os.path.join(os.path.dirname(__file__), "../../content/schema/word.schema.json"), encoding="utf-8").read()
)
EXAMPLE = json.loads(
    open(os.path.join(os.path.dirname(__file__), "../../content/schema/examples/komorebi-jpn.json"), encoding="utf-8").read()
)

COLUMNS = [
    "id", "word", "wiktionary_title", "wiktionary_language", "transliteration",
    "language", "iso639_3", "country_iso2", "continent", "script", "category",
    "why_interesting",
]

UA = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)"

SYSTEM_PROMPT = """You are a careful researcher writing word entries for a language-learning app.

RULES:
- Use ONLY facts stated in the provided sources (raw JSON and CSV row).
- Never invent dates, numbers, people, or etymologies.
- If the sources don't support something, leave it out (use null or shorter text).
- The culture section must be 200–900 characters, respectful, no stereotypes or exoticising.
- Each fact must be 2–4 facts total, copied in substance from a source, with its source_url.
- Write in plain English for a curious general reader.
- culture: only claims the sources make (about the word, the concept, or the language and where it is spoken). No generalisations such as "deeply rooted", "often used in poetry" unless a source says so.
- example: only a short usage example shown in the Wiktionary entry that is NOT a dated quotation from a book, song or article (those are copyrighted); otherwise null.
- etymology: one stage per step the Wiktionary etymology actually describes; era is "unknown" unless the source names a period.
- etymology order: oldest stage first, the modern word last. Wiktionary writes it the other way round ("from Old Danish X, from Old Norse Y" means Y is older).
- etymology form: the word only, without its language name; note: never the same text on two stages. Give the Latin transliteration in brackets after a form in a historic script.
- speakers_approx: a number such as "about 5.5 million" or "350,000", for all speakers of the language; "unknown" if the sources give only a percentage, a share or one country.

Output ONLY a valid JSON object matching the schema. No markdown fences, no explanation."""


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

def post_json(url: str, payload: dict) -> dict:
    """POST JSON payload and return the parsed response body."""
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=data,
        headers={
            "Content-Type": "application/json",
            "User-Agent": UA,
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=300) as resp:
        return json.loads(resp.read().decode("utf-8"))


def parse_llm_json(text: str) -> dict | None:
    """Strip markdown fences and parse JSON from LLM output."""
    text = text.strip()
    # Strip ```json ... ``` or ``` ... ```
    m = re.search(r"```(?:json)?\s*\n(.*?)```", text, re.DOTALL)
    if m:
        text = m.group(1).strip()
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        return None


_MAP_PATH = os.path.join(os.path.dirname(__file__), "../../shared/src/commonMain/composeResources/files/map/countries.json")
# Countries too small for the 1:110m map: (lon, lat, name)
_SMALL_COUNTRIES = {
    "CW": (-68.99, 12.17, "Curaçao"), "HK": (114.17, 22.32, "Hong Kong"), "MT": (14.38, 35.94, "Malta"),
    "MU": (57.55, -20.28, "Mauritius"), "MV": (73.22, 3.20, "Maldives"), "SC": (55.49, -4.68, "Seychelles"),
    "TO": (-175.20, -21.18, "Tonga"), "WS": (-172.10, -13.76, "Samoa"), "SG": (103.82, 1.35, "Singapore"),
    "FM": (158.16, 6.92, "Micronesia"), "KI": (173.00, 1.42, "Kiribati"), "MH": (171.38, 7.09, "Marshall Islands"),
    "NU": (-169.87, -19.05, "Niue"), "PF": (-149.43, -17.65, "French Polynesia"), "PW": (134.58, 7.51, "Palau"),
}
# Map centroids that are wrong: Fiji straddles 180°, so the map's averaged centroid (163.9) lands near Vanuatu.
_CENTROID_FIXES = {"FJ": (178.0, -18.1)}
_MAP_CACHE: dict | None = None


def _map() -> dict:
    global _MAP_CACHE
    if _MAP_CACHE is None:
        try:
            with open(_MAP_PATH, encoding="utf-8") as f:
                _MAP_CACHE = json.load(f).get("countries", {})
        except OSError:
            _MAP_CACHE = {}
    return _MAP_CACHE


def _centroid(iso2: str) -> tuple[float, float] | None:
    if iso2 in _CENTROID_FIXES:
        return _CENTROID_FIXES[iso2]
    c = _map().get(iso2)
    if c and c.get("centroid"):
        return float(c["centroid"][0]), float(c["centroid"][1])
    if iso2 in _SMALL_COUNTRIES:
        return _SMALL_COUNTRIES[iso2][0], _SMALL_COUNTRIES[iso2][1]
    return None


def _country_name(iso2: str) -> str | None:
    c = _map().get(iso2)
    if c:
        return c.get("name")
    return _SMALL_COUNTRIES.get(iso2, (0, 0, None))[2]


def _url_key(url: str) -> str:
    """Spelling-insensitive key for a wiki URL: percent-decoded, underscores as spaces."""
    return urllib.parse.unquote(url.strip()).replace("_", " ")


def build_sources(raw: dict, row: dict) -> list[dict]:
    """Sources come from the raw file only (Wiktionary entry + Wikipedia language and word articles)."""
    sources, seen = [], set()
    candidates = [
        (raw.get("wiktionary") or {}, f"Wiktionary — {row['word']}"),
        (raw.get("wikipedia_language") or {}, None),
        (raw.get("wikipedia_word") or {}, None),
    ]
    for src, title in candidates:
        url = src.get("url")
        if not url or url in seen:
            continue
        seen.add(url)
        sources.append({
            "title": title or f"Wikipedia — {src.get('title', '')}",
            "url": url,
            "license": "CC BY-SA 4.0",
            "revid": int(src.get("revid") or 0),
        })
    return sources


def force_fields(word_data: dict, raw: dict, row: dict, model: str = "unknown") -> dict:
    """Force-correct fields that must come from data, not the model."""
    # Top-level forced fields
    word_data["id"] = row["id"]
    word_data["word"] = row["word"]
    word_data["transliteration"] = row["transliteration"]
    word_data["ipa"] = None
    if not isinstance(word_data.get("language"), dict):
        word_data["language"] = {}
    word_data["language"]["iso639_3"] = row["iso639_3"]
    word_data["continent"] = row["continent"]
    word_data["category"] = row["category"]

    sources = build_sources(raw, row)
    word_data["sources"] = sources
    # Facts may only cite these sources; drop facts that cite anything else (validation then
    # enforces the 2-4 count, so a draft with too few grounded facts is retried or skipped).
    # The model often writes a source URL in its canonical form ("Spanish_language" for "Spanish language",
    # or percent-encoded); map those spellings back to the exact source URL instead of dropping the fact.
    urls = {_url_key(s["url"]): s["url"] for s in sources}
    facts = word_data.get("facts") if isinstance(word_data.get("facts"), list) else []
    kept = []
    for f in facts:
        if isinstance(f, dict) and isinstance(f.get("source_url"), str) and _url_key(f["source_url"]) in urls:
            f["source_url"] = urls[_url_key(f["source_url"])]
            kept.append(f)
    word_data["facts"] = kept

    # Regions: coordinates come from the bundled map (country centroid), never the model.
    regions = word_data.get("regions") if isinstance(word_data.get("regions"), list) else []
    if not regions:
        regions = [{"country_iso2": row["country_iso2"], "name": row["country_iso2"]}]
    for reg in regions:
        if not isinstance(reg, dict):
            continue
        iso2 = str(reg.get("country_iso2") or row["country_iso2"]).upper()
        reg["country_iso2"] = iso2
        lonlat = _centroid(iso2)
        if lonlat:
            reg["lon"], reg["lat"] = lonlat
        if not reg.get("name"):
            reg["name"] = _country_name(iso2) or iso2
    regions = [r for r in regions if isinstance(r, dict) and _centroid(r["country_iso2"])]
    # The list row's country is the editor's choice: it is always present, and first.
    home = row["country_iso2"].upper()
    home_c = _centroid(home)
    if home_c and not any(r["country_iso2"] == home for r in regions):
        lon, lat = home_c
        regions.insert(0, {"country_iso2": home, "name": _country_name(home) or home, "lat": lat, "lon": lon})
    word_data["regions"] = regions

    # Review
    word_data["review"] = {
        "status": "draft",
        "drafted_by": f"draft:{model}",
        "checked_by": None,
        "approved_by": None,
        "flags": [],
    }

    # IPA: first raw IPA or null
    if not word_data.get("ipa"):
        ipa_list = raw.get("wiktionary", {}).get("ipa", [])
        if ipa_list and isinstance(ipa_list, list) and len(ipa_list) > 0:
            word_data["ipa"] = ipa_list[0]

    # Order, scripts, notes, eras and speaker count follow docs/CONTENT_FORMAT.md, whatever the model wrote.
    return content_rules.normalize_word(word_data, raw)


def renormalize(rows: list[dict], raw_dir: str, out_dir: str) -> None:
    """Apply the content rules to words already drafted, without calling the model.

    A changed word goes back to "draft" so that it is checked and approved again.
    """
    for row in rows:
        raw_path = os.path.join(raw_dir, f"{row['id']}.json")
        out_path = os.path.join(out_dir, f"{row['id']}.json")
        if not (os.path.isfile(raw_path) and os.path.isfile(out_path)):
            continue
        with open(raw_path, encoding="utf-8") as f:
            raw = json.load(f)
        with open(out_path, encoding="utf-8") as f:
            before = f.read()
        data = content_rules.normalize_word(json.loads(before), raw)
        if data == json.loads(before):
            continue
        data["review"]["status"] = "draft"
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
        print(f"RENORMALIZED {row['id']}")


def validate_word(data: dict, schema: dict) -> list[str]:
    """Validate against schema plus custom rule: fact source_url in sources."""
    errors = []
    # Schema validation
    validator = jsonschema.Draft202012Validator(schema)
    for err in validator.iter_errors(data):
        errors.append(f"{err.json_path}: {err.message}")

    # Custom: every fact source_url must be in sources[].url
    sources_urls = {s.get("url", "") for s in data.get("sources", [])}
    for i, fact in enumerate(data.get("facts", [])):
        fu = fact.get("source_url", "")
        if fu and fu not in sources_urls:
            errors.append(f"fact[{i}].source_url {fu!r} not in sources URLs")

    return errors + content_rules.problems(data)


def build_prompt(row: dict, raw: dict, example: dict) -> str:
    """Build the LLM prompt."""
    raw_json = json.dumps(raw, indent=2, ensure_ascii=False)
    csv_str = ", ".join(f"{k}={row[k]}" for k in COLUMNS if k in row)
    example_json = json.dumps(example, indent=2, ensure_ascii=False)

    return f"""{SYSTEM_PROMPT}

Here is the raw data for the word:

RAW JSON:
{raw_json}

CSV ROW:
{csv_str}

Allowed source URLs (every fact's source_url must be exactly one of these):
{chr(10).join(s["url"] for s in build_sources(raw, row))}

Format sample (do NOT copy this content; use only the raw data above):
{example_json}

Output the JSON object for this word."""


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------

def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="Draft word content from raw data.")
    parser.add_argument("--wordlist", required=True, help="Path to wordlist CSV")
    parser.add_argument("--raw", required=True, help="Directory containing raw JSON files")
    parser.add_argument("--out", required=True, help="Output directory for word JSON files")
    parser.add_argument("--ids", nargs="+", help="Only process these IDs")
    parser.add_argument("--force", action="store_true", help="Overwrite existing output files")
    parser.add_argument("--renormalize", action="store_true",
                        help="Only apply the content rules to existing word files; no model calls")
    parser.add_argument("--endpoint", default="http://localhost:8336/v1", help="LLM API endpoint base URL")
    parser.add_argument("--model", default="qwen3.6-35b-a3b", help="Model name for the request")
    parser.add_argument("--attempts", type=int, default=2, help="Model attempts per word (retries see the errors)")
    args = parser.parse_args(argv)

    # Load wordlist
    with open(args.wordlist, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        rows = list(reader)

    # Filter by --ids if given
    if args.ids:
        id_set = set(args.ids)
        rows = [r for r in rows if r["id"] in id_set]

    os.makedirs(args.out, exist_ok=True)

    if args.renormalize:
        renormalize(rows, args.raw, args.out)
        return 0

    model_name = args.model
    endpoint_url = f"{args.endpoint}/chat/completions"

    for row in rows:
        wid = row["id"]
        raw_path = os.path.join(args.raw, f"{wid}.json")
        out_path = os.path.join(args.out, f"{wid}.json")

        # Skip if no raw file
        if not os.path.isfile(raw_path):
            continue

        # Skip if output exists and --force not given
        if os.path.isfile(out_path) and not args.force:
            continue

        # Load raw
        with open(raw_path, encoding="utf-8") as f:
            raw = json.load(f)

        # Build prompt and POST
        prompt = build_prompt(row, raw, EXAMPLE)
        payload = {
            "model": model_name,
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": prompt},
            ],
            "temperature": 0.3,
            "max_tokens": 4000,
            "chat_template_kwargs": {"enable_thinking": False},
        }

        attempt = 0
        while attempt < args.attempts:
            try:
                resp = post_json(endpoint_url, payload)
                # Extract content from response
                try:
                    content = resp["choices"][0]["message"]["content"]
                except (KeyError, IndexError, TypeError):
                    content = json.dumps(resp)

                data = parse_llm_json(content)
                if data is None:
                    attempt += 1
                    continue

                # Force-correct fields
                data = force_fields(data, raw, row, model_name)

                # Validate
                errs = validate_word(data, SCHEMA)
                if not errs:
                    # Write
                    with open(out_path, "w", encoding="utf-8") as f:
                        json.dump(data, f, indent=2, ensure_ascii=False)
                    print(f"DRAFT {wid}")
                    break

                if attempt < args.attempts - 1:
                    # Retry with error appended
                    err_str = "; ".join(errs)
                    payload["messages"].append({"role": "assistant", "content": content})
                    hint = ""
                    if "facts" in err_str:
                        hint = (" You need 2-4 facts, each with source_url exactly one of the allowed source URLs;"
                                " the Wikipedia language article is an allowed source for facts about the language.")
                    payload["messages"].append({"role": "user", "content": f"Validation errors: {err_str}.{hint} Output the corrected complete JSON object only."})
                    attempt += 1
                    continue

                # Second attempt also failed
                err_str = "; ".join(errs)
                print(f"SKIP {wid}: {err_str}")
                break

            except Exception as e:
                print(f"SKIP {wid}: network error: {e}")
                break

    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
