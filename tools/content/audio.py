#!/usr/bin/env python3
"""Bundle native pronunciation clips from Wikimedia Commons (pipeline step 7, see docs/CONTENT_FORMAT.md).

For each word of the pack it looks up candidate recordings (the word's en.wiktionary language section, the
native-language Wiktionary page, a Commons File-namespace search and conventional `<Code>-<word>.ogg` names), keeps
the files whose name states the word's language and is the word itself, picks the best licence
(CC0/public domain > CC BY > CC BY-SA, Lingua Libre first), downloads it, peak-normalises it, trims silence and
writes `<assets>/audio/<id>.ogg` (Ogg Opus 32 kbps mono). It then records `audio` in `content/words/<id>.json` and
writes `docs/audio/NOTICE.md` and `docs/audio/review.html`. Run build_pack.py afterwards.

Network: one request at a time, 1 s apart, descriptive User-Agent, every API response and download cached under
--cache, so a re-run is offline. Needs ffmpeg/ffprobe with libopus. The rules follow research task 335
(scripts/analyze.py), with one stricter check: a Lingua Libre name must be exactly `LL-Q… (xxx)-<speaker>-<word>`.

Usage:
    audio.py --pack shared/src/commonMain/composeResources/files/content/pack.json --words content/words \\
        --assets shared/src/commonMain/composeResources/files --docs docs/audio [--cache build/audio-cache] [--only ID ...]
"""
from __future__ import annotations

import argparse
import hashlib
import html
import json
import math
import pathlib
import re
import subprocess
import sys
import time
import unicodedata
import urllib.parse
import urllib.request
from typing import Any, Callable

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import content_rules  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
UA = "WordOfTheWorldContentBot/0.1 (https://github.com/agent7jacob-7177/word-of-the-world-android)"
AUDIO_EXT = r"(?:ogg|oga|wav|mp3|flac|opus|webm)"
PAUSE_S = 1.0

# Processing: peak to -1 dBFS, trim leading/trailing silence below -45 dB keeping 100 ms, Opus 32 kbps mono 48 kHz.
PEAK_DB = -1.0
SILENCE_DB = -45
KEEP_SILENCE_S = 0.1
BITRATE = "32k"
# Noisy sources whose hiss sits above SILENCE_DB: the part of the source (start, end in seconds) that holds the word,
# found from the level envelope; the usual trim then runs on that part.
SOURCE_WINDOW = {"kattumaram-tam": (1.9, 3.4)}
# A clip that keeps less than this share of its source length is flagged for a careful listen.
HEAVY_TRIM = 0.65
# Level of the first/last 30 ms, relative to the peak, above which a clip may start or end mid-sound.
EDGE_DB = -25

# ISO 639-3 (pack) -> codes used in file names: Lingua Libre "(xxx)" codes and 2/3-letter prefixes.
EQUIV3 = {"arb": ["ara", "arb"], "zsm": ["zsm", "msa", "may"], "swh": ["swh", "swa"], "pes": ["pes", "fas"],
          "fas": ["fas", "pes"], "cmn": ["cmn", "zho"], "yue": ["yue"], "ekk": ["ekk", "est"], "nob": ["nob", "nor"],
          "mao": ["mri", "mao"], "mri": ["mri", "mao"], "tgl": ["tgl", "fil"], "hbs": ["hbs", "hrv", "srp", "bos"],
          "que": ["que", "quz", "quy"], "uzb": ["uzb", "uzn"], "mon": ["mon", "khk"], "orm": ["orm", "gaz"],
          "kmr": ["kmr", "kur"], "gug": ["gug", "grn"], "iku": ["iku", "ike"], "pap": ["pap"],
          "oji": ["oji", "ojb", "ciw", "otw"], "nci": ["nci", "nah"], "aka": ["aka", "twi", "fat"]}
ISO1 = {"jpn": "ja", "cmn": "zh", "yue": "yue", "kor": "ko", "hin": "hi", "ben": "bn", "tam": "ta", "tel": "te",
        "mar": "mr", "guj": "gu", "kan": "kn", "mal": "ml", "urd": "ur", "arb": "ar", "heb": "he", "pes": "fa",
        "fas": "fa", "tur": "tr", "rus": "ru", "ukr": "uk", "pol": "pl", "ces": "cs", "slk": "sk", "ron": "ro",
        "bul": "bg", "hrv": "hr", "hbs": "sh", "bos": "bs", "ell": "el", "deu": "de", "nld": "nl", "dan": "da",
        "swe": "sv", "nob": "nb", "fin": "fi", "ekk": "et", "lit": "lt", "fra": "fr", "spa": "es", "por": "pt",
        "ita": "it", "cat": "ca", "eus": "eu", "glg": "gl", "isl": "is", "cym": "cy", "gle": "ga", "gla": "gd",
        "bre": "br", "cor": "kw", "fry": "fy", "mlt": "mt", "vie": "vi", "tha": "th", "ind": "id", "zsm": "ms",
        "tgl": "tl", "swh": "sw", "zul": "zu", "xho": "xh", "afr": "af", "amh": "am", "yor": "yo", "hau": "ha",
        "ibo": "ig", "khm": "km", "mya": "my", "sin": "si", "kat": "ka", "hye": "hy", "kaz": "kk", "uzb": "uz",
        "mon": "mn", "kir": "ky", "tuk": "tk", "mri": "mi", "mao": "mi", "smo": "sm", "ton": "to", "fij": "fj",
        "mlg": "mg", "som": "so", "orm": "om", "tir": "ti", "sna": "sn", "sot": "st", "tsn": "tn", "wol": "wo",
        "lin": "ln", "ewe": "ee", "aka": "ak", "bam": "bm", "kal": "kl", "iku": "iu", "oji": "oj", "nav": "nv",
        "que": "qu", "gug": "gn", "hat": "ht", "san": "sa", "bod": "bo", "lao": "lo", "pan": "pa", "asm": "as",
        "div": "dv", "jav": "jv", "sun": "su", "kmr": "ku", "sme": "se", "bis": "bi", "tpi": "tpi", "ceb": "ceb",
        "lkt": "lkt", "haw": "haw", "chr": "chr", "pap": "pap", "ilo": "ilo", "pam": "pam"}
# Wiktionaries worth checking for the native word (sizeable editions).
NATIVE_WIKT = {"fr", "de", "es", "pt", "it", "ru", "pl", "nl", "sv", "fi", "ja", "zh", "ko", "tr", "el", "cs",
               "ca", "hu", "uk", "vi", "id", "ms", "th", "hi", "ta", "te", "ml", "kn", "bn", "fa", "ar", "he",
               "lt", "et", "da", "nb", "is", "ga", "cy", "br", "eu", "gl", "ro", "bg", "hr", "sh", "sk", "ka",
               "hy", "kk", "uz", "mn", "ky", "af", "sw", "mg", "tl", "my", "km", "lo", "sa", "ur", "gu", "mr",
               "pa", "si", "oc", "li", "ku", "fy", "kw", "gd", "am", "zu", "yo", "jv", "su", "tk", "mi", "sm"}
REGIONS = {"por": ["br", "pt"], "spa": ["es", "mx", "ar", "la"], "fra": ["fr", "ca"], "deu": ["at", "ch"],
           "arb": [], "cmn": ["cn", "tw"], "nld": ["nl", "be"]}
IINFO_FILTER = "LicenseShortName|Artist|Attribution|AttributionRequired|Copyrighted|LicenseUrl|UsageTerms"

LICENCE_URLS = {"CC0": "https://creativecommons.org/publicdomain/zero/1.0/"}


# ── Word list ───────────────────────────────────────────────────────────────

def word_entry(word: dict) -> dict:
    """What the lookup needs from a pack word; the Wiktionary title and section come from its en.wiktionary source."""
    title, section = word["word"], word["language"]["name"]
    for s in word.get("sources", []):
        if "en.wiktionary.org/wiki/" in s["url"]:
            page, _, frag = urllib.parse.unquote(s["url"].split("/wiki/", 1)[1]).partition("#")
            title, section = page.replace("_", " "), (frag.replace("_", " ") or section)
            break
    return {"id": word["id"], "word": word["word"], "translit": word["transliteration"],
            "iso": word["language"]["iso639_3"], "lang": word["language"]["name"],
            "wikt_title": title, "wikt_lang": section}


# ── Network (cached) ────────────────────────────────────────────────────────

class Api:
    """MediaWiki API GETs, one at a time, cached as JSON. The cache key matches research-335's cache."""

    def __init__(self, cache: pathlib.Path, offline: bool = False):
        self.cache = cache
        self.offline = offline
        cache.mkdir(parents=True, exist_ok=True)

    def get(self, host: str, params: dict, tag: str) -> dict:
        params = dict(params, format="json", formatversion="2")
        key = hashlib.sha1((host + json.dumps(params, sort_keys=True, ensure_ascii=False)).encode()).hexdigest()
        path = self.cache / f"{tag}-{key[:16]}.json"
        if path.exists():
            return json.loads(path.read_text(encoding="utf-8"))
        if self.offline:
            return {"_error": "not cached (offline)"}
        url = f"https://{host}/w/api.php?" + urllib.parse.urlencode(params)
        data: dict = {"_error": "failed after retries"}
        for attempt in range(4):
            try:
                with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=30) as r:
                    data = json.load(r)
                break
            except Exception as e:  # noqa: BLE001
                if getattr(e, "code", None) == 404:
                    data = {"_error": str(e)}
                    break
                print("retry", url, e, file=sys.stderr)
                time.sleep(5 * (attempt + 1))
        time.sleep(PAUSE_S)
        if "_error" not in data:
            path.write_text(json.dumps({"_url": url, **data}, ensure_ascii=False), encoding="utf-8")
        return data

    def download(self, url: str, name: str) -> pathlib.Path:
        files = self.cache / "files"
        files.mkdir(exist_ok=True)
        ext = url.split("?")[0].rsplit(".", 1)[-1].lower()
        path = files / f"{name}-{hashlib.sha1(url.encode()).hexdigest()[:10]}.{ext}"
        if not path.exists():
            if self.offline:
                raise RuntimeError(f"not cached (offline): {url}")
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=60) as r:
                data = r.read()
            path.write_bytes(data)
            time.sleep(PAUSE_S)
        return path


# ── Candidate lookup ────────────────────────────────────────────────────────

FILE_RE = re.compile(r"([^|=\[\]{}\n<>]+?\." + AUDIO_EXT + r")\b", re.I)
NS_PREFIX = re.compile(
    r"^(?:File|Fichier|Datei|Archivo|Ficheiro|Plik|Файл|ファイル|Bestand|Arquivo|Image|Media|Fil):", re.I)


def files_in(text: str) -> list[str]:
    out: list[str] = []
    for m in FILE_RE.finditer(text):
        f = NS_PREFIX.sub("", m.group(1).strip()).strip()
        if f and f not in out and len(f) < 200:
            out.append(f)
    return out


def lang_section(wikitext: str, lang: str) -> str:
    parts = re.split(r"(?m)^==([^=].*?)==\s*$", wikitext)
    for i in range(1, len(parts), 2):
        if parts[i].strip() == lang:
            return parts[i + 1]
    return ""


def cap(f: str) -> str:
    return f[0].upper() + f[1:]


def probe_titles(w: dict) -> list[str]:
    """Conventional Commons names such as `De-Fernweh.ogg` and `Pt-br-saudade.wav`."""
    codes = []
    if ISO1.get(w["iso"]):
        codes.append(ISO1[w["iso"]])
    codes += EQUIV3.get(w["iso"], [w["iso"]])
    pre: list[str] = []
    for c in dict.fromkeys(codes):
        pre.append(c)
        pre += [f"{c}-{r}" for r in REGIONS.get(w["iso"], [])]
    out = []
    for word in dict.fromkeys([w["word"], w["wikt_title"]]):
        word = word.replace(" ", "_")
        for p in pre:
            for ext in ("ogg", "oga", "wav", "mp3", "flac"):
                out.append(cap(f"{p}-{word}.{ext}"))
    return out


def lookup(api: Api, w: dict) -> dict:
    """Candidate file names for one word from Wiktionary and the Commons search."""
    r: dict[str, Any] = {"id": w["id"]}
    p = api.get("en.wiktionary.org", {"action": "parse", "page": w["wikt_title"], "prop": "wikitext",
                                      "redirects": 1}, "enwikt")
    r["enwikt_files"] = files_in(lang_section(p.get("parse", {}).get("wikitext", ""), w["wikt_lang"]))
    code = ISO1.get(w["iso"])
    r["native_wikt"], r["native_files"] = None, []
    if code in NATIVE_WIKT:
        host = f"{code}.wiktionary.org" if code != "nb" else "no.wiktionary.org"
        p = api.get(host, {"action": "parse", "page": w["word"], "prop": "wikitext", "redirects": 1}, "natwikt")
        r["native_wikt"] = host
        r["native_files"] = files_in(p.get("parse", {}).get("wikitext", ""))
    hits: list[str] = []
    for q in dict.fromkeys([w["word"], w["wikt_title"]]):
        s = api.get("commons.wikimedia.org", {"action": "query", "list": "search", "srnamespace": 6, "srlimit": 50,
                                              "srsearch": f'"{q}" filemime:audio'}, "commons")
        for h in s.get("query", {}).get("search", []):
            t = h["title"].removeprefix("File:")
            if t not in hits:
                hits.append(t)
    r["commons_hits"] = hits
    r["probe"] = probe_titles(w)
    return r


def strip_html(s: str) -> str:
    return html.unescape(re.sub(r"<[^>]+>", "", s or "")).strip()


def file_info(api: Api, names: list[str]) -> dict[str, dict]:
    """Commons imageinfo (url, size, licence, artist) for every name, in batches of 50 sorted names."""
    info: dict[str, dict] = {}
    allf = sorted({cap(f) for f in names})
    for i in range(0, len(allf), 50):
        q = api.get("commons.wikimedia.org", {"action": "query", "titles": "|".join("File:" + f for f in allf[i:i + 50]),
                                              "prop": "imageinfo", "iiprop": "size|mime|extmetadata|url",
                                              "iiextmetadatafilter": IINFO_FILTER}, "iinfo")
        for pg in q.get("query", {}).get("pages", []):
            if pg.get("invalid"):
                continue
            name = pg["title"].removeprefix("File:")
            if pg.get("missing") or "imageinfo" not in pg:
                info[name] = {"missing": True}
                continue
            ii = pg["imageinfo"][0]
            em = ii.get("extmetadata", {})
            info[name] = {"size": ii.get("size"), "url": ii.get("url"),
                          "page": ii.get("descriptionurl"),
                          "licence": em.get("LicenseShortName", {}).get("value"),
                          "licence_url": em.get("LicenseUrl", {}).get("value"),
                          "artist": strip_html(em.get("Artist", {}).get("value", "")),
                          "attribution": strip_html(em.get("Attribution", {}).get("value", ""))}
    return info


# ── Matching rules ──────────────────────────────────────────────────────────

def norm(s: str) -> str:
    s = unicodedata.normalize("NFC", s).replace("_", " ").casefold()
    return re.sub(r"[’ʼ`´]", "'", s).strip()


def strip_marks(s: str) -> str:
    return "".join(c for c in unicodedata.normalize("NFD", s) if unicodedata.category(c) != "Mn")


def lang_codes(iso: str) -> set[str]:
    c = {iso, *EQUIV3.get(iso, [])}
    if ISO1.get(iso):
        c.add(ISO1[iso])
    return {x.lower() for x in c}


LL_RE = re.compile(r"LL-Q\d+ \(([a-z\-]+)\)-")
PREFIX_RE = re.compile(r"([A-Za-z]{2,3})(?:-([A-Za-z]{2,4}))?-")


def file_lang(f: str) -> tuple[set[str] | None, str]:
    """Language code(s) a file name declares, and how: `lingualibre`, `prefix` or `none`."""
    m = LL_RE.match(f)
    if m:
        return {m.group(1).lower()}, "lingualibre"
    m = PREFIX_RE.match(f)
    if m:
        return {x.lower() for x in m.groups() if x}, "prefix"
    return None, "none"


def targets(w: dict) -> set[str]:
    t = {norm(w["word"]), norm(w["wikt_title"]), norm(w["translit"])}
    t |= {x.replace("-", " ") for x in t} | {x.replace(" ", "-") for x in t}
    return t | {strip_marks(x) for x in t}


def word_matches(f: str, w: dict) -> bool:
    """The file name is the word itself (`…-word.ext` or `word.ext`), not a phrase containing it."""
    stem = norm(f.rsplit(".", 1)[0])
    return any(stem == t or stem.endswith("-" + t) for t in targets(w))


def speaker_of(artist: str) -> str:
    m = re.search(r"Speaker:\s*(.+)", artist or "")
    return m.group(1).strip() if m else ""


def lingualibre_matches(f: str, w: dict, artist: str) -> bool:
    """`LL-Q… (xxx)-<speaker>[ (<recorder>)]-<word>`: what follows the speaker must be the word, nothing more."""
    rest = LL_RE.sub("", f, count=1).rsplit(".", 1)[0]
    speaker = speaker_of(artist)
    if not speaker:
        return word_matches(f, w)
    m = re.match(re.escape(speaker) + r"(?: \([^)]*\))?-(.+)$", rest)
    return bool(m) and norm(m.group(1)) in targets(w)


LICENCE_ORDER = (("cc0", 0), ("public domain", 0), ("cc by-sa", 2), ("cc by", 1))


def licence_rank(licence: str | None) -> int:
    lic = (licence or "").lower()
    for prefix, rank in LICENCE_ORDER:
        if lic.startswith(prefix) and not lic.startswith("cc by-nc"):
            return rank
    return 9


def candidates(w: dict, r: dict, info: dict[str, dict]) -> list[str]:
    """Files that pass the language and whole-word rules, best first."""
    codes = lang_codes(w["iso"])

    def meta(f: str) -> dict:
        return info.get(cap(f).replace("_", " ")) or info.get(cap(f)) or {"missing": True}

    def ok(f: str, via_wiktionary_section: bool) -> bool:
        m = meta(f)
        if m.get("missing") or licence_rank(m.get("licence")) > 2:
            return False
        fl, kind = file_lang(f)
        good_lang = fl is not None and bool(fl & codes)
        if kind == "lingualibre":
            return good_lang and lingualibre_matches(cap(f).replace("_", " "), w, m.get("artist", ""))
        if not word_matches(f, w):
            return False
        if good_lang:
            return True
        # en.wiktionary links it from the word's own language section (Chinese sections mix varieties).
        return via_wiktionary_section and w["iso"] not in ("yue", "cmn") and kind != "lingualibre"

    # Commons hits first, then Wiktionary links: ties keep this order (as in research task 335).
    found = [f for f in r["commons_hits"] + r["probe"] if ok(f, False)]
    found += [f for f in r["enwikt_files"] if ok(f, True)] + [f for f in r["native_files"] if ok(f, False)]
    found = list(dict.fromkeys(cap(f).replace("_", " ") for f in found))
    return sorted(found, key=lambda f: (licence_rank(meta(f).get("licence")), 0 if f.startswith("LL-") else 1))


# ── Credit ──────────────────────────────────────────────────────────────────

def clean_author(artist: str, file_name: str) -> str:
    """The creator to credit: the Lingua Libre speaker, or the Artist field without links and notes."""
    if file_name.startswith("LL-") and speaker_of(artist):
        return speaker_of(artist)
    a = re.sub(r"\s+", " ", artist or "").strip()
    a = re.sub(r"\((?:inactive global account|talk)\)", "", a, flags=re.I).strip()
    a = re.sub(r"^user:?\s+", "", a, flags=re.I)
    if re.match(r"^https?://", a):
        a = urllib.parse.urlparse(a).netloc.removeprefix("www.")
    return a[:120].strip()


def wiki_field(wikitext: str, field: str) -> str:
    """Plain text of a `|field = value` line of a file page's {{Information}} template ("" when blank)."""
    m = re.search(r"(?im)^[ \t]*\|[ \t]*" + field + r"[ \t]*=[ \t]*(.*)$", wikitext)
    if not m:
        return ""
    v = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r"\1", m.group(1))
    v = re.sub(r"\[https?://\S+ ([^\]]+)\]", r"\1", v)
    v = re.sub(r"\{\{[^}]*\}\}|'{2,3}", "", v)
    v = re.sub(r"^(?:audio sample )?provided by ", "", v.strip(), flags=re.I)
    return v.strip(" .")


def page_author(api: Api, file_name: str) -> str:
    """Fallback when Commons has no Artist: the file page's `author=`, else its `source=` (e.g. a recording
    project such as Shtooka), else the first uploader."""
    p = api.get("commons.wikimedia.org", {"action": "parse", "page": "File:" + file_name, "prop": "wikitext"},
                "filepage")
    text = p.get("parse", {}).get("wikitext", "")
    for field in ("author", "source"):
        value = wiki_field(text, field)
        if value and not re.search(r"own work|^https?://", value, re.I):
            return clean_author(value, file_name)
    q = api.get("commons.wikimedia.org", {"action": "query", "titles": "File:" + file_name, "prop": "imageinfo",
                                          "iiprop": "user", "iidir": "newer", "iilimit": 1}, "uploader")
    for pg in q.get("query", {}).get("pages", []):
        for ii in pg.get("imageinfo", []):
            if ii.get("user"):
                return ii["user"]
    return ""


def licence_name(raw: str) -> str:
    return "Public domain" if raw.lower().startswith("public domain") else raw.strip()


def licence_url(licence: str, raw_url: str | None, page: str) -> str:
    """https link to the licence deed; for public domain, the Commons file page (it states the reason)."""
    if licence == "Public domain":
        return page
    if licence in LICENCE_URLS:
        return LICENCE_URLS[licence]
    m = re.match(r"CC (BY(?:-SA)?) (\d\.\d)(?: ([a-z]{2}))?$", licence)
    if m:
        port = f"{m.group(3)}/" if m.group(3) else ""
        return f"https://creativecommons.org/licenses/{m.group(1).lower()}/{m.group(2)}/{port}"
    return (raw_url or page).replace("http://", "https://", 1)


def page_url(file_name: str) -> str:
    return "https://commons.wikimedia.org/wiki/" + urllib.parse.quote("File:" + file_name.replace(" ", "_"),
                                                                       safe=":/()_-.,'")


# ── Audio processing ────────────────────────────────────────────────────────

def duration(path: pathlib.Path) -> float | None:
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                       capture_output=True, text=True, check=False)
    try:
        return float(r.stdout.strip())
    except ValueError:
        return None


def peak_db(path: pathlib.Path) -> float:
    err = subprocess.run(["ffmpeg", "-nostdin", "-i", str(path), "-af", "volumedetect", "-f", "null", "-"],
                         capture_output=True, text=True, check=False).stderr
    m = re.search(r"max_volume:\s*(-?[\d.]+) dB", err)
    return float(m.group(1)) if m else 0.0


def audio_filter(peak: float, window: tuple[float, float] | None = None) -> str:
    trim = f"silenceremove=start_periods=1:start_threshold={SILENCE_DB}dB:start_silence={KEEP_SILENCE_S}"
    cut = f"atrim=start={window[0]}:end={window[1]},asetpts=PTS-STARTPTS," if window else ""
    return f"{cut}volume={PEAK_DB - peak:.1f}dB,{trim},areverse,{trim},areverse"


def edge_levels(path: pathlib.Path, window_s: float = 0.03) -> tuple[float, float]:
    """RMS of the first and last [window_s], in dB relative to the clip's peak sample."""
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-f", "s16le", "-ac", "1", "-ar", "16000", "-"],
                         capture_output=True, check=False).stdout
    samples = memoryview(raw).cast("h") if len(raw) % 2 == 0 else memoryview(raw[:-1]).cast("h")
    if not len(samples):
        return 0.0, 0.0
    peak = max(abs(v) for v in samples) or 1
    n = max(1, int(16000 * window_s))

    def level(part: Any) -> float:
        rms = math.sqrt(sum(v * v for v in part) / max(1, len(part)))
        return 20 * math.log10(max(rms, 1e-9) / peak)

    return level(samples[:n]), level(samples[-n:])


def encode(src: pathlib.Path, out: pathlib.Path, window: tuple[float, float] | None = None) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    flt = audio_filter(peak_db(src), window)
    subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(src), "-af", flt,
                    "-ac", "1", "-ar", "48000", "-c:a", "libopus", "-b:a", BITRATE, "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    "-f", "ogg", str(out)], check=True)


def encode_ios(src_ogg: pathlib.Path, out_m4a: pathlib.Path) -> None:
    """Write the iOS-only AAC `.m4a` copy of an `.ogg` clip (AVAudioPlayer cannot prepare Ogg Opus)."""
    out_m4a.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(src_ogg),
                    "-ac", "1", "-c:a", "aac", "-b:a", BITRATE, "-map_metadata", "-1",
                    "-fflags", "+bitexact", str(out_m4a)], check=True)


# ── Outputs ─────────────────────────────────────────────────────────────────

def write_word(path: pathlib.Path, data: dict) -> None:
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


def notice(clips: list[dict]) -> str:
    lines = [
        "# Pronunciation clips: credits and licences",
        "",
        "The app bundles the recordings below from Wikimedia Commons, in `shared/src/commonMain/composeResources/files/audio/`.",
        "Every clip was changed from the Commons file: peak-normalised to −1 dBFS, leading and trailing silence",
        f"below {SILENCE_DB} dB trimmed (keeping {int(KEEP_SILENCE_S * 1000)} ms), converted to mono and re-encoded "
        f"as Ogg Opus {BITRATE}bps.",
        "",
        "The changed clips are published here, in this repository, under the same licence as their source:",
        "each CC BY-SA clip is licensed CC BY-SA in the same version as the Commons file, each CC BY clip CC BY,",
        "and CC0 or public-domain clips stay CC0 or public domain. The app shows each word's credit next to its",
        "Listen button and links to the Commons file page. Generated by `tools/content/audio.py`.",
        "",
    ]
    lines += [f"Also cut to {a:.1f}–{b:.1f} s of the source, to drop background noise: `{i}`." for i, (a, b)
              in sorted(SOURCE_WINDOW.items()) if any(c["id"] == i for c in clips)]
    lines += [
        "",
        "| Word | Language | Clip | Recorded by | Licence | Source |",
        "|---|---|---|---|---|---|",
    ]
    for c in clips:
        a = c["audio"]
        lines.append(f"| {c['word']} (`{c['id']}`) | {c['lang']} | `{a['file']}` | {a['author']} | "
                     f"[{a['licence']}]({a['licence_url']}) | [{c['source_name']}]({a['source_url']}) |")
    return "\n".join(lines) + "\n"


def review_html(clips: list[dict], audio_rel: str) -> str:
    rows = []
    for n, c in enumerate(clips, 1):
        a = c["audio"]
        flag = "⚠ " + html.escape("; ".join(c["notes"])) if c["notes"] else ""
        rows.append(
            f"<tr class=\"{'heavy' if c['heavy'] else ''}\"><td>{n}</td><td><b>{html.escape(c['word'])}</b>"
            f"<br><small>{html.escape(c['translit'])} · {html.escape(c['id'])}</small></td>"
            f"<td>{html.escape(c['lang'])}</td><td>{html.escape(a['author'])}</td><td>{html.escape(a['licence'])}</td>"
            f"<td><audio controls preload=\"none\" src=\"{html.escape(audio_rel)}/{c['id']}.ogg\"></audio></td>"
            f"<td>{c['src_s']:.2f} → {c['out_s']:.2f} s</td><td>{flag}</td>"
            f"<td><a href=\"{html.escape(a['source_url'])}\">{html.escape(c['source_name'])}</a></td>"
            f"<td><input type=\"checkbox\" title=\"OK\"> OK <input type=\"checkbox\" title=\"wrong or cut off\"> bad"
            f"</td></tr>")
    heavy = sum(1 for c in clips if c["heavy"])
    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><title>Pronunciation clips: listening review</title>
<style>
body {{ font-family: system-ui, sans-serif; margin: 1.5rem; }}
table {{ border-collapse: collapse; width: 100%; }}
td, th {{ border-bottom: 1px solid #ddd; padding: .35rem .5rem; text-align: left; vertical-align: middle; }}
tr.heavy {{ background: #fff4d6; }}
audio {{ height: 2rem; }}
</style></head><body>
<h1>Pronunciation clips: listening review</h1>
<p>{len(clips)} clips. Listen to each one and check that it is the word shown, in full, with nothing cut off at
the start or the end. {heavy} clips are highlighted: they kept less than {int(HEAVY_TRIM * 100)}% of their source
length, start or end loud, or needed a stronger trim. Listen to those with extra care. The checkboxes are not saved: note bad rows by word id.
Open this file from the repository checkout so the <code>{html.escape(audio_rel)}</code> links resolve.</p>
<table><thead><tr><th>#</th><th>Word</th><th>Language</th><th>Recorded by</th><th>Licence</th><th>Clip</th>
<th>Length (source → clip)</th><th>Flag</th><th>Commons file</th><th>Check</th></tr></thead><tbody>
{chr(10).join(rows)}
</tbody></table></body></html>
"""


# ── Main ────────────────────────────────────────────────────────────────────

def choose(api: Api, entries: list[dict]) -> dict[str, tuple[str, dict]]:
    """Best acceptable Commons file per word id."""
    looked = [lookup(api, w) for w in entries]
    names = [f for r in looked for f in r["enwikt_files"] + r["native_files"] + r["commons_hits"] + r["probe"]]
    info = file_info(api, names)
    chosen = {}
    for w, r in zip(entries, looked):
        best = candidates(w, r, info)
        if best:
            chosen[w["id"]] = (best[0], info.get(best[0]) or info[cap(best[0])])
    return chosen


def credit(api: Api, file_name: str, meta: dict, word_id: str) -> dict:
    author = clean_author(meta.get("artist") or meta.get("attribution") or "", file_name)
    if not author:
        author = page_author(api, file_name)
    lic = licence_name(meta["licence"])
    page = page_url(file_name)
    return {"file": content_rules.audio_file_for(word_id), "source_url": page, "author": author, "licence": lic,
            "licence_url": licence_url(lic, meta.get("licence_url"), page), "modified": True}


def run(args: argparse.Namespace, log: Callable[[str], None] = print) -> int:
    pack = json.loads(args.pack.read_text(encoding="utf-8"))
    words = {w["id"]: w for w in pack["words"]}
    ids = [i for i in pack["schedule"] if not args.only or i in args.only]
    entries = [word_entry(words[i]) for i in ids]
    api = Api(args.cache, offline=args.offline)
    chosen = choose(api, entries)
    audio_dir = args.assets / content_rules.AUDIO_DIR
    ios_audio_dir = (args.ios_assets / content_rules.AUDIO_DIR) if args.ios_assets else None
    clips, failed = [], []
    for w in entries:
        word_path = args.words / f"{w['id']}.json"
        data = json.loads(word_path.read_text(encoding="utf-8"))
        out = audio_dir / f"{w['id']}.ogg"
        ios_out = (ios_audio_dir / f"{w['id']}.m4a") if ios_audio_dir else None
        if w["id"] not in chosen:
            if data.pop("audio", None) is not None:
                write_word(word_path, data)
            out.unlink(missing_ok=True)
            if ios_out:
                ios_out.unlink(missing_ok=True)
            continue
        name, meta = chosen[w["id"]]
        try:
            src = api.download(meta["url"], w["id"])
            encode(src, out, SOURCE_WINDOW.get(w["id"]))
            if ios_out:
                encode_ios(out, ios_out)
        except (OSError, RuntimeError, subprocess.CalledProcessError) as e:
            failed.append(w["id"])
            log(f"FAIL {w['id']}: {name}: {e}")
            continue
        audio = credit(api, name, meta, w["id"])
        problems = content_rules.audio_problems({"id": w["id"], "audio": audio})
        if problems:
            failed.append(w["id"])
            out.unlink(missing_ok=True)
            if ios_out:
                ios_out.unlink(missing_ok=True)
            log(f"FAIL {w['id']}: {name}: {'; '.join(problems)}")
            continue
        data["audio"] = audio
        write_word(word_path, data)
        src_s, out_s = duration(src) or 0.0, duration(out) or 0.0
        notes = []
        if src_s > 0 and out_s / src_s < HEAVY_TRIM:
            notes.append(f"heavily trimmed ({out_s / src_s:.0%} kept)")
        head, tail = edge_levels(out)
        if max(head, tail) > EDGE_DB:
            notes.append(f"loud {'start' if head > tail else 'end'} ({max(head, tail):.0f} dB): may be cut in the source")
        if w["id"] in SOURCE_WINDOW:
            notes.append("noisy source, cut to %.1f–%.1f s" % SOURCE_WINDOW[w["id"]])
        clips.append({"id": w["id"], "word": w["word"], "translit": w["translit"], "lang": w["lang"],
                      "source_name": name, "audio": audio, "src_s": src_s, "out_s": out_s,
                      "heavy": bool(notes), "notes": notes, "bytes": out.stat().st_size})
        log(f"ok {w['id']}: {name} ({audio['licence']}, {audio['author']}) {src_s:.2f}→{out_s:.2f} s, "
            f"{out.stat().st_size} B")
    if not args.only and audio_dir.is_dir():
        for stale in sorted(set(audio_dir.glob("*.ogg")) - {audio_dir / f"{c['id']}.ogg" for c in clips}):
            stale.unlink()
    if not args.only and ios_audio_dir and ios_audio_dir.is_dir():
        for stale in sorted(set(ios_audio_dir.glob("*.m4a")) - {ios_audio_dir / f"{c['id']}.m4a" for c in clips}):
            stale.unlink()
    if args.docs and not args.only:
        args.docs.mkdir(parents=True, exist_ok=True)
        (args.docs / "NOTICE.md").write_text(notice(clips), encoding="utf-8")
        rel = pathlib.Path(*[".."] * len(args.docs.resolve().relative_to(ROOT).parts), audio_dir.resolve()
                           .relative_to(ROOT)).as_posix()
        (args.docs / "review.html").write_text(review_html(clips, rel), encoding="utf-8")
    total = sum(c["bytes"] for c in clips)
    log(f"{len(clips)} clips of {len(entries)} words, {total} bytes, {sum(c['heavy'] for c in clips)} flagged "
        f"for a careful listen, {len(failed)} failed. Now run build_pack.py.")
    return 1 if failed else 0


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Bundle Commons pronunciation clips for the pack's words.")
    ap.add_argument("--pack", type=pathlib.Path, default=ROOT / "shared/src/commonMain/composeResources/files/content/pack.json")
    ap.add_argument("--words", type=pathlib.Path, default=ROOT / "content/words")
    ap.add_argument("--assets", type=pathlib.Path, default=ROOT / "shared/src/commonMain/composeResources/files")
    ap.add_argument("--ios-assets", type=pathlib.Path,
                    default=ROOT / "shared/src/iosMain/composeResources/files")
    ap.add_argument("--docs", type=pathlib.Path, default=ROOT / "docs/audio")
    ap.add_argument("--cache", type=pathlib.Path, default=ROOT / "build/audio-cache")
    ap.add_argument("--offline", action="store_true", help="use the cache only, never the network")
    ap.add_argument("--only", nargs="*", help="process only these word ids (NOTICE and review are not rewritten)")
    return run(ap.parse_args(argv))


if __name__ == "__main__":
    sys.exit(main())
