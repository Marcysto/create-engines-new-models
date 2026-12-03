"""What the mod itself says about a short name, so a translator is told what the thing is.

"Crank Throw" alone is ambiguous; the tooltip on the same part says "best on a line of six to eight throws", and an advancement
title like "Assembly Line" is a pun that its own description explains. Lines for the same object share a key segment, so the
harness finds them and passes the best one or two along with the line, as context. Only a hint: nothing depends on it."""
import re

from .placeholders import term_pattern

SKIP_PREFIXES = ('block.', 'item.', 'fluid.', 'tag.')
LIMIT = 2
SNIPPET = 170

# Where an explanation of an object is likeliest to be, best first.
PREFERRED = ('create_engines.tooltip.', 'create_engines.ponder.', 'create_engines.goggles.', 'advancement.', 'create_engines.tool.')


def _segments(key):
    return key.split('.')


def object_id(key):
    """The object a name line is about, or None for lines that are not names."""
    if key.startswith(('block.create_engines.', 'item.create_engines.', 'fluid.create_engines.')):
        return key.rsplit('.', 1)[1]
    return None


def index(english):
    """segment -> keys, over lines that are not names themselves."""
    found = {}
    for key in english:
        if key.startswith(SKIP_PREFIXES):
            continue
        for segment in set(_segments(key)):
            found.setdefault(segment, []).append(key)
    return found


def _rank(key):
    for i, prefix in enumerate(PREFERRED):
        if key.startswith(prefix):
            return (i, len(key))
    return (len(PREFERRED), len(key))


def explain(key, english, by_segment):
    """The English lines that say what this name is, as one short string ('' when there are none)."""
    if key.startswith('advancement.') and not key.endswith('.desc') and key + '.desc' in english:
        keys = [key + '.desc']
    elif key.startswith('create_engines.ponder.') and key.endswith('.header'):
        text = key[:-len('.header')] + '.text_1'
        keys = [text] if text in english else []
    else:
        oid = object_id(key)
        keys = sorted((k for k in by_segment.get(oid, ()) if k != key and english[k] != english[key]), key=_rank) if oid else []
        if oid and len(keys) < LIMIT:       # lines of its own are few: borrow lines that mention it by name
            pattern = re.compile(term_pattern(english[key]), re.IGNORECASE)
            named = sorted((k for k, v in english.items() if not k.startswith(SKIP_PREFIXES) and k not in keys and pattern.search(v)),
                           key=_rank)
            keys += named[:LIMIT - len(keys)]
    shown = [english[k][:SNIPPET] + ('...' if len(english[k]) > SNIPPET else '') for k in keys[:LIMIT]]
    return ' | '.join(shown)
