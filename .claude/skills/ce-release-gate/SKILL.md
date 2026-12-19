---
name: ce-release-gate
description: Run the Create Engines release gate and fill in the sign-off record. Use when preparing, gating or checking a release (any vX.Y.Z), per docs/STABILITY.md.
---

# Release gate

`docs/STABILITY.md` is the authority. This is the order of work; if the two differ, follow STABILITY.md and fix this file.

1. Copy `docs/releases/TEMPLATE.md` to `docs/releases/vX.Y.Z.md`, or continue the one that exists: fill only open boxes and
   check whether code changed since the recorded results (if so, they are stale).
2. In the background: `python tools/ce_run.py gate --copy gateXYZ --logs <scratchpad>/gate`
   It prints the plan (`tools/gate_scope.py`, STABILITY.md 2.0; paste it into the record) and runs its steps: smoke,
   check, the compatibility rows the diff calls for, build, jarServer (needs the server install, docs/SMOKE.md), pitest,
   then runData from an emptied `src/generated`, compared with the checkout. Bump `mod_version` first, or every row runs.
   Before the copy it translates new text if a translator is configured (STABILITY.md 2.7). That is optional and never
   fails the gate: copy its `translations` summary into the record, commit what it wrote, and do not chase lines left
   behind. Do not run the translation audit, or translate by hand, unless the author asks. `--no-translate` sends nothing.
   A failed step does not stop the later ones. Read the printed verdicts; open a log only for a failed step. After a fix:
   `gate --copy gateXYZ --since <commit the run was on> --failed <check>`, not the whole gate.
   Do not edit the checkout while the gate runs, and note the commit or dirty state it ran on.
3. Not covered by the script. Do each, or record why not:
   - `scripts/smoke-mutations.ps1`, the sets the plan names (it only breaks the copy: then run that
     set's task there, which its header lists, and match every EXPECT line; exit 0 from the script proves nothing)
   - every WARN read; METRICS compared with the last release's record (`report.txt`, see `docs/SMOKE.md`)
   - 2.2: previous version's fixture added, manifest and behaviour baseline diffs additions only, old and extreme configs,
     Create version range if the plan names it
   - 2.3: version, jar name, changelog heading and tag agree; jar contents
   - 2.5: changelog from `git diff <last tag>..HEAD`, review for tick/render allocations and client classes in common
     code, no TODO or debug left, docs numbers updated
   - 2.6: only if the diff changes the sound system somewhat significantly (STABILITY.md says what counts): the sound
     bench, at a time agreed with the author; otherwise `n/a` with the reason
   - The Forge 1.20.1 section (the script does not run it): from `forge1201/`, the commands in `PORT-STATUS.md`, on the
     same commit. The `Forge 1.20.1 channel:` line is the author's call: ask, do not pick it.
4. Record what actually ran, with numbers. List every exception with who approved it.
5. Write the Part 3 hands-on list from the changelog. Never tick Part 3 or sign for the author.
6. Never tag, or ask for a tag, while a box is open or unexplained. Push and publish only when asked (committing follows CLAUDE.md).

## Traps from past gates (2.5.0 to 2.8.0)

- **Shared checkout.** Other sessions edit and commit during a gate, and `--copy` mirrors the dirty tree. Verify from a
  `git archive HEAD` export plus only your own files. Pick a copy name no other session would use: two gates once shared
  one and broke each other's run. Stage with `git commit -- <paths>` and recheck HEAD just before, because hunks have
  swapped between sessions' commits.
- **The record must contain no literal open-box text outside real boxes.** The publish check greps for it anywhere. It
  failed the first 2.6.0 tag through the template's intro line (since reworded, held by `ReleaseTemplateTest`); records
  copied before that fix may still carry it.
- **Datagen's `.cache/`** once leaked into the jar (the exclude `.cache/**` is relative to the source dir). Check the jar entries.
- **`runSmokeAudit --rerun verifyClientSmoke`:** `--rerun` goes after the run task, or Gradle reports UP-TO-DATE and
  rereads the old report. Likewise, an UP-TO-DATE `check` runs no tests, so use `unit check` after docs edits.
- **`jarServer` in a `.claude/worktrees` copy** needs `-PserverInstall=`.
- **Heap:** each block state costs the client about 4 KB, so a new property on a block with thousands of states costs tens
  of MB (the 2.6 and 2.8 heap scares). Compare with the last record (634 MB at 2.5.0, about 700 MB at 2.8.0).
- **Sound bench:** it sets its own recorder hiss level. An untrusted run shows as "holes filled with zeros".
- **Uploads:** Modrinth and CurseForge use `fail-mode: skip`, so a green Publish does not prove the upload. Check both
  pages. Modrinth's public API has answered 404 since 2.2.0: the author's to check.
