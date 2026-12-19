"""Says when a file ported by hand has fallen behind the main build's.

    python tools/port_overlays.py                      list the stale ones
    python tools/port_overlays.py --accept PATH...     record that these overlays are up to date

Everything else in forge1201/ is generated from src/main/java on each build. A file under forge1201/overlay/ replaces the
generated one, so a change to the main file reaches 1.20.1 only if somebody makes it there too. forge1201/overlay.lock
holds a hash of each main file as its overlay was last matched to it; test_port_overlays.py (CI's tool tests) fails
when one differs. Accept only after reading the main file's change and carrying what applies into the overlay.
"""
import argparse
import hashlib
import os
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main_hashes(root=REPO):
    """overlay path -> hash of the main build's file it replaces, for each overlay that replaces one."""
    overlay = os.path.join(root, 'forge1201', 'overlay')
    found = {}
    for folder, _, files in os.walk(overlay):
        for name in files:
            rel = os.path.relpath(os.path.join(folder, name), overlay).replace(os.sep, '/')
            main = os.path.join(root, 'src', 'main', 'java', rel)
            if os.path.isfile(main):
                with open(main, 'rb') as f:
                    found[rel] = hashlib.sha256(f.read().replace(b'\r\n', b'\n')).hexdigest()[:16]
    return found


def read_lock(root=REPO):
    path = os.path.join(root, 'forge1201', 'overlay.lock')
    if not os.path.exists(path):
        return {}
    with open(path, encoding='utf-8') as f:
        return {line.split()[1]: line.split()[0] for line in f if line.strip() and not line.startswith('#')}


def stale(root=REPO):
    """One line for each overlay whose main file changed, is new to the lock, or left the lock behind."""
    now, locked = main_hashes(root), read_lock(root)
    out = [f'{p}: src/main/java/{p} changed since the overlay was matched to it' for p in now
           if p in locked and now[p] != locked[p]]
    out += [f'{p}: not in forge1201/overlay.lock yet' for p in now if p not in locked]
    out += [f'{p}: in the lock, but the overlay or the main file is gone' for p in locked if p not in now]
    return sorted(out)


def accept(paths, root=REPO):
    now, locked = main_hashes(root), read_lock(root)
    for path in paths:
        path = path.replace('\\', '/').split('forge1201/overlay/')[-1].split('src/main/java/')[-1]
        if path in now:
            locked[path] = now[path]
        elif locked.pop(path, None) is None:
            sys.exit(f'{path}: no overlay replaces a main file of that path')
    with open(os.path.join(root, 'forge1201', 'overlay.lock'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('# Written by tools/port_overlays.py --accept: the main file each overlay was last matched to\n')
        f.writelines(f'{locked[p]} {p}\n' for p in sorted(locked))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--accept', nargs='+', metavar='PATH')
    args = parser.parse_args()
    if args.accept:
        accept(args.accept)
    problems = stale()
    print('\n'.join(problems) or 'every overlay matches the main build')
    sys.exit(1 if problems else 0)


if __name__ == '__main__':
    main()
