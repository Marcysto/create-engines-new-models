# Ports and backports

What to expect if you play Create: Engine Engineer on anything other than **Minecraft 1.21.1, NeoForge, Create 6.0.10**.
That build is the main one. It is the only one that is released today, and every promise in the rest of the docs is about it.

Each claim below says whether it is **true now**, **the plan**, or **not known yet**. A port page on Modrinth or CurseForge
links here and says which row of the status table it is. The plan itself (waves, open questions) is in
[ROADMAP-3.0.md](ROADMAP-3.0.md), under 2.9, "Forge 1.20.1 port".

## Status

| Build | State |
|---|---|
| 1.21.1, NeoForge, Create 6.0.10 | **Released.** The main build |
| 1.20.1, Forge, Create 6.0.8 (the same jar on NeoForge 47) | **Test build, to release with 2.9.0.** Not released yet. The mod's GameTests, the simulation's own tests, the client audit (models, every Ponder page, a running fleet, sounds and leaks) and the built jar in a real server and client pass. It has not been played by hand. The current figures are in `forge1201/PORT-STATUS.md` |
| 1.20.1, Fabric, Create Fabric 6.0.8.1 | **Dropped.** Not planned |
| 1.21.1, Fabric | **Not planned.** No official Create 6 for it |
| Newer Minecraft versions | **Not planned yet** |

A release tag publishes the port beside the main build, on the channel the release record names
([STABILITY.md](STABILITY.md)). A row moves to "Released" only when a signed record in `docs/releases/` has its port boxes
complete and names the `release` channel. A port that is not on that list is a test build and says so on its page.

## What is the same on every build (true now)

The engine simulation (`sim/`, package `com.createengines.engine.sim`) is its own Gradle module of plain Java with no
Minecraft, loader or Create classes in it. Every build is made from the same copy, so:

- The numbers are the same: torque, boost, heat, fuel burn, firing order, thin air and cold. The baseline files
  `compat/behaviour.txt` and `compat/trajectories.txt` are checked against the shared module, and a port runs the same
  checks.
- A fuel, part or config value means the same thing on a port as on the main build.
- The simulation's own unit tests need no game.

`ArchitectureRulesTest` fails if anything in `sim/` imports the game. The module compiles with `--release 17`, because
Minecraft 1.20.1 runs on Java 17. Where the simulation used a Java 21 method, it uses a copy of the JDK's own
definition instead (`SimMath.clamp`, compared bit for bit with `Math.clamp` by `SimMathTest`), so no result moved.

## What may differ (the plan, not yet checked on a build)

These follow from the Minecraft and loader version, not from the engines:

- **Data maps.** Fuels, part stats and other parts-as-data use NeoForge data maps, which 1.20.1 does not have. The port
  reads the same files through another mechanism (the spike showed one that works).
- **Saved worlds do not move between builds.** A world saved on 1.21.1 cannot be opened on 1.20.1, and the mod makes no
  attempt to convert it. Blueprints shared as text are the one thing meant to cross, and only between builds that say so.
- **Items and recipes** use each version's own formats. Recipes, advancements and Ponder pages should match the main
  build, but anything that cannot be done on the older version is dropped, and the port's changelog lists each one.
- **Common tags.** 1.21's common tags are `c:` (`c:diesel`, `c:seeds`), 1.20.1's are `forge:`. The port reads and ships
  the `forge:` ones, so another 1.20.1 mod's fuel in `forge:diesel` runs as diesel. True on the port's build now.
- **Models.** The same files, with NeoForge's model extensions under Forge's names (the buckets' fluid model, composite
  models, an element's own light level). True on the port's build now, and checked in a client by the client audit.
- **Mod IDs and config files** stay the same, so a pack can use the same config files.
- **Sounds and models** are the same files, redrawn only where the older renderer needs it.
- **Create's version.** 6.0.8 is the lowest the port takes, being the only one tested; the main build has 6.0.10. Where the mod leans on something 6.0.10 fixed, the
  port brings that fix back for the mod's own blocks only, and says so here. So far: 6.0.10 treats two speeds within
  1e-4 as equal when a new speed spreads, 6.0.8 needs them exactly equal, and a transmission's gear ratio there and back
  is not always exact in float, so on plain 6.0.8 a transmission could break itself at some speeds. The port compares
  with 6.0.10's tolerance wherever one side is the mod's block (`CreateSpeedToleranceMixin`); Create's own networks
  are left as 6.0.8 has them. Approved by the author on 2026-12-08.

## Compatibility rows (what a player should expect)

The main build's rows are in [COMPAT.md](COMPAT.md). A port does not have to pass all of them to be released, but it
must say which it passed, which it failed and which it did not run. A row is green only after the run, and "not run" is
never written as "works".

| Row | Expectation on a port |
|---|---|
| Unit tests and the shared simulation | **Must pass.** A port with a red simulation row is not released |
| GameTests of the engines, fuels and recipes | **Must pass** on the port's own build |
| Client audit (models, Ponder, running fleet, leaks) | **Must pass** on the port's own build |
| Create Aeronautics and Sable | **Not known.** Whether a 1.20.1 build of either exists has not been checked |
| Pollution of the Realms, Create: Diesel Generators, Create: The Factory Must Grow | **Run if a build for the port's version exists.** Listed as "not run" otherwise |
| JEI, EMI, KubeJS, CC: Tweaked, Jade, Curios | **Run if a build for the port's version exists.** A red row is listed with its cause |
| Sodium, Iris, Sound Physics, AmbientSounds | Same. A red row is listed, not hidden |
| NeoForge 1.20.1 (47.x) | **Run on the port's jar.** The same jar, no separate port: `jarServer jarClient -Pgenerated -Pneoforge` |

A port that fails a "Must pass" row is a test build, not a release.

On Forge 1.20.1 (2026-12-12): the client audit is green with JEI (it needs `mezz_config`, JEI's own library), EMI, Jade,
Curios, CC: Tweaked and KubeJS, and the GameTests are green with Create: Diesel Generators, Create: The Factory Must Grow,
Create Crafts & Additions, Create Ultimate Factory and Create: Low-Heated (its engines were not run on this mod's fuels in
TFMG's case: only this mod's engines on TFMG's fluids). Pollution of the Realms 8.1 is wired up and has one red check:
engines release more carbon than sulfur, but its gas moves on too fast for the test to see it in the air. Not run: every
other optional mod, Create: Cold Sweat among them. None of these rows has been run on NeoForge 47.

The port has no integration with Create Aeronautics and Sable, Create: Pocket Sized, Deep Seas, Atmospherics, Electro
Energetics, Petrochem or Power Grid, none of which has a 1.20.1 Forge build we found (`forge1201/gametest_skip.py`).

## What a port does not promise

- That its release dates follow the main build's. The main build comes first.
- That every feature of the main build is in the port at the same time. A feature that is missing is named in the changelog
  with the reason.
- That a bug seen on the main build is fixed on a port the same day, or the reverse.
- Support for a pack that mixes builds. Use one build per world and server.

## How the work is laid out

- `sim/`: the shared simulation. Plain Java, compiled for Java 17, no game. The main build and every port depend on it.
  The root build packs it into the mod's jar and counts it in the coverage and mutation tasks as before.
- The root project: the NeoForge 1.21.1 mod.
- `forge1201/`: the Forge 1.20.1 build, a Gradle build of its own that includes `sim/`. `port.py` there generates its
  source from the main build's by rewrite rules (`rules.py`, `transforms.py`), so the engines, fuels, parts and numbers are
  never written twice. A file ported by hand under `forge1201/overlay/` replaces the generated one of the same path;
  `forge1201/src/` is the port's own code, with the stand-ins for NeoForge and 1.21 types. A rule that stops matching the
  main build's text stops `port.py`.
- To run it, from `forge1201/`: `../gradlew --project-dir . test runGameTestServer` builds the spike alone; add
  `-Pgenerated` for the whole mod and the load test in `forge1201/porttest/`. `errors.py` summarises a compile log.
- The jar a player installs is checked in a real Forge 1.20.1 install, server and client: `jarServer jarClient
  -Pgenerated` from `forge1201/` (how to make the installs is in `forge1201/PORT-STATUS.md`). Add `-Pneoforge` for the
  NeoForge 1.20.1 row: the same jar on a NeoForge 47.1.106 install. Green 2026-12-10, as are the GameTests and the client
  audit there; the optional-mod rows are not run on it.

Guards that pin behaviour (`compat/behaviour.txt`, `compat/trajectories.txt`, the manifest, the world fixtures) stay
single and shared. A port may add entries for itself and never edits an existing one.

## Toolchain (checked 2026-11-24)

- Create 6.0.8 for 1.20.1 is built on Forge 47.1.33 with Flywheel 1.0.6-beta-266, Ponder 1.0.91 and Registrate
  MC1.20-1.3.3; all of them are on the Create maven (Registrate on `maven.tterrag.com`).
- ModDevGradle has a legacy plugin for Forge 1.20.1 (`net.neoforged.moddev.legacyforge`), so the same build style can be
  used. Its `modImplementation` configurations do not pull transitive dependencies.
- Optional mods with 1.20.1 builds: Create: The Factory Must Grow, Create: Diesel Generators, Pollution of the Realms;
  Curios, JEI and CC: Tweaked (the versions Create itself pins). KubeJS, Jade and EMI were not checked. No official
  1.20.1 build of Create Aeronautics or Sable was found.
