"""The checks a translated string must pass before it is written. There is no human reviewer, so a string that fails here is
left in English and listed, never written anyway."""
import re
import unicodedata

from .languages import SCRIPTS
from .placeholders import bare_percent, tokens

# How much longer than the English a line may be, by where it is shown: (key prefix, ratio, slack in characters). Starting
# figures from the shape of the English text; Ponder wraps freely, a name does not. Wide (Chinese) characters count double.
BUDGETS = (
    ('create_engines.ponder.', 2.2, 20),
    ('advancement.', 1.8, 12),
    ('block.', 1.7, 8),
    ('item.', 1.7, 8),
    ('fluid.', 1.7, 8),
    ('tag.', 1.7, 8),
    ('', 1.9, 12),
)

LEFTOVER_MARKUP = re.compile(r'</?(?:span|mstrans:\w+)\b|&(?:amp|lt|gt|quot|#\d+);')
WORDS = 12     # English with fewer letters than this may stay as it is (a name, a unit) or be a single word


def width(text):
    return sum(2 if unicodedata.east_asian_width(c) in 'WF' else 1 for c in text)


def budget_for(key):
    for prefix, ratio, slack in BUDGETS:
        if key.startswith(prefix):
            return ratio, slack
    raise AssertionError('unreachable')


def _letters(text, keep=()):
    for k in keep:
        text = text.replace(k, '')
    return re.sub(r'%(?:\d+\$)?[A-Za-z%]', '', text)


def check(key, english, text, language, glossary):
    """The problems with one translated string; an empty list means it may be written."""
    problems = []
    if not isinstance(text, str) or not text.strip():
        return ['empty']
    if text != text.strip() and english == english.strip():
        problems.append('has spaces at an end that the English has not')
    if tokens(english) != tokens(text):
        problems.append('arguments differ: English %s, translation %s' % (_fmt(tokens(english)), _fmt(tokens(text))))
    if bare_percent(text):
        problems.append('has a % that is not an argument or %% (it would show as "Format error")')
    if LEFTOVER_MARKUP.search(text):
        problems.append('has translator markup left in it')
    if any(unicodedata.category(c) == 'Cc' for c in text) and not any(unicodedata.category(c) == 'Cc' for c in english):
        problems.append('has a control character')
    for k in glossary.keep:
        if k in english and k not in text:
            problems.append('"%s" must stay as written' % k)
    problems += _script(english, text, language, glossary)
    ratio, slack = budget_for(key)
    if width(text) > width(english) * ratio + slack:
        problems.append('too long for its place: width %d, English %d (limit %d)'
                        % (width(text), width(english), width(english) * ratio + slack))
    for term, wanted in glossary.for_language(language.code).items():
        if re.search(r'\b' + re.escape(term) + r'\b', english, re.IGNORECASE) and wanted.casefold() not in text.casefold():
            problems.append('uses another word for "%s" (the glossary says "%s")' % (term, wanted))
    return problems


def _script(english, text, language, glossary):
    if len(re.findall(r'[A-Za-z]', _letters(english, glossary.keep))) < WORDS:
        return []
    ranges = SCRIPTS.get(language.script)
    if ranges is None:
        if text == english:
            return ['is the English, unchanged']
        return []
    if not re.search('[' + ranges + ']', text):
        return ['has none of the %s script' % language.script]
    return []


def _fmt(counter):
    return ', '.join('%s x%d' % (k, v) for k, v in sorted(counter.items())) or 'none'
