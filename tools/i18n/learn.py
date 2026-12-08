"""What the audit teaches the harness: lessons a reader writes into a verdict file become glossary notes, terms and skips, and
the lines it corrected are told to the translator as mistakes not to repeat.

Additive only. A note or term the glossary already has is never changed (a conflict is reported for the author), because a
glossary word is enforced on every line by the checks. The glossary file is edited in place, line by line, so its hand-made
layout and its comments in the order of the entries survive."""
import json
import re

from . import checks
from .layout import read_english, read_json
from .languages import load_glossary


def _nl(text):
    return '\r\n' if '\r\n' in text else '\n'


def _section(text, name):
    """(start, end) of the lines between '  "name": {' and its closing '  }', or None."""
    m = re.search(r'^  "%s": \{\r?\n' % re.escape(name), text, re.M)
    if not m:
        return None
    close = re.search(r'^  \}', text[m.end():], re.M)
    return m.end(), m.end() + close.start()


def _add_line(text, section, line):
    span = _section(text, section)
    nl = _nl(text)
    if span is None:        # no such section yet: add it before the last brace
        end = text.rstrip().rfind('}')
        head = text[:end].rstrip()
        return head + ',' + nl + '  "%s": {%s%s%s  }%s}%s' % (section, nl, line, nl, nl, nl)
    start, end = span
    body = text[start:end].rstrip('\r\n')
    if body.strip():
        body += ','
    return text[:start] + body + nl + line + nl + text[end:]


def _add_skip(text, word, keys):
    """Add key prefixes to the word's skip list, or start a list for it. Returns (text, added)."""
    nl = _nl(text)
    span = _section(text, 'skip')
    if span is None:
        lines = (',' + nl).join('      %s' % json.dumps(k) for k in keys)
        return _add_line(text, 'skip', '    %s: [%s%s%s    ]' % (json.dumps(word), nl, lines, nl)), len(keys)
    start, end = span
    block = text[start:end]
    m = re.search(r'^    %s: \[\r?\n(.*?)^    \]' % re.escape(json.dumps(word)), block, re.M | re.S)
    if not m:
        lines = (',' + nl).join('      %s' % json.dumps(k) for k in keys)
        return _add_line(text, 'skip', '    %s: [%s%s%s    ]' % (json.dumps(word), nl, lines, nl)), len(keys)
    have = set(json.loads('[' + m.group(1) + ']'))
    new = [k for k in keys if k not in have]
    if not new:
        return text, 0
    body = m.group(1).rstrip('\r\n') + ',' + nl + (',' + nl).join('      %s' % json.dumps(k) for k in new) + nl
    return text[:start + m.start(1)] + body + text[start + m.end(1):], len(new)


def _set_term(text, word, code, term):
    """Add a language to a word that already has a one-line entry in language_terms."""
    line = re.compile(r'^(    %s: \{)(.*)(\})' % re.escape(json.dumps(word)), re.M)
    m = line.search(text, _section(text, 'language_terms')[0])
    return text[:m.end(2)] + ', %s: %s' % (json.dumps(code), json.dumps(term, ensure_ascii=False)) + text[m.end(2):]


def learn(layout, code, lessons):
    """Apply a verdict file's lessons to translations/glossary.json. Returns (done, conflicts): sentences for the report.
    A lesson is {"word": English word, "note": what it means in this mod, "term": the word wanted in this language,
    "skip": [key prefixes where the checks should not insist on that term]}."""
    path = layout.glossary_file
    text = path.read_bytes().decode('utf-8')
    raw = json.loads(text)
    notes, terms, own = raw.get('notes', {}), raw.get('terms', {}), raw.get('language_terms', {})
    done, conflicts = [], []
    for lesson in lessons:
        word = (lesson.get('word') or '').strip()
        if not word:
            conflicts.append('a lesson with no word was ignored')
            continue
        note, term = (lesson.get('note') or '').strip(), (lesson.get('term') or '').strip()
        if note:
            if word not in notes:
                text = _add_line(text, 'notes', '    %s: %s' % (json.dumps(word), json.dumps(note, ensure_ascii=False)))
                notes[word] = note
                done.append('note for "%s"' % word)
            elif notes[word] != note:
                conflicts.append('"%s" already has a note; the reader suggests: %s' % (word, note))
        if term:
            have = terms.get(word, {}).get(code) or own.get(word, {}).get(code)
            if have is None:       # a lesson is one language's: it goes in language_terms, never in the shared terms
                if word in own:
                    text = _set_term(text, word, code, term)
                else:
                    text = _add_line(text, 'language_terms', '    %s: %s' % (json.dumps(word), json.dumps({code: term}, ensure_ascii=False)))
                own.setdefault(word, {})[code] = term
                done.append('term "%s" = "%s"' % (word, term))
            elif have != term:
                conflicts.append('"%s" is "%s" in %s; the reader suggests "%s"' % (word, have, code, term))
        keys = [k for k in lesson.get('skip', ()) if isinstance(k, str) and k]
        if keys:
            text, added = _add_skip(text, word, keys)
            if added:
                done.append('%d skip key(s) for "%s"' % (added, word))
    json.loads(text)        # never leave a glossary that does not parse
    if done:
        path.write_bytes(text.encode('utf-8'))
    return done, conflicts


def corrections(layout, english):
    """code -> [{"english", "was", "right", "why"}] from every audit record that kept what it replaced; the translator is shown
    the ones that share a word with its batch (llm.system_prompt)."""
    found = {}
    if not layout.translations.exists():
        return found
    for folder in sorted(layout.translations.iterdir()):
        record = read_json(folder / 'audit.json', {}) if folder.is_dir() else {}
        rows = [{'english': english[k], 'was': e['was'], 'right': e['fix'], 'why': e['why']}
                for k, e in record.items() if e.get('verdict') == 'fixed' and e.get('was') and e.get('fix') and k in english]
        if rows:
            found[folder.name] = rows
    return found


def failing(layout, language):
    """Shipped machine lines the checks now refuse (after a new term): they need the audit or a retranslation."""
    english = read_english(layout)
    glossary = load_glossary(layout)
    out = read_json(layout.out(language.code), {})
    return [k for k, v in out.items() if k in english and checks.check(k, english[k], v, language, glossary)]
