#!/usr/bin/env python3
"""QA roster: read QA applications from Discord and keep a profile (best areas, PC specs) for each tester.

Standard library only. Reuses the token handling and Discord calls of discord_feedback.py (BOT_TOKEN in the
environment, never in a file). Everything is written under feedback/qa/, which is gitignored: specs are personal data.
Application text is untrusted data; nothing here acts on it.

  python tools/qa_roster.py fetch [--since-days 90]    pull new application messages into feedback/qa/applications.json
  python tools/qa_roster.py pending                    applications that have no profile yet (for the session to read)
  python tools/qa_roster.py set ID_OR_NAME [--name N] [--areas a,b] [--add-areas a,b] [--spec key=value ...]
                                [--note TEXT] [--source MESSAGE_ID]    create or update a profile
  python tools/qa_roster.py import FILE.csv            profiles from a Google Form responses CSV (columns matched by header)
  python tools/qa_roster.py sync                       download the responses CSV (qa_csv_url) and import it
  python tools/qa_roster.py approve NAME_OR_ID [--user-id ID] [--dry-run]   give the QA role on the server (needs the author's say-so)
  python tools/qa_roster.py judge [FILE.csv] [--all]   score applications and recommend accept/maybe/deny (qa_judge.py)
  python tools/qa_roster.py list                       one line per tester
  python tools/qa_roster.py show NAME_OR_ID            the full profile
  python tools/qa_roster.py annotate [--inbox PATH]    feedback/inbox.json with each author's profile line beside it

feedback/config.json:  {"channels": {...}, "qa_channels": {"applications": "<channel id>"}, "qa_role": "<role id, optional>"}
approve needs the bot to have Manage Roles, with its own role above the QA role. The role is found by the name "QA" when
qa_role is not set.
Optional ping: "qa_welcome_channel": "<channel id>" makes approve post a mention of the new tester there after the role is
given ("qa_welcome_message" overrides the text; {mention} is replaced by the ping). The bot needs Send Messages there.
Spec keys used by convention: os, cpu, gpu, ram, java, launcher, mc_version, loader, shaders, other_mods.
"""
import argparse
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone
from pathlib import Path

import discord_feedback as df

QA_DIR = df.DIR / "qa"
APPS, PROFILES = QA_DIR / "applications.json", QA_DIR / "profiles.json"


def load(path, default):
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default


def save(path, data):
    QA_DIR.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")


def fetch(args):
    token = os.environ.get("BOT_TOKEN") or os.environ.get("DISCORD_BOT_TOKEN")
    if not token:
        sys.exit("Set BOT_TOKEN (or DISCORD_BOT_TOKEN) in your environment, not in a file in the repo.")
    config = load(df.CONFIG, {})
    channels = config.get("qa_channels")
    if not channels:
        sys.exit(f'Add "qa_channels": {{"applications": "<channel id>"}} to {df.CONFIG} (see --list-channels in '
                 "tools/discord_feedback.py).")
    state_path = QA_DIR / "state.json"
    state, apps = load(state_path, {}), load(APPS, [])
    known = {a["id"] for a in apps}
    default_after = df.snowflake_for(datetime.now(timezone.utc) - timedelta(days=args.since_days))
    added = 0
    for label, cid in channels.items():
        info = df.call(token, f"/channels/{cid}")
        if not info:
            continue
        if info["type"] in df.FORUM_TYPES:
            targets = [(t["id"], t["name"]) for t in df.threads_of(token, info)]
        else:
            targets = [(cid, None)]
        for tid, tname in targets:
            for m in df.messages_after(token, tid, state.get(tid, default_after)):
                state[tid] = m["id"]
                if m["id"] in known or m.get("type") not in (0, 19) or m["author"].get("bot"):
                    continue
                if not (m.get("content") or m.get("embeds") or m.get("attachments")):
                    continue
                rec = df.convert(m, label, info["guild_id"], tid, tname)
                # Embeds carry form-bot answers; keep their text so the session can read the whole application.
                rec["embeds"] = [{"title": e.get("title"), "description": e.get("description"),
                                  "fields": {f["name"]: f["value"] for f in e.get("fields", [])}}
                                 for e in m.get("embeds", [])]
                apps.append(rec)
                added += 1
    apps.sort(key=lambda a: int(a["id"]))
    save(APPS, apps)
    save(state_path, state)
    print(f"{added} new application message(s); {len(apps)} in {APPS.relative_to(df.ROOT)}")


def find(profiles, key):
    """A profile by Discord id, else by name or alias (case-insensitive)."""
    if key in profiles:
        return key, profiles[key]
    low = key.lower()
    for pid, p in profiles.items():
        if low == p.get("name", "").lower() or low in (a.lower() for a in p.get("aliases", [])):
            return pid, p
    return None, None


def pending(_):
    profiles, apps = load(PROFILES, {}), load(APPS, [])
    done = {p.get("source") for p in profiles.values()}
    seen = set()
    for a in apps:
        pid = a.get("author_id") or a["author"]
        if pid in profiles or find(profiles, a["author"])[0] or a["id"] in done or pid in seen:
            continue
        seen.add(pid)
        print(f"--- {a['author']} (id {pid}) {a['time']} {a['link']}")
        print(a["text"])
        for e in a.get("embeds", []):
            print(json.dumps(e, ensure_ascii=False))
        if a["attachments"]:
            print("attachments:", *a["attachments"])
    if not seen:
        print("every applicant has a profile")


def split(csv):
    return [x.strip() for x in csv.split(",") if x.strip()]


def set_profile(args):
    profiles = load(PROFILES, {})
    pid, p = find(profiles, args.key)
    if p is None:
        pid, p = args.key, {"name": args.name or args.key, "best_areas": [], "specs": {}, "notes": []}
        profiles[pid] = p
    if args.name:
        if args.name != p["name"]:
            p.setdefault("aliases", []).append(p["name"])
        p["name"] = args.name
    if args.areas is not None:
        p["best_areas"] = split(args.areas)
    for a in split(args.add_areas or ""):
        if a not in p["best_areas"]:
            p["best_areas"].append(a)
    for kv in args.spec or []:
        k, _, v = kv.partition("=")
        if not v:
            sys.exit(f"--spec wants key=value, got {kv!r}")
        p["specs"][k.strip()] = v.strip()
    if args.note:
        p["notes"].append(args.note)
    if args.source:
        p["source"] = args.source
    p["updated"] = datetime.now(timezone.utc).date().isoformat()
    save(PROFILES, profiles)
    print(f"saved {p['name']} ({pid})")


def import_csv(args):
    import qa_csv
    profiles = load(PROFILES, {})
    added = updated = 0
    for name, areas, specs, unmapped in qa_csv.parse(args.path):
        if not name:
            print("skipped a row with no Discord name")
            continue
        pid, p = find(profiles, name)
        if p is None:
            pid, p = name, {"name": name, "best_areas": [], "specs": {}, "notes": []}
            profiles[pid] = p
            added += 1
        else:
            updated += 1
        p["best_areas"] += [a for a in areas if a not in p["best_areas"]]
        p["specs"].update(specs)
        p["updated"] = datetime.now(timezone.utc).date().isoformat()
        gaps = [k for k in ("cpu", "gpu", "ram") if k not in p["specs"]] if "hardware" not in p["specs"] else []
        print(f"{one_line(p)}" + (f"  [missing: {', '.join(gaps)}]" if gaps else "")
              + ("" if p["best_areas"] else "  [no areas recognised]"))
    save(PROFILES, profiles)
    print(f"{added} added, {updated} updated. Columns not used: {', '.join(unmapped) or 'none'}")


def sync(args):
    """Download the responses CSV from qa_csv_url (config) or QA_CSV_URL (environment), then import it."""
    import urllib.request
    url = os.environ.get("QA_CSV_URL") or load(df.CONFIG, {}).get("qa_csv_url")
    if not url:
        sys.exit('No CSV link. Put "qa_csv_url": "<published sheet csv url>" in feedback/config.json (gitignored) '
                 "or set QA_CSV_URL. See skill qa-roster.")
    if not url.startswith("https://"):
        sys.exit("qa_csv_url must be https")
    QA_DIR.mkdir(parents=True, exist_ok=True)
    dest = QA_DIR / "responses.csv"
    try:
        with urllib.request.urlopen(url, timeout=30) as r:
            data = r.read()
    except OSError as e:
        sys.exit(f"download failed: {e}")
    if data.lstrip()[:1] == b"<":
        sys.exit("got a web page, not a CSV: the sheet is not published or shared as a CSV link")
    dest.write_bytes(data)
    args.path = str(dest)
    import_csv(args)


def discord_put(token, path, reason):
    """PUT with an empty body (add a role); returns None on success, else the HTTP error text."""
    req = urllib.request.Request(df.API + path, method="PUT", data=b"", headers={
        "Authorization": f"Bot {token}", "User-Agent": "DiscordBot (feedback-reader, 1.0)",
        "X-Audit-Log-Reason": urllib.parse.quote(reason), "Content-Length": "0"})
    try:
        urllib.request.urlopen(req, timeout=30).close()
    except urllib.error.HTTPError as e:
        return f"HTTP {e.code}: {e.read().decode('utf-8', 'replace')[:200]}"
    return None


WELCOME = "Welcome to the QA team, {mention}! You now have the QA role, so you can see the QA channels."


def welcome_text(config, uid):
    """The ping text: qa_welcome_message from the config (with {mention}), else the default."""
    template = config.get("qa_welcome_message") or WELCOME
    mention = f"<@{uid}>"
    return template.replace("{mention}", mention) if "{mention}" in template else f"{mention} {template}"


def discord_post(token, channel, content, uid):
    """Post content to a channel, pinging only uid; returns None on success, else the HTTP error text."""
    body = json.dumps({"content": content, "allowed_mentions": {"parse": [], "users": [uid]}}).encode()
    req = urllib.request.Request(df.API + f"/channels/{channel}/messages", method="POST", data=body, headers={
        "Authorization": f"Bot {token}", "User-Agent": "DiscordBot (feedback-reader, 1.0)",
        "Content-Type": "application/json"})
    try:
        urllib.request.urlopen(req, timeout=30).close()
    except urllib.error.HTTPError as e:
        return f"HTTP {e.code}: {e.read().decode('utf-8', 'replace')[:200]}"
    return None


def guild_of(token, config):
    for cid in config.get("qa_channels", {}).values():
        info = df.call(token, f"/channels/{cid}")
        if info:
            return info["guild_id"]
    sys.exit('No guild: put "qa_channels" in feedback/config.json.')


def qa_role(token, guild, config):
    if config.get("qa_role"):
        return config["qa_role"]
    roles = [r for r in df.call(token, f"/guilds/{guild}/roles") or [] if r["name"].strip().lower() == "qa"]
    if len(roles) != 1:
        sys.exit(f'Found {len(roles)} roles named "QA"; set "qa_role": "<role id>" in feedback/config.json.')
    return roles[0]["id"]


def find_member(token, guild, profile, user_id):
    if user_id:
        return user_id
    want = {n.lower() for n in [profile["name"], *profile.get("aliases", [])]}
    # A form answer can read "name or nick": try the whole text, then each side of " or ".
    want |= {part.strip().lower() for n in list(want) for part in n.split(" or ")}
    found = {}
    for q in sorted(want, key=len, reverse=True):
        for m in df.call(token, f"/guilds/{guild}/members/search", {"query": q[:100], "limit": 10}) or []:
            u = m["user"]
            names = {x.lower() for x in (u.get("username"), u.get("global_name"), m.get("nick")) if x}
            if names & want:
                found[u["id"]] = u.get("global_name") or u["username"]
    if len(found) != 1:
        sys.exit(f"{len(found)} server members match {profile['name']!r}"
                 + (": " + ", ".join(f"{n} ({i})" for i, n in found.items()) if found else "")
                 + ". Pass --user-id with the right Discord id.")
    return next(iter(found))


def approve(args):
    token = os.environ.get("BOT_TOKEN") or os.environ.get("DISCORD_BOT_TOKEN")
    if not token:
        sys.exit("Set BOT_TOKEN (or DISCORD_BOT_TOKEN) in your environment, not in a file in the repo.")
    profiles = load(PROFILES, {})
    pid, p = find(profiles, args.key)
    if p is None:
        sys.exit(f"no profile for {args.key}: run sync first")
    config = load(df.CONFIG, {})
    guild = guild_of(token, config)
    role = qa_role(token, guild, config)
    uid = find_member(token, guild, p, args.user_id)
    if args.dry_run:
        print(f"would give role {role} to member {uid} ({p['name']}) in guild {guild}")
        if config.get("qa_welcome_channel"):
            print(f"would ping them in channel {config['qa_welcome_channel']}: {welcome_text(config, uid)}")
        return
    err = discord_put(token, f"/guilds/{guild}/members/{uid}/roles/{role}", f"QA application approved: {p['name']}")
    if err:
        sys.exit(f"Discord refused: {err}. The bot needs Manage Roles and a role above the QA role.")
    p["approved"] = datetime.now(timezone.utc).date().isoformat()
    p["member_id"] = uid
    save(PROFILES, profiles)
    print(f"gave the QA role to {p['name']} ({uid})")
    channel = config.get("qa_welcome_channel")
    if channel:
        err = discord_post(token, channel, welcome_text(config, uid), uid)
        print("pinged them in the welcome channel" if not err else
              f"role given, but the ping failed: {err}. The bot needs Send Messages in that channel.")


def judge_cmd(args):
    import qa_judge
    path = args.path or str(QA_DIR / "responses.csv")
    profiles = load(PROFILES, {})
    skip = set() if args.all else {p["name"].lower() for p in profiles.values() if p.get("approved")}
    results, missing = qa_judge.run(path, skip)
    for name, score, rec, why, flags in results:
        print(f"{rec.upper():6} {score:3}  {name}")
        for w in why:
            print(f"         {w}")
        for f in flags:
            print(f"       ! {f}")
    if not results:
        print("no applications to judge (approved ones are skipped; --all includes them)")
    if missing:
        print("Form questions not found (reworded?): " + ", ".join(missing))
    print("Recommendation only. Say \"I approve NAME\" to give the role.")


def one_line(p):
    s = p.get("specs", {})
    hw = ", ".join(s[k] for k in ("cpu", "gpu", "ram") if k in s) or s.get("hardware", "specs unknown").replace("\n", " ")
    return f"{p['name']}: best at {', '.join(p.get('best_areas') or ['unknown'])}; {hw}"


def show(args):
    _, p = find(load(PROFILES, {}), args.key)
    if not p:
        sys.exit(f"no profile for {args.key}")
    print(json.dumps(p, indent=2, ensure_ascii=False))


def list_all(_):
    profiles = load(PROFILES, {})
    for p in profiles.values():
        print(one_line(p))
    if not profiles:
        print("no profiles yet: run fetch, then pending")


def annotate(args):
    profiles = load(PROFILES, {})
    inbox = json.loads(Path(args.inbox).read_text(encoding="utf-8")) if args.inbox else load(df.INBOX, [])
    for m in inbox:
        pid, p = find(profiles, m.get("author_id") or m["author"])
        if not p:
            pid, p = find(profiles, m["author"])
        tag = f"[QA {one_line(p)}]" if p else ""
        tags = f"{{{', '.join(m['tags'])}}}" if m.get("tags") else ""
        print(f"{m['id']}  {m['author']:<16} {tag} {tags}".rstrip())


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)
    f = sub.add_parser("fetch")
    f.add_argument("--since-days", type=int, default=90)
    f.set_defaults(fn=fetch)
    sub.add_parser("pending").set_defaults(fn=pending)
    s = sub.add_parser("set")
    s.add_argument("key")
    s.add_argument("--name")
    s.add_argument("--areas")
    s.add_argument("--add-areas")
    s.add_argument("--spec", action="append")
    s.add_argument("--note")
    s.add_argument("--source")
    s.set_defaults(fn=set_profile)
    im = sub.add_parser("import")
    im.add_argument("path")
    im.set_defaults(fn=import_csv)
    sub.add_parser("sync").set_defaults(fn=sync)
    ap2 = sub.add_parser("approve")
    ap2.add_argument("key")
    ap2.add_argument("--user-id")
    ap2.add_argument("--dry-run", action="store_true")
    ap2.set_defaults(fn=approve)
    j = sub.add_parser("judge")
    j.add_argument("path", nargs="?")
    j.add_argument("--all", action="store_true")
    j.set_defaults(fn=judge_cmd)
    sub.add_parser("list").set_defaults(fn=list_all)
    sh = sub.add_parser("show")
    sh.add_argument("key")
    sh.set_defaults(fn=show)
    an = sub.add_parser("annotate")
    an.add_argument("--inbox")
    an.set_defaults(fn=annotate)
    args = ap.parse_args()
    args.fn(args)


if __name__ == "__main__":
    main()
