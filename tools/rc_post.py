#!/usr/bin/env python3
"""Builds both release candidate jars and posts them to the early access channel. Tests are not run.

    python tools/rc_post.py changes                 the next rc number and what changed since the last posted rc
    python tools/rc_post.py build                   build both jars as that rc into ../create-engines-rc-out
    python tools/rc_post.py preview --notes FILE    print the exact message and attachments, send nothing
    python tools/rc_post.py post --notes FILE       send it (only after the author has approved the preview)

FILE holds the tester-facing bullet list, one "- " line per feature. The rc number comes from the jar names already in the
channel (2.9.0-rc.1 posted means the next 2.9.0 build is rc.2, and 2.10.0 starts at rc.1), so nothing is stored in the repo
and it works from either account. --version X.Y.Z overrides gradle.properties. The bot token is BOT_TOKEN (or
DISCORD_BOT_TOKEN), as for discord_feedback.py.
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import urllib.error
import urllib.request
import uuid

import ce_run
import discord_feedback

CHANNEL = '1576034465954930708'   # early-access-builds
ROLE = '1576039899562512564'      # QA Team
INFO = '1579022089707327658'      # qa-info
REPO = ce_run.REPO
OUT = os.path.join(os.path.dirname(REPO), 'create-engines-rc-out')
SOURCE = os.path.join(os.path.dirname(REPO), 'create-engines-rc')
JAR_NAME = re.compile(r'create_engines-(\d+\.\d+\.\d+)-rc\.(\d+)')
FOOTER = re.compile(r'^-# build ([0-9a-f]{7,40})\b', re.M)
MAX_MESSAGE, MAX_FILE = 2000, 10 * 1024 * 1024   # an unboosted server
# Loader in the file name, the folder gradlew runs on, Minecraft version
BUILDS = [('neoforge', '', '1.21.1'), ('forge', 'forge1201', '1.20.1')]


def jar_name(version, rc, loader, minecraft):
    return f'create_engines-{version}-rc.{rc}_{loader}-{minecraft}.jar'


def rc_posts(messages):
    """[(version, rc, message)] for every message that attached a candidate, oldest first."""
    found = []
    for message in sorted(messages, key=lambda m: int(m['id'])):
        for attachment in message.get('attachments', []):
            match = JAR_NAME.match(attachment['filename'])
            if match:
                found.append((match.group(1), int(match.group(2)), message))
                break
    return found


def next_rc(posts, version):
    return 1 + max((rc for v, rc, _ in posts if v == version), default=0)


def compose(candidate, previous, notes, commit):
    """candidate is "2.9.0-rc.2"; previous is the last candidate or release testers had ("2.9.0-rc.1", "2.9.2"), None if none."""
    since = f'new since {previous}' if previous else 'new stuff'
    return (f'## \U0001f9ea fresh off the dyno: {candidate}\n'
            f'<@&{ROLE}> two new jars on the bench, go break them. keep everything in <#{INFO}> in mind while you do.\n\n'
            f'{since}:\n{notes.strip()}\n\n'
            f'-# build {commit}')


def check_notes(text):
    lines = [l for l in text.strip().splitlines() if l.strip()]
    if not lines:
        sys.exit('the notes file is empty')
    bad = [l for l in lines if not l.lstrip().startswith('- ')]
    if bad:
        sys.exit(f'every line of the notes is a "- " bullet; not: {bad[0]!r}')


def token():
    value = os.environ.get('BOT_TOKEN') or os.environ.get('DISCORD_BOT_TOKEN')
    if not value:
        sys.exit('Set BOT_TOKEN (or DISCORD_BOT_TOKEN) in your environment, not in a file in the repo.')
    return value


def channel_posts():
    messages, before = [], None
    for _ in range(10):
        params = {'limit': 100, **({'before': before} if before else {})}
        page = discord_feedback.call(token(), f'/channels/{CHANNEL}/messages', params)
        if page is None:
            sys.exit('cannot read the early access channel: the rc number would be a guess')
        messages += page
        posts = rc_posts(messages)
        if len(page) < 100:
            return posts
        before = page[-1]['id']
    return rc_posts(messages)


def git(*args):
    return subprocess.run(['git', *args], cwd=REPO, capture_output=True, text=True, encoding='utf-8',
                          check=True).stdout.strip()


def commit_of(message):
    """The commit a posted candidate was built from: its footer, else the last commit before it was posted."""
    match = FOOTER.search(message.get('content', ''))
    if match:
        return git('rev-parse', '--short=8', match.group(1))
    return git('rev-list', '-1', '--abbrev=8', '--abbrev-commit', f'--before={message["timestamp"]}', 'HEAD')


def mod_version():
    with open(os.path.join(REPO, 'gradle.properties'), encoding='utf-8') as f:
        return re.search(r'^mod_version=(\d+\.\d+\.\d+)\s*$', f.read(), re.M).group(1)


def baseline(posts):
    """(label, commit, message) of what testers last had: the last posted candidate or the last release tag, whichever is
    newer. message is None for a release. None when there is neither."""
    candidate = None
    if posts:
        version, rc, message = posts[-1]
        candidate = (f'{version}-rc.{rc}', commit_of(message), message)
    try:
        tag = git('describe', '--tags', '--abbrev=0', '--match', 'v[0-9]*', 'HEAD')
    except subprocess.CalledProcessError:
        return candidate
    release = (tag.lstrip('v'), git('rev-list', '-1', '--abbrev=8', '--abbrev-commit', tag), None)
    if candidate is None:
        return release
    if subprocess.run(['git', 'merge-base', '--is-ancestor', candidate[1], release[1]], cwd=REPO).returncode == 0:
        return release
    if subprocess.run(['git', 'merge-base', '--is-ancestor', release[1], candidate[1]], cwd=REPO).returncode == 0:
        return candidate
    # Neither is behind the other (merged branches): the later commit date
    return max(candidate, release, key=lambda b: int(git('log', '-1', '--format=%ct', b[1])))


def changes(version, posts):
    print(f'next: {version}-rc.{next_rc(posts, version)}')
    base = baseline(posts)
    if base is None:
        print('no candidate has been posted and no release is tagged: list what is new in the mod')
        return
    label, since, message = base
    print(f'testers last had: {label}, commit {since}')
    if message is not None:
        print(f'(posted {message["timestamp"][:10]})')
        print('\n--- its message\n' + message.get('content', ''))
    print('\n--- commits since\n' + git('log', '--format=%h %s', f'{since}..HEAD'))
    print('\n--- public changelog lines added since')
    diff = git('diff', '-U0', f'{since}..HEAD', '--', 'docs/LISTING.md')
    print('\n'.join(l[1:] for l in diff.splitlines() if l.startswith('+') and not l.startswith('+++')))


def export_head():
    """A fresh copy of HEAD beside the checkout, so no one's uncommitted work goes into the jars."""
    if os.path.exists(SOURCE) and not os.path.exists(os.path.join(SOURCE, ce_run.MARKER)):
        sys.exit(f'{SOURCE} was not made by this script (no {ce_run.MARKER}): move it away first')
    shutil.rmtree(SOURCE, ignore_errors=True)
    os.makedirs(SOURCE, exist_ok=True)
    open(os.path.join(SOURCE, ce_run.MARKER), 'w').close()
    with tempfile.TemporaryFile() as archive:
        subprocess.run(['git', 'archive', '--format=tar', 'HEAD'], cwd=REPO, stdout=archive, check=True)
        archive.seek(0)
        with tarfile.open(fileobj=archive) as tar:
            tar.extractall(SOURCE, filter='data')
    return SOURCE


def build(version, rc):
    left_out = git('status', '--porcelain', '--', 'src', 'sim', 'forge1201')
    if left_out:
        print('not in the jars, because it is not committed:\n' + left_out)
    commit = git('rev-parse', '--short=8', 'HEAD')
    root = export_head()
    os.makedirs(OUT, exist_ok=True)
    built = {}
    for loader, folder, minecraft in BUILDS:
        libs = os.path.join(root, folder, 'build', 'libs')
        shutil.rmtree(libs, ignore_errors=True)
        command = [os.path.join(root, 'gradlew.bat' if os.name == 'nt' else 'gradlew'), 'assemble',
                   f'-Pmod_version={version}-rc.{rc}', '--console=plain']
        if folder:
            command += ['--project-dir', folder, '-Pgenerated']
        log = os.path.join(OUT, f'build-{loader}.log')
        print(f'building {loader} {minecraft} (log: {log})', flush=True)
        with open(log, 'wb') as sink:
            code = subprocess.run(command, cwd=root, stdout=sink, stderr=subprocess.STDOUT).returncode
        jar = os.path.join(libs, f'create_engines-{version}-rc.{rc}-{minecraft}.jar')
        if code != 0 or not os.path.exists(jar):
            tail = '\n'.join(ce_run.read_lines(log)[-30:])
            sys.exit(f'{loader} build failed (gradle exit {code}, wanted {jar}):\n{tail}')
        built[loader] = jar_name(version, rc, loader, minecraft)
        shutil.copyfile(jar, os.path.join(OUT, built[loader]))
    with open(os.path.join(OUT, 'build.json'), 'w', encoding='utf-8') as f:
        json.dump({'version': version, 'rc': rc, 'commit': commit, 'jars': list(built.values())}, f, indent=2)
    print(f'built {version}-rc.{rc} from {commit} into {OUT}')


def prepared(version, posts, notes_path):
    """The message and jar paths to send, from the last build and the notes file."""
    record = os.path.join(OUT, 'build.json')
    if not os.path.exists(record):
        sys.exit('nothing built yet: run "build" first')
    with open(record, encoding='utf-8') as f:
        info = json.load(f)
    wanted = (version, next_rc(posts, version))
    if (info['version'], info['rc']) != wanted:
        sys.exit(f'the built jars are {info["version"]}-rc.{info["rc"]} but the next candidate is '
                 f'{wanted[0]}-rc.{wanted[1]}: run "build" again')
    head = git('rev-parse', '--short=8', 'HEAD')
    if head != info['commit']:
        print(f'note: built from {info["commit"]}, HEAD is now {head}; rebuild to include the newer commits')
    with open(notes_path, encoding='utf-8-sig') as f:
        notes = f.read()
    check_notes(notes)
    base = baseline(posts)
    previous = base[0] if base else None
    content = compose(f'{info["version"]}-rc.{info["rc"]}', previous, notes, info['commit'])
    if len(content) > MAX_MESSAGE:
        sys.exit(f'the message is {len(content)} characters, Discord allows {MAX_MESSAGE}: shorten the notes')
    jars = [os.path.join(OUT, name) for name in info['jars']]
    for jar in jars:
        if os.path.getsize(jar) > MAX_FILE:
            sys.exit(f'{os.path.basename(jar)} is over the {MAX_FILE // 1024 // 1024} MB upload limit')
    return content, jars


def multipart(content, files):
    """(body, content type) for a message with attachments. files is [(name, bytes)]."""
    boundary = uuid.uuid4().hex
    # Only the QA role can be pinged, whatever the notes say
    payload = {'content': content, 'allowed_mentions': {'parse': [], 'roles': [ROLE]},
               'attachments': [{'id': i, 'filename': name} for i, (name, _) in enumerate(files)]}
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="payload_json"\r\n'
            f'Content-Type: application/json\r\n\r\n{json.dumps(payload)}\r\n').encode('utf-8')
    for i, (name, data) in enumerate(files):
        body += (f'--{boundary}\r\nContent-Disposition: form-data; name="files[{i}]"; filename="{name}"\r\n'
                 f'Content-Type: application/java-archive\r\n\r\n').encode('utf-8') + data + b'\r\n'
    return body + f'--{boundary}--\r\n'.encode('utf-8'), f'multipart/form-data; boundary={boundary}'


def send(content, jars):
    files = []
    for jar in jars:
        with open(jar, 'rb') as f:
            files.append((os.path.basename(jar), f.read()))
    body, content_type = multipart(content, files)
    request = urllib.request.Request(f'{discord_feedback.API}/channels/{CHANNEL}/messages', data=body, headers={
        'Authorization': f'Bot {token()}', 'Content-Type': content_type,
        'User-Agent': 'DiscordBot (rc-poster, 1.0)'})
    # No retry: a second attempt after a lost reply would ping the team twice
    try:
        with urllib.request.urlopen(request, timeout=300) as reply:
            return json.load(reply)
    except urllib.error.HTTPError as e:
        sys.exit(f'Discord refused the post: HTTP {e.code} {e.read().decode("utf-8", "replace")}')


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('command', choices=['changes', 'build', 'preview', 'post'])
    parser.add_argument('--notes')
    parser.add_argument('--version')
    args = parser.parse_args()
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    version = args.version or mod_version()
    if args.command in ('preview', 'post') and not args.notes:
        sys.exit(f'{args.command} needs --notes FILE')
    posts = channel_posts()
    if args.command == 'changes':
        changes(version, posts)
    elif args.command == 'build':
        build(version, next_rc(posts, version))
    else:
        content, jars = prepared(version, posts, args.notes)
        print(content)
        print('\nattachments:')
        for jar in jars:
            print(f'  {os.path.basename(jar)}  ({os.path.getsize(jar) / 1e6:.1f} MB)')
        if args.command == 'preview':
            print('\n(preview only, nothing sent)')
        else:
            message = send(content, jars)
            print(f'\nposted: message {message["id"]} in channel {CHANNEL}')


if __name__ == '__main__':
    main()
