#!/usr/bin/env python3
"""Fact-check word files using an LLM API.

Usage:
    factcheck.py --raw content/raw --words content/words --out content/review
        [--ids <id> ...] [--endpoint http://localhost:8338/v1]
        [--model qwen3.6-35b-a3b]

For each word file with review.status "draft", splits the content into
claims and sends them to the model for verification.

Outputs:
    content/review/<id>.json  -- model verification results
    <word>.json               -- updated with review fields
"""

from __future__ import annotations

import argparse
import json
import re
import pathlib
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from typing import Any

import jsonschema
import referencing

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import content_rules  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
SCHEMA_DIR = ROOT / "content" / "schema"

USER_AGENT = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)"


# ── Schema helpers ──────────────────────────────────────────────────────


def _load_json(path: pathlib.Path) -> dict:
    """Load a JSON file."""
    return json.loads(path.read_text(encoding="utf-8"))


def _make_registry() -> referencing.Registry:
    """Build a jsonschema registry with the project schemas."""
    word_schema = _load_json(SCHEMA_DIR / "word.schema.json")
    pack_schema = _load_json(SCHEMA_DIR / "pack.schema.json")
    return (
        referencing.Registry()
        .with_resource(
            "content/schema/word.schema.json",
            referencing.Resource.from_contents(word_schema),
        )
        .with_resource(
            "content/schema/pack.schema.json",
            referencing.Resource.from_contents(pack_schema),
        )
    )


REGISTRY = _make_registry()
WORD_SCHEMA = _load_json(SCHEMA_DIR / "word.schema.json")
WORD_VALIDATOR = jsonschema.Draft202012Validator(WORD_SCHEMA, registry=REGISTRY)


# ── Claim splitting ─────────────────────────────────────────────────────


_SENTENCE_END = re.compile(r"(?<=[.!?])\s+(?=[\"'“(]?[A-Z0-9\u00C0-\uFFFF])")


def _sentences(text: str) -> list[str]:
    """Split prose into sentences without breaking decimals ("2.8 million") or abbreviations ("c. 1900")."""
    out: list[str] = []
    for para in text.split("\n"):
        for s in _SENTENCE_END.split(para.strip()):
            s = s.strip().rstrip(".").strip()
            if s:
                out.append(s)
    return out


def _split_claims(data: dict) -> list[tuple[int, str, str]]:
    """Split a word dict into numbered (index, field, text) claims.

    Returns a list of (n, field, text) tuples.
    """
    claims: list[tuple[int, str, str]] = []

    # 1. meaning
    if data.get("meaning"):
        claims.append((len(claims) + 1, "meaning", data["meaning"]))

    # 2. literal_meaning
    if data.get("literal_meaning"):
        claims.append((len(claims) + 1, "literal_meaning", data["literal_meaning"]))

    # 3. each etymology stage
    for stage in data.get("etymology", []):
        note = stage.get("note", "")
        if note:
            claims.append((len(claims) + 1, f"etymology[{stage['stage']}].note", note))

    # 4. culture split into sentences
    culture = data.get("culture", "")
    if culture:
        sentences = _sentences(culture)
        for s in sentences:
            claims.append((len(claims) + 1, "culture", s))

    # 5. each fact
    for fact in data.get("facts", []):
        text = fact.get("text", "")
        if text:
            claims.append((len(claims) + 1, "facts", text))

    # 6. language.family_path
    lang = data.get("language", {})
    for i, branch in enumerate(lang.get("family_path", [])):
        claims.append((len(claims) + 1, f"language.family_path[{i}]", branch))

    # 7. speakers_approx ("unknown" claims nothing)
    if lang.get("speakers_approx") not in (None, "", content_rules.SPEAKERS_UNKNOWN):
        claims.append((len(claims) + 1, "language.speakers_approx", lang["speakers_approx"]))

    # 8. regions names
    for region in data.get("regions", []):
        name = region.get("name", "")
        if name:
            claims.append((len(claims) + 1, "regions", name))

    return claims


# ── LLM API ─────────────────────────────────────────────────────────────


def _http_post(
    endpoint: str,
    payload: dict,
    model: str,
    timeout: int = 120,
) -> dict:
    """POST JSON to an OpenAI-compatible /chat/completions endpoint."""
    data = json.dumps(payload).encode("utf-8")
    url = endpoint.rstrip("/")
    if not url.endswith("/chat/completions"):
        url += "/chat/completions"
    req = urllib.request.Request(
        url,
        data=data,
        headers={
            "Content-Type": "application/json",
            "User-Agent": USER_AGENT,
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.URLError as exc:
        raise RuntimeError(f"HTTP error: {exc}") from exc


def _build_prompt(raw_text: str, claims: list[tuple[int, str, str]]) -> str:
    """Build the system/user prompt text for the LLM."""
    lines = [
        "You are a fact-checker. For each numbered claim below, determine if",
        "it is supported by the raw source text, unsupported, or unclear.",
        "",
        "Return a JSON object matching this schema:",
        '{ "claims": [ { "n": <number>, "verdict": "supported"|"unsupported"|"unclear", "evidence": "<quoted evidence from raw text, ≤ 160 chars>" } ] }',
        "",
        "Rules:",
        "- verdict must be one of: supported, unsupported, unclear",
        "- evidence must be a direct quote from the raw text, max 160 characters",
        "- if no direct quote exists for evidence, use a short summary",
        "",
        "=== RAW SOURCE TEXT ===",
        raw_text,
        "",
        "=== CLAIMS TO CHECK ===",
    ]
    for n, field, text in claims:
        lines.append(f"  {n}. [{field}] {text}")
    lines.append("")
    return "\n".join(lines)


def _send_check(
    raw_text: str,
    claims: list[tuple[int, str, str]],
    endpoint: str,
    model: str,
) -> list[dict]:
    """Send claims to the model and return parsed results.

    Retries once if the model returns malformed JSON, then raises.
    """
    prompt = _build_prompt(raw_text, claims)
    payload = {
        "model": model,
        "temperature": 0,
        "messages": [
            {"role": "system", "content": "You are a fact-checker. Respond with valid JSON only."},
            {"role": "user", "content": prompt},
        ],
        "chat_template_kwargs": {"enable_thinking": False},
    }
    # Check if the endpoint supports response_format
    try:
        payload["response_format"] = {"type": "json_object"}
        resp = _http_post(endpoint, payload, model)
    except (RuntimeError, KeyError):
        del payload["response_format"]
        resp = _http_post(endpoint, payload, model)

    content = resp.get("choices", [{}])[0].get("message", {}).get("content", "{}")
    try:
        return json.loads(content)
    except (json.JSONDecodeError, ValueError):
        # Retry once with a simpler prompt
        payload2 = dict(payload)
        payload2["messages"] = [
            {"role": "system", "content": "Respond with valid JSON only. No extra text."},
            {"role": "user", "content": f"Check these claims and return JSON: {raw_text[:500]}"},
        ]
        if "response_format" in payload2:
            del payload2["response_format"]
        resp = _http_post(endpoint, payload2, model)
        content = resp.get("choices", [{}])[0].get("message", {}).get("content", "{}")
        try:
            return json.loads(content)
        except (json.JSONDecodeError, ValueError):
            raise RuntimeError(f"Model returned malformed JSON on retry: {content[:200]}")


# ── Main logic ──────────────────────────────────────────────────────────


def _process_word(
    word_path: pathlib.Path,
    raw_dir: pathlib.Path,
    out_dir: pathlib.Path,
    endpoint: str,
    model: str,
) -> None:
    """Process a single word file: claim-split, check, write outputs."""
    data = _load_json(word_path)
    review = data.get("review", {})
    if review.get("status") != "draft":
        return

    word_id = data["id"]

    # Load raw file
    raw_path = raw_dir / f"{word_id}.json"
    if not raw_path.exists():
        print(f"WARNING: no raw file for {word_id}", file=sys.stderr)
        return
    raw_data = _load_json(raw_path)
    raw_text = json.dumps(raw_data, ensure_ascii=False, indent=2)

    # Split into claims
    claims = _split_claims(data)
    if not claims:
        return

    # Send to model
    result = _send_check(raw_text, claims, endpoint, model)
    claim_results = result.get("claims", [])

    # Build review record
    checked_at = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
    review_claims: list[dict] = []
    flags: list[str] = []
    unsupported_count = 0
    unclear_count = 0

    for idx, cr in enumerate(claim_results):
        n = cr.get("n", idx + 1)
        verdict = cr.get("verdict", "unclear")
        evidence = cr.get("evidence", "")[:160]

        # Determine which field this claim corresponds to
        field = claims[n - 1][1] if n <= len(claims) else "unknown"
        text = claims[n - 1][2] if n <= len(claims) else ""

        review_claims.append({
            "n": n,
            "field": field,
            "text": text,
            "verdict": verdict,
            "evidence": evidence,
        })

        if verdict == "unsupported":
            unsupported_count += 1
            claim_text = text[:80]
            flags.append(f"unsupported: {field}: {claim_text}")
        elif verdict == "unclear":
            unclear_count += 1

    review_record = {
        "id": word_id,
        "model": model,
        "checked_at": checked_at,
        "claims": review_claims,
        "unsupported": unsupported_count,
        "unclear": unclear_count,
    }

    # Write review file
    out_dir.mkdir(parents=True, exist_ok=True)
    review_path = out_dir / f"{word_id}.json"
    review_path.write_text(
        json.dumps(review_record, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    # Update word file
    data["review"]["checked_by"] = f"factcheck:{model}"
    if flags:
        # The order flag is set by draft.py from the source text; it is not a finding to overwrite.
        kept = [f for f in data["review"].get("flags", []) if f == content_rules.ORDER_VERIFIED]
        data["review"]["flags"] = kept + flags
    if unsupported_count == 0:
        data["review"]["status"] = "checked"
    # else leave as "draft"

    word_path.write_text(
        json.dumps(data, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    print(f"{word_id}: {len(claim_results)} claims, {unsupported_count} unsupported, {unclear_count} unclear")


def main() -> int:
    parser = argparse.ArgumentParser(description="Fact-check word files via LLM.")
    parser.add_argument("--raw", required=True, type=pathlib.Path, help="Raw files directory")
    parser.add_argument("--words", required=True, type=pathlib.Path, help="Word files directory")
    parser.add_argument("--out", required=True, type=pathlib.Path, help="Output review directory")
    parser.add_argument("--ids", nargs="*", default=None, help="Specific word IDs to process")
    parser.add_argument("--endpoint", default="http://localhost:8338/v1", help="API endpoint")
    parser.add_argument("--model", default="qwen3.6-35b-a3b", help="Model name")
    args = parser.parse_args()

    words_dir = args.words
    if not words_dir.is_dir():
        print(f"ERROR: words directory not found: {words_dir}", file=sys.stderr)
        return 1

    # Determine which files to process
    word_files: list[pathlib.Path] = []
    if args.ids:
        for wid in args.ids:
            wp = words_dir / f"{wid}.json"
            if wp.exists():
                word_files.append(wp)
            else:
                print(f"WARNING: word file not found: {wp}", file=sys.stderr)
    else:
        for wp in sorted(words_dir.glob("*.json")):
            word_files.append(wp)

    if not word_files:
        print("No word files to process.")
        return 0

    for wp in word_files:
        try:
            _process_word(wp, args.raw, args.out, args.endpoint, args.model)
        except Exception as exc:
            print(f"ERROR processing {wp.name}: {exc}", file=sys.stderr)

    return 0


if __name__ == "__main__":
    sys.exit(main())
