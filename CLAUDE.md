# Create Engine Engineer

## Work cheaply

- Build and test with `python tools/ce_run.py` (skill `ce-verify`), not raw `gradlew`. Iterate with `--tests`; run GameTests,
  pitest and smoke in the background and wait for the notice, no sleep loops.
- Big file: `python tools/ce_outline.py NAME`, then read only the range. Library code: `python tools/ce_lib.py`, never `find` in
  `~/.gradle` or unzipping jars. Many edits: `python tools/ce_patch.py`, not a new patch script (skill `ce-code-tools`).
- Release gate: skill `ce-release-gate`.

## Commits and file size

- Commit each finished, verified piece (with tests and docs) at once, unasked. Stage only your own changes; other sessions may
  share this checkout.
- Commit messages follow Conventional Commits: `type(scope): summary` (`feat`, `fix`, `docs`, `refactor`, `test`, `perf`,
  `build`, `ci`, `chore`; scope optional; `!` or a `BREAKING CHANGE:` footer for a breaking change).
- At about 5 unpushed commits, push the branch without asking. Tagging waits for the author.
- Keep files small: new work goes in a new class split by responsibility; past about 800 lines, split before adding more. Files
  already too long: [docs/ROADMAP-3.0.md](docs/ROADMAP-3.0.md), "Splitting the giant files".

## Releases follow the stability contract

Every release (any `vX.Y.Z` tag, patches included) follows [docs/STABILITY.md](docs/STABILITY.md). Never skip it for speed.

- Every change: tests with every feature, no removed or renamed IDs, keys or saved data within a major version (2.x until 3.0),
  no quiet exceptions, honest reporting of what ran.
- Start: copy `docs/releases/TEMPLATE.md` to `docs/releases/vX.Y.Z.md`, run the Part 2 gate in a private copy of the checkout,
  fill in results, write the Part 3 hands-on list from the changelog for the author.
- Never tag, or ask for a tag, while a box in the record is open or unexplained (the publish workflow also refuses). The author
  does and signs the Part 3 boxes; never tick them.
- Details: [docs/SMOKE.md](docs/SMOKE.md), [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).

## Docs move with the code

Any change to behaviour, a number, a name, a setting, a version or a file updates every page that says it, in the same commit.

- Before finishing, search `README.md` and `docs/` for each name, number and behaviour touched and fix every hit.
  `docs/LISTING.md` (public page and changelog) and the README feature list count. Release records and dated roadmap entries are
  history: add, never rewrite.
- Say a figure once; other pages link to its owner (API version `docs/API.md`, settings `docs/CONFIG.md`, wear `docs/WEAR.md`).
- Generated docs (`docs/CONFIG.md` tables, `docs/WEAR.md`) are regenerated, not hand-edited. Their tests (`ConfigDocsTest`,
  `WearTableTest`, `DocsReferencesTest`, `GuideDocsTest`, `AdvancementDocsTest`) must pass.
- A doc that drifted once gets a cheap test. A doc nobody needs (finished checklist, superseded plan, unused image) is deleted.

## The trailer keeps up with the mod

A significant new block or item goes in the trailer ([docs/SMOKE.md](docs/SMOKE.md), "The trailer"): a pad and shot in
`client/ShowcaseRun`, a caption in `tools/trailer/captions.txt`, a place in `tools/trailer/edit.txt`, and a line in
`src/smoke/trailer-parts.txt` naming the shot (`TrailerCoverageTest` fails a part with no line). Mark a part `skip` only with a
real reason (inside another part, variant, tool, fluid); `later` is open debt. Captions say only what the mod does.

Each new minor or major version's trailer is composed afresh (own opening, story, shot order, camera moves, edit, captions), not
the last cut plus new shots. Long and short forms both need a tight opening and concise outro.

## A model change moves its hitbox

When a block's model changes shape, its outline and collision change in the same commit (`PartBoxes`, held by `HitboxFitTest`,
or the block's own shape), and the changelog says the outline moved.

## When a test, snapshot or ratchet goes red

Ask: *did I change something I did not mean to?* Default: the code is wrong, fix the code. Never go green by loosening a guard:
no wider tolerance, bigger budget, new allow-list line, deleted assertion, skipped test or lowered ratchet. Flaky checks are
fixed or dropped, never loosened. A behaviour-preserving refactor (including `EngineSimulation` and `CylinderModel`) must leave
`compat/behaviour.txt` and `compat/trajectories.txt` untouched; if they move, behaviour changed.

## Intended behaviour changes

When the change is the point (balance pass, retuned sound, redrawn model):

1. **The author decides.** Within 2.x existing builds must run the same ([docs/COMPATIBILITY.md](docs/COMPATIBILITY.md)), so put
   the change behind a new block, item or option. Moving existing numbers is for 3.0, or needs the author's explicit say-so
   naming that change. A red test is never that say-so.
2. **Move the guards in the same change, by hand, and show the diff:** `compat/behaviour.txt`, `compat/trajectories.txt` (delete,
   regenerate with `COMPAT_REGEN=1`, which only adds missing entries), `compat/manifest.txt`, `compat/world/` fixtures (frozen
   once shipped; retired only at a major version). Commit and changelog say what moved and by how much, from the diff.
3. **Record it** under Exceptions in `docs/releases/vX.Y.Z.md`, with who approved it.
4. **Ratchets move only by hand, after measuring:** coverage floor `src/smoke/coverage-floor.txt`, mutation limit
   `src/smoke/mutation-ratchet.txt` (from `./gradlew pitest`). Improvements get written in; loosening only when the change
   deleted tested code, and the commit says so. Re-run `pitest` after changing `engine/sim`.
5. **New behaviour gets new tests**; new guard entries are appended, never edited.

## The simulation stays loader-free

`sim/` is a separate Gradle module shared by every build ([docs/PORTS.md](docs/PORTS.md)). It may not import `net.minecraft`,
`net.neoforged`, Create, or any `com.createengines` package outside `engine.sim` (`ArchitectureRulesTest`). It compiles for
Java 17: use `SimMath.clamp`, not `Math.clamp`, and no Java 21 library methods (`getFirst`, `getLast`, `reversed`). A port adds
code beside it, never inside it, and never edits `compat/behaviour.txt` or `compat/trajectories.txt` to fit. New 2.9 code outside
`sim/` avoids Java 21-only calls where free to, because the Forge 1.20.1 build is generated from it.

## Learned from retros

- Before any Edit, open the file (or its range via `ce_outline.py`) with the Read tool and edit only text just read; `cat`,
  `rtk read` and `grep` do not count. Matters most for `forge1201/rules.py`, `shim/NbtCompat.java`, `overlay/` and `porttest/`
  sources, `EngineScanner.java`.
- If Edit says "String to replace not found", don't retry a guessed variant. Re-read the exact lines (tabs, CRLF) and copy from
  them, or write a `python tools/ce_patch.py` file (e.g. `StressGameTests.java`).
- `grep` exits 1 on no match; add `|| true` or use `grep -c` where empty is possible.
- Never `sleep` for `build/ported/...` files. Run the port build in the background, wait for the notice, then read.
- Bash: `cd` into the port by absolute path (`/c/Users/Riley Peel/dev/java/create-engines-port`), not `../`. Run status checks
  as separate commands, not one `&&` chain.
- Edit port Python (`forge1201/port.py`, `rules.py`) with the Edit tool, not `sed -i`; shell quoting of `'` and `\` causes
  SyntaxErrors.
- If the ccx guard blocks a commit or stage because another session (even a dead one) changed a file, don't work around it with
  partial-hunk patches or `git reset`. Run `rtk proxy git diff -- <file>`; if the changes are leftovers of this work, tell the
  user and ask once to include them, else `git commit -- <paths>` with only your own paths.
- After starting a server in `ce-server-test`, check `logs/latest.log` exists (`ls logs`) before grepping it; add `|| true`.
- A file over its line cap that another session grew (e.g. 771 lines vs cap 756) is not yours to fix: tell the user and leave
  it. The crankshaft block entity is in `src/main/java/com/createengines/content/crankshaft/`.
- Audit and command dumps in `$TEMP` (`b*.txt`) or `tool-results/` run 25-50k characters: don't Read them whole. Use `grep -n` for what you need, or Read with `offset` and `limit` (about 200 lines), and don't re-read the same file.
- In Bash, stay at the repo (or worktree) root: don't `cd` into source folders, because it carries to later calls. Search with `grep -rn PATTERN src/main/java sim/src/main/java` rather than a list of guessed file names, which exits 2 if any one is missing.
- When parsing PIT `mutations.xml` reports, skip files that fail to parse (`try/except ET.ParseError`): some are empty or still being written.
- `ce_lib.py api CLASS --jar <jar>` exits 1 with `no jar matched` when `--jar` is a file path: pass a mod name (`--jar sable`), or find the right form with `ce_lib.py api --help` first; don't loop over classes until one call works.
- To search history, start with `rtk proxy git log --format='%h %ad %s' --date=short -i -E --grep=PATTERN -30`, not `rtk git log --oneline`: the filtered log gets fetched again. Keep the `-30` limit, and add `--stat` only for one chosen commit.
- `tools/ce_run.py` rejects Gradle `-P...` flags ("unrecognized arguments"). Run `python tools/ce_run.py --help` to see how to pass a property before the first try; do not retry with a different `-P` spelling.
- For PNG/image scripts use `/c/Python312/python.exe` (it has Pillow and numpy); the default `python` has no PIL. Without Pillow, check pixels with the zlib/struct decoder only for 8-bit RGB(A) PNGs.
- `ls` exits 2 when any path or glob is missing, even with `2>/dev/null`. When probing optional files (gate or smoke `run/*/report/report.txt`, guessed class names), end that `ls` with `|| true` so the rest of the call isn't reported as failed.

## Forge port

Work on the mod only: `forge1201/` generates the 1.20.1 build from `src/main/java`, and CI (`port.yml`) builds and tests it on
every push. A red port run is part of the change: check with `python tools/ce_run.py port-compile --copy NAME` and fix the
rewrite rule or overlay, not the main code. After changing a file that has an overlay, carry the change over, then
`python tools/port_overlays.py --accept PATH`.

For port work itself ("continue the forge port"), read `forge1201/PORT-STATUS.md` first and update it before you stop; the
worktree is `../create-engines-port`.
