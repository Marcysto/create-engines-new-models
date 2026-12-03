"""Lines a person typed straight into a shipped lang file instead of translations/<code>/human.json.

That is the first thing a Minecraft modder tries, so it has to work: the harness never overwrites such a line. It recognises one
as a text it did not make (not in the machine's state, not in human.json, not a line a person had there before), refuses to
rebuild over it, says so in plain words, and `--adopt` moves it into human.json, where it is kept like any other person's line."""
from .layout import english_hash, read_json, write_json
from .resolve import State


def claimed(layout, code):
    """Hashes of every text the harness or a person already accounts for in this language (a removed line counts until the
    next rebuild, so taking a line out of human.json does not look like a hand edit)."""
    state = State.load(read_json(layout.state(code), {}))
    texts = [e['t'] for e in state.entries.values() if 't' in e]
    texts += [r['t'] for r in state.rejected.values() if 't' in r]
    texts += [v for v in read_json(layout.human(code), {}).values() if isinstance(v, str)]
    return {english_hash(t) for t in texts} | {s['t'] for s in state.human_seen.values() if 't' in s}


def unclaimed(layout, language, english):
    """key -> text for the lines of the shipped file that nobody has accounted for, among the keys the English has."""
    known = claimed(layout, language.code)
    shipped = read_json(layout.out(language.code), {})
    return {k: v for k, v in shipped.items() if k in english and isinstance(v, str) and english_hash(v) not in known}


def adopt(layout, language, english):
    """Move the unclaimed lines into human.json. Returns (adopted keys, keys where human.json already says something else; those
    keep what human.json says)."""
    lines = unclaimed(layout, language, english)
    human = read_json(layout.human(language.code), {})
    adopted, conflicts = [], []
    for key, text in sorted(lines.items()):
        if key in human and human[key] != text:
            conflicts.append(key)
        else:
            human[key] = text
            adopted.append(key)
    if adopted:
        write_json(layout.human(language.code), human)
    return adopted, conflicts


def advice(code, count):
    return ('%s: %d line(s) were typed straight into %s.json instead of translations/%s/human.json. Nothing was changed. '
            'Run python tools/translate.py --adopt --lang %s to keep them as your own lines (it rebuilds the file with them in).'
            % (code, count, code, code, code))
