#!/usr/bin/env python3
"""
Summarises a javac log from the port: where the errors are and what they are about.

  errors.py LOG              counts by package, message, missing package and symbol
  errors.py LOG PATH...      each error in the files whose path starts with a PATH, with the source line
"""
import collections
import re
import sys

ERROR = re.compile(r'(?:ported|src[\\/]main)[\\/]java[\\/]com[\\/]createengines[\\/]([^:]+):(\d+): error: (.*)')


def parse(lines):
    """(file, line, message, source line, missing symbol) for each error."""
    found = []
    for i, line in enumerate(lines):
        m = ERROR.search(line)
        if not m:
            continue
        source = lines[i + 1].strip() if i + 1 < len(lines) else ''
        symbol = ''
        for after in lines[i + 1:i + 8]:
            if ': error: ' in after:
                break
            s = re.search(r'symbol:\s+(.*)', after)
            if s:
                symbol = s.group(1)
                break
        found.append((m.group(1).replace('\\', '/'), int(m.group(2)), m.group(3), source, symbol))
    return found


def summary(text, errs):
    print(len(errs), 'errors in', len({e[0] for e in errs}), 'files')
    for k, v in collections.Counter(e[0].split('/')[0] for e in errs).most_common():
        print('  ', v, k)
    print('messages:')
    for k, v in collections.Counter(re.sub(r'\s+', ' ', e[2])[:80] for e in errs).most_common(12):
        print('  ', v, k)
    print('packages that do not exist:')
    for k, v in collections.Counter(re.findall(r'error: package ([\w.]+) does not exist', text)).most_common(40):
        print('  ', v, k)
    print('missing symbols:')
    for k, v in collections.Counter(re.findall(r'symbol:\s+(?:class|variable|method) (\w+)', text)).most_common(40):
        print('  ', v, k)


def main():
    text = open(sys.argv[1], encoding='utf-8', errors='replace').read()
    errs = parse(text.split('\n'))
    wanted = tuple(sys.argv[2:])
    if not wanted:
        summary(text, errs)
        return
    current = None
    for path, number, message, source, symbol in errs:
        if not path.startswith(wanted):
            continue
        if path != current:
            current = path
            print('==', path)
        print(f'  {number}: {message[:60]} | {source[:110]}' + (f' | {symbol[:50]}' if symbol else ''))


if __name__ == '__main__':
    main()
