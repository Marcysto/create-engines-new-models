"""Working out, for one language, what to ship and what is left to do. Pure: it reads dictionaries and changes nothing on disk.

The machine's work is kept by the hash of the English it came from, so a line that only moved to another key (a Ponder text
inserted above it) keeps its translation, and a line whose English changed is translated again. A person's text wins over the
machine's; when the English under it changes it is set aside (never shipped, never deleted) and reported."""
import fnmatch
from dataclasses import dataclass, field

from . import checks
from .layout import english_hash


@dataclass
class State:
    entries: dict = field(default_factory=dict)     # key -> {"h": english hash, "t": text}
    rejected: dict = field(default_factory=dict)    # key -> {"h": hash, "t": last try, "why": [problems]}
    human_seen: dict = field(default_factory=dict)  # key -> {"h": english hash, "t": hash of the person's text}

    @classmethod
    def load(cls, raw):
        raw = raw or {}
        return cls(dict(raw.get('machine', {})), dict(raw.get('rejected', {})), dict(raw.get('human_seen', {})))

    def dump(self):
        return {'machine': self.entries, 'rejected': self.rejected, 'human_seen': self.human_seen}


@dataclass
class Resolved:
    out: dict = field(default_factory=dict)          # what ships: key -> text
    state: State = field(default_factory=State)      # the state after pruning and moving
    todo: dict = field(default_factory=dict)         # english hash -> english text still to translate
    todo_keys: dict = field(default_factory=dict)    # english hash -> [keys]
    missing: list = field(default_factory=list)      # no translation at all
    stale: list = field(default_factory=list)        # a translation existed but the English changed
    rejected: list = field(default_factory=list)     # tried and failed the checks, English shown
    set_aside: list = field(default_factory=list)    # a person's text whose English changed under it
    orphans: list = field(default_factory=list)      # a person's text for a key that no longer exists
    bad_human: dict = field(default_factory=dict)    # key -> problems; a person's text that would break the game
    pruned: list = field(default_factory=list)       # machine entries dropped (key gone)

    @property
    def chars(self):
        return sum(len(t) for t in self.todo.values())


def forced(keys, patterns):
    return [k for k in keys if any(fnmatch.fnmatchcase(k, p) for p in patterns)]


def resolve(english, human, state, language, glossary, force=(), retry=False):
    """force: key patterns to translate again even though they are fine. retry: translate rejected ones again."""
    r = Resolved()
    human = human or {}
    by_hash = {e['h']: e['t'] for e in state.entries.values() if 'h' in e and 't' in e}
    redo = set(forced(english, force))
    new = State()

    for key, text in english.items():
        h = english_hash(text)
        mine = human.get(key)
        if mine is not None:
            seen = state.human_seen.get(key)
            same_text = seen is not None and seen['t'] == english_hash(mine)
            if seen is None or seen['h'] == h or not same_text:
                # new, or confirmed against this English, or edited since it was last seen (the person looked at it again)
                problems = checks.check(key, text, mine, language, glossary)
                if problems:
                    r.bad_human[key] = problems
                else:
                    new.human_seen[key] = {'h': h, 't': english_hash(mine)}
                    r.out[key] = mine
                    kept = state.entries.get(key)
                    if kept and kept.get('h') == h:
                        new.entries[key] = kept        # the machine's text stays on file, in case theirs is removed
                    continue
            else:
                new.human_seen[key] = seen          # keep, so it stays set aside until they edit it
                r.set_aside.append(key)
        if key in redo:
            r.missing.append(key)
            _todo(r, h, text, key)
            continue
        entry = state.entries.get(key)
        if entry and entry.get('h') == h:
            new.entries[key] = entry
            r.out[key] = entry['t']
            continue
        if h in by_hash and not (state.rejected.get(key, {}).get('h') == h):
            new.entries[key] = {'h': h, 't': by_hash[h]}
            r.out[key] = by_hash[h]
            continue
        (r.stale if entry else r.missing).append(key)
        rej = state.rejected.get(key)
        if rej and rej.get('h') == h and not retry:
            new.rejected[key] = rej
            r.rejected.append(key)
            continue
        _todo(r, h, text, key)

    r.orphans = sorted(k for k in human if k not in english)
    r.pruned = sorted(k for k in state.entries if k not in english)
    r.state = new
    return r


def restrict(r, patterns):
    """Keep only the lines matching the patterns in the work still to do (--keys: redo these and nothing else)."""
    keep = set(forced([k for keys in r.todo_keys.values() for k in keys], patterns))
    for h in list(r.todo_keys):
        r.todo_keys[h] = [k for k in r.todo_keys[h] if k in keep]
        if not r.todo_keys[h]:
            del r.todo_keys[h]
            del r.todo[h]
    return r


def _todo(r, h, text, key):
    r.todo[h] = text
    r.todo_keys.setdefault(h, []).append(key)
