"""The language table (translations/languages.json) and the glossary (translations/glossary.json)."""
from dataclasses import dataclass, field
from .layout import read_json

# What a translated line of each script must contain some of.
SCRIPTS = {
    'latin': None,
    'han': '\u3400-\u4dbf\u4e00-\u9fff',
    'cyrillic': '\u0400-\u04ff',
    'arabic': '\u0600-\u06ff\u0750-\u077f\ufb50-\ufdff\ufe70-\ufeff',
    'devanagari': '\u0900-\u097f',
}


@dataclass(frozen=True)
class Language:
    code: str                 # the file name Minecraft reads: zh_cn
    name: str = ''            # the language in English, for a translator that is told in words
    azure: str = ''           # the code the translator is asked for
    script: str = ''          # latin, han, cyrillic, arabic or devanagari; empty for a language nobody described: no script checks
    copies: tuple = ()        # more codes that get the same file (es_es to es_mx)
    machine: bool = False     # false: people only; the harness checks the file and never translates

    @property
    def codes(self):
        return (self.code,) + tuple(self.copies)


@dataclass(frozen=True)
class Glossary:
    keep: tuple = ()          # phrases that are never translated (the mod's name)
    terms: dict = field(default_factory=dict)   # English term -> {code: wanted translation}; the checks insist on these
    language_terms: dict = field(default_factory=dict)  # the same shape, for words wanted in some languages only (what an audit
                                                        # taught one language); `terms` must cover every pilot language
    soft: dict = field(default_factory=dict)    # the same from Create's own lang files; only a hint, since words inflect
    notes: dict = field(default_factory=dict)   # English word -> what it means in this mod, told to a model when a line uses it
    names: dict = field(default_factory=dict)   # this mod's own names already translated in the language being run, so every
                                                # line that mentions a part calls it what its name line does
    fixes: dict = field(default_factory=dict)   # language code -> lines the audit corrected: {english, was, right, why}; told to the
                                                # translator as mistakes not to repeat
    skip: dict = field(default_factory=dict)    # English term -> key prefixes where the checks do not insist on it (a word with
                                                # two meanings: a bank of batteries is not a bank of cylinders)

    def for_language(self, code):
        return {term: by[code] for table in (self.terms, self.language_terms) for term, by in table.items() if code in by}

    def soft_for_language(self, code):
        hints = {term: by[code] for term, by in self.soft.items() if code in by}
        return {t: v for t, v in hints.items() if t not in self.for_language(code)}


def load_languages(layout):
    """Every language in the table, plus any a contributor started (a folder under translations/, or a lang file; people only)."""
    table = read_json(layout.languages_file, {})
    langs = {}
    for code, row in table.items():
        langs[code] = Language(code, row.get('name', ''), row.get('azure', ''), row.get('script', 'latin'),
                               tuple(row.get('copies', ())), bool(row.get('machine', False)))
    if layout.translations.exists():
        for folder in sorted(layout.translations.iterdir()):
            if folder.is_dir() and folder.name not in langs and (folder / 'human.json').exists():
                langs[folder.name] = Language(folder.name)
    if layout.out_dir.exists():     # a lang file typed straight into the mod, with no folder yet: also a language
        copies = {c for lang in langs.values() for c in lang.copies}
        for file in sorted(layout.out_dir.glob('*.json')):
            if file.stem not in langs and file.stem not in copies and not file.stem.startswith('en_'):
                langs[file.stem] = Language(file.stem)
    return langs


def load_glossary(layout):
    raw = read_json(layout.glossary_file, {})
    soft = {}
    if layout.translations.exists():
        for folder in sorted(layout.translations.iterdir()):
            for term, wanted in read_json(folder / 'create_terms.json', {}).items() if folder.is_dir() else ():
                soft.setdefault(term, {})[folder.name] = wanted
    from .learn import corrections
    from .layout import read_english
    return Glossary(tuple(raw.get('keep', ())), dict(raw.get('terms', {})), dict(raw.get('language_terms', {})), soft, dict(raw.get('notes', {})),
                    fixes=corrections(layout, read_english(layout)), skip=dict(raw.get('skip', {})))
