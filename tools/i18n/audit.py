"""The audit: a second reader checks what ships, line by line, against the English and what the mod means.

The translator and its checks (checks.py) catch what a program can: arguments, glossary words, script, length. They cannot
see a wrong sense ("Air Intake" as a valve), a mistranslated pun or a bad grammar case. The audit asks a stronger reader,
Claude, to read each shipped line next to its English, the mod's own description of the thing and the terms the language
wants, and to say it is right or write a better line.

Claude is not called from here. The harness writes batches of lines (`export`), a Claude session or subagent reads them and
writes a verdict file, and the harness takes the verdicts back (`ingest`), checks every suggested line with the same checks as
the translator's, and only then applies it (`apply`). So the audit needs no key and no allowance, and a person can read what
was said before it lands.

The record is translations/<code>/audit.json, key -> what was judged: the hash of the English and of the translation it
judged, so a line changed since is audited again. A person's line is judged and reported but never rewritten."""
import re

from . import checks, related
from .layout import english_hash, read_json, write_json
from .llm import used_in
from .places import describe
from .resolve import State, resolve

SEVERITIES = ('minor', 'major', 'critical')
BATCH = 60

RUBRIC = (
    'You audit a machine translation of a Minecraft mod (an engines addon for Create) from English into {language}. A native '
    'speaker who also plays Minecraft and Create would read these lines in game.',
    'For each line, judge in this order: (1) meaning: does it say what the English says, nothing added or lost, the right sense '
    'of each engine word (see "mod_says" and the notes)? (2) terms: the glossary and Create terms are used, and one part is '
    'called the same thing everywhere (see "names"). (3) grammar: case, gender, number and agreement are correct. (4) wording: '
    'natural for a game, the register of Create\'s own translation, puns and titles carried by sense, not word for word. '
    '(5) fit: names stay short, units, numbers and arguments untouched.',
    'Mark a line right only when you would ship it. A matter of taste is not a finding. A wrong or misleading meaning is '
    '"critical", a wrong term, case or unnatural phrase a player would notice is "major", a small polish is "minor". For every '
    'finding write the corrected line in full: it must keep every argument (%1$s, %s, %%) the number of times the English has '
    'it and the glossary words, and must not be longer than the original needs.',
)

OUTPUT = (
    'Write a JSON file: {"language": "<code>", "ok": [keys that are right], "issues": [{"key": "...", "severity": '
    '"minor|major|critical", "why": "one plain sentence in English", "fix": "the whole corrected line"}]}. Every key in the batch '
    'goes in "ok" or in "issues"; a key in neither stays unaudited. When the same fault shows in several lines, or a word has two '
    'meanings in this mod, also add "lessons": [{"word": "the English word", "note": "one sentence on what it means in this mod", '
    '"term": "the word this language should always use for it (optional)", "skip": ["key prefixes where that term does not '
    'apply (optional)"]}], so the translator and the checks learn it.'
)


def _resolved(layout, language, english, glossary):
    human = read_json(layout.human(language.code), {})
    state = State.load(read_json(layout.state(language.code), {}))
    return resolve(english, human, state, language, glossary), human


def load(layout, code):
    return read_json(layout.audit(code), {})


def current(entry, english_text, text):
    """Whether a record still judges what ships (the English and the translation are both as they were)."""
    return bool(entry) and entry.get('h') == english_hash(english_text) and entry.get('t') == english_hash(text)


def pending(layout, language, english, glossary):
    """key -> shipped text, for every shipped line that no record judges, in the English's order."""
    r, _ = _resolved(layout, language, english, glossary)
    record = load(layout, language.code)
    return {k: r.out[k] for k in english if k in r.out and not current(record.get(k), english[k], r.out[k])}


def export(layout, language, english, glossary, directory, size=BATCH, only=()):
    """Write batches of lines to audit into the directory. Returns the paths (none when everything is judged).
    Names go first, and a batch holds lines of one place, so a reader sees the same part's name beside the lines using it."""
    todo = pending(layout, language, english, glossary)
    if only:
        todo = {k: v for k, v in todo.items() if any(re.fullmatch(p.replace('.', r'\.').replace('*', '.*'), k) for p in only)}
    r, human = _resolved(layout, language, english, glossary)
    by_segment = related.index(english)
    names = {english[k]: v for k, v in r.out.items() if k in english and related.object_id(k)}
    keys = sorted(todo, key=lambda k: (not related.object_id(k), k))
    paths = []
    directory.mkdir(parents=True, exist_ok=True)
    for number, start in enumerate(range(0, len(keys), size), 1):
        chunk = keys[start:start + size]
        texts = [english[k] for k in chunk]
        lines = [{'key': k, 'where': describe(k), 'english': english[k], 'translation': todo[k],
                  'mod_says': related.explain(k, english, by_segment), 'made_by': 'person' if k in human else 'machine'}
                 for k in chunk]
        data = {
            'language': language.code,
            'language_name': language.name or language.code,
            'instructions': [p.format(language=language.name or language.code) for p in RUBRIC] + [OUTPUT],
            'keep_as_written': [k for k in glossary.keep if any(k in t for t in texts)],
            'terms': used_in(glossary.for_language(language.code), texts),
            'notes': used_in(glossary.notes, texts),
            'names': used_in(names, texts),
            'create_names': used_in(glossary.soft_for_language(language.code), texts),
            'lines': lines,
        }
        path = directory / ('%s-%03d.json' % (language.code, number))
        write_json(path, data)
        paths.append(path)
    return paths


def ingest(layout, language, english, glossary, verdicts, model=''):
    """Take a verdict file's content. Returns (recorded, problems): problems name a verdict that was refused and why.
    Only a line as it ships now can be judged; a fix that breaks the translator's checks is kept as a finding but never applied."""
    r, human = _resolved(layout, language, english, glossary)
    record = load(layout, language.code)
    problems, recorded = [], 0
    if verdicts.get('language') not in (None, language.code):
        return 0, ['the verdict file is for %s, not %s' % (verdicts.get('language'), language.code)]

    def stamp(key):
        return {'h': english_hash(english[key]), 't': english_hash(r.out[key]), 'by': model} if model else \
               {'h': english_hash(english[key]), 't': english_hash(r.out[key])}

    for key in verdicts.get('ok', ()):
        if key not in english or key not in r.out:
            problems.append('%s: not a shipped line' % key)
            continue
        record[key] = dict(stamp(key), verdict='ok')
        recorded += 1
    for issue in verdicts.get('issues', ()):
        key = issue.get('key')
        if key not in english or key not in r.out:
            problems.append('%s: not a shipped line' % key)
            continue
        if issue.get('severity') not in SEVERITIES:
            problems.append('%s: severity must be one of %s' % (key, ', '.join(SEVERITIES)))
            continue
        fix = issue.get('fix', '')
        if not issue.get('why') or not isinstance(fix, str) or not fix.strip() or fix == r.out[key]:
            problems.append('%s: a finding needs a reason and a corrected line that differs from the shipped one' % key)
            continue
        entry = dict(stamp(key), verdict='fix', severity=issue['severity'], why=issue['why'], fix=fix,
                     person=key in human)
        bad = checks.check(key, english[key], fix, language, glossary)
        if bad:
            entry['fix_problems'] = bad
        record[key] = entry
        recorded += 1
    write_json(layout.audit(language.code), record)
    return recorded, problems


def apply(layout, language, english, glossary, severities=SEVERITIES):
    """Put the suggested lines of the open findings into the machine's text. Returns (applied, skipped): skipped maps a key to
    why. A person's line, a fix that fails the checks and a finding for lines changed since are left alone."""
    r, _ = _resolved(layout, language, english, glossary)
    record = load(layout, language.code)
    applied, skipped = [], {}
    for key, entry in sorted(record.items()):
        if entry.get('verdict') != 'fix':
            continue
        if entry.get('severity') not in severities:
            skipped[key] = 'severity %s is not being applied' % entry.get('severity')
        elif key not in english or key not in r.out or not current(entry, english[key], r.out[key]):
            skipped[key] = 'the line changed since it was judged: audit it again'
        elif entry.get('person'):
            skipped[key] = "a person's line is never rewritten: change translations/%s/human.json" % language.code
        elif checks.check(key, english[key], entry['fix'], language, glossary):
            skipped[key] = 'the suggested line fails the checks: ' + '; '.join(checks.check(key, english[key], entry['fix'], language, glossary))
        else:
            was = r.out[key]
            r.state.entries[key] = {'h': english_hash(english[key]), 't': entry['fix']}
            r.out[key] = entry['fix']
            record[key] = {'h': entry['h'], 't': english_hash(entry['fix']), 'verdict': 'fixed',
                           'severity': entry['severity'], 'why': entry['why'], 'was': was, 'fix': entry['fix']}
            applied.append(key)
    return applied, skipped, r, record


def standing(layout, language, english, glossary):
    """Counts for a report: judged right, fixed, open findings by severity, and lines never judged."""
    r, _ = _resolved(layout, language, english, glossary)
    record = load(layout, language.code)
    counts = {'ok': 0, 'fixed': 0, 'open': {s: [] for s in SEVERITIES}, 'unaudited': 0, 'shipped': len(r.out)}
    for key, text in r.out.items():
        entry = record.get(key)
        if not current(entry, english[key], text):
            counts['unaudited'] += 1
        elif entry['verdict'] == 'ok':
            counts['ok'] += 1
        elif entry['verdict'] == 'fixed':
            counts['fixed'] += 1
        else:
            counts['open'][entry['severity']].append(key)
    return counts


def gate(layout, languages, english, glossary, strict=False):
    """(problems, warnings) for check_all: an open finding is a warning, and under --strict a critical or major one is a problem.
    Lines never audited are not reported here: report them with --audit report."""
    problems, warnings = [], []
    for code, language in languages.items():
        if not layout.audit(code).exists():
            continue
        counts = standing(layout, language, english, glossary)
        for severity in SEVERITIES:
            keys = counts['open'][severity]
            if keys:
                message = '%s: %d %s audit finding(s) are open: %s' % (code, len(keys), severity, ', '.join(keys[:5]) + (' ...' if len(keys) > 5 else ''))
                (problems if strict and severity != 'minor' else warnings).append(message)
    return problems, warnings
