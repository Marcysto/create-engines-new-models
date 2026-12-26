# Forge 1.20.1 port: where it stands

Read this first when asked to "continue the forge port". The plan, the waves and the history are in
[docs/ROADMAP-3.0.md](../docs/ROADMAP-3.0.md), "Forge 1.20.1 port"; this page is only the current state and the next steps.

## Where

- The port is on `master` (`forge1201/`); port work happens in the worktree `../create-engines-port`, branch `port-wave0`.
  Merge `master` in before working, so `port.py` ports the current source.
- `forge1201/` is its own Gradle build: `../gradlew --project-dir . <task> -Pgenerated` from inside it.

## How it is built

- `port.py` generates the 1.20.1 tree from `../src/main/java` into `build/ported/java` with the regex rewrites in `rules.py`
  (`RULES`, `GAMETEST_RULES`, one-off `FILE_RULES`, which fail the build when they stop matching) and the transforms in
  `transforms.py` (block use, carried data, vertices, and `gametest_calls`, which moves a call whose receiver is a whole
  chain: a block state's two uses, a level's block capabilities, an item's data components).
- `overlay/` replaces a generated file by path (hand-ported files). `src/main/java/com/createengines/forge/shim/` holds the
  1.21 types and helpers the rewrites point at. `porttest/` is the port-only smoke test.
- Every file in the main build's `gametest/` is carried but those `gametest_skip.py` names, each with its reason.
- `port.py` also fails when a block entity the main build gives a capability is missing from the overlay `CECapabilities`.
- `OPTIONAL_UNTIL` in `rules.py` marks a carried test `required = false` until the wave that ports what it needs, with
  the wave named. Only for a cause that is understood; an unexplained failure stays required and red.
- `data.py OUT` ports the data files: recipes, advancements, tags and loot tables (through `loot.py`) to 1.20.1's folders
  and JSON, `c:` tags to `forge:`. Anything it has not checked against
  1.20.1 fails the build. `errors.py LOG [PATH...]` summarises a javac log.
- `port.py` also fails when a mixin of the main build's config is missing from `resources/create_engines.mixins.json`.
- `data.py` also ships the structures, `cam_profiles`, `part_effects` and NeoForge's furnace fuel map (read by
  `shim/FurnaceFuels`: soot burns); a data folder it does not know fails the build. `build.gradle` copies the fluid data
  maps and `config_presets`. `assets.py OUT` ships the assets, NeoForge model extensions under Forge names, and fails when a
  blockstate or model names a `create_engines` model or texture that is not shipped.

- `pack_rules.py` holds the engine designer's rewrites (the packed engine keeps its design through `CarriedData` and
  `CopyCarriedData`, as a worn part does), and `compat_rules.py` the optional mods'.
- `audit_rules.py` holds the client audit's and visual smoke test's rewrites (added to `rules.FILE_RULES`); `HARNESS`
  there names the harness sources that also get `transforms.gametest_calls`. `resources/create_engines.client.mixins.json`
  is the client mixin config; `port.py` checks both configs against the main build's.

## Checks

- The words `python tools/ce_run.py port-build` (build and `simTest`), `port-gametest`, `port-audit`,
  `port-{jei,emi,jade,curios,cc,kubejs}`, `port-jar` and `port-jar-neo` run the commands below. CI (`.github/workflows/port.yml`)
  runs all but the two jar words on every push.
- The optional-mod GameTest rows (`compat-rows.gradle`: `pollution`, `diesel`, `tfmg`, `energy`, `factory`, `lowheated`, `copycats`)
  are `../gradlew --project-dir . runGameTestServer -Pgenerated -P<row>`. CI does not run them.
- `simTest` runs the main build's `engine/sim` unit tests on Java 17. `-Pjfr` on `runGameTestServer` records
  `run/gametest/profile.jfr`.
- Compile: `../gradlew --project-dir . compileJava -Pgenerated`, then `python errors.py LOG`.
- GameTests: `../gradlew --project-dir . runGameTestServer -Pgenerated` (in the background), then grep the log for
  "required tests". The task can say BUILD SUCCESSFUL with failures; trust the count.
- Client audit: `../gradlew --project-dir . runSmokeAudit -Pgenerated` (a compat row: `runSmokeAuditJei -Pgenerated -Pjei`) (in the background; opens a game window for about
  3 minutes). `verifyClientSmoke` runs after it and prints the verdict; the full report, by category, is
  `run/smoke-client/smoke/client/report.txt` (the verdict lumps the game's checks under one `game` row).
- Library lookups for 1.20.1: `python tools/ce_lib.py --port ...` (Create's jar there is in SRG names).
- The built jar (wave 6): `../gradlew --project-dir . jarServer jarClient -Pgenerated` (in the background, about 6
  minutes). The jar to test or hand out is `build/libs/create_engines-<version>-1.20.1.jar` (reobfJar's; the one in
  `build/devlibs` is in Mojang's names and runs nowhere but the dev runs). `jarServer` is the main build's `JarServer`
  against a Forge 47 server install (`../../ce-server-test/forge1201-server`, `-PserverInstall`; made with Forge's
  installer `--installServer`, Create's `-all` jar from maven.createmod.net in its `mods`, the EULA accepted there by the
  author on 2026-12-08). `jarClient` (`jar_client.py`) launches a real client from Forge's `--installClient` folder
  (`../../ce-server-test/forge1201-client`, `-PclientInstall`; vanilla's libraries are fetched once, the assets read from
  the Gradle cache) offline, opens the world `jarServer` left, closes the window, and checks every mixin applied.
  Both run with `-Dmixin.debug.countInjections=true`: the configs' `defaultRequire 0` would otherwise hide an injector
  whose SRG target the refmap does not resolve. Reports: `run/jar-server/report/report.txt`, `run/jar-client/report/report.txt`.

## State (2026-12-10)

- **Waves 0 to 7 done. The author decided on 2026-12-10: the port releases with 2.9.0, with Create 6.0.8 as the minimum**
  (the only version tested; `mods.toml` says `[6.0.8,6.1)`).
- The engine flywheel parts are carried since 2026-12-12 (asked by the author).
- Pollution of the Realms is wired up since 2026-12-12 (`compat/pollution/` is carried; `compat-rows.gradle`).
- The main build's GameTest classes are all carried but those `gametest_skip.py` names: mods with no 1.20.1 Forge build,
  Sable and what needs it, the 1.21 TFMG engine rig, the tutorial video and 1.21's codecs. `LegacyWorldGameTests` keeps only
  its empty-save test: 1.21 saves do not load on 1.20.1.
- The port has no world fixtures of its own. Record them at the 2.9.0 release so later port updates are checked against it.

## Last run (2026-12-12)

- Forge: `port-build`, all 1036 GameTests, the client audit and the six client compat rows pass. The `diesel`, `tfmg`,
  `energy`, `factory` and `lowheated` GameTest rows pass (1036 each). `pollution` had one red check then; it passes since 2026-12-13
  (1036): the mod moves gas on, so that test now runs its engine in a glass room.
- NeoForge 47.1.106: all 1036 GameTests and the client audit pass (`ORG_GRADLE_PROJECT_neoforge=1`; `ce_run.py` then says the
  GameTest server never ran, as it reads the Forge run folder: the count is in `run/gametest-neo/logs/latest.log`).
- `port-jar` and `port-jar-neo` pass (2026-12-13, on the 2.9.0 commit): server 14 pass, 1 warn (the first-run config
  correction); client 13 of 15 mixins, the other two for GameTests only. The installs in `../../ce-server-test` were rebuilt
  that day (EULA accepted by the author). Forge's `--installClient` left no `versions/1.20.1/1.20.1.json`; it was copied from
  the NeoForge client's.

## Run of 2026-12-10, with the built jar

- Forge: `port-build` (1,545 simulation tests, none failed), all 880 GameTests, the client audit and the six compat rows
  (JEI, EMI, Jade, Curios, CC: Tweaked, KubeJS; 2,308 to 2,317 checks each, none failed) pass.
- NeoForge 47.1.106: all 880 GameTests and the client audit (2,308 checks) pass. The compat rows were not run there.
- The built jar on a real server and client, both loaders: `port-jar` and `port-jar-neo` pass (server 14 pass, 1 warn: the
  first-run "config corrected" line; client 11 of 13 mixins, the other two are for GameTests only).
- Not checked: how the jar looks (no screenshot judged), a client joining the dedicated server, play by hand.

## What wave 7 found

- Two port bugs, fixed: the Flare Stack had no fluid capability (pipes could not feed it), and a Flare Stack save with a bad
  fluid name threw.
- 1.20.1's GameTest runner keeps earlier batches' forced chunks and entities loaded, which slowed the timing tests;
  `overlay/.../mixin/GameTestBatchMixin.java` releases them between batches and removes their block entities (a chunk beside a
  later test's forced one ticks again, and an old engine in it took turns at that test's forced wear rolls, 2026-12-12).
- 1.20.1's packets are larger (positions as compounds, `ForgeCaps`), so `ServerBudgetGameTests` holds the port's own byte
  figures (`rules.py`); its packet counts are no higher than the main build's and the main build's limits are unchanged.
- `shim/StrictFields`: 1.20.1's `optionalFieldOf` reads a bad value as absent, so `CEDataMaps` is made strict.
- `shim/BlockCapabilityCache` uses `getChunkNow`: `Level.isLoaded` allocates on 1.20.1. It allocates on 1.21.1 too (a `ChunkPos`
  in `ServerChunkCache.hasChunk`, which the JIT sometimes removes), so the main build's `LoadedBlocks.isLoaded` asks `getChunkNow`
  and the alternator's rule for it is gone (2026-12-22).
- The stress walk's dropped items are swept after each state: 1.20.1 ticks ~72,000 of them until the server falls far behind.
- The alternator allocated 64 bytes a tick on Java 17 (two list iterators); its loops are indexed now, in the main build too.

## Shaky checks

No limit was changed. If one fails again, record the figure here and look for the cause.

- **Open, port CI is red on it (2026-12-23):** `aStarterLoopedOnItsOwnCrankDoesNotRunAwayAndStopsWhenTheBankIsFlat` reads
  7720.308 SU at tick 300 (limit 4000) on 1.20.1, the same figure every run, when nine more tests in an earlier-placed batch
  move it in the world. Reproduced on 8fd65a78 with nine empty `empty_large` tests added, so it is older than the tests that
  exposed it (`PackCasingGameTests`). Passes on NeoForge 1.21.1 with the same tests. The starter runaway fix (b8bfc412)
  appears not to hold at every position on the port; cause not looked into yet.
- `aShaftPutBackIntoARevvingLineTurnsAtTheCurrentSpeed`: "At tick 1507 the engine stopped: engine 0.0 rpm, STALLED", in 1 of 3
  full runs on 2026-12-26, and once before at the same tick (`docs/releases/v2.9.2.md`, exception 7). No failure is recorded on
  NeoForge 1.21.1. Cause not found; the same tick both times is worth following up.
- `aSourceOnATowerBurnsOutAboveAFlame` failed once (NeoForge, 2026-12-09). 200 copies on each loader all passed; not
  reproduced, cause not found.
- The crowd's wall time a tick read 2.6 to 3.1 ms in some full Forge runs, and 1.2 ms in the last two. It is a wall-clock
  budget; the outliers' cause was not found.
- The audit's "server ticks in 1000 client ticks" has failed twice in the CC row (410, 491) and since read 532 to 861 in
  every row. Likely the machine's load; not proven.
- The CC row's heap check failed once on one ~60 MB step in the middle of the fleet run; it did not repeat.

## NeoForge 1.20.1 (47.1.106)

- The unchanged jar runs there (it keeps Forge's `net.minecraftforge` packages and `mods.toml`).
- Installs: `../../ce-server-test/neoforge1201-server` and `neoforge1201-client` (NeoForge's installer, `--installServer` and
  `--installClient`; the EULA accepted by the author on 2026-12-09). The `java` on PATH here is a 32-bit Java 8 that cannot
  start it; use Java 17 (Gradle's copy in `~/.gradle/jdks`).
- `-Pneoforge` on any run task (`jarServer jarClient`, `runGameTestServer`, `runSmokeAudit*`) uses `neoforge_1201_version`
  from `gradle.properties`; run folders get a `-neo` suffix.

## Run of 2026-12-23

- CI had been red since 2026-12-21: the Copycats+ compat and then the engine designer's packed engine had no port rules.
  Both are ported (Copycats+ 3.0.10, `copycats` row).
- Forge: `port-build`, all 1142 GameTests, the same with the `copycats` row, the client audit and the six client compat
  rows pass.
- `port-jar` and `port-jar-neo` pass: server 14 pass, 1 warn (the first-run config correction); client 14 of 16 mixins,
  the other two for GameTests only.
- The audit plays sound and saves the game's options in its run folder: muting the game in its own menu fails the `threads`
  checks, and the saved volume of 0 then fails every later run of that row until its `options.txt` is deleted.

## Run of 2026-12-24

- The Benchtop Designer's stages 2 to 5 and the 3.0 behaviour changes are on 1.20.1: `port-build` passes and all 1179
  GameTests. Fixed on the way: the designer's screen and save on a mock player and a level-less block entity, and the port's
  own `fuel.json` reader, which had dropped `mixture_tolerance` and `heat_factor`.
- Create: Connected 1.2.4 needs Forge 47.4.0 (`ORG_GRADLE_PROJECT_connected=true`, `ORG_GRADLE_PROJECT_forge_version=47.4.0`);
  its checks pass there. Create: Bits 'n' Bobs 0.0.41 the same way (`bitsnbobs`): its checks passed; not run again after the
  fixes.
- Not run: the client audit and compat rows locally (CI runs them on push), `port-jar`, `port-jar-neo`.
- The synced data maps (`fuel`, `pack_figures`) go to a client who joins and after `/reload` (`shim/DataMapSync`); before, a client of a
  dedicated server had neither. Held by `aSentDataMapSaysTheSame` and the payload round trip. No client has joined a dedicated
  1.20.1 server to see it.
- The reworked designer screen compiles here with two rules in `pack_rules.py` (the wheel, comparing stacks).

## Next

1. At 2.9.0: the release record's port section, and the author's hands-on checks of the port.
2. Not run: Cold Sweat (2.4.5 for 1.20.1 does not get through loading in the dev server: its data names absent mods' items),
   TFMG's own engines on this mod's fuels (the rig builds the 1.21 engines), Sodium, Iris, Sound Physics, AmbientSounds; the
   compat rows on NeoForge; the visual smoke test (compiles, no run config); pitest (the main build's covers `sim/`).

## Publishing

- `publish.yml` builds and uploads this jar beside the main one on every tag (job `port`, `-Pmod_version` from the tag; channel
  from the release record). The `2.9.0-rc` in `gradle.properties` is for local builds only.
