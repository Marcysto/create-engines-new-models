---
name: ce-rc
description: Build both jars (NeoForge 1.21.1 and Forge 1.20.1) as the next release candidate and post them to the Discord early access channel for the QA team. Use when asked to post, send or ship an RC, release candidate, test build or early access build.
---

# Post a release candidate

`tools/rc_post.py` does the numbering, the build and the post (`--help` for the words). Tests do not have to pass and are
not run; this is a test build, not a release, so no tag and no release record.

1. Commit what belongs in the build: the jars are built from a fresh export of `HEAD`.
2. `python tools/rc_post.py changes` shows the next number and what changed since the last posted rc or the last release tag, whichever is newer.
3. Write the notes file in `$TEMP`: one `- ` bullet per **new feature since the last rc**, for testers. Match the author's
   voice in the earlier posts: short, lowercase, casual, no internal names. New features first; group small fixes into one or
   two bullets; leave out refactors, tooling, docs and anything an earlier rc already listed. Check each bullet against the
   code diff, not only the commit subject or changelog: the thing exists, is registered and is new since that rc, and a row that
   was only tested is not called an integration. The headline is the script's; the notes are only the bullets. Say when something is 1.20.1 or 1.21.1 only.
4. `python tools/rc_post.py build` (run in the background; a few minutes).
5. `python tools/rc_post.py preview --notes FILE`, show the author that output, and ask.
6. Only after the author approves it: `python tools/rc_post.py post --notes FILE`. It pings the QA team, so never post
   twice; if the reply is lost, read the channel before trying again.
