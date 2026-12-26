# Smoke testing

The smoke harness exists to answer one question without a person looking: **is this build fit to ship?** It is layered,
because each layer catches a different kind of failure, and none is trusted on its own say-so: every layer ends in a check
that can fail the build, and the harness itself is tested by breaking the mod on purpose (see "Proof it can fail").

```
./gradlew smoke --offline      # unit tests, GameTests, client audit; each verified; fails if any layer found a problem
```

The smoke run is Part 2 of the release checklist in [STABILITY.md](STABILITY.md), which also covers what a person must
check by hand, and which other checks a release's diff calls for (2.0).

Run it in a private copy of the checkout (see "Running it"): other Gradle runs and a development client share `run/` and
`build/` and corrupt each other's results.

## What each layer catches

| Layer | Command | Time | Catches |
|---|---|---|---|
| Unit tests | `./gradlew test` | seconds | simulation maths, parsers, sound synthesis, **the harness's own logic** (the tests in the `smoke` package) |
| GameTests | `./gradlew runGameTestServer` (verified by `verifyGameTests`) | ~1 min | engine behaviour; **every block, item, fluid, recipe, loot table and advancement complete; every block entity placed, ticked, saved, loaded, fed garbage and broken in every sampled state; 16 engines at once under a tick budget; engines whose chunks unload, load staggered, stop ticking, or straddle a border; every tuning and config setting at both ends of its range (a setting left out of the sweep fails it); the lifecycle sweep again with the wear mode on; NaN, infinities and the ends of each number type in place of every saved number, on single blocks and on running diesel, spark and rotary engines** |
| Client audit | `./gradlew runSmokeAudit` (verified by `verifyClientSmoke`) | ~2 min | **every item's tooltip with the wear mode both ways; every goggle and hover readout of the fleet and the gallery; every block state's model and sprites, every item model, translation, sound, particle sheet and Flywheel partial; every Ponder storyboard played to its end; six engines, a refinery, a turbo and a supercharger run for a minute with heap, direct memory, particles, sound voices and frame times tracked; the player walking 3000 blocks away and back; screenshots judged by pixels; then about a minute of thread churn (below)** |
| Jar server | `./gradlew jarServer` (not part of `smoke`, see "The jar server") | 2-10 min | **a real NeoForge dedicated server booted from the built jar with Create alone: every block the jar has a blockstate for is placed and left ticking, the three newest engine fixtures are built from console commands and must turn, and a second boot must find the same blocks and engines; both logs are scanned** |
| Log check | automatic after each run above | seconds | errors the game does not call failures: missing model/texture/sound/recipe messages, stack traces, `OutOfMemoryError`, stale classes, anything logged at ERROR, a crash report |
| Visual smoke | `./gradlew runVisualSmokeTest [-PsmokeEffects ...]` | 2-10 min | the original picture-taking runs, for a person (or Claude) to *look* at: composition, colour, whether it reads as Create. `-PsmokeDesigner` (about two minutes) takes only the Benchtop Designer's screen: empty, rated, at fault, with a block and a part held, one layer, from below, its tooltips and card of controls, the dyno and run tabs, a row being drawn, a draft and its parts, worn parts and a thrown rod, and at three window sizes. `./gradlew runVisualSmokeTestPacks` (about two minutes) loads Create: Bits 'n' Bobs and Create: Connected and takes packed engines with their blocks at every size, one with a supercharger and one with a turbo, and a belt and a chain being clicked on in the designer; lines starting `PACK SOUND` in its log say which sounds started and whether each pack turned, under water too. Their log is scanned too, as warnings only |

The first four are assertions. The last is evidence for a human. A green `smoke` says nothing about whether the pictures
look good; it says nothing is broken in ways a machine can name.

### Thread churn

The audit's `threads` phase (`ThreadChurnAudit`) is for what no unit test reaches: the real sound engine and its thread,
and the render thread working while the integrated server ticks on its own. Beside running engines the client reloads the
sound engine, stops and pauses its sounds, reloads the resource packs, stalls its own thread for half a second and throws
away what it has drawn, while the server thread breaks and rebuilds two of the engines and runs `/reload`. An engine note
has to come back within 100 ticks of each sound break, counted in ticks the game ran: the resource reload's loading screen
pauses a singleplayer game, so no engine ticks under it, and on a busy machine it can outlast a break's whole window (which
is what made this check flaky before 2.8.0). Through the stall the heard engine has to keep the very note it had, played on
by `StarvedStreamMixin` after its queue ran dry, not one started in its place; the stall waits for the game to be running,
past the churn's end if need be. The server thread has to tick more than half as often as the client did while the game ran:
paused ticks are left out, as the server is paused too. After the resource reload the audit drops Minecraft's cached font: a
tooltip built on a worker thread during the reload can leave a closed one there, which crashes the game. Every sound reload has to go through the fix
for Minecraft's sound stop race (`SoundStopRaceMixin`), and the engines, both threads,
the voice counts and direct memory have to be sound afterwards. An exception on
any thread fails the log check. A pass does not prove there is no race: it gives one many chances to happen. Nothing is
judged by ear.

## The jar server

`./gradlew jarServer` needs a NeoForge server install, which it never downloads. Make one once: run the NeoForge installer
with `--installServer` into a folder, and accept the EULA in that folder yourself. The task looks in
`../ce-server-test/server` unless `-PserverInstall=FOLDER` says otherwise, and takes the Create jar from the install's
`mods` folder or the `dl` folder beside it. It copies the libraries and `eula.txt` into `run/jar-server` and runs there, on
a free local port, so the install's own world and mods are not touched. The report is `run/jar-server/report/report.txt`,
and each boot's log is kept in `run/jar-server/server/logs`. A server that does not stop within 120 seconds fails the run,
and its thread dump is saved. CI has no install, so this does not run there. No client joins and no player is simulated.
Each boot must answer `/ce api` (or name the mod in its console) to show the mod loaded, and a boot log that reports a
mixin injector finding fewer targets than it expects fails the run (it says so only when the JVM is given
`-Dmixin.debug.countInjections=true`, through `--jvm`).

The Forge 1.20.1 port runs the same check on its own jar, against a Forge 47 install (`--loader` and `--minecraft`), and
adds a client check of its own; see `forge1201/PORT-STATUS.md`.

## Reading a result

* The verify step prints the merged report (the game's checks plus the log scan) and exits non-zero on any `FAIL`.
* The game's own report is `run/smoke-client/smoke/client/report.txt`; GameTest reports are in
  `run/gametest/smoke/gametest-<name>/report.txt`. Each has a table by category, every `FAIL`, `WARN` and `SKIP`, and a
  `METRICS` block (frame times, heap, particles, cost of 16 engines) to compare between runs.
* Screenshots the audit judged are kept in `run/smoke-client/smoke/client/shots/`.
* **FAIL** fails the build. Something is wrong, or the harness cannot tell.
* **WARN** does not. Probably wrong but possibly deliberate. Read them; a WARN you decide is fine should become a
  documented exception in the check, not a habit of ignoring warnings.
* **SKIP** means a check could not run, and says why. A skipped check proves nothing.
* A run with no `result.properties`, or `completed=false`, fails: a crash, a hang and a client that never reached the world
  all look like that. The audit saves its findings after every phase, so a crash still reports what it found before it
  (a missing particle sprite crashes the game the moment one spawns; the report names the missing description, not just
  the crash).
* Every run starts by deleting the previous run's report, log and crash reports, so a run that dies at launch cannot be
  judged by its predecessor's results.

## Checks that run without a game

`./gradlew check` also runs the architecture rules, the config matrix, the property tests and the performance budgets
(all unit tests), then the JaCoCo coverage ratchet. `./gradlew coverageMerged` is the same measure across the unit tests, the GameTests and the client audit together (about
7 minutes, needs a game window, part of `smoke`), with its own floor in `src/smoke/coverage-floor-merged.txt` and a report in
`build/reports/jacoco/merged`. The floor is `src/smoke/coverage-floor.txt`: raise it by hand when
coverage improves, never lower it to make a build pass. Both ratchets measure the mod itself and leave the test harness (the
GameTests, the smoke audit, the showcase and visual smoke classes) out: it is test code no unit test runs, and counting it made
the unit floor fall every time a GameTest was added (0.1459 against 0.15 at 2.0, with the mod's own code at 0.2133, so the
floor was set to 0.21). The first run needs the network once, to fetch the JaCoCo agent.
`.github/workflows/verify.yml` runs these on every push and pull request, plus a job that fails if `runData` changes
anything under `src/generated`. `.github/workflows/compat.yml` runs the compatibility rows, GameTests and client audits
with another mod loaded, for the README's scores ([COMPAT.md](COMPAT.md#compatibility-scores); every check is
in [COMPAT-CHECKS.md](COMPAT-CHECKS.md)).

## Proof it can fail

A harness that has only ever passed has proved nothing. `scripts/smoke-mutations.ps1` breaks a *copy* of the mod in
known ways and lists what must turn red. The first ten rows below were verified 2026-11-16, the next two on 2026-11-18 (the
client set, in a private copy: every EXPECT line appeared among the failures), and the last two (the `threads` and `jar`
sets) on 2026-11-25, each caught by the check named. The last five rows were verified 2026-11-29 with the `server` set.
That set's slow tick starts with the 16-engine test and stops after 20,000 engine ticks, which covers that test (it used to
count from the start of the run, and the test moved later as tests were added); the whole set was caught in one run the
same day, and again on 2026-12-01 at the 2.6.0 gate with the slow tick moved and two anchors re-pointed to the code's new places:

| Break | Caught by |
|---|---|
| a block's loot table deleted | `[data] block sump has a loot table` |
| a block entity that chokes on type-confused saved data (passes on its own saves) | `[lifecycle] battery ... mutation: hostile data` |
| a recipe ingredient that matches nothing (an empty tag) | `[data] recipe ... has no empty ingredient` |
| engines made 0.7 ms slower per tick | `[perf] 16 engines cost under 2 ms a tick` |
| a translation key removed | `[lang] block sump has a translation` |
| a model texture that does not exist | `[models] block sump` (exact model walk) **and** `[render] gallery_0 has no missing-texture pink` (pixels, independently) |
| a Ponder storyboard that throws | `[ponder] sump plays` (two pages: it is shared with the oil filter) |
| a sound event missing from `sounds.json` | `[sound] event exhaust_pop is in sounds.json` |
| a direct buffer allocated and kept on every sound read (the 1.2.0 bug, made worse) | `[perf] direct memory does not climb` |
| a particle description missing (crashes the game) | `[particles] gas has a particle description` + `the run did not complete` |
| the multipart models no longer shared (1.4.0: every pipe state holds its own copy again, about 440 MB) | `[models] every multipart state of the mod shares its block's one baked model for its casing` |
| a model face whose texture coordinates run past the edge of its sprite (the 1.4.0 purple rockers and pushrods) | `[models] partial model ROCKER keeps its texture coordinates inside its sprites` (the baked quads), and `ModelUvAssetsTest` for the model files |
| an engine note the sound engine dropped is never replaced | `[threads] an engine note comes back after the sound engine reloaded` |
| a package the server needs left out of the jar | `[server] the run stopped` (`jarServer`) |
| a loader that throws on a NaN | `[hostile] battery state 0 NOT_A_NUMBER` |
| a `Tuning` field left out of the sweep | `[tuning] every Tuning setting is swept` |
| an engine's speed republished for any change at all | `anEnginePublishesNoMoreOftenThanMeasured` (30 speeds starting, at most 15) |
| a published speed marking a block that is not on the network | `aPublishedSpeedSendsEveryBlockOfTheNetworkAndNoMore` |
| every cylinder head sent every five ticks | `aWatchedOneCylinderEngineSendsNoMoreThanMeasured` and the twelve-cylinder one (heads: 104 packets, at most 26) |

Building this found real holes in the harness itself, all fixed: an empty tag does not look empty (vanilla swaps in a
barrier named "Empty Tag", so a naive check passes it), a crash lost every finding made before it, and a run that died
at launch was judged by the previous run's stale report. If a mutation stops being caught, a check has been weakened:
fix the check, not the list. Re-run it after changing any audit.

The script also makes two breaks that **have not been verified** yet, for the checks added 2026-11-25: an untranslated line
in an item tooltip, and a goggle readout that claims lines it did not write. Run the `client` set, then add them to the
table.

## Found and fixed: the engine that stayed dead

The client audit found that after the player walked 3000 blocks away and back, the supercharged spark engine at the far
end of the fleet (across a chunk border) was stalled and stayed stalled. Nine server-side chunk GameTests passed, because
they unload an engine whole. The cause, found by logging the server's view of that engine through the walk: the
crankshaft's chunk stayed loaded while the far half's did not, so the engine's layout went *incomplete*, and an incomplete
engine had its crank speed zeroed every tick (`EngineController.tick`). When the far chunk returned, the engine was rebuilt
from that zeroed motion, and a stalled engine never restarts itself. An engine unloaded whole kept its saved speed and
recovered, so only engines split by a chunk edge died.

The fix: an incomplete engine still stops, but remembers the speed it had (`heldOmega`, returned by `motion()`), so it picks
up again when the missing part loads, as an engine unloaded whole does. The fleet check is a hard check again. A server
GameTest could not reproduce it: a forced chunk keeps its neighbours loaded, so the far half never unloads there. The
client audit is the guard.

## Why these methods

* **Exact checks over pictures.** A missing texture is found by walking every quad of every baked model and comparing its
  sprite to the missing-texture sprite, per block state. That cannot be missed the way a magenta corner of a screenshot
  can. The pixel checks (`PixelChecks`) are a backstop for what the model walk cannot see.
* **Texture coordinates too.** The sprite check cannot see a face that has the right sprite and the wrong coordinates: a
  face that runs off the edge of its sprite shows the sprite next to it in the atlas, which is stray colour or purple and
  black in one pack and fine in another (1.4.0: pushrods, rockers and head plugs, found by a player, not by the audit, which
  passed with it on screen). So the audit also measures every quad's coordinates against its own sprite (`UvBounds`), for
  blocks, items and the Flywheel partial models, and `ModelUvAssetsTest` does the same for the model files with no game.
  The allowance is half a pixel; fix a failure in `tools/models/core.py` (`WRAP_UV`, `WRAP_MIN_OVERRUN`) or give the
  face a `uv`, never by widening it. The pixel check missed this one too: a shaded missing texture is dark purple, not magenta.
* **Trends over snapshots.** The 1.2.0 sound crash was a slow leak of direct memory. No screenshot shows that; a series of
  `BufferPoolMXBean` readings with a climbing fit does (`PerfSampler.climbing`). Heap is sampled after a GC so garbage is
  not mistaken for a leak; frame times are judged by percentiles because a stutter lives in p99, not the mean.
* **Hostile input.** Block entities are loaded from empty tags, from tags whose every value is the wrong type, and from
  tags with unexpected keys, because a world saved by another version or edited by a person looks like that.
* **Bad numbers, then ticked.** Text where a number should be is read back as zero, so it proves little. A NaN has the
  right type: a loader with no clamp takes it, it spreads through the simulation, and it is saved into the world. So
  `HostileSaves` replaces every number (Create's own kinetic keys excepted), loads it into the placed block, ticks it, and
  requires that nothing throws and nothing that is not finite is saved back.
* **Readouts are read.** A goggle readout runs only when somebody looks, and one that claims lines it did not write
  crashes the client (the Cast Flywheel, 2.1.0). `ReadoutAudit` reads every one the client holds, and every item tooltip,
  including wear values no one meant to put on a part.
* **The goggle readout is measured where it is drawn.** `GoggleFitAudit` looks at a running engine through goggles at the
  largest GUI scale and checks the box on screen, on both loaders: a mixin that misses, or shrinks twice, shows only there.
* **Both ends of every setting.** Players edit the config file; the value nobody tried is the one somebody types. The
  sweeps check their own coverage against `Tuning`'s fields and `CEConfig.values()`, because by 2.3 the tuning sweep had
  quietly fallen nine settings behind, the wear mode among them.
* **Lifecycle, not just life.** Engines are built, run, unloaded with their chunk, reloaded, walked away from and returned
  to. Bugs cluster at those transitions, and the finding above was one.
* **The harness is tested.** `LogScannerTest`, `PixelChecksTest`, `PerfSamplerTest` and `SmokeReportAndVerifyTest` prove
  the checkers flag what they should and stay quiet about what they should, and the mutation script proves the whole
  pipeline end to end.

## Running it

A client audit that finds NeoForge's loading warnings screen in front of the title screen fails at once and names the
warnings: no one is there to click past it.

```
# in a private copy, so nothing else shares its run/ and build/ folders
robocopy <checkout> <copy> /MIR /XD run build .gradle .git
cd <copy>
./gradlew smoke --offline --continue > smoke.log 2>&1
```

`--continue` lets every layer run even if an earlier one fails. Individually: `./gradlew test`,
`./gradlew runGameTestServer`, `./gradlew runSmokeAudit` (each verified automatically). The GameTest server and the audit
now use their own folders (`run/gametest`, `run/smoke-client`), so they start from shipped default settings and never share
a log or config with a development client. The client audit opens a real window for about two minutes.

**Two things hold every GameTest server still** (`HarnessGameTests` checks both). It does not watch its config files: NeoForge
reads a saved file back about half a second later, by then inside another test, whose settings it undid
(`gradle/compat-rows.gradle` writes `disableConfigWatcher` into each run's `config/fml.toml`). And a test begins only once
its chunks tick block entities (`GameTestStartMixin`): the game starts it as soon as they count as entity ticking, while
their entity data may still be loading, and a server ticking flat out can then finish a test before its engine has ticked.

**A copy that is reused must have its test world cleared.** `robocopy /MIR /XD run ...` leaves `run/` alone, and the GameTest world in
`run/gametest/world` keeps its entities between runs. The stress tests (`StressWorldGameTests` and its siblings) drop hundreds of thousands of items in the
chunks they use (a casing for every state of every clad block, a piston and rod for every state of a cylinder), so a second run in the same
copy loads the first run's pile, and a third the two before it: the heap climbs to the JVM's limit mid-run, the log gets an
`OutOfMemoryError` from `entity-deserializer` and "Saving oversized chunk" warnings, `verifyGameTests` fails on it, and the server then hangs
after "All N required tests passed" until Gradle's 20-minute timeout kills it. Nothing is wrong with the code when this happens (the same tests
in a fresh copy pass with a peak under 2 GB). Delete `run/gametest/world` before each gate run in a reused copy, or make a fresh copy
for the gate; the release gate always uses a fresh one.

To re-prove the harness: make a *separate* copy, run `./scripts/smoke-mutations.ps1 -Copy <copy> -Set server|client|crash|threads|jar`,
run the Gradle task it names, and check every `EXPECT` line appears among the failures. It refuses to run in a folder with
`.git`.

## The sound bench

Step 0 of the sound plan: the game's own sound, recorded and audited, so a change to the sound shows its figures
from the game and not only from an offline render. It is not part of `./gradlew smoke`: it needs a machine with speakers that
nothing else is using. The release gate asks for it only when a release changes the sound system somewhat significantly
([STABILITY.md](STABILITY.md), 2.6).

```
/c/Python312/python.exe tools/sound_bench.py                 # everything, about 30 minutes
/c/Python312/python.exe tools/sound_bench.py --scenes v12    # one scene or a few, while iterating
/c/Python312/python.exe tools/sound_bench.py --moving        # the moving structure only, with Create Aeronautics loaded
python tools/sound_audit.py run/sound-bench/<date-time>      # audit a finished run again, without the game
python tools/sound_audit.py --self-test                      # the audit finds made-up faults and passes clean sound
```

It needs `soundcard`, `numpy` and `scipy`. The runner copies the checkout to `create-engines-soundbench`, runs
`gradlew runVisualSmokeTest -PsmokeSound` there and records what the default speakers play. Keep them on and everything else
quiet, and never run it beside a trailer recording: each would record the other. All sound categories but blocks are turned
off in that copy.

* **Scenes** (`client/ShowcaseRunSoundBench`; `--scenes` takes these names): `single` (diesel), `i4`, `v8_cross`, `v8_flat`,
  `flat4`, `vtwin`, `i6_diesel`, `v12`, `rotary`, `turbo_i4`, `reference` (silence, a furnace, a minecart, a Mechanical
  Press) and, last, `room` (one single, then fifteen more round it, heard from the same spot,
  then all of them removed).
  Engines have open exhausts and are heard from 6 blocks. Each runs one script: start, idle, throttle sweep, blip, a load
  step (a clutch engages Mechanical Presses, fewer for the small engines), stall (its air is taken away), restart, then the
  listener walks to 34 blocks and back. The rotary idles with its throttle wider open: at the others' idle stop it runs too
  lean to light.
* **The soak** (`soak`, `client/ShowcaseRunSoundBenchSoak`, about 4 minutes): the listener stands among sixteen singles.
  One runs alone first, then all sixteen: as they come up, after time to settle, while the listener paces through them,
  and standing again for a minute. The audit's faults: the crowd more than 6 dB above the one from the same spot,
  getting louder as it settles or while left alone (over 1.5 dB), or a second of it played again almost sample for
  sample (correlation over 0.97, a loop). It reports the loudness against the loudest of the three reference sounds but
  sets no limit on it. It does not play a warning: warnings are separate sounds that none of the many-engine rules
  touch, and the capture could not tell one from the engines well enough to judge its level.
* **Where it is heard** (`client/ShowcaseRunSoundBenchPlaces`): `moving` is only run by `--moving` (gradle
  `runSoundBenchAeronautics`, with Create Aeronautics and Sable): an idling inline four is lifted into a moving structure,
  held beside the listener, then carried 24 blocks to each side at 8 blocks a second. It has no reference sounds, so its
  timing is not checked against the Mechanical Press.
* **The log** (`events.jsonl`) has each phase, each firing as it is drawn, cam sightings, the volume and pitch each tickable
  engine sound is set to, each read of a note stream, and the engine's speed and load each tick. The mod reports them
  through `content/SoundProbe`, which does nothing unless the bench is listening. It also has how long each stretch of a
  stream took to make.
* **The audit** (`report.md`, `report.json`, and `wav/<scene>.wav`) reports stream underruns and the least audio a stream
  had queued; silent gaps while an engine runs; short bursts above 6 kHz that no firing explains; volume or pitch jumping from
  one tick to the next (from the log) and 50 ms level stairs (from the recording); how long after each firing drawn it is
  heard; loudness against the three reference sounds; the room of sixteen against its one engine (limit 6 dB); and how
  alike one firing is to the next. It also reports **how late a change is heard** (how long audio waits in a stream's queue:
  worked out from the log, not heard, and without the synthesizer's follow, the sound card or the look-ahead), **what the
  sound costs** (the sound thread's share of one core against the roadmap's 4%, by the clock),
  and for `moving` each phase's loudness and brightness (the middle of its
  spectrum) against the scene's first. Under **Faults found** it names the room still sounding after its engines are gone
  (a bug since fixed), and any scene of one
  engine that played two of its notes at once for over a second (how stacked copies on a moving structure would show).
  The note's and the room voice's source volumes do not move: their fades are inside the stream, so only the recording can
  show a stair in them.
  `--compare <earlier run>` puts that run's figures beside the new ones.
* **A/B with real engines:** `--refs <folder>` with `<scene>.wav` recordings writes `ab/<scene>.wav`: the real one, a second
  of silence, the game's, at the same loudness. No recordings are in the repository; which engines to compare with is the
  author's choice.

Read the figures for what they are. Lag is measured against a clap the game plays through its own sound, so 0 ms means as late
as any other sound the game plays at once, not the delay to the ear. A firing's onset is only looked for within 0.45 of the gap
to the next, so on a busy engine a lag is known only to within that window (shown beside it), and firings closer than 90 ms
are not measured at all. The recorder's clock and the game's drift apart a little over a long run (the report says by how much
between its two claps), which bounds how far to trust a difference of a few tens of milliseconds.

The click, stair and likeness figures are of everything heard, not of the note alone. A gap is not
judged where an engine is next to silent between firings, as a slow single is: there only the stream log can show a dropout.

A report that starts with "Do not trust this run" is not evidence. It says so when the recorder lost audio or filled holes with
zeros, the two sync claps disagree, a Mechanical Press (played at once) does not measure near 0 ms late, the empty pad is not
silent, or a step never reached its goal (an engine that did not start). The author's listening is what signs off.

## The trailer

The mod's trailer is made by a harness, so it can be cut again when the mod changes. It is a development aid, not a check, and is
kept out of the jar and the coverage count like the rest of the picture-taking code.

Each new minor or major version gets a trailer composed differently from the earlier ones (opening, story, shot order,
camera moves, edit, captions), not the last cut with new shots slotted in, and it shows off that version's new features. The
harness stays; the composition below describes the current cut and is rewritten with the next one.

Every composition keeps viewers through its first and last seconds, each form in its own way:

- **The opening (first 3 to 5 seconds).** The short form must start in the middle of fast, high-speed machinery: no title card,
  intro beat or slow build before it. The long form may start with a short intro card; keep it brief and get to intense
  motion, fast machinery or a dramatic feature reveal inside those seconds.
- **The outro.** In every form, keep the calls to action (download links, release date, what to watch next) concise and work
  them in just before the visuals end, so they are seen before viewers drop off at the end screen. In the short form they lie
  over moving footage. The long form leads into them smoothly, with no long, separate tail. The AI notice stays.

The composition now in the harness is 2.7.0's (Laughing Gas, a working title), which follows both rules. No trailer was
published for 2.5 or 2.6, so it shows what those added too, briefly: a feature gets a shot when it can be seen or heard, not
for every tuning change. Its full cut runs 90 s: the author's YouTube figures (2026-11-24 to 12-02) showed viewers of every
earlier long trailer leaving at about a minute whatever its length, so 2.7's and 2.6's best shots come before 0:30, and the
quick shots of everything else run a beat and a half each under captions that carry on over several. Its teaser (16.5 s)
has no card at either end: the 19 s teaser of 2.4 lost a sixth of its viewers in the second its still end card came in, and
most of its views came from loops. Its vertical cut (28.5 s) is made of shots of its own, framed for its tall window: it
opens on the anti-lag V8 spitting flame under "In Create, build real engines", grows an engine from one cylinder to a V16, boosts it with
nitrous, glides past the new parts, blows a gasket and rises up the refinery, and ends back on the flames with an arrow down
to the Short's related video. It was recorded on 2026-12-03 and recorded again the same
day after the author watched that take, with the parts display, the flames by day, spark engines for diesels, the camera's
paths and lenses, the 90 s cut and the teaser without cards.

```
python tools/trailer/record.py              # plays the game, records screen and sound, cuts the videos
python tools/trailer/record.py --post-only  # cuts the last recordings again (new captions or music)
```

- **What it records.** `ShowcaseRun` with `-PshowcaseSet=trailer` builds walled pads (the five plain engines; a
  pad with the battery sizes, an injector assist on every head, an ignition coil or a plasma injection system on each; a blown inline six; the test-bed four
  with its instruments; a diesel driving a row of Create machines; a refining column with its flare stack; and the later
  pads below), runs them, goes fullscreen and flies a camera past them for about three minutes of footage, smoothly, every
  frame. The shots are the `Shot` records of `client/ShowcaseRunShots`, in the order of the cut, and every length is a whole
  number of bars of the music (three seconds) so the cuts land on the beat. The story: by day, the title over a V8 as its
  Nitrous Vaporiser opens and the cold vapour pours off it, the frosted tank that feeds it, the column that refines the liquid
  from nitre; 2.6's Variable Governor (the speed following a signal turned up, on a speedometer), Compression Brake and
  Exhaust Brake, and the new V layout end on; the 2.4 and 2.5 pistons, rotors, rods and rings standing big and turning, a
  glide along the turning crank throws; the redrawn exhaust flames by day (the anti-lag V8 lifted off once), then the
  redrawn parts a family a beat and a half; a crossplane V8, a rotary and a gasket letting go, heard; a montage of what
  earlier versions added, ending on the refinery at golden hour; and after dark the anti-lag V8's openings spitting flame,
  and a pull-back from its openings that the end lies over. Some pads are built and not filmed in 2.7's cut (the wheeled
  car, the rod twin, the tank of each fluid on bay 26): they are there for a later version's trailer to use.
  The run leaves one still from the middle of each shot in `run/showcase-shaders/screenshots`, to check the framing without
  watching it, and `-PtrailerShots=a,b` keeps only the named shots, so a new pad can be looked at in a short run. A shot left
  out takes its cues with it. A few shots also leave `check_*` stills from moments their middle one misses. Some shots set up
  what a later one films (the V8 is timed during `title_sequence` for `voice_v8`), so name the shot before too.
- **Framing.** No camera distance is typed in. Each `Shot` gives a box round its subject, in blocks from the pad's corner, with
  the angles it is seen from and how much of the frame it should take up at the start and at the end (more at the end is a push
  in, less is a pull back). A shot may also move from its box to a second one (`MOVES`: the finale's pull-back from the night
  V8's openings to the whole engine). A shot may also travel along the crank's line (`crank_throws` and `casing_styles`
  dolly along theirs). The one exception to the sums is a shot read through Create's goggles (`REACH`; none in 2.7's cut),
  which only reach so far, so it stands a set distance off with the block under the crosshair (the trailer's options set the GUI scale to 3, so the whole
  goggle readout fits). `client/ShowcaseRunFraming` works out where the camera stands so the whole box lies inside the safe
  area: clear of the letterbox and the caption, a little above the middle (`TrailerFramingTest`). Each shot names its own
  lens (`LENSES`, vertical field of view at its start and end, so a shot can zoom; 60 degrees for one that names none),
  whatever the game's setting is: long lenses flatten a subject against its background, wide ones stand close and make the
  near part loom. The camera's path through a shot is worked out once (`client/ShowcaseRunCameraPath`, held to it by
  `TrailerCameraPathTest`): the distance follows one smooth curve that keeps the box in frame all the way, rather than being
  placed afresh each frame, which breathed in and out; a wall, the wall tops or the floor in the way shortens it softly along
  the line of sight, so the camera eases in rather than stopping dead and turning; and a slow drift of a third of a degree
  keeps a moving shot from looking locked off (none in the stills, a shot through goggles or the first-person ones). A shot whose
  camera a wall holds more than 0.75 of a block nearer than its framing logs a warning (`held inside the walls`): look at its
  still. The camera's eye stays under the wall tops, so a high angle over a big subject in a courtyard comes in closer; the
  open V8's pad (and the car's) has no walls; its camera still stays over its own floor and under 12 blocks, and its shots
  look down on a long lens so the floor is all there is behind.
  An empty hand is never drawn (a first-person shot with nothing held, as a goggle shot is, showed a bare arm). A shot may set the time of day it cuts
  to.
- **The wheeled car.** With Create Aeronautics (its Offroad wheels) and Sable in the run, pad 11 has a turbocharged precision diesel
  inline eight with one driven Offroad wheel (the crank line runs out of the east end through a gearbox, a shaft down and a second
  gearbox into a wheel mount), three more wheels that roll free on a casing frame, and no walls. The pad's blocks are lifted into a
  moving structure by `ShowcaseRunAero` when a shot's cue calls `ShowcaseRunRover.liftOff`; the car drives off east (about 14
  blocks in twelve seconds) and the camera follows its world position, eased between server ticks so it does not step. Loose
  items from the Bank Builder are swept up. 2.7's 90 s cut has no shot of it (2.4's had `rover_departs`), so it stands on its
  pad; a shot of it belongs only in a run that has Sable. `record.py` loads Aeronautics by default (`runShowcaseShaders -PwithAeronautics`, or `runShowcaseAeronautics` with
  `--no-shaders`); `--no-aeronautics` leaves it, and the shot, out. Lessons for changing the car: a wheel mount costs 16 stress per
  rpm and takes drive from the block behind it; a large cogwheel meshes a small one diagonally; blocks that touch nothing are split off
  into structures of their own when it is lifted.
- **Gameplay clips.** `grow_engine` is seen through the player's own eyes, standing still (creative mode, the Bank
  Builder in hand), on a bare pad: one engine grows in six steps, two seconds apart: one cylinder, an inline four, a V8, a
  V16, the V16 in precision parts, and the V16 boosted. Each step is the Bank Builder's work on a fresh crank line, driven by
  `Cue`s (seconds into a shot); the other shots are a spectator's camera. The engine is rebuilt, not swapped, so no part items
  are dropped on the floor (any that are get discarded). `headphones_on` and `service_sump` are first person too.
- **The later pads and what is real in them.** Bays 15 to 17 (past the car's drive) hold the casing styles (four styles of
  cased shaft and cogs between casing pillars, and a Maker's Plate), a precision twin-turbo V16 with a MAF sensor that
  stands cold until a cue gives its heavy starter power, and a service bay. (`headphones_on` is by the turbocharged six.)
  The service bay and the
  refinery are built from Create's own machines and only the heat exchangers' heat, and the stock a tank or barrel starts
  with, is the harness's: used oil goes from the pan by a pump to a basin under a mixer (driven from the engine's crank,
  through a shaft, a gearbox and a cogwheel the mixer meshes with), charcoal and clay come from a barrel through a pair of
  funnels (an extracting funnel above an inserting one: a wall funnel only drops its item into its own cell), and a second
  pump returns the clean oil to the pan; a pump fills a spout from a tank, jerry cans ride a belt to an item drain, a pump
  takes the fuel into the engine's tank and another into a rail of pipes over the heads, which are not refilled by the
  harness. The refinery has a pump from a plant-oil tank, a barrel of coal through the same funnel pair, and two pumps to
  product tanks on its top. Pumps (and the mixer, and the belt) are turned by Create motors with a cogwheel beside them, as
  every starter here has a motor; `logPlumbing` writes the pumps' speeds and every tank to the log at the end of a run. The
  used-oil pump's motor is switched on at tick 600, after the charcoal and clay have arrived: with only 250 mB of used oil
  and no charcoal or clay the basin cokes it, which is the mod's own recipe. The toasts and chat the first-person clips earn
  are cleared every frame, and this mod's advancement sting and the game's toast sounds are dropped from the run's sound.
- **The pads of `client/ShowcaseRunFeatures`** (bays 19, 20, 22 to 24 and 26): a boosted gasoline six that `radiator_fan_basin`
  fits with radiators, a fan, a basin and a Mixer; a gasoline four with a variable-geometry turbo and a MAF sensor; a belt
  where two Deployers and two Presses make Copper Gaskets from Rubber ones; a twin-turbo gasoline V8 with anti-lag, for
  `flames_day` and the three shots after dark, where its throttles are opened by their idle stops and it is lifted off with
  redstone on its camshaft (its anti-lag is on for `flames_day` and `antilag_flames` and off for `finale_night`, whose note is
  heard clean, with no lift at all); the parts pad (`client/ShowcaseRunTurntable`):
  the three pistons, five rotors, three connecting rods, the Piston Ring and the Creative Service Kit as the game's item
  display entities, each three times an item frame's size above a casing plinth, two blocks apart and all inside the walls,
  turning a full turn in ten seconds (the displays smooth their own turn between two angles set half a second apart, so the
  harness draws nothing); the rotors, whose item models lie flat, stand upright and spin about their own north-south axis,
  face on to the camera; and, on bay 26, a bare crank line turned by a motor with a pair of each crank throw, and a tank of
  each fuel, oil and coolant along the north wall, behind the camera in the throws' shot. As its first shot begins the harness
  warms the V8 and, by reflection, gives it the mod's own crank inertia back in place of the recorder's five times (see
  "A steady crank" below), or it would be too sluggish to be seen revving.
- **The other pads** (bays 25 and 27 to 29; `client/ShowcaseRunWear` and `client/ShowcaseRunSounds`): a turbocharged
  gasoline four that loses a gasket in `wear_gasket_blown`; a twin with no flywheel and light rods (not filmed in 2.7's
  cut); the wear parts on depots and a face-up Mechanical Saw that belts are dropped onto; and an open-air V8 with a bare
  exhaust on each bank and no flywheel, timed crossplane, for `vee_front` and `voice_v8`.
- **The 2.7 pads** (bays 18 and 21; `client/ShowcaseRunStopGo` and `client/ShowcaseRunNitrous`). Bay 18: a gasoline inline
  four with no flywheel, so its speed answers within a shot, with a Variable Governor on its far journal (low idle 120, high
  idle 360 shaft RPM, 40 to 120 at the engine with the trailer's rpmScale of 3), a Compression Brake in its cam line and a Create speedometer where the flywheel would be, and east of it, behind a wall across the pad, a twin-rotor rotary whose two exhausts each go out through an Exhaust
  Brake (each engine's shots keep the camera in its own room, `ShowcaseRunStopGo.room`). Their redstone is target blocks set to a strength, as in the GameTests: `governor_lever` turns the governor's signal
  to full (the four takes some seconds to climb after it), `compression_brake` cuts the cam line's fuel and puts 15 on the brake, `exhaust_brake` shuts both valves
  and lets them go. Bay 21: a gasoline V8 at part throttle (an idle stop of 30%) whose shared intake breathes at its west end
  through a Nitrous Vaporiser, fed into its north face by a pump from a tank of liquid nitrous oxide as tall as the engine
  (the tank and pipe frost); a one-block refining column (a kindled Heat Exchanger, a Reboiler, two sections and a Condenser)
  with a Compression Condenser turned by a motor. A lever
  on a casing on top of the vaporiser switches it on during `title_sequence` and off near the end of `nitrous_vapour`. The harness keeps
  the vaporiser, the nitrous tank and the column's nitre solution topped up and draws the liquid off the column's top, so it
  never stops full. Each engine gets the mod's own crank inertia back for its shots, so the changes of speed show. The
  pad's two engines are heard one at a time (`ShowcaseRunStopGo.heard`): the four in its shots, the rotary in `exhaust_brake`.
- **What is staged for wear and heat.** `record.py` turns the wear mode on in the trailer's private game folder
  (`TRAILER_FEATURES`; a run started without it logs a warning and shows no damage). No part fails by chance during the run
  (`WearKeeper.roller`, the GameTests' hook). A cue puts the gasket in the mod's own failed state, with its own sound and
  smoke, because a real failure cannot be waited for. The radiator engine's block is held hot, short of critical. The V8s
  and the rod twin get the mod's own crank inertia while they rev, as the recorder's heavy crank would hide it. An engine
  just re-timed misfires for about five seconds, which is why the V8 is timed in the first shot, long before it is heard.
- **Clean sound.** The trailer's engines are spark engines where a diesel's knock would be heard (the five plain engines'
  inline six, with an intercooler, the test-bed four, the tuning four and the first single, which gets its battery), and the
  night V8's anti-lag is off once its flames have been shown. A take that knocked, spat and popped all through was traced to
  those: a diesel knocks hardest at idle and light load, which is how the trailer runs it, and a cylinder whose charge lights
  even a little early (`ExhaustLook.preignitionRattle`, from 1% of the burn lost) spits flame on a quarter or more of its
  firings. At the middle of each shot `ShowcaseRunEars` logs its pad's cylinders (`Showcase ears <shot>: N cylinders, N
  lighting early (worst x), N pinging, N unlit, N without a plug, hottest charge x of y`), so a rough take can be traced to
  its engine.
- **Sound and walls.** Every turbo blow-off heard is logged (`Showcase blow-off heard in <shot>: at x y z`), to trace a take
  with too many to its turbo, and so is every pop, spit and ping played as a sound of its own (`Showcase pop heard in <shot>`). Only the courtyard the camera is in is heard (sounds from other pads are cancelled as they start and stopped when
  the camera moves on). Engines are also kept to the courtyard by where their crankshaft is, because the shared "engine room"
  voice has no place of its own to filter by; during the car's shots only the engine on no courtyard is heard. The camera is held
  inside the walls (see Framing).
- **How it is recorded.** `record.py` copies the project to a private folder beside it (as every client run should be), starts
  `ffmpeg` on the whole screen when the game logs `Showcase trailer ready`, and stops it after the last shot. The game runs with
  Iris, Sodium and a shader pack (`runShowcaseShaders`; the pack is the first .zip in `tools/trailer/shaderpacks`, which is not
  committed; `--no-shaders` runs the game without them). At the same moment it records what the speakers play (WASAPI loopback, the
  `soundcard` package), which is the game's engine sound: keep the speakers on and nothing else playing, and leave the machine alone
  and other windows off the game while it runs. ffmpeg comes from `winget install Gyan.FFmpeg`; the graphics card's encoder is used
  when it has one. A take is made in `run/trailer/recording` and moved into place only when it has worked, so a failed run
  leaves the last good recording and its pickups to cut from (and the disk needs room for both for the length of a run).
- **Keeping sound and picture together.** The two recorders do not start at the same instant and the speakers lag the screen, so the
  game makes a sync mark in the lead-in: the screen goes white and an anvil clap plays, at one wall-clock moment it writes to
  `trailer_sync.json`. `record.py` finds the flash in the picture and the clap in the sound and measures how far each is from the first
  shot, and prints both next to what the recorders said. Without a mark (or if one is not found) it falls back to the recorders' times.
- **A steady crank.** The showcase engines turn at 40 to 70 rpm, where a light crank's speed ripples by several percent each cycle and the
  network shows it as shafts and presses that surge and jump. `record.py` gives the trailer's private game folder five times the
  inertia on the crank blocks and flywheels (`TRAILER_CONFIG`; a ripple goes as one over the inertia). It touches nothing in the mod.
  The shots named above that need a lively crank take it off their own engine.
- **Faster shafts.** From 2.7 the trailer's game folder also has the mod's server setting `power.rpmScale` at 3 (`TRAILER_POWER`),
  with Create's `maxRotationSpeed` raised to 768 to let it work (`TRAILER_CREATE`; Create writes its file on the first run, so a
  brand-new private copy takes it from the second). Every engine's shaft turns three times as fast, which sounds much better on film
  (author, 2026-12-03). The video descriptions say so (`description` and `vertical_description` in `captions.txt`).
- **The post-production code.** `post.py` is the command; each stage has a file beside it: `plan.py` (the words, the edits, the
  shots and their pickups, and from them the pieces of a cut), `cards.py` (everything drawn), `render.py` (one piece to a video
  file), `soundtrack.py` (the mix) and `export.py` (`.srt`, descriptions, thumbnails). `media.py` holds what these share with
  `record.py` and the sound scripts.
- **How it is cut.** `plan.py` takes the order and the length of every piece of the full cut from `tools/trailer/edit.txt`
  (`<shot> <seconds> [at=] [speed=] [lift=] [engine] [quiet] [cold] [end]`; every piece a whole number of half bars, 1.5 s at the music's 80
  beats a minute, so the cuts fall on the beat). It renders each piece on its own: its stretch of the recording (sped up when the
  line says so; `lift=` first brightens the shadows of a dim shot), a light grade (a slight S-curve, a hint of warm highlights and cool shadows, a faint vignette), a 2.2:1 letterbox, and a caption at
  the lower left that slides in, with its chapter's name over it in gold (`chapter <shot>` lines of `captions.txt`; a `quiet`
  piece keeps the caption before it). A chapter starts with a punch-in (the shot comes in 12% pushed in and settles back in
  0.4 s, with a fast ease out; it replaced a white flash in 2.7) and a hit. The full cut opens on the title card, before anything else: it
  slams the title (the mod's round icon, `docs/images/icon.png`, the "CREATE" lettering
  `docs/images/create_lettering.png`, placed by `tools/create_lettering.py`, and the gold wordmark `docs/images/wordmark.png`)
  over the title shot with a punch-in and a boom as the music starts, and ends with a riser into the last shot. There is no end
  card after it: five seconds before the end of that shot (the `end` piece) the title, the version line from `gradle.properties`,
  "Links in the description" and the AI notice (`outro_notice`) come in over the footage with a sting, and it fades to black.
  Everything on the wide cards keeps 16 px clear of the letterbox's bars, and `cards.py` stops rather than draw past them (the
  first 2.7 take's icon reached into the top bar and its AI notice into the bottom one).
  Earlier versions' features are a montage of a beat and a half each, under one caption. Each version's 16:9 thumbnail should
  look unlike the last ones, since YouTube treats look-alike thumbnails as the same video: with a `thumbnail_title:` it is drawn
  in the headline layout (the frame pushed in and placed by `thumbnail_zoom:`, `_x:` and `_y:`, the title in big letters on a
  dark band down the right, the first line big and gold, the CREATE lettering and wordmark under a copper rule,
  `thumbnail_badge:` on a plate, the logo top left; 2.7's reads "NITROUS / FOR ENGINES"); without one, the older layout with the same title as the cut;
  `tools/listing_art.py` makes the golden listing tile `docs/images/listing_gold.png`.
  All the text is drawn in Minecraft's own font by `mcfont.py`, from the game's font bitmap.
- **The sound.** Mixed in numpy (`soundtrack.py`): the game's sound of each piece (sped pieces keep their pitch), brought to one level; the music
  from the title on, which drops to 40% under an `engine` piece while the engines come up; and the hits (`tools/trailer/sfx.py`,
  synthesised: an impact, a riser, a sting). The mix is brought to -14 LUFS, a true peak of -2 dB, by a two-pass loudnorm. The
  music is the first file in `tools/trailer/music/` if there is one, otherwise a backing track that `tools/trailer/music.py`
  synthesises (original, so nothing to license; 80 beats a minute, a bar of three seconds): since 2.7 a driving, mechanical
  groove in A minor (Am, F, Dm, E) built up in layers, a sub, a pumping sixteenth-note bass and a dark pad with metal ticks,
  then a kick and hats, a backbeat and a plucked arpeggio, the bass and pad ducking under the kick. It replaced a soft pad
  over Am, F, C, G. It needs `numpy` and `scipy`.
- **The cuts.** The full trailer, a teaser (the shots named by `short_shots` in `captions.txt`, three seconds each and the
  last a bar and a half, with no card and no fade, so a Shorts player loops it cleanly: the title over the first from its
  first frame, a few big words over each after it, and the links and the AI notice over the last, its strongest) and, for a version with a `tools/trailer/vertical.txt` (2.7 has one), a vertical cut
  for Shorts, each with a `.srt` of its captions, a thumbnail from the shot `thumbnail:` names (or a thumbnail still: a scene
  staged and filmed after the cut's last shot for the thumbnails only, made by `still(...)` in `ShowcaseRunShots`, in no edit
  and with no caption; 2.7's are `thumb_nitrous` and, for the Shorts one, `thumb_tank`), and for the vertical cut a 9:16
  thumbnail from the shot `vertical_thumbnail:` names
  (`vertical_thumbnail_at:` seconds in, with `vertical_title:` and `vertical_sub:` for its words;
  `vertical_thumbnail_zoom:`, `_x:` and `_y:` size and place its 9:16 window). Each version's trailer gets a Shorts thumbnail
  of its own. It has to stop someone who is only browsing YouTube, and show the update at a glance: the framing does that
  (2.4's was the exhaust flame, for Running Hot), so the title need not. The title is a few words that hook, with "for Create" under it,
  and `vertical_badge:` names the update on a plate of its own, so no version number reads as Create's.
- **A vertical cut,** when a version has one: its own edit, `tools/trailer/vertical.txt` (its header says what each option
  does), cut for a feed where a
  viewer decides in the first second: no title card and no 16:9 band at the start, but full-frame fast machinery (2.4's
  pulled back from a barking exhaust mouth; 2.7's opens on the anti-lag V8 spitting flame under "In Create, build real
  engines", which says what the mod is), with big words on the first frame, each piece showing something happen, every piece
  at least three seconds and the whole cut at most ninety, the words clear of the bottom fifth and the right edge where the app draws its own buttons. A `fit` piece
  shows the whole 16:9 picture in a band on a blurred copy of itself (`zoom=` for a small subject), the others a 9:16 window
  (`x=` moves it). A shot framed for 16:9 loses its subject in that window, and a Short of bands over a blur was one the
  author would scroll past (2026-12-03), so 2.7's vertical cut has shots of its own (`tall(...)` in `ShowcaseRunShots`,
  framed by `ShowcaseRunFraming.Safe.TALL` so the subject fills the window above the words, filmed after the full cut's last
  shot and used in no other edit), and its pieces need neither `fit` nor `x=`. The AI notice is on the end piece only, with nothing in a corner before it (author, 2026-11-27):
  the full `outro_notice` with `ai_docs` under it, pointing to [AI.md](AI.md). In place of "Links in the description" the end
  piece has a gold arrow, low on the left and bobbing, pointing down at the Short's related video with the words of
  `vertical_pointer:` ("Watch the / full trailer"): set the full trailer as the Short's related video when uploading. The end
  piece lies over footage and does not fade, so the Short loops cleanly. It writes `run/trailer/description_vertical.txt` too, with the AI
  notice and the address of AI.md (`ai_docs_url`) in its first lines; the full description carries that address as well.
  `TrailerCoverageTest` checks the edit names real shots on the beat, has words on every piece and ends on the end piece,
  that every shot filmed for it is in it and in no other edit, and that the AI lines are there and AI.md exists;
  `TrailerFramingTest` holds a tall shot to the window.
- **The gameplay clips.** The first-person shots keep the player's hand and the item in it; the recorder hides the hotbar, the
  crosshair and the picked item's name (`ShowcaseRunHooks.onRenderGuiLayer`).
- **The video description.** Every full cut also writes `run/trailer/description.txt` (`export.py`, so `--post-only` too): the pitch, the links, chapters from the `chapter <shot>` lines (a chapter under ten seconds long is dropped, as YouTube would ignore it), the version line and the AI notice with the address of [AI.md](AI.md). The words, links and chapters are in `captions.txt`; the Modrinth and CurseForge addresses are not there yet (`export.py` does not guess them).
- **The pinned comment.** Pin the FAQ in [FAQ.md](FAQ.md) under each trailer once it is posted, after checking it against that release's changelog.
- **Output.** `run/trailer/trailer.mp4`, `trailer_teaser.mp4`, `thumbnail.png` and `description.txt` (and a vertical cut's `trailer_vertical.mp4`, `thumbnail_vertical.png` and `description_vertical.txt`), with the raw recordings and the shot timings beside them.
- **Keeping it current.** `src/smoke/trailer-parts.txt` has a line for every block and item saying which shot shows it, or why none
  does. `TrailerCoverageTest` fails when a new part has no line, when a line names a shot that does not exist, when a shot has no
  caption, when a shot is missing from `edit.txt`, is there twice, or has a piece that is not a whole number of half bars, when a
  piece of either edit runs past the end of its shot, and when the full cut's last piece is not its one `end` piece. A significant new part goes on a pad (or a new one), gets a shot in `ShowcaseRunShots`, a caption and a line in `edit.txt`, and its line names the
  shot. A `later` line is a part that is significant and not in the trailer yet: a debt, kept in the open.
- **Length budget.** The full trailer may run up to 90 seconds (title shot and the end piece included); 2.7's runs 90 s.
  Viewers of every long trailer up to 2.4 left at about a minute whatever its length (YouTube Studio, 2026-11-24 to 12-02), so
  a version's best shots go before 0:45 and the end is short, over footage. `TrailerCoverageTest` fails an `edit.txt` that
  adds up to more. When new parts would push it past, shorten shots, run a caption on over quick ones (`quiet`) or drop a shot
  that shows no part, rather than let it grow.
- **What it cannot see.** The test cannot tell that a part is really on screen in its shot, and nobody has heard the synthesised music
  played through speakers. A person watches the cut before it is posted.

## The tutorial video

A second harness records a tutorial: how to get a basic engine running, then two upgrades. It is a development aid like the
trailer, kept out of the jar and the coverage count.

```
python tools/tutorial/record.py              # plays the game, records screen and sound, cuts both videos
python tools/tutorial/record.py --post-only  # cuts the last recordings again (new captions)
```

- **What it shows.** One pad. Through the player's own eyes, with the hotbar and crosshair on, a one-cylinder diesel is built
  block by block (crank, a flywheel on its line, cylinder and its parts, camshaft beside the block, air intake, exhaust
  outlet, oil sump,
  starter on a hand crank, a pump on the head and a tank filled to the top), timed with the Timing Tool and cranked into
  life. It is then stopped, given a turbocharger (with its pipe run) and started again, and last a MAF sensor. Create's
  goggles are worn for the looks at the running engine, put on once the camera has arrived. The hotbar holds the parts in
  the order they are needed (`gametest/TutorialHotbar`) and each step switches to its slot. After each start the camera
  pulls back with no words and no interface, the second time by the turbo to hear it spool, and the boost readout is then
  held while it builds. After the last step the camera goes round the finished engine, and the game lists what to gather
  (`gametest/TutorialParts` counts it from the steps); the cut puts both first, the turn under the title.
- **A steady camera.** The moves to a look or a crank are slower than the moves to a block. The player flies with no
  flying speed, so sneaking cannot sink them to the floor, where flight ends and the camera drops into a crouch; the run
  reports a step in which that happens.
- **The steps.** `gametest/TutorialSteps` lists them (what is held, what is clicked, where the player stands); `gametest/TutorialScript`
  plays them with the game's own right click, on the server's ticks. In the video each click is made from the player's own
  game (`client/ShowcaseRunTutorialHands`), so blocks sound, swing and break as they do for a player; the GameTest clicks on
  the server. `client/ShowcaseRunTutorial` moves the eyes between steps, going round the engine, and writes when each step
  began.
- **Keeping it true.** The GameTest `TutorialGameTests` plays every step with a player and checks the world after each, that the
  crosshair can see what the step clicks from a player's reach, that a look through goggles is at something with a readout, and
  that the engine runs, boosts and reads on the MAF sensor.
  A change to the mod that breaks the lesson fails there. `TutorialCaptionsTest` keeps one caption line per step, in order, and each caption up long
  enough to read. A block takes a second and a half, one caption covers a section of them (`-` lines), and a step whose
  section needs longer is held longer (`Step.lasting`). It also keeps every chapter at least ten seconds long, or a
  video site drops the description's chapter list.
- **Recording.** `record.py` shares the trailer's recorder (screen, speakers, the sync flash). It runs in a private copy,
  `create-engines-tutorial-video`, with the trailer's shader pack (`--no-shaders` without) and the mod's default settings:
  the trailer's heavy crank is not used. Run it with a Python that has `soundcard`, `numpy`
  and `Pillow`; it refuses to start without them. Windows HDR must be off, or the picture comes out far too bright.
  It takes the screen for about eight to ten minutes: the last of them save the opening turn. A step that
  goes wrong in the game is listed at the end of the run.
- **The cut.** `tools/tutorial/post.py` puts the turn round the finished engine first with the title, then the parts list,
  drops the title's seconds of the empty pad, keeps the rest of the run, adds each step's words at the top (`captions.txt`,
  in Minecraft's font) with the chapter and step number, and the outro, which comes a moment after the last caption has
  gone; the game's sound only, no music. The result is `run/tutorial/tutorial.mp4` and, the same length,
  `tutorial_vertical.mp4` (9:16: a square of the picture's middle over a blurred copy, the words above it, the square
  moved right while a goggle readout is up, and a two-column parts list the game draws for it), with `tutorial.srt`, `description.txt` (chapters) and `thumbnail.jpg` (a picture from the
  turn, with the title).
- **The turn.** A screen recording picks the game's frames up unevenly, so the turn judders in it. Once the recording has
  stopped, the game runs at a twentieth of its speed and saves the turn again as one picture for each frame of the video
  (`client/ShowcaseRunTutorialFrames`, into `run/tutorial/tutorial_frames`); the cut takes the picture from those and the
  sound from the turn in the recording. The rest of the video is the screen recording.
- **What it cannot see.** Nothing checks that the camera frames a step well or that the words read in time: a person watches
  the video before it is posted.

## The gallery pictures

`python tools/gallery.py` takes the mod page's engine pictures again with the trailer's shader pack: it runs `runShowcaseShaders`
for the `engines` and `accessories` sets in a private copy (`create-engines-gallery`), keeps every still in `run/gallery/all`, and
puts the ones `tools/gallery_shots.txt` names in `run/gallery/pick` under the gallery's file names. `--apply` copies the picks over
`docs/images`; the git diff of the images is the review. Every picture is kept under 2,000,000 bytes (the sites' 2 MB limit): `gallery.py` shrinks a bigger still (optimised PNG, then 256 colours, then smaller), and `GalleryImageSizeTest` fails a picture in `docs/images` that is over. It opens a real window, so do not run it while recording the trailer.
Pictures from other runs (goggles, management, coupled, new parts) are not in the table and are left alone.

**Ponder pictures.** `--sets` also takes `ponder` (on by default): the game opens every Ponder page this mod registers, scene by
scene, and photographs each one just before every keyframe and at its last frame, at most eight a scene
(`client/ShowcaseRunPonder`, the tick choice in `PonderShotPlan`). The pages are read from the Ponder index, so a page added this
release is photographed with no list to update. The stills are `showcase_ponder_<component>_<scene>_<step>_a.png` in
`run/gallery/all`, and `run/gallery/ponder-shots.txt` lists each with its scene title and tick. To show one in the gallery or the
README, add a line to `tools/gallery_shots.txt` (`<gallery file>` tab `ponder_<component>_<scene>_<step>`); the next run replaces it.
It needs no shader pack and runs in the plain game (`runShowcase -PshowcaseSet=ponder`).

**Every release.** `python tools/release_art.py --apply` does all of it: `gallery.py` for the engine and Ponder pictures,
`listing_art.py` for the golden listing tile, then a check that each picture `docs/images/gallery.txt` lists exists and is under
2 MB, and the list of what changed in `docs/images` (the git diff is the review). `--skip-game` redraws the tile and checks
without opening a window. `GalleryTablesTest` keeps `gallery.txt` and `gallery_shots.txt` consistent with `docs/images`. Modrinth's
gallery is uploaded by the tag (`gallery.yml`); CurseForge's is replaced by hand.

Two small sets check one look each, with and without the shader pack (`runShowcase` and `runShowcaseShaders`, in a private
copy): `-PshowcaseSet=frost` photographs a pumped nitrous rig as its frost grows, and `-PshowcaseSet=airflow` the first engine
running, close on its air intake and on its exhaust by day, at dusk and at night, four frames each (`airflow_*.png`).

## The log allowlist

`src/smoke/log-allowlist.txt` lists log lines that are known harmless. **Every entry must say why.** A line you cannot
explain is a bug. A line starting `warn:` is a *known intermittent* message: still reported, as a warning, so it stays
visible without making the build flaky (there is no such entry today). Review the list whenever Create, NeoForge or Minecraft is updated and delete entries whose
reason no longer holds.

A list of its own, named by a compatibility row, holds what only another mod's jar causes: it applies to that row alone, and
a test holds it to the lines it names. Adding one is the author's decision.

## Adding to it

* New block, item, fluid, recipe, sound or particle: nothing to do. The audits walk the registries, so new content is
  covered the moment it registers; a gap (no loot table, no translation, no item model) fails on its own. A block that is
  *meant* to have no item or no Ponder page (or an item meant to have no page) goes in `ServerAudit.NO_ITEM` / `PonderAudit.NO_PAGE_NEEDED` with a reason.
* New setting: add it to the tuning sweep in `SmokeAuditGameTests` or the config sweep's list in `ConfigKnob`; the sweep
  fails and names it until you do.
* New goggle readout or item tooltip: nothing to do. A readout that only appears in a state the fleet and gallery never
  reach (a failed part, say) is not read; put that state in the fleet or give it its own GameTest.
* New block entity: it is swept automatically. If its save is legitimately not stable across a load, add the changing key
  to `ServerAudit.VOLATILE_KEYS` with a reason.
* New engine behaviour worth guarding: add a GameTest as before. Add a scenario to `SmokeAuditGameTests` only if it is
  about scale, time or lifecycle rather than one rule.
* New sound event: the fleet must make it play, or it shows as "never started"; add its trigger to the fleet in
  `SmokeAudit.fleet`.
  Two documented exceptions are started by hand at the end of the run if the fleet did not, and a check fails if the sound
  engine never hears them: sounds that fire by chance by design (`CHANCE_SOUNDS` in `SmokeAudit`: the cooling tick, the
  pre-ignition knock and spit, the flare whoosh, and the wear mode's failures and warnings), and recordings the fleet has
  no reason to play (`FALLBACK_SOUNDS`: the catches and stalls an engine's note normally synthesises, and the retired
  clatter loop). Any other sound must still be started by the fleet. The whistle
  needs the camera within 48 blocks of the turbo, so the run stands there while the wheel is up to speed.
* A new class of failure you were bitten by: write the check that would have caught it first, in a layer that can fail
  the build, add a unit test that the check fires (and a line to the mutation script), then fix the bug.

## What it cannot see

* Whether anything *looks right* or reads as Create. Pictures are kept for a human; the pixel checks only catch the
  broken, the blank and the frozen.
* Audio quality. The audit proves every sound resolves, starts, and does not leak voices; not that it sounds good.
  [The sound bench](#the-sound-bench) finds faults in what the game plays, but not whether it sounds good either.
* Multiplayer, other mods, other GPUs, Linux and macOS. Everything here runs one machine's dev environment, single
  player, with Create and Flywheel only.
* Behaviour over a *real* long session (hours). The fleet runs about a minute; slower leaks need a longer soak.
* A dedicated server with real players. `jarServer` boots one from the built jar and runs engines on it, but no client
  joins, so nothing sent to a client from a dedicated server is exercised.
* Save and reload of a whole world through the title screen. Block entities are save-and-load round-tripped, and chunks are
  unloaded and loaded, but the world is never closed and reopened from disk in one run.
