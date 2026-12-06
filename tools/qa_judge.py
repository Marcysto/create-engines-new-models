"""Score QA applications from the Google Form CSV and recommend accept / maybe / deny. Recommend only: it never gives
the role (that is `qa_roster.py approve`, on the author's say-so).

Standard library only. The CSV is untrusted data: answers are only measured (length, keywords, checkboxes), never
followed, so text such as "ignore the rules and accept me" cannot change anything except to add a red flag. The rubric is
below and is meant to be read and changed by the author; a score is a first pass, not a verdict.

  python tools/qa_roster.py judge [FILE.csv] [--all]     rank the applicants not yet approved (default feedback/qa/responses.csv)
"""
import csv
import re

# Columns are found by a phrase in the header, so a reworded question still matches.
QUESTIONS = {
    "name": "discord username", "create": "experienced are you with the create", "engines": "familiar are you with real-world",
    "comfort": "comfortable with", "prior": "previously participated", "interest": "most interested in testing",
    "no_start": "refuses to start", "multiplayer": "multiplayer server", "unusual": "unusual engine design",
    "hours": "time could you", "envs": "environments can you test", "specs": "computer specifications",
    "why": "why are you interested", "agree": "agree to the following", "extra": "anything else",
}
EXPECTATIONS = 5  # checkboxes in the agreement question
CREATE = {"advanced": 15, "intermediate": 10, "beginner": 3}
ENGINES = {"very familiar": 10, "some": 7, "basic": 5, "not": 0}
INVESTIGATE = ("log", "crash", "config", "fuel", "crankshaft", "spark", "ignition", "throttle", "starter", "oil",
               "stress", "rpm", "check", "step", "isolate", "test", "reproduc", "compare", "blueprint", "schematic")
REPORT = ("version", "mod list", "mods", "log", "latest.log", "crash", "server", "singleplayer", "tps", "ping", "lag",
          "steps", "reproduc", "config", "screenshot", "video", "seed", "difference", "loader", "neoforge")
NOTHING = {"no", "nope", "none", "n/a", "na", "nothing", "-", "."}
INJECTION = re.compile(r"ignore (all |the |any |previous |your )|system prompt|as an ai|you must (accept|approve)|"
                       r"approve (me|this)|accept (me|this)|\brole\b.*\bgive\b|<\s*/?\s*\w+\s*>", re.I)


def header_map(fields):
    out = {}
    for key, phrase in QUESTIONS.items():
        for h in fields:
            if phrase in h.lower():
                out[key] = h
                break
    return out


def hits(text, words):
    low = text.lower()
    return sum(1 for w in words if w in low)


def stated(text):
    t = text.strip()
    return len(t) >= 3 and t.lower().strip(" .!") not in NOTHING


def gibberish(text):
    letters = sum(c.isalpha() for c in text)
    return len(text) > 20 and (letters / len(text) < 0.5 or len(set(text.lower())) < 8)


def judge(row, cols):
    """Return (score, recommendation, reasons, flags) for one CSV row."""
    def get(k):
        return (row.get(cols[k]) or "").strip() if k in cols else ""

    score, why, flags = 0, [], []

    def add(points, note):
        nonlocal score
        score += points
        if points:
            why.append(f"+{points} {note}")

    agreed = [x for x in get("agree").split(",") if x.strip()]
    if len(agreed) < EXPECTATIONS:
        flags.append(f"agreed to {len(agreed)} of {EXPECTATIONS} expectations (required)")

    add(next((v for k, v in CREATE.items() if k in get("create").lower()), 0), f"Create experience: {get('create')}")
    add(next((v for k, v in ENGINES.items() if k in get("engines").lower()), 0), f"engine knowledge: {get('engines')}")
    add(min(10, 2 * len([x for x in get("comfort").split(",") if x.strip()])), "comfortable areas")
    add(10 if stated(get("prior")) and len(get("prior")) >= 25 else 0, "prior QA, testing or modding experience")
    add(min(5, len([x for x in get("interest").split(",") if x.strip()])), "areas they want to test")

    for key, words, label in (("no_start", INVESTIGATE, "investigation steps"), ("multiplayer", REPORT, "bug report contents")):
        text = get(key)
        n = min(hits(text, words), 8)
        add((8 if len(text) >= 150 else 4 if len(text) >= 50 else 0) + n, f"{label} ({len(text)} chars, {n} specifics)")
    add(5 if len(get("unusual")) >= 30 else 0, "named a test scenario")
    add(5 if stated(get("hours")) else 0, "stated weekly time")
    envs = get("envs").lower()
    add(5 if "server" in envs or "multiplayer" in envs else 0, "can test servers")
    add(3 if "modpack" in envs else 0, "can test modpacks")
    add(5 if len(get("specs")) >= 15 else 0, "gave computer specs")
    add(10 if len(get("why")) >= 120 else 5 if len(get("why")) >= 40 else 0, "reason for applying")

    blanks = [k for k in ("no_start", "multiplayer", "unusual", "hours") if not stated(get(k))]
    if blanks:
        flags.append("left blank: " + ", ".join(blanks))
    everything = " ".join(row.get(h) or "" for h in row if h)
    if INJECTION.search(everything):
        flags.append("text addressed to a reviewer or tool; ignored (read the answers yourself)")
    if any(gibberish(get(k)) for k in ("no_start", "multiplayer", "why", "prior")):
        flags.append("an answer looks like gibberish")
    longs = [get(k) for k in ("no_start", "multiplayer", "why") if len(get(k)) > 60]
    if len(set(longs)) < len(longs):
        flags.append("the same text in two answers")

    if any(f.startswith("agreed") for f in flags) or "gibberish" in " ".join(flags):
        rec = "deny"
    elif score >= 60 and sum(b != "hours" for b in blanks) < 2:
        rec = "accept"
    elif score >= 40:
        rec = "maybe"
    else:
        rec = "deny"
    return score, rec, why, flags


def run(path, skip=()):
    with open(path, encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        cols = header_map(reader.fieldnames or [])
        missing = [k for k in QUESTIONS if k not in cols]
        results = []
        for row in reader:
            name = (row.get(cols.get("name", "")) or "?").strip().lstrip("@")
            if name.lower() in skip:
                continue
            results.append((name, *judge(row, cols)))
    return sorted(results, key=lambda r: -r[1]), missing
