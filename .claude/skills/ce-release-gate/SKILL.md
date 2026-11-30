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
4. Record what actually ran, with numbers. List every exception with who approved it.
5. Write the Part 3 hands-on list from the changelog. Never tick Part 3 or sign for the author.
6. Never tag, or ask for a tag, while a box is open or unexplained. Push and publish only when asked (committing follows CLAUDE.md).
