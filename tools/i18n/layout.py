"""Where everything lives, and reading and writing the JSON files, so tests can run the harness in a temporary folder."""
import hashlib
import json
import os
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


@dataclass(frozen=True)
class Layout:
    root: Path = ROOT

    @property
    def english(self):
        return self.root / 'src/generated/resources/assets/create_engines/lang/en_us.json'

    @property
    def out_dir(self):
        """The files that ship in the jar, one per language code."""
        return self.root / 'src/main/resources/assets/create_engines/lang'

    @property
    def translations(self):
        return self.root / 'translations'

    @property
    def languages_file(self):
        return self.translations / 'languages.json'

    @property
    def glossary_file(self):
        return self.translations / 'glossary.json'

    @property
    def usage_file(self):
        return self.translations / 'usage.json'

    def human(self, code):
        """Typed by people. Plain key to text; the harness never writes it."""
        return self.translations / code / 'human.json'

    def state(self, code):
        """Written by the harness: the machine's work and the bookkeeping."""
        return self.translations / code / 'state.json'

    def audit(self, code):
        """What the audit judged, key by key (written by the harness from a reader's verdicts)."""
        return self.translations / code / 'audit.json'

    @property
    def audit_dir(self):
        """Scratch batches for the reader; never committed (build/ is ignored)."""
        return self.root / 'build' / 'audit'

    def out(self, code):
        return self.out_dir / (code + '.json')


def english_hash(text):
    """What a translation records about the English it was made from."""
    return hashlib.sha256(text.encode('utf-8')).hexdigest()[:12]


def read_json(path, default=None):
    if not Path(path).exists():
        return default
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def write_json(path, data):
    """Sorted, UTF-8, LF, and swapped in whole, so an interrupted run never leaves half a file."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_name(path.name + '.tmp')
    with open(tmp, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2, sort_keys=True)
        f.write('\n')
    os.replace(tmp, path)


def read_english(layout):
    return read_json(layout.english, {})
