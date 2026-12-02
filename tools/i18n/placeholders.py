"""The arguments in a lang string. Java's LangTemplateTest reads them the same way."""
import re
from collections import Counter

ARGUMENT = re.compile(r'%(?:(\d+)\$)?([A-Za-z%])')


def tokens(text):
    """Every argument and escape in the text, as a count: {'%1$s': 2, '%%': 1}."""
    return Counter(m.group(0) for m in ARGUMENT.finditer(text))


def phrase_pattern(phrase):
    """A phrase as a whole word, where only Latin letters and digits count as joining it: a unit written beside Chinese or Arabic
    letters (每分RPM) still stands alone."""
    start = '(?<![A-Za-z0-9])' if phrase[:1].isalnum() else ''
    end = '(?![A-Za-z0-9])' if phrase[-1:].isalnum() else ''
    return start + re.escape(phrase) + end


def term_pattern(term):
    """A glossary term as a word; its plural (cylinders, gaskets, boxes) counts as the term. The caller chooses whether case matters."""
    return phrase_pattern(term)[:-len('(?![A-Za-z0-9])')] + '(?:e?s)?(?![A-Za-z0-9])' if term[-1:].isalnum() else phrase_pattern(term)


_LENIENT = re.compile(r'%(?:(\d+)\$)?(?:[A-Za-z%]|$)')


def bare_percent(text):
    """True when a % is left over that Minecraft would show as "Format error" (the Java test's rule, which lets a last % pass)."""
    return '%' in _LENIENT.sub('', text)
