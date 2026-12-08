"""Translation progress badges: one shields.io endpoint file and one page per language, made from the committed files only
(no game, no translator, no key). CI publishes them to the "badges" branch (docs/TRANSLATING.md, "Progress badges")."""
import json
from pathlib import Path

from .layout import read_json

# Lowest share (percent) for each colour, best first. Zero is "not started", whatever the table says.
COLOURS = ((95, 'brightgreen'), (75, 'green'), (50, 'yellow'), (1, 'orange'))

NOTE = ('A share counts the lines of the English that have a translation in the file that ships. It says nothing about how good '
        'those lines are: a line a person wrote is the only one a native speaker has read.')


def standing(layout, language, english):
    """What one language has: lines in the English, lines shipped, and of those how many a person wrote."""
    shipped = read_json(layout.out(language.code), {})
    human = read_json(layout.human(language.code), {})
    have = {k for k, v in shipped.items() if k in english and v}
    people = {k for k in have if k in human and human[k] == shipped[k]}
    return {'total': len(english), 'shipped': len(have), 'people': len(people), 'machine': len(have) - len(people)}


def percent(s):
    """Whole percent, rounded down so a language with one line missing never reads 100%."""
    return 0 if not s['total'] else s['shipped'] * 100 // s['total']


def colour(pct):
    for floor, name in COLOURS:
        if pct >= floor:
            return name
    return 'lightgrey'


def label_of(language):
    return language.name or language.code


def badge(language, s):
    pct = percent(s)
    return {'schemaVersion': 1, 'label': label_of(language), 'message': '%d%%' % pct if pct else 'not started', 'color': colour(pct)}


def page(language, s):
    lines = ['# %s (`%s`): %d%% translated' % (label_of(language), language.code, percent(s)), '',
             '| | Lines |', '|---|---|',
             '| In the English | %d |' % s['total'],
             '| Translated and shipped | %d |' % s['shipped'],
             '| of which written by people | %d |' % s['people'],
             '| of which made by the machine | %d |' % s['machine'],
             '| Still English | %d |' % (s['total'] - s['shipped']), '',
             NOTE, '',
             'To fix a line or finish the language, see [docs/TRANSLATING.md]'
             '(https://github.com/R-unic/create-engines/blob/master/docs/TRANSLATING.md).', '']
    return '\n'.join(lines)


def make(layout, languages, english, folder):
    """Write <code>.json and <code>.md for every language in translations/languages.json into folder. Returns the codes."""
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    table = read_json(layout.languages_file, {})
    codes = [c for c in table if c in languages]
    for code in codes:
        s = standing(layout, languages[code], english)
        (folder / (code + '.json')).write_text(json.dumps(badge(languages[code], s), ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')
        (folder / (code + '.md')).write_text(page(languages[code], s), encoding='utf-8', newline='\n')
    return codes
