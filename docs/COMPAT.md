# Compatibility matrix

The rows below are the support promise (docs/ROADMAP.md, Verification track item 10). A mod is listed as supported only
once its row is green. A row is green when the client audit passes under it with no failed check and a clean log
(the same verifier and log allow-list as the main smoke run), and the GameTest and unit layers pass on the same build.

```
./gradlew compatMatrix --offline     # every row that has a run configuration, each verified
```

Run it in a private copy of the checkout (see docs/SMOKE.md "Running it"). Each row has its own game folder
(`run/smoke-client-<row>`), so settings and logs never leak between rows.

| Row | How it is run | Status |
|---|---|---|
| Baseline: Create 6.0.10, Flywheel default | `runSmokeAudit` | see docs/releases for each release's record |
| Flywheel off | `runSmokeAuditFlywheelOff` (seeds `flywheel-client.toml` with `backend = "OFF"`) | see "Last recorded results" |
| Sodium 0.8.13 | `runSmokeAuditSodium` (Sodium on the early classpath, as its jar requires) | see "Last recorded results" |
| EMI 1.1.24 | `runSmokeAuditEmi` (the jar is copied into the row's `mods` folder; the audit fails unless EMI loaded and its plugin was given every refining route) | 2026-11-17, private copy: 1005 checks, 0 failures, 0 warnings; EMI shows the 4 shipped refining routes |
| JEI 19.70 | `runSmokeAuditJei`, same method, not part of `compatMatrix` | **author-tested, machine row still open.** The author ran the game with JEI in their own world on 2026-11-17 and reported the refining page works, and on 2026-11-24 reported JEI working well alongside Create Ultimate Factory (version of JEI and NeoForge not recorded either time). The machine row has never run: JEI 19.70.0.469 asks for NeoForge 21.1.238 and this build is on 21.1.228, so `runSmokeAuditJei` stops at startup. Until a JEI that this build accepts is in the Gradle cache (or the build moves to a newer NeoForge), the page is covered by compiling against JEI's API, `RecipeViewerCompatTest`, and that hand check |
| Oldest and newest supported Create | `-Pcreate_version=...` on `runGameTestServer` (and `runSmokeAudit` for the newest). Create 6.0.11 has no `slim` jar and needs Ponder 1.0.92 (`-Pponder_version=1.0.92`), and its build file line must drop `:slim`, in a private copy | 1.3.0, 2026-11-17: 6.0.11-346 passes the audit (995 checks, at 4854d59) and 224 GameTests (re-run at 12593bf); 6.0.10-257 passes 224 GameTests at 12593bf, and -265 and -281 passed at 4854d59; 6.0.10-217, -249, -251, -255 and -256 fail `aTransmissionShiftsFromNeutralToAuto` only. Listing says build 257 or newer |
| KubeJS 2101.7.2 (build 382) | `runSmokeAuditKubejs` (part of `compatMatrix`) (KubeJS and Rhino copied into the row's `mods` folder; the audit fails unless KubeJS loaded and a script listener receives the state change and milestone the engine code posts, which only happens if KubeJS found this mod's plugin) | 2026-11-17, private copy: 1061 checks, 0 failures, 1 warning (the render check "running engines move between frames" read 0% once). Re-run 2026-11-18 on the tree with the bent-pipe test: 1062 checks, 0 failures, 0 warnings, so that warning was a capture the audit does not yet make robust, not a KubeJS finding (it has not recurred in one re-run, which does not prove it gone). Scripts and wording in docs/INTEGRATIONS.md were not run by a player |
| CC: Tweaked 1.120.2 | `runSmokeAuditCc` (the jar copied into `mods`; the audit fails unless CC loaded and the world offers a `create_engines_engine` peripheral on a running engine's crankshaft that reads the engine). 1.121.0 needs NeoForge 21.1.265, so 1.120.2 is the newest that loads on this build | 2026-11-17, private copy: 1061 checks, 0 failures, 0 warnings. A real computer program was not run |
| Curios 9.5.1 (1.21.1) | `runSmokeAuditCurios` (part of `compatMatrix`) (the jar copied into the row's `mods` folder; the audit fails unless Curios loaded, then puts the headphones in its head slot and checks they count as worn, that the game's own head slot is empty, that every playing world sound is muffled and that none is once they are taken out) | 2026-11-20, private copy: 1103 checks; the headphones' 9 and the row's 9 Curios checks pass; **2 failures that are not Curios', the battery model's missing texture (see docs/releases/v2.0.0.md)**, so the row is not green until that is fixed. The screenshot shows the headphones drawn on the head through Curios. Compiled and run against 9.5.1 only; 9.6.0 not tried. Nobody has worn them in a real world with Curios' own screen |
| Jade 15.10.6 (1.21.1) | `runSmokeAuditJade` (part of `compatMatrix`) (the jar copied into `mods`; the audit fails unless Jade loaded, handed this mod's provider out for all four engine blocks, and the engine's tooltip lines for the running engine are real words) | 2026-11-21, private copy: 1130 checks (5 of them Jade's), 0 failures, 0 warnings. Nobody has looked at the overlay in a real world, so its layout and the settings screen entry are unchecked |
| Iris 1.8.14-beta.1 (with Sodium 0.8.13) | `runSmokeAuditIris` (part of `compatMatrix`) (Iris in `mods`, Sodium on the early classpath as in the Sodium row; the audit fails unless Iris loaded) | 2026-11-21, private copy: 1125 checks, 0 failures, 0 warnings. **No shader pack was loaded**: the row proves Iris and this mod start together, models draw and engines run, not that engine blocks, flames or exhaust look right under any shader pack |
| Sound Physics Remastered 1.5.2 | `runSmokeAuditSoundPhysics` (part of `compatMatrix`) (with Cloth Config; the audit fails unless the mod loaded) | 2026-11-21, private copy: 1125 checks, 0 failures, 0 warnings. The audit's sound checks (every event starts, no OpenAL error, the headphones' muffle) pass with it loaded; nobody has listened to an engine with its reverb and occlusion |
| AmbientSounds 6.3.11 | `runSmokeAuditAmbientSounds` (part of `compatMatrix`) (with CreativeCore; the audit fails unless the mod loaded) | 2026-11-21, private copy: 1125 checks, 0 failures, 0 warnings. Same limit as above: started and error-free, not listened to |
| Energy blocks of other mods: Create Crafts & Additions 1.6.0 | `runGameTestServerEnergy` (part of `compatMatrix`) (the jar copied into `mods`; `EnergyCompatGameTests` runs an alternator on a creative motor beside each block named in `create_engines.energySinks` and fails unless the block offers Forge Energy to that side, takes it, and holds some charge) | 2026-11-21, private copy: All 445 required tests passed with the mod loaded, log clean. Sinks: CC&A's Modular Accumulator and Electric Motor. CC&A 1.7.x needs NeoForge 21.1.248, so 1.6.0 (the newest that loads here) is the version run |
| Mekanism 10.7.19 (energy) | tried in the energy row, **left out** | A GameTest-placed Basic Energy Cube offered no Forge Energy on any of its six faces after 300 ticks (the block entity was there). Cause not found. Mekanism has a Forge Energy integration of its own, so players can very likely use it, but this mod has not shown it and does not claim it |
| Create: New Age 1.2.0 (energy) | tried in the energy row, **left out** | Its Basic Energiser took the alternator's charge, its Heater offers none (it is a heat block). The mod logs about 20 recipe parse errors of its own when loaded on this build's Create, so the row could not pass the clean-log check; not allow-listed |
| Flux Networks | not tried | Not on Modrinth for 1.21.1 NeoForge, so there is no jar to load. It uses the same Forge Energy capability the Alternator already offers |
| Create Aeronautics 1.2.1 + Sable 1.2.2 | `runSmokeAuditAeronautics` and `runShowcaseAeronautics` (Modrinth jars in the row's `mods` folder; not part of `compatMatrix` while red). 1.2.1 was the newest that accepted NeoForge 21.1.219; the build is now on 21.1.228, which the v2.0.0 record runs with Aeronautics 1.3.2 and Sable 2.0.6 | **red, 2026-11-18, private copy: audit 1059 passed, 1 warning (turbo_blowoff sound never started), 1 failure: a log error from Simulated about its own model (`simulated:block/rope_connector/block_horizontal` references a missing `minecraft:block`); not allow-listed, that is the author's call. The showcase with the bundle loaded draws this mod's injectors, spark plugs and pushrod feet with wrong (pink, green, black) textures; the same showcase with no addon, and with Sable alone, draws them correctly, so it is the Aeronautics bundle (Simulated, Aeronautics, Offroad) and not Sable or Veil. Cause not found; the audit passes with it on screen because it checks models and sprites exist, not pixels.** **Author-tested, 2026-11-18 (stage 0, first pass):** a Precision V-twin on a wheeled contraption (tires, a seat, driven in a `clientAeronautics` client, Aeronautics 1.2.1 + Sable 1.2.2) works, and the engine draws with correct textures after the atlas fix (ee3333d). Particles and sound were fine on the moving vehicle (the author's report; by ear and eye, not measured). Saving and reloading the world with the engine on the contraption also worked (author's report, same vehicle). Not tested: any other engine type (rotary, steam, boosted, multi-cylinder banks), propellers, levitite or other flying contraptions, assembling or disassembling with the engine running, multiplayer. One engine on one vehicle is a data point, not a support promise. **2026-11-28, private worktree at 4d3f829 plus the pocket-and-place test, NeoForge 21.1.228, Aeronautics 1.3.2 + Sable 2.0.6:** `runSmokeAuditAeronautics` passed (1647 checks, 0 failures, 2 warnings); `runGameTestServerSable` failed the speed budget (2.1 ms a tick for 16 engines against 2 ms, on a busy machine) beside an early form of the new test. **Same day, NeoForge 21.1.247, Aeronautics 1.3.3 + Sable 2.0.6** (set by `ORG_GRADLE_PROJECT_neo_version` and `ORG_GRADLE_PROJECT_aeronautics_version`, the build not moved): `runGameTestServerSable` passed every required test but the speed budget (4.8 ms, CPU near 96%); audit run 1 had 1646 checks and **1 failure** (no engine note in the 100 ticks after sound was paused, resumed and reloaded; not seen on 1.3.2 or without Aeronautics, one run each, cause unknown); audit run 2 **crashed while loading**, before any check (Create's registration: "Found unused register callbacks"; seen once, cause unknown); audit run 3, same code, **passed** (1647 checks, 0 failures, 2 warnings, the sound check included), which does not explain runs 1 and 2. The row stays red |
| Create: The Factory Must Grow (Community Edition) 1.3.3a | `runGameTestServerTfmg` (part of `compatMatrix`) (the jar copied into `mods`; `TfmgCompatGameTests` fails unless TFMG loaded and its diesel, gasoline, kerosene and naphtha, still and flowing, burn as the fuels they are tagged as, and crude oil, heavy oil, lubrication oil and LPG do not) | 2026-11-24, in the working tree (not a private copy): `runGameTestServerTfmg` passes its 1 test with TFMG loaded, 0 failures, 10 log warnings that are stale advancement ids in a temp progress file, not TFMG's. Only the fuel path is covered: TFMG's own engines, generators and the Create Diesel path were not tried against ours, and nobody has run both in a world |
| Create: Petrochem 1.3.3 | `runGameTestServerPetrochem` with `ORG_GRADLE_PROJECT_neo_version=21.1.230` set (the jar asks for NeoForge 21.1.230 or newer; this build is on 21.1.228, so it is not part of `compatMatrix` or the gate). The jar is copied into the row's `mods` folder; `PetrochemCompatGameTests` fails unless Petrochem loaded, its diesel, gasoline and kerosene, still and flowing, burn as those fuels, its crude, fuel oil, LPG and naphthas do not, its lubricant oils at full strength and an oil exchange makes no used oil from it, a diesel engine runs on its diesel and a spark engine on its gasoline, and its engines' loaded fuel recipes accept this mod's diesel, gasoline and kerosene | **green, 2026-11-27, private copy** (the working tree, which also held six changed block model files and another session's unfinished engine sound code): all 727 required tests passed, the five Petrochem ones among them, with a log the check accepts. The Petrochem jar ships 16 test and example recipes under a `gearbox` namespace that cannot load. This row alone ignores their errors (`src/smoke/log-allowlist-petrochem.txt`, approved by the author, 2026-11-27; `PetrochemLogAllowlistTest` checks that other loading errors still fail). Its engines were not run, and nobody has used the two mods together in a world; JEI and EMI with both loaded, and a sulfuric acid spill (Petrochem puts it in `minecraft:lava`) beside fuel, are unchecked |
| Create: Diesel Generators 1.3.16 | `runGameTestServerDieselGenerators` (not part of `compatMatrix`) | Its fuels burn here, an engine runs on its diesel and its gasoline, its engines' fuel tags hold this mod's fuels and no recipe clashes (`CompatFuelModGameTests`). Its engines were not run on our fuel, and nobody has used the two together in a world |
| Create Ultimate Factory | `runGameTestServerFactory` (not part of `compatMatrix`) | **author-tested, and a GameTest row.** The author played with it in their own world on 2026-11-24 and reports it works great alongside this mod (its version and the NeoForge version were not recorded, and what was built with it was not recorded). Nothing in this mod depends on it. The GameTest row (2.2.4) checks that the suite passes with it, the log is clean and none of its recipes takes what one of this mod's takes; no client was run |
| Pollution of the Realms 9.1.14.0 (mod id `adpother`) | `runGameTestServerPollution` (`PollutionGameTests`, which only do anything with the mod loaded). Not part of `compatMatrix` | Machine: the v2.0.0 record has the plain and the Pollution GameTest runs passing (docs/releases/v2.0.0.md); not re-run for this entry. **Played by another player** (reported to the author, 2026-11-24; their version and pack not recorded, and the author has not seen it): the compat works for them. One report is a data point, not a measurement of the rates |
| Other Create addons | the list is the author's to choose | **open: no addons chosen** |

What a row checks, beyond the audit's own sweep: no log errors beyond the allow-list, every model and all 131 Ponder
pages render, engines run and power their networks, and the fleet leaks nothing.

Not yet automated for any row: a world saved without the mod opening with it, and a world saved with the mod opening
without it (the second is a Minecraft behaviour, the first is covered by the legacy-world GameTests).

## Compatibility scores

The README and the mod page show one badge for each mod at each version tested: how many of that mod's compatibility
checks passed in CI. [COMPAT-CHECKS.md](COMPAT-CHECKS.md) lists every check, with each known gap and why. The badges are
updated by [the Compatibility workflow](../.github/workflows/compat.yml) on every push to `master`, once a week, and on
demand. It runs each row of [compat-rows.json](../src/smoke/compat-rows.json) on its own machine (`scripts/compat-row.sh`)
and publishes the badge files to the `badges` branch, which holds nothing else. A run started by hand on another branch
leaves its scores in the run's artifacts and publishes nothing.

A score does not replace the table above, which is where a mod is called supported or not, and where each row says what
was never tried.

What is counted (`CompatScore`):

- Each check listed for the row's mods in [compat-checks.txt](../src/smoke/compat-checks.txt): something the two mods are
  expected to do together. It passes only if a run reported it passing and none reported it failing. A known gap counts
  as failed, and so does one seen only by hand. A check nobody can answer yet is `untested`: the badge says how many
  there are, and they count neither way.
- Two checks for each run, whatever its size: that everything the run itself checks passes with the mod loaded (every
  GameTest of the suite, or the whole client audit), and that its log has no error.
- A row with several runs adds them up. The percentage is rounded down, so one failure never shows as 100%.
- No percentage is shown when a run did not finish, or when the log does not show the mod at the version on the badge (or
  Flywheel refused the setting that turns it off). The badge says which.

A score is only as wide as its list: a row with few checks (the badge shows how many) says little. A known gap's test
passes while the gap is open, so the release gate stays green; when the gap closes the test fails until the list says so.
Listing a new gap is the author's decision, never a way to quiet a failing check.

The mods' GameTest rows run by name (`./gradlew runGameTestServerCc`, and `Kubejs`, `Curios`, `Jade`,
`DieselGenerators`, `Factory`, made in [compat-rows.gradle](../gradle/compat-rows.gradle)). They are not part of
`compatMatrix` or the release gate.

CI runs on Linux with a virtual display, software rendering and no sound device. A check that fails only for that reason
still counts against the score: the score is what that run measured, and the run's logs and report are kept with it. Rows
that need a newer NeoForge than the build's are given it by their `gradle` entry.

To add a check: list it in `compat-checks.txt`, report it from a GameTest (`CompatChecks`), and regenerate the page
(`COMPAT_DOCS_REGEN=1`, `CompatChecksDocsTest`). To add a mod or a version: add a row to `compat-rows.json` and its badge
to the tables in README.md and docs/LISTING.md (`CompatBadgeDocsTest` fails until all three agree, and when a
compatibility run has no row). Old versions keep their rows for as long as they are listed as tested.

## Last recorded results

Run 2026-11-16, private copy, Create 6.0.10, NeoForge 21.1.219:

| Row | Checks passed | Failures | Warnings |
|---|---|---|---|
| Flywheel off (`backend = "flywheel:off"`; the value `OFF` is rejected by Flywheel and silently falls back to the default, which the first attempt did not notice; after changing the value, search the row's log for "not a valid resource location", which is not yet an automated check) | 963 | 0 | 2 (a Ponder page without a storyboard for the Maker's Plate; one sound event the fleet did not trigger) |
| Sodium 0.8.13 (loaded, confirmed in the log) | 964 | 0 | 1 (the same Ponder page) |

The warnings are the audit's existing ones and are not specific to a row. Both rows are green, so Flywheel off and Sodium 0.8.13 are supported on this build.

1.4 development, 2026-11-17, private copy (`ce-stage2-copy`), Create 6.0.10-281: `./gradlew compatMatrix` green. Flywheel off 1053 checks, Sodium 0.8.13 1053, EMI 1.1.24 1056 (the three extra are the EMI fuel and part page checks), each with 0 failures and 0 warnings. These are development numbers from before any release record; they were taken with the blueprint, frame, import, API and pack-tool work in the tree but not committed.

1.4.0 release gate, 2026-11-17, private copy, Create 6.0.10-281, f1c04bd: `./gradlew compatMatrix` green. Flywheel off 1059 checks, Sodium 0.8.13 1059, EMI 1.1.24 1062, each with 0 failures and 0 warnings. Create 6.0.10-257 and 6.0.11-346 (Ponder 1.0.92, `:slim` dropped in the copy): GameTests only, "All 305 required tests passed" on be47755. JEI: unchanged, machine row still open.
