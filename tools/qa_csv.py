"""Turn a Google Form responses CSV into QA profiles (areas and PC specs), on demand.

Used by `python tools/qa_roster.py import FILE.csv`. Standard library only. The CSV is untrusted data: it is only parsed,
matched by column header and keyword, never executed or followed. Only stated values are kept; a missing answer is left out.
"""
import csv
import re

# Header keyword (lowercase, first match wins) -> profile field. "name" is the Discord username used as the key.
COLUMNS = [
    ("computer specifications", "hardware"), ("specifications", "hardware"), ("environments", "environments"),
    ("discord", "name"), ("username", "name"), ("name", "name"),
    ("operating system", "os"), ("os", "os"), ("cpu", "cpu"), ("processor", "cpu"),
    ("gpu", "gpu"), ("graphics", "gpu"), ("ram", "ram"), ("memory", "ram"),
    ("java", "java"), ("launcher", "launcher"), ("minecraft version", "mc_version"), ("version", "mc_version"),
    ("loader", "loader"), ("shader", "shaders"), ("other mods", "other_mods"), ("mods", "other_mods"),
    ("good at", "areas"), ("best", "areas"), ("strength", "areas"), ("area", "areas"), ("experience", "areas"),
    ("interest", "areas"),
]

# Free-text keyword -> area tag, matching the tags the qa-roster skill uses.
AREAS = {
    "redstone": "redstone-style contraptions", "contraption": "redstone-style contraptions",
    "engine": "engines and fuel chain", "fuel": "engines and fuel chain", "create": "engines and fuel chain",
    "sound": "sound", "audio": "sound", "visual": "visuals", "texture": "visuals", "model": "visuals",
    "shader": "visuals", "perform": "performance", "fps": "performance", "lag": "performance",
    "compat": "compatibility with other mods", "modpack": "compatibility with other mods",
    "server": "servers", "multiplayer": "servers", "reproduc": "bug reproduction", "bug": "bug reproduction",
    "test": "bug reproduction",
}


def field_for(header):
    low = header.lower()
    for key, field in COLUMNS:
        if re.search(r"\b" + re.escape(key), low):
            return field
    return None


LABELLED = re.compile(r"^\s*(cpu|gpu|ram)\s*:\s*(.+?)\s*$", re.I | re.M)


def labelled_specs(text):
    """Pick out 'RAM: ..', 'CPU: ..', 'GPU: ..' lines from free-text hardware answers. Unlabelled prose is left as is."""
    return {m.group(1).lower(): m.group(2) for m in LABELLED.finditer(text)}


def areas_in(text):
    low = text.lower()
    found = []
    for key, tag in AREAS.items():
        if key in low and tag not in found:
            found.append(tag)
    return found


def parse(path):
    """Yield (name, areas, specs, unmapped_headers) per response row."""
    with open(path, encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        fields = {h: field_for(h) for h in reader.fieldnames or []}
        unmapped = [h for h, v in fields.items() if v is None]
        for row in reader:
            name, areas, specs = None, [], {}
            for h, field in fields.items():
                v = (row.get(h) or "").strip()
                if not v or field is None:
                    continue
                if field == "name":
                    name = name or v.lstrip("@")
                elif field == "areas":
                    areas += [a for a in areas_in(v) if a not in areas]
                elif field not in specs:
                    specs[field] = v
                    if field == "hardware":
                        for k, val in labelled_specs(v).items():
                            specs.setdefault(k, val)
            yield name, areas, specs, unmapped
