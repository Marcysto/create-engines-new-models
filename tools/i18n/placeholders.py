"""The arguments in a lang string. Java's LangTemplateTest reads them the same way."""
import re
from collections import Counter

ARGUMENT = re.compile(r'%(?:(\d+)\$)?([A-Za-z%])')


def tokens(text):
    """Every argument and escape in the text, as a count: {'%1$s': 2, '%%': 1}."""
    return Counter(m.group(0) for m in ARGUMENT.finditer(text))


_LENIENT = re.compile(r'%(?:(\d+)\$)?(?:[A-Za-z%]|$)')


def bare_percent(text):
    """True when a % is left over that Minecraft would show as "Format error" (the Java test's rule, which lets a last % pass)."""
    return '%' in _LENIENT.sub('', text)
