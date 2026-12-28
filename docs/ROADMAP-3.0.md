# Roadmap: 2.0.1 to 3.0.0

Written 2026-11-21, after v2.0.0 was tagged. It continues [ROADMAP.md](ROADMAP.md) (1.0.1 to 2.0.0), which stays as the record
of how 2.0 was built. This is a plan, not a promise: the order is firm, the contents of each release are the current best
guess, and nothing here has a date. **Draft for the author's review.** The only item the author has asked for by name is the
dual-mass flywheel; everything else is proposed, and each proposal says what needs the author's decision.

**Status, 2026-12-06:** every release from 2.0.0 to 2.8.1 is tagged (see "Shipped so far" below), and each shipped release's section carries a status line saying what went out and what did not. What was planned and never built, from every version, is collected in [2.9](#29-loose-ends-working-title-author-2026-12-06-proposed). The sections for shipped versions are the record of how they were planned; where one still says "proposed", "built, not seen in game" or "not released", the status line under its heading is the current word.

## Direction

- **2.x is additive, like 1.x was.** [COMPATIBILITY.md](COMPATIBILITY.md) applies again with the 2.0 baseline as the floor: no
  removed or renamed IDs, keys or saved data, and a factory built on 2.0 runs the same on every 2.x. New behaviour comes as a new
  block, item or option that existing builds do not use. Anything that moves existing numbers waits for 3.0.
- **3.0 is the second and last planned breaking release** (see the end). Everything that needs breaking is collected on a list
  as 2.x goes, not discovered at the end.
- **Numbering (the author, 2026-11-21).** A release of bug fixes and config options only, like 2.0.1, gets a patch number. Anything
  that adds a block, item, system or API name gets a minor bump.
- **The 2.0 platform gets used.** Where a feature can be data, an API piece or an addon-sized change, it is built that way first.
- **Debts first.** 2.0 was tagged with five listed exceptions and nine open hands-on boxes (the author resolved them as
  exceptions on 2026-11-21). 2.0.x pays down what can be paid by test, and the rest is looked at by eye before 2.1 piles on.
- The Declined list in [ROADMAP.md](ROADMAP.md) ("Not on this roadmap") stands: no new failure modes or wear in the default game (an opt-in wear mode is allowed, and is all of 2.3), no new fuels, no
  knock outside that mode (approved for it 2026-11-24), cooling blocks (the Radiator alone reopened for 2.4, author 2026-11-25), snorkels, turbines or two-strokes (two-strokes reopened for 3.0, author, 2026-12-25), no mixins into Create's trains. Nothing below breaks it, except where the author reopened an entry by name (dated where it is).

## Rules every release keeps

Rules 1 to 9 of [ROADMAP.md](ROADMAP.md) carry over unchanged, with "the 1.x promise" read as "the 2.x promise" (API, script
and data-map surfaces are frozen as of 2.0; the API has its own semver, and a new name bumps its minor). In short: every
feature ships whole with new tests, no new punishment, no new tuning dial unless it replaces one, it looks like Create, settings
go through `Tuning`, old worlds keep loading, and [STABILITY.md](STABILITY.md) is signed off before any tag. A red guard is a
question, not an obstacle ([CLAUDE.md](../CLAUDE.md)).

## At a glance

| Version | Working title | What it is | Size |
| --- | --- | --- | --- |
| 2.0.x | Shakedown II | Pay down 2.0's listed exceptions and unseen parts; no features | Small |
| 2.1 | Twin Mass | **Dual-mass flywheel**, the readouts that make a flywheel choice legible, and sharper niches for the existing fuels | Medium to large |
| 2.2 | Proving Ground | Verification debts: server-from-jar, the step-size finding; **the battery tiers**, then **charge priority, electric injector assist and ignition coils**, with electrolysis to be decided (author, 2026-11-23) | Medium |
| 2.3 | Wear and Tear | **The opt-in wear mode and nothing else** (author, 2026-11-24): pistons, rods, gaskets (stock and three tiers), rotary apex seals and batteries wear, precision parts wear slower, a rod can be thrown (a flag, a misfire, a broken head, with spectacle) and a gasket can blow, light wear is repaired by an automatable, durable Service Kit and the rest by replacing the part, worn parts keep their wear as items, and the Black Box and Display Link report each part and a total; off by default, nothing runs with it off, and gaskets and seals are not required with it off | Medium to large |
| 2.4 | Running Hot | **Temperature in degrees, overheating you can reach** (a soft power loss in both modes, an exception the author approved on 2026-11-25), heat that follows work, **the Radiator** (closed loop, sheds more with a fan or on a moving contraption), and **the wear overhaul, part 2** (heat drives wear and failures, rod wear from load, plug and turbo wear wired, gasket recipes) (author, 2026-11-25), **a full sound rework** (each engine's note built from its banks, exhausts, cylinder size, cam and fuel instead of one shared firing sound; client-side only, and bearable with many engines running in a build) (author, 2026-11-25), and **splitting the giant source files**, with no behaviour change (author, 2026-11-26) | Large |
| 2.5 | Open Garage (was 2.4 until 2026-11-25) | Reach: a new API minor (**fuel supply, a shared combustion model and animation for addon engines**, author, 2026-11-26), energy and probe mods, the next Create, a second example addon; **Create: Petrochem and Create: Pocket Sized support** (author, 2026-11-27; planned); **piston rings**, **polluted intake air**, **high- and low-compression piston variants**, **rotor variants (a precision rotor among them) with an exhaust niche**, (author, 2026-11-23), a **W layout for the Bank Builder** (author, 2026-11-24), **light, standard and heavy-duty crank types** (author, 2026-11-27; proposed), then **look, sound and performance** only where the 2.0.x pass found something (all of it was 2.3 until the author moved it, 2026-11-24; its sound went to 2.4's sound rework, 2026-11-25); **displacement noise in the engine note** (author, 2026-11-27; a first version is in); **a texture rework, with some new models, so the mod looks like part of Create** (author, 2026-11-25, from player complaints; moved from 2.4 on 2026-11-26); **Doppler on moving engines** and **a very subtle close-range rumble** (author, 2026-11-29; built, not heard or seen in game) | Medium to large |
| 2.6 | Stop and Go (working title) | A **compression brake** that lets an engine hold a network back, and **intake air from the biome** as an option, off by default (author, 2026-11-29); a **Create: Power Grid test row** (author, 2026-11-29); **engines in the dry hulls of Create: Atmospherics** (author, 2026-11-29) (biome air, Power Grid and the dry hulls moved to 2.5.1 and built, author, 2026-11-30); a **Variable Governor** that redstone moves between a low and a high idle (author, 2026-11-30); **a throttle that takes hold sooner** (author, 2026-11-30); an **Exhaust Brake** that stops and brakes rotaries (author, 2026-11-30); a **Create: Electro Energetics test row** and a **Create: Atmospherics test row** (author, 2026-11-30); a **Create: Low-Heated test row** (author, 2026-12-01; built, as is the reboiler support); the brakes, the governor and the throttle are built too; the baseline translations moved to 2.7 (author, 2026-12-01); **shipped as 2.6.0 (2026-12-01)** | Medium to large |
| 2.7 | Laughing Gas (working title; was Many Tongues until 2026-12-02) | **The baseline translations** (author, 2026-11-29; moved here from 2.6 on 2026-12-01, below) and **a translation harness** that translates all new and changed text by machine (author, 2026-11-29; placed here rather than in 3.0 by choice, as the author left it open); **nitrous oxide**: a liquid, a vaporiser and a gas in the intake manifolds (author, 2026-11-23; moved from 2.6 on 2026-12-01); **shipped as 2.7.0 (2026-12-03), and 2.7.1 the same day**; nitrous went out whole, but the translations went out unfinished (Russian 491 lines, the other languages none, exception E6); Russian, Chinese and Turkish were completed in 2.8.0 and five languages are still to do | Medium to large |
| 2.8 | Breathing Room (working title) | **a hi-flow intake and exhaust manifold pair**: drop-in blocks that breathe more at high flow, with the standard manifolds unchanged (author, 2026-12-02, made a pair 2026-12-03; built 2026-12-04); **a dyeable, deeper Maker's Plate**: dye for the face and rim, glow ink, torque on the plate, a stale-stamp note and a performance rating and class from D to X, scored from power and torque (author, 2026-12-02; built 2026-12-03), and plates that join into bigger plates (author, 2026-12-04; built); **shafts and cogwheels geared one to one are part of the engine** for flywheels and alternators, not starters (author, 2026-12-03; built); **differentials**: two engines summed onto one shaft, or one engine split across two loads, open, limited-slip or locked (author, 2026-12-03; splitting and summing blocks, with recipes, models and Ponder pages, built 2026-12-04); **shipped as 2.8.0 (2026-12-06), with 2.8.1 the same day** (a sound crash fix) | Medium |
| 2.9 | Loose Ends (working title) | **Tier 1, planned (author, 2026-12-06):** the Forge 1.20.1 port (its own release), the dry-engine capacity last case, a Fahrenheit toggle, subtitles for every sound, the rest of the addon API (API 1.5: fuel supply, combustion model, animation), a balanced crank throw block, and used oil into the Flare Stack. **Tier 2, designed, waiting for a yes:** split crank pins, a turbo-damage diesel runaway in wear mode (the benchtop designer moved to 3.0 on 2026-12-20). **Lowest priority:** a pinion-and-ring-gear starter; two-strokes (no design then; planned for 3.0 since 2026-12-25). **Won't do:** two-rod cranks. Also saved: faults heard by ear, the differentials' finish, five missing languages, stale Pocket Sized and Aeronautics rows; proposed | Medium |
| 2.10 | (no title yet) | **Aeronautics prop wash cools a radiator** (author, 2026-12-16); a **carburetor** that mixes the fuel itself and a **Plasma Injection System**, a better spark plug (author, 2026-12-17); **an `rpmScale` pass** over everything that depends on RPM (author, 2026-12-17) | Medium |
| 3.0 | Clean Slate | The second breaking cleanup: drop 1.x migrations, regenerate baselines, API 2.0; **the benchtop designer**, the headline (author, 2026-12-20 and 2026-12-25); **two-strokes**, a Ported Cylinder (author, 2026-12-25); **temperature mods**: seasons reach the engine and hot parts warm the player (author, 2026-12-25; planned) | Large |

**Shipped so far (tags):** 2.0.0 (2026-11-21), 2.0.1 and 2.0.2 (2026-11-22), 2.1.0 (2026-11-23), 2.2.0 (2026-11-24), 2.3.0 (2026-11-25), 2.4.0 (2026-11-27), 2.5.0 (2026-11-29), 2.5.1 (2026-11-30), 2.6.0 (2026-12-01), 2.7.0 and 2.7.1 (2026-12-03), and 2.8.0 and 2.8.1 (2026-12-06). 2.9 is proposed and
not started, and 3.0 is not started; 2.3.1 was dropped by the author on 2026-11-25 and its fixes go out in 2.4. Each shipped release has its sign-off record in [releases](releases), which lists what the machine gate did not see in a running
game and what the author's Part 3 pass covered; the "built, not seen in game" notes below are the state at the time of building, kept for the record.

**Where 2.5 stands** is summed up at the top of its section ("2.5 Open Garage"); its row above is the plan.

2.2 to 2.5 are independent of 2.1 and of each other; they can swap places or be cut, and 2.1 does not wait on either.

## 2.0.x Shakedown II

The point is to find out what is wrong with 2.0 before building on it. Nothing here adds a feature; a fix that moves a guarded
number is listed as an exception with the author's name on it, as always.

**Status: shipped as v2.0.1 and v2.0.2 (2026-11-22).** What those two records leave ticked by the author or named as an exception is settled there; anything they list as still
owed stays owed (the unseen-by-eye items among them).

- **Look at what only tests have seen** (the 3.1 to 3.9 boxes of the v2.0.0 record): the advancement tab layout and that no
  toast plays for carried-over progress, thin air above y 128, the pollution amounts, headphones by ear (`Muffle.GAIN` 0.5 and
  `GAIN_HF` 0.05 are untuned), joined batteries and the lamp strip, the flywheel shaft at every angle, kerosene and methanol, the
  Auto shift profiles, the Replay dial, the turbo blow-off jet. Each either gets ticked by the author or becomes a named fix.
- **Dye tint in all four render paths** (plain, Flywheel, Sodium, contraption), still "to check by eye" since 2.0's state cleanup.
- **Pin the advancement paths** (Exception 2.2): extend `CompatManifestTest` to scan the generated `<track>/<row>` files, so a
  later rename is caught.
- **A real 1.x client config in a real client** (Exception 2.3), once, by hand.
- **The Soot Trap on a running rich engine**: the one pollution GameTest that was never written.
- **Aeronautics client row** (red in the compatibility matrix) and the Create floor: re-try the newest Create against the newest
  Aeronautics and Sable, and move the supported range only if both run (rule 7).
- **Mutation ratchet**: the gate swings by about 3 from run to run; re-measure on a quiet machine and write any improvement in.
- Carry any bug the above finds as a fix release (2.0.2, ...) rather than holding it for 2.1.

**Gate:** the 2.0.1 release record carries these as boxes, and the author ticks the hands-on ones.

## 2.1 Twin Mass

### Dual-mass flywheel (requested by the author)

**Status: shipped in v2.1.0 (tagged 2026-11-23).** Block `create_engines:dual_mass_flywheel`, `DualMass` (the isolation curve, pure),
`EngineSimulation.setIsolatedMass`, scanner and layout (`isolatedInertia`), three config settings (primary 0.45, secondary 1.4,
resonance 48 RPM), model by `tools/generate_models.py`, recipe, Ponder text on the flywheel page, a goggles line, Sable weight.
Tests: `DualMassTest`, a property in `SimPropertyTest`, `DualMassFlywheelModelTest`, the config-extremes case in
`ConfigMatrixTest`, three GameTests. The v2.0.0 fixtures (`engine_v2_0_0_*.snbt`) and their `LegacyWorldGameTests` cases exist.
**Spring-pack dial (2026-11-23, the author; built):** one value box on the flywheel, nine settings, the middle one exactly the numbers above;
`SpringPack` (pure), `CastFlywheelBlockEntity.springPack`, `EngineLayout.isolatedResonanceFactor`, blueprint dial `spring_pack`. Tests:
`SpringPackTest`, `theSpringPackDialMovesTheSecondaryMassAndTheResonance`.
**Not done:** a `pitest` run for the new `engine/sim` code (including `SpringPack`), an in-game look at the model and the dial's value box, and the casing styles. The numbers are a first pass and are the author's to tune.

**What it is.** A second flywheel block that sits on the crank line like the Cast Flywheel but is built as two masses joined by a
spring pack: a *primary* mass bolted to the crank and a *secondary* mass on the output side. In a real car it exists so the
engine can have a light, responsive crank and still deliver a steady torque to the drivetrain. That is the whole design brief:
**a flywheel that smooths what the network sees without slowing the engine down as much as a heavy one does.**

**How it maps onto the simulation.** Today a flywheel is one number, `layout.flywheelInertia()`, added to the crank's inertia
(`EngineController` line 314, `EngineSimulation.inertia`). That one mass does two jobs at once: it slows how fast the engine
revs, and it takes the pulses out of the speed (`predictedRipple = swing / (I * omega^2)`, which `Roughness` turns into a lost
share of the stress rating). A dual-mass part separates the two jobs:

- The **primary** mass joins the crank's inertia like any flywheel. It is what sets rev response, spool and starter load.
- The **secondary** mass does not join the crank. It joins only the ripple the network sees, by a factor that depends on
  speed: near zero in a low band around the spring pack's resonance (so at slow speeds it is just its primary mass, a plain
  flywheel), and rising to full above it (so at cruise it smooths like the whole mass). The shape follows how a real isolator
  behaves: no help below the resonance, and growing help above about 1.4 times it.

**Why it is not strictly better than the Cast Flywheel** (rule 4: no dial, no new failure; the balance comes from the part):

- It never does *worse* than a plain flywheel of its primary mass. The weak band is a loss of the benefit, not a penalty, so
  there is no new way to fail.
- At low speed, where a slow diesel lives and where a hand-cranked or stalling engine sits, it is the weaker part. A big cast
  flywheel stays the right part for a slow, heavy, low-revving engine.
- It is the end-game niche (author, 2026-11-23): a mechanical crafter recipe of two Cast Flywheels, a precision mechanism and six brass sheets, the dearest
  crank-line part, so it is the last thing a big fast build adds, not a first upgrade over the Cast Flywheel (recipe to be priced with `RefiningBalanceTest`-style
  numbers), and a primary mass equal to a small flywheel is all the crank has to carry.
- The niche is a fast, few-cylinder or boosted engine that wants quick throttle and turbo response *and* a smooth network. That
  is the build the Cast Flywheel punishes today, and it is a different progression step, not power creep.

**Compatibility.** A new block with a new ID, joined to the 2.x promise on the day it ships. Nothing existing changes: the Cast
Flywheel keeps its inertia and its ripple behaviour, `compat/behaviour.txt` and `compat/trajectories.txt` are not touched (new
entries are appended for engines that use the new part), the manifest gets appended lines, and a 2.0 world loads and runs the
same. A new fixture, `engine_2_1.snbt`, is recorded from the v2.0.0 source.

**What it touches (to check before building):**

- `EngineScanner` and `EngineLayout`: the layout keeps one number today; it needs the primary and secondary inertia and the
  band, so a blueprint, the Bank Builder and a coupled-crank engine (crank lines geared 1:1 are one engine) all carry both.
- `EngineSimulation`: `inertia` (primary) is unchanged in meaning. `predictedRipple` gains the secondary share with the
  speed-dependent factor. **The sim stays free of game imports** (`ArchitectureRulesTest`); the factor is a pure function of
  RPM, like `PortFlow`, so it gets unit tests and a dyno sweep of its own.
- `Roughness`, the stall and idle logic, the governor and the transmission's Auto shift: all read the crank's inertia or the
  ripple, and each needs a test that a dual-mass flywheel does not change them except through those two numbers.
- `EngineMilestones` (the "flywheel" advancement checks `flywheelInertia() > 0`): the new part must count, and no new
  advancement is added for it.
- Goggles, Display Link, Black Box and the engine note: the ripple and the isolation read out; the note's roughness follows the
  ripple the network sees only if it already does today (check, do not change).
- Aeronautics and Sable: it is an ordinary crank-line part and needs no special case, but is added to the structure GameTests.
- Rotary and steam engines: say in the Ponder page and goggles whether each takes it (it should work on any crank line that has
  a flywheel slot today; check `RotorHousing` and the steam engines' own inertia before promising).

**Built like the rest of 2.x:**

- Model and texture generated from Create's own (rule 5): two chunky discs, a ring of springs between them in brass and iron;
  `tools/generate_models.py`, shown in the Ponder page, the inventory icon and the in-world smoke shots. Casing styles follow
  whatever the Cast Flywheel does today (not checked). It uses the same collision as the Cast Flywheel unless the model needs more.
- Config through `Tuning` / `CEConfig` (two inertias and the resonance, defaults that are the shipped numbers), and
  `ConfigMatrixTest` runs them at their extremes.
- Lang, a Ponder page ("Flywheels: one mass or two"), goggle lines (primary and secondary mass, where it is isolating, the ripple
  it removes), Jade and the other integrations through the existing readout, and a Display Link field if the author wants one.
- **Tests (new, unasked as always):** unit tests for the isolation curve (never below the plain flywheel of the primary mass,
  zero secondary equals a Cast Flywheel, rises with speed, finite everywhere including NaN and zero RPM inputs), a property test
  added to `SimPropertyTest`, a dyno sweep that shows where it pays and where the Cast Flywheel wins, GameTests (a running engine
  with the new part is smoother than the same engine with a Cast Flywheel of the same primary mass, revs faster than with one of
  the same total mass, saves and reloads, blueprint round trip, break and replace, chunk unload), a `LegacyWorldGameTests` case
  for the new fixture, and `pitest` re-run because `engine/sim` changes (the ratchet only moves by hand, down).

**Decided by the author, 2026-11-21:**

1. **One block**, with the primary and secondary masses built in. No connected two-block structure.
2. **The numbers come from a dyno sweep** against the Cast Flywheel, shown to the author as a table before they are written in.
3. **The recipe is end-game**: a mechanical crafter recipe (two Cast Flywheels, a precision mechanism, six brass sheets).
4. **Nothing about shifting changes.** It is only a flywheel.

### Around it (small, same release)

- **Timing Tool for rotors: already built (found 2026-11-23, nothing to do).** `TimingToolItem.timeRotors` and `RotorPlanner` have phased
  rotor eccentrics since the rotary engines shipped, and `RotaryEngineTest` pins the angles; the text below was written from a wrong reading.
- **Rotary weight check: done 2026-11-23, already right, no change.** A housing weighs 1.5 (medium) against a cylinder's 2.0 (heavy), and
  fires 0.65 of a cylinder's swept volume a shaft turn against 0.5, so about 1.7 times the firing per unit of mass. No weight moved;
  `SableWeightsTest.aRotorHousingMakesMoreFiringPerKilogramThanACylinder` pins the ratio. No goggles line was added.
- **(Original text, Timing Tool for rotors; stale.)** (author, 2026-11-23). The Timing Tool skips rotor housings, so a multi-rotor engine's eccentrics are
  set by hand (180 degrees for two, 120 for three). Let it phase them the way it phases throws: a new action, so a build that never
  uses it is untouched, and the dials stay editable (no lock, as with tune mode). A test that a twin and a triple-rotor build phased
  by the tool match the by-hand angles `RotaryEngineTest` pins, and that nothing changes without the tool. It also makes bigger
  rotary layouts easy to build, but no new layout is proposed here.
- **Rotary weight check** (author, 2026-11-23; check first). The roadmap says a rotary earns its place in a plane. Compare the
  Rotor Housing's Aeronautics weight with a piston engine of the same power (the 2.0 weights are data). If it is already right, only
  a goggles or tooltip line is needed. If it is not, a change moves existing contraptions' weight, so it comes as a new key with
  today's default, or it is a 3.0 item.
- **Flywheel readout for every flywheel.** The Cast Flywheel's goggles show only its mass today. It gains the ripple it removes
  and what an engine's roughness loss is, so choosing between the two parts is a reading, not a guess. Information only; no
  number moves.
- **Flywheel readout, built 2026-11-23.** An engine with any flywheel on its line (Cast or Dual-Mass) and a running crank gets a
  goggles line from `EngineController.flywheelLine`: the ripple it has, the ripple it would have without the flywheel mass
  (ripple scales as one over the inertia), and the share of the rating that keeps (`Roughness.loss` of the two). Information
  only. Test: `aFlywheelOnARunningEngineReportsWhatItIsWorth`.
- **Roughness on the Display Link, built 2026-11-23.** `engine_smoothness` (`EngineReadout.smoothness`, one minus the goggles'
  rough-running loss), a percent or bar source on every crankshaft block like load and oil. New manifest line
  `reg:displaySource:engine_smoothness`. Test: `displayLinksCanReadAnEngineAndItsPan`.
- **Metering for all heads, built 2026-11-23 (the author's answer: "a toggleable config option that, when on, sets metering for all
  cylinders on an engine when you change the metering via dial for one cylinder").** Not the Timing Tool mode proposed below: server
  setting `features.meterAllHeads` (off by default). With it on, a player's change to one head's or rotor housing's metering dial writes the same
  figure to every other head of that engine (`MeteringFollow`, `EngineController.setAllMetering`); heads held by a MAF sensor or a closed rack are
  skipped, the Timing Tool's tune mode still sets each head separately (it runs with the follow switched off), and no dial is ever locked.
  A flat figure, not a scaled one. Tests: `MeteringFollowGameTests` (on sets the rest and a later change follows, off leaves each head, a
  head of another engine is untouched), the `ConfigMatrixTest` switch. Not done: a held-head GameTest (a head under a MAF sensor), and a look in game.
  Original proposal follows.
- **Metering for all heads at once (proposed 2026-11-22, the author).** An opt-in way to set one metering figure across every
  head of an engine, for builders who do not want to dial each head. **Per-head dials stay the source of truth**: heads differ
  in the air they draw (port networks, throttles at different openings, a turbo on one bank only, precision injectors, ethanol's
  1.5 times injector flow, rotor housings), so a single figure runs some heads rich and others lean, and Tune fuel is right only
  at the speed it was run. Rules for building it: it is a one-time *apply* that writes each head's own dial and leaves every
  dial editable afterwards, never a lock; it skips heads held by a MAF sensor or a closed rack, as `tuneFuel` does; nothing saved
  changes, and an existing engine is never rewritten unless the player applies it (rule 3). **Not decided:** where it lives (a
  Timing Tool mode, a `Tuning` option, or a goggles action) and whether it applies a flat figure or scales each head's current
  value by a share. Tests: applying then reloading keeps per-head values, skipped heads stay untouched, a 2.0 world is unchanged
  until the action is used, and a mixed-fuel or boosted-bank engine ends up with different figures per head where it should.

- **Spring pack animation (2026-11-23, the author; built, unseen in game).** The dual-mass flywheel's secondary disc is drawn a
  little behind the primary through the resonance and falls back into step as RPM rises, so the isolation can be seen. **Render
  only**: no rating changes, no sound, no shudder or other penalty (rule 4), and the sim and the server are untouched.
  Built as `SpringPackLag` (a pure function), `DualMassPose` (finds the crankshaft the flywheel sits on along its shaft and reads
  its synced figures), a visual and a fallback renderer that draw two partial models, `dual_mass_flywheel/primary` and
  `/secondary`, which `tools/generate_models.py` cuts from the one wheel (the secondary is its wheel, stripe, spokes and lugs).
  **What moves it, so it shows from the first turn to the redline:** the load (wind-up of 3 to 8 degrees; a turning engine is
  always at least `PRELOAD` of it), the firing pulses (a swing of up to 8 degrees either side at the firing rate, larger with
  the ripple, 35% of it below the resonance and all of it once the secondary is isolated) and 3 degrees extra passing through the
  resonance: up to 19 degrees behind and 8 ahead. Two earlier versions were invisible: the first moved it 2.5 degrees only
  below three times the resonance; the second took its size from the load and the ripple, which a probe of a running diesel
  showed to be tiny by design (load 0, ripple 0.03: about 1 degree of swing), so it now has floors. The lugs stop short of the
  spring ring (18.3 out against 18.5) so the secondary can swing without a lug passing through a spring.
  Tests: `SpringPackLagTest`, `DualMassSplitModelTest`. The client audit (every model and Flywheel partial loads, 99 Ponder pages)
  passes with it. **Found on the way:** the Dual-Mass Flywheel's model used 90 degree element rotations, which the game refuses
  (it allows 45), so the whole block's model failed to load; the generator now builds the quarter-turned pieces as boxes with x and
  z swapped (`quarter()` in `dual_mass_flywheel()`). Not done: an in-game look at the wheel and the lag.
- **A flywheel defined by data (2026-11-23, the author; moved up from 2.3; built, API 1.2).** An addon makes a block with
  `PartBlocks.flywheel`, registers it with `PartBlocks.register` as for a cylinder, and gives it masses in a new `flywheel` block
  data map (`primary_inertia`, and an optional `secondary_inertia`, each 0 to 100 like the server's flywheel settings; `FlywheelSpec`
  holds the range, `CEDataMaps.FlywheelProperties` the codec). Its model is the block's own, drawn upright and turned with the
  shaft by a new block entity type, `data_flywheel`, which has none of this mod's blocks and takes the addon's. The scanner reads
  the entry the way it reads the two shipped flywheels; a flywheel block with no entry adds nothing. **No block of this mod is
  one**, so nothing built before 2.1 can change (`OwnPartGameTests` checks every block). **A change from the plan above: no
  resonance of its own.** The spring pack's resonance stays the one server setting, `dualMassResonance`; a per-part value needs
  the layout to carry a weighted resonance through every blueprint, coupled crank and test, for a case nobody has asked for.
  The Cast and Dual-Mass flywheels are not data entries. New names: `PartBlocks.flywheel` (`compat/api-surface.txt`), `data
  flywheel primary_inertia` and `secondary_inertia` (`compat/script-surface.txt`), `reg:blockEntity:data_flywheel`
  (`compat/manifest.txt`), `ApiVersion.MINOR` 1 to 2. Docs: ADDONS.md, DATA.md, API.md. Tests: `FlywheelSpecTest`, the surface
  tests, `OwnPartGameTests`, and the example addon's Racing Flywheel with its GameTest, which passes (all 3 of the example's tests) against
  the built jar: an engine with the Racing Flywheel revs up more slowly than a plain one and runs. Not done: the Racing
  Flywheel's model, and the data flywheel turning in the world, have not been seen in game.

### Fuel character (built 2026-11-23, shipped in v2.1.0)

**Status: items 1 to 4 built at the author's say-so and shipped in v2.1.0, with the "Choosing a Fuel" Ponder page.** The author answered in chat: all
four items, and "Change it now (exception)" for biodiesel and for plant oil instead of the opt-in routes proposed below, and "Spills only, on
by default" for fire. So **existing numbers did move**, recorded as Exception 2.9 in [the v2.1.0 record](releases/v2.1.0.md):

- Biodiesel is its own fuel (`FuelSpec.BIODIESEL`: 33 energy, soot 0.5, sulfur 0), where it burned as diesel before.
- Plant oil's cold sensitivity 1.5 to 0.9, soot and sulfur 1 to 1.3. **A fuel-level tolerance for a poor mixture was not built**: the
  simulation has no per-fuel mixture tolerance, and adding one is a larger change than the item named.
- Spills burn by fuel: new `FuelSpec.flammability` (data key `flammability`, default 1), `SpillFire` (pure), `FuelLiquidBlock`, setting
  `fuelFireByVolatility` (on). Gasoline and methanol 2.0, ethanol 1.5, diesel class 0.5. Never touches a tank or a running engine.
- Cold item: the cold readout already existed in the fuel tooltip; it now also says dirty or cleaner exhaust and how a spill burns.
**Ponder page built:** "Choosing a Fuel" (`FuelScenes.choosingAFuel`, on the plant oil, diesel, gasoline, kerosene, ethanol and methanol buckets; text over a
running engine on the rain cap schematic, so no new schematic); the client audit plays it (1179 checks, 0 warn, 0 fail). Not seen by eye.
**Not done:** a Display or goggles fuel comparison beyond the tooltip, a dyno table of the numbers
(they are a first choice for the author to tune), and a look in game. The text below is the original proposal.

### Fuel character (the original proposal)

**Proposed 2026-11-22, in 2.1 because it is the release with player-facing features; the items are the author's pick from a longer list, the details are not yet decided.** This is not new
fuels: the Declined list stands, and so does the author's 2026-11-21 answer (no more fuels beyond methanol, no gases, nitrous,
heavy fuel oil, turbine or two-stroke), **except that the author reversed "no gases, nitrous" on 2026-11-23**: nitrous oxide is
now proposed in 2.7 (see "Nitrous oxide" there). It gives the seven fuels that exist (plant oil, diesel, gasoline, ethanol, biodiesel,
kerosene, methanol) a clearer reason to be picked, the way 1.x gave ethanol its boost niche. The ethanol distillery, which was
also on the list, is not included here.

Two constraints decide how each item can be built, and each item says which one bites:

- **No existing number moves in 2.x.** A factory on 2.0 runs the same, so a fuel's current behaviour cannot be retuned. A new
  behaviour comes as a new optional key in the fuel data map whose default is today's value, or as something that only a new
  block or option uses. Anything that can only work by changing an existing fuel's numbers is a 3.0 candidate (see the end).
- **No new punishment** (rule 4 and the Declined list: no new failure modes or wear). A niche must be a reason to pick a fuel, not
  a new way to lose. Where an item below could read as a penalty, it is flagged and needs the author's decision.

1. **Volatility in the world (fire behaviour).** Spilled or leaking fuel behaves by how volatile it is: gasoline and methanol
   ignite readily and spread, diesel, biodiesel and kerosene are hard to light and safe to store. A first step shipped in 2.0.1
   (`content/fuel/`, `FuelFireGameTests`, switch `compat.fuelFire`, on by the author's choice): all fuels burn alike when lit, so
   the per-fuel difference below is still to do.
   **Needs the author's decision:** a fire that spreads is a new way to lose a build. It only passes rule 4 if it is limited to
   fuel that has already escaped (a spill the player made) and never touches a running, intact engine, and if the config can turn
   it off. Without that it does not ship.
2. **Cold behaviour as an axis.** Uses the `cold_sensitivity` key the fuel data map already has. Kerosene and the alcohols read
   differently in cold biomes: kerosene stays easy to start at altitude and in snow, the alcohols start harder cold and pair with
   the flywheel and tune mode. **Constraint:** the existing fuels' cold values are baselines, so only the new reading (goggles and
   tooltip) and new data keys with today's defaults ship in 2.x; an actual retune of an existing fuel is a 3.0 item.
   **Needs the author's decision:** biodiesel gelling in the cold is a punishment; it is not proposed unless the author asks.
3. **Plant oil as the runs-on-anything fuel.** Plant oil keeps its role as the fuel that needs no processing and can be fed
   straight from a farm, and gains a reason to stay in use after diesel: it is tolerant (a poor mixture or a cold engine does not
   cost it what it costs the others) in exchange for being dirty and low in energy. **Constraint:** plant oil's present numbers
   are guarded, so the tolerance is expressed as new keys defaulting to today's values and enabled by a data-map entry or an
   option, or it waits for 3.0. Not decided: which of those two.
4. **Biodiesel as the clean diesel.** Lower soot and a lower pollution share than diesel, set against its glycerin chain and its
   lower energy. **Constraint:** the same as plant oil; `sootFactor` and the pollution multiplier already exist as data keys, so
   this is likely a data and tooltip change if the current values are not already where the author wants them. Not checked.

**Before building:** read `FuelSpec` and the fuel data map and record, for each of the seven fuels, which of cold, volatility,
soot, pollution and charge cooling are already set to something other than the default. Some of this niche may already exist and
be unlabelled, in which case the work is the goggles and tooltip lines and a Ponder page ("Choosing a fuel"), not new numbers.

**Built like the rest of 2.x:** a fuel comparison in goggles and the fuel tooltip, lang, the Ponder page, config through `Tuning`
for anything with a default, and no new tuning dial unless it replaces one (rule 3). A fuel's numbers are measured by dyno the way
methanol was (`BoostParityTest`-style) and shown to the author as a table before they are written in; `compat/behaviour.txt` and
`compat/trajectories.txt` are not touched, and new entries are appended only for new behaviour.

**Tests (new, unasked as always):** a unit test per new key proving the default reproduces today's numbers exactly for every
existing fuel, data-map parsing and rejection of bad values, a property test that no fuel with the new keys produces a
non-finite or negative result, a `ConfigMatrixTest` row at the extremes, GameTests for each world behaviour (a spill of each fuel
behaves as stated, an intact running engine is unaffected, save and reload, chunk unload), and a `LegacyWorldGameTests` case
showing a 2.0 world with each fuel runs the same. `pitest` is re-run if `engine/sim` changes.

## 2.2 Proving Ground

Mostly verification work that the 2.0 record left open, which changes no behaviour. Each item lands on its own and goes into whichever
release has room.

**Added 2026-11-23 (the author): the battery tiers (Dry Cell and Large Battery).** They were built and then moved out of 2.1. These are new blocks, so they
do not change any existing build; release exception 2.7 (the battery seam) has to be explained before they return, and the tiers need a Ponder page that
explains them (the current scene only names the blocks). 2.1 is the flywheel and roughness release and carries no battery block.

**Dropped 2026-11-23 (the author): the Electric Motor.** It was built (a standalone shaft source drawing from the bank) and then removed before any release: a player with an
electricity mod already has a better motor, and ours drew only on this mod's own batteries. Nothing saved depends on it. The batteries' consumers are the spark plugs
and the starters; the starter's goggles now say when it is spending battery charge (`StarterBlockEntity.isDrawingCharge`), and its Ponder page says the same.
**Starters turn from the batteries (2026-11-24, the author):** on a spark engine with charge in its batteries, a starter with nothing on its input turns the engine over at 48 RPM (`StarterBlockEntity.ELECTRIC_RPM`) when it has a redstone signal, spending charge; a flat bank or a compression engine still needs rotation. A starter that has rotation behaves as before. The Starter, Heavy Starter and battery Ponder pages explain it; GameTests in `BatteryDepthGameTests`.

**Status: the battery tiers shipped in v2.2.0 (tagged 2026-11-24).**
- **Battery tiers back:** `BatteryTier` gains `DRY_CELL(100, 0)` and `LARGE(800, 0.75)`; blocks `dry_cell` and `large_battery` (`BatteryBlock` with a tier, the same join and
  lamp-strip blockstate, 53 models each from `tools/generate_models.py`, recipes: dry cell is zinc ingot, copper sheet and redstone; large is three batteries and a brass casing), weights
  (dry cell medium, large battery heavy), a goggles line (`This one holds N sparks`) on every battery, and a Ponder page "Batteries: Three Sizes" (`BatteryScenes.batterySizes`) that
  explains the tiers (the part that was owed). Tests: `BatteryTierTest` (three new), `BatteryTierBlocksGameTests` (capacity, mixed bank, saved charge, lamps, engine reaches a mixed bank, cold).
- **Guards:** `compat/manifest.txt` appended (the tiers, a starter's `DrawingCharge` key, and 2.1 saved keys that were not yet in it), `compat/behaviour.txt` 67 BIODIESEL lines appended (a 2.1 fuel that had no baseline), no line changed.

- **A server booted from the jar** (verification item 5): **built 2026-11-25** as `./gradlew jarServer`, run against a server
  install made by hand ([SMOKE.md](SMOKE.md)).
- **The step-size finding.** Above about 1500 RPM the per-cycle net torque and fuel rate move with the step (`StepIndependenceTest`).
  Create's limit is 256 RPM so nothing shipped is near it, but a raised limit is the recommendation in the high-RPM notes. Fixing
  the cycle bookkeeping moves guarded numbers only above that speed; if it moves any baseline it is a 3.0 item, otherwise it ships
  here with the diff shown.
- **The config matrix through the client audit's fleet** (item 9) and the **PIT survivors that are not equivalent mutants**
  (killing tests, ratchet down by hand).
- **The ten-break mutation script** (`scripts/smoke-mutations.ps1`) re-run after the leak-trend change that was never checked.

### Battery depth and electric consumers (author, 2026-11-23; charge priority built, the rest proposed)

Chosen by the author from a list of ideas for deeper batteries and more uses for charge besides turning it back into rotation (the
Electric Motor stays dropped, see above). Every item is a new block, item or an option an existing build does not use (rule 1), and
none adds a failure mode (rule 4). Each gets tests, lang entries, a goggle line and a Ponder page. Decisions so far, not yet a design:

- **Charge priority.** A bank can reserve charge for the starter and ignition so a heavy consumer cannot flatten it. The first idea is
  a per-battery priority the player sets by wrench (or a Battery Monitor setting), with the lowest priority drawn from first and the
  reserve left for the starter. It must read the same as today for a bank nobody has set: a bank with no priority drains as it does now.
  The rule goes in `engine/sim/BatteryChemistry` or `BatteryBank` (pure, unit tested), not in a block entity.
  **Built 2026-11-23, shipped in v2.2.0.** Two levels, not a number: a battery is a reserve or it is not. The wrench (no sneak) toggles it
  (`BatteryBlock.onWrenched`; sneaking still picks the battery up) and an action-bar line says which. A reserve is kept for **essential** draws (a spark plug,
  a starter) and is closed to **optional** ones (today only another mod's Forge Energy wire; the electric injector will be one). An essential draw takes from
  the open batteries first and the reserve for what is left; an alternator's charge fills a reserve first. With no reserve set, every draw and fill is the
  even share it always was (`BatteryBank` keeps an allocation-free path for that, since a spark is drawn many times a tick). The rule is
  `engine/sim/ChargePriority` (pure); the saved key is `Reserve`, written only when set, so an untouched battery saves what it always did; goggles say
  how many of the bank are reserves. Tests: `ChargePriorityTest`, `BatteryPriorityGameTests`. **Ponder written 2026-11-24** (a wrench step on "Batteries: Three Sizes"). **Open:** there is
  no visible mark on the block (a lamp or band colour would need new models), and a bank set entirely to reserve gives the starter and plugs what it always did
  but gives another mod's wire nothing.
- **Electric injector assist.** Spending charge improves fuel metering: with power the injector holds its flow more precisely, without
  power it falls back to exactly today's flow, so an engine with no battery near it is unchanged. It is a bonus, never a requirement. Still
  to settle: whether it is a new injector block, an upgrade item for the existing precision injector, or a part that sits beside it;
  what it improves (flow accuracy, a wider lean window, cleaner burn); and the per-tick draw.
- **Ignition upgrades (high-energy coils).** A coil on a spark plug that spends more charge per fire for a stronger spark: a wider
  window for lean and boosted spark fuels, fewer misfires. It is a spark-quality stat and a charge sink, new items only. It has to
  be reconciled with the spark-fuel plug rule (2026-11-23) and must not let a plain plug do less than it does now.
  **Built 2026-11-24, shipped in v2.2.0.** One item, the Ignition Coil, which sits on a head's spark plug (it will not go on
  a head with no plug, and says so) and comes off before the plug. Each spark that has fuel to light draws `IgnitionCoil.COST` (half a
  spark) more from the bank, as an optional use like the injector assist: a reserve battery is closed to it, so a coil can never leave a
  plain spark without its charge. A coiled spark lights a leaner mixture (the lean limit times `LEAN`, 0.7), burns a little faster (`BURN`, 0.9) and loses less of the rich limit
  to a fouled plug (`FOULING`, 0.4), which is the fewer-misfires part; it does not touch pre-ignition, which is the charge's temperature and
  not the spark's. An uncoiled or unpowered spark takes exactly the old code path (the limits are returned unchanged, bit for bit), the
  dyno rates a coil only when the bank can spare the charge, and the scanner counts a coil only with a plug. The rule is `engine/sim/IgnitionCoil`
  (pure); the new block state `coil` defaults false, so no saved head changes. Tests: `IgnitionCoilTest`, `IgnitionCoilGameTests`.
  **Ponder written 2026-11-24** ("Spending Charge: Injector Assist and Ignition Coil", also covers the assist). **Open:** the models are generated but unseen (a coil on the standard and the precision plug, in
  all three head combinations), and rotor housings have no coil (a rotor has no head block to put one on).
  **2026-11-25 (author):** rotor housings take the coil too, for 2.4. It sits on the housing's own plug (new housing state `coil`,
  default false), all three chambers use it, and each spark spends the same half spark more. The two new housing models are unseen.
- **Battery wear** belongs to the opt-in wear mode in 2.3 (2.3, see below), not here: deep discharge and repeated cold cycles reduce a
  battery's capacity, only with the mode on.

**Electrolysis (author: "could be really cool"; a thought, not a plan).** Splitting water with charge is the biggest of the ideas and
the one that can break rules, so it needs a decision before any design. The tension: the Declined list says no more fuels, and
hydrogen would be one; a battery loop that makes more energy than it spends must be impossible. Ways it could fit, each answering
that:
1. **Power-to-fuel.** An Electrolyser turns water and charge into an input for the existing methanol chain (hydrogen to the column),
   so charge becomes methanol, an existing fuel, and no new fuel exists. Lossy by design, so engine to alternator to electrolyser to
   engine never gains energy. This is the cleanest fit and gives the batteries a real end-game sink. It touches the methanol
   water-feed exception that is still pending.
2. **An additive and not a fuel.** Hydrogen or oxygen fed into the intake as a supplement that widens a spark fuel's lean window or
   cools a boosted charge, in the niche of the ethanol charge-cooling work. No new fuel, but a new fluid and a new intake input.
3. **A pure sink and a showpiece.** The block only turns charge into visible gas and bubbles in a basin, a use for a surplus bank with
   no gameplay output. Cheap and safe, but it gives nothing back.
Open questions for the author: which of the three (or none); whether a fluid is made at all (it would be the first the mod invents
that is not a fuel); the efficiency that keeps any loop a net loss (to be fixed by test, with a `BatteryEnergy`-style balance check);
the draw it asks of the Large Battery; and whether it waits for the energy-mod bridge (Forge Energy) in 2.5, since an electrolyser
fed from another mod's power is the same temptation that got the motor dropped.

## 2.3 Wear and Tear

**The whole of 2.3 (the author, 2026-11-24): the opt-in wear mode, and nothing else.** Everything else this release held (API 1.2,
energy and probe mods, the next Create, the second example addon, piston and rotor variants, nitrous oxide, polluted intake air, the W
layout, look and sound) moved to 2.4 below (now 2.5, 2026-11-25). **Gaskets stay**, because they are a part that wears; **piston rings go to 2.4** (now 2.5) with the
other upgrades, since they never wear and need no mode. Wear is one system with a lot of surface (parts, items, readouts, failures,
saved data), and it has to be tested to the standard of the release record before anything is stacked on it.

**Status (2026-11-24): the core is built and tested, unreleased.** See "Build status" at the end of this section for what exists and what is open.

### The design (author, 2026-11-23; opt-in)

Requested by SilverThorn on Discord ("optional damage and wear and tear", "engine upgrades"); the author reopened the Declined
entry on 2026-11-23 and placed it here. **Opt-in only: a config switch, off by default**, so no existing build, world or number
changes (rule 1). With it off, nothing below runs. Decisions of 2026-11-23 and, where marked, **2026-11-24 (the author, which win
over anything in "Build status" that says otherwise)**:

- **What wears:** pistons, connecting rods and the new gaskets, and on a rotary the **apex seals** (author, 2026-11-23; **in 2.3,
  2026-11-24**): the part rotaries are known for losing, standing in for the piston rings and rod a rotor housing does not have. They
  follow the same rules (opt-in, replaced or lightly repaired by item, soak-tested failure path), and a sealed-out chamber stops like a
  failed cylinder does. **Like gaskets, apex seals are not required with the mode off:** a rotor housing without them runs as it always
  did, and they are only a part, with a stock set standing in, when the mode is on. The rotary's wear curve is measured separately by
  dyno, not copied from the piston's. Wear grows with RPM and faster with heat, no oil and over-revving;
  gaskets also wear with boost (cylinder pressure). Worse wear means worse performance and a failure chance that starts near zero
  and rises with RPM.
- **Precision parts wear slower** (author, 2026-11-24): every precision part (the Forged Piston and the precision parts in the other
  slots) lasts longer than its standard version, by a stated factor tested and pinned like the rest. It is part of what precision is for.
- **Batteries wear too** (author, 2026-11-23; **confirmed and in 2.3, 2026-11-24**): deep discharge and repeated cold cycles slowly
  reduce a battery's capacity, and **each battery wears differently, according to its niche** (the tiers differ in what they are for,
  so what hurts each one differs too; the per-battery rules are still to be written, see "Open"). Same rules as the rest: opt-in,
  nothing runs with the mode off, saved charge is untouched until wear exists, a repair or replacement restores it, and the wear curve
  is tested and then pinned. Not a failure: a worn battery holds less and never stops working.
- **Failures** (author: gaskets can fail too). **A thrown rod** (2026-11-24) sets a **thrown flag** on the cylinder, with the **broken
  rod left inside** (drawn, see Spectacle). The cylinder then **misfires**: it cannot compress or light fuel, so it simply stops
  contributing, with no separate rule. The thrown flag is cleared by a **Service Kit**, which removes the wreck; the kit does not give
  anything back: **the rod and the piston are both lost and cannot be recovered as items**, and a new piston and rod are then fitted.
  **The cylinder head always breaks when a rod does** (author, 2026-11-24): it becomes a broken head, drawn with the rod poking out of it, which the
  kit does not repair; it has to be replaced with a new head, and a gasket fitted under it was lost with it (a gasket is only dropped when taken out on purpose).
  **A blown gasket** stops that cylinder until it is replaced and **leaks particles** for as long as it stays blown.
- **Oil-starvation seizure** (proposed by Claude and taken by the author, 2026-11-24; **built 2026-11-24, not seen in game**): a piston that runs dry
  seizes. A running engine whose oil film stays below 0.15 (the same figure as the goggles' "failing: dry oil" reading, so the readout warns first) counts
  up the seconds a cylinder has run dry; oil brings the count down twice as fast, a stopped engine neither gains nor loses; at **20 seconds** the piston
  seizes, and half way (10 seconds) the engine squeals. A seized cylinder is **locked** (new fault `SEIZED`, appended after `BROKEN_HEAD`; it drags on
  the crank 4 times a plain cylinder, so a small engine with one may stall), keeps all its parts, and its piston is left **at least 0.75 worn**. A
  **Service Kit takes the piston out** (author, 2026-11-25; it used to free it in place), as worn as the seizure left it; taking it out by hand also ends the seizure,
  and a new piston starts new. Deterministic, no roll (the count is the warning), the count is not saved (an engine rebuilt starts clean), the flag is
  saved only while set (`Seized`). All numbers are first-pass (`Wear.SEIZE_*`). Tests: `WearTest` (the count, the threshold, nonsense in, drag), and
  GameTests run dry, run oiled, and freed by a kit or a new piston, each in its own batch because the film override is global.
- **Repair** (author: some damage with items, most by replacing): light wear can be set right with a Service Kit; most damage, and every
  failure, is cured by replacing the part. **The Service Kit has durability** (2026-11-24; the author left its recipe and balance to
  the release) and **must be automatable** (below).
- **Gaskets** in three tiers (cardboard, rubber, copper) applied to a cylinder head, sealing leaks for higher cylinder pressure.
  New items, so new IDs, joined to the 2.x promise on the day they ship. **The stock gasket is an item too** (2026-11-24) and the
  weakest tier. **A fitted gasket seals the head with the wear mode on or off** (the author, 2026-11-24: "we won't have standard gaskets that do
  nothing with wear off"; built the same day, first-pass numbers): a new gasket keeps this much more of each burn's heat than a head with none
  fitted, **stock 1%, cardboard 2.5%, rubber 4%, copper 6%** (`Wear.Gasket.bonus`; a copper gasket is worth a few percent on the dyno, pinned
  between 2% and 12% in `WearEngineTest`), so a better gasket is more power, not just a longer life. With the mode on the bonus fades as the gasket wears and a worn
  one loses power besides; with it off nothing wears, so the bonus is the new gasket's. **Only wear and the requirement belong to the mode:** a head with
  **no gasket fitted runs exactly as it always did** (old builds are untouched, `WearEngineTest` pins it to the last bit), and with the mode on is read as
  holding the stock gasket, which wears but gives no bonus, so turning the mode on never strands an existing engine. Fitting or taking out a gasket rebuilds
  the engine to read it. **A gasket taken out is dropped as an item, and carries its wear and a durability, so it can be
  repaired** with a Service Kit (the same light-wear rule as in the engine) and fitted again. **The Bank Builder builds gaskets too**,
  from what it carries, as it does pistons and rods.
  **Piston rings moved to 2.4** (author, 2026-11-24; now 2.5): up to three, each a small power gain, no wear, and they work with the mode off, so they are not wear.
- **Worn parts carry their wear as items, and the kit can be automated** (author, 2026-11-24): a piston, rod, forged piston, gasket or
  apex seal taken out of an engine keeps its wear on the item (a worn stack shows it as a damage bar; a stack with no wear data reads as
  new, so every existing item stays valid), so a factory can take worn parts out, repair them with the kit, and put them back. That asks
  for three things, each its own test: the cylinder, head and rotor housing accept their parts through an ordinary use of an item on
  the block (so a Create Deployer can refit them), the kit works on a worn part held or lying on a belt or in a basin by a Create recipe
  or Deployer, and the kit's use is spent from its durability the same way each time.
- **Readouts** (author, 2026-11-24): goggles show each part. The **Black Box and the Display Link both report wear**, each part and
  **a single total wear percentage for the whole build** (every wearing part of the engine, batteries included, folded into one
  figure: **a plain mean**, author, 2026-11-24, tested and pinned). A thrown rod and a
  blown gasket are also events in the Black Box's record.

- **Knock** (approved by the author, 2026-11-24; it was on the Declined list): a spark engine whose charge lights early wears its
  pistons faster and can be heard, with the wear mode on only. It never breaks a part by itself. **Built 2026-11-24 (not seen or
  heard in game):** `WearKeeper` adds `Knock.pistonWear` to each piston that fired early (a Forged Piston's longer life applies), the
  cylinder pings on the client from 7% of the burn lost (the pre-ignition knock sound, played high; no sound of its own) and goggles say
  so from above 4%. A rotor has no piston and does not knock. The numbers are in [WEAR.md](WEAR.md). The spark plug and turbocharger
  rules (`PlugWear`, `TurboWear`) are **still not read by any engine**.

### Spectacle when a rod is thrown (author, 2026-11-24: options 1, 2, 3 and 6)

Four effects, all only with the mode on:
1. **Sound sequence:** a loud metallic bang, a clatter, then the sputter of the misfiring cylinder. The bang is vanilla's explosion sound
   today; this is a sound of our own, so it is a new asset (and a new line in the sound audit and the soak test).
2. **A burst of debris:** sparks, oil spray and dark smoke thrown from the cylinder in one burst, then oil dripping from the wreck for as
   long as the flag is set.
3. **The wreck is visible, and the head breaks:** the broken rod is drawn **poking out through the cylinder head**, which is now a
   broken head, so the dead cylinder is plain from across a room. New models for the broken rod and the broken head, and a client audit
   that they draw.
6. **Fire:** a short flame at the cylinder where there is fuel, **tied to the existing `fuelFire` setting**, so a server that turned fire off
   gets none and no block is set alight where fire is off.
Not taken: the flying rod, the crank jolt, and camera shake and a warning.

### Build status (2026-11-24, unreleased, not seen in game)

**Added 2026-11-28** (SilverThorn's suggestions, asked for by the author): `balance.wearRate` (0 to 10) scales how fast
parts wear; wear speed is measured against the engine's RPM limit (`engine.sim.WearPace`: Create's `maxRotationSpeed` over
`rpmScale`, 256 being the table's own); the Black Box shows an average wear rate. Failure chances and running dry keep to
real RPM.

**Built, with tests.** `features.wearMode` (off by default; `Tuning.wearMode`, `CEConfig.WEAR_MODE`, a `ConfigMatrixTest` switch, a CONFIG.md row,
`tuning:wearMode false` appended to `compat/behaviour.txt`). Everything below does nothing with it off, and an engine that has it off runs
bit for bit as before (`WearEngineTest.aSoundStateIsBitForBitTheEngineWithNoWear`, `WearGameTests`).

- **The rules, pure:** `engine/sim/Wear` (wear per second for a piston, rod and gasket from speed, heat, oil film and boost; what a worn piston and
  gasket cost; the failure chance; the repair rule; the gasket tiers `STOCK`, `CARDBOARD`, `RUBBER`, `COPPER`). `CylinderModel.wear` applies two
  effects: a share of each burn's heat is lost (`Combustion`, a leak past the rings and the gasket) and the cylinder drags harder
  (`frictionStatic`, `frictionViscous`, `frictionAt`). First-pass numbers, the author's to tune, none yet shown as a dyno table: a piston lasts 5 hours
  at 128 RPM warm and oiled, a rod 8, a stock gasket 3; wear is the square of speed (a floor of 2% when idling, capped at 4 times); heat adds 2.5 per
  unit over normal, a dry engine up to 5 times, boost up to 3 per bar over ambient divided by what the gasket holds. A piston at wear 1 keeps 0.8 of its
  burn and drags 1.6 times, a stock gasket keeps 0.7; nothing can fail below 0.5 wear, and with both parts at 0.3 the dyno peak is down about 6%, at 0.5 about 18%, at 0.7 about 34% and spent about 65% (bounds pinned in `WearEngineTest`).
- **Where it lives:** the piston's and rod's wear in `CylinderBlockEntity` (`PistonWear`, `RodWear`), the gasket's tier, wear and blown flag in
  `CylinderHeadBlockEntity` (`Gasket`, `GasketWear`, `Blown`), each saved only once it differs from a part that never wore (a damaged save reads as new;
  `WearGameTests` checks both). The parts own the wear, so it survives the engine being rebuilt. `WearKeeper` (engine) reads it into the models, wears
  it once a second, and rolls for failures; `EngineController.wearTick` calls it, and puts the models back if the mode is switched off.
- **Failures:** a rod worse than half worn can be thrown (`Wear.failureChance`, rising with the cube of the wear past 0.5 and with speed): the cylinder block
  loses its piston **and** rod and keeps a thrown flag, and the head breaks (see "A thrown rod is a flag" below, which replaces the first version of this). Every wear
  change calls `EngineTopology.wearChanged`, which rebuilds the engine around it, because an engine whose layout is unchanged keeps its controller and would never re-read the
  wear faults (the bug behind the first blown-gasket failures). A gasket the same way blows: new fault `CylinderFault.BLOWN_GASKET` (stops the cylinder, appended after `SUBMERGED`), set by the controller from the head's
  flag and not by the scanner, which stays free of block entities. Tests force the roll through `WearKeeper.roller`.
- **What the player does:** a head with no gasket has the **stock** one, the weakest, so turning the mode on never leaves an existing engine without; three new
  items `cardboard_gasket`, `rubber_gasket`, `copper_gasket` are fitted by right-clicking the head and **replace** whatever was there (a blown one is not
  given back, a sound one is), each tier lasting longer and holding more boost; the **Service Kit** (`service_kit`, a flat item) sets light wear (0.35 or
  less) on a piston, rod or gasket back to 0.1 and does nothing for heavy wear or a blown gasket. A new piston or rod starts new (`WearService.partsChanged`).
  Goggles show each part's wear, the gasket tier, and a blown gasket; sneaking says whether a kit would help. Lang, four textures
  (`tools/generate_wear_textures.py`), four recipes, and the manifest lines (recipes, nbt keys, items) are in.
- **Tests:** `WearTest` (curves, bounds, NaN and infinity, tiers), `WearEngineTest` (the dyno), the config matrix, and `WearGameTests` (off changes nothing, on wears,
  a rod is thrown, a gasket blows and stops its cylinder and stays blown when the engine is rebuilt, a new gasket gets it firing again, the kit, replacement
  resets wear, save and load, damaged saves).

**Settled by the author on 2026-11-24, and in places different from what is built above.** What was "decided without the author" there is now
answered: the piston goes with a thrown rod (confirmed, and now neither is recoverable); the stock gasket is an item, required only with the mode on; one
failure each for rod and gasket and none for the piston stays; **the kit is one item for all parts and has durability**. Where the build disagrees with the
design section, the design section is the target and the build is to be changed:

- **A thrown rod is a flag, not missing parts. Built 2026-11-24 (not seen in game).** The cylinder loses its piston and rod for good, keeps a **thrown flag**
  (`CylinderBlockEntity.thrown`, saved only while set) and the head breaks (`CylinderHeadBlockEntity.broken`, saved only while set; the gasket under it is lost).
  Two new faults, `THROWN_ROD` and `BROKEN_HEAD`, appended after `BLOWN_GASKET`, stop the cylinder, so it misfires. `WearKeeper.wearFaults` gathers the three
  wear faults by cylinder for the controller. A Service Kit clears the wreck (and nothing is given back); no piston or rod goes in until it has; a broken head takes
  neither gasket nor kit, drops no head item when broken, and is replaced. Spectacle built: bang, clatter and a second metal sound (vanilla sounds for now, our own
  asset still to do), a burst of sparks, lava drops and oil-black smoke, a flame only with `fuelFire` on and fuel in the head, and from then on the broken head
  smokes and drips on the client; a blown gasket leaks smoke the same way. Open: the visible wreck model (the rod poking out of a broken head) is not drawn yet.
- **Precision slower. Built:** `Wear.PRECISION_LIFE` = 2.5 (first-pass), applied to the Forged Piston (the only precision part that wears; a rod and a gasket have no precision version).
- **The Service Kit has durability. Built:** 24 uses (`WearService.KIT_USES`), spent with `hurtAndBreak` by whoever uses it, a deployer's fake player included.
- **Worn parts keep their wear as item data. Built 2026-11-24 (not seen in game).** A data component `create_engines:wear` (0 to 1, absent on a new part, so every part from
  before the mode is still new) rides on the Engine Piston, Forged Piston, Connecting Rod and every gasket (`WornPartItem`, same ids, a bar for the life left and a
  tooltip line). A part taken out of a cylinder (by hand, or dropped when the cylinder is broken up) comes out as worn as it was, and a worn one fitted goes in as worn
  as it was (`PartInstallation.Dresser`, `WearService.dress` and `partsChanged(..., carried)`). A worn and a new part do not stack together; a part repaired to nothing
  is the same stack as a new one. The Bank Builder only ever uses unworn parts, because it could otherwise hand back a new one for a worn one.
- **A removed gasket is dropped, with its wear, and is repairable. Built.** Fitting a gasket returns the one that was in as an item with its wear (a blown one as spent,
  wear 1); a gasket that is fitted comes out with the head when it is broken up (a broken head's is lost); and **sneaking with a Service Kit on a head takes the gasket
  out** (no use of the kit), leaving the head **without a gasket, which stops its cylinder** (it reuses the blown-gasket fault, now worded "blown or missing") so taking one out
  is never a free new stock gasket. A gasket that is no better than the one in is not swapped for it.
- **The stock gasket is an item. Built:** `stock_gasket` (two paper), the plainest tier. A head that has never been given one is still read as holding the stock one
  (so turning the mode on strands no engine), which is not an item; `CylinderHeadBlockEntity.hasGasketItem` says which, saved only for the stock tier (`StockFitted`).
- **The kit repairs a held part. Built:** a Service Kit with a lightly worn part in the other hand sets one part of the stack right (to 0.1) for one use, used in the air or
  on a block with nothing to mend. **Bank Builder gaskets. Built:** with the mode on it fits the best new gasket it carries to a head with none of its own.
- **Repairing on belts, in basins and on depots. Built 2026-11-24, tested on a real powered Deployer.** A Create Deployer holding a Service Kit sets a lightly worn
  part (a piston, rod or gasket, a single part, wear above 0.1 and up to 0.35) right to 0.1 as it passes on a belt, sits in a basin or rests on a depot, the way it applies a
  casing, and spends one use of the kit's durability. It is not a recipe type of our own and nothing is registered with the recipe manager: Create's
  `DeployerRecipeSearchEvent` lets us hand the Deployer a recipe made on the spot from the very part in front of it (`WearRepairRecipes`), because Create's recipes
  match by item and cannot say "wear between a tenth and a third". Nothing is offered for a new part, a badly worn one, a stack of more than one (one use would
  otherwise repair the lot), or any other tool. The kit is deliberately not marked "kept": Create leaves a kept tool untouched and only spends the durability of one that
  is not. `WearRepairGameTests`: the recipe offered and refused for each case, and a powered Deployer over a depot repairing a piston and spending one use. A depot and a belt
  hand a Deployer an item through the same belt-processing behaviour, so the depot run covers the belt's path, but **no GameTest builds a belt**; a belt run by eye is still
  the author's. A Deployer on a cylinder or head is a use-on-block like a casing and spends the kit the same way (tested with a mock player). **Not built:** a
  machine taking a part out of an engine (a Deployer does not sneak), and the repair showing in JEI or EMI.

**Open, in this order of how much they matter:**
1. **The numbers**: the lives above are guesses and nothing is pinned as final. **The author's table is [WEAR.md](WEAR.md)** (written 2026-11-24 by `WearTableTest` from the real rules, and
   the test fails if the file stops matching them): hours to wear out by speed and conditions for each part, what a gasket is worth new, half worn and spent, power and drag against wear,
   and the chance of a failure in a minute. **What it shows, for the author to judge:** wear has a long, gentle middle and a steep end. A piston at 128 RPM warm lasts 5 hours to wear 1,
   but failure chance in a minute is 7.7% at wear 0.7, 26% at 0.8 and 61% at 0.9, so a part fails somewhere between 0.7 and 0.85 in practice, long before it is spent, and above
   about 190 RPM a part at 0.8 wear is certain to fail within the minute. The part is "at risk" for the last quarter of its life, which is not much warning (the goggles go red from
   0.5 and a Display Link or Black Box shows the build's mean). Whether that is the right shape is the author's call; the curve is `Wear.failureChance` (`FAILURE_RATE`, the cube).
   Also new: the precision parts' wear factor, the Service Kit's durability and cost (**the author left the recipe and balance to the release**, checked
   against the gaskets' and the other precision parts' recipes), and a gasket's durability.
2. **The changes in the list above** (thrown flag and misfire, broken head, dropped gasket, wear on items, kit durability and automation, stock gasket item,
   Bank Builder gaskets, precision slower), each with new tests and, for the thrown flag, the soak test of the failure path.
3. **Battery wear: built 2026-11-24 (first pass, not seen in game).** `engine/sim/BatteryWear` (pure) and `BatteryBlockEntity` (`Wear`, saved only once above 0).
   **Every draw** wears a battery (`BatteryBlockEntity.draw`, which the starter, the plugs and another mod's wire all go through): a full warm discharge from a good charge takes
   `1 / cycles` of its life, **more from a nearly flat battery** (the stress rises evenly from 1 at 20% charge to `deepStress` empty) and **more in the cold**
   (`1 + coldStress` at the coldest; follows `batteryCold`, so a server with the cold off has no cold wear). **A worn battery holds less and never stops working**: at wear 1 it
   holds half (`MAX_FADE` 0.5), and what it held above the new capacity is gone. **Each tier wears for its own reasons** (first-pass numbers, the author's to tune):
   plain 1500 cycles, deep ×3, cold +2 (the all-rounder); dry cell 800 cycles, deep ×4, **cold 0** (made for the cold, but cheap and hates a deep discharge);
   large battery 3000 cycles, deep ×2, cold +3 (lasts longest, but a large bank left outdoors in the snow wears fastest). A Service Kit used on a battery sets light wear
   (0.35 or less) back to 0.1; heavy wear is cured by a new battery. With the mode off, `capacity()` is exactly the tier's, nothing wears and nothing is saved (`WearBatteryRotaryGameTests`).
   Goggles: "Battery wear: N%, holds M% of what it did new". Tests: `BatteryWearTest` (curves, tiers, bounds), `WearBatteryRotaryGameTests` (off, on, deep vs shallow, spent
   holds half and works, kit, save and damaged save, the cold wears a plain battery and not a dry cell). **Open:** a battery does not yet carry its wear as item data (break and
   place it and it is new; the same open piece as pistons, rods and gaskets), no wear while sitting flat (only draws wear), the readouts (Black Box and Display Link)
   and the total, a Ponder page and the tooltip, and the numbers are not measured against play.
4. **Rotary apex seals: built 2026-11-24 (first pass, not seen in game).** `engine/sim/ApexSeals` (pure), `RotorHousingBlockEntity` (`ApexWear`, `ApexFailed`, saved only
   once set) and `WearKeeper` (one set per housing: it wears and rolls for failure once per interval on the housing's first chamber, and all three chambers read the
   same wear). The curve is the rotary's own: a reference shaft speed of 192 RPM (not 128), a life of 4 hours there, **heat 4 per unit over normal** (the piston's is 2.5)
   and **no oil up to 7 times** (the piston's is 5), because the seals live on the oil film. A worn set costs every chamber its burn (`SEAL_LOSS` 0.35 × wear²; leaks do
   not bind, so no extra drag). **On the dyno a rotor keeps 96% of its peak torque at wear 0.3, 90% at 0.5 (where failure starts), 80% at 0.7 and 59% spent**
   (pinned in `ApexSealsTest`). **A failed set** (`CylinderFault.APEX_FAILED`, appended after `SEIZED`) **stops all three chambers** until a new set is fitted: the new
   item `apex_seals` (one precision mechanism, brass and iron sheets), right-clicked on the housing, replaces whatever set is there, worn or failed. A Service Kit sets light wear right.
   **Like gaskets, seals are not required with the mode off:** a housing with none fitted runs as it always did and the stock set is not an item. Goggles show the wear and the
   failure. Tests: `ApexSealsTest`, `WearBatteryRotaryGameTests` (off, on, a spent set fails and stops the rotor, a new set restarts it, kit, save and damaged save).
   **Open:** (the spectacle is built, item 5) the replaced set is not given back (no wear on items yet), no precision variant (a rotor housing has none),
   the trailer line is `later`, the readouts, and the numbers are not measured against play.
5. **Wreck visuals and sounds. Built 2026-11-24; the visuals were seen in the game (`-PsmokeWear`), the sounds were not heard.** Each failure now looks and sounds like itself:
   - **Thrown rod:** `cylinder_head/wreck` is laid over the broken head (a split in the top plate, a flap of it thrown up, the broken rod standing out of the hole leaning, with its
     torn big end and a glowing break, bolts and shards flung about, an oil stain) and `cylinder/wreck` lies in the bore (the rod folded in two, shards of the piston). A broken head
     smoulders and now and then puffs heavy smoke, and a thrown cylinder leaks a little oil smoke.
   - **Blown gasket:** `cylinder_head/blown_gasket` has the gasket squeezed out and drooping from the joint on **all four sides**, with a soot streak up each, so a pipe on one face
     does not hide it (the first version had only a north side and the engine's own air intake covered it). It leaks smoke as before.
   - **Seized piston:** `cylinder/seized_ring` is drawn at the piston's own pose: the skirt blackened, a wide ring of heat colour round the crown, and glowing weld seams; a seized
     cylinder keeps smoking.
   - **Drawing:** one Flywheel instance each on `CylinderVisual` and `CylinderHeadVisual` (laid once when the state changes, not every frame) and the same through the fallback
     renderers, using `EnginePoses.facingFrame` to stand the upright models on whichever way a block faces. Models come from `tools/generate_models.py` (`wear_wrecks`).
   - **Sounds**, synthesised in `tools/generate_sounds.py` and encoded only for these six (every other recording untouched): `rod_thrown1..2` (a flat crack, the clang of the cast
     head splitting, a grind of the wreck, the ring of the casting; 1.7 s), `gasket_blow1..2` (a hard pop and hot gas hissing out, sputtering; 1.3 s) and `piston_seize1..2` (a rising
     dry shriek cut off by a clunk and a low shudder; 1.4 s), registered in `CESounds` and `sounds.json`. Changed 2026-11-25 after the author found 20 seconds too fast and the sounds janky: a piston now takes 120 seconds dry at 128 RPM (slower below, faster above, 2.5 times as long forged), cries out with its own one-off `seize_warning1..2` from half way (it was the `bearing_squeal` loop played once), the seizure clunk comes 0.14 s in and not 0.62 s, and the gasket chatter and seizure rasp no longer switch hard on and off.
     Checked by the numbers (levels, no clipping, the envelope in time) and by `SoundAssetsTest`, not by ear: **they need listening to**.
     **Re-made 2026-11-27** (author: the failure sounds were cartoony, not realistic): all seven, the apex, head and turbo ones too,
     now come from `tools/failure_sounds.py` (its header says what made the old takes cartoony and what replaces it). The descriptions
     of their sounds here are what they were. Lengths now run 1.0 to 1.9 s, the loudness targets are unchanged, and `FailureSoundsTest`
     keeps them from being mostly clean tones. **Not yet heard by the author.**
   - **Failed apex seals. Built 2026-11-24 (not seen or heard in game):** sounds of their own (`apex_fail1..2`: a snap, the loose strip clattering round the chamber, the
     wheeze of blow-by; 1.6 s), a burst of sparks and smoke, `rotor_housing/wreck` (sprung seal strips out between the posts on all four sides, soot on both rims, clear of
     the rotor's sweep, `ApexWreckAssetsTest`), drawn until a new set is fitted, and a housing that keeps smoking. The explosion stand-in is gone. No fire: the author's
     fire was for the thrown rod. `./gradlew runVisualSmokeTest -PsmokeWear` now photographs a failed rotor too.
     **Redrawn 2026-11-26** (author: the models were the weak point at range, blown gaskets and apex seals most): the gasket is red, with torn tongues past
     the head's outline and a glowing hole; the seals are thick pale ceramic strips past the housing's outline, with a bent copper rim and more soot.
     `DamageReadsAfarAssetsTest` holds both. Checked in `tools/preview_models.py` renders and in `-PsmokeWear` at close range, not from far off; this replaces what the two entries above describe.
   - **Not yet:** spark plug and turbo failures have no wreck or sound because they are not wired into an engine (knock breaks nothing, so has no wreck). Open: a first look at the in-game wreck colours (the head's top and the soot are the first guess).
   - **Also open from "seen in game":** the goggles lines, the gasket and kit textures (flat items, first pass), and the four spectacle effects' timing.
6. **Readouts. Built 2026-11-24 (not seen in game).** `EngineSummary` carries a new `wear` figure (the **plain mean** of every part that wears: each fitted piston and rod,
   each head's gasket, each rotor housing's apex seals and each battery, 0 new to 1 spent; a thrown rod's piston and rod, and a blown, missing or broken head's gasket, count
   as spent, and a cylinder with no piston fitted counts nothing for it; -1 and no saved key with the mode off), worked out by `WearKeeper.total` once a second from the
   controller. The **Display Link** has an `engine_wear` source (a percentage or a bar, like oil and smoothness; 0 with the mode off). The **Black Box** keeps it on its tape
   (a new `Wear` array in the tape, the readout, the replay moment and the saved block; an old tape has none and draws no line), shows a **Wear** bar line and the figure in its
   goggles, and a replay line for the build's wear at the moment the dial is on. Tests: `WearTotalTest` (the mean, nonsense, percent), `FlightRecorderWearTest` (the tape, save
   and restore, the wire, old tapes, damaged saves), and GameTests for the summary, the Black Box tape, the Display Link figure, the mode off and the thrown-rod case.
   **Failure events on the Black Box. Built 2026-11-24 (not seen in game):** `EngineSummary` carries `failures`, the number of rods thrown, gaskets blown, pistons seized and sets of apex
   seals failed packed a byte each (`WearFailures`, counted by `WearKeeper.failureCounts` when the engine is built; a thrown rod's broken head is the same failure and not two). The tape notes each
   rise as an event of its own, `ROD_THROWN`, `GASKET_BLOWN`, `PISTON_SEIZED` or `APEX_FAILED` (appended to `FlightRecorder.Cause`, so older tapes read), with the state before and after the same,
   and the goggles show it in red as "N s ago: a connecting rod was thrown". A failure that was already there when a saved tape is loaded is not reported again, and a part put right is no event.
   Tests: `WearFailuresTest`, `FlightRecorderWearTest`, and a GameTest that throws a rod and reads it back from a Black Box. **Not built:** a per-part readout on a Display Link, and seeing it in
   game. Open: the colours of the line (red from half, gold from a third) are a first guess.
7. **Blueprints and schematics. Built 2026-11-24 (schematic priced, blueprint decided).** A **schematic** of a head with a gasket fitted now prices that gasket (`CylinderHeadBlock.getRequiredItems`,
   which reads the block entity: a gasket is block entity data, so Create priced it at nothing), a head with none fitted costs none, and a broken head's gasket is lost with it so it costs none; a
   GameTest pins each. The block entity data a schematic prints still carries the gasket's wear, so a printed head is as worn as the one that was copied, for the price of a new gasket (harmless:
   it is never better than new). A **blueprint** does not record a gasket and a head it rebuilds has none fitted, which is the same as a head nobody ever fitted one to and costs nothing; the Bank
   Builder or a player fits one after. Nothing is carried by a blueprint that was not before. Open: nothing, unless the author wants blueprints to record gaskets too.
7b. **Ponder. Built 2026-11-24 (not seen by eye).** "Wear and Tear" (`WearScenes.wearAndTear`, text over a running engine on the rain cap schematic, on the Service Kit, all four gaskets, the piston,
   the forged piston and the connecting rod): what wears and why, what a fitted gasket is worth with the mode on or off, the readouts, the kit and the Deployer, what a blown gasket and a
   thrown rod leave behind, and seizure. The client audit plays it. **Not done:** a page for batteries and apex seals (the other session's), and item tooltips beyond the gasket's bonus and a
   worn part's percentage.
8. **Answered by the author on 2026-11-24:** (a) a head always breaks when a rod does (above); (c) the total wear percentage is **a plain mean** of every wearing
   part of the build, batteries included, and is pinned by a test; (b) the kit works as a **use-on-item action, and a Create Deployer applies it the way it
   applies casings** (no recipe type of our own): a Deployer holding the kit uses it on a worn part, as it does on a casing, and the same use refits parts
   to cylinders and heads. Nothing is left open here.
9. **The gate, run 2026-11-24 on a fresh copy of the tree (not the release gate: the tree is still moving).** `./gradlew smoke` passed: **599 GameTests**, the client audit **1326 passed, 0 warn,
   0 fail, 1 skip** (the battery-join skip every release has had), and the unit tests. It first failed on two audit warnings, both fixed rather than waved through: the three
   failure sounds were never started in the fleet (they are fired by a mode that is off by default, and a fleet that wore parts out on purpose would fail every "engines are running" check, so
   `SmokeAudit` starts them by hand with the other sounds it cannot rely on, which proves the events and files play on a real sound card; their triggers are tested by `WearGameTests`), and the
   `apex_seals` item had no Ponder page (it is now on "Wear and Tear"). It also failed once on an **out-of-memory error in the GameTest server followed by a hang**, which was **not a code
   fault**: a reused private copy keeps `run/gametest/world`, and `StressGameTests` drops about 600,000 items into it every run, so each run loads the last runs' pile (the same tests in a
   fresh copy pass with a heap peak under 2 GB). The lesson is in [SMOKE.md](SMOKE.md) ("A copy that is reused must have its test world cleared"). **`pitest` failed** on its ratchet:
   168 live mutants against the limit of 129 (v2.2.0 was 124); 13 of the new survivors were in `Wear` and `WearFailures` and have been killed or restructured away (an equivalent boundary check is
   removed, not tolerated), and the rest are in the other session's new classes. The limit is not moved. **Still to run:** `pitest` again once those are down, the Sable and Aeronautics matrix rows
   with the mode on, and the release gate itself. The trailer has `later` lines in `trailer-parts.txt` for the wear items; the changelog, README and release record are not written (they wait
   for the other session's plug, turbo and knock work and for the author's say on the failure curve).

### Fix in 2.3.1: breaking a block resets its wear (author, 2026-11-25)

**Moved to 2.4** (author, 2026-11-25: 2.3.1 is dropped and everything planned for it ships in 2.4; see "Fixes carried over" there).

**Known bug, not fixed in 2.3.0.** With the wear mode on, a worn battery or rotor housing that is broken and placed again comes back
as new. Wear is saved on the block entity (`Wear` on a battery; `ApexWear` and `ApexFailed` on a rotor housing) and nothing carries
it onto the dropped item. Found by reading the code while writing tests; **not reproduced in game, and no test covers it yet**.

- **Battery:** a free repair of any wear, with no Service Kit, past the 0.35 a kit can mend.
- **Rotor housing:** the apex seals come back new, **a failed set included**, so no Apex Seals item is ever needed.
- **To check in the same fix:** a cylinder's thrown-rod wreck (`Thrown`) is also only on the block entity, so breaking and replacing
  the cylinder looks likely to clear it without the Service Kit. The rod and piston stay lost.
- **Already right:** a cylinder's piston and rod and a head's gasket drop with their wear. A GameTest covers the piston and rod
  (`WearHandEdgeGameTests.breakingACylinderDropsItsPartsAsWornAsTheyWere`).

**Done when:** each case has a GameTest that breaks the block, places the dropped item and finds the wear or failure still there; an
item with no wear data still places as new, so existing items stay valid; and worn state is kept with the mode off, as other saved
wear is. How it is carried (on the block's item, or by dropping the seals as their own worn item) is still to be chosen.

## 2.4 Running Hot (author, 2026-11-25)

### Free wear repairs closed (author, 2026-11-26)

**Built, not seen in game, not released.** A worn or wrecked part could come out new through five crafting recipes, blueprint building,
a Schematicannon and the Bank Builder (which on a precision swap also duplicated the fitted parts). All of them now take only new parts;
the recipes use the new ingredient type `create_engines:new_part`. Tests: `WearNoFreeRepairGameTests`. **Exception for the 2.4.0 record, approved by the author on 2026-11-26**: the recipes `copper_gasket`, `forged_piston`, `large_battery`, `precision_cylinder` and
`variable_turbocharger` changed (manifest lines moved by hand). The Ignition Coil recipe still takes a worn Spark Plug: a coil does not
wear, so nothing comes back repaired.

**Asked for by the author on 2026-11-25**, with SilverThorn's wear feedback thread (Discord, "wear and tear mode Feedback and tuning sugestions",
2026-11-25) as input: expand and overhaul wear and tear, a radiator "like the sump but for coolant", a temperature readout in place of
cold/warm, and "make sure overheating is a point you can reach". The author put it all in a new 2.4 and moved Open Garage to 2.5, and the same day **dropped 2.3.1**: its fixes ship here too.
**Nothing new is built; this is a first design.**

### Smoother speed ripple (author, 2026-11-26)

**Built, not seen in game, not released.** An engine gives its network the mean speed of its firing cycle instead of the speed as a tick
ends, its crank catches up with Create's shafts over 3 ticks after a speed change, and a rough engine's throws and pistons are drawn surging
(how each works: `docs/DESIGN.md` 2.6 and 8). **Exception for the 2.4.0 record, approved by the author on 2026-11-26**: the speed and
stress capacity a rough engine gives its network, and the speed shown for it, changed from the sampled instant speed to the cycle mean.
`compat/behaviour.txt` and `compat/trajectories.txt` are not moved by it. `RenderRotationTest`'s same-frame squareness check now allows the
3-tick catch-up.

### Fixes carried over (2.3.1 dropped, author 2026-11-25)

These were the 2.3.1 patch. They go out with 2.4 and are listed first in its changelog.

- **Breaking a block resets its wear** (battery, rotor housing, and a thrown-rod cylinder to check). Design and "done when" are under
  "Fix in 2.3.1" in 2.3 above.
- **The 2.3.0 audit fixes**, already done in the working tree and written up in `docs/LISTING.md` (the changelog block that was "2.3.1" is now
  "2.4.0"). Exceptions owed in the 2.4.0 record, each with the author's name: `limits.maxBankBatteries` splitting very large banks, the
  Black Box noticing up to 10 s late, the pollution cap read every 3 s, the changed `WearToggle` assertion, and the rubber and cardboard
  gasket recipes replaced (author, 2026-11-25; the old slime and paper recipes removed, manifest lines moved by hand). Still open from the audit: the
  slower coupling walk (needs the author) and a mid-session `wearMode` toggle not reaching connected players
  (fixed 2026-11-27).
- **The Copper Gasket cannot be crafted in 2.3.0.** Its shipped recipe (`recipe/copper_gasket.json`) has the pattern `"C", "CC", "C"`, rows of
  different widths, which vanilla refuses ("Invalid pattern: each row must be the same width", `ShapedRecipePattern`), so the recipe never
  loads and the best gasket is creative-only. Found while triaging SilverThorn's gasket feedback (Discord, 2026-11-25). With 2.3.1 gone there
  is one change, not two: the staged Create craft in the wear section below becomes its recipe. It moves a pinned recipe
  (`compat/manifest.txt`); no world could ever have used the broken one, so nothing that worked stops working, but it is listed under
  Exceptions with the author's name. **Test:** a unit test that parses every shaped recipe in `data/create_engines/recipe` and fails on
  unequal rows or unknown keys, so this cannot ship again.
- **Explain fuel shut-off in Ponder** (see below).

### Shutting an engine down: the Ponder explanation

**Built 2026-11-26, not seen in game, not released.** Built as below. The mod had no item summaries, so the tooltip is a line of hover text
on the Camshaft and Cam Lobe items. The cylinder's goggles say "Fuel cut" too, and the cylinder, head and injector share one Ponder page,
which has the closing step. Tests: `FuelCutGameTests`. The copper gasket guard under "Fixes carried over" is `ShapedRecipePatternTest`.

**Why:** players asked for a block that cuts the fuel to stop an engine (MachinaCafe, Discord "Fuel injection shutoff", 2026-11-24), and the
author was using a valve on the fuel line. The mod already has it: a redstone signal on any block of a camshaft line closes that line's
fuel rack (`EngineController.readFuelRacks`, one rack per camshaft line, read every 10 ticks), and strength 15 cuts the fuel, so the
engine stops with no fuel injected. SilverThorn knew; the author agreed the Ponder does not explain it well. Today it is one line at the
very end of the Camshaft page ("A redstone signal on the camshaft closes the fuel rack..."), and the pages players read first (cylinder
head, injector, building an engine) never mention it.

**What changes (no new block, no behaviour change):**

- **Camshaft page:** the rack becomes its own keyframed section, "Shutting the engine down", not a closing line. A lever is placed on one
  camshaft block and switched on; the engine is shown slowing to a stop. The text says: any block of the line will do; the signal's
  strength closes the rack in proportion (a weak signal trims fuel, 15 cuts it); the fuel stays in the pipes and tanks rather than being
  drained; and an engine with two camshaft lines (a V or a flat engine with a cam per bank) needs a signal on each line. A sensor's own
  output does not count (as today).
- **Cylinder head and injector pages:** one closing step that points to the camshaft for stopping the engine, so a player reading about fuel
  finds it.
- **Tooltip:** the camshaft's item summary gains "Redstone on any block closes the fuel rack; 15 stops the engine".
- **Goggles:** when a line's rack is shut by redstone, the head says so ("Fuel cut: redstone on the camshaft") instead of only "Fuel rack: 0%".
- **Docs:** the README's "Feed and tune it" list says the same (done 2026-11-25, since it is already true in 2.3.0).
- **Tests:** the smoke Ponder run (`-PsmokeScenes`) plays the new steps; a GameTest that a signal on one block of a line stops every
  cylinder on that line and leaves another line running; lang keys checked by the existing lang tests.

### What is wrong today (measured 2026-11-25)

A probe ran engines driven at a fixed speed for 400 simulated seconds and read where the block settled (internal units: 0 is ambient,
`Thermal.NORMAL` 0.7 is "warm"; no coolant, then plain water and Engine Coolant with the coolant each spends):

| Engine | 128 RPM | 256 RPM | 512 RPM | 640 RPM | Water at 640 | Coolant at 640 |
| --- | --- | --- | --- | --- | --- | --- |
| Crude I4, diesel | 0.73 | 1.00 | 1.52 | 1.80 | 0.68 (17 mB/s) | 0.55 (9 mB/s) |
| Crude V16, diesel | 0.72 | 0.99 | 1.50 | 1.78 | 0.68 (66 mB/s) | 0.55 (35 mB/s) |
| Precision W24, gasoline, no boost | 0.75 | 1.00 | 1.33 | 1.51 | 0.60 (71 mB/s) | 0.50 (37 mB/s) |
| Precision W24, gasoline, two turbos to 1.5 bar | 0.99 | 1.19 | 1.56 | 1.73 | 0.66 (94 mB/s) | 0.54 (50 mB/s) |
| The same, with an intercooler | 0.99 | 1.40 | 1.59 | 1.75 | 0.67 (96 mB/s) | 0.54 (51 mB/s) |

Three findings, each a part of the fix:

1. **Engines already get hot; nothing says so.** Uncooled engines settle at up to 2.5 times "warm", but the goggles call everything from 0.65
   up "Warm" (`CrankshaftBlockEntity.addTemperature`), and nothing happens there except a slightly faster wear rate with the wear mode on
   (`Wear.heatFactor`). That is the "8 turbos on an I4, flat out for 10 minutes, still Warm" report.
2. **Heat follows speed, not work.** A crude I4 on diesel at 512 RPM is as hot as a twin-turbo precision W24; boost adds a little and an
   intercooler nothing. Heat is counted per cylinder from exhaust heat and friction, so a cylinder making three times the power is not
   three times as hot. SilverThorn: heat should come from "how much fuel and what type got burned".
3. **Coolant always wins and costs a lot.** Even plain water holds the hottest engine under "warm", so coolant never saves an engine from
   anything; its only reward is the 3% charge bonus. The pan's coolant boils off, at 50 to 96 mB a second on a big engine, so a 500 mB pan
   lasts seconds. Too cheap to matter and too thirsty to bother with.

### Temperature, heat from work and overheating: build status (2026-11-25)

**Built, not seen or heard in game, not released.** The author asked for "all of the heat work", chose no Fahrenheit toggle, and chose
bands "tuned from measurements". Where this differs from the design below, this is what was built:

- **Bands:** Hot 120, **Overheating 140, Critical 165** degrees (design: 150 and 180, which almost no engine reached once heat followed fuel).
- **The penalty is a share of each burn, not hotter intake air.** Measured on the dyno, a hotter charge *raised* torque by up to 25% here (fuel
  is metered per shot). Each burn loses up to 18% of its heat at Critical, 22 to 25% of peak torque across four fuels with and without a turbo
  (`ThermalRunningHotTest`); a boosted spark charge is also read nearer its pre-ignition temperature.
- **Heat from work:** the heat of the fuel burned (times the fuel's `heat_factor`) replaces exhaust heat for cylinders. Friction keeps its old
  weight (0.35) up to 2.5 a cylinder and 0.1 past it, so slow engines warm as they did.
- **Measured, crank held at a speed, uncooled, degrees:** crude I4 diesel 83 at 100 RPM, 106 at 256, 146 at 512, 168 at 640; twin-turbo W24
  gasoline 85, 122, 166, 176. With plain water the W24 stays under 85.
- **Exceptions owed in the 2.4.0 record**, with the author's name: the soft penalty with the wear mode off and heat following work (both
  approved 2026-11-25); 22 lines of `compat/trajectories.txt` re-recorded and one line appended to `behaviour.txt`; `ThermalExactTest` and
  `ThermalTest` pins of the old heat blend; the Display Link temperature reading changing from percent to degrees.

### Temperature in degrees

- **A number everywhere a word was:** goggles, the Display Link Engine Temperature source (today "Temp n%"), and the Black Box's
  Warmth column. The scale: **°C = 20 + 100 × internal**, so ambient is 20 °C, warm (`NORMAL`) 90 °C, the thermostat 60 °C, and
  today's hottest uncooled engine about 200 °C. The internal unit and the saved `Temperature` key are unchanged; only the text moves.
- **Bands** shown with the number: Cold (below 50 °C, drags), Cool (breathes better), Warm, **Hot** (from 120 °C), **Overheating**
  (from 150 °C, red, the penalties below), **Critical** (from 180 °C, flashing; with the wear mode on, failures start here). First-pass
  numbers, to be set from a new probe once heat follows work.
- **A Fahrenheit toggle** in the client config, so the readout suits the player. Open: whether the author wants it.
- **Open:** the Display Link source gives °C to nixie tubes, so a board built on 2.3 shows a different number. That is a readout, not a
  build's behaviour, but it is listed in the release record.

### Heat that follows work

- Heat into the block comes from **the fuel energy burned that did not leave as work or through the exhaust**, so more boost, more fuel and
  a hotter-burning fuel all mean more heat; a lean or lightly loaded engine runs cooler. Fuels get an optional `heat_factor` in the fuel
  data map (default 1) for pack makers; the built-in fuels keep 1 unless the author picks values.
- **Running dry makes heat** (SilverThorn): with the oil film below the "failing: dry oil" mark, friction heat rises steeply, so an engine
  starved of oil overheats before it seizes. A warning with the mode off, the road to seizure with it on.
- The `PASSIVE` air-loss law and `CAPACITY` are kept, so warm-up times stay what they are; the calibration point stays "a crude engine
  near 100 RPM at full rack settles at warm".

### Overheating (both modes, soft with the mode off; author, 2026-11-25)

**The author chose "soft power loss with wear off too"** on 2026-11-25. This moves existing builds' numbers (a hot uncooled engine makes
less power than it did in 2.3), so it is **an exception under COMPATIBILITY.md rule 2**, recorded in the 2.4.0 record with the author's name,
and `compat/behaviour.txt` and `compat/trajectories.txt` move by hand in the same change with the diff shown. The heat-from-work change above
moves the same guards and is listed with it.

- **With the mode off:** from Overheating up, the hot block heats the charge (less dense, so less power, and nearer pre-ignition on a spark
  fuel, which the existing autoignition rule already turns into lost burn). The loss grows to **at most 25% at Critical** and stops there.
  Nothing breaks, stalls or stops, and it goes away as the engine cools. A server setting `balance.overheatPenalty` (1 by default; 0 turns
  it off) goes through `Tuning`, for packs that want the old feel.
- **With the mode on:** the same, plus heat as a wear driver (below).
- **What it means for existing builds**, from the table: an uncooled crude engine overheats above about 400 RPM, and every big boosted
  build without coolant overheats. One pan of water still fixes any of them, which is the point: coolant now earns its place.
- **Effects:** the existing exhaust glow and cooling ticks continue; from Overheating up, steam from the block, and a boiling hiss at
  Critical (a new sound, made with `tools/generate_sounds.py`).

### The Radiator (author, 2026-11-25)

**Built 2026-11-25, not seen in game, not released.** The author settled the open questions the same day: it warms a basin, its recipe involves
copper and a propeller, and it gets no Display Link source (the engine's is enough). Choices made while building, for the author to confirm:
a basin goes up to heated and never superheated; a fan reaches over two blocks of air and must blow at it; every number is a first pass
(DESIGN.md).
**Author, 2026-11-25, after the build:** it **also heats boilers** (still no further than heated); the two-block fan reach stays; **one look,
casing styles dropped**; and it is to be **stronger**: one radiator with a fan or fast airflow should handle a large engine, which replaces the
"two or three" below. Re-measured after heat followed the fuel (a precision gasoline W24 at 640 RPM settles at 1.27 bare), its conductance was
doubled from 80 to 160: one holds that engine at 0.95 in still air and 0.73 with a full fan on Engine Coolant (at 80: 1.08 and 0.90). The probe
was a simple one (its boosted case ran no hotter than its unboosted one at speed), so a boosted build still wants checking in game.

**A cooling block, reopened from the Declined list by the author on 2026-11-25** for this release; it is a new block, so no existing build
changes. The author's spec: **a closed loop, touching the engine like the oil pan, and it sheds more on a moving Aeronautics contraption
with air going over it fast**. SilverThorn asked for the same, with a fan as the other way to blow air through it.

- **Joins the engine like a sump:** a Radiator touching any engine block is found by `EngineLayout`, and an engine may have several.
- **Closed loop:** it holds coolant (Engine Coolant or water, 1000 mB, filled by pipe or bucket) and **does not spend it** while the engine is
  below Critical; at Critical it boils some off, so a radiator alone is not a way to ignore heat. Pan coolant still works exactly as in 2.3
  (boil-off), so old builds are unchanged.
- **Sheds heat to the air**: `conductance × quality × (T − thermostat) × airflow`. Still air is enough for about four crude cylinders at speed.
  **A Create Encased Fan blowing at it** multiplies airflow by the fan's speed, and **on a moving Sable or Aeronautics structure** airflow grows
  with the structure's speed through the air (`SableCompat`), capped. A W24 flying flat out should need two or three radiators, a parked one
  with a fan about the same.
- **Readouts:** goggles show coolant, the heat it is shedding and the airflow ("still air", "fan", "ram air"); a comparator reads its fill.
  A Display Link source only if the author wants one.
- **Look:** Create's chunky style, a copper core with fins, casing styles like the sump; Ponder page "Radiator"; recipe from copper sheets,
  fluid pipes and an iron frame (open). It goes in the trailer (pad, shot, caption, cut, `trailer-parts.txt`).
- **Open:** whether its waste heat can warm a basin above it like the heat exchanger (the author left that out on 2026-11-25), and whether a
  heat source against the exchanger (preheat) should still count when an engine is already hot.

### The wear overhaul, part 2 (wear mode only)

**Status (2026-11-25): items 1 to 4 and 6 built, with the break-and-replace fix; not seen or heard in game, not released.** "All of the wear
items" was the author's go-ahead, light and heavy rods included. Every number is a first pass in [WEAR.md](WEAR.md). Choices made while
building, for the author to confirm: hot is 1.0 and critical 1.6 in block units (120 and 180 degrees on the scale below, which is not built);
a head warps after 180 seconds past critical; a warped head drops nothing, like a broken one; a light rod has 0.96 and a heavy rod 1.04 of a
standard rod's speed friction; wrenched or broken blocks carry wear on their item. Not built: a Display Link or goggles readout per part, a
blueprint record of the rod.

**Added 2026-11-26** (the author: the new rods should have a purpose outside wear mode): with the mode on or off, a rod also scales the
inertia its cylinder adds to the crank, 0.7 light and 1.5 heavy (first pass), so a heavy rod smooths an engine and a light one lets it rev up
sooner. Their items are now 3D models like the standard rod's, brass for light and steel for heavy, in place of the flat textures.

**Seen and tested in game (the author, 2026-11-26):** the author has seen the new connecting rods working in cylinders and has tested wear.
This replaces "not seen in game" above for those. It does not settle the first-pass numbers or the choices left to confirm, and it is not a
release record box.

**Exceptions owed in the 2.4.0 record**, in addition to those under "Fixes carried over": the loot tables of `battery`, `dry_cell`,
`large_battery`, `cylinder`, `precision_cylinder`, `rotor_housing`, `turbocharger` and `variable_turbocharger` now copy wear onto the item
(manifest lines moved by hand); the retuned failure chance and the new heat and load wear (wear mode only); the changed pins in `WearTest`,
`FlightRecorderWearTest` and `WearPropertyTest`.

Everything here is the opt-in mode: with it off, nothing in this list runs. From the author's picks (heat drives wear, wire the plug and
turbo rules, SilverThorn's thread) on 2026-11-25:

1. **Heat drives wear and failures.** `Wear.heatFactor` today adds 2.5 per unit above warm on pistons and gaskets. It keeps that up to Hot,
   then rises steeply, and **rods get it too** (SilverThorn: heat and no oil should wear rods; today a rod ignores heat). From Critical: a
   **gasket can blow from heat** (the existing failure, a new cause), a **piston seizes from heat** (the existing seizure count, with heat as a
   second input beside dry oil), and **a new failure, the warped head**: a head that ran past Critical long enough leaks a share of every burn,
   like a partly blown gasket, and is cured only by a new head (the kit cannot flatten it). New fault value, appended; new Black Box event;
   its own sound and a model partial.
2. **Rod wear from load** (SilverThorn): `Wear.rodWear` gains a load factor (the share of rated torque the engine is giving), so an engine
   lugging hard wears its rods faster than one spinning free at the same speed.
3. **Light and heavy connecting rods** (SilverThorn; new items, the author's say needed): light rods favour high RPM (less reciprocating
   mass, a little less friction at speed) but wear fast under load; heavy rods take load but cost a little at speed; today's rod is the
   middle. The gasket rule applies: **each must do something with the mode off**, so the speed and friction difference is real in both
   modes and only the wear difference belongs to the mode. They join the Bank Builder, the kit and the item-wear rules like the rod.
4. **Wire the plug and turbo wear.** `PlugWear` and `TurboWear` are written and unit-tested in 2.3 but no engine reads them. Plugs foul and
   wear with soot and hours and misfire more as they go; a turbo wears with speed and heat and loses boost as it does. Repair, readouts and
   Black Box events like the other parts.
5. **Gasket recipes** (SilverThorn; **built 2026-11-25 at the author's say, not seen in game**): the author chose to **replace** the
   shipped recipes rather than add beside them. **Rubber** is sawn from a Mechanical Belt (Create's rubber is kelp), two gaskets a belt;
   **cardboard** is one of Create's Cardboard; **copper** is a sequenced assembly on a Rubber Gasket (deploy a copper sheet, press, deploy
   a sheet, press; transitional item `incomplete_copper_gasket`), so the cheaper tiers have a reason to exist. Since the 2.3.0 copper recipe
   never loaded, that one is its only recipe. Tests: `GasketRecipeGameTests`. The manifest lines for the three recipes moved by hand
   (exception owed, see "Fixes carried over").
6. **The failure curve.** [WEAR.md](WEAR.md) shows a part at 0.8 wear at 256 RPM is certain to fail within a minute. Retune with the new heat
   input in place, so Hot plus heavy wear is the warning and Critical plus heavy wear is the risk. Numbers by probe, pinned in `WearTableTest`.

### The sound rework (author, 2026-11-25)

**Asked for by the author on 2026-11-25**, from player complaints that the same clacky firing sound plays over and over and does not sound
like the engines they are building, even with a correct firing order. Sound only: no rating, sim number or saved key moves, so
`compat/behaviour.txt` and `compat/trajectories.txt` stay untouched. **Nothing is built; this is a first design.**

**Why it sounds the same today (read from the code, 2026-11-25):**

1. **One voice for every engine.** `EngineNoteSynth` pushes each firing into the same three resonances (86, 172 and 345 Hz) whatever the
   engine is. Cylinder size and sharpness only stretch the thump and the crack. The firing order sets *when* firings land, but every firing
   lands in the same "pipe", so an I4, a crossplane V8 and a flat four are the same click at different rhythms.
2. **Every firing is identical.** No cycle-to-cycle variation, so a slow engine is a metronome. Real engines never fire the same twice,
   most of all at idle.
3. **The sample fallback is the clack.** When an engine's note is not playing (voice budget, out of range of the stream),
   `CylinderBlockEntity.ignite` and the rotor housing play `cylinder_fire` (three variants) on every firing.
4. **No mechanical layer, no fuel voice.** A diesel's clatter, a pushrod engine's valvetrain, a rotary's lack of one: none is in the note.
   `engine_clatter` is a separate loop, not tied to firings.

**What changes:**

- **Banks and exhausts shape the note.** Each bank's firings go into its own resonator, tuned by that bank's exhaust run (the Exhaust
  blocks it uses, their count and length) and placed at that bank's exhaust outlet. Uneven spacing within a bank is what makes a crossplane
  V8 burble and a flat four rumble, so it comes from the build rather than a per-layout table. Banks sharing one exhaust share one resonator
  and sound smoother, which is true of real engines and makes exhaust routing something to choose by ear.
- **Size and speed set the pitch.** The resonances scale with cylinder size and pipe length instead of the fixed 86/172/345 Hz, so a big
  slow engine booms and a small fast one rasps.
- **No two firings alike.** Each firing varies a little in strength and timing, more at idle, lean or worn (the existing roughness and
  misfire share feed it), less at high load. Seeded per engine, so it is not random noise and tests stay deterministic.
- **Fuel and cam voices.** Diesel and other compression-ignition fuels get the sharp knock-rattle on each firing; spark fuels stay smoother.
  A mechanical layer under the exhaust: a valvetrain tick that differs between overhead, pushrod and valley cams, none for a rotary. Crude
  parts sound rougher than precision ones.
- **Intake and load.** The intake roar joins the note and follows the throttle; on overrun the note drops and the existing exhaust pops
  carry the crackle; boost softens the exhaust as it does now. The Muffler makes the exhaust duller as well as quieter
  and leaves the valvetrain alone (author, 2026-11-26).
- **Distance.** Up close the mechanical layer and crack are heard; far off only the low boom of the exhaust carries.
- **The clack goes.** Engines nearest the player get a note voice each; the rest join one shared sound (see "Easy to live with in a
  build" below) instead of a bang per firing. The `cylinder_fire` samples stay registered (no removed sound IDs) and still play when
  a player turns `volume.engineNote` to 0, as that setting promises today.
- **Absorbs 2.5's sound items.** The 2.0.x retune list and the rotary sound (no valvetrain, a smooth rising note, a burble at idle) from
  "Look, sound and performance" in 2.5 are done here, because a rework would redo them anyway.

**Easy to live with in a build** (author, 2026-11-25, from player complaints). Players say the sounds become very annoying in their
builds: a base with several engines running for hours. Today the engine note has three voices (`EngineNoteSound.MAX_VOICES`), and
every other engine in earshot plays `cylinder_fire` on each firing, so a factory of engines is a wall of identical clacks. A sound
that is fine for one engine on a test bench has to stay bearable at the tenth engine and the third hour. So:

- **Many engines are one sound.** Past the nearest few, engines join one shared "engine room" sound per area, a blend of their notes,
  instead of each playing its own. Its loudness grows slowly with the number of engines (about 3 dB for each doubling), so sixteen
  engines are a fuller rumble, not sixteen times louder.
- **A ceiling on the total.** All engines together are never more than a few dB louder than the loudest one alone.
- **A steady engine settles back.** An engine held at one speed and load drifts a few dB quieter over the first half minute and comes
  back up as soon as the throttle, load or speed changes: what draws the ear is change, and a running factory should sit in the
  background. A rev, a stall, a misfire or a warning is always heard at full level.
- **Nothing harsh on repeat.** The crack and the valvetrain tick are the tiring parts: they fade with distance faster than the boom, and
  the firing-to-firing variation above keeps any one sound from repeating exactly. Idle is quieter than load.
- **Enclosed engines are muffled.** An engine inside Engine Casing is heard dulled, like the Muffler's effect. Muffling by any wall in
  the way is added only if a client profile shows it cheap enough. (2026-11-27: it was built for 2.4 and then removed at
  the author's word, with the room reflection; both are left to sound mods.)
- **The player's controls stay as they are:** the four volume settings in `CEClientConfig`, the Muffler and the noise-cancelling
  headphones. No new slider (rule: no new tuning dial unless it replaces one).
- **Tests:** sixteen identical engines in earshot render no more than 6 dB louder than one; engines past the nearest few join the
  shared sound and none plays `cylinder_fire` per firing (unless `volume.engineNote` is 0); a steady engine's level falls by the set
  amount and returns within a fraction of a second of a throttle change; warnings are never lowered. A soak with a large base of engines
  stays inside the sound-thread budget below.

**Valve sounds removed (author, 2026-11-26).** No valve tick in the note for any cam kind, no valve-gear hiss under it, and the
`engine_clatter` loop no longer plays (its sound ID stays registered). This replaces every mention of a valvetrain or clatter
layer in this section.

**Build status (2026-11-25).** Built, not heard: the author tunes it in game. See [DESIGN.md](DESIGN.md) "The build's
voice" and "Many engines". The server works out each engine's voice (`EngineSound`: outlet per firing from its exhaust runs,
run lengths, compression ignition from cylinders without plugs, cam kind, precision, casing) and syncs it; the synth rings an
outlet's pipe each, knocks, ticks, varies each firing, and dulls with distance and casing; the clatter loop and the bangs give
way; the nearest three engines without a note share one voice, any more make it fuller, all are held under a ceiling, and a
steady engine settles back. After the first tuning (2026-11-26): each cam reading is timed so firings keep step, each
outlet is muffled on its own, a run's length is the way from head to opening and is heard more strongly, the crack and thump
start more softly, and the notes go to the nearest engines. Tests: `EngineNoteTimingTest`, `EngineNoteVoiceTest`, `EngineChorusTest`, `EngineRoomMixTest`, `EngineSoundTest`,
`EngineGameTests.theEngineSyncsWhatItIsBuiltOfForItsSound`, and the existing note tests unchanged. Changed from the design:
the intake roar stays the sampled loop at the intake mouth (it already follows speed, load and boost, and the note cannot be
heard from the mouth); overrun is the note's existing coasting level plus the existing pops. Not done: the trailer's engine
shots re-recorded, the author's tuning, and a client profile with a large build (`EngineNotePerfTest` times one voice, not the
scene).

**Heard in game (the author, 2026-11-26):** the author has heard the new sounds. This replaces "not heard" above. Final tuning has not been
signed off, and the trailer re-recording and the client profile are still not done.

**Delivery (2026-11-26).** Step 1 of the sound plan is built: a shorter queue, gains and blowers inside
the note's stream, equal-power handovers and the note heard from the exhaust. Not yet heard or measured in the game.

**Blower sounds (the author, 2026-11-26).** The turbo whistle, blow-off and supercharger whine are reworked
(`tools/boost_sounds.py` and `BoostWhine`; [DESIGN.md](DESIGN.md), "Turbo and supercharger sounds"), and the turbo's pitch
range is wider. The author heard a first version the same day: the whistle had lost its high end, the new blow-offs
sounded much worse than the old one, and the new whine looked likely to grate. Since then the old high end is back, the
blow-off is the old one with a clear flutter (three takes), many turbos venting together share their loudness, and the
whine is lower, rounder and quieter. The author heard that too: the whine was still like a whistle being blown, the
flutter sounded like parts colliding, and the blow-off had far too much low end. So the whine is now a close stack of
overtones with pulsing air and no tone of its own standing out, and the blow-off is one soft-swelling stream of air with
nothing below 800 Hz. The author then preferred the whine before that one, which is back, kept all three blow-off takes
and asked for them fuller (the thumping ones were like a kick drum, the thin one like a shaker): they now have their body
in the low middle of the range, cut off below 220 Hz. The author then asked for a little whine, as real turbos have: each
take now has a thin tone under the air that falls as the wheel runs down. Not yet heard.

**Third round (author, 2026-11-26):** long exhaust runs pitched too low and sounded crushed, there was too much reverb on every
length of run, and the backfire was to be reworked completely. A long run now rings 0.4 of an octave below a middling one
(was 0.9), a stub an octave above (was 0.9); the resonances ring shorter and no longer longer on low pipes; the thump and
rumble die sooner; the pipe's reflection is one faint one, 3 to 12 ms, in place of a repeating one of up to 30 ms; and
`exhaust_pop` is remade (five takes, no echoes). `EngineNoteVoiceTest`'s stub-to-long floor moved from 21 to 16 semitones with
it. Not yet heard.

**Backfire redesigned again (author, 2026-11-26):** the author asked for a new design of the sound played as sparks leave the
exhaust. The dry bang is replaced by a crack, the hollow note of an open-ended pipe (112 to 174 Hz across the five takes), a
soft rush of flame and sparks spitting for about a third of a second (`tools/exhaust_pop_sounds.py`). Same sound IDs, same
moments played. Not yet heard.

**The sound the author meant (2026-11-26):** it was the pre-ignition knock at the exhaust, heard as a hollow plastic cup
tapped with a spoon. The exhaust now plays a new sound, `exhaust_spit` (three takes: a darkening hiss of burning gas, a
small puff and a smooth fizz, no ringing or separate clicks), at the same moments and volume. `preignition_knock` and
its files are unchanged and still play for wear mode's ping at a cylinder. Not yet heard.

**Backfire tuning (author, 2026-11-26):** the new backfire's separate spark spits sounded like the old leg-breaking
crackle. They are replaced by the spit's smooth, quiet fizz; the crack, pipe and flame are unchanged. The author said
"better now" after the spit change and asked for more tuning of the backfire. This version is not yet heard.

**One-shots join the note (sound plan step 3, 2026-11-26):** the author asked to continue onto step 3. An engine with a note
plays its backfires, spits and the end of a stall in its own stream; the pop, spit, catch and stall recordings are remade
from the note's grains and pipe, and every recording that plays once is levelled. What differs from the plan:
step 3 of the sound plan. Not yet heard.

**More tuning after 2.4.0 (author, 2026-11-27; in 2.5):** the author asked to tune the rework more and named the faults:
backfires and spits too sharp or clicky, wrong in character and late after their flash; engine notes too alike and fake or
synthetic. Built: softer bangs with their flash held until they are heard, a rush of gas on each firing and exhaust
resonances by kind of engine ([DESIGN.md](DESIGN.md), "Kinds of engine"). **Exception owed in the 2.5.0 record, with the
author's name:** this changes how existing engines sound. Not yet heard.

**Faults heard by ear (author, 2026-11-26: add to the roadmap; not built).** A fault should be told apart by its sound, at
its place in the engine's rhythm. Today the note hears only roughness and the share of cylinders firing, and wear mode's ping
is the pre-ignition knock recording played high at the cylinder.

- **Knock in the note:** the ping lands on the firing that knocked, inside the engine's stream.
- **A worn rod:** a knock in time with the crank, louder with load and with wear, so it warns before the rod is thrown.
- **A blown gasket:** a chuff in time with its cylinder.
- Wear faults sound with the wear mode on only. They are warnings, so the settling back and the many-engine ceiling never
  lower them. An engine without a note keeps today's recordings, and no sound ID is removed.
- Sound only: no rating, sim number or saved key moves. The client may need to be sent more about wear than it is now.
- Tests: each fault changes the rendered note at its own firing or crank angle; a sound engine, and any engine with the wear
  mode off, renders sample for sample as before.

**Faults heard by ear: built 2026-12-12 (author, "build faults heard by ear"; in 2.9), not heard in game.** As above, with these
choices, the author's to change: a rod is heard from 30 percent wear; it knocks at both tops of the crank; the ping
recording is still played too faint to hear, so its subtitle shows. The server sends each fault's crank angle with the sound
(`FaultBeats`, `FaultBeat`), and the note plays them apart from its own sample (`NoteFaults`).

**Subtitles (author, 2026-11-26: add to the roadmap; not built).** No sound of the mod has a subtitle, so vanilla's Show
Subtitles shows nothing for it. Give each sound event one, the warnings (dry seizing, knock, a failing part) first, in words
that say what is happening. The running note and the other sounds that repeat all the time must not flood the list. Lang keys
only, appended. Test: every sound event has a subtitle with a translation, or is on a short list that says why not.

**How it is tuned:** a reference set rendered to WAV by the pure-Java synth (I4, I6, crossplane and flat-plane V8, flat four, V-twin, V12,
W16, rotary, diesel I6), each at idle, mid and redline, for the author to listen to beside real recordings. Final numbers are the author's
by ear; the trailer's engine shots are re-recorded with the new note.

**Performance:** the 1.2.0 out-of-memory fix stays the standard; the voice cap and the out-of-earshot pause from the optimisation list land
with it. More resonators per engine must still keep the sound thread under 2% of one core with the cap's worth of voices
(`PerfBudgetTest`). *Raised to 4% for 2.5: see "Open Garage".*

**Tests:**

- Unit (synth, no Minecraft): two engines with the same cylinder count but different bank split or exhaust routing give measurably
  different spectra (a crossplane V8 has energy at half its firing rate that an I4 does not); no two consecutive firings render identical;
  the same engine and seed render the same samples; no sample-to-sample step past the click bound; loudness steady across the RPM range;
  hostile params (NaN, zero cylinders, 20 000 RPM) stay finite and silent where they should.
- Soak and concurrency: the existing sound-thread tests with the cap's worth of voices and banks.
- Client audit: every reference engine starts its note, and `cylinder_fire` plays only past the cap.

### Tests and guards

- Unit: the °C scale and bands; heat from work (more boost, more heat; a lean engine cooler); dry-running heat; the overheat penalty
  (none below Overheating, capped at Critical, nothing with `overheatPenalty` 0); the radiator's shed against airflow (still, fan, structure
  speed, capped) and that it spends nothing below Critical; every new wear rule, each giving exactly nothing with the mode off.
- GameTests: a radiator joins an engine and holds it under Overheating where the same engine without one overheats; a fan raises its shed;
  a radiator on a moving Sable structure sheds more (Sable batch); pan coolant unchanged; a warped head appears only with the mode on.
- Guards moved by hand in the same change, with the diff in the commit and changelog: `behaviour.txt`, `trajectories.txt`, the manifest
  (new IDs appended), `WearTableTest`'s table. pitest re-run on `engine/sim`.
- Docs: CONFIG.md and WEAR.md regenerated; DESIGN.md's "nothing wears out or breaks, no overheating failure" rule rewritten to say what is
  true now; LISTING.md and the README's feature list; the Declined list in ROADMAP.md (cooling blocks reopened for the Radiator).

### Open for the author

- The band temperatures and the 25% cap, once heat follows work and the probe is re-run.
- Fahrenheit toggle: yes or no.
- Radiator: basin heat or not; recipe; Display Link source.
- Light and heavy rods: in or not (new items that change performance with the mode off).
- Sound rework: whether the 2.3 note stays as a client option for players who like it; which engines are in the reference set.

### The trailer (author, 2026-11-26; planned, not built)

A new composition led by the sound rework and the finished wear and parts system, with a brief heat section: it opens on a
critically hot block steaming, and the Short opens on a pull-back from an exhaust mouth.

Added 2026-11-27: built (pads, shots, captions and both edits); not yet run in the game, recorded or cut. Later that day the new shots were checked in the game; the load stall did not work
and was dropped (author), and nothing is recorded or cut.

Added 2026-11-27: recorded, then reordered and recut from the footage, with no AI tag in the vertical cut's corner (author). Not heard,
and not posted.

### Splitting the giant files (author, 2026-11-26; queued in 2.4)

**Why.** The longest files are slow to change and review, parallel sessions collide in them, and AI sessions spend many tokens
reading them (`EngineController.java` was the most-read file).

**Candidates** (line counts on 2026-11-26, with 2.4 work still uncommitted):

| File | Lines |
| --- | --- |
| `gametest/EngineGameTests.java` | 5094 |
| `ponder/EngineScenes.java` | 4070 |
| `client/ShowcaseRun.java` | 2370 |
| `engine/EngineController.java` | 2304 |
| `tools/generate_models.py` | 2235 |
| `gametest/BlueprintGameTests.java` | 1776 |
| `client/VisualSmokeTest.java` | 1295 |
| `registry/CEBlocks.java` | 1161 |
| `gametest/StressGameTests.java` | 1147 |
| `engine/topology/EngineScanner.java` | 1027 |

**How it is done.**

- After the other 2.4 work in these files is committed, so a split never has to be merged with a feature change.
- One file per commit, split by responsibility, not at a line count. A file that reads well as one piece may stay whole, with the
  reason noted here.
- Behaviour-preserving only: `behaviour.txt`, `trajectories.txt`, the manifest and the world fixtures stay untouched; no ID, key,
  saved data or `com.createengines.api` name changes; no hot path gets slower.
- Generators draw the same files: after splitting `generate_models.py`, its output is byte-identical.
- No test is lost: the unit test and GameTest counts match before and after. Anything that finds code by file or class name (tests,
  `src/smoke/` lists, tools, skills) moves in the same commit, as do the docs that name it.

**Traps found while planning (2026-11-26).**

- `CompatManifestTest` records saved-data keys by file name (`nbt:<FileName>:<key>`). Moving a test or block entity that writes saved
  data to a new class makes its keys look deleted. The test classes that write such keys keep the original class name, and the
  manifest does not move. Today that is `EngineGameTests` (4 keys), `BlueprintGameTests` (8), `StressGameTests` (1) and
  `CylinderBlockEntity` (6).
- A GameTest's name includes its class, so a moved test reports under a new name. Docs that quote `EngineGameTests.x` are updated;
  release records are history and keep the old name.

**The cut, file by file** (a first design; a split that reads worse than the whole is dropped, with the reason noted here):

| File | Split into | Watch |
| --- | --- | --- |
| `engine/EngineController.java` | Core: constructor, `tick`, motion, layout. Package-private helpers holding the controller: `EngineInputs` (throttles, turbos, superchargers, fuel racks, governors, sensors, `tuneFuel`, `setAllMetering`), `EngineRating` (rating, curve, capacity), `EngineExhaust` (sound base, muffling, enclosure, soot, pollution), `EngineReadouts` (summary, status lines, diagnosis, sync), `EngineMilestoneReporter` (the `report*` methods) | Runs every tick: scratch arrays stay owned and reused, nothing allocates. pitest re-run. |
| `gametest/EngineGameTests.java` | About seven classes by subject (starting and stalling, the transmission's `neutral…` tests, fuel and metering, induction, oil and sump, readouts and sensors, water and rain), shared builders in `EngineRigs` | The tests with saved-data keys stay in `EngineGameTests`. |
| `ponder/EngineScenes.java` | `SceneHelpers` (`setThrow`, `flash`, `playFirings`) and about six themed classes (crank and cams, air and fuel, induction and heat, starting and oil, tools, exhaust and casing) | Scene IDs unchanged; only the plugin's method references move. |
| `client/ShowcaseRun.java` | `ShowcaseBuild` (floor, engines, bank, pipes, fuelling), `ShowcaseTrailer` (shots, poses, cues, shot list), `ShowcaseHooks` (event handlers), beside the existing `ShowcaseRunAero` and `ShowcaseRunFeatures` | `TrailerCoverageTest`, `TrailerFramingTest` and the skills move with it. |
| `tools/generate_models.py` | A `tools/models/` package: a core module (`box`, `write`) and one module per existing `# ---` section | Output byte-identical, checked by diffing the generated folder. |
| `gametest/BlueprintGameTests.java`, `gametest/StressGameTests.java` | By subject, as `EngineGameTests` | Saved-data tests stay in the original class. |
| `registry/CEBlocks.java` | Block families (`CEEngineBlocks`, `CEInductionBlocks`, `CEElectricBlocks` and so on), blockstate helpers in `CEBlockstates` | Registration order is free to change: the creative tab order is set by `CECreativeOrder`. `reg:` manifest keys use the Registrate ID and are safe. |
| `engine/topology/EngineScanner.java` | Optional: `PortTracer` (trace, run length, port network) and `CrankSeeds` | May stay whole if it reads well. |
| `client/VisualSmokeTest.java` | Later | The sound plan's step 0 is editing it. |

**Order.** First a size ratchet: a test holding each listed file to a line cap that only goes down, so nothing grows back. Then by
reading cost and risk: `EngineScenes`, `EngineGameTests`, `EngineController`, `ShowcaseRun`, `generate_models.py`, then the rest.
Each split waits until that file's own 2.4 work is committed, runs the full `ce_run.py` gate, and checks that `compat/` did not move.

**Progress (2026-11-27).** Every file in the cut is split, and `FileSizeRatchetTest` caps each at its length after the split.
All are now under 800 lines. Where the result differs from the first design:

- `EngineScenes` became seven scene classes and `SceneHelpers`; the two over 800 lines were then trimmed.
- `EngineController` has six helpers: those designed, and `EngineAmbient` (intake air, altitude, world water). Its public
  methods and records stayed, so no caller changed.
- `EngineScanner` was split after all, into `PortTracer` and `CrankSeeds`.
- `ShowcaseRun` became `ShowcaseRunBuild`, `Works`, `Rover`, `Camera` and `Hooks`, keeping the prefix that leaves them out of the jar.
- `VisualSmokeTest` became it, `VisualSmokeTestScenes` and `VisualSmokeTestEffects`.
- `CEBlocks` gave up only `CEBlockstates` and `CECasingBlocks`; the rest reads well as one list (the creative tab order lives in `CECreativeOrder`).
- **Not run in a client:** the showcase and visual smoke splits are compiled only.
- `generate_models.py` is now its `main()` over the `tools/models/` package. Its output was compared before and after: identical.

### More refactoring found (survey, 2026-11-27)

A read of the code and docs on 2026-11-27 (open-garage at 339d6a3, with that day's uncommitted work), looking for three things: speed,
seams the addon API needs, and files that cost many tokens to read. Nothing here is built. Every item follows the rules above: no
behaviour change, `compat/` untouched, no API name removed, one subject per commit.

**Files over the 800-line limit, not yet in the cut** (line counts on 2026-11-27):

| File | Lines | Proposed cut |
| --- | --- | --- |
| `client/ShowcaseRun.java`, `engine/EngineController.java` | 2401, 2379 | Already in the cut above. Both grew since 2026-11-26 (+31, +75), so they should get their ratchet caps now, before the split. |
| `content/EngineNoteSynth.java` | 872 | The note's voices (`NoteBoom`, `ExhaustPipe`, `GrainBus` are already apart): move the per-cylinder firing schedule and the level and pitch tables into their own classes. It runs on the audio thread, so no new allocation per block. |
| `content/cylinder/CylinderBlockEntity.java` | 872 | Saved data stays in this class (it has 6 `nbt:` keys in the manifest). Move the goggle and tooltip lines into a `CylinderReadout` and the client-side pose and wear-look state into a holder. |
| `gametest/SmokeAuditGameTests.java`, `client/smoke/SmokeAudit.java` | 845, 843 | By audit subject, as `EngineGameTests`. The smoke harness names its classes in `docs/SMOKE.md` and the skills, which move with them. |
| `ponder/InductionScenes.java`, `ponder/CrankScenes.java` | 812, 808 | Just over the limit after the first split: turbo and supercharger scenes apart from intercooler and heat; crank and cam scenes apart. |
| `tools/sound_audit.py`, `tools/trailer/post.py` | 967, 957 | By check (sound_audit) and by stage (post: cut, captions, audio, export). Output byte-identical, checked as for `generate_models.py`. |

`tools/trailer/post.py` was split by stage on 2026-11-29 (`plan.py`, `cards.py`, `render.py`, `soundtrack.py`, `export.py`,
with `media.py` for what they share); every ffmpeg command and every delivered file of all three cuts was compared before and
after, and matched. `sound_audit.py` is still to split.

On 2026-11-30 `CylinderBlockEntity` gave its goggle lines to `CylinderGoggles` (872 to 728 lines; the wear colour and the charge line
went to `WearReadout` and `ChargeReadout`, which the rotor housing, battery and turbo share) and `SmokeAuditGameTests` its chunk
audits to `SmokeChunkGameTests` (855 to 633). Both are capped in `FileSizeRatchetTest`. Still over 800: `EngineNoteSynth` (893),
`client/smoke/SmokeAudit` (820) and `sound_audit.py` (1004).

On 2026-12-10 `SmokeAuditGameTests` gave the config sweep's settings list and helpers to `ConfigKnob` (635 to 553).

Close behind (600 to 800 lines, to watch, not to split yet): `WearGameTests` 794, `CELang` 739, `EngineSimulation` 720,
`ShowcaseRunSoundBench` 708, `BankBuilderItem` 631, `RotorHousingBlockEntity` 628, `EngineNoteSound` 619, `CylinderModel` 614,
`CrankshaftBlockEntity` 613, `ColumnPortBlockEntity` 603, `PackToolsGameTests` 601.

**Docs that cost the most to read.** Sessions read these often, and most of each is history:

- `docs/DESIGN.md` (1909 lines): section 0, "Milestone 1 as built", is lines 16 to 1350, over two thirds of the file. Proposed: move it
  word for word to docs/design/milestone-1.md (new) and leave a one-line link, so the design sections (1 to 14) read on their own.
- `docs/ROADMAP.md` (979 lines) is the finished 1.0.1 to 2.0 plan: all of it shipped. Proposed: move it to `docs/history/` unchanged.
- `docs/ROADMAP-3.0.md` (this file, about 1700 lines): 2.0.x to 2.4 (lines 49 to 1183) have shipped. Proposed: move each shipped
  release's section word for word into docs/history/roadmap-2.x.md (new), keeping "At a glance" and the open sections here.
- `docs/LISTING.md` (1256 lines): the changelog is most of it. Proposed: keep the newest two versions here and move older entries to
  docs/history/changelog.md (new), if the publish workflow does not read the whole page (to check first).

These are moves, not rewrites, so history stays as written. They need the author's yes, since the docs rules call dated roadmap entries
history, and `DocsReferencesTest`, `GuideDocsTest` and every link to a moved anchor must be checked in the same commit.

**Speed (server tick).** The simulation core is already clean: `EngineSimulation`, `CylinderModel` and `Wear` allocate only when an
engine is built. What remains is in `EngineController`, which runs for each engine every tick:

- **Starters are looked up five times a tick each** (`tick`, the loops at lines 727 to 795): `LoadedBlocks.blockEntity` per starter for
  the ready flag, the fastest, the pushing set, the warming check and the stress share. Resolve each starter once into an owned scratch
  array at the start of the tick and loop over that. The same tick also allocates a new `pushing` list whenever a starter is cranking,
  and `pushing.contains(pos)` is a linear search inside a loop over the starters: use a reused flag array.
- **Inputs read every tick that change only when a player acts**: throttle openings (`readThrottles`), wastegate and anti-lag settings
  (`readTurbos`), superchargers and governors are each looked up and read every tick. A cheaper shape is for the block entity to tell
  its engine when a setting changes, and the engine reads only then (nothing does this yet). This changes when a setting takes effect only if
  the push is late, so it needs a GameTest that a redstone wastegate dump still acts within the same tick.
- **Work redone on every sync (every 10 ticks)**: in `catchSoot`, whether each trap run is in series is worked out again with a stream,
  though it depends only on the layout; cache it beside `trapRuns`. `summary` builds a new `EngineSound` (with an `Arrays.copyOf`) and
  `syncDiagnostics` a new `CylinderStatus` and `TurboStatus` per part each sync: check whether each part's status is unchanged before
  building and sending it.
- `syncDiagnostics` runs `reportMilestones` every sync even when everyone near has every milestone. A cheap early exit when the
  engine's state and parts have not changed since the last report would save the scan (including `countCasings`).

**Speed (client frame).** `EnginePoses.cylinder` builds about fifteen vectors, matrices and quaternions and a new `CylinderPose` for
every cylinder every frame, and `CylinderVisual` then compares it to the last pose with `Matrix4f.equals`. `valves`, `pushrods`,
`lobeAngles` and `rotatingPart` (used for every crank and cam part) do the same at smaller scale, and `TurbochargerRenderer` makes two
matrices a frame. Proposed: compare the inputs (crank angle, state, rod kind) before posing, so a still engine builds nothing, and pose
into matrices the visual owns. Measure first with the client audit's frame timing, since the JIT may already remove some of this; keep
the change only if it is measurable on a sixteen-cylinder engine.

**Seams for the addon API** (for "An addon's own engine type" below and the 3.0 clean slate):

- **`Combustion` reaches into `CylinderModel` for about 25 of its fields** (`owner.ignition`, `owner.wear`, `owner.rack`,
  `owner.intakePressure`, `owner.fuelSupply`, `owner.coil` and so on). Before combustion can be shared with an addon's engine, those
  reads go behind one small package-private interface or input holder that `CylinderModel` fills, with the geometry already behind
  `CycleDrive` (`PistonDrive`, `RotaryDrive`). This is the behaviour-preserving step that has to come before any public combustion
  surface, and is where an opposed-piston drive would plug in. `compat/behaviour.txt` and `trajectories.txt` must not move; pitest
  re-run.
- **`TorqueSource` is public API but lives in the internal `engine.sim` package**, so the "API never needs an internal class" rule has
  one named exception (`ApiVersion` lists it). It cannot move within 2.x. For 3.0: move it to `com.createengines.api` (or a
  `api.sim` package) along with whatever the combustion surface becomes.
- **The API package calls internal code directly** (`EngineApi` and `EngineExtensions` run `EngineScanner.scan`, read
  `CrankshaftBlockEntity.summary()`, and `EngineEvents.stateChanged` takes the internal `EngineState`). That is allowed (it is the
  implementation side), but each new API minor adds to it. A single internal `ApiBridge` that the API classes call would keep the
  frozen surface in `api/` and every internal reference in one place, so splitting `EngineController` or `EngineScanner` cannot touch
  an API file.
- **`EngineController` is the only way to an engine's inputs and readouts.** The cut above (`EngineInputs`, `EngineReadouts`) is also
  what the planned API additions need: reading and subscribing to an engine's readout and ripple, and the fuel gallery for addon sources,
  are much easier to expose from those small classes than from the controller. So the controller split should come before that API
  minor.

**Suggested order**, after the cut above: the ratchet caps for `ShowcaseRun` and `EngineController` (now, so they stop growing); the
starter lookups and `catchSoot` caching (small, measurable); the `Combustion` input holder (before any API work on combustion); the doc
moves (with the author's yes); then the new 800-line files, each after its own feature work is committed.

**Combustion's inputs, done (2026-11-27).** `Combustion` now reads its cylinder only through the package-private `CombustionInputs`,
which `CylinderInputs` answers from a `CylinderModel`, live and without copying. It still takes the `Charge`, the cycle figures and
`Soiling` directly, and `CylinderModel.step` still drives it: those are the rest of the seam, for whoever designs the public surface.

**Speed work done (2026-11-27).**

- Starters are looked up once a tick, in a seventh controller helper, `EngineStarters`, which also keeps which of them push in an
  owned array, so cranking no longer allocates a list. Which way each starter's line is geared is worked out once.
- Whether each soot trap run is in series is worked out once, with the runs.
- **Not done: the client posing.** The matrix work of one cylinder's pose, timed on its own on Java 21 (a loop, not the game), is
  about 130 ns: some 2 µs a frame for sixteen cylinders. That does not justify posing into owned matrices. The rest of
  `animate` (block state, status and model uploads) was not timed.
- **Not done: the work on every sync, and the milestone scan.** They run every 10 ticks, not every tick, and were not measured. An
  early exit for milestones could lose an advancement if it missed a change.
- **Not done: reading inputs only when a player changes them**, which can change when a setting takes effect.

**Server load on real servers, planned (2026-11-29).** Big Create networks and players watching are in no budget: each published
speed walks the whole driven network twice, and the sync traffic a player receives was never counted.

**Measured and built the same day.** The Alternator and gallery fixes are in, and `ServerBudgetGameTests` pins how often an
engine publishes, what one publish marks and what a watching player is sent. The plan had its own page, deleted once its fixes
were settled (in git history, with every measurement). Times below are from the author's development machine.

**Written off, with the figure:**

- **Cylinder head sync** (the author, 2026-11-29). The first probe had a head sending 2.6 times what a Create tank does, but
  it refilled the head and never the tank. Given the same fills and drains, two Create tanks (fuel and oil) and a head were each
  sent 26 packets in 20 s, the head's 7618 bytes against 6594. A slower sync would make goggles lag for about 50 B/s.
- **Capacity publishing:** 0.2 to 0.35 ms a publish on an 815-block network, at most 14 publishes in 20 s.
- **The periodic rescan:** 0.15 to 0.43 ms for a 12-cylinder line, once in 100 ticks.
- **Tickers on parts with no server work:** 5 to 8 µs a tick for a whole 12-cylinder line.
- **The sync tick and its milestone scan:** about 8 µs a tick for a 12-cylinder line.

**Open:**

- **Speed publishing, the author's call.** Every publish is Create's full propagation: 1.3 to 2.7 ms on a 79-block network and
  8 to 13 ms (4.5 MB allocated) on an 815-block one, the same as a creative motor pays, and a watching player is sent about
  84 KB at 815. An engine publishes 15 times while starting, 4 while warming, none once steady and up to 14 times in 20 s
  starved of fuel, so the only lever is publishing less often, never oftener than every 10 ticks (Create breaks a source that
  flickers faster). It changes when machines follow the engine. Recommended: a server option, off in 2.x and on in 3.0, that
  widens the 4% deadband to about 10% on networks of more than about 100 members (`KineticNetwork.getSize`), with start, stop
  and reverse still immediate. Estimated, not measured: about 6 publishes while starting instead of 15, 2 warming instead of 4.
  **Dropped by the author on 2026-11-30:** it would slow the throttle.
- **Engine glow on a starved engine, the author's call.** It flips up to 9 times in 20 s. The server pays little (3 to 5 µs a
  flip) and the clients' rebuilds are unmeasured. Keeping a head lit a few syncs after it last fired changes when an observer
  on it pulses.
- **The gearing trigger, only if a real bank shows it.** Placing one kinetic block beside sixteen 12-cylinder engines rescans
  them all in one tick, about 4 ms (worked out, not measured). A narrower trigger must still notice a change no block reports.
- **The bar these were judged by** was proposed, not confirmed: a cost over the engine's own simulation (0.04 ms a tick), a
  spike over 1 ms, or more sync traffic than a Create machine of the same size.
- **Small, only when the file is being changed anyway:** `PaintMigration.onChunkLoad` could stop reading palettes once a world
  is migrated, and the `Operators` events could use an `instanceof` in place of a registry lookup.

### Server config regrouped by topic (2026-11-29; in 2.5)

**Exception owed in the 2.5.0 record, with the author's name:** shipped server config keys change section within 2.x
(`calibration.*`, `balance.*`, `features.*`, `compat.*` move to topic sections; only `limits.*` stays). Approved by the author
2026-11-29, answering "full regroup but add automatic migration". Values are moved when an existing file loads
([CONFIG.md](CONFIG.md), "From older versions"); no setting is renamed or changes meaning. Anything naming a key by its path
(a script, a pack's own tooling) has to follow. **Hands-on:** open a 2.4 world with a changed setting and check it kept it.

### Test guards changed after 2.4.0 (2026-11-27)

Both go under Exceptions in the next release record. Neither changes how an engine runs.

- **Part-effects concurrency test, turbo bound. Approved by the author 2026-11-27** (answered "Yes, fix the test", told it loosens the bound for
  dials above 0.5). `partEffectsSwappedFromAnotherThreadNeverBreaksAnEngine` holds each turbo to its dial plus 1 atm, where the wheel is held,
  and no longer to 1.5 atm, which custom part effects can pass: seed 8945 reads 1.5038 for a tick with no threads, now a fixed test. In a
  probe with every dial at 1.5, some of the test's effects reached the 2.5 atm hold. Every other test keeps 1.5 atm.
- **Tick cost against speed.** `SimStressTest` pins the steps in a tick at each speed instead of comparing the timed cost at 1024 and 64 RPM,
  which failed on a busy CI machine (the `master` run after the 2.4.0 merge). The 4 ms a tick limit is unchanged. No longer caught: a step
  that gets dearer with speed under that limit.

## 2.5 Open Garage

### Where 2.5 stands (2026-11-29)

**Status, 2026-12-06:** shipped as 2.5.0 (2026-11-29) and 2.5.1 (2026-11-30). The lists below are the state on 2026-11-29. What "Planned and not built" names and 2.5 never built moved to [2.9](#29-loose-ends-working-title-author-2026-12-06-proposed).

Not released. What changes for a player is owned by the 2.5.0 changelog in [LISTING.md](LISTING.md); this only places it against
the plan below. Much of it has not been seen or heard in game: the notes in each section say what.

**In `open-garage`, from the plan:**

- High and low compression pistons and rotors, and piston rings.
- Polluted intake air and the Air Filter.
- API 1.4, so far only the stress rating of an addon's own engine, and a second example addon (`examples/opposed-piston-addon`).
- The Create: Petrochem test row and its lubricant.
- The art redraws listed under "Looking like Create", with their outlines.
- A first version of displacement noise.
- Lightweight and precision rotors with the rotary exhaust niche, and lightweight and heavy-duty crank throws (merged from
  `rotary-cranks` later that day). The trailer still owes the throws a shot.
- Doppler on moving engines, and a very subtle close-range rumble (author, 2026-11-29; built the same day, not heard or seen in game).

**In `open-garage`, not planned below:**

- Forge Energy into batteries from other mods' wires, with all electricity shown in FE.
- A wear rate setting and readout, plant oil kept fresh as engine oil, and a Creative Service Kit.
- Many more server and client settings, among them `revResponse` and `heatPerFuel`, and the server config regrouped by topic.
- Far fewer intake and exhaust openings needed for an engine to breathe.
- A long run of sound changes, redrawn flames and sparks, and walls and rooms left to sound mods.
- Cheaper engine sound and Alternator, and the server performance plan, closed.
- A new 2.5 trailer, composed but not run in game or recorded, with no vertical cut (author).

**Planned and not built:**

- Fuel supply, a shared combustion model and animation for addon engines.
- WTHIT and The One Probe. Whether FE into batteries covers "Forge Energy input for engines" is the author's call.
- Moving to a newer Create. The Aeronautics row is still red ([COMPAT.md](COMPAT.md)).
- The Create: Petrochem world pass, and the look and sound of a pocket-sized engine (the Pocket Sized test row is built,
  [COMPAT.md](COMPAT.md)).
- Balanced crank types.

**Not part of 2.5 any more:** the W layout (and the X) shipped in v2.4.0; nitrous went to 2.6, then to 2.7 (2026-12-01).

**Open before a release:** the v2.5.0 record is not started and the version is still the last release's. The author has not
approved the first-pass figures named in the sections below, and the Exceptions they note are owed to that record.

**Added later on 2026-11-29:** the [v2.5.0 record](releases/v2.5.0.md) is started, with those Exceptions listed; nothing in its gate
has run.

**Sound budget raised from 2% to 4% of a core (author, 2026-11-29).** The continuous engine note and the changes after it
cost about twice as much a sample, and cheaper ways found without changing the sound did not close the gap. The sound
bench of 2026-11-28 (run `20261128-230714`) read 3.33% with sixteen engines and 2.42% in the room scene, against 1.86% on
2026-11-26. It leaves little room: the figure is timed by the clock, so a busy machine reads higher. The 2.5.0 release
record lists this under Exceptions, approved by R-unic ("yeah let's set it to 4%").

**Was 2.4 until the author moved it on 2026-11-25** to make room for 2.4 Running Hot; nothing in it changed. Older notes below that say "2.4" for these items mean this release.

Reach, in the order the author's direction names (other Create addons and pack makers). Everything is optional and compiled
against without being required.

- **A new API minor** (the current version is in [API.md](API.md)), from what the example addon and real addons find missing. The rule stands: an addon never needs an internal class, and
  a need is a gap in the API. Candidates already known: reading and subscribing to an engine's readout and its ripple (so the
  dual-mass flywheel is visible to addons), registering a crank-line part (a flywheel of an addon's own, through data), and a
  display source (the data-defined flywheel moved to 2.1 and is already API 1.2: `PartBlocks.flywheel`). Each is a new name in `compat/api-surface.txt` and `compat/script-surface.txt` and a bump of `ApiVersion.MINOR`.
- **A second example addon** in `examples/`, this time of a part that is not a cylinder (a flywheel or a crank-line part), to prove
  the same route for a second kind of block.
- **Fuel supply, a shared combustion model and animation for addon sources** (author, 2026-11-26): see "An addon's own engine type"
  below.
- **Forge Energy input for engines** and **WTHIT / The One Probe**, both listed as "not done" in the 2.0 record. Each gets a row in
  [COMPAT.md](COMPAT.md) and the compatibility matrix, and is called supported only once its row is green.
- **The next Create.** Move the supported range when Create and Aeronautics allow (2.0.x settles whether they do now); each Create
  version in range is built and tested against (rule 7), and if two cannot sit side by side the release says so.
- **Pack tools**, as asked for: check [PACKS.md](PACKS.md) against what pack makers ask for in the feedback channel (the
  `triage-feedback` skill reads it) before choosing anything here. Nothing is built from a guess.

### An addon's own engine type: fuel, combustion and animation (author, 2026-11-26; proposed)

**Since (2026-11-29):** API 1.4 does not carry any of the three yet. It added the stress rating, and the opposed-piston example
addon supplies its own gas, timing, burning and fuel tank, so "Nothing is built" below still holds for what was asked.

**Asked for by the author on 2026-11-26**, after asking whether the addon API could support an opposed-piston engine. **All three are
wanted. Nothing is built; the shapes below are a first design.** Today an addon can put such an engine on the crank as a `TorqueSource`
([ADDONS.md](ADDONS.md)), but has to supply the rest itself. This was found by reading the API and the engine code, not by building one.

- **Fuel supply.** A source can draw from the engine's shared fuel gallery (the fuel piped into any head) and learns which fuel it is
  and how much it was really given. Today `fuelUsedLastStep()` only adds to the reported fuel rate, and the gallery feeds only the
  mod's own cylinders and turbo anti-lag. To settle: how an engine made only of addon parts is fuelled, since it has none of the
  mod's heads.
- **A shared combustion model.** A source gets this mod's gas, ignition and burn behaviour and supplies only its own geometry (volume
  against crank angle, and when its valves or ports open). Fuels, pack fuel data, boost, intercooling, cold starts and pre-ignition
  then behave as they do in a cylinder. Today that code (`CylinderModel`, `Combustion`) is internal. The public surface has to be
  small enough to keep frozen, with the internals behind it free to change. It must handle two pistons sharing one chamber and a
  cycle that repeats every 360 degrees; the mod itself still adds no two-stroke.
- **Animation.** A client can read an engine's crank angle and direction, in step with the engine, so an addon's own pistons and
  linkages move with the shaft, including a phase lead between two cranks. Today `EngineView` gives only RPM and there is no client
  angle in the API. The addon still supplies its models and renderer.

**Rules for the work:** each is an addition in a new API minor, with `ApiVersion.MINOR` raised and the new names recorded in
`compat/api-surface.txt`; nothing allocates in `advance`; and opening up the combustion code is a behaviour-preserving refactor, so
`compat/behaviour.txt` and `compat/trajectories.txt` stay untouched.

**Proof:** an example addon with an opposed-piston engine built on all three, using only the public API, with GameTests that it starts,
runs, burns fuel from the supply and stalls without it. Its animation is checked in game. Whether this is the second example addon
above or a third is open. The same work should check what else an engine made only of addon sources lacks (status and cylinder
counts, sound, knock, wear, readouts); none of those was checked, and they are not part of this request.

### Create: Petrochem and Create: Pocket Sized (author, 2026-11-27; both test rows built)

**Asked for by the author on 2026-11-27: plan support for both.** What follows about the two mods was read from their public pages and
source on that date; nothing was built, loaded or run with either. Each is called supported only once its row in
[COMPAT.md](COMPAT.md) is green.

**[Create: Petrochem](https://modrinth.com/mod/create-petrochem)** (`petrochem`, 1.3.3, NeoForge 1.21.1, source read from its
`1.21.1/dev` branch, which may be ahead of the release; built against Create 6.0.10-280 and NeoForge 21.1.230, its minimum
NeoForge not read). An oil chain with its own diesel and gasoline engines and a turbine.

- **Expected to work with no code:** it tags `petrochem:gasoline`, `petrochem:diesel` and `petrochem:kerosene` as `c:gasoline`,
  `c:diesel` and `c:kerosene`, so they should burn here. Its diesel engine takes `c:diesel` and its gasoline engine `c:gasoline` and
  `c:kerosene`, so ours should run them.
- **Not fuels here:** crude (`petrochem:petroleum`), fuel oil, LPG, and light and heavy naphtha. Its naphthas are not tagged
  `c:naphtha`. Proposed: leave all of them that way, as with TFMG's crude, heavy oil and LPG; they are its intermediates and its
  turbine fuel.
- **Work:** a `runGameTestServerPetrochem` row like the TFMG one (still and flowing forms of the three burn as tagged, the others do
  not, a shared tank takes both mods' diesel the way pipes allow), then one pass in a world: pipe its products into a head, and
  ours into its engines. Check the log and recipes with both loaded (its basins make gasoline and lubricant; ours make fuels too),
  JEI or EMI, and that its fuel tags reach flowing fluids. Its sulfuric acid is in `minecraft:lava`; check what a spill beside fuel
  does. Then the listing, README and COMPAT.md lines.
- **Status (2026-11-27):** the test row is built and green ([COMPAT.md](COMPAT.md) has what ran). It needs NeoForge 21.1.230.
  The author approved ignoring, in that row only, the errors from the 16 recipes Petrochem's jar cannot load; the 2.5.0 release
  record lists it under Exceptions. The lubricant tag is built. The world pass is open, and the listing's "Works with" list and the
  README claim no Petrochem support yet.
- **Decided (author, 2026-11-27):** (a) `petrochem:lubricant` oils an engine at full strength, through the new additive
  `create_engines:lubricants` tag. It is not engine oil: an exchange burns it off, so it cannot be recycled into engine oil. (b) The
  refining column does **not** take `c:diesel`; it keeps taking only this mod's fluids. (c) Pumped crude feeding engines without the
  bio chain's cost is accepted, as for TFMG; packs can retune the fuel data.

**[Create: Pocket Sized](https://modrinth.com/mod/create-pocket-sized)** (`pocket`, 0.32.0, alpha, NeoForge 1.21.1,
[source](https://github.com/misterblusky9/pocket)). Scales Aeronautics' moving structures from 1/32x to 8x through its bundled
library Pym, and carries the tiny ones as items, between dimensions too. This is mostly Aeronautics support under new conditions.

- **What its mod file requires:** NeoForge 21.1.247 or newer, Create 6.0.10, Sable 2.0.x, Aeronautics and Simulated 1.3.3, Pehkui
  3.8.3 or newer. This build is on NeoForge 21.1.228 and its Aeronautics row pins 1.3.2. The row therefore needs newer versions,
  set in a private copy; whether to move the build is decided after that run. The Aeronautics row is also red as last recorded
  (COMPAT.md), and comes first.
- **Its licence** is PolyForm Shield (code) and all rights reserved (assets). Proposed: no code or assets copied and nothing
  bundled. If scale is needed, compile against Pym's public API (`Pym.scale().at(level, pos)`) from one bridge class, as
  `SableBridge` does, loaded only with the mod there.
- **Saves, the main risk:** the crankshaft, battery, starter, sump and supercharger save their primary's absolute position. In the
  files read, nothing in Pocket Sized or Pym rewrites positions inside block entity data when a structure is pocketed and put down
  elsewhere; the class likely to move them was not read, nor was Sable's. The engine may simply find itself again on its next
  scan. Test it before changing anything: pocket and place a running engine (multi-bank, coupled cranks, turbo, battery and
  starter, wear mode on), across a restart and a dimension; fuel, parts, wear, charge, paint and gears must survive, nothing may
  be duplicated, and no engine may bind to a block at its old position.
- **Look:** at 1/32, 1 and 8x, with Flywheel on and off: moving parts (our visuals and renderers; Pym scales Flywheel through its
  internals), particles (Pym scales those from block entities; our other emitters are untested), outlines, goggles, Ponder
  unaffected.
- **Sound:** no sound scaling was found in the parts of Pym that were read, so a pocket-sized V8 is expected to be full volume. Our
  distances, walls and room are worked out from world positions and need checking at both ends. Proposed: first listen, then decide
  whether volume and range (not pitch) follow scale, client-side.
- **World contact:** one block of a 1/32 structure shares a world cell with many others, and one at 8x covers many cells. Check
  intake and exhaust under water, fuel fire from flames and spills, pollution, thin air and the radiator's moving airflow. An exhaust
  now acts on the one world cell at its mouth, whatever its size.
- **Open for the author:** should output, fuel use, wear or pollution scale with size? Recommended: no. The engine's numbers stay
  those of the build, and how thrust and mass scale is Pocket Sized's design. Anything else changes existing behaviour.
- **Claim:** while it is alpha, say "tested with 0.32.0", not "supported", and name the versions.

**Progress (2026-11-28).** Steps 2 and 3 were started. The 1.3.3 row is not green ([COMPAT.md](COMPAT.md)). Pym's source shows
that moving a structure to another plot rewrites only each block entity's own position. `PocketPlaceGameTests` moves a running
one-cylinder engine that way, with and without a new engine built where it was: it runs, and the crankshaft positions its blocks send clients are the new
place. The test leaves out Create's own saved rotation links: kept, even a plain Create motor and shafts stayed disconnected,
and the engine's primary crankshaft was destroyed. Whether Pocket Sized meets that has not been tried. Pocket Sized itself has
not been loaded, and the test covers none of banks, turbos, batteries beyond the test engine, wear, paint or a dimension change.

**Progress (2026-11-29).** The Pocket Sized row is built (`runGameTestServerPocket`; [COMPAT.md](COMPAT.md) has what ran and
what it found). Pocket Sized does meet the stale rotation links: a drive train that was turning comes apart when it is placed
on another plot, with plain Create blocks too, so it is not this mod's to mend. Writing the row found a bug that was this
mod's: parts were copied whenever a contraption or a moving structure took an engine. It is fixed. Open for the author: whether
to report the links to Pocket Sized's author, and what the listing may say (it claims nothing yet). Steps 2 (the Aeronautics row
turned green on 1.3.3) and 4 (look and listen) are still open.

**Order:** (1) the Petrochem row and lubricant decision, small and independent. (2) Aeronautics 1.3.3 on NeoForge 21.1.247 in a
private copy, turning its own row green. (3) The Pocket Sized row: the pocket-and-place GameTests if its API can drive them
(`Detached`; not yet checked), otherwise a hands-on list for the author. (4) Look and listen, then fix what that shows.

### Piston variants: high and low compression (author, 2026-11-23; proposed)

**Chosen by the author on 2026-11-23, from a list of end-game power ideas, and placed in 2.3 (not 2.1) by the author the same day; moved to 2.4 on 2026-11-24 when 2.3 became the wear release (now 2.5). Nothing is built; the details below are a first design.**
The end-game power path is one chain (air, boost, fuel, oil), so more power today means a longer chain. This adds a choice instead:
two piston variants that trade naturally aspirated (NA) output against boost headroom.

- **High-compression pistons:** more efficiency and NA torque, a smaller pre-ignition margin under boost. Paired with ethanol (which
  resists pre-ignition) this is the end-game NA build.
- **Low-compression pistons:** less NA output, a higher boost ceiling, and gasoline becomes a workable boosted fuel. This is the
  twin-turbo build.
- **The stock piston is today's numbers.** Both variants are new items, so no 2.0 factory changes (rule: no existing number moves
  in 2.x). They are items, not a dial (rule 3).

**What already exists to build on:** pre-ignition is already modelled. `Combustion` loses a share of the burn
(`FuelSpec.preignitionLoss`, capped at `PREIGNITION_MAX_LOSS`) when boost heats the charge past the fuel's autoignition point, and
only on an engine with a plug fitted. Compression ratio most plausibly acts on the same charge temperature (`compressionTemp`), so
the variants shift one existing quantity and add no new failure mode. Not yet checked in the code: where the charge temperature is
computed, and whether a per-cylinder compression factor fits there without touching the guarded baselines.

**Decided by the author on 2026-11-23 (all four proposals below accepted as written); the checks that remain are in the code:**
1. **How a piston is fitted.** Look at how precision parts are fitted today and follow it, so the player learns one gesture.
2. **Compression-ignition engines.** Diesel, kerosene and plant oil are lit by the heat of compression, with a pilot shot for the
   hard-to-light fuels. A compression ratio that changes that heat changes how easily they light. High compression helping them is a
   plain gain; low compression making them harder to light would be a new way to lose, so the proposal is that **low compression has no
   effect on a compression-lit engine's lighting** and only high compression gives it a bonus. Accepted.
3. **Which engines.** Piston engines only. Rotor housings and steam engines have no piston to swap and are left out (rotors get
   their own variants, see "Rotary depth" below).
4. **The numbers.** Measured by dyno and shown to the author as a table before anything is written in (`BoostParityTest` style), as
   methanol and the boost classes were. No number is guessed.

**Built like the rest of 2.x:** goggles show a cylinder's piston and the pre-ignition margin it leaves, the item tooltips state the
trade, lang, a Ponder page that sits next to "Choosing a fuel", config through `Tuning`, a blueprint round-trip (a blueprint of an
engine with variant pistons keeps them; a 2.0 blueprint loads unchanged), and a data-map or API route if parts are data.

**Tests (new, unasked as always):** a unit test that the stock piston reproduces today's numbers exactly for every fuel and class,
one that high compression raises NA output and lowers the pre-ignition margin and low compression does the reverse, a property test that no
combination produces a non-finite or negative result, a `ConfigMatrixTest` row, a GameTest for each variant fitted, saved and reloaded,
and a `LegacyWorldGameTests` case showing a 2.0 world runs the same. `pitest` is re-run, since `engine/sim` changes.

**Built 2026-11-27** (author's go-ahead that day, for high and low compression pistons and rotors and for piston rings). What was
built, where it differs from the design above, and what is open:
- Compression pistons are made from a new Forged Piston and keep its inertia, drag and wear life, so the stock to compare against is the
  forged piston. Compression 1.2 and 0.8 (`part_effects` files `high_compression` and `low_compression`). The Dynamometer figures are
  printed by `PistonVariantTest` and summed up in the 2.5.0 changelog in [LISTING.md](LISTING.md). **The numbers are a first pass the
  author has not yet approved.**
- Rotors: a **low** compression rotor was built with the high one, as the author asked; the lightweight and precision rotors and the
  exhaust niche below are not built. A rotor's charge runs too cool to light early at either compression, which would have made high a
  free gain and low a pure loss, so the two carry their boost trade directly (`HIGH_ROTOR_EARLY_LOSS`, `LOW_ROTOR_BOOST_GAIN`). The
  stock rotor is unchanged.
- Piston rings (designed nowhere before this): an item, up to three on a fitted piston, each 1% more heat from a burn (about 1.3% power
  on the Dynamometer). No wear. Not on rotors.
- Open: nothing seen in game (models in a cylinder, the Ponder scene, goggle lines). A Bank Builder fits standard and forged pistons
  only, and no rings. `pitest` was re-run and is at its limit, unchanged.

**High compression piston retuned 2026-11-27** (author's request that day: more drag at low speed where it is harder to crank,
and more of a bonus over the forged piston once going; this replaces "keeps its drag" above for that piston). It has
`HIGH_COMPRESSION_CRANK_DRAG` = 0.15 of extra drag torque per cylinder at a standstill, gone by 96 RPM, and `friction_viscous`
0.65. Rotors and the low compression piston are unchanged. The figures are in the 2.5.0 changelog. First pass, not yet approved
or tried in game.

### Rotary depth: rotor variants and an exhaust niche (author, 2026-11-23; proposed)

**The author accepted these on 2026-11-23, from a list of rotary ideas; nothing is built.** (Port variants, the first idea on that
list, were not taken. Apex seals are under Wear mode below, the Timing Tool for rotors and the weight check are in 2.1 "Around it",
and the rotary's sound and look are under "Look, sound and performance" at the end of 2.5.) A rotary today is one block with one set of numbers: a Rotor Housing on the crank line,
three ported chambers, spark only, with its rotor fitted by hand and its port timing in `cam_profiles/rotary.json`.

- **Rotor variants.** The counterpart to the piston variants above, and built on the same compression factor so the work is done
  once. A **lightweight rotor** has less inertia: a higher redline and quicker response. A **high-compression rotor** gives more NA
  power and less boost headroom, using the pre-ignition model the pistons use. The stock rotor stays today's numbers. New items, a
  fitted choice and not a dial (rule 3), and pistons' rule on compression-lit engines is moot here: a ported chamber never
  compression-ignites, so a rotary has no compression-lit case to protect.
- **Precision rotor** (author, 2026-11-24; proposed). The rotary's counterpart to the forged piston, so a rotor has a precision grade as
  a cylinder does. A machined rotor with ground apex and side seals: **lighter and with less drag**, the forged piston's two gains
  (`PRECISION_PISTON_INERTIA`, `_STATIC`, `_VISCOUS`), and no change to compression, so it never touches the pre-ignition margin. It is
  fitted the way a forged piston is (the same gesture, rule: one way to fit a part): a new item, a second state property beside
  `HAS_ROTOR` on the housing (as `FINE_INJECTOR` sits beside `HAS_INJECTOR`), a `Slot` in `RotorHousingBlock.PARTS`, and a precision
  bit in `PrecisionParts` that `rotarySpec` reads next to the injector. Built in the same pass as the lightweight and high-compression
  rotors, since all three are one slot with a grade. **Recipe:** one precision mechanism and brass sheets, dearer than the plain rotor
  and cheaper than a precision cylinder, checked against the other precision recipes so a rotary stays below a precision piston engine.
  **Not guessed:** the three scales are measured on the dyno and shown to the author as a table first (`BoostParityTest` style); and
  whether it stacks with the lightweight rotor or replaces it (a housing holds one rotor, so the proposal is that it replaces it:
  the precision rotor is the lightweight rotor's finished form and the two are not both offered, which the author decides). The
  stock rotor stays today's numbers exactly. **Tests:** the stock rotor is unchanged in `RotaryEngineTest`, the precision rotor
  lowers inertia and drag and moves nothing else, the blueprint keeps it, a schematic prices it, goggles name it, and it is
  saved and reloaded.
- **Exhaust energy niche.** A rotary dumps a lot of hot exhaust, so on a rotary a turbo spools faster and a heat exchanger yields
  more. **Constraint:** the existing housing's numbers are guarded, so the niche rides on the new rotor items, or on new
  `part_stats` keys for `create_engines:rotor_housing` whose defaults are today's values. Making every existing housing hotter would
  move existing builds, so it is a 3.0 candidate. The turbo and exchanger numbers are measured by dyno and shown to the author as a
  table first (`BoostParityTest` style); none is guessed.

**Built like the rest of 2.x:** goggles show the fitted rotor and what it changes, item tooltips state the trade, lang, a Ponder
mention on the rotary page, blueprint round-trip for the fitted rotor (a 2.0 blueprint loads unchanged), config through `Tuning`.
**Tests (new, unasked as always):** the stock rotor reproduces today's numbers exactly (`RotaryEngineTest`'s balance pins stay put),
each variant moves the quantity it says and no other, a property test for finite and non-negative results, a `ConfigMatrixTest`
row, a GameTest for each rotor fitted, saved and reloaded, a `LegacyWorldGameTests` case with a 2.0 rotary, and `pitest` re-run
since `engine/sim` changes.

**Built 2026-11-28** (author: "start the new rotary stuff"). Author's answers that day: both the lightweight and the precision
rotor are offered, and every rotor but the stock one gets the exhaust niche. First-pass figures the author has not approved: the
lightweight rotor has the forged piston's inertia scale, the precision rotor all three of its scales, and the exhaust niche is
15% more turbine and exchanger heat (`ROTOR_EXHAUST_ENERGY`). `RotorVariantTest` prints the Dynamometer table; the changelog in
[LISTING.md](LISTING.md) sums it up. Apex seals wear on a precision rotor as on any other. Open: the figures, recipes and
anything seen in game.

### Polluted intake air (author, 2026-11-23; opt-in)

Suggested by SilverThorn on Discord ("pollution of the realms chunk pollution effecting engine air", marked "not needed but could
be cool"); the author accepted it for 2.3 (now 2.5). Today the Pollution of the Realms compat only writes: engines put carbon and sulfur into
the air and nothing is read back into an engine. This is the other direction. **Opt-in only: a config switch, off by default**, so
no existing build or world changes (rule 1), and nothing is read without the pollution mod installed.

- **The idea:** the carbon and sulfur held by the air an engine breathes lower the quality of its intake, so an engine in a heavily
  polluted area loses some air and so some power, and a clean area behaves as today. The engine's own exhaust can then foul its own
  air in a closed workshop, which is a reason to vent it away or to place an intake in clean air.
- **Reuses the area read** the outlet cap already does (the 7 by 7 by 7 cube, `PollutionProbe`), taken at the intake, not the
  chunk total the pollution mod counts.
- **Still to settle** (author): how much power the worst air costs and what scale of gas counts as "worst" (set against
  `pollutionAreaCap` so one number is not two); whether carbon and sulfur act differently; the goggle line that shows intake quality; and the cost of the probe on the tick
  (read once a second, cached, never every step, with a soak test like the other tick paths). Tests: off means identical to
  today (`compat/behaviour.txt` untouched), the loss is monotonic in pollution and bounded, the mod absent changes nothing.
- **Air filter** (author, 2026-11-23: for Pollution of the Realms packs only). A new intake part that cleans the air an engine
  breathes, so a player can answer polluted air with a part, not only by venting. **It is meant for packs with the pollution mod, so
  it is only obtainable and only does anything there.** Do this without making the block's ID depend on the mod: a block registered
  only when another mod is present vanishes from a world when that mod is removed, which breaks the compatibility promise (no
  removed IDs, saved data kept). So the filter is always registered, but its recipe and its creative-tab entry are gated on the
  pollution mod being loaded (a recipe condition, as other compat items do), and with the mod absent or the intake switch off a
  placed one is a plain inert block that loses nothing. How well it cleans, whether it clogs and is replaced (which would be wear,
  so only with the wear mode on) are still to settle. **Recipe (author):** it uses wool or paper, and charcoal or coal (a filter
  medium and a carbon bed); the rest is copper or copper sheets, as for the other intake parts (author). The exact shape and counts are still to settle, and are
  checked against the other intake recipes so the filter is not cheaper or dearer than they are. Needs tests that it is inert and unobtainable without the
  mod, that the part and its saved data survive the mod being removed, and a Ponder page and goggle line.

**Built 2026-11-27** (the author's go-ahead that day to start the air filter): polluted intake air (`compat.pollutedIntake`, off by
default) and the Air Filter. Settled as a first pass the author has not yet approved: the dirtiest air costs 8% of air density
(`IntakeAir.MAX_LOSS`), reached at `pollutionAreaCap` steps or 150 with no cap; carbon and sulfur count the same; a filter in
series leaves 20% of the loss and one the air can go round 60%; no clogging; the recipe is four copper sheets, two wool or paper
and one coal or charcoal. The mouth is read as the outlet cap reads it, cached for 3 seconds. The tests use a stand-in for the
reading. The GameTests pass with the pollution mod loaded too, but none of them has an engine breathe gas that the mod itself put
there. Open: that, and anything seen in game. For the v2.5.0 record: `creativeTabListsEachItemOnce` now expects the Air Filter to be
absent without the pollution mod, as this design asks.

### W layout for the Bank Builder (author, 2026-11-24; proposed)

A fourth layout beside inline, vee and flat: **W**, three banks on one crank line (a W12, or a W24 of eight throws with three
cylinders each). Additive: a new `Layout` value appended after `FLAT` (check first how the `Layout` tag is stored, so a builder
saved on 2.x keeps its layout), so no existing build changes (rule 1).

- **Shape.** On the block grid a throw has four faces a quarter turn apart, so the W is three of them in a row: the clicked face
  and the two beside it (bores at 0, 90 and 180 degrees, like a flat with a vee's third bank). `faces` returns three, `camOffsets`
  gives one cam line in each of the two valleys (or one line per bank, decided with the author), and the preview, the missing-parts
  list and the blueprint build all read the same list, so they stay in step.
- **Firing, worked out (the author asked whether a W24 can fire evenly).** Not with every throw carrying all three banks. Fire
  angles are `bore - throw` modulo 360, with the revolution free per cylinder. A 24-cylinder even order needs one firing every 30
  degrees, which is 12 points modulo 360, each used twice. Bores 0, 90 and 180 are multiples of 30, so the lattice is reachable,
  but a throw's three cylinders always land in the same one of three residue classes (the multiples of 90 apart) and take three of
  that class's four points. Each class needs eight cylinders, and eight is not a multiple of three, so eight three-cylinder throws
  cannot do it, whatever the throw angles. The same counting rules out an even W12 on four throws (a 90 degree bank cannot sit on a
  60 degree lattice), which matches the existing "a 90 degree V12 cannot be even" test.
  What does work: **nine throws** with one two-cylinder throw per residue class (a bank left out of three of the throws, which is a
  stepped W, as real staggered W engines are), and a **four-bank X** of six throws with four cylinders each. The planner needs no
  change to find either, since it already searches throw angles and revolutions for any cylinder list; the work is the layout
  and a test per shape.
- **Tests (new with the feature).** `FiringPlannerTest`: the eight-throw W24 is as close as it gets and not `even()` (pin the
  deviation, so a planner change that improves it is noticed), the nine-throw stepped W24 is even, and the X24 is even. Builder
  tests: three faces, the cam offsets, a W built in each facing, blocked and missing parts counted, and a blueprint round trip.
  A Ponder step on the Bank Builder page and the firing-order page saying which W shapes fire evenly and which do not, with the
  arithmetic left to the tooltip.
- **For the author:** whether the W builds the stepped nine-throw form by default (even, but uneven-looking) or the plain
  eight-throw form (tidy, not even), and whether to offer the X at the same time. Default to the stepped form if there is no say.
- **Built 2026-11-25 (author's answers that day: the plain W, one cam line per valley, and the X too).** `Layout` gains `W`
  and `X`, appended after `FLAT`; the tag is saved as the ordinal, so a 2.x builder keeps its layout, and the cycle runs
  inline, vee, flat, W, X before the grade changes. A W builds the clicked face and both beside it on every throw (no
  stepped form: a player leaves the bank off three throws by hand), with a cam line in each of its two valleys; an X
  builds all four faces with a line in each of its four valleys. Measured with one lobe per cylinder: the eight-throw W24
  is 15 degrees off even at best and the four-throw W12 30 (both pinned), the nine-throw stepped W24 and the six-throw X24
  are even. Tests: `FiringPlannerTest` (those four) and `BankLayoutGameTests` (layout order, faces and valleys in every
  facing, each built from every face, every cylinder finds a lobe and scans as one engine, blocked and missing counted, a
  W blueprint round trip). The Ponder step went on the Bank Builder page only, not the firing-order page. Not yet seen in
  game, and the changelog line is owed when the release that carries it is prepared.

### Crank types: light, standard and heavy-duty, with balanced versions (author, 2026-11-27; proposed)

Suggested by SilverThorn on Discord; the author asked for it to go on the roadmap on 2026-11-27. Nothing is built or designed
beyond the idea.

- **The idea:** crank types, as there are connecting rod types. A **lightweight crank** spins up easier and much faster but does
  not take high loads well; the **standard crank** is the balance of the two; a **heavy-duty crank** is harder to spin up but
  takes very heavy loads.
- **Balanced versions (maybe):** a second tier of all three that also smooths speed ripple, somewhat as a flywheel does, by an
  amount that depends on the type, the heavy one coming closest to the Cast Flywheel.
- **Additive:** the standard crank is today's crankshaft with today's numbers (rule 1). The others are new items or blocks.
- **Proposed from the rods' precedent** (2.4, "The wear overhaul, part 2"): the difference in inertia and top speed applies in
  both modes, and any damage from load only with the wear mode on, since the default game gets no new failure modes.
- **Still to settle** (author): whether a type is a part fitted to the crankshaft or a block of its own; whether the balanced
  tier is in; what "does not handle high loads" means with the wear mode off, if anything; how the types combine along a line
  with several throws; how a balanced crank stays distinct from the Cast and Dual-Mass flywheels; recipes and progression.
- **Tests (new with the feature):** existing engines unchanged (`compat/behaviour.txt` and `compat/trajectories.txt`
  untouched), dyno figures shown to the author before any number is fixed, ripple measured for each balanced type against the
  Cast Flywheel, blueprint round trip, save and reload, and `pitest` re-run since `engine/sim` changes.

**Built 2026-11-28, first part** (author's answers that day: new blocks, balanced versions later, and a light throw's weakness
is flex plus wear). Lightweight and heavy-duty crank throws with their inertia and flex weights; the figures are a first pass
the author has not approved (`CrankType`). **Still to build:** a lightweight throw wearing and breaking under load with the wear
mode on, with its repair, damage look and readouts. Not seen in game.

**Later the same day:** the author dropped wear for crank throws, so nothing above is still to build for it, and asked that each
throw have its niche. The lightweight and heavy-duty throws now also change each cylinder's friction, and `CrankNicheTest`
holds each type to being the best somewhere. The figures are still unapproved.

### Look, sound and performance (was 2.4 Paint and Polish; merged into 2.3 by the author on 2026-11-23, then moved with the rest to 2.4 on 2026-11-24, and to 2.5 on 2026-11-25)

**The sound parts below (the Sound bullet, and the sound half of Rotary sound and look) moved to 2.4's sound rework** (author,
2026-11-25). The rotary's look stays here.

Held until 2.0.x has looked at what 2.0 added. Contents are whatever that pass finds, plus these, each only if a profile or an eye
asks for it:

- **Sound.** Retune what the 2.0.x listen finds (headphone filter numbers, methanol, kerosene, the turbo jet), and the voice cap
  and out-of-earshot pause from the optimization list. The 1.2.0 out-of-memory fix is still the standard to hold.
- **Rotary sound and look** (author, 2026-11-23; check first). A rotary should not sound like a piston engine: no valvetrain, a
  smooth rising note at high RPM, a burble at idle, flame at the exhaust. Check what the Rotor Housing already does in the engine
  note, the stack flame and the particles, and build only the gap. The 1.2.0 sound-thread out-of-memory fix is the standard to hold,
  and anything heard is the author's to tune by ear. Cosmetic: no rating changes.
- **Render.** Animation level of detail and batching, only with a client profile that shows a cost (the 2.0 profile found none, so
  nothing is built on speculation). Flywheel off, Sodium and Aeronautics rows stay green.
- **Cosmetics.** More casing variants and dye options in the dress-parts line, and the dual-mass flywheel in each casing style if
  2.1 did not already. Cosmetic parts never change a rating (rule 4).
- **Blueprints.** Whatever the dual-mass flywheel and the 2.x parts show the format missing; a blueprint saved on 2.0 must keep
  loading (the format is part of the promise).

### Displacement noise: the air the pistons move (author, 2026-11-27; first version in)

**From a comment on the mod:** "if I were you, I would look into using noise to create displacement audio". The reading used here is
ours and has not been confirmed with the commenter: a continuous layer of noise that stands for the air each cylinder pushes out and
draws in, shaped by the crank angle.

**Status (author, 2026-11-28): at least rudimentarily built**, as part of the sound work rather than from the sample step below.
`NoteFlow` sends a rush of gas down each outlet's pipe with each firing; `NoteStrokes` places the exhaust and intake strokes
on the crank angle, and `NoteBed` voices them between the firings of a slow engine (all of it up to 9 firings a second, none
from 24). Short of the idea below, from reading those three files: the stroke noise does not go through the outlet's pipe, and
it is gone at speed. Whether to take it further is open.

**What the note did before that** (read from `EngineNoteSynth`, `NoteUndertone` and `tools/engine_grains.py` on 2026-11-27; the other sound
files were not checked). Noise is already in the short firing grains (the rush of gas in the blow-down, the crack, the diesel's knock)
and in a quiet mechanical bed that swells twice a turn. None of those files has a stream that follows each cylinder's intake and
exhaust strokes, and a cranking or coasting engine is voiced mostly by weaker firings.

**The idea.**

- Loudness follows how fast the gas moves through the valve, from the piston's speed over the stroke and the firing order.
- The noise gets brighter as the flow gets faster (engine speed, throttle).
- It goes through the outlet's modelled pipe, so the exhaust run colours it. One noise source for each outlet, shaped by the
  combined flow of its cylinders, rather than one for each cylinder.
- Exhaust first. Intake noise only if the exhaust layer is worth keeping.

**Where it should matter most (expected, not heard):** cranking, coasting and low speed with the throttle open, and the gaps between
firings.

**First step: a sample, before the mod changes.** The same engine rendered offline with and without the layer at cranking, idle, high
load and coasting, for the author to judge by ear. The idea is dropped if it does not clearly help.

**Rules if it is built.** Client-side sound only: no rating, sim number or saved key moves. It changes how existing builds sound, so it
needs the author's say-so after hearing the sample. The sound thread stays within its budget (under 4% of one core with the voice
cap's worth of voices and banks), measured, with little room to spare at the last soak. Tests: the layer rises and falls at each
cylinder's crank angle, output stays finite and within level, and a stopped engine is silent.

**Risks.** Too much reads as static or wind, and at high speed the pulses may run together into a steady hiss.

### Doppler on moving engines (author, 2026-11-29; planned, not built)

**Picked by the author on 2026-11-29 from a list of new ideas, for 2.5.0.**

**Built 2026-11-29, not heard in game.** As below, with two differences found while building: the shift comes from how fast the
distance between the engine and the listener changes, not from two velocities, so a player riding the craft hears no shift
whatever Sable does to their position; and under 3 blocks a second nothing moves, so a walk or a jittery position never warbles.
Sable already shifts the sounds it carries, about 1 percent at 50 blocks a second; ours comes on top. The shared room voice and
one-off sounds are not shifted. The note's clock and aim follow the shift, so it stays in time with its flames. Details in
[DESIGN.md](DESIGN.md), "Doppler and the close-range rumble".

- **What it is.** An engine's note, its bangs and its blower sounds rise in pitch as the engine comes toward the listener and fall
  as it goes away: an Aeronautics craft flying past rises and then drops. The listener's own movement counts too (flying with an
  elytra past an engine that stands still).
- **Client-side sound only.** No rating, sim number or saved key moves. Without Sable nothing moves but the listener, so a player
  standing beside a standing engine hears no change.
- **Velocities.** The engine's from the Sable structure it is on, at the engine's position. The listener's from the camera
  entity. Both are smoothed, so a jittery position never makes the note warble, and the shift is limited (a first figure: a fifth
  either way), so a teleport or a structure jumping a chunk never squeals.
- **Other sound mods.** Check that the shift reaches the speaker with Sound Physics loaded, which takes over walls and rooms
  ("Walls and echo removed").
- **Budget.** One multiplier for each voice. Measured on the sound bench, within the 4% sound-thread budget.
- **It changes how existing builds sound** when they move. The author asked for it; it goes under Exceptions in the
  [v2.5.0 record](releases/v2.5.0.md) when built.

**Tests:** a pure function of the two velocities and the line between them (coming closer raises the pitch, going away lowers
it, passing side-on and with nothing moving leaves it at exactly 1, limited and finite for a NaN or huge velocity), and the
smoothing (a single-tick jump moves the pitch by no more than its limit).

### A very subtle close-range rumble (author, 2026-11-29; planned, not built)

**Picked by the author on 2026-11-29 for 2.5.0, "but very subtle".** Very subtle is the bar it is held to.

**Built 2026-11-29, not seen in game**, as below: at most 0.12 degrees of roll (and 0.4 of that in pitch), full within 1.5 blocks
and gone by 6, the client setting `effects.cameraRumble`. Every crankshaft of an engine reports how near the player is, so a long
engine is felt along its whole length. The figures are first guesses for the author to tune by eye.

- **What it is.** Standing next to a big engine under load, the camera shakes very slightly. "Big" means displacement and slow
  firing: a large slow diesel is the one you feel, and a small fast engine is not felt at all. It grows with load and with how
  rough the engine runs, fades over a few blocks (a first figure: gone by six) and is gone when the engine stops.
- **How subtle.** A first figure of a fraction of a degree at the most, at the most at point-blank range. The author tunes it by
  eye before it ships.
- **Several engines do not add up.** The strongest one near the player counts, so a hall of engines shakes no more than its
  biggest.
- **Accessibility.** It is scaled by vanilla's Distortion Effects slider (at 0 there is none) and has a client setting to turn it
  off.
- **Client-side only.** No rating, sim number or saved key. It never moves the player's aim in a way that matters. Worked out once
  a client tick from the engines the effects code already tracks, with no new scan of the world.
- **It changes how existing builds look** close up. The author asked for it; it goes under Exceptions in the
  [v2.5.0 record](releases/v2.5.0.md) when built.

**Tests:** a pure function of distance, size, load and roughness (zero past its range, zero with the engine stopped, zero with
Distortion Effects at 0 or the setting off, the strongest engine and not the sum, never above its limit, finite for any input).

### Looking like Create: a texture rework and some models (author, 2026-11-25; moved from 2.4 to 2.5 on 2026-11-26)

**Why.** Many players say the mod does not fit Create to look at: its blocks stand out in a Create factory instead of reading as
part of one. Rule 5 ("it looks like Create") is the standard, and today's art misses it often enough that players notice. This is
a pass over the art as a whole, not a block at a time.

**The author added on 2026-11-27:** much of the complaint is that the blocks are over-modelled. The pass takes geometry away (slivers,
stacked bands, bead rings, tiny bolts, ridges) and leaves detail to the textures. Each part must still read as what it is, and
neither model nor texture may look AI-generated (patterns are shaded and varied by hand, not ruled evenly).

**Batch 1, intake and exhaust (2026-11-27).** Redrawn and approved by the author the same day for committing, from preview renders;
not yet seen in game. It goes under Exceptions in the v2.5.0 release record. The air intake's outline grew with its neck.

**First, find out exactly what is wrong.** Nothing is redrawn from a guess. The audit and its worst-first list (2026-11-28) are in [ART-AUDIT.md](ART-AUDIT.md).

- Collect the complaints: what players name (which blocks, what about them: colour, shape, detail, scale), with the
  `triage-feedback` skill over the feedback channel, and ask in the channel for screenshots where the reports are vague.
- Audit every block and item side by side with Create's own (`tools/preview_models.py --create-textures`, in the world next to
  Create machines, and on the mod page's pictures), and write one list, worst first: what each misses and whether a texture fixes
  it or the model has to change.

**Textures (the bulk of it).** Built from Create's own wherever one fits: its andesite, brass and copper casings, shafts, cogs,
gauges and trims, used as they are. The mod's own metals keep Create's structure and exact colours (dark outer rim, bright inner rim
lit top and left, broad low-contrast strokes) in `tools/generate_textures.py`. No per-pixel noise, no posterising, no baked shading
(the 2026-11-08 art direction, [DESIGN.md](DESIGN.md) "Art (2026-11-08)"). Connected casing textures keep joining, and the wear
textures (`tools/generate_wear_textures.py`) are redrawn to match the new base.

**Models (some, where a texture cannot fix it).** Only the blocks the audit says read wrong in silhouette. Create's vocabulary: a
casing frame with its kinetic parts showing (a shaft end, a cog, a turning part behind a window), brass or copper trim, chunky
boxes as in `tools/generate_models.py`. No stepped circles, rows of tiny boxes or reconstructed round parts (the rejected
"3D pixel art" pass). A model change keeps the block's ID, blockstate and saved data; a new collision shape also moves its goggles
anchor, Ponder scenes and the smoke screenshots.

**How it is done.**

- A small sample first (two or three blocks, before and after, next to Create's), shown to the author before anything bigger; then
  batches, each approved by the author on a contact sheet before it is merged.
- Cosmetic only: no rating, recipe or behaviour changes (rule 4).
- **When a model changes, its hitbox changes with it** (author, 2026-11-29), in the same commit: the selection outline and
  collision follow the new shape (`PartBoxes`, held to the model by `HitboxFitTest`, or the block's own shape), so nothing you
  can see is unclickable and no empty air is clickable.
- Within 2.x a redrawn model counts as a change to how existing builds look ([CLAUDE.md](../CLAUDE.md), "Genuinely intended
  behaviour changes"): it needs the author's say-so naming the batch, and each batch is listed under Exceptions in the v2.5.0 release record
  with who approved it. Resource packs that retexture this mod will show the old look on reworked blocks; the changelog
  says which blocks changed.
- Afterwards the mod page's pictures (`tools/gallery.py`), the Ponder screenshots and the trailer (`tools/trailer/record.py`) are
  taken again, and [LISTING.md](LISTING.md) and the README follow.

**Tests.** The client audit's missing-texture and missing-model checks and the smoke screenshots cover every changed block; the
generators stay the source of every texture and model they draw (regenerated, never hand-edited), and a block whose art comes from
a generator gets a test that its files match the generator's output where one is cheap.

**Open for the author.**

- Which blocks go first (the audit's worst-first list is the proposal).
- Whether the old look ships as an optional built-in resource pack ("Classic"), so a player who liked it keeps it.

The author queued it in 2.4 on 2026-11-25 and moved it to 2.5 on 2026-11-26. It touches no simulation code.

**Batches approved (for Exceptions in the v2.5.0 release record).** 2026-11-27, by the author: intake and exhaust parts;
and the rotor housing, rotor, ignition coil and injector assist, with the precision head's redraw refused (its bolts stay).
Neither batch has been seen in game.

**Crankshaft and crank throw redrawn 2026-11-28**, approved by the author the same day from preview renders; not yet seen in
game. The main bearing loses its bolts, joint line, oil feeds and thrust collars; each web is an arm and a counterweight with a
plain pin between them.

**Compression parts redrawn 2026-11-28** (author's request that day): the high compression piston has a stepped steel dome, the low
one a dish hollowed inside its own rim (`piston_dome`, `piston_dish` textures), each with one band in red or blue. The rotors carry
the same on their flanks, no longer on the end faces where the eccentric's webs ran through the marks. Approved by the author that day from the preview render; not seen in game.

**Intake pipes repainted 2026-11-28** (author: mostly smooth copper), shapes unchanged: framed flanges with rivets, a jointed
tube, framed junctions and tee collars on the intake manifold and the throttle and MAF sensor arms, and a banded bell on the
air intake (`intake_flange`, `intake_pipe`, `intake_bell` textures). A speckled first pass was refused; the calmer one was
approved by the author that day from preview renders; not seen in game.

**Starter and Heavy Starter redrawn 2026-11-28**, approved by the author that day from preview renders after one round of changes
(the pinion was still over-modelled, the all-brass heavy motor and the copper solenoid looked wrong); outline refitted; not seen
in game.

**Sump simplified 2026-11-28**, approved by the author that day from preview renders after two refused redraws (a casing
deck on a tub, then a stepped oil pan): the old pan with one rib in place of two, no corner studs and no dipstick tube. At
the author's request it also turns to face whoever places it (a new `facing` state, south for pans already placed, ignored
by blueprint comparison). Not seen in game.

**All pistons and rotors redrawn 2026-11-28** (author's request that day), approved by the author that day from preview renders;
not seen in game. Every piston has a crown with two ring grooves over a skirt cut back round the wrist pin, and the fitted
rings now sit higher, in the crown. The rotors have painted end faces (side seal land, ring gear and bore), unframed flanks,
thin dark apex seals and no hub box; the compression rotors carry one flank band each.

**Supercharger and Variable-Drive Supercharger redrawn 2026-12-04** (author's request that day; release record v2.8.0, E8),
from preview renders; not seen in game. A casing frame, flush with the block, with a square window on each side onto a dark
chamber where the rotor turns, and no hoops, flanges or studs. The variable is in brass casing with a copper drive drum set
a pixel into its top; two drafts with the copper meeting the brass flush were refused (no transition between the
materials). The outline is the whole block.

**Oil Filter redrawn 2026-11-28** (author's request that day), approved by the author that day from a preview render; not seen
in game. A spin-on canister: painted red with a cream label, a base plate with its gasket and inlet holes painted on, and no
brass band.

**Batteries and Alternator trimmed 2026-11-29**, approved by the author that day from preview renders after one round (keep the
cells and the charge meter); not seen in game. The Battery, Dry Cell and Large Battery lose the brass band, the hold-down straps
and the stepped terminals: one body, the lid ring with its charge lamps, the top plate with its six cell caps, and two plain
terminals. The Dry Cell's positive terminal is brass. The Alternator loses its cooling slots, corner studs, mounting lugs and
output stud, and its outline loses the lugs with them.

## 2.6 Stop and Go (working title, author, 2026-11-30; first placed as "Nitrous", 2026-11-28)

**Status, 2026-12-06:** shipped as 2.6.0 (2026-12-01): the governor, brakes and throttle response, the test rows, and the audit's fixes. Nitrous went to 2.7 and the baseline translations moved to 2.7 (2026-12-01); the biome air, Power Grid and dry-hull rows went out in 2.5.1.

The author moved nitrous oxide here from 2.5 on 2026-11-28, and on to 2.7 on 2026-12-01. On 2026-11-29 the author picked two more ideas from a list of new
ones, and they are placed here: the **compression brake** and **intake air from the biome**. Two others from the same list are
written down without a place (see "Written down, not placed" after this release). The same day the author also placed a
**Create: Power Grid test row** here, and a compatibility report about **Create: Atmospherics**. On 2026-11-30 the author added
a **Create: Electro Energetics test row**, and the same day a **Create: Atmospherics test row**. On 2026-12-01 the author
added a **Create: Low-Heated test row**.

### Open questions the author answered on 2026-11-30

These settle points the sections below still list as open.

- **Variable Governor:** that is its name; the default range is 60 to 160 RPM (not measured); no droop, it holds the set
  speed. **Recipe:** a Governor, a lever and a brass sheet (not a precision mechanism, since not everything needs one).
- **Compression brake recipe:** a **Brake Rocker** is made first, then the block with a casing. **No upgrade items for the
  brakes**, in place of the tiers or fitted parts mentioned below: one brake, which starts fairly strong. The compression
  brake gets stronger with the engine (size, compression, boost).
- **Speed publishing:** the server option that would publish large networks less often is **dropped**, since it would slow
  the throttle.
- **Exhaust Brake:** a **butterfly valve** (iron sheets and a shaft) is made first, then the block with a casing. On an
  exhaust that serves rotors and pistons it acts only on the rotors.
- **Test rows:** Electro Energetics and Atmospherics **join `compatMatrix` for 2.6** and are supported in that release. The
  Atmospherics row has to be green first; no check is loosened to get there.

### Compression brake: an engine that holds a network back (author, 2026-11-29; proposed)

**Picked by the author on 2026-11-29 from a list of new ideas. Nothing is built; this is a first design.**

- **What it is.** A **Compression Brake** is a new block on a camshaft line, beside the cam lobes. With a redstone signal, and
  the line's fuel cut, it opens the exhaust valves near top dead centre. The air each piston has squeezed escapes instead of
  pushing the piston back down, so the crank takes work out of the network instead of putting it in. Create has nothing that
  brakes rotation, so this fills a real gap.
- **Where it matters.** With its fuel cut, an engine already coasts to a stop within a couple of seconds, and longer with a
  flywheel. With the brake on it stops sooner. On a network that something else keeps turning (a waterwheel bank, a second
  engine, an Aeronautics craft coming down on its propellers), the braked engine is a load on that network.
- **The open part, settled first: how Create lets a block be a load.** In Create a consumer adds stress. It does not slow a
  network, and a network has no momentum of its own. Before any design, read what a crank line does today when another
  source on its network turns it faster than its own engine runs, and build only what fits those rules. The likely shape: the
  braked engine adds a stress impact that rises with speed, and its own coast-down is shorter. No mixin into Create.
- **It brakes only with the fuel cut**, so it can never fight a firing engine. A Rotor Housing has no valves and ignores it.
  The Ponder page and the goggle line say so.
- **Sound.** The brake's bark: a hard staccato from the exhaust at each valve it opens, sent through the outlet's modelled pipe
  like the rest of the note. The Muffler quiets it. Client-side, within the sound thread's budget (4% of a core).
- **No new punishment and no new dial.** Redstone is its only control. Whether that signal is on/off or graded by strength
  is the author's call (the proposal is on/off). Nothing wears, with the wear mode on or off.
- **Existing builds are untouched.** With no brake fitted, nothing changes. `compat/behaviour.txt` and
  `compat/trajectories.txt` are not touched; entries for the brake are appended.

**Decisions needed from the author:** how strong it is (measured as coast-down time and stress taken at a few speeds, and shown
as a table before anything is fixed), on/off or graded redstone, and its recipe.

**Decided by the author on 2026-11-30.** It stays a compression brake (a disc brake with calipers and pads was considered and
not taken). **Redstone is graded:** 0 is no brake, 15 is full. It can be made stronger by tiers or by parts fitted to it in
place, as a gasket is to a head (which of the two is open), and **the lowest tier is already fairly strong**. The recipe
follows the Encased Fan's pattern: an intermediate part is made first, then the block (which part is open).

**Built like the rest of 2.x:** lang, a goggle line (Braking, and the stress it takes), a Ponder page beside the fuel cut, a
recipe, a model from the generator scripts with its outline in `PartBoxes`, casing if the cam line has it, a blueprint round
trip, and a place in the 2.6 trailer.

**Tests:** a pure sim class for the brake's load (zero with the brake off or the fuel on, rising with speed, finite and bounded
for any input), GameTests (a braked engine stops sooner than an unbraked one; with another source driving the network the
brake adds load; the fuel on means no braking; a Rotor Housing ignores it; save and reload; chunk unload), a
`LegacyWorldGameTests` case showing a 2.0 world with a cam line runs the same, and `pitest`, since `engine/sim` changes.

**Built 2026-12-01** on `2.6-stop-and-go` (how it works and the measured strengths: `docs/DESIGN.md`, Compression Brake
and "How hard the brakes are"). It is the design above with these settled while building: the rest of the camshaft takes
the fuel cut and the brake takes its own signal; recipes are two iron sheets and andesite alloy for the Brake Rocker, then
the rocker over an andesite casing. **The strengths wait for the author.** Not seen or heard in game; its trailer shot is
owed.

### Exhaust Brake: stopping and braking rotaries (author, 2026-11-30; planned)

The author asked for a way to stop rotaries as well as brake them. Today the fuel cut works only through a camshaft line,
which a Rotor Housing lacks, a Throttle Body's lowest idle stop is still 5% open, and the compression brake needs valves.
Nothing is built.

- **A new block**, an **Exhaust Brake**: a valve in the exhaust line that closes to choke the engine. It is for rotaries; piston
  engines keep the compression brake.
- **Graded redstone:** 0 does nothing; any signal cuts the fuel of the rotors it serves and brakes, harder as the signal rises,
  fully at 15.
- **Existing builds are untouched.** Redstone on a Rotor Housing itself still does nothing, so no wired build stalls.
- **Open:** the same question as the compression brake, how Create lets a block be a load; how strong it is (a table first);
  its recipe; and what a signal does on an exhaust that serves rotors and pistons together.
- **Built like the rest of 2.x:** lang, goggle line, Ponder page, recipe, model with its outline, blueprint round trip and a
  place in the trailer. **Tests:** a signal stops a rotary and no signal reproduces today's run; braking rises with the signal;
  pistons are unaffected; save and reload; chunk unload; `pitest`.

**Built 2026-12-01** on `2.6-stop-and-go` (`docs/DESIGN.md`, Exhaust Brake). Its recipe was settled while building: iron
sheet, shaft, iron sheet for the Butterfly Valve, then the valve over an andesite casing; it cannot be encased, like a
Throttle Body, and has no sound of its own. **The strength waits for the author.** Not seen in game; its trailer shot is
owed.

### How Create can take a brake's load (read 2026-11-30; nothing run)

This answers the open part of both brakes. Read from Create 6.0.10's `KineticNetwork` and `KineticBlockEntity`, and from
`CrankshaftBlockEntity` and `EngineController`.

- **A network has no momentum and nothing slows it.** It adds up each member's stress (an impact per RPM times its speed) and
  the sources' capacity. When stress is the greater, and stress is enabled, every block on it stops at once.
- **A brake can therefore be two things, with no mixin:** (1) braking torque in our own simulation, which shortens the braked
  engine's coast-down and is entirely ours; (2) a stress impact on the crank, which today applies none
  (`calculateStressApplied` returns 0), updated with the signal as the Alternator updates its own. Stress then rises with
  speed by itself.
- **Never charge the stress to a network only this engine is turning.** A coasting engine would overstress itself and stop
  dead. The stress applies only while something else turns the crank.
- **Another engine counts as something else, but is not seen as that today:** `drivenFromOutside` leaves out every
  crankshaft source, so the brake needs its own test.
- **A brake's stress is capped at the capacity to spare** (the author, 2026-11-30), for both brakes: it loads the network
  that drives it and never overstresses it, so braking stops no machine.
- **Unchecked:** what capacity a fuel-cut engine still offers while coasting, behaviour with stress disabled (the engine's
  own braking still works; the load does nothing), and whether anything on an Aeronautics craft drives a network from the
  air, which the compression brake's description assumes.

### Variable Governor: redstone as a hand throttle (author, 2026-11-30; planned)

Asked for by the author: an upgraded governor that takes a redstone signal and moves the engine between two speeds the player
sets, the way a tractor's governor and hand throttle do, and unlike a car's pedal. The signal asks for a speed, and the
governor moves the rack (a spark engine's throttle) to hold it under load. Nothing is built.

- **A new block** (`variable_governor`). The Governor keeps its behaviour (no signal is the full setting, 1 to 15 a share of
  it), so existing builds run the same.
- **The mapping:** low idle + (high idle − low idle) × signal / 15. With 60 and 180 RPM, a signal of 0, 5, 10 and 15 asks for
  60, 100, 140 and 180.
- **Two value boxes**, low idle and high idle, each from 20 RPM to the Governor's top. A low idle set above the high one is
  treated as equal to it, and the saved setting is not rewritten.
- **The same control loop** as the Governor, so it settles back on its speed under load. The comparator output stays the rack
  position. With several governors the lowest asked speed still wins, and cam-line and throttle-body signals still cap the engine.
- **Goggles:** the range, the signal, the speed asked, the speed turning and the rack position.
- **Build:** `Governor.ranged(low, high, signal)` in `engine/sim`; the block and block entity extend the Governor's, so scanning
  and control should need no change (to be confirmed), with their own block entity type. The second value box needs its own
  save key, network id and clipboard key, as the throttle body's does, or the two overwrite each other. Blueprint dials
  `target` (high idle) and `idle_target` (low idle).
- **Content:** model and matching outline, recipe, lang, loot table, weight tag, Ponder page, trailer shot and docs. No new
  advancement and no new setting.
- **Tests:** unit tests for the mapping, crossed limits and out-of-range input; GameTests that the speed follows the signal
  under load, that both settings survive a reload, the clipboard and a blueprint, and that it mixes with the Governor.
  Existing behaviour guards stay untouched; `pitest` is re-run.
- **Main risk:** a drop from 15 to 0 shuts the rack while the engine coasts down, so it may undershoot a low idle and stall.
  Test diesel and spark, loaded and unloaded, first. If it dips or overshoots, ramp the asked speed at a fixed rate, with no
  new dial.

**For the author to decide** (suggestions, none approved): the name (Variable Governor); the recipe (Governor and a precision
mechanism); the default range (60 to 160 RPM, not measured); droop, the sag under load of a real tractor governor (leave it
out and hold speed as the Governor does).

**The author, 2026-11-30:** the block is wanted, and its dials **must scale with Create's maximum RPM and the RPM scaling as
the Governor's does**. The name, recipe, default range and droop are still open.

**Built 2026-12-01** on `2.6-stop-and-go`, with the name, recipe and defaults the author chose on 2026-11-30 (how it
works and what was measured: `docs/DESIGN.md`, Variable Governor). **The ramp against stalls was measured and not added:** it
changed nothing, since the stalls at 40 and 20 RPM come from engines that cannot hold those speeds under load at all. Not seen
in game; its trailer shot is owed.

### Throttle response: how soon it kicks in (author, 2026-11-30; planned)

The author's report: turning rev response up changes how fast the engine climbs, not how soon the throttle takes hold. The
same must hold for the Variable Governor once fixed. `crankshaft.revResponse` only divides the inertia, so it cannot touch the
delays around it. Read from the code on 2026-11-30, **not yet measured**:

| Step | Delay now |
| --- | --- |
| Throttle Body and governor signal read | Every tick |
| Cam line signal (the fuel rack) read | Every 10 ticks: up to 0.5 s |
| The next intake stroke and injection | Up to about one cycle (120 / engine RPM seconds). The engine itself |
| Reported speed (`MeanSpeed`) | The mean updates when a cycle ends, then ramps over another cycle: up to about 2 cycles |
| Publishing to the shaft | A change of 4% or more, at most every 10 ticks |

A cycle is 1 s at 120 engine RPM, so at low speed the reported speed is likely the largest part. Shaft machines, the drawn
crank and the engine note follow the published speed.

1. **Measure first.** Ticks from a signal change to the first published change and to 90% of the new speed: diesel rack, spark
   Throttle Body, Governor, at low and high engine RPM, at rev response 1 and 3. Fix what the figures show, and report what delay is left.
2. **Read the cam line every tick**, as the throttle and governor are, without adding garbage on the tick path.
3. **Report a sliding one-cycle mean**, updated every tick, instead of waiting for the cycle to end and then ramping. It stays
   a whole cycle, so ripple still cancels, and it lags about half a cycle.
4. **Quicker steps on the shaft after a throttle change.** The 10-tick publish floor makes machines, the drawn crank and the
   note climb in half-second steps. Check in Create's code how often a source may change speed before it breaks, and whether
   a short burst of faster publishes after a throttle change stays safely inside that. If it does not, the floor stays. Each
   publish costs a full propagation (see "Speed publishing"), so the server budget test decides how many.
5. **Heard at once.** The summary the sound reads is synced every 10 ticks. Send a throttle change to listening clients on the
   tick it happens, rate limited, so the intake and the note's load answer before the crank has sped up.
6. **Leave alone** the combustion delay, which is the engine itself. The open "Speed publishing" idea of a wider deadband on
   large networks would slow response, so settle the two together.
7. **The Governor and Variable Governor** gain from steps 3 to 5. Their smoothing is on the measured speed, not on the speed
   asked. A ramp against stalls (see the Variable Governor) applies to falling speed only.

**For everyone (the author, 2026-11-30):** the aim is a throttle that takes hold at once, "like an F1 car", not faster
climbing. It applies to every engine, existing builds included, with no setting and nothing tied to `revResponse`. It changes
when existing builds react, so it is an exception for the 2.6.0 record, approved by the author on 2026-11-30. Torque,
capacity and steady speed do not change, and that approval covers no moved figure in the behaviour guards. Asked again that
day, the author wants no setting, only less lag, and suggested letting the engine publish speeds faster while the throttle
opening changes.

**Tests:** a unit test that the sliding mean is steady on a rippling crank and lags no more than a cycle; GameTests holding the
measured tick counts for the rack, throttle and both governors; the behaviour guards stay as they are; the server budget test still passes; `pitest` re-run.

**Built (2026-11-30), not seen or heard in game.** Steps 1 to 3 and 5; figures and how it works are in [DESIGN.md](DESIGN.md)
2.3. Two things turned out differently from the plan above. **Step 4:** the 10-tick floor stays, because Create broke a
block when it was shortened; only the smaller 1% change was added. **Step 3:** the sliding mean is used only for 3 seconds
after a throttle change, since used always it sent more speeds from a governed engine and moved the speed of a lugged one
(`ServerBudgetGameTests`, `SteadySpeedGameTests`). Step 5 sends the summary with each speed in that window; nothing new
about the throttle itself is sent, so the note's load answers no sooner than before. The Variable Governor is not built, so
its test is still owed.

**Step 4 revisited (2026-12-07), built for 2.8.2:** Create's flicker cost for a running engine's own speed is handed back
(`FlickerBudget.Restart`, at most 10 a block), so for those 3 seconds the shaft gets a speed every 5 ticks on networks of up to
100 blocks. Fuel rack 21 to 13 ticks, throttle body 41 to 13, governor unchanged at 21. Within the 2026-11-30 approval: it
changes when existing builds react, not torque, capacity or steady speed. Not seen in game.

**Step 3 revisited (2026-12-08), built for 2.8.2, asked for by the author:** traced tick by tick, the 13 ticks left on the test
engine were the engine's next power stroke (4 to 5 ticks) and then the whole-cycle mean catching up, with the crank already 11%
faster at tick 8. The quicker mean now uses the shortest share of the cycle that still cancels the crank's own ripple, worked out
from the crank (a half on an even twin, a quarter on an even four); a single, an uneven or a misfiring engine keeps the whole
cycle. Even twin 23 to 20 ticks; simulated even four, shown speed 9 ticks behind the crank to 2. Details in
[DESIGN.md](DESIGN.md). Within the 2026-11-30 approval. Not seen in game. Still open from the same trace: cancelling the ripple
by subtracting last cycle's at the same crank angle (almost no lag on any engine, but spikes when a firing grows), then a gap
under 5 ticks.

### Intake air from the biome and dimension (author, 2026-11-29; proposed; an option, off by default in 2.x)

**Moved to 2.5.1 and built (the author, 2026-11-30)** as `altitude.biomeIntakeAir`, off by default. Measured peak torque
against temperate air, a four on gasoline unless said, **its fuel following the air (MAF Sensor)**. On a fixed shot the mixture
moves instead (a diesel at 100% metering: snow -6.1%, desert +4.5%; at 200%: +35.1%, -17.9%; gasoline at 150%: -11.3%, +3.5%).
With the fuel following: a snowy plain or colder (-10°C) +12.7%, a taiga (5°C) +6.0%, a desert or
the Nether (40°C) -7.1%; turbocharged to 0.6 bar on the stock injector -4.9% in the snow (the injector is already full) and
+14.1% with a precision injector; turbocharged and intercooled -0.6% in a desert against -7.4% without the intercooler; diesel
+13.0% in the snow. The coldest air is held at -10°C, and a cylinder with no plug judges lighting as in temperate air, because
plant oil would not light at low speed in colder air. The block's temperature is untouched, as proposed. The figures are not
yet approved. Goggles show the intake air; nothing was looked at in a client.

**Picked by the author on 2026-11-29 from a list of new ideas. Nothing is built; this is a first design.**

- **What it is.** The air an engine breathes takes its temperature from the biome at its intake. The temperature is vanilla's
  biome temperature, so other mods' biomes work with no extra code, and the Nether is hot. Cold air is denser: more charge for
  each stroke, and a cooler charge further from gasoline's pre-ignition line. Hot air (desert, badlands, the Nether) gives less
  charge and a hotter one, which is where an intercooler or a turbo earns its place. The Battery already reads the biome of
  the cell it is in from a loaded chunk (`BatteryBlockEntity`), and the same way is used here.
- **It stacks with thin air.** Altitude, or Sable's air pressure, sets how much air there is; the biome sets how warm it is.
  The two multiply.
- **Why an option in 2.x.** It moves the numbers of every existing engine outside a temperate biome, so in 2.x it is a server
  setting, off by default, in the same config topic as the thin-air settings (name to settle when built). With it off,
  `compat/behaviour.txt` and `compat/trajectories.txt` are untouched. Turning it on by default is listed as a 3.0 candidate.
- **Bounded.** The spread from the coldest to the hottest biome is measured and shown to the author as a table first. A cold
  biome must not become a must: one intercooler should close most of a hot biome's gap.
- **Read once a scan**, when the engine's intake network is found, not every tick.
- **Goggles** show the intake air in degrees while the option is on (the engine's own temperature is already in degrees).

**Decision needed from the author:** whether the biome also sets the starting temperature of a cold engine, so a cold engine
in a snowy biome takes longer to warm up. The proposal: no, only the air charge changes, so the Running Hot model is left alone.

**Tests:** a pure function from biome temperature to charge density and charge temperature (exactly 1 and unchanged with the
option off, rising in the cold and falling in the heat, bounded and finite for any temperature a mod could give), a
`ConfigMatrixTest` row, GameTests (the same engine in a snowy and a desert biome with the option on; identical with it off;
in the Nether), and `pitest`.

### A Create: Power Grid test row (author, 2026-11-29; planned)

**Moved to 2.5.1 and built (the author, 2026-11-30)** as `runGameTestServerPowerGrid`, outside `compatMatrix` and the
release gate; its results are in [COMPAT.md](COMPAT.md). Not done: the pass in a world.

**Placed here by the author on 2026-11-29.** More than one comment on the 2.2.0 trailers asked for it, and one of them had
7 likes. What follows was read from Modrinth and the mod's source on that date. Nothing was loaded or run with it. It is called
supported only once its row in [COMPAT.md](COMPAT.md) is green.

**[Create: Power Grid](https://modrinth.com/mod/power-grid)** (`powergrid`, 0.6.2 of 2026-09-14, NeoForge 1.21.1, Apache-2.0,
[source](https://github.com/patryk3211/PowerGrid), branch `architectury-1.21.1/dev`). The Modrinth slug `create-power-grid` is
a modpack, not this mod.

- **What its mod file requires:** Create (built against 6.0.10-280; the range in the file is a bare version, and whether
  NeoForge reads it as a minimum was not checked) and Architectury API (13.0.8 at build). NeoForge `[21,)`, built on 21.1.231.
  This build is on 21.1.228, so check first whether it loads here. If it does not, the row sets `neo_version` the way the
  Petrochem row does. TFMG `[1.3.0,1.4.0)` and Sable `[2.0.3,)` are optional.
- **How its electricity works:** a circuit of its own, worked out from voltage and current, not Forge Energy. Two blocks bridge
  to Forge Energy. The **FE Inverter** takes FE on its facing side only and drives a voltage source on the circuit
  (`febridge/FEInverterBlockEntity`). The **Device Connector** pushes FE out into the block it faces
  (`deviceconnector/forge/FEBridgeEnergyStorage`). Its FE conversion settings (`forgeEnergyPerWatt`, `forgeEnergyPerVolt`) were
  not read. It also has its own generator driven by rotation and an Electric Motor; to this mod those are ordinary Create
  stress and need nothing.
- **Expected to work with no code**, both ways through Forge Energy:
  1. *Into its circuit:* an Alternator pushes FE into any neighbour that takes it, so one beside an FE Inverter's facing side
     should feed the circuit. A Battery only offers FE to be drawn and pushes nothing, and the inverter only takes, so a battery
     beside an inverter is expected to give nothing. Record that as it is, not as a fault.
  2. *Out of its circuit:* a Device Connector facing a Battery should charge it through the FE input that is new in 2.5, into
     the room the bank has, a reserve battery first.
  3. *No loop:* an engine's Alternator into an inverter, its circuit to a Device Connector, and that connector back into the
     same engine's battery. The bank takes no FE while the Alternator turns (`BatteryBlockEntity.feedByAlternator`), so nothing
     charges twice. Check that energy never comes back larger than it went in.
- **Work:** if the mod loads on this build, add a `runGameTestServerPowerGrid` row beside the energy row. Copy in its jar and
  Architectury's, and add a GameTest class of its own that does nothing without the mod, the way `PollutionGameTests` does,
  and fails unless the mod loaded. Its tests are the three cases above, each with the energy measured at both ends. The FE
  Inverter can also go into the existing row's `create_engines.energySinks` list if that test can be told which side faces
  it. Then one pass in a world: an engine's alternator running a Power Grid lamp or motor, and a Power Grid generator charging
  a battery, with the goggles' FE figures checked against Power Grid's own readout. Check the log and recipes with both mods
  loaded, and JEI or EMI.
- **Claim:** the listing, README and COMPAT.md say nothing about Power Grid until the row is green. After that, say "tested with
  0.6.2", which ways the energy flows, and the versions. Until then the answer to anyone who asks is the one already given:
  batteries speak Forge Energy, so it should work, but it is untested.

**Open for the author:** whether the row joins `compatMatrix` (and so the release gate) or stays outside it, like Petrochem,
if it needs a newer NeoForge.

### Create: Atmospherics: an engine in a dry hull must not choke (author, 2026-11-29; planned)

**Moved to 2.5.1 and built (the author, 2026-11-30).** The 2.1.0 jar marks only a hull's air cells as dry, never the
blocks in it, so a block is also read as dry by the open cells round it (DESIGN.md, "Water"). Tested with dry spaces the
tests register themselves; not run with Atmospherics loaded, so nothing is claimed about it.

**Placed here by the author on 2026-11-29**, from a request passed on as "Make drydeck system from atmospherics not choke the
engine". What follows was read from Modrinth, the names inside the 2.1.0 jar and this mod's source on that date. Nothing was
loaded or run, so the fault is expected from the code and not yet reproduced.

**[Create: Atmospherics](https://modrinth.com/mod/aeronautics-winds-and-weather)** (mod package `aeronauticswinds`, 2.1.0 of
2026-11-23, NeoForge 1.21.1, All Rights Reserved, no public source). It requires Create, Sable and Create Aeronautics
according to its Modrinth version entry. The separate "ATMOSPHERICS" fog mod is not this one.

- **What "drydeck" is taken to mean.** No text of the mod uses the word. Its `HullDry` class finds the closed spaces of a
  ship's hull and registers them as dry regions with Sable's water occlusion (`WaterOcclusionContainer.addRegion` and
  `removeRegion`), so the sea is neither drawn nor felt inside. Its Ballast Valve floods such a space on a redstone signal.
  Confirm the reading with the reporter if they can be reached.
- **Why the engine would choke.** On a moving structure `SableCompat.wetInWorld` and `fluidInWorldAt` read the fluid of the
  world cell a block is in, and never ask Sable whether that point is occluded. Below the waterline the world cell is water,
  so a cylinder in a dry engine room reports `SUBMERGED` and stalls, and an intake or exhaust opening there counts as flooded.
- **Likely fix.** Both reads treat a point inside a region of `WaterOcclusionContainer.isOccluded` (a world position) as dry.
  The call goes through `SableBridge`, fails quietly as the other Sable reads do, and names no Atmospherics class, so any mod
  that registers a dry region with Sable gets the same answer. No mixin.
- **To settle first.** Whether a fluid placed in the plot inside a dry space still wets the engine (it should); what a flooded
  space reads as (water, once the region is gone or shrunk); and how soon the engine sees a region change, since
  `EngineAmbient.watchWorldWater` re-reads on an interval. An exhaust that opens outside the hull under water stays flooded.
- **Compatibility.** An engine that stalled in a dry hull would now run. That is a fault fixed, with no ID, key or saved
  number moved; list it in the release record. `compat/behaviour.txt` and `compat/trajectories.txt` are not touched.
- **Tests:** a GameTest in the Sable run (an engine on a structure under water chokes; with a dry region registered round it,
  it runs; with the region removed it chokes again; an intake outside the region stays flooded), then one pass in a world
  with Atmospherics loaded (a hull below the waterline, the Ballast Valve flooding and draining the engine room).
- **Claim:** the listing, README and COMPAT.md say nothing about Atmospherics until that pass is done.

### A Create: Atmospherics test row (author, 2026-11-30; planned)

**Placed here by the author on 2026-11-30.** The fix above was tested only with dry spaces the tests register themselves. This
row runs it against the mod's own hull drying. What follows was read that day from Modrinth and from the 2.1.0 jar's metadata
and bytecode. Nothing was loaded or run with it.

**[Create: Atmospherics](https://modrinth.com/mod/aeronautics-winds-and-weather)** (`aeronauticswinds`, 2.1.0 of 2026-11-23,
Modrinth version `Nj0cQOVx`). Modrinth lists it as All Rights Reserved while its mod file says its source is MIT, so the jar is
only downloaded to run, never shipped or compiled against.

- **What its mod file requires:** NeoForge `[21.1,)`, Create `[6.0.10,6.1)` and Sable `[2.0,2.1)`, so it should load on this
  build with the Sable already used. Aeronautics is optional in the mod file but required by the Modrinth entry; the row loads
  it, as a player's pack would.
- **Its hull drying works with no player in the world** (read from the bytecode), so a GameTest server should be able to run
  it: it needs a structure near water, looks every 5 ticks and waits several looks before a space changes between wet and dry.
  It has a config switch, which the test must find on.

**Checks** (IDs in `compat-checks.txt`):

| ID | Passes when |
| --- | --- |
| `atmospherics.dry-hull` | An engine sealed in a hull below the water keeps running, dried by the mod itself |
| `atmospherics.flooded` | Its Ballast Valve floods the space and the engine reports it is underwater |
| `atmospherics.drained` | With the space emptied again the engine runs |
| `atmospherics.outside-wet` | An intake or exhaust that opens outside the hull stays flooded |
| `atmospherics.our-recipes` | All of this mod's recipes load beside it |
| `atmospherics.its-recipes` | All of its recipes load beside this mod |
| `atmospherics.makes-ours` | None of its recipes makes this mod's things |

**Work:**

1. An `atmosphericsRuntime` configuration pinned to the version above, and `runGameTestServerAtmospherics`, which loads it
   with the Aeronautics jars the Sable run uses, with its verify task.
2. A GameTest class of its own, which does nothing without the mod and fails unless it loaded when the run names it. It
   builds a real hollow hull round an engine and never registers a dry space itself. It first checks that the mod found a
   dry space (`HullDry.describe`, by reflection), so a hull it never recognised cannot pass or fail for the wrong reason.
   One recipe method in `CompatInterferenceGameTests`.
3. The row `atmospherics-2.1.0` in `compat-rows.json`, its checks in `compat-checks.txt`, and `COMPAT-CHECKS.md`
   regenerated.
4. Three runs in a private copy.
5. The pass in a world described above, which also covers what a server run cannot: the sea not drawn inside the hull, and
   the engine's sound, smoke and water particles there. A player's hull with pipes through its wall is part of it.

**To settle first:**

- **Whether the mod counts an engine's blocks as hull, room or leak.** A cylinder, pipe or exhaust in the wall may leave the
  hull unsealed, and then nothing is dried. Try this before writing the checks; if it is the mod's rule, record it as a
  known gap and report it to its author, with no workaround here unless the author asks for one.
- **How the Ballast Valve empties a space** (it is a kinetic block, so probably by being driven). Read it before writing
  `atmospherics.drained`.

**Risks:**

- **Its seas, weather and seasons** run in the same world and may move structures or change the air the other Sable tests
  assume. A test that fails only with the mod loaded is a finding to record, not one to loosen.
- **Startup and log.** It has not been started on a dedicated server by us. A crash or a logged error is recorded, and
  nothing joins an allow-list without the author's say-so.

**Claim:** as above, nothing is said about Atmospherics until the row is green and the pass in a world is done.

**Open for the author:** whether the row joins `compatMatrix`. The proposal: outside it, as the Aeronautics rows are.

**Built (2026-11-30):** the row `atmospherics-2.1.0`, green in three runs ([COMPAT.md](COMPAT.md)) and in `compatMatrix`
from 2.6. Settled: an exhaust led through the wall on manifolds does not unseal the hull, and the Ballast Valve floods on a
redstone signal and dries when it is taken away. The `outside-wet` check tries an exhaust only. Not done: the pass in a world
(step 5) with an engine in a dried hull.

### Create: Deep Seas: dry compartments and a test row (author, 2026-12-11; built, in 2.9)

**[Create: Deep Seas](https://modrinth.com/mod/create-deep-seas)** (`create_submarine`, 3.4.8, All Rights Reserved, so it is
only downloaded to run and its class is reached by name). The Atmospherics fix did not cover it: it registers its dry
compartments with Sable on the client only, for drawing, and keeps its own list on a server, which the engine now asks too.
It scans a hull only on a submarine with one of its controller blocks, and floods a holed one with real water. The row
`deepseas-3.4.8` (`runGameTestServerDeepSeas`) is in `compatMatrix`. Not done: a pass in a world.

### A Create: Electro Energetics test row (author, 2026-11-30; planned)

**Placed here by the author on 2026-11-30.** What follows was read that day from Modrinth, the metadata in the 1.1.4 jar and the
mod's source on GitHub. Nothing was loaded or run with it. The source's branch is already numbered past the published jar
(1.2.0), so what is read from it has to be confirmed by the tests. It is called supported only once its row in
[COMPAT.md](COMPAT.md) is green.

**[Create: Electro Energetics](https://modrinth.com/mod/create-electro-energetics)** (`electroenergetics`, 1.1.4 of 2026-10-14,
Modrinth version `ZMfRgLy5`, NeoForge 1.21.1, MIT, [source](https://github.com/george8188625/Create-Electro-Energetics), branch
`1.21.1`). It simulates real circuits with wires of its own.

- **What its mod file requires:** NeoForge `[21.1.174,)` and Create `[6.0.7,6.1.0)`, so it should load on this build as it
  is. It bundles Sable Companion and needs no other library.
- **How energy crosses:** one block, the **Converter**, which meets Forge Energy only on the face behind it. In **source** mode
  (placed sneaking, or wrenched) it *pulls* FE from the block there into its circuit. In **sink** mode it *pushes* FE from the
  circuit into that block. It accepts nothing pushed into it, so the Power Grid test cannot be copied as it stands: the
  converter has to do the pulling.
- **Its settings, as read from the source:** 34 W to one FE a tick, a 100 kW limit for a converter, and a source set to 100 V
  when placed.
- **Expected to work with no code:**
  1. *Into its circuit:* a source converter takes FE from an Alternator, and from a Battery too, which Power Grid cannot. A
     battery set to reserve is expected to give nothing (another mod's wire is an optional draw).
  2. *Out of its circuit:* a sink converter charges a Battery.
  3. *No loop:* a bank its Alternator is charging takes nothing back from the circuit.
- **Its alternator, motors and trains** are to this mod ordinary Create stress or its own circuit, and need nothing.

**Checks** (IDs in `compat-checks.txt`):

| ID | Passes when |
| --- | --- |
| `electroenergetics.alternator` | A source converter takes FE from a running Alternator |
| `electroenergetics.battery-feeds` | A source converter takes FE from a charged Battery |
| `electroenergetics.charges-battery` | A sink converter charges a Battery over two of its wires |
| `electroenergetics.no-gain` | The second bank gains no more than the first lost (the two banks do not touch) |
| `electroenergetics.no-loop` | A bank its Alternator is charging takes nothing back from the circuit |
| `electroenergetics.our-recipes` | All of this mod's recipes load beside it |
| `electroenergetics.its-recipes` | All of its recipes load beside this mod |
| `electroenergetics.makes-ours` | None of its recipes makes this mod's things |

**Work:**

1. An `electroEnergeticsRuntime` configuration pinned to the version above, with `runGameTestServerElectroEnergetics` and its
   verify task, following the Power Grid ones.
2. A GameTest class of its own, which does nothing without the mod and fails unless it loaded when the run names it.
   Its wires are reached by reflection (`InfrastructureSavedData.connect`), never compiled against. One recipe method in
   `CompatInterferenceGameTests`.
3. The row `electroenergetics-1.1.4` in `compat-rows.json`, its checks in `compat-checks.txt`, and `COMPAT-CHECKS.md`
   regenerated.
4. Three runs in a private copy, recording the FE measured at both ends.
5. One pass in a world: an Alternator running its motor or bulb, its generator charging a Battery, the goggles' FE figures
   against its energy meter, its wires drawn with Flywheel, and the log and JEI or EMI with both mods loaded.

**Risks:**

- **Setting up the test.** Not yet known: whether a converter placed by a GameTest registers its circuit device and wire
  points. Try that before writing the rest.
- **Timing.** The mod says its simulation runs on a thread of its own. Give the energy tests enough ticks and ask for
  "something arrived" and "no more than was taken", not exact figures. No check is loosened to make a run pass.
- **Loading.** The Power Grid and Aeronautics rows have each met a Registrate startup crash with no known cause
  ([COMPAT.md](COMPAT.md)). If this one does, record it.

**Claim:** the listing, README, FAQ and COMPAT.md say nothing about Electro Energetics until the row is green. After that, say
"tested with 1.1.4", which ways the energy flows, and the versions.

**Open for the author:** whether the row joins `compatMatrix` (and so the release gate). The proposal: outside it, like Power
Grid, until it has proved stable over several runs. It would still get a score badge from CI.

**Built (2026-11-30):** the row `electroenergetics-1.1.4`, green in three runs ([COMPAT.md](COMPAT.md)). A converter placed
by a GameTest does register. Not done: the pass in a world (step 5), and whether it joins `compatMatrix` is still the author's.

### Create: Low-Heated test row (author, 2026-12-01; built)

**Asked for by the author on 2026-12-01** as a matrix row. The support is built: a column over a low heat base runs heated
routes at half speed (`641bcb2`). It has been run with the mod once by hand ([COMPAT.md](COMPAT.md)). No task or CI job
loads the mod. The version run was 1.21.1-6.0.10-4 (Modrinth version `JiqRu1dV`).

**Checks** (IDs in `compat-checks.txt`; a row with no client audit counts at least eight):

| ID | Passes when |
| --- | --- |
| `lowheated.burner-runs` | A column over a lit Basic Burner reads low heat and makes diesel |
| `lowheated.half-speed` | That column passes half the feed of the same column over a kindled Blaze Burner |
| `lowheated.no-superheat` | A superheated route stays held back over low heat |
| `lowheated.burner-out` | The column goes cold when the Basic Burner runs out of fuel, and picks up when fed |
| `lowheated.blaze` | A kindled and a seething Blaze Burner still read heated and superheated |
| `lowheated.exchanger` | A heat exchanger and a Radiator under a column and a basin read as they do without the mod |
| `lowheated.our-recipes` | All of this mod's recipes load beside it |
| `lowheated.its-recipes` | All of its recipes load beside this mod |
| `lowheated.makes-ours` | None of its recipes makes this mod's things |

**Work:**

1. A `lowHeatedRuntime` configuration pinned to the version above, with `runGameTestServerLowHeated` and its verify task,
   made in `compat-rows.gradle`. It sets `create_engines.requireLowHeated`, so a missing mod fails the run.
2. The checks above in `LowHeatedCompatGameTests`, the mod still reached by block ID and property name, never compiled
   against. One recipe method in `CompatInterferenceGameTests`.
3. The row in `compat-rows.json`, its checks in `compat-checks.txt`, and `COMPAT-CHECKS.md` regenerated.
4. `runGameTestServerLowHeated` joins `compatMatrix`, once it is green.
5. Three runs in a private copy, then the listing, README and COMPAT.md say "tested with" and the version.
6. One pass in a world: a Basic Burner under a Reboiler, the goggle line, and JEI or EMI with both mods loaded.

**Risks:**

- **The mod changes Create's heat levels with mixins**, so a new Create or Low-Heated version can break the row. No check is
  loosened to make a run pass.
- **Passive heat.** The mod changes what passive heaters give a basin and a boiler. Not yet tried here: this mod's Radiator
  and heat exchanger on a boiler beside it.

**Built (2026-12-01):** steps 1 to 4, and the three runs of step 5, all green ([COMPAT.md](COMPAT.md)). Open: the pass in
a world (step 6). A boiler beside the mod has no check yet.

**Open for the author:** whether half speed is the figure.

### Create: Cold Sweat test row (author, 2026-12-12; built)

**Asked for by the author on 2026-12-12** as a matrix row: Create: Cold Sweat 1.1.2 with Cold Sweat 2.4.5, checks
`create_cold_sweat.*` in `compat-checks.txt`, run by `runGameTestServerColdSweat`, outside `compatMatrix` and the gate.
Green in one run ([COMPAT.md](COMPAT.md)). Open for the author: whether it joins `compatMatrix`, and whether this mod's
hot blocks should warm a player (they do not; no check and no gap is listed for it).

**Joined `compatMatrix` and the release gate (the author, 2026-12-12).**

**Warming a player is planned for 3.0 (2026-12-25)**, under "Temperature mods".

### Translations: the baseline (author, 2026-11-29; moved from 2.6 to 2.7 on 2026-12-01; planned)

Spanish, Russian, Portuguese, Mandarin, Hindi, Arabic, French and Turkish (added by the author, 2026-12-01). Measured on
2026-11-29: 1,279 strings, about 16,900 words, of which Ponder is 353 strings and about 10,200 words. **There are no
reviewers but the mod's casual players** (the author, 2026-11-29), so every language is machine translated, says so on the listing, and is corrected from player reports.

Order (author, 2026-12-03: Russian, then Chinese, then Turkish, everything else after; the order of
`translations/languages.json`, which the harness follows):

| Order | Language | Files | Note |
| --- | --- | --- | --- |
| 1 | Russian | `ru_ru` | pilot; long lines, plural forms |
| 2 | Mandarin (Simplified) | `zh_cn` | pilot |
| 3 | Turkish | `tr_tr` | long lines; suffixes on arguments (below) |
| 4 | Portuguese (Brazil) | `pt_br` | long lines |
| 5 | Spanish | `es_es`, copied to `es_mx` and `es_ar` | long lines |
| 6 | French | `fr_fr` | long lines |
| 7 | Arabic | `ar_sa` | right to left; Ponder ships no Arabic, so its own buttons stay English |
| 8 | Hindi | `hi_in` | **dropped if it renders badly** (author) |

- **Hindi rendering test, first.** Mojang's tracker has reports of Devanagari vowel signs and combining characters drawing
  wrongly. About 20 strings are shown in game and compared with the same strings drawn by a browser. If vowel signs are
  misplaced or letters come apart, Hindi is dropped; no font renderer is written for it.
- **Arabic in game:** Minecraft shapes and reorders the text but does not mirror layouts. Goggle wrapping, the blueprint
  screen and lines that mix numbers and units are looked at.
- **Turkish wording:** a case suffix follows the vowels of the word before it, so it cannot be written onto an argument
  (`%1$s`). Strings are worded so that no argument takes a suffix. Dotted and dotless i are checked where translated text
  is shown in capitals. Turkish puts the percent sign first (%50); percentages in a translated string follow that, those
  built in code stay as they are (below).
- **Text built in code becomes translatable:** the gasket tier name in `WearService`, the missing-parts list in
  `BlueprintBuilder` (item names resolved on the server), the blueprint mismatch lines (block IDs and a detail string) and the
  "Chief Engineer" item name. Sentences assembled from fragments are checked, since gender and case will not agree. Operator
  command messages, script values, units and number formats stay as they are.
- **Plurals:** Minecraft has no plural rules, so the "(s)" strings get wording that works for any count.
- **Files and stale text.** Translations live under `src/main/resources`; `en_us` stays generated. Ponder keys are numbered by
  position, so each translation records a hash of the English it was made from. A stale one is left out of the jar and the
  player reads English.
- **Glossary first:** about 80 engineering terms per language, using Create's own wording where it has one.
- **Order of text:** names, tooltips and goggles, advancements, Ponder. The two pilots go all the way through first. Bulk
  translation waits until the English text has settled (2.6 shipped English only).
- **Tests:** no unknown keys, arguments matching the English, no empty values, glossary terms used, the right script for the
  language, no stale entry at release, and the lang template test extended to the new files. A per-language smoke pass
  screenshots goggles, Ponder, advancements, tooltips and recipe viewers and flags text wider than its space.
- **Compatibility:** new files only; no ID, key or saved data moves.
- Not included: the listing page, the docs and trailer captions.

## 2.7 Laughing Gas (working title; author, 2026-12-02)

**Status, 2026-12-06:** shipped as 2.7.0 and 2.7.1 (2026-12-03). Nitrous oxide shipped whole. The translations shipped unfinished and were accepted as an exception (E6 in [v2.7.0](releases/v2.7.0.md)); Russian, Chinese and Turkish were completed in 2.8.0, and Portuguese, Spanish, French, Arabic and Hindi have no file yet ([2.9](#29-loose-ends-working-title-author-2026-12-06-proposed)).

The translation harness, and nitrous oxide, which the author moved here from 2.6 on 2026-12-01. The first working
title, Many Tongues (2026-11-29), was chosen for the harness alone; the author renamed it Laughing Gas on 2026-12-02
to cover nitrous.

### The translation harness (planned; the tool is built, 2026-12-02)

**Built (2026-12-02):** `tools/translate.py` and `tools/i18n/`, described in [TRANSLATING.md](TRANSLATING.md): finding work by
the hash of the English (moved lines keep their translation, removed keys pruned), a person's file that always wins and is
set aside when its English changes, the checks (arguments, `%`, script, glossary, length by place), a per-month character
ledger that stops before the allowance, a `--full` that only prints its count until `--confirm-chars` repeats it, a fake
translator, an Azure adapter, and **a free engine that needs no account (the default)**: any OpenAI-compatible chat server,
such as a local Ollama, told what each line is (Azure signed the author up for nothing, 2026-12-02, so "always free" had to
come from somewhere else). Measured with local models on a 3060 Ti: a thinking model took about ten hours a language;
`qwen2.5:7b` takes about half an hour, passes 75 of 75 Chinese lines and 71 of 75 Russian lines after the harness sends refused
lines back with the reason, and still makes meaning errors in Russian that no check can see (the quality table in
[TRANSLATING.md](TRANSLATING.md)). Quality fixes in the harness: units and names kept, Create's own wording read from its
jar, domain notes and a seeded glossary (unreviewed by a native speaker), inflection-tolerant glossary checks, a wrong-script
check, and the repair pass; then, as the author found the meaning errors too large, the mod's own lines as context for each name,
names translated first and told to every line that mentions them, and a 35-term glossary of the mod's nouns for both pilots.
The tested model is now `qwen3:8b` (on 18 hard lines it got the mod's nouns right in both pilots). Lang files typed straight
into the mod are kept, not overwritten (`--adopt`).
Tests: `tools/test_i18n*.py` (118 cases against fake servers and translators), `TranslationFilesTest`,
and `LangTemplateTest` extended to the shipped folder; CI runs `translate.py --check`, and the release template and gate carry
the `--strict` line. **Not built or not run:** the Azure adapter has never met the live service (no key yet), the 100-string
Azure-against-AI sample below is still to do, the glossary's terms are empty, `languages.json` marks only `zh_cn` and `ru_ru`
as machine translated (the two pilots; the rest wait for their turn in the baseline order), credits and taking a sheet back
in are not built, and there are no translations yet.

The author asked for a harness that translates all new and changed text automatically once the baseline exists. It goes in
2.7, not 3.0: it only adds a tool, and until it exists every English change leaves players reading English in that spot.

- **One command** finds what is missing or stale in every language, translates it, checks it and writes the files. The release
  gate runs it, and it can be run by hand at any time.
- **Never part of the Gradle build.** The build and CI stay offline and give the same result every time. They only check the
  committed files; the translations are committed and reviewed as a diff like other changes.
- **Finding work:** by the hash of the English. A string that only moved to another key (a Ponder line inserted above it) keeps
  its translation without a new request. Removed keys are pruned.
- **Regenerate incredibly sparingly** (the author, 2026-12-01), above all once every planned language is supported: one
  full regeneration of all eight is about 722,000 characters, over a third of the monthly allowance below, so three in
  one month would not fit.
  - The command translates only what is missing or stale. The release gate runs nothing wider.
  - A full regeneration is never a default or a routine step. It needs its own option, shows the character count first
    and waits for the author's yes.
  - A fault in a few strings or one language is fixed by regenerating only those.
  - Trials use the fake translator or a small sample, and finished translations are kept, so an interrupted run does not
    pay for them again.
- **Translator: a free translation API** (the author, 2026-11-29). The first choice is **Azure Translator's free tier (F0)**,
  listed on 2026-11-29 as 2 million characters a month. The English is 90,250 characters, about 722,000 for eight languages.
  - Not DeepL: its monthly free API plan is no longer sold, and third-party pages describe the replacement as 1 million
    characters once, with no reset. Google Cloud Translation's free 500,000 a month needs a billing account and is under
    one full run.
  - Only the English of the strings is sent. Arguments such as `%1$s` and the mod's name are marked as not to be translated.
  - Glossary terms go through Azure's dynamic dictionary. It forces one form of a word, which may read wrong in languages
    that inflect, so each term is tried before it is relied on.
  - The key is read from an environment variable and never committed. The harness counts characters and stops before the
    free allowance runs out.
  - The translator sits behind one small interface, so it can be changed.
- **Checks in place of a human reviewer:** the structural tests above and a length budget by place. A string that fails is
  left in English and listed; it is never written anyway.
- **Player corrections** go in an override file per language that the harness never overwrites. When the English under an
  override changes, the override is set aside and reported. Reports arrive through Discord and the issue tracker.
- **Contributing a translation is easy** (the author, 2026-12-01), from one fixed string to a whole language:
  - A contributor edits one plain JSON file of keys and text for their language. No API key, no translator run and no
    Java or Gradle setup is needed, and nothing is regenerated for it.
  - The English is easy to find beside each key, and hashes and other bookkeeping are the harness's job, never typed by
    hand.
  - A pull request is checked by CI, which says in plain words which key is wrong and why. Someone who does not use Git
    can send the same strings through Discord or the issue tracker.
  - A human translation always takes precedence over the machine's, including in a language added by a contributor.
  - Contributors are credited.
- **Tests:** the harness runs against a fake translator (new, changed, moved and removed strings, overrides, broken arguments,
  a spent allowance, an interrupted run, a second run that changes nothing).
- **Docs:** a short page for contributors on adding a language and fixing a string, linked from the README, and the rule in
  the release template.

**To settle first:** a sample of about 100 strings (goggle lines and Ponder) in Mandarin and Russian, from Azure and from an
AI model. The free API is not assumed to be the better one: it gets no free-text description of what a string means. Also
to check: whether signing up needs a payment card, and Azure's current limits (its pricing page counts a month, its
service-limits page an hour).

### Nitrous oxide: a liquid, a vaporiser and a gas in the intake (author, 2026-11-23; proposed)

**Built so far (2026-12-02):** the liquid, `create_engines:nitrous_oxide` ("Liquid Nitrous Oxide"), with a bucket, its own
animated still and flowing sprites (clear and pale, a restless surface, small rising bubbles; the first step of "How boiling
cold can be shown", still **unlooked at in game**), a pale tint, density 1220 and temperature 184 K. Its block is inert (not
a fuel block), and it is no fuel, oil or coolant (`NitrousFluidGameTests`). It has **no recipe and no way to make it yet**, so
it is reachable only from the creative tab or a command. **Frost on tanks and pipes (2026-12-02, first cut, never seen in game):** `client/render/ColdFrost` scans the loaded chunks
within five chunks of the player once a second for Create fluid tanks holding nitrous oxide (at most 24) and fluid and glass
pipes with nitrous flowing in them (at most 128), nearest first. It draws a translucent rime texture (`block/frost`) over a
tank's sides and top up to the liquid's level, and over a pipe's body and its arms (`FrostShape`), after translucent blocks.
It reads them and changes nothing; no mixin. Encased pipes, pumps and valves get none. `FrostLevel` is the pure build-up: 3
seconds to full, 5 to melt (tuned by eye later). The frost climbs from the bottom as it builds (`FrostLevel.creep`, a soft front, so it grows up and melts back down), a tank is frosted over its whole height, strongest at the liquid and fading out above it (`FrostLevel.reach`, no hard edge; the fade is one block, `FrostLevel.fade`), and that liquid line eases instead of jumping once a second, and a second finer layer drifts and twinkles over the first (`FrostLevel.glint`). Not done: the particles and crackle, a look in Flywheel, Sodium and on a
moving contraption, and a client profile on a large tank bank.

**Frost reworked (2026-12-03, asked for by the author: "more realistic, prettier, and especially looking good in shaders";
it should look like frost building up on a cold metal tank).** Tried and turned down on the way: solid, cut-out crystals in
stacked shells ("way too chunky and opaque"), then the same finer ("still opaque, and the gradient sucks"), then a
see-through haze in clumps ("a bit too patchy"). Built: `block/frost` is a strip of two 32-pixel tiles (`FrostTexture`,
drawn by `tools/generate_textures.py`): a fairly even, see-through rime film in a cold blue-white with gentle mottling
(about 37% opaque on average, never solid), and fine crystal needles that grow only where the rime is thick, drawn a tenth
of a pixel above it. Each block's tile is mirrored its own way, so a long pipe does not repeat. The opacity is set at every
eighth of a block and blends between, so the frost climbs from the bottom and fades out above a tank's liquid with no step;
the glints come in after the haze. LabPBR `frost_n` and `frost_s` sit beside it. It is drawn with the solid world
(`AFTER_BLOCK_ENTITIES`, `entityTranslucentCull`): in the translucent pass, where the first cut drew it, Complementary
Reimagined drew the haze nearly solid white; in the solid pass it looks under the shader pack as it does without one, lit
and shadowed with the scene. The build and melt times and how far it reaches on a tank are unchanged. `-PshowcaseSet=frost`
(with `runShowcase` or `runShowcaseShaders`) builds a pumped nitrous rig and photographs it.

**Frost on other mods' tanks, and quicker (2026-12-14, asked for by the author):** `client/render/ColdTanks` finds the cold
stores. Anything built on Create's tank follows its connection axis, so Create: Connected's Fluid Vessel is frosted lying
down; another mod's block at least 0.7 of a block each way whose fluid capability shows nitrous on the client is frosted to
its shape. The scan runs every 4 ticks (was 20), frost builds in 30 ticks (was 60) and melts in 50 (was 100).

**The Nitrous Vaporiser block (2026-12-02, never seen in game, no recipe):** `create_engines:nitrous_vaporiser`, an intake
core like the intercooler (air through its two ends), a drum with a brass liquid inlet drawn by `generate_models.py`. It holds
1000 mB, takes only liquid nitrous oxide and only on a side face, shows a comparator level, and is switched on by a redstone
signal (`NitrousVaporiserGameTests`). The engine scan lists it on its intake network (`PortNetwork.vaporisers()`, and now `EngineLayout.vaporisers()`).

**The gas in the intake (2026-12-02, unseen in game, figures proposed and not yet approved):** `engine/sim/Nitrous` is the pure
class, kept beside `Intercooler` in `Induction` and applied after the intercoolers. While its vaporiser is switched on and
holds liquid, every cylinder on its intake network draws a charge `OXYGEN_GAIN` (13%, times the `nitrousGain` setting) denser and `CHARGE_COOLING` (5%) colder,
which is all the sim needs: the injector decides whether the extra air is used (a lean engine cannot), and the pre-ignition
model already reads intake pressure, so high compression pays for it. The liquid is used per firing,
`DRAW_PER_FIRING` (2 mB) for each firing of a cylinder on the vaporiser, so a V8 at 128 RPM (8.5 firings a second) uses about 17 mB
a second and a full 1000 mB vaporiser lasts about a minute; faster engines use it faster. (The first cut charged 20 mB a second
for each tick a cylinder was burning, but a cylinder burns for only a small part of its cycle, so a V8 used about 1 mB a
second and a full vaporiser lasted about 15 minutes; the author saw that in game on 2026-12-02.) The gas stops with the liquid. The dynamometer leaves it out of a rating (nitrous is a burst, not a class) unless
`EngineSimulation.setRatingWithNitrous` asks. No config key, no setting, no change to a cylinder with no vaporiser upstream
(`compat/behaviour.txt` and `compat/trajectories.txt` untouched). The goggle line on the vaporiser gives how many firings its liquid
lasts. **Measured** (`NitrousTest.theDynoTable`, 4 cylinders, gasoline, peak SU): crude 19,906 to 25,844 (+29.8%), low
compression 18,447 to 24,091 (+30.6%), high compression 21,931 to 28,390 (+29.5%). The first guess (30% and 15%) doubled the
power, far more than a turbo, so it was cut. High compression gains a little less than low, but the dyno runs a spark engine
at its usual boost only, so how much pre-ignition costs a high compression engine on top of boost is not measured here. The
dyno also cannot show a lean engine, because it runs a cylinder at full rack with fuel matched to its air. **The author's
say is needed on 12%, 5% and 2 mB a firing** (point 2 below); they were not asked. GameTests
(`NitrousEngineGameTests`): an engine runs through a vaporiser, the scan lists it, a switched-on one uses liquid and a
switched-off one keeps it.
**The chain is built (2026-12-02, approved by the author as proposed, none of it seen in game):** compost cake (2 soot, bone meal,
rotten flesh, in a basin, makes 2), fan washing (2 nitre, 25% chance of a third), nitre solution (4 nitre and 1000 mB of
water, 1000 mB), and a refining route (`refining/nitrous_oxide.json`: 1000 mB of solution to 250 mB of liquid nitrous oxide,
heated, speed 0.5, no catalyst, and a new optional recipe field `"compression": true`). A route with `compression` runs only
while a Compression Condenser (`create_engines:compression_condenser`, a shaft block) touching any block of the column is
turning at 8 RPM or more and not overstressed; the column asks it each tick it has feed and room, and it loads its shaft with 4
SU per RPM only while asked, so it stops with an empty inlet. With none turning, the column says so on its goggles
(`Limit.NO_COMPRESSION`) and keeps its solution. Items `nitre` and `compost_cake`, fluid `nitre_solution` (inert, with a
bucket), crafting recipes for the Vaporiser and the Condenser. The gas is never a stored fluid: the condenser does the whole
step. `NitrousChainRecipesTest` pins the figures; `NitrousChainGameTests` runs a column with and without a turning condenser. The
item textures are drawn like vanilla's amethyst shard and Create's doughs; the Condenser's model is a first cut (a brass
chamber between two copper casing rings, drawn by `generate_models.py`).
**Ponder (2026-12-02):** two pages in `ponder/NitrousScenes`, "Nitrous Vaporiser" (on the intake schematic: the vaporiser, a pump and
tank, the redstone signal, what the gas does and what it uses) and "Making Nitrous Oxide" (on the refinery schematic: cake, nitre,
solution, the column and a Condenser turning against it), each pointing at the other. They open from the Vaporiser, the Condenser,
nitre, compost cake and both buckets. They have been played by the client audit, never looked at.
**Still to do:** the vaporiser's own frost and vapour, the trailer shot (`later`
in `trailer-parts.txt`), a blueprint round-trip test, a `ConfigMatrixTest` row, `pitest` re-run (`engine/sim` changed), and the
author's say on the gas's figures (13%, 5%, 2 mB a firing; `nitrousUse` scales the last).
**Trailer (2026-12-03):** the 2.7 trailer is composed afresh (branch `trailer-2-7`, [SMOKE.md](SMOKE.md), "The trailer"):
it opens on the vaporiser and covers 2.5 and 2.6 as well, as no trailer went out for them. The Vaporiser, the Compression
Condenser, the Variable Governor and both brakes have shots now. Not checked in game, not recorded.

**Trailer review (2026-12-03):** recorded the same day; after the author watched it the parts got a turning display, the
flames a shot by day, the cuts a punch-in for the white flash, the music a new track, the Short an opening that says what
the mod is and an arrow to its related video, and the knocking diesels became spark engines. Not yet re-recorded.

**Answered by the author on 2026-11-30**, settling points the design below still lists as open: one Vaporiser, liquid
input only, switched by redstone; a goggle line and a Ponder page explain the fluid, with no tank readout of its own.

**Requested by the author on 2026-11-23 and placed in 2.3 with the piston variants, which it depends on for its trade-off (the variants are built in 2.5). Nothing is built; this is a first design.**
It **reverses the 2026-11-21 answer** quoted under "Fuel character" ("no gases, nitrous"), by the author's own say-so. It is not a fuel (nothing in it burns by
itself; it carries oxygen), so the Declined entry "new fuels" is not what it touches. It is the first fluid the mod invents that is not a fuel, and the first gas
(see the open questions). It is the end-game power item the "high and low compression" list was missing: a short, strong, supplied burst of power instead of a longer chain.

- **Liquid nitrous oxide** is a Create fluid with a bucket, stored in any tank or fluid pipe as the fuels are. Where it comes from is still to settle (see below). It
  does nothing alone: spilled or stored, it is inert and never burns, so it adds no fire and no new way to lose a build.
- **Frost on the tank** (author, 2026-11-23; proposed). A tank holding liquid nitrous oxide grows a layer of frost, and the Vaporiser frosts over while it is
  boiling liquid off, so cold reads at a glance. It is **cosmetic only**: no rating, no gameplay effect, and nothing saved (the look is derived from what the tank holds,
  so a world without the mod loses nothing). **How it is built is the open part,** because the tank is Create's block, not ours: the likeliest route is a client-side
  overlay drawn over a Create fluid tank whose fluid is nitrous (a render hook that reads the tank, with no mixin into Create and no change to its data), and a plain
  frost texture state on our own Vaporiser. **Decided by the author on 2026-11-23:** frost **builds up over a few seconds** (and melts back the same way when the tank is
  emptied), with **frost particles** and a **very subtle crackle**. It **must work with Flywheel and Sodium at the bare minimum** (the plain and contraption paths
  are wanted too, and a path that cannot draw it falls back to nothing and is listed, never left broken). Still to settle: the exact build-up time, the particle
  look, how quiet the crackle is (heard by the author and tuned by ear, on the sound-thread rules that fixed the 1.2.0 out-of-memory bug: capped voices, nothing
  out of earshot), and that none of it costs frames on a large tank bank (a cap, with a client profile before any claim). Tests: the overlay appears only for nitrous,
  never for another fluid, and a tank without the mod's fluid draws exactly as before; the build-up is a pure function of time and contents (unit tested, bounded,
  never non-finite); the client audit and the compatibility matrix rows for Flywheel and Sodium stay green with frost on screen; a soak test of the crackle.
- **The Nitrous Vaporiser** is a new block that takes liquid nitrous oxide on a fluid face and turns it into a gas that flows through the **intake manifolds**
  it is attached to. It sits on an intake network the way the intercooler does: a new inline part, found by `EngineScanner` beside `network.intercoolers()`, which
  gives an `EngineLayout.Inline` and a pure `engine/sim` class (`Nitrous`) for the numbers. The gas is a flow and not a stored quantity: while the vaporiser is
  enabled and has liquid, every cylinder downstream of it on that network breathes nitrous, and a manifold holds nothing (it still never ticks). A redstone signal
  switches it (the one control, as the governor's setpoint is), and it draws liquid only while a cylinder downstream is firing.
- **What the gas does** (a first reading, to be measured): more oxygen per intake stroke lets a cylinder burn more fuel per cycle, so power rises by a factor
  while the injector feeds enough fuel to use it (a lean engine gains little, which keeps it a fuel-system decision). The liquid boiling off also cools the charge,
  the way ethanol's charge cooling and the intercooler already do. Nitrous therefore stacks with boost, and must read the same pre-ignition model the piston variants use:
  **high compression plus nitrous is the aggressive build; low compression is where it is safest.** This is the link to the piston variants.
- **No new punishment (rule 4).** Nitrous only helps. The cost is the liquid it uses up, and the pre-ignition margin it takes from the engine, which is the model
  that already exists (`Combustion` loses a share of the burn, never the engine). Nothing here can break a part; if the opt-in wear mode is on, extra cylinder
  pressure wears the gaskets faster, and with it off nothing wears.
- **Existing builds are untouched (rule 1).** A cylinder with no vaporiser upstream breathes as it does today. `compat/behaviour.txt` and `compat/trajectories.txt`
  are not touched; new entries are appended for the vaporiser only.

**Decided by the author on 2026-11-30: distillation, in place of the basin recipe in point 1 below.** Liquid nitrous oxide
boils at about -89°C, so no basin makes it. Nothing is built; names are placeholders.
- **The chain:** soot, bone meal and rotten flesh make a compost cake; fan washing leaches **nitre** from it; nitre and water
  make a nitre solution in a basin; the Refinery drives gas off the solution under heat; a new stage on its outlet condenses
  the gas into the liquid. The gas is never a stored fluid. The stage is called a condenser or a variation of it (the author, 2026-11-30); the column already has a Condenser, so the
  new block is the **Compression Condenser**, without "Nitrous" in its name, since it may condense other things later.
- **The liquid's look:** nitrous must not look like just another fluid; it is to be designed (the author, 2026-11-30). The author
  chose **boiling cold**: a clear, pale liquid with a restless surface, small rising bubbles and white vapour that spills over
  and sinks. How it can be shown is below.
- **Condensing is by compression** (rotation, costing stress), not ice, which the author finds too hard to renew.
- **Pollution of the Realms:** a refinery may leak nitrous oxide **only when a pack defines that pollutant**; this mod adds
  none. Its built-in pollutants are carbon, sulfur and dust. It appears to take custom ones from config (untried).
- **Flare stacks emit nothing** (proposed and dropped the same day: a stack is optional, so emissions would only count against
  fitting one).
- **To check:** that a refining recipe can have an output that exists only once condensed. Inputs, yields, stress and cost
  are not settled.

**Figures for the chain (proposed by Claude and approved by the author on 2026-12-02; built as below).** Set against what the vaporiser
uses: 2 mB a firing, so a V8 at 128 RPM burns about 17 mB a second and a 1000 mB bucket buys about a minute of about 30% more
power (`NitrousTest`). Against the refinery's own recipes: methanol gives 264 mB for 1000 mB of water at superheated, speed 0.5,
and a log for every 250 mB; diesel gives 1100 mB at heated, speed 1.0.
- **Compost cake:** 2 soot, 1 bone meal and 1 rotten flesh in a mixing basin make 2 cakes. Soot is the reason it is an
  engine-owner's chain: it comes off engines that run rich.
- **Nitre:** fan washing a cake leaves 2 nitre (the item), and a 25% chance of a third. So one cake is 2 to 3 nitre.
- **Nitre solution:** 4 nitre and 1000 mB of water in a basin make 1000 mB of solution. No heat here.
- **Refinery:** solution in, `heated`, speed 0.5 (as slow as methanol), no catalyst item (the nitre is the cost). It drives off
  1000 mB of gas for each 1000 mB of solution.
- **Compression Condenser:** turns that gas into 250 mB of liquid nitrous oxide, at 4 stress units per RPM (256 SU at 64 RPM)
  while it works, which is a few cylinders' worth and lies under the brakes' cap (stress capped at spare capacity). It stops
  with its inlet empty.
- **What a minute of burst costs:** 1000 mB of liquid is four batches, 16 nitre, 8 cakes, so 8 soot, 4 bone meal and 4 rotten
  flesh and a few minutes of a refinery. That is about the effort of a bucket of methanol times four, for a gain methanol does
  not give (methanol is a fuel; this is on top of one), and a burst only a vaporiser can use.
- **Why these numbers:** the yield of 250 is the methanol ratio, so nitrous is not easier than the fuel that boosts most; the
  slow speed keeps a stockpile a thing you plan; the cost is items, not exotic ones, so no new ingredient chain is added.
- **Open for the author:** every number above; whether the cake needs soot at all; whether a flare stack or a leak belongs
  anywhere (it was dropped on 2026-11-30); whether the Condenser takes other gases later.

**How boiling cold can be shown** (read on 2026-11-30 from Create 6.0.10's classes and `CEFluids`; nothing was run or drawn).
- **In the liquid itself, with no hooks.** Create's tank, basin, spout and pipe renderers draw a fluid from its still or
  flowing sprite and its tint, and so does the glass pipe's Flywheel visual. Nitrous gets animated sprites of its own (the
  mod's other fluids share two greyscale ones, tinted) and a pale tint: the restless surface and rising bubbles are painted
  into the frames. The bucket takes the same fluid.
- **Limits of that.** The surface stays a flat face, so its motion is only in the picture. One still sprite covers the tank's
  top and sides, so bubbles must read on both. A tank shows its contents only through its windows, and a pipe only if it is
  glass. How see-through a pale tint looks in each place is unchecked.
- **Vapour is not part of drawing a fluid.** It is our own client particles, white and falling: over an open basin, at an
  open pipe end (Create already splashes fluid particles there; ours would be added beside them) and over a spilled source.
- **A closed tank has no edge to spill over.** Vapour and frost there are drawn on the outside, and the tank is Create's
  block, so we need our own client pass that finds tanks holding nitrous (as the frost bullet above says). No mixin. It must
  be capped, with a client profile on a large tank bank.
- **Our own blocks** (the Compression Condenser and the Vaporiser) can draw the whole effect directly.
- **Order:** the sprites and tint first, looked at in tank, glass pipe, basin and bucket, with Flywheel and Sodium; then the
  open-vessel vapour; the closed-tank effect last, with the frost. Moving contraptions are unchecked.

**Decisions needed from the author before any design:**
1. **Where liquid nitrous oxide comes from. Decided by the author on 2026-11-23: a basin recipe**, made by the player in the way the refinery makes fuels, and not
   found or looted. Still to settle: the inputs (the first idea is ammonium or nitrate items plus heat, using only items and fluids that already exist, so no new
   ingredient chain is added), the yield, and the cost, which is checked against the refinery numbers so a bucket is not cheaper than the power it gives.
2. **How strong, and for how long.** The power factor, the oxygen it adds, and the draw per second. Measured by dyno and shown to the author as a table first
   (`BoostParityTest` style); none of it is guessed. It must not make boosted engines of the lower classes obsolete (the progression rule in the vision: the end-game
   is reached by a chain, and nitrous is a burst, not a replacement).
3. **One vaporiser or tiers,** and whether the vaporiser also takes **gaseous input from a pipe** for packs with other gas mods. The proposal: one block, liquid only, no
   second dial, and the redstone switch as its only control.
4. **The first non-fuel fluid.** Whether a Ponder page and the goggle line are enough to explain that a fluid exists that no engine burns, or whether it needs
   its own tank readout (the fuel tooltip comparison does not apply).

**Built like the rest of 2.x:** the fluid, the bucket and the vaporiser each get lang entries, a goggle line (what the vaporiser feeds, whether it has liquid, the
power it adds and the pre-ignition margin it uses), recipes, weights, a model from the generator scripts, a Ponder page that sits next to "Choosing a Fuel" and the
piston variants page, config through `Tuning` for anything with a default (and no new dial unless it replaces one), the data-map or API route if parts are data, a
blueprint round-trip (a blueprint with a vaporiser keeps it; a 2.0 blueprint loads unchanged), and casing for the vaporiser if the other intake parts have it.

**Tests (new, unasked as always):** `Nitrous` unit tests (no vaporiser or no liquid reproduces today's numbers exactly for every fuel and class; power rises and the margin falls with gas,
and a lean cylinder gains less than a rich one), a property test that no input produces a non-finite or negative result, a `ConfigMatrixTest` row, GameTests (liquid
in, vaporiser on, a cylinder downstream gains; a cylinder on another network does not; the redstone switch; the liquid runs out and the engine falls back to normal; save and
reload with the gas on; chunk unload), a `LegacyWorldGameTests` case showing a 2.0 world with intake manifolds runs the same, a soak test of the draw on the tick path, and `pitest`
re-run, since `engine/sim` changes. The fluid joins `compat/manifest.txt` when it ships.

## 2.8 Breathing Room (working title; author, 2026-12-02; proposed)

**Status, 2026-12-06:** shipped as 2.8.0 and 2.8.1 (2026-12-06). The Hi-flow manifolds, the Maker's Plate work, geared flywheels and alternators, the stacked-turbo ceiling and both differentials are in it. What the differentials still lack is listed in [2.9](#29-loose-ends-working-title-author-2026-12-06-proposed). The text below is the plan and the build notes as they stood.

The author picked one idea from a talk about adding depth to the exhaust (2026-12-02): a hi-flow exhaust manifold. On
2026-12-03 the author made it a pair, since a freer exhaust alone cannot fill a cylinder faster than its intake lets air in,
and set how deep it should go: more than "a better manifold", without big trade-offs. Built 2026-12-04 (below the list:
what the author set and what was built); the list is the plan as it stood.

- **Two drop-in blocks.** A Hi-flow Intake Manifold and a Hi-flow Exhaust Manifold, each a swap for the standard one: same
  runs, same connections, so nothing in a saved world moves. The standard manifolds keep every number they have
  ([COMPATIBILITY.md](COMPATIBILITY.md)). How a manifold is laid out (pipe length, collectors, tuned headers) never changes a
  rating; the author ruled that out on 2026-12-03 and dropped headers.
- **The gain follows demand.** The sim fills each cylinder through its intake and empties it through its exhaust as two
  flows (`CylinderModel` scales them by `intakeFactor` and `exhaustFactor`, today at most 1 from `PortFlow`). A hi-flow block
  multiplies its side's factor above 1. At low speed a cylinder fills fully either way, so a small or slow engine gains
  nothing and loses nothing; at high speed, with boost or nitrous, it fills more. Measured on a V8 at 1.3 times on both
  sides (2026-12-03, a throwaway probe): about +11% at 128 RPM and +44% at 256 RPM unboosted, far more than wanted, so the
  real factor is much smaller. Both together gain a little more than the two apart.
- **One side becomes the limit.** Fitting one block gains part of it; the other side then holds the engine back. A goggle
  readout says which side limits it, from how full the cylinder got against how full it could have got (fresh air per
  cycle is already recorded). It is new work: the standard manifolds have no goggle readout today, and the MAF Sensor's
  goggles are the likely home.
- **More air needs more fuel.** At 2 bar the probe's extra air met the injector's limit and ran lean: up to 4% less torque
  between 64 and 176 RPM, a gain only above about 190. An Injector Assist removed the dip entirely. Without a MAF Sensor a
  fixed shot leans out the same way (up to 11% less at metering 100%) until the metering is raised. **Built 2026-12-03
  (`da6edc0`):** goggles name the Precision Injector, the Injector Assist or a MAF Sensor when the injector, not the metering,
  is what runs a cylinder lean, so the chain reads hi-flow, then injector, then assist.
- **Small extras, no big trade-offs.** The hi-flow exhaust takes more heat before it is stressed (manifolds have no heat
  model today, so this is new); a fuller intake roar and deeper exhaust note (the engine-note synth does not read flow
  today, also new); a higher price and a harder recipe. Nothing makes it the wrong pick for an engine that needs it.
- **Open for the author:** the flow factor, the heat margin, the price and recipe, and whether a run with some standard
  blocks gets part of the bonus or none until it is all hi-flow.
- **When built:** unit tests that the gain is nil at low speed and grows with speed and boost, a GameTest that a swapped block
  keeps its run and an old world loads unchanged, `compat/behaviour.txt` untouched for standard manifolds, a Ponder page,
  goggle lines and a trailer entry for each block, and pitest after the `engine/sim` change.

**Built 2026-12-04.** The author set the figures: a factor of 1.15 for a side that is Hi-flow all through; a run part wide
gets part of it by its share of wide pipe, modelled on real pipes (a thin pipe favours low speed, a wide one high speed; a
thin opening on a wide body is a restrictive inlet into a chamber, a wide opening on a thin body a velocity stack); every
extra built (the limiting-side readout, the sound, the heat margin); heat stress is a faint glow and a goggle line only,
"nothing crazy"; and a recipe about a brass sheet's price, "but more creative". What was built (`PipeBore`, `ManifoldHeat`,
`ManifoldReadings`; [DESIGN.md](DESIGN.md), "Hi-flow pipes"): a slow wide run rams a little less in (3% of the intake push,
fading out by 128 RPM), so unlike the plan above a wide run loses a few percent when slow; a V8 wide both sides makes 3.6%
less at 16 RPM, the same at about 64, 6% more at 128 and 24% more at 256. The limiting side is read from the two sides'
breathing (openings times width), not from how full the cylinder got. The heat margin is 4 heat a second per head for a
standard exhaust, half as much again for Hi-flow, and the glow shows on standard exhaust pipes too (exception E7 in
[v2.8.0](releases/v2.8.0.md)). The recipe is a sequenced assembly from the standard manifold: brass sheet, press, sand
paper, and 50 mB of lava for the exhaust's coating. Still open: a trailer shot (the 2.8 trailer is composed afresh), the
glow and sounds unseen and unheard in game, and pitest.

### Geared flywheels and alternators (author, 2026-12-03; built)

The author asked that ordinary Create cogwheels and shafts count as part of the engine for flywheels, alternators and things of
that kind, but not for starters. Built as `engine.topology.EngineDriveline`: from the crankshaft blocks it follows Create's own
rotation links through plain shafts and cogwheels (bare or encased) and flywheels while they turn at exactly the crank's speed;
flywheels there add their mass and alternators touching any of it join the engine. Starters are untouched. It changes existing
builds that already have such gearing, so it is a 2.8.0 exception (approved by the author in the request), to be listed in
the 2.8.0 release record. GameTests in `DrivelineGameTests`. Not yet seen in a real world.

### Stacked turbos: the wastegate reads the charge, and a ceiling (author, 2026-12-03; built)

Turbos stacked in series compounded without limit: each wastegate read only its own wheel, so eight in a column gave over
2000 atm, the pressure alone turned the crank, and a driven dynamometer rated a twelve-cylinder diesel at 89 million SU; in
game a one-cylinder engine with eight, held on its starter, lent 580,000 SU (58 times one turbo). The author approved two
fixes, both built: each wastegate reads the charge from every turbo on its cylinders, so a stack holds the highest limit set
on it, and turbos in series never give more than `Turbocharger.MAX_STACK_BOOST` (2.5 bar) together. A lone turbo is
unchanged. It moves existing stacked builds, so it is a 2.8.0 exception (approved by the author), to be listed in the 2.8.0
release record: 66 three-turbo entries of `compat/behaviour.txt` (peak torque 24% lower to 31% higher, median 2% lower) and 7
seeded trajectories. `ProgressionBalanceTest` builds its heavy boost as two turbos at 1.5 bar, and its stacked-economy bound
moved from 0.75 to 0.76 (author). Tests: `TurboStackTest`, `TurboStackGameTests`. Not seen in a real world by hand.

- **Dropped: a held engine lends no more than it makes.** A third fix, capping what an engine lends while a starter or drive
  holds its crank at what it really makes (its rating is measured with the crank driven), was tried three ways (carry
  only while cranked, a cap at three times its live torque, and at three times its recent peak). Each changed ordinary
  engines left on their starters (the gasket GameTests, the publish budget), and with the two fixes in no build was found
  whose rating runs far past what it makes, so nothing could show it helping. The author dropped it on 2026-12-03. An idea
  only, for a day a build shows the gap again.

### The Maker's Plate, deeper and dyeable (author, 2026-12-02; dye, glow ink and torque built 2026-12-03)

**Built (2026-12-03):** face and rim dye, water wash, glow ink and the torque line, in `PlateFinish` and the renderer, tested in
`PlateFinishGameTests`, with a Ponder line. The enamel is drawn by the renderer as tinted steel over the face and rim, not with a
tint index on the model, so the model, blockstate and outline are unchanged; like the text, it is not drawn beyond block-entity
render distance. Unseen in game.

**Built (2026-12-03, the author approved the proposed figures):** the stale stamp and the performance class, in
`PlateClass` (rating, classes, the 2% stale share), `AsNewRating` and the as-new mode of `Dynamometer.Measurement`, tested in
`PlateClassTest`, `RatingKeyTest` and `PlateStampGameTests`, with two Ponder lines. The rating is
`floor(100 + 899 * (x - x_lo) / (x_hi - x_lo))`, held to 100..999, with `x = 0.7 ln(power) + 0.3 ln(torque)`, the torque at
rpmScale 1; one crude plant-oil cylinder pins 100 and a 32-cylinder precision gasoline twin-turbo with an intercooler pins
999 (measured on the unit-test dyno: no roughness or crank twist, so the same build in a world may land a little under X).
Classes from D 100, C 250, B 400, A 550, S1 700, S2 850, X 999. **One departure from the plan:** the measured curve moves
with wear, heat, oil and the air, so the stale check reads a second, as-new curve rather than the Dynamometer's, measured
only for an engine a plate is on. Heat, oil, the air and a flat bank do not count either. Unseen in game.

**Built (2026-12-04, asked for by the author):** plates join into bigger plates as framed blueprints do, a full rectangle up
to 8 by 8 on one face; the first part with a name or stamp shows across all of it, a finish goes on every part. Shared
joining in `WallSheetJoins`, geometry in `PlateOutline`, tested in `PlateOutlineTest` and `PlateJoinGameTests`, with a
Ponder line; E6 in v2.8.0.md. Unseen in game.

The author liked all the dye ideas and two of the depth ideas. Today the plate is a flat brass block with a name, a builder
and one stamped run (peak power and the speed it comes at); its text is a fixed dark brown, and the torque figure is kept but
shown only in goggles and on the blueprint frame. Dyeing is a new, optional behaviour on an existing block, so it fits
[COMPATIBILITY.md](COMPATIBILITY.md): a plate with no paint stays brass and an old world loads unchanged.

- **Dye the enamel.** A dye colours the face of the plate; water washes it back to bare brass. It reuses the `CasingPaint`
  rules (a dye is used up outside creative, water is kept). Paint lives in the plate's block entity as an optional field, and
  the model is tinted with a tint index, so there are no sixteen extra models. The text colour is picked for contrast with
  the paint.
- **Two dye slots.** One dye for the face and one for the rim (sneak with the dye for the rim), for 256 combinations.
- **Glow ink.** A glow ink sac makes the text glow; an ordinary ink sac turns it off again.
- **Torque on the plate.** The renderer already has the figure; the plate alternates between the power line and the torque
  line, or shows both when the plate is big enough to read them.
- **A stale stamp (decided by the author, 2026-12-02).** The plate keeps the rating it was stamped at. When the engine's
  measured rating changes (a new peak, from a part swapped, a cylinder added, a different fuel), goggles say the stamp is out
  of date and the figures on the plate dim, until it is stamped again. **Wear does not count**, so worn parts never dim a
  plate. The check reads the same measured curve the Dynamometer reads, so no fingerprint of parts is kept. Open: whether a
  lower rating counts as stale as well as a higher one (the plan is that any change does), and how far the rating must move
  before it counts, so a rounding wobble does not.
- **A performance class, in the style of Forza's car classes (decided by the author, 2026-12-02).** Each stamp gets a
  **rating**, a single number from 100 to 999, and a class from it, worst to best: **D, C, B, A, S1, S2, X**. The rating is
  **a blend of peak power and peak torque** (author's choice), and **X is simply the best class possible: a rating of 999 or
  more** (the number tops out at 999). The class is shown as a badge on the plate (with the rating), in goggles, on the framed
  blueprint and in the Blueprint screen. It is worked out from the figures a plate already stores, so existing plates get one
  without being stamped again, and it changes nothing about the engine. Open and for the author: the blend (the weight of
  torque against power, and the scale that puts a typical engine near the middle of the range) and the six class boundaries;
  both are set from the real figures of today's engines, shown to the author before they are built in.
- **Still to look at before building:** how the tint reaches a block-entity-painted part (`PaintedBlockEntity`, the
  Cylinder and Crankshaft blocks), where `PlateFigures` keeps its numbers so the rating and class have one owner, and how the plate
  reads the engine's current rating for the stale check.
- **Tests and docs when built:** a unit test that every rating lands in exactly one class, the classes are monotonic and a rating of 999 or more is X, a stale-stamp test (a changed rating goes stale, wear alone does not), a
  `LegacyWorldGameTests` plate with no paint, a dye, wash and save and reload GameTest, a hitbox check if the model
  changes, and a Ponder line, a goggle line, a trailer entry and a changelog line. The class thresholds are written in
  one table that the docs read, so they cannot drift.

Ideas discussed on 2026-12-02 and not placed: catalytic converters and DPFs as Pollution
of the Realms blocks like the Air Filter, which the author wants but not for 2.7; a cold-air intake for naturally
aspirated engines; exhaust gas recirculation; and an intake-side counterpart, which the author found too basic as a
bigger-pipe upgrade (tuned runner length, plenum size, individual throttle bodies and a variable-length intake were the
alternatives). None is a commitment.

### Differentials: two engines on one shaft, one engine on two loads (author, 2026-12-03; proposed)

The author asked what a differential could add, and placed it in 2.8 with the rest of the driveline work. Nothing is built,
and nothing about it is decided beyond what is below. A differential is a new block (or blocks), so no existing build
changes ([COMPATIBILITY.md](COMPATIBILITY.md)).

**What it adds.**

- **Summing: two engines into one output, without making them one engine.** Today two cranks geared one to one are one
  engine (`EngineDriveline`), and two engines geared any other way fight over one Create network. A summing differential
  takes two engines on its two inputs and turns its output at their average speed, each engine keeping its own simulation,
  governor and figures. A diesel and a spark engine, or a big engine and a small helper, can share a load without being
  matched. This is the part nothing in the mod does today, and the main reason to build it.
- **Splitting: one engine into two loads.** The real open differential's catch comes with it: both sides get the same torque,
  so when one side's load drops it spins up and the other side starves (the one wheel on ice). That gives a ladder:
  - **Open** (andesite, early): cheap, and it misbehaves.
  - **Limited-slip** (brass): a clutch pack bounds how far the sides can differ, set with a dial (a Create value box,
    decided by the author, 2026-12-03): from almost open to almost locked. In wear mode the pack wears while it slips.
  - **Locked** by a redstone signal: both sides at one speed, like a plain shaft.
- **A speed comparator.** The comparator output reads the difference between the two sides (decided by the author,
  2026-12-03: not the lock, which the redstone input already sets), so a build can tell when a side is slipping, or keep
  two engines in step; it pairs with the Variable Governor.
- **Moving builds (Aeronautics, Sable).** Steering by slowing one side, and counter-rotating propellers.

**How it might look.** A chunky andesite or brass casing in Create's style, the input entering at right angles and the two
outputs leaving from opposite faces, as on an axle. A window shows the ring gear turning with the input and the spider gears
inside, which turn on their own axes only while the sides differ, so slip is something you can see. Goggles: each side's speed,
the torque split, the lock or bias setting and, in wear mode, the clutch pack. A gear whine that rises with speed, and clutch
chatter on the limited-slip one. A Ponder scene where one side loses its load and spins up.

**How it could work in Create (to be settled before building).** A Create network has fixed speed ratios and no momentum
(see "How Create can take a brake's load" above), so two sides at independent speeds cannot be one network. The Transmission
does not show the way: it is a split shaft that changes a ratio within one network (`TransmissionBlockEntity`). The candidates:

- **Each side its own network**, the differential a source on each. One block entity belongs to one network, so this needs
  a block per side (a small multiblock) or a side block linked to the body.
- **Summing reads the engines, not the networks.** For the summing form the inputs can be our own engines' crankshafts,
  read directly through the driveline, so only the output is a Create network and the differential is its source. It is
  the simpler form, but splitting comes first (below).
- **Equal torque has to be defined in our simulation.** Create counts stress as impact times speed, so a side's "torque" is
  its stress impact per RPM. The split is computed in `engine/sim` and unit-tested there, not in the block entity.

**Rules it must keep.**

- **No flicker.** A side's speed moves with its load, and every speed change re-propagates its network; it goes through
  `FlickerBudget`, so speeds wait above 90 as the rest of the mod's do.
- **Never overstress a network only one engine drives** (the brakes' rule): a starved side slows, it never stops the network
  dead, and the stress charged is capped at the capacity to spare.
- **Stress disabled** in Create's config: the split still has to give sensible speeds with no loads to read.

**Decided (author, 2026-12-03): splitting comes first**, one engine into two loads with the open, limited-slip and locked
tiers; summing follows. So the "each side its own network" question above is the one to settle first. **Summing comes
straight after splitting (author, 2026-12-04)**, not later: in a fixed build it is where most of the use is, two unmatched
engines on one load.

**Decided (author, 2026-12-04): one block, one network.** The author asked for "a gearbox with no straight output, only side
outputs, that turn the side outputs the same direction at different speeds", and that settles the question above without a
multiblock. The differential is a split shaft, as the Transmission is (`SplitShaftBlockEntity`): the input on one face, the
two outputs on the two faces beside it (on one axis), no output straight through, and each output face's ratio moved as the
loads move. Both sides stay in the input's network, so the engine feels each side's load at that side's speed as it does
through a gearbox; nothing has to be lent or charged by hand, and Create's own overstress applies as for any gearbox. Each
side's load is read by following every network member's rotation source back to the face it came through, and is its stress
per RPM. Consequences:

- **The split law** is `engine/sim/DifferentialSplit` (built 2026-12-04, unit-tested; in the block since the same day): open shares twice
  the input in inverse proportion to the loads (equal torque), limited-slip blends that towards locked by the dial's bias,
  locked turns both at the input. Shares come in steps of 1/32 (no re-propagation for a load that wavers), a side never
  goes under one step (a side at no speed would leave the network and its load could not be read), never over twice the
  input, and never past Create's speed limit (which breaks a block).
- **A share change re-propagates the network**, as a shift does, so it goes through `FlickerBudget` and the Transmission's
  remove-then-re-add tick.
- **Both outputs tied back together** (geared into one line) cannot turn at different speeds; Create would break a block on
  the clash. Such a differential is held locked. A block added later that closes the loop while the sides differ is broken
  by Create as any mismatched gear loop is.
- **Offroad wheel brakes steer through it (author, 2026-12-04: "I definitely want that"; built 2026-12-04, see below).** Offroad
  (in the Aeronautics bundle) brakes a wheel mount with a redstone signal above it, but a braked wheel only pushes less: its
  shaft turns on and asks the network the same stress (as read from Offroad 1.3.2's `WheelMountBlockEntity` by another
  session; not checked here, Offroad is not on this build's classpath). So the differential would see two equal sides and
  send nothing to the unbraked one. The compat: while tracing a side's members, a wheel mount with a signal on its brake
  counts as extra load on that side, more for a stronger signal, so braking the left wheels (a Linked Controller's A key
  through a redstone link) also sends the left side's speed to the right, as a real steering differential does. The mount
  is found by its class name and the signal read from the world as Offroad reads it, so there is no hard dependency and no
  reflection into its fields. Open for the author: how much load a full signal adds (enough that a braked side creeps is
  the natural pick). When built: check the brake signal's position in Offroad's source, a GameTest in the Aeronautics row
  (braked side slows, other speeds up, release evens out), and a COMPAT.md line.
- **Redstone (author asked, 2026-12-04).** Three faces stay free of shafts, and shafts neither carry nor block redstone. A
  signal on the block locks it. A comparator reads one value per block (vanilla), the speed difference, as decided above.
  Each side's own speed is read with a Create Speedometer on that output shaft and a comparator on the gauge. Not chosen:
  the block giving a different signal out of each free face (one face per side), which works but is not discoverable.
  **The comparator wired back into the lock must hold** (author, 2026-12-04, when the traction controller below was dropped):
  any signal strength locks, the comparator scales 0 to 15 over a set range of difference, and on a locked differential it
  reads the difference the sides would have open (the split law has it from the loads). Read as the real difference, a locked
  one would read 0, unlock, part and lock again, each flip re-propagating the network. The Ponder scene shows the loop.

**Dropped (author, 2026-12-04): a redstone traction controller.** The idea was a block reading the differential's two sides
and giving one redstone output per side to hold back a side that slips. Looked into first, at the author's asking:

- **Aeronautics cars have no slip for it to see** (superseded 2026-12-04: an airborne mount is now read from its suspension `extension` (at 0.65 when the server finds no ground; `liftedUp` is client-only) in `OffroadWheel`, and counts as fully braked; ice is still invisible). In Offroad 1.3.2 (`WheelMountBlockEntity`) a wheel's push is its shaft's
  speed times the ground's friction, less a brake from a redstone signal above the mount. A wheel on ice or in the air pushes
  less, but its shaft turns at the same speed and its stress never changes, so to the differential two wheel mounts always
  look alike: the split stays even and the comparator reads 0. Offroad already has a per-wheel brake and its own steering
  signals. Making cars slip would mean the differential reading each wheel's grip from Offroad's private fields, a compat
  feature of its own, not part of this.
- **Where slip does happen** (a side whose load drops), the redstone plan above already corrects it without a new block: a
  comparator on the differential wired back into it, through a repeater or a subtractor for the threshold, locks it while the
  sides differ by more than that (an automatic locking differential, two or three blocks). A controller block would be no
  smaller, and two per-side outputs would need a per-side input the plan does not have.

**Foundation built (2026-12-04, unseen in game).** `content/differential`: one block (`DifferentialBlock`, a
`DirectionalAxisKineticBlock`: input on its facing, outputs on its axis), its split-shaft block entity reading each side's
torque from the network every half second (`DifferentialLoads`), the shares settling only on a move of more than one step
(`DifferentialSplit.settle`), a lock dial (0 to 100%, default 0: open), a redstone lock, the comparator (`DifferentialSplit.signal`:
any slip reads at least 1, full at a slip of one input speed, read from the dial's split so a locked one still reads it),
outputs geared together held locked (searched only when it would leave even), drive through a side passing nothing, a
renderer of the three shaft halves, and `DifferentialGameTests`. Placeholders: Create's gearbox model, no recipe, no
Ponder, no wear on the clutch pack, no sound. The dial stands in for the open and limited-slip tiers until the author picks
them; the comparator's full-scale slip of 1 is a pick, not a decision.

**Offroad brake compat built (2026-12-04).** Read from Offroad 1.3.2's `WheelMountBlockEntity` bytecode: a mount's brake is
`level.getSignal(pos.above(), Direction.UP)` over 15, as the roadmap line above said. In `DifferentialLoads` any network member
whose class is (or extends) that one, found by name, adds `DifferentialSplit.brakeStress(signal, rpm)` to its side's stress:
`BRAKE_TORQUE` 8 stress per RPM at a full signal, a mechanical press's worth, scaled by the signal. Those 8 are my pick, not the
author's (open question above); the added stress only steers the split, it is never charged to the network. Unit-tested
(`DifferentialSplitTest`) and in `OffroadDifferentialGameTests` (the `runGameTestServerSable` row: braked side slows, the other
speeds up, release evens out; passes at once without Offroad). Not seen on a real wheeled build.

**Differential follows ground speed in a corner (2026-12-20, unseen on a real wheeled build).** The author asked for wheel
steering to work realistically with the differential. Offroad steers each wheel mount on its own (a redstone signal on the
two sides beside it, read as the difference, turning the wheel up to about 30 degrees, in the mount's own frame), and a
mount does not know which end of the car it is on, so the inside wheel cannot be told from the angle: the same mounts built
the other way round give the opposite answer. So the open split now follows how fast Sable says the structure carries each
side's wheels along the way they roll: `SableCompat.rollSpeed` reads `Sable.HELPER.getVelocity` at the wheel (0.75 beyond the
mount, the tyre's plane; a pick) and takes it along the wheel's rolling direction, the mount's axle crossed with the
vertical and turned by Offroad's `chasingYaw` (read by name, as `extension` is); `DifferentialSplit.split(..., leftGround,
rightGround)` gives each side the share its wheels roll at, over the sum. Not used (loads decide) when no wheel is on a
structure, a wheel is braked or in the air, or the two sides together are under `GROUND_MIN` (0.2 blocks a second). The
Torsen and Center Differentials follow it in their own way (below). On by default by the author's say-so (2026-12-20) though it moves how
existing Offroad cars corner; the new release record needs this under Exceptions. Unit-tested (`DifferentialSplitTest`) and
`OffroadDifferentialGameTests.aWheelOnAMovingStructureRollsAtTheSpeedItIsCarriedAt` checks the Sable reading against a driven
and a spun structure. Not checked: tyres of different radius (the ratio assumes equal wheels), and the ground speed under a
wheel that slips.

**Torsen and Center follow the ground too (2026-12-20, unseen on a real wheeled build).** The author asked for more depth in
both. Before, they kept their own laws and ignored the wheels, so a Torsen within its bias ratio locked to an even speed and a
corner scrubbed the inner tyre. `DifferentialSplit.rolling(leftGround, rightGround)` is each side's ground speed over their
mean (even when unknown or at rest). `torsen(..., leftGround, rightGround)` blends the load-open split with the rolling shares
by the Torsen bias, in place of even: balanced loads roll at the ground speeds, a side past the bias ratio is let go as
before. `viscous(..., leftGround, rightGround)` uses the ground-following open split with the coupling's bias toward even, so
a corner passes and an axle losing its grip is held back; in a corner the torque split dial has no say in the open part (a
pick, to keep the law simple). With no ground reading both give exactly the old results (`CornerDrivelineTest`). The block
entities override `freeSplit(Loads)`; `followsGround` stays for the plain Differential. Not run in game.

**Torsen preload and a torque split that survives a corner (2026-12-20, author asked for both; unseen in game).** The first cut of
the Center Differential's corner dropped the torque split dial whenever a ground speed was known, so a moving car ignored it.
`viscous(..., leftGround, rightGround)` now keeps the dial's load weighting and adds the corner on top (the outer axle gains and
the inner loses what the rolling shares differ from even), so it equals the at-rest split when the ground speeds are equal. The
Torsen gets a second dial, **preload** (`SecondDial`, key `PreloadDial`, 0 to `MAX_PRELOAD` 16 stress per RPM, default 0 so a
saved build is unchanged): `torsen(..., preload, ...)` and `torsenBias(..., preload)` add it to each side's load before the same
law runs, so a small imbalance reads nearer even and the bias does not twitch on uneven ground. 16 is about one wheel mount's torque,
my pick. The bias-ratio dial's value box moves from 8 to 11.5 pixels up to make room (Ponder points at the block, not the box).
No GameTest yet; the sim law is unit-tested (`CornerDrivelineTest`).

**Summing built (2026-12-04, unseen in game).** A second block, `SummingDifferentialBlock` (`content/differential`), because
a split shaft cannot sum: both its input faces would join the engines' networks into one. Only the output face carries a
shaft; the two side faces take the ends of two crankshafts, which it reads without connecting. Its block entity is a
`GeneratingKineticBlockEntity` on the output network: speed the mean of the two crank speeds, capacity twice the weaker
crank's per-RPM capacity (`engine/sim/DifferentialSum`, unit-tested). What its network asks is handed back as a load on each
crank, half the output's torque per RPM, through `CrankshaftBlockEntity.publishOutsideLoad`, a new stress next to the brake's
that the engine counts as load it carries (a brake's own load is subtracted). Taken away, both cranks are let go. Decisions
that are mine, not the author's: output always turns one way; a stopped engine gives half the other's speed and carries no
load; no stall protection beyond the capacity cap. Placeholders as for the splitting block; `SummingDifferentialGameTests`
use bare cranks with speeds set by hand, so a run with real engines is still owed.

**Summing power conserved (2026-12-12).** A plain input's network is now loaded with what the output takes from it
(`PlainDraw`, `LentStress` and two mixins), and with the torque dial off the middle the output turns at the share-weighted
mean, which replaces "speed stays the mean" in the upgrades below.

**Recipes (author approved, 2026-12-04):** the Differential is a brass casing, a large cogwheel, two cogwheels, two brass
sheets and a shaft; the Summing Differential is a Differential, a precision mechanism, a brass casing and two shafts
(`DifferentialRecipesTest`). **Open for the author:** whether limited-slip becomes its own upgrade item, and the dial's range and default. **When built:** unit tests of the split in `engine/sim`, GameTests for summing
two engines, a side losing its load, locking and save and reload, a pitest pass on the new sim code, a Ponder scene, goggle
lines, a hitbox fit for the model, a trailer entry and a changelog line.

## 2.9 Loose Ends (working title; author, 2026-12-06; proposed)

2.9 is where the plans that were saved for later land, and where the suggestions the author tagged Considering on Discord get a
design or an answer. **On 2026-12-06 the author asked for a plan**: the Forge port, the dry-engine capacity bug, a temperature
unit toggle, sound subtitles, the rest of the addon API, a balanced crank throw block and used oil into the flare stack are
planned below; every other Considering idea gets a written design except two-strokes, which the author is not confident in adding
yet; the pinion-and-ring-gear starter and two-strokes are lower priority than the rest; two-rod cranks are **won't do**. What is
still open in each entry is the author's to settle. Anything that moves an existing number waits for 3.0
([COMPATIBILITY.md](COMPATIBILITY.md)), and the Declined list in [ROADMAP.md](ROADMAP.md) stands except where an entry names it.
Every figure below that is not read from the code is a first proposal, and none is approved.

**The order, and what is in each tier.** Tier 1 is the plan proper. Tier 2 has a design but waits for the author's yes. Tier 3 is
lowest priority.

| Tier | Item | Size | Touches `engine/sim`? |
| --- | --- | --- | --- |
| 1 | Dry-engine capacity: close the last case (**done 2026-12-07**, tests only) | Small | No (tests; a fix only if a test finds one) |
| 1 | Temperature unit toggle (Fahrenheit) (**done 2026-12-09**, client lines; the Display Link stays Celsius) | Small | No |
| 1 | Subtitles for every sound | Small | No |
| 1 | Used oil into the Flare Stack (**done 2026-12-09**; goggle line 2026-12-11; the refinery page covers it) | Small | No |
| 1 | Balanced crank throw block (**built 2026-12-11**; not seen in game) | Medium | Yes: `CrankType`, so pitest |
| 1 | The rest of the addon API (API 1.5) | Large | Yes: opens the combustion code |
| 1 | Forge 1.20.1 port | Largest, a track of its own | Moves the module, no behaviour |
| 2 | Split crank pins (**built 2026-12-11**; not seen in game) | Medium | No |
| 2 | Differentials, more depth: torque-sensing block (**built 2026-12-11**; not seen in game; Ponder page written), summing upgrades (**built 2026-12-11**, not seen in game), vehicle drivelines (**built 2026-12-12**, not seen in game); new differentials seen in game 2026-12-13 | Medium to large | Yes: `DifferentialSplit`, `DifferentialSum`, so pitest |
| 2 | Turbo damage runaway (wear mode, diesels) (**done 2026-12-09**) | Medium | Yes: `TurboWear`, `Wear` |
| 3.0 | Benchtop designer (**wanted by the author 2026-12-13; moved to 3.0 on 2026-12-20**: 3D editor, 1/2 to 1/8, looks like the engine, unpacks, other mods' blocks; planned, not started) | Very large, in stages | No, unless `CylinderSpec` or cooling must change inside it (then pitest) |
| 3 | Pinion and ring gear starter | Medium (models and a hitbox) | No |
| 3 | Two-strokes | No design, on purpose | |
| Won't do | Two-rod crank | | |

2.9 ships when its Tier 1 items other than the port are done and pass the gate; **the port does not hold it up** and ships on its
own record (see the port entry). Tier 2 items join only when the author says yes to each.

### Tier 1

#### The dry engine's last case (closes "Known bug, not placed", below)

The 2.8.0 fix is in `EngineRating.publishCapacity`: while a drive, a starter or another firing engine turns a dry engine, it lends
only what its own starters put on its own network (`held`); it carries its line only while it coasts with nothing turning it. The
entry below still carries a "Still open" sentence from the day before that fix, and `DryCarryGameTests` has two tests (a motor
turns it; the line is still carried once the drive lets go). What nothing tests yet is what the entry itself suspected.

- **Build** (tests first, each a GameTest in `DryCarryGameTests`): (1) a dry engine on a line with one weak source, such as a
  source of known small capacity, under a load larger than the source can give: the network must be overstressed, as it would be
  with no engine; (2) a dry engine cranked by a Starter from batteries, with a load on its line: it lends no more than its starter's
  own stress; (3) two dry engines on one line, turning: neither takes the other for a drive, and neither lends; (4) a firing
  engine beside a dry one, then the firing one stops: the line is carried, not stopped, once.
- **If all four pass,** the bug is closed: the roadmap entry says so with the date and the tests, and the stale sentence goes. **If
  one fails,** the fix is to the `held` rule (`somethingElseDrives` counts a source only when its capacity is above zero), and it is
  a behaviour change to be shown to the author before it lands ([COMPATIBILITY.md](COMPATIBILITY.md)), with the exception owed in
  the record. Reproduce first; nothing is changed by reading alone.
- **Not needed:** a new setting or a dial.
- **Done (2026-12-07): all four pass, so the bug is closed with no change to the code.** The tests, in `DryCarryGameTests`:
  (1) `aWeakSourceTurningADryEngineIsStillOverstressed` (a hand crank and four presses: overstressed, nothing lent);
  (2) `aDryEngineCrankedFromItsBatteriesLendsOnlyItsStartersStress` (a battery-cranked spark engine with two presses lends no
  more than twice its own starters' stress on its line, here nothing); (3) `twoDryEnginesOnOneLineLendOnlyAsTheyCoast` (neither
  lends while a motor turns them, both carry once it lets go); (4) `aLineIsCarriedWhenItsFiringEngineStops` (the dry engine lends
  nothing while the other fires; when that one's fuel runs out the line is not overstressed on any tick of the coast). The two
  engine tests run in `CrankLineGameTests`' coupling-off batch.

#### Temperature unit toggle

**Done 2026-12-09 for the client lines** (`units.temperature`, `Temperatures`, the lang lines take one finished string) and the Display Link
unit choice on the Engine Temperature source. Guard test done 2026-12-11 (`TemperatureLangGuardTest`): no language file has a `°C` or `°F`
after an argument, except the summary board's `display.engine.temperature` line, which stays Celsius and is named in the test.

Open since 2.4 ("Running Hot"): temperatures are shown in degrees Celsius everywhere; a player who thinks in Fahrenheit has no way
to change it.

- **What it is:** a client setting, `units.temperature`, in `CEClientConfig` (a per-player choice like the volumes): Celsius
  (the default, so nothing changes for anyone who does not touch it) or Fahrenheit. No Kelvin.
- **Where it shows:** the lines that print a number with `°C` (15 in `CELang`, two in the `InductionScenes` Ponder scene) (the goggle temperature states, charge temperature
  and ignition point, intake air, the Black Box's warmth and replay figures, the fuel tooltips in the recipe viewers, the Display
  Link line). They take the number and add the unit themselves, so each changes to take one finished string from a
  `Temperatures.format(celsius)` helper (a conversion, a rounding and the unit sign in one place). The simulation, the saved data,
  the blueprint format, the API and the ComputerCraft peripheral stay in Celsius; only what a player reads changes.
- **Which numbers convert:** every absolute temperature, by F = C x 1.8 + 32. A difference would convert by the 1.8 alone; none of
  those lines prints one today, and the helper has a second method so the first one is never used for a difference by mistake.
- **The Display Link is the one real question.** Its text is built on the server for a board every player reads, so one player's
  client setting cannot reach it. Proposed: the temperature source gets its own unit choice in the Display Link's settings (as
  Create's sources have), defaulting to Celsius, saved with the link. A board built on 2.8 keeps reading Celsius.
- **Translations:** each of the three finished languages carries `°C` inside its sentences, so each of those lines changes in the
  English file and the other three, and goes through the harness (`translate.py --check --strict`). Keys are kept; only the text
  moves to take the unit inside the argument, so no ID changes.
- **Tests:** `Temperatures` unit tests (-40 is the same in both, 0 and 100 and body-heat round trips, rounding, a difference, NaN and
  infinity are refused as the other readouts refuse them); a guard that no language file has a bare `°C` after a `%s` outside the
  helper, in the same style as `HeatUnitsTest` (which today only checks the Celsius figures by pattern); the Display Link
  default (a saved 2.8 link still reads Celsius); `ConfigDocsTest`, since the setting is in `docs/CONFIG.md`.
- **Docs:** `docs/CONFIG.md` (generated), the changelog line, and the Black Box page if its text names degrees.

#### Subtitles for every sound

The mod registers 34 sound events in `CESounds`; none has a subtitle in `sounds.json`, so a player with subtitles on sees nothing
for any of them (`ClientAudit` checks the subtitle keys of events that have one, and today there are none). Vanilla's subtitle
list merges identical lines from the same direction into one row that fades, so a repeating sound does not stack rows, but a
sound that fires a hundred times a second would hold its row lit for ever.

- **Three groups, each event placed in one by name:**
  - **Warnings and failures, always subtitled:** `seize_warning`, `piston_seize`, `rod_thrown`, `gasket_blow`, `head_warp`,
    `apex_fail`, `turbo_fail`, `preignition_knock`, `engine_clatter`, `bearing_squeal`, and the three stall sounds
    (`engine_stall`, `engine_stall_lugged`, `engine_stall_starved`).
  - **One-off events, subtitled:** `starter_engage`, `starter_release`, `engine_catch`, `engine_catch_hard`, `engine_settle`,
    `turbo_blowoff`, `nitrous_cutoff`, `soot_catch`, `flare_whoosh`, and the bangs `exhaust_pop` and `exhaust_spit` (merged, so a
    string of them is one row).
  - **Continuous or per-firing, no subtitle, with the reason written down:** `cylinder_fire`, `engine_note`, `starter_whir`,
    `turbo_whistle`, `supercharger_whine`, `nitrous_spray`, `nitrous_flow`, `intake_roar`, `metal_tick`. One row of "Engine running"
    from the note's start is the likely exception, and whether the synthesised note (it is not a normal sound instance, so it may not
    take a subtitle at all) can carry one is checked first. `advancement_sting` is an advancement toast and has none.
- **Wording** says only what is heard and where it comes from ("Engine stalls", "Rod thrown", "Gasket blows"); no number. Lang keys
  under `subtitles.create_engines.*`, so vanilla's own key shape.
- **Test:** every event in `CESounds` is either in `sounds.json` with a subtitle whose lang key exists in English and in the three
  finished languages, or on a short exemption list that names a reason for each; a new event with neither fails. The wording goes
  through the translation harness.
- **Not part of this:** sounds heard from the engine's synthesised voices are unchanged; no volume or mix moves.

#### Used oil into the Flare Stack

jujiweyes' idea (Discord, 2026-12-06): pump used oil to a Flare Stack and burn it off. Used oil is already worth something: it is
an engine fuel (22 energy to the mB, flammability 0.5, in `fuel.json`), the Sump's exchange recycles it into engine oil
(`engine_oil_recycled` recipes), and `used_oil_coking` mixes it down. So the stack is not for making oil useful; it is a **disposal
sink** for a player who has more than they want.

- **What it does.** The stack gets a fluid input on its sides and rear (not its top): it accepts used oil only (not engine oil, not
  any fuel), holds a small buffer, and burns it at a fixed rate while there is oil, lit like it is on a column. It has its first
  job, and the column's burn is unchanged. A stack on a Condenser still burns the column's gas, and may be fed oil too.
- **Its cost, so it is not a free drain:** the oil is gone (no engine oil back, no energy), the flame is bigger and the smoke is
  black and thick; with Pollution of the Realms loaded it adds pollution to the chunk at a modest rate, which is the same thing the
  engines' exhaust does. Burn rate and pollution figures are the author's.
- **Block:** `FlareStackBlock` becomes a block entity (a small tank behaviour like the other fluid blocks). `lit` stays the one
  block state. Placed stacks in existing worlds get their entity when the chunk next loads, so a test places a stack with no entity
  and reads it. Registry additions go in `compat/manifest.txt`.
- **Look:** no new model unless the author wants a pipe stub; if one is drawn, the hitbox moves with it (`PartBoxes`,
  `HitboxFitTest`).
- **Tests:** a stack fed used oil lights, drains at its rate and goes out when it runs dry; it refuses engine oil and a fuel; a stack
  on a column still burns the column and also takes oil; the tank saves and reloads; the pipe network sees it as a sink; a Ponder
  page on the Flare Stack and a goggle line for what it burns. Changelog and the Flare Stack page.
- **Open for the author:** the burn rate, the buffer size, whether it burns anything but used oil, and the pollution figure.

#### Balanced crank throw block

**Built 2026-12-11, with the author's answers: a ripple factor (not a reciprocating-mass term), a Crank Throw plus a zinc ingot
deployed, the model of the heavy throw's pattern with zinc counterweight drums.** The dyno did not support the niche proposed
below: a cut big enough to win one to three cylinders at 128 to 256 RPM also beat the Heavy-Duty throw at 64 RPM, and the
Lightweight one stays ahead on two and three cylinders at speed. The author chose to let the balanced throw take the one and
two cylinder rows from the Heavy-Duty one (cut 0.3, friction 0.0145, inertia 1.15, flex 1); the heavy throw's own numbers did not
move and it keeps a line of twelve. The tuned figures are in `CrankType`, `CrankNicheTest` and `docs/DESIGN.md` (torsional flex).
Still open: the pitest re-run, a trailer shot (`ShowcaseRun`), a goggle line for the cut, and hearing it in game. The text below
is the plan as proposed.

The second tier from the 2.5 "Crank types" plan that did not ship. The author's rule from 2026-11-28 stands: no throw is worse
everywhere, and `CrankNicheTest` holds each type to being best somewhere. One new block, the **Balanced Crank Throw**: a throw with
counterweights.

- **What a counterweight does, and how it stays distinct from a flywheel.** A flywheel takes the speed ripple out of the whole
  shaft by adding mass to it, at the price of slow revving; it sits at one place on the line. A counterweight cancels the pulse of
  its own cylinder at the pin, so its effect is local to the throw and scales with the number of throws that have one, and it does
  not add the mass that makes the line slow to rev. So: the standard throw is today's, the lightweight one revs soonest, the heavy
  one smooths by mass, and the balanced throw **cuts the ripple of a rough engine without the revving cost of mass**, at the price of
  more friction than a standard throw (less than the heavy one's) and a middle flex.
- **Proposed niche, to test:** a rough engine that must also rev: a one-, two- or three-cylinder engine at about 128 to 256 RPM
  with no flywheel, where the heavy throw is smooth but slow and the lightweight one revs but is rough. The balanced throw has the
  highest rating there that also reaches speed sooner than the heavy one. It is not the best on a long engine (the heavy throw's
  flex wins there) or on a smooth short one (the lightweight wins).
- **How it enters the simulation.** `CrankType` gets a fourth member and a new field for the ripple a throw cancels (zero for the
  three that exist, so they and `compat/behaviour.txt` and `compat/trajectories.txt` are untouched). Whether the number is a
  factor on the throw's cylinder's contribution to `predictedRipple`, or comes from a real reciprocating-mass term in
  `CylinderModel` if there is one, was **not checked**; the first is cheaper and honest as a trade, the second is the more
  physical. The author chooses after seeing the dyno figures.
- **Recipe and progression:** a crank throw plus brass or zinc counterweight material (a new part is only built for the author's
  materials; none is chosen here). It sits above the heavy throw in cost.
- **Tests:** `CrankNicheTest` gains the niche rows (best where proposed, not best elsewhere), the existing rows still pass, a ripple
  measurement against the Cast Flywheel table, a blueprint round trip and a save and reload, and **pitest re-run** since
  `engine/sim` changes. The model, hitbox fit (`PartBoxes`, `HitboxFitTest`), Ponder line, goggle line, trailer part and
  changelog come with it. **The figures are shown to the author from the dyno before any number is fixed.**
- **Split crank pins belong beside it** (Tier 2, below).

#### The rest of the addon API (API 1.5)

Wanted by the author on 2026-11-26 and still unbuilt (see "An addon's own engine type: fuel, combustion and animation", above).
API 1.4 carries the stress rating, the `Breather` intake and exhaust hooks, goggle lines and blueprints; the opposed-piston
example supplies its own gas, timing, burning and fuel tank. 2.9 gives it the three missing pieces as **API 1.5**, additive, with
`ApiVersion.MINOR` raised and the new names in `compat/api-surface.txt`. In order:

1. **Animation (smallest, read only).** A client reads an engine's crank angle and direction, in step with the engine, through
   `EngineView` or a sibling, so an addon's pistons and linkages move with the shaft, including a phase lead between two cranks.
   First check how the mod's own visuals get their angle (the kinetic rotation and a phase from the server, or a synced
   number) and expose that same number, so the addon is never out of step with the mod's own parts. Nothing allocates per frame.
2. **Fuel supply.** A source draws from the engine's shared fuel gallery (the fuel piped into any head) and learns which fuel it is
   and how much it was really given. Today `fuelUsedLastStep()` only adds to the reported rate. Settle: how an engine made only
   of addon parts is fuelled, since it has none of the mod's heads. Proposed: a source says where it takes fuel (a block, as
   `intakeAt` does for air) and gets the gallery behind that block.
3. **A shared combustion model (largest).** A source supplies only its own geometry (volume against crank angle, and when its
   valves or ports open) and gets the mod's gas, ignition and burn: fuels, pack fuel data, boost, intercooling, cold starts,
   pre-ignition. Today `CylinderModel` and `Combustion` are internal, so this opens them. **Step 3a is a refactor that changes no
   behaviour:** split geometry from combustion inside `CylinderModel`, leaving `compat/behaviour.txt` and `compat/trajectories.txt`
   untouched (if they move, the refactor changed something, per CLAUDE.md), with pitest re-run. **Step 3b** is the small public
   surface, kept small enough to freeze. It has to handle two pistons in one chamber and a cycle that repeats every 360 degrees;
   the mod itself still adds no two-stroke, and this is the only route the thread for them has.
4. **Survey first, as the roadmap asked:** what else an engine made only of addon sources lacks (status and cylinder counts, sound,
   knock, wear, readouts). A written table, before any more is added.

- **Proof:** the opposed-piston example moves onto all three using only the public API, with GameTests that it starts, runs, burns
  from the supply and stalls without it, and its animation checked in game. Whether it replaces the 1.4 version or a third example
  is added, and whether a jar built against 1.4 is kept as a loading test, is open. `docs/API.md`, `docs/ADDONS.md` and the
  changelog are updated with the version.
- **Compatibility:** a 1.4 addon must load and run unchanged; that is the test of "additive".
- **Built 2026-12-11 (API 1.5.0):** the four items are in. (1) `EngineApi.crankAngle` and
  `crankDirection`, the same number `EnginePoses.crankAngle` draws the mod's own crank at. (2) `EngineSourceProvider.fuelAt` and
  `TorqueSource.setFuelFeed(FuelFeed)`: a head names the engine's gallery, any other block its fluid tank (`BlockFuelSupply`);
  decided as proposed. (3a) was already done by the earlier split of `CylinderModel` into `Charge`, `Ports` and `Combustion` over
  `CombustionInputs`; only the result classification moved out (`CycleOutcome`), so `compat/behaviour.txt` and
  `compat/trajectories.txt` are untouched. (3b) is `engine.sim.Chamber`: geometry (volume and the two openings over a cycle of
  any length, two pistons as one volume), `setScavengePressure` for a two-stroke's blower, `copy(true)` for the dynamometer.
  (4) the survey is the table in `docs/API.md`. The opposed-piston example **replaced** its 1.4 version; no 1.4-built jar is kept
  as a loading test (a 1.4 addon only needs the old `TorqueSource` methods, which are unchanged, and the surface test holds that).
  **Checked:** the mod's GameTests (the three new `FuelFeedGameTests` pass), the example addon's four GameTests on the new
  API, the Forge port compile, and pitest at 125 live mutants (limit 127; 127 before this work, measured on the commit before).
  **Not done:** the example has no renderer, so the animation (`crankAngle`) was not checked in game.

#### Forge 1.20.1 port

The plan is saved on the branch `port-sim-module`, three commits, and the demand check stands (checked 2026-11-24: Create's
1.20.1 downloads are several times those of 1.21.1; see PORTS.md in the docs folder of that branch; master does not have it yet). **The branch is stale and cannot be
merged:** it is 606 commits behind master, its worktree is gone, and master has grown from the 541 GameTests and the files it was
measured on to 870 main source files and about 1,200 GameTests in 149 classes. So 2.9 restarts the port from master, using the
branch as a record of what worked.

- **What stays as planned:** the simulation as its own plain-Java Gradle module on Java 17 (`SimMath.clamp` is the JDK's
  `Math.clamp` bit for bit, `SimMathTest` compares them); a separate `forge1201/` build (legacy Forge, Create 6.0.8) generated from
  the main source by `port.py` with files ported by hand beside it; the 1.21 data maps read from the same files through
  `FuelFiles`, `DataMapFile` and `PackData`; Fabric dropped; baselines are never edited to fit a port. The waves 0 to 8 and the
  excluded flywheel parts are in `docs/ROADMAP.md` on that branch.
- **Wave 0 is done on master first, in 2.9:** move `engine/sim` into its own module (25 files in `engine/sim` use `Math.clamp`, and the
  main source has 191 uses of `Math.clamp`, `getFirst` and `getLast` to check against Java 17), keep `ArchitectureRulesTest` and every baseline untouched, and make
  new 2.9 code Java 17 clean from the start. Doing this early is cheap and keeps the port's tail from growing while the rest of
  2.9 is written.
- **Then re-measure** what `port.py` makes of the current tree (the first count was 301 generated files and 1,175 errors on the old
  one) and put the number here, so the size of the job is known before the waves are committed to.
- **Progress (2026-12-07):** wave 0 is done, and `forge1201/` is back, taken from the branch onto the current tree. `port.py` now
  generates **504 files with 1,369 compile errors in 163 of them** (content 707, client 271, registry 208, advancements 114,
  engine 32, config 19, the rest 18). That is the first layer only: more will show once it compiles. Some errors are there only
  because JEI, EMI, Curios, the optional-mod packages and the flywheel parts are not in the port's build yet.
- **Progress, later on 2026-12-07:** the generated tree **compiles with no errors** (499 Java files, 12 of them ported by hand
  in `forge1201/overlay/`) and the mod **loads on a Forge GameTest server**, so wave 1 is done. A port-only smoke test
  (`forge1201/porttest/`) places every block (85, with 59 block entities), ticks them 100 times, saves and loads them, moves
  their data through the item, asks for their capabilities, right-clicks and breaks them: nothing threw. The 8 unit tests and
  the 3 spike GameTests pass. This is **not** a working mod: it has no assets or data yet beyond the data maps, no client has
  been started, and no engine has been built or run on it. Most of the code for waves 2 and 3 compiles but their "done when"
  checks have not been run.
  - Left for later waves: renderers, particles, the vertex rewrite (1.20.1 wants vertex calls in the format's order), Ponder,
    sounds and tooltips are unseen (5); the packets have never run against a client, and data maps are not sent to clients of
    a dedicated server (3); the loot tables' `minecraft:copy_components` must become `create_engines:copy_carried_data` (4);
    the built jar and its mixin refmap are untested on a real server (8).
- **Progress, 2026-12-07, wave 2's check:** the first of the mod's own GameTests run on the port: 9 classes taken from the
  main source by `port.py` (engine, reload, rebuild, fuel and spark, triple rotary, crank lines, starter loop, throttle
  response, upkeep), with their helpers `TestEngine`, `EngineRigs`, `GameTestConfig` and `EveryTick`. **All 63 required
  GameTests pass on Forge 1.20.1** with Create 6.0.8: diesel and spark single cylinders, single and triple rotaries, coupled
  crank lines, an engine saved and loaded while running, starter, throttle and upkeep. Two are not required on the port, each
  for a stated reason: `creativeTabListsEachItemOnce` is not a GameTest there, since Forge 1.20.1 builds a creative tab only
  through `ForgeHooksClient`, so it moves to the client checks (5); `fuelsFromOtherModsRunByTheirCommonTags` runs but is
  optional until the tags are ported (3, 4; 1.20.1's common tags are `forge:`, not `c:`). Found on the way: a crank-line test
  that switches coupling off for the whole server had no batch of its own, so it could turn coupling off under any coupled
  test beside it; fixed on master too (its own batch, and the setting put back after it). The port's test server now starts
  from a new world each run, as 1.20.1 keeps the old one. Still to carry for "every engine": turbo, supercharger,
  opposed-piston and the battery, wear and blueprint classes, which go with wave 7.
- **Progress, 2026-12-07, more of wave 2:** 16 more test classes carried (turbo port and stack, induction with the
  superchargers, offset vee, radial, rotary, battery tiers, depth and priority, wear, wear rate, break and toggle,
  blueprints, blueprint build and apply), with `StressRigs`, `WhenTicking` and `BlueprintRigs`. **All 245 required
  GameTests pass, three runs in a row** (the port's own two included). On the way:
  - **The test world was not flat.** Forge 1.20.1 makes the GameTest world from `server.properties` (a normal world by
    default), not the flat one vanilla's GameTest server and 1.21's make, so the tests ran underground beside caves of water
    and lava in whatever biome was there: engines read as underwater and batteries went cold, at random. The run now sets
    the world flat, and `theTestWorldIsFlat` fails if it is not. The earlier note that fluid blocks from the port's smoke
    test drowned a neighbour was most likely this too.
  - **Forge 1.20.1 has no `disableConfigWatcher`**, which the main build's runs use: it read a saved config back on
    another thread and could put back a setting a test had just flipped. The port's `GameTestConfigWatch` stops watching
    the mod's config on the GameTest server only.
  - The blocks' loot tables come from the main build's generated ones through `forge1201/loot.py` (1.20.1's
    `loot_tables` folder; `copy_components` of wear and failure becomes `create_engines:copy_carried_data`; any other
    1.21-only function fails the build rather than leave a block that drops nothing). The break-and-place wear tests
    needed them.
  - The main build's `GameTestStartMixin` (a test waits until its chunks tick block entities) is ported to 1.20.1's
    `GameTestInfo`. A survival mock player stays survival (`GameTestPlayers`; 1.20.1 makes only creative ones).
  - Left for later, each with a reason: `CrossoverGameTests` (needs the advancements, wave 3), `WearRepairGameTests`
    (Create's deployer recipes and the item capability, waves 3 and 2), the advancement reward loot table (`set_name` is
    1.21's, wave 3).
- **Progress, 2026-12-08, the rest of wave 2's server-side tests:** 66 more test classes carried (and 6 helpers), every main GameTest class
  that names no optional mod, Sable, the engine flywheel parts or the client (brakes, clutch, differentials, governors,
  radiator, water, nitrous, soot and the can, plates, signals, readouts, the alternator, bank layout, part depth, more
  wear and blueprint classes, transmission speed, starter casing and more; the list is `KEEP` in `forge1201/port.py`).
  **All 664 required GameTests pass.** 12 run as optional, each named with the wave that ports what it needs
  (`OPTIONAL_UNTIL` in `forge1201/rules.py`): 8 need recipes (the reboiler and column take only a fluid a refining
  recipe names), 4 need the common tags (kerosene and methanol are fuels only through them, and so is flowing fuel:
  `c:gasoline` lists `flowing_gasoline` while the data map names the source alone, so a falling stream of fuel does not
  catch yet). On the way:
  - **Create 6.0.8 broke a transmission at some speeds.** When a new speed spreads, Create 6.0.10 skips a neighbour already
    within 1e-4 of the speed it would get; 6.0.8 skips it only when exactly equal. A gear ratio there and back is not
    always exact in float (256 through gear 4 comes back 255.99998), so on 6.0.8 the box's own output read as a second
    source and Create broke the box. Found by a probe, after Create's propagation code was compared method by method
    between the two jars. The port's `CreateSpeedToleranceMixin` brings 6.0.10's tolerance back only where one side of
    the comparison is the mod's block, so Create's own networks are as 6.0.8 has them (approved by the author, 2026-12-08). Recorded in
    [PORTS.md](PORTS.md), "What may differ".
  - The GameTests' 1.21 calls on a whole chain (a block state's two uses, a level's block capabilities, an item's data
    components) are moved by a new transform (`gametest_calls`), with small shims (`GameTestUse`, `GameTestCaps`,
    `GameTestBiomes`); `TestEnergySinks` and the pollution stand-in are ported by hand.
  - Still left out, each with its reason: the Sable classes (`EngineHealthGameTests`, `LoadedEdgeGameTests`,
    `MovedBlockDropGameTests`), `OwnPartGameTests` (`FlywheelSpec`), `CrossoverGameTests` (wave 3), the recipe and
    deployer classes (wave 3), and the compat, Pocket, tutorial, smoke and stress-world classes (waves 6 and 7).
- **Progress, 2026-12-08, wave 3 done:** the port ships the mod's recipes (131), advancements (64), tags and loot tables,
  made from the main build's files by `forge1201/data.py`: 1.20.1's plural folders, a result's `item` for 1.21's `id`,
  Create 6.0.8's camelCase keys and fluid ingredients, Forge's load conditions, an icon's `item`, and `c:` tags as `forge:`
  (in the files and in the code that names them). A file in a shape it has not checked fails the build. 9 more test classes
  carried (crossover, wear repair, gasket, fuel, refining and methanol recipes, the refining column, `/ce` pack commands).
  **All 749 required GameTests pass**; the 12 that waited on recipes and tags are required again. 3 are optional until wave 4
  (part_effects files and config presets). On the way:
  - The port's packets were already on one `SimpleChannel`; `PacketRoundTripGameTests` now sends every registered payload
    through its encoder and decoder, and fails for a payload with no sample. `DataLoadGameTests` checks every shipped
    recipe, advancement and loot table loaded, since 1.20.1 skips a bad file with only a log line.
  - The flywheel parts are left out, so their recipes, loot tables and the smooth-flywheel advancement are too; Full
    Driveline and Chief Engineer drop that criterion on the port so they can still be earned ([PORTS.md](PORTS.md)).
  - A mixin added on master (`KineticFlickerAccess`) was missing from the port's mixin config and crashed the test server
    on first use; `port.py` now fails when the two configs differ.
  - `CodecFuzzGameTests` is not carried: its subjects are 1.21 codecs the port does not have.
- **Progress, 2026-12-08, wave 4 done:** the port ships the rest of the data and the assets: structures, cam profiles,
  part effects and the config presets (the 3 tests waiting on them are required again), NeoForge's furnace fuel map read
  through Forge's burn time event (soot burns 200 ticks), and lang, models, blockstates, textures, sounds and Ponder scenes
  through `forge1201/assets.py`, which moves NeoForge's model extensions to Forge's names and fails on a missing model or
  texture. `StructureFilesGameTests` reads every structure file as 1.20.1 does: all read and name only blocks the port
  has, but the Cast Flywheel in the flywheel scene (wave 5 drops that page). **All 751 required GameTests pass**, none
  optional. No client has been started yet (wave 5).
- **Progress, 2026-12-08, wave 5 done:** a development client runs the port, and **the main build's client audit passes
  on it**: 2,274 checks, none failed (models of every block state and item, every partial model, names, sounds, particle
  sheets, every one of the 175 Ponder storyboards played to its end, the running fleet with heap, direct memory, frame
  times and sound voices tracked, the headphones, the thread churn). Two skips: no battery near the player (the main
  build skips it too) and the flywheel goggles (left-out parts). Two log warnings, both Forge 47 saying "Correcting" as
  it writes a new config file, which it does for every mod's.
  - The client mixins have their own config on the port. Four target 1.20.1 code that is the same; the goggle overlay's
    is ported by hand, as Create 6.0.8 is handed the screen size rather than asking for it.
  - The audit is carried by `port.py`, with its rewrites in `forge1201/audit_rules.py`. Its KubeJS, CC: Tweaked, Jade,
    Curios, JEI and EMI checks stand in as their no-mod path until wave 6. `creativeTabListsEachItemOnce` needs a client
    on 1.20.1, so the audit runs the same checks (`CreativeTabOnce`).
  - The flywheel Ponder scene is not shipped. The harnesses are left out of the port's jar, as on the main build.
  - Not yet: the visual smoke test compiles but has not run, the jar and its refmap are untested (wave 6), and the audit
    has run once. In that run, the fourth thread churn break took 48 ticks to bring its note back (main: 2), inside the
    audit's limit.
- **Progress, 2026-12-08, wave 6's jar:** the jar a player would install (`reobfJar`'s, in SRG names) **runs on a real
  Forge 1.20.1 server and client** made by Forge's own installer, with Create 6.0.8's released jar and nothing else. On
  the server (the main build's `JarServer`, now able to take a Forge install), every block is placed and ticks, and the
  diesel, spark and rotary fixture engines built from console commands turn, before and after a restart. A real client
  (`forge1201/jar_client.py`, offline) opens that world and closes cleanly, with every mixin applied from the refmap's
  names but the GameTest-only one, and no mixin, model or mod error in its log. Found on the way:
  - **The jar would have loaded none of its mixins.** Forge 47 finds a mod's mixin configs only through the jar
    manifest's `MixinConfigs`, which the build did not write; the dev runs pass them on the command line, so every
    earlier check passed without it.
  - The jar shipped the two flywheels' blockstates, so it named blocks it does not register.
  - Both checks run with Mixin's injection counting, since the mod's configs let an injector that finds no target pass
    silently, which is just how a wrong refmap entry would look.
  - `mods.toml` now carries the mod's real name, logo and description; the jar is versioned `2.9.0-rc` as a test build
    until the author picks the port's number (open question 4).
  - Not yet: the compat rows (wave 6's second half), how the client looks, and a client joining the dedicated server.
- **Progress, 2026-12-08, wave 6's first compat row: JEI passes on the port.** The mod's JEI plugin is carried
  (`forge1201/compat_rules.py`), built against JEI 15.75 for 1.20.1, whose API has nearly all the calls JEI 19's pages
  use; only Forge's fluid type class and the refining page's recipe type differ. The client audit with JEI loaded passes
  (2,277 checks), and JEI was given every refining route, fuel and part page. JEI 15.75 needs its config library
  (`mezz_config`), which a player installs with it. The other rows are still to do.
- **The waves.** Each ends with the port compiling and its checks passing before the next starts.

| Wave | Work | Done when |
| --- | --- | --- |
| 0 | The simulation as its own module; no Java 21-only language or library use in what the port takes. **Done** | Main build and `compat/` baselines untouched; `forge1201` has no language-level error |
| 1 | Rewrite rules and registry: `DeferredHolder` to `RegistryObject`, `ForgeConfigSpec` and the config bridge, event bus and mod loading, fluids (fluid type and bucket per fuel), the access transformer and the mixin files against 1.20.1 names. One `@Mod` class (the spike's collides with `CreateEngines`) | Registry, config and fluids compile; the mod loads in the GameTest server. **Done** |
| 2 | Blocks and block entities: `use` in place of `useItemOn` and `useWithoutItem`, no `MapCodec`, save and load without registry lookups, capabilities with `getCapability` and `LazyOptional`, item data components as item NBT, the engine scanner and controller | Every engine builds, runs and saves; the engine GameTests that need nothing client side pass. **Server side done (2026-12-08):** 664 required GameTests pass: 91 of the mod's classes and the port's own; 12 more are optional until waves 3 and 4 |
| 3 | Networking on a `SimpleChannel`, commands, advancements (1.20.1 classes and JSON), recipes (serializers and JSON), loot tables and tags | Recipes, advancements and loot load; every packet round trips. **Done (2026-12-08):** 749 required GameTests pass |
| 4 | Data folders renamed by the build to the plural names 1.20.1 wants, `pack.mcmeta`, lang and models as they are. Structure files (Ponder scenes, world fixtures) are 1.21 NBT: regenerate or check each | Data loads with no log error; every structure loads. **Done (2026-12-08):** 751 required GameTests pass; the world fixtures go with their tests in wave 7 |
| 5 | Client: Flywheel 1.0.6 visuals, partial models, renderers, particles, the engine note and machinery sounds, mixins, tick and frame events, Ponder 1.0.91 pages and tooltips | Client audit on the port passes: models, Ponder sweep, the running fleet, leaks. **Done (2026-12-08):** 2,274 checks pass, none fail |
| 6 | First the built jar (moved up from wave 8, author, 2026-12-07): it and its mixin refmap run in a normal Forge install, client and server, giving a release candidate jar to test. Then optional mods that exist for 1.20.1, one compat row at a time, as in [PORTS.md](PORTS.md) | The jar loads on both and an engine runs; each row green, red with its cause, or not run  **Jar done (2026-12-08):** `jarServer` and `jarClient` pass on Forge 47.1.33 with Create 6.0.8. Rows: JEI green; the rest not run  **NeoForge 1.20.1 row (2026-12-09):** the same jar passes `jarServer jarClient -Pneoforge` on NeoForge 47.1.106 |
| 7 | The GameTests carried to the 1.20.1 API and run on the port, then the smoke audits, property, stress and config matrix tests | A "Must pass" row in PORTS.md is green |
| 8 | Release: its own record in `docs/releases/`, the author's Part 3 boxes, listings, changelog from the real diff, jar named with the Minecraft version | Signed record; the tag is the author's |

- **Excluded until the author says:** the engine flywheel parts (cast, data and dual-mass flywheels, `FlywheelSpec`, the flywheel
  data map and `SpringPackLag`). They would need `FlywheelSpec` moved into `sim/` first. Create's Flywheel library itself is in.
- **Not in the port without a decision (1.21 only):** Sable and Aeronautics (whether a 1.20.1 build of either exists was never
  checked), and anything added since the branch that leans on a NeoForge or Create 6.0.10 feature the 1.20.1 build lacks. Each one
  dropped is named in the port's changelog.
- **Open for the author:** (1) whether wave 0 alone lands in the 2.9 jar's source and the rest follows, or the whole port waits;
  (2) whether Create 6.0.8 is the floor; (3) the first port release's smallest honest scope (proposed: waves 0 to 5, wave 6's jar check and wave 7, so
  every engine builds, runs, saves and its GameTests pass, with the optional-mod rows written "not run" where there is no
  1.20.1 build); (4) the port's version number and jar name (proposed: built from a 2.9.x tag's source, named with the Minecraft
  version, with a record of its own in `docs/releases/`); (5) whether a Fabric port is dropped for good (the plan says so).
- **The port is its own release** under [STABILITY.md](STABILITY.md): its own signed record, its own gate run on the port, the
  author's Part 3, and a status row that says what it is. The main build's promises stay about the main build.
- **2026-12-10, asked by the author:** the port publishes from the same tag as the main build, under the same version
  number (answers open question 4: `X.Y.Z-1.20.1`). Its gate and Part 3 boxes are a section of that release's record, not
  a record of its own, and the record names its channel.
- **2026-12-10, the author:** the ports release with 2.9.0, and Create 6.0.8 is the lowest version supported, being the only
  one tested (answers open question 2; `mods.toml` already asks for `[6.0.8,6.1)`).
- **2026-12-10, wave 7 done.** The remaining GameTest classes are carried, except those about Sable, the flywheel parts,
  optional mods not wired up, the tutorial video and 1.21's own codecs; the simulation's tests run on Java 17 (`simTest`).
  It found two port bugs, both fixed: pipes could not feed the Flare Stack, and a corrupted Flare Stack save threw. The
  figures of the last run are in `forge1201/PORT-STATUS.md`.
- **2026-12-12, asked by the author:** the engine flywheel parts are in the port (Cast and Dual-Mass Flywheel, the addon
  flywheel and its data map, their recipes, Ponder page, advancement and tests), which ends the exclusion above.
  `FlywheelSpec` did not have to move into `sim/`.

### Tier 2: a design written, waiting for the author

#### Split crank pins (UnknownUser, "split crankshaft-pins", 2026-12-06)

**Built 2026-12-11, the author's go-ahead, not as designed below** (the author asked for "some kind of modification or attachment to
any existing throw that lets you modify 2 angles instead of 1"). A **Split Pin** item goes on a cylinder that has a rod (a block state
`split_pin`, in the parts slots after the rod); the throw gets a second value box, the **Split Pin Angle** in 5 degree steps, shown while
a rod on it has a pin; that rod's top dead centre is the throw's own less the split angle. `FiringPlanner` chooses the split angles of
throws that have such a rod, in the smooth style; nothing else changed in the plan, and a plan with none draws the same random numbers
as before. Nothing in `sim/` moved. Surveyed in `SplitPinPlannerTest`: V-twins at 45, 60, 75 and 90, a V4 and a V6 at 60 and 90 all
reach even firing on split pins, and the V-twins do not without. Open: the Ponder page and the goggle line for the angle, the model of
the stub and the item's texture (the author judges both), and whether a throw with three or four rods wants more than one split angle.
The design as first written follows.

**2026-12-11, later:** the Ponder page is built (`split_pin`, `SplitPinScenes`, held by `SplitPinPonderTest`), and the item is now a
model of the forged part (two steel half-pins on a cast-iron web, `tools/models/cylinder.py`) in place of the flat texture; the
author still judges it. Still open: the goggle line for the angle and the stub's model.

**2026-12-11, redone at the author's word** (the pin goes on the throw, not on a cylinder, and it changes how the rods look): the
Split Pin is now a block state of the four Crank Throws (`split_pin`, removed from both cylinders, which halves their states; the
throws' states double), fitted and taken off by hand with `PartInstallation`. The throw is drawn as a hub (`tools/models/crank.py`,
`split_hub`) and two half-length pins each with its web (`split_low`, `split_high`) turned half the split angle either side of the
throw angle, and the two rods lie side by side along the shaft (`EnginePoses.SPLIT_ROD_SETBACK`); the brass stub is gone. Which rod
rides which pin is read from the cylinders (`SplitPins`): of exactly two cylinders on the throw, not straight across from each other,
the one whose bank is ahead rides the pin ahead (+0.5 of the angle) and the other the pin behind (-0.5); else both ride the middle.
Read from where they stand and not stored, a turned or mirrored blueprint keeps its engine with no change to the angle.
`FiringPlanner.Cylinder` takes that share in place of a flag. Goggles on a throw and on a cylinder say it (`SplitPinGoggles`).

A V-twin to a V4, and close to a V6, fires unevenly on a plain crank; a split pin offsets the two rods that share a pin by some
angle so the engine fires evenly. The request is the Ford Essex and Taunus V4s.

- **Check first, no building:** `FiringPlanner` sets each throw's angle in `THROW_STEP` = 15 degree steps, and each lobe's angle in
  `LOBE_STEP` = 7.5. A test over the common layouts (V-twin at 45, 60, 75 and 90 degrees; V4 at 60 and 90; V6 at 60 and 90; the diagonal
  vee) prints, for each, the firing intervals the planner can reach against the even ideal of 720 divided by the cylinder count. If every
  case already reaches the ideal, **the answer is that the mod already gives it**, and the work is a Ponder note and a reply.
- **If some cases do not reach it,** the cause is the step: a real split pin is an offset of a few degrees that a 15 degree throw
  step cannot make. The additive fix is a finer step on the throw (5 degrees, in the Timing Tool's range), which keeps every
  saved angle valid since 15 is a multiple of 5, and does not re-plan existing engines; an engine re-planned by a player may find
  a finer optimum. No block, and no new dial. A pin that really carries two rods at once (two cylinders on one throw) is a
  different change to the layout scanner and is not proposed.
- **Where it sits:** beside the balanced crank, but it does not need it.
- **Tests:** the survey as a test with fixed expectations, the planner's existing tests, `compat/` untouched, blueprint round trip
  for a throw at a new angle.

#### Diesel runaway when the turbo is damaged (CoalDusty, 2026-12-07; wear mode only)

**Done (2026-12-09; the author's go-ahead: "work on diesel runaways").** Built as below with these settled: replacing the turbo is the
only repair; no separate fuel cut-off; a Throttle's idle stop cannot close fully (5% at least), so on a leaking engine that lowest
stop with no signal counts as shut. The flow is not proportional to boost below half a bar: it holds there, or an idling engine
with its fuel shut could not run away. Figures are in [WEAR.md](WEAR.md). Not looked at or listened to in a client.

The post gives only the title. On a real diesel a failing turbo seal lets oil into the intake, the engine burns it as extra fuel
and the governor cannot stop it, since it does not control that fuel. This is a failure mode, so it exists in wear mode only; with
the mode off nothing changes and a test shows it. It overturns one line of `TurboWear`'s contract, "a failure never harms the
engine", and so needs the author's yes by name.

- **The trigger.** A worn turbo fails today by making no boost. Beyond that, a turbo worn past `Wear.FAILURE_FROM` on a
  compression-ignition engine (a diesel, or any engine without a spark; a spark engine's burn is limited by its air and ignition, and
  whether one can run away this way is checked first, so the proposal is diesels only) has a small chance per second, rising with its wear and its boost (the same terms as `TurboWear.failureChance`), of a
  **seal leak**: a state of the turbo, saved, not a new part.
- **What it does.** While leaking, the engine draws extra fuel that the injector does not meter: a flow proportional to boost and to
  how worn the turbo is, burned as used oil's fuel spec (22 energy to the mB). It rises as the engine speeds up, so it can carry
  the engine past its governor's setting. It consumes the engine's own oil (from the Sump if one is fitted), so the oil film drops
  and the existing dry-oil wear follows without any new damage. It ends when the oil is gone, the air is cut, or the turbo is replaced.
- **How a player stops it.** Close the Throttle block on the intake if it can be closed fully (checked first; it would be the air cut a
  diesel otherwise lacks), or break the intake pipe. The goggles say "Turbo seal leaking: oil is being burned" the moment it starts, and the engine's note
  and smoke say it too: thick black smoke and a rising whine, with its own particles (a failure reads at range by its particles).
- **What it breaks.** Nothing new: past its redline the engine's existing wear mode failures (a thrown rod) apply as they do for any
  over-revving. The runaway does not add a failure of its own beyond the leak.
- **Open for the author:** the chance and the flow figures; whether the leak can be repaired in place (a seal part) or only by
  replacing the turbo; and whether the governor and the Throttle block are the whole answer or a fuel cut-off is wanted.
- **Tests:** with the mode off nothing moves (`compat/` untouched); with it on, a worn turbo on a diesel leaks, a spark engine does
  not, the throttle closes it, saved and reloaded it persists; `TurboWear` unit tests and pitest.

#### Benchtop designer for smaller motors (Freskshell, "Smaller motors with benchtop design", 2026-12-06)

A workbench with a 3D panel where an engine is built from parts at 1/2, 1/4 or 1/8 size and comes out as an item for a deployer
line, with power falling with size. The largest request, and the one most likely to be answered without building.

- **What already covers it:** Create: Pocket Sized shrinks blocks, so a small engine built from this mod's blocks already exists
  (a row in [COMPAT.md](COMPAT.md) is green at 0.32.0), and the mod's own blueprints already let a design be saved, shared as
  text and built. The author's 2.5 note applies: output, fuel use, wear and pollution do **not** scale with size.
- **First do the Pocket Sized pass the roadmap already owes** (rerun the row at 0.40.3, which players use, and check how a
  pocket-sized engine looks and sounds). The honest answer to the thread rests on what that finds.
- **If the author sees a gap,** the smallest build is a *Blueprint Table*: a block that takes a saved blueprint and prints a
  packed engine item that unpacks into the world, with no scaling in the simulation (so no power curve) and the size left to Pocket
  Sized. Anything that scales the engine itself breaks the 2.5 note and the Declined entry on stacked or resized cylinders, and is
  not proposed.
- **Recommended:** answer in the thread that Pocket Sized covers the size and blueprints cover the design; build nothing.

**Moved to 3.0 (author, 2026-12-20).** It is built in the 3.0 release, not 2.9 or 2.10; see "3.0 Clean Slate". Nothing here changes except the version.

**Plan (author, 2026-12-13): build it.** The author wants small engines that fit compact vehicles, and decided: a **3D editor
at the designer** (not "build full size and pack"); sizes **1/2, 1/4 and 1/8**; output **above what volume gives** (more than 35% at
1/2), with the rotary's niche kept some other way; **one engine per casing** (coupled crank lines are not packed together); it
**looks like the engine**, the running miniature itself, not a casing; it **unpacks to full size**; and **other mods' blocks** work
in a design (named: Bits 'n' Bobs flanged cogwheels with chains and belts, Create: Connected Fluid Vessels and Item Silos). **Packing
happens only at the designer, and only an engine packs**, never an ordinary contraption. Revised the same day: the first draft had 35%
at 1/2, a plain casing, and unpacking, other mods' blocks and where packing happens left open. The bullets above are
the 2026-12-06 reading and stay as written. Pocket Sized remains the answer for shrinking an engine already standing in the world,
and the 2.5 note still holds for it; this is a new block beside it. Nothing that exists changes: new blocks and items only, so no
guard moves. It is not a reopening of the Declined entry on extended or stacked cylinders: no cylinder changes size against its
rod, the whole design shrinks evenly inside a new block. The Won't-do two-rod crank stays closed.

What a player sees:

- **Benchtop Designer**, a workbench block. Its screen is a 3D grid: orbit, zoom, slice by layer; blocks are placed, turned and removed
  with the mouse, taken from the designer's own inventory (free in creative). The designer runs the real scanner on the design, so a
  design is valid exactly when the same blocks would run in the world. The panel shows what the goggles would (cylinders, firing
  score, rating and fuel use at the chosen size) and marks the part at fault (no head, no feed). Size chooser: 1/2, 1/4, 1/8.
- **Saving:** designs are blueprint strings (the existing codec and its server-side import checks), and any blueprint loads into
  the designer, so an engine first built full size in the world can be packed too. This covers the thread's "save the schematic".
- **One engine per casing:** one crank line or one rotor line. A design whose lines are geared 1:1 together (one coupled engine in
  the world) is refused, with the reason; each line is packed alone and coupled outside.
- **Only engines pack, and only at the designer.** The designer refuses a design in which the scanner finds no working engine, and every
  block in it must belong to that engine: one of its parts, on the drive line from the crank to the output shaft, on a fluid line
  to one of its feeds, or (carried blocks) touching one of those. A loose block, or a design that is really a storage box, a farm or
  a Create contraption with an engine bolted on, is refused and the offending blocks are marked. Nothing else packs: no wrench, item
  or survival path packs a structure standing in the world.
- **What a design may hold**, sorted by what a block does, not by which mod it comes from:
  1. This mod's engine blocks, working as they do in the world.
  2. Anything Create's rotation propagation joins: shafts, cogs, gearboxes, belts, and other mods' kinetic blocks that join
     Create's networks, such as Bits 'n' Bobs flanged cogwheels and chain drives. They carry the crank to the output shaft; the
     ratio is worked out once, at pack time, through Create's own propagation (the reflection `CrankCoupling` already uses), and
     they turn in the miniature.
  3. Fluid stores and pipes: any block with the fluid capability (Create tanks, Create: Connected Fluid Vessels) and pipes. Inside
     a pack, the stores that pipes join to a fuel feed (or to oil or coolant) are its tank; flow is not simulated pipe by pipe. The
     casing's inlet fills them.
  4. Everything else is carried, if it touches the engine or one of its lines: drawn in the miniature, saved with its data, given
     back on unpacking, with no job. An Item Silo is here: it keeps its contents, which cannot be reached while packed.

  Refused: another packed engine (no packs in packs), anything that makes power (motors, steam engines, other mods' generators),
  contraption and train blocks, and a design whose saved data passes the blueprint cap (1 MiB unpacked, as for imports), which
  also keeps a pack from compressing storage without limit. The allowed and refused lists are block tags, so packs can extend
  them.
- **Ports:** the design's bounding box is the casing. A pipe that reaches the box edge becomes a fluid inlet on that face of the
  packed engine; an air intake or exhaust outlet on the edge becomes the intake or exhaust port; the shaft that reaches the edge
  (straight off the crank, or through gears, belts or chains) becomes the output shaft, the thread's open question. A Throttle
  block in the design takes redstone on that face. No new hose item: a Create pipe connects to the port face.
- **Making it:** the designer prints an **Engine Plan** item (design plus size). Built by hand at the designer with every part in its
  inventory, or on a deployer line: a casing on a belt, deployers apply the plan's parts in order (Create's
  `DeployerRecipeSearchEvent`, present on both loaders), one part per step, the item listing what is left. The result is a
  **Packed Engine** item that places as a block.
- **It looks like the engine:** the block is the design in miniature, at its size, running. Still blocks (any mod's models) are
  baked into one mesh at pack time, the way Create's schematic preview draws a schematic. Moving parts (crank, pistons, rods,
  cams, turbos, cogs, belts, chains) are drawn by their own renderers at scale and driven by the pack's simulation; Create draws
  moving contraptions through Flywheel's embedded visuals with a transform, and the pack uses the same with a scale. A part whose
  renderer misbehaves in the virtual world is drawn still; far away, only the baked mesh is drawn. Smoke, flame and failure
  particles come out of the scaled ports, smaller. Footprint: the design box times the size, rounded up per axis, at least one
  block; bigger footprints are a multiblock (1x1x1, 2x1x1, 2x1x2, as the thread asks).
- **Hitbox:** outline and collision are the design's own shapes, scaled, joined and spread over the multiblock's cells, worked out
  at pack time and saved. A test holds them to the scaled parts, as `HitboxFitTest` does for the parts themselves. Goggles and the
  wrench work on any part of it.
- **Sound and goggles:** the design's own note, quieter and higher as it shrinks (the author judges by ear); the design's readouts.
- **Wear mode:** parts wear inside it; they are serviced at the designer (the pack goes back in, worn parts are swapped in the
  editor) or by unpacking it.
- **Unpacking:** sneak and wrench the pack. If the full-size box is clear and the player could place every block there (each
  placement goes through the usual place event, so claim mods are honoured), the engine is set down full size with every block's
  data (wear, paint, fuel, gears, a silo's contents), and the empty casing drops. Otherwise it refuses and names the first blocked
  spot. Repacking goes through the designer: load the engine's blueprint and assemble again, reusing that casing. Nothing may be made
  or lost across packing, unpacking and repacking; a test holds that.
  *2026-12-26 (author asked for it to be clearer how a pack works and how to unpack one):* the full-size box holds the casing
  and reaches away from the player (`PackUnpackPlan`), and is outlined, blockers in red, while a wrench is held on a pack
  (`PackUnpackPreview`). An empty-hand right-click says how to start, feed, control and unpack it (`PackGuide`), and the
  goggles and item tooltips name the unpack and the room it takes. With no room, the designer's Clear gives the parts back.

**Power, and keeping the rotary's niche.** First figures, none approved, all in one data file so the author can tune after
playing:

| Size | Output | Fuel per SU | Cooling | Casing | A gasoline four (about 20k SU full size) |
| --- | --- | --- | --- | --- | --- |
| 1/2 | 60% | +10% | 50% | brass tier | about 12k SU |
| 1/4 | 35% | +20% | 25% | precision mechanism tier | about 7k SU |
| 1/8 | 20% | +35% | 12% | end-game tier | about 4k SU |

That is far denser per block than any full build: a four that fills 72 blocks makes about 4k SU from one block at 1/8. What keeps
the rotary in its place, proposed together:

- **Rotaries pack too,** at the same figures, so at every size a packed rotary is still the most compact engine for its SU; the
  niche holds size for size.
- **Heat.** A pack sheds heat through a smaller surface: its radiators work at the Cooling figure while it makes the Output figure.
  Under sustained full load it meets the existing soft overheating power loss (no new failure) unless its design carries more
  cooling than the full-size engine would need. Bursts, as a vehicle drives, are fine; running a factory flat out is not where a
  pack shines. A full-size rotary has no such limit.
- **Running costs:** fuel per SU rises as size falls, the casing climbs a tier per size, and repairs need the designer or unpacking.
- **The check (stage 5):** on the dyno, a 1/2 piston pack must not beat a full-size rotary of the same SU on sustained SU per block
  at the same fuel. If it does, the Cooling figure moves first.

The simulation is not touched if the scales can be applied from outside: displacement and shot by Output, friction for the fuel
penalty, where `part_stats` are applied (outside `engine/sim`; the 0.1 floor of `part_stats` does not bind, since the pack's
multiplier is its own), and the Cooling figure where radiator capacity is handed to the simulation. If `CylinderSpec` refuses the
smaller scales, or cooling can only be scaled inside `engine/sim`, that is a sim change and needs pitest. Check both first.

Stages (each one ships and commits alone):

0. **Spike, small; it decides the rest.** Run `EngineScanner.scan` and `EngineController` on a catnip `SchematicLevel` (a real
   `Level`, shipped in Ponder on both loaders: 1.0.82 for NeoForge 1.21.1, 1.0.91 for Forge 1.20.1) holding a design, on the server,
   with fuel, air and the shaft bridged to the packed block, and walk Create's rotation propagation inside it for a gear ratio. List
   every place the scanner or the inputs reach outside the wrapped level (neighbour lookups, world fluids, pollution, altitude) and
   give each an adapter. Done when a GameTest shows a packed one-cylinder design running and publishing its scaled SU.
   **Started 2026-12-21** (`PackSpikeGameTests`, passing on NeoForge 1.21.1). Found so far:
   - `EngineScanner.scan` on a plain `SchematicLevel` anchored a million blocks from any loaded chunk gives the same cylinder, crank
     segment, port, cam line, head and member counts as the same engine built in the world, and is not `incomplete`. The level's
     cells read as loaded wherever the anchor is, so no `isLoaded` adapter is needed.
   - The design's crankshaft block entity belongs to the design level (`getLevel()` is the `SchematicLevel`), takes
     `adoptLayout` with a scanned layout, hosts an `EngineController`, and ticks 40 times by hand with a summary and no exception.
   - `EngineTopology` is bound to the server level (`WorldAttached`, `LevelTickEvent`), and a design level is never ticked, so a pack
     has to scan, adopt the layout and tick its own crank itself: it cannot lean on the world's topology index.
   - **2026-12-22, the engine runs in a design level.** A one-cylinder diesel copied into a `SchematicLevel`, given a crank already
     turning and ticked by hand, reaches `RUNNING` on its own fuel and air and offers stress capacity (`aDesignEngineRunsOnItsOwn`).
     What it took, each a thing stage 1 must keep:
     - **A design level has no chunks.** Its chunk source answers every lookup with an empty chunk, so `LoadedBlocks.blockEntity`
       found nothing and the cylinders saw no fuel (cause `NO_FUEL` with 250 mB in the head). `LoadedBlocks` now falls back to
       `level.getBlockEntity` for a `SchematicLevel`; every other reach uses `isLoaded`, which already answers yes there. This is
       the only adapter the controller needed.
     - **No neighbour updates.** `setBlock` in a design level does not re-derive a state from its neighbours, so a chain drive
       placed by hand is not joined to the next. A pack fills its level from a blueprint's final states (the test copies them from
       an engine built in the world, with block entity data), never by placing.
     - **Gear ratios** are read through Create's propagation in a level nothing ticks: `GearRatios.from` (the walk `CrankCoupling`
       makes, returning each block's signed speed against the crank) gives the cam half the crank's speed. The pack sets each
       kinetic block's speed from it every tick (`setSpeed`), since no network does; the controller reads the cam through
       `getTheoreticalSpeed`.
     - **Starting.** No network runs inside, so a starter or the creative motor in a design does nothing, and the test engine's
       starter was left engaged by its redstone block (`CRANKING`, never `RUNNING`) until that block was removed. The pack starts
       the engine by handing `adoptLayout` a `Motion` with the crank already turning; its own starter will do the same.
     - **Not read yet:** publishing through the real kinetic network of the world is stage 1: nothing here reaches the world yet.
   - **2026-12-22, the reaches outside the design level, each with its adapter.** An engine reads the world in three places
     (`EngineAmbient` and `EngineExhaust`), all of which would have read the far-off design cell. `EngineAnchor` (the level and
     block the pack stands in) now answers all three: a crank given one with `anchorTo` before `adoptLayout` takes its air
     thickness from the anchor's height (Sable's pressure included), its intake temperature from the anchor's biome, and its
     intake dirt and exhaust pollution at the anchor. No anchor, no change: an engine in the world reads its own cell as before
     (`aDesignEngineReadsTheWorldAtItsAnchor`). Not an adapter yet, left for stage 1 because each belongs to the packed block: the
     wet check (`watchWorldWater` reads Sable on the design cell, so a pack on a Sable structure is not seen to go under;
     the pack block's own water test is what stops it, "never runs underwater"), and the rebuild path (`EngineController.tick`
     asks `EngineTopology.rebuild` of the world's index, which a design level is not in: a pack rescans itself).
   - **2026-12-22, scaling needs no change to `engine/sim`.** Both questions the plan said to check first are answered:
     - `PartStats.apply` takes any scale (the 0.1 floor is the data map codec's, not the arithmetic's), so a pack hands each
       cylinder displacement, fuel per shot and friction scales by the Output figure; a four-cylinder crude engine's dyno peak follows it
       (`PackScaleTest`: 0.60, 0.35 and 0.20 land within a tenth of the share, the 1/8 at 0.187 because pumping loss does not
       scale; stage 5 sets the Output figures to land the shares they promise). `CylinderSpec` refuses nothing.
     - Cooling goes through `Radiator.Supply`, which `RadiatorBank` implements outside the sim: a pack wraps it and scales
       `quality`. `Radiator.shed` is linear in quality, so a 12% quality sheds 12%. One thing to handle in stage 1: `boiled`
       divides by quality, so a scaled quality boils more coolant per heat shed; the wrapper scales what `ran` reports back to
       match, or the pack's coolant is not a tank at all and nothing boils.
   - **Done when** a GameTest shows a packed one-cylinder design running and publishing its scaled SU. The running half is done,
     and the scale is shown in the simulation; publishing the scaled SU needs the packed block that stage 1 builds, so that half
     moves there.
1. **Packed Engine and its runtime, no editor yet:** the designer block with a plain blueprint slot (paste a
   string, press pack) standing in for the editor, so packing is at the designer from the first build; the one-engine and engines-only
   rules (a contraption, a loose block and a coupled pair are refused, each a test), footprint and multiblock, ports, scaling and heat, the miniature (baked mesh plus this mod's moving parts), hitbox, sound,
   goggles, save and reload, wear, unpacking. Tests: GameTests (runs; scaled rating; ports feed and exhaust; overheats under
   sustained load; survives reload; unpacks and repacks with nothing made or lost; wear mode off moves nothing) and unit tests for
   footprint, scale and outline arithmetic.
   **Started 2026-12-22.** Done so far, each with its tests:
   - **Sizes and footprint** (`PackSize`, `PackSizeTest`): 1/2, 1/4 and 1/8 with the first-proposal figures of the table above in
     one place, and a design box's footprint (each edge divided by the size, rounded up, never below one block). The 8x3x3 four of
     the thread stands in 4x2x2 cells at 1/2, 2x1x1 at 1/4 and 1x1x1 at 1/8.
   - **What may be packed** (`PackRules`, `PackRulesGameTests`): the designer's check, run through the real scanner. Every block of a
     design gets a role: *engine* (the scanner's own members), *drive* (joined to the crank by Create's propagation, read through
     `GearRatios`), *fluid* (`EngineAttachments`, the pipes, pumps, valves, tanks and Black Boxes the blueprint already finds),
     *carried* (touching one of those, one step and no further, so a chain of loose blocks never joins in), or *loose*. A design is
     refused, with the reason and the blocks to mark, when it holds no working engine, more than one engine (the first listed stays,
     the second's blocks are marked), a coupled pair (`lines > 1`), a refused block (the `create_engines:pack_refused` block tag, or
     any generator that is not one of the engine's own parts: a creative motor on the drive line is the test) or a loose block. The
     test engine's own creative motor is a generator too, so a design is built without it; the pack starts the engine itself.
     The test template's barrier wall is not a design. The 1 MiB cap is held where the design is saved, below.
   - **A design as a pack keeps it** (`PackedDesign`, `PackedDesignGameTests`): every block's final state and full block entity data
     (head fuel and the rest come back), counted from the design's lowest corner, saved as one NBT compound and rebuilt into a
     `SchematicLevel` by setting final states first and loading data second, as the spike found it must be. A design read back scans
     as the same engine. Capped at 1 MiB of NBT and 32768 blocks; reading refuses, whole and with `IllegalArgumentException`, an
     unregistered or badly named block, a place outside the size, a bad size, too many blocks or too much data (a test per case).
   - **A design running at a size** (`PackedEngine`, `EngineScale`, `PackedEngineGameTests`, `EngineScaleTest`): the runtime the
     packed block will tick. It fills a design level from a `PackedDesign`, asks `PackRules` for the engine, hands the crank an
     `EngineAnchor` (now carrying an `EngineScale`) and adopts the layout with the crank already turning (300 rpm), then each
     tick sets the drive line's speeds from the crank's through `GearRatios` and ticks the crank. A design with no accepted
     engine does not start. The size reaches the engine from outside `engine/sim`: `EngineController` applies `EngineScale` to
     each cylinder's spec (swept volume and shot by the output, both frictions by output times the fuel penalty, as
     `PackSize.scale()` gives them) and wraps the radiators so quality scales by the cooling share and the boil each radiator is
     told is scaled back to the heat it really shed (the `boiled` point the spike found). An engine in the world has the full
     scale, which hands back the same spec and supply, so no existing build changes. Tests: at 1/2, 1/4 and 1/8 the design runs
     and offers less capacity each step; two packs of one design keep their own fuel; arithmetic of the scale and the radiator
     wrapper. Heat under sustained load is shown with the packed block, where it can be run for long.
   - **The packed block** (`PackedEngineBlock`, `PackedEngineBlockEntity`, `CEPackBlocks`, `PackedBlockGameTests`): a directional
     kinetic block with its shaft on the face it points at, holding a `PackedDesign` and a size. On the server it starts a
     `PackedEngine` on its first tick, ticks it, and offers the engine's speed and capacity to the network on its output face as a
     crankshaft does (`aPackedBlockTurnsTheShaftOnItsFace`: a Create shaft against it turns at its speed). It saves the design as it
     has run, through `PackedEngine.snapshot` (fuel and wear come back, `aPackedBlockKeepsWhatItBurntThroughASave`), and reading a
     damaged or oversized save leaves it idle, not crashed. It is waterloggable and a waterlogged pack offers nothing and is not
     ticked (`aWaterloggedPackDoesNotRun`), which is the pack block's own water test the spike left for stage 1. A design with no
     working engine sits idle (`refused`). For now the output speed is the crank's: the output shaft through gears, belts or
     chains, and which face it is on, come with ports. Breaking it drops its item holding the design
     as it has run (the `create_engines:packed_design` data component, set from the block entity's implicit components and copied by
     its loot table), and placing that item restores design and size (`aBrokenPackDropsItsDesignAndPlacingItBringsItBack`), so
     nothing is lost on a break. The item is last in the creative tab, empty and doing nothing: nothing else makes one until the designer does (stage 3 gives the
     Engine Plan and the finished Packed Engine their recipes). It has a short Ponder page (`PackScenes`, on the Blueprint's
     base plate), which `PonderIndexTest` asks of every item; stage 5 rewrites it once the designer exists. The model (drawn
     2026-12-24) is a brass frame round dark plates, with the shaft's bore on the output face; it fills its block, so the
     outline is the full block. A pack holding a design is drawn as the miniature instead.
   - **The Benchtop Designer** (`BenchtopDesignerBlock`, `BenchtopDesigner`, `PartPayment`, `BenchtopDesignerGameTests`): the only place a design is
     packed. Use a recorded Blueprint on it and it lays the blueprint's blocks out in a design level (final states, then each
     block's dials, as the builder sets them), asks `PackRules` whether they are one engine and nothing else, takes the parts from
     the player (a creative player pays nothing; the bill is the one the blueprint builder pays, now `PartPayment`, shared, so
     a worn part does not pay) and hands back a Packed Engine item holding the design at the designer's size. Use it with an empty
     hand to cycle the size 1/2, 1/4, 1/8 (the `size` block state). It stands in for the editor: stage 2 replaces the blueprint in
     the hand, and stage 3 the parts in the pockets, with the plan item and deployers. A refused pack takes nothing and names
     why and the blocks at fault (no engine, several, a coupled pair, refused blocks, loose blocks; each in the lang file),
     and a design over the 1 MiB or block cap is refused. A blueprint holds only the engine's own parts, so a pack made from one
     starts with no fuel: it takes fuel through the ports, still to do. Tests: a creative player packs at each size and the item
     starts and runs; a survival player pays for every part, one short is refused and takes nothing; a lone cylinder (no engine),
     two engines and damaged text are each refused with the reason; the block cycles its size and packs what it is used with at
     that size. It has a Ponder page (`PackScenes.designer`).
     **Renamed and drawn (author, 2026-12-24):** first built as the Engine Bench, it is the Benchtop Designer everywhere,
     its ID (`benchtop_designer`) and classes included; it is in no release, so nothing is migrated. Its model is a brass
     cabinet with a drawer at the front, a drafting mat, a screen at the back and a model engine that shrinks with the pack
     size. It faces whoever places it, and its outline follows the model (`PartBoxes.BENCHTOP_DESIGNER`, `HitboxFitTest`).
   - **Unpacking** (`PackUnpacker`, `PackUnpackGameTests`): sneak and wrench a pack (`PackedEngineBlock.onSneakWrenched`; an empty
     casing is picked up as any wrenched block is). The design's box is laid out with its lowest corner where the pack stands and
     its axes the world's (a turn to the pack's facing is not done: the design keeps the way it was built), every block with its
     final state set without neighbour updates and then its whole saved data as the pack had run it (fuel burnt down, wear),
     minus the speed, source and network a design level wrote, which Create works out again. It is all or nothing: a box not
     loaded, a cell that is not air or replaceable or has a mob or player in a solid block's place, or a cell the player may
     not build in (spawn protection, then the ordinary place event for claim mods) refuses with the first five cells named, and
     nothing changes, takes or hands back. On success the pack goes without a drop and the empty casing goes to the player's
     inventory (or their feet). Tests: every block returns in its state and the head keeps the fuel it had burnt down to (not a
     full tank); the blocks taken from the world again are the same box and blocks and the designer's check still accepts them
     (repacking loses and makes nothing); an engine unpacked and given its motor starts and runs in the world; a stone in the box,
     and a vetoed place event, each refuse, name the cell and change nothing; an empty casing is not unpacked.
   - **Ports: fuel in, the output shaft through gears** (`PackPorts`, `PackedFluidPort`, `PackPortsGameTests`). The design's
     bounding box is the casing. A pipe, pump, valve or tank on its edge and open outwards makes that face a fluid inlet; a design
     with no such pipe (a blueprint holds none unless the engine had them) takes fluid on every face, so a pack can always be
     fuelled. The packed block answers the fluid capability on each face with one handler made once (a capability answered `null`
     is remembered, so the handler answers with whatever the pack holds then) that fills every head, rotor housing, oil pan and
     radiator of the design as one: fuel, oil and coolant each go where the engine takes them in the world, with no flow
     simulated pipe by pipe. The output shaft is the drive-line block whose shaft leaves the box, preferring one past the engine's
     own blocks (the end of a gear train or chain; a cam's shaft end is never it) to the crank's own end; the pack offers the
     crank's speed times that block's ratio through Create's propagation. Not done: stores that pipes join as the pack's tank
     (Create tanks and Connected Fluid Vessels count at stage 4), the Throttle's redstone face, intake and exhaust ports as faces,
     and the shaft leaving through the block's facing (the design keeps the way it was built, so the block's `FACING` still names
     the shaft face and a design whose shaft leaves elsewhere is not turned to match).
   - **Goggles and wear** (`PackedEngineBlockEntity`, `PackWearGameTests`). Goggles on a pack show its size and what the size
     does (output, extra fuel, cooling, from `PackSize`), then the engine's own readout, the one a crankshaft shows
     (`CrankshaftBlockEntity.addEngineTooltip`, now public), then Create's kinetic lines. The pack keeps the engine's
     `EngineSummary` as it changes and sends it in the client update (the design itself is never sent), so goggles need no
     second source of truth; a design with no engine says so, and a pack with no design claims no readout (a claim with no
     lines crashes Create's overlay, so the client audit holds that). Wear needed no code: the parts inside a pack wear through
     the same `WearKeeper` as in the world, at the world's rates (the pack's size does not scale wear), the wear is part of the
     design a pack saves, and with the mode off nothing moves. One thing did need code: an engine reads the wear mode once, when it
     is built, and asks the world's topology index to rebuild it when the mode is switched, which a design level is not in, so a
     pack whose mode was switched would have stopped for good. `PackedEngine.stale` says so and the packed block starts the pack
     again from its own snapshot (the "a pack rescans itself" item of the spike). Tests: a pack carries on when the mode is
     switched; parts wear in wear mode and a pack started from the saved
     design carries the same total; nothing wears with the mode off; the update a client gets holds the figures and the size
     and not the design. Servicing worn parts waits for the editor (stage 2): at the designer, or by unpacking.
   - **The casing** (`PackCasing`, `PackedPartBlock`, `PackedEngineItem`, `PackCasingGameTests`). A pack stands in the design's
     box at its size, each edge rounded up, at most 256 cells (`PackSize.MAX_CELLS`; the designer refuses more). The pack itself is
     in the cell where the design's output shaft leaves, and turns to that face, so the shaft is where the design has it and the
     wrench no longer turns a designed pack; the other cells are `create_engines:packed_engine_part`, which has no item. The item
     puts down the whole casing or nothing (standing on the clicked block, reaching away from the player; claims are asked for
     every cell). Any cell takes fluid, shows the goggles and takes a sneak and wrench; breaking any cell drops the one item;
     water in any cell stops the pack. Unpacking lays the design from the casing's lowest corner.
   - **Outline and collision** (`PackOutline`, `PackView`, `PackOutlineTest`): the design's own shapes at its size, cut into the
     casing's cells and snapped outwards to pixels. Both sides make them from the design as a player sees it, so they are not
     saved: that look (states and update tags, never fuel or contents beyond what a world block shows) goes with a chunk and when
     it changes, not with each update of the figures.
   - **The miniature** (`PackedEngineRenderer`): the still blocks are one mesh, built as Create's schematic preview builds it,
     and the moving parts are drawn by their own renderers (the ones Ponder uses) with the drive line turning at the crank's
     speed; beyond 48 blocks only the mesh is drawn. Smoke, flame and failure particles from a pack are not drawn yet, and
     parts that animate by ticking (a turbo's wheel) stand still.
   - **Sound** (`PackVoiceCrank`): the design's own note, heard from the pack, firing 1.2, 1.4 or 1.6 times as fast as the crank
     turns, out of exhaust runs shrunk with the design, at 0.75, 0.55 or 0.4 of the loudness (`PackSize`). First figures: the
     author judges them by ear. The catch, stall, backfire and mechanical sounds a full engine has are not made by a pack.
   - Goggles showed nothing on a real client, since they asked for the design, which is never sent: fixed with the look above.
   - Left of stage 1: nothing but the particles and sounds named above, with stage 5's art. Repacking at the designer waits for
     the editor (stage 2): a plain Blueprint cannot carry a running engine's fuel and wear back in.
2. **The designer's editor:** the 3D view (drawing the `SchematicLevel` as Ponder does), placing and removing from the inventory, the
   validation panel, the size chooser, blueprint import and export. The server checks every edit (size limit, block tags, as for
   blueprint imports). Tests: codec round trip, hostile packets, a visual smoke shot.
   **Built (2026-12-24).** (`content/pack/designer`, `client/designer`, `DesignerEditorGameTests`, `DesignerCameraTest`.) The build is a
   16 by 10 by 16 `SchematicLevel` kept by the designer block entity, with 20 slots of its own. An edit is the player's real
   interaction with the block in that level, made on the server with the stack on the cursor, so parts are paid for and
   handed back as in the world and no block needed code of its own. The screen's view draws the level with the parts'
   renderers, picks by ray and slices by layer. The designer runs `PackRules` on every change and, while its screen is open,
   runs a fuelled design at its size until its curve is taken; an engine that makes no torque is said to make no power.
   Sneaking changes the size, since an empty hand now opens the editor. Every edit comes in one payload, checked for the
   open menu, the player's reach, the grid and finite figures, at most four a tick. Not done: the rating shows torque and
   power but no fuel use, and nothing marks a part's fault (no head, no feed) beyond what `PackRules` refuses.
3. **Assembly:** by hand at the designer, the deployer line, the plan item, recipes and tier costs, a JEI page.
   **Built (2026-12-24).** (`content/pack/assembly`, `DesignerAssembly`, `PackAssemblyGameTests`.) Each size has a casing item
   that every pack uses up, and that unpacking, or loading the pack back onto the designer, hands back: brass sheets and a brass
   casing, a precision mechanism for each smaller step and a sturdy sheet for 1/8. That item is the empty casing now, in place
   of the empty Packed Engine of stage 1.
   The designer prints an Engine Plan for one paper. A plan holds what a blueprint holds (blocks, how each is turned, fitted
   parts and settings; no fuel, wear or paint), its size and its bill. A Deployer holding it to a casing of its size makes an
   Engine in Assembly and keeps the plan; each Deployer holding the next part, a new one, fits it, and the last leaves a Packed
   Engine. By hand, the plan used on the designer takes the whole bill from the stash and the pockets, and a half-built engine
   used on it comes apart. The designer block and the casings have recipes. JEI and EMI show a page of words, since the
   Deployer's steps are made from the item in front of it. Not done: what an engine in assembly asks for next is on its tooltip
   only.
4. **Other mods' blocks:** Bits 'n' Bobs flanged cogwheels, chains and belts, Create: Connected Fluid Vessels and Item Silos. A
   compat test row each (packed, run, unpacked, nothing lost; chains and cogs turn in the miniature), on each loader that mod ships
   for; then the four kinds above for any block, with the tags as the switch.
   **Built (2026-12-24).** (`PackStores`, `PackedPositions`, `PackStoresGameTests`, `PackCompatGameTests`, the `BitsNBobs` and
   `Connected` rows.) Any block holding fluid that a pipe opens to is on the fluid line, and the pack feeds its heads, pan and
   radiators from those stores; an empty one takes only fuel through the inlet. A multiblock (tank, vessel, silo) and a belt
   keep their own positions counted from the design's corner, and every cell of one does what its busiest cell does. The
   refused tag is the switch; no second "allowed" list was needed, since whatever is not refused and has a job, or touches
   something that has, already packs. Both rows are red for reasons outside packing ([COMPAT.md](COMPAT.md)) and stay out of
   `compatMatrix`. Not looked at: the miniature with either mod's blocks in it.
5. **Balance and finish:** tune the table on the dyno against full builds and rotaries, packed and not; sound by ear; a Ponder
   page; an advancement only if it rewards use (running a 1/8 engine under load, say); the trailer part (`ShowcaseRun` pad and shot,
   caption, edit, `trailer-parts.txt`); docs (LISTING, README feature list, DATA.md for the scale file and tags, COMPAT.md rows, a
   guide page); the Forge 1.20.1 build (rules or overlays for its Ponder, Flywheel and Create versions). The models of the
   designer and the empty casing are done (2026-12-24).
   **Built (2026-12-24).** (`PackSignals`, `PackEffects`, `PackSize.Figures`, the `pack_figures` data map, `PackHeatTest`,
   `PackSignalGameTests`, the Ponder page, the advancement Pocket Power and two trailer shots.) The dyno found the half pack
   beating a twin rotary for the room it takes and running cooler than the engine it was packed from, because only its
   radiators were cut down with its size. Passive cooling from the block is now cut too (`Thermal.setSurface`), the cooling
   shares moved from 0.50 / 0.25 / 0.12 to **0.24 / 0.15 / 0.09**, and each cylinder keeps a little more than its share of
   displacement so the measured output lands on 60 / 35 / 20 percent. Measured on precision fours worked hard: 13 to 20
   percent lost to heat at every size, short of the critical temperature; a half-size precision four then holds about what a
   full twin rotary does (17.2k against 17.7k SU for the same 16 cells). A crude four runs hot and loses nothing. Redstone on
   the faces, exhaust smoke and flame, intake roar and the designer marking faulty parts were added at the same time. Not
   done: the designer still shows no fuel use at size beyond the figures on the size buttons; on Forge 1.20.1 a dedicated
   server does not send the data map to clients. Filming the trailer's pack shots also found that a design whose shaft left
   through a shaft, cogwheel or flywheel on the crank's end got no output face, so a multi-cell pack of the commonest build
   could turn nothing; those parts turning with the crank now carry the pack's shaft (`PackPorts`), and a pack with no shaft
   out of its design never faces into its own casing. The two shots were looked at; nothing else was, and nothing was listened to.
   **Oil plumbing (author, 2026-12-26: "oil plumbing needs to be more ergonomic on packed engines").** Engine oil and coolant go
   in on every face of a pack; fuel only where the design's pipes reach its edge, or anywhere with none, as everything did before.
   A drain gets the used oil of the design's pans and nothing else, where a pump used to draw the heads' fuel first and so never
   reached the used oil. A bucket or Jerry Can works by hand on any cell of the casing (`PackOilGameTests`).
   **Pipes'n Physics (author, 2026-12-26: "make sure tanks on packed engines work properly with mods like pipes n physics").**
   That mod moves fluid by gravity and read a pack as one vessel of fuel, oil and coolant together: it ran them out into any
   lower or emptier tank, and counted the oil and coolant as level, so a tank beside the pack stopped short of filling it. The
   pack's blocks carry its `relay_endpoint` tag, which makes a pack that offers nothing a plain inlet; with the mod loaded
   used oil is drawn only from below or by hand, or it would stop the fuel line (`PipesNPhysicsCompat`). Run with the mod's
   3.4.0 jar (`PackPipesCompatGameTests`); no run loads it by default and it has no compatibility score. Not covered then: an
   engine standing in the world still ran its head oil into an empty tank on its fuel pipe.
   **Heads in the world (author, 2026-12-26: "fix the pipes n physics mod leak with oil in cylinder heads").** Cylinder heads
   and rotor housings carry the same tag, and with the mod loaded give a pipe nothing from any face: they fill from a tank or a
   pump as before, and neither their oil nor their fuel comes back out (`HeadPipesCompatGameTests`). So under that mod a pump
   can no longer empty a head of the wrong fuel; breaking it does.
   **Sumps and Radiators in the world (author, 2026-12-26: "test the sump and radiator with pipes n physics").** A
   Radiator's coolant levelled out into any tank beside or below it, and a sump was read as one vessel of its four tanks: with
   oil and coolant full, a level tank stopped the pilot fuel at 110 of 250 mB. Both carry the tag now. A Radiator gives pipes
   nothing, as a head does; a sump gives its used oil below and by hand only, as a pack does, or that oil stops the line
   filling it (`SumpRadiatorPipesCompatGameTests`). So under that mod a pump on a pan's side no longer draws used oil, and no
   pipe drains a Radiator.
   **The editor reworked, and what the stages above left open (author, 2026-12-24: "fix any visual issues in the benchtop designer
   gui, make it more ergonomic to design an engine", then what is unfinished).** The old screen was photographed first
   (`-PsmokeDesigner`): text ran into the stash's slots, the grid cut across the build from below, what the designer said when it
   refused was hidden behind the screen, one stray click cleared the build, and nothing showed where a block would go.
   - Screen (`DesignerSkin`, `DesignerPanel`, `DesignerFloor`, `DesignerLayers`, `DesignerNotes`): a floor sheet with a compass, a layer
     strip, a pane of verdict and figures with the whole of it on hover, messages over the view, and a Clear that asks again. It
     fits the smallest scaled window, 320 by 240.
   - Working (`DesignerPlacing`, `DesignerGhost`, `DesignerTurns`, `DesignerPick`, `DesignerDials`, `DesignerHistory`): the held block is
     shown where it would stand, by the rule the server places it by, and R turns it; rows by shift and drag; middle click for
     more of a block; dials by Ctrl and the wheel, only the ones the block shows in the world; the wrench and the Timing Tool on
     the build; undo and redo to 32 steps, paid for in parts (a step that would need parts the player lacks names them and does
     nothing; a creative player's step is only a creative player's to take back); pan, zoom at the pointer, show all, next
     corner. The camera and the layer are kept when the screen closes.
   - Figures: fuel at the speed of peak power (`Dynamometer.Measurement.fuel`), the face the shaft leaves by, and whether the
     cylinders fire evenly, from the gaps of the measured run.
   - Fixed on the way: the build was a plain `SchematicLevel`, so a block put where another had stood kept the old one's block entity.
     It is the `DesignLevel` made for that now, which until then only its own test used.
   - Outside the screen: a packed turbo's wheel turns (`PackTurbos`: the pack sends the spool, the client turns the wheel); an engine
     in assembly shows its next part in the corner of its slot (`AssemblyBadge`); a dedicated server on Forge 1.20.1 sends its
     clients the synced data maps, `fuel` as well as `pack_figures` (`DataMapSync`). The catch, stall, squeal, roar and
     afterfire of a pack, listed above as missing, had been made since (`EngineAmbience`, `PackEffects`).
   - Tests: `DesignerToolsGameTests`, `PackTurboGameTests`, `DesignerCameraTest`, `DynamometerExactTest`, and
     `aSentDataMapSaysTheSame` on the port. Not done: the miniature with Bits 'n' Bobs or Create: Connected blocks in it has still
     not been looked at, nothing was listened to, and no client joined a dedicated 1.20.1 server.
   **Tested with other mods, and the packs put right (author, 2026-12-25: "continue the benchtop designer and test it with bits n
   bobs and other mods, and make sure sounds and packed engines work properly too").** `runVisualSmokeTestPacks` photographs and
   logs packs with Create: Bits 'n' Bobs and Create: Connected blocks in them; the results are in [COMPAT.md](COMPAT.md).
   - Designer: belts and Bits 'n' Bobs chains by clicks (`DesignerLinks`, `BitsChains`), its sounds (`DesignOutlet`).
   - Faults found in packs and fixed: one recorded from an engine at work stood still for part of every two seconds, its
     crank remembering the old world's network, so that `GhostRotation` took it for a shaft nothing drives (`PackedDesign.fill`
     drops what was saved of the rotation); a drowned pack went on showing and sounding as if it ran; one that had run dry never
     started again (`PackStarter`); a thrown rod went on firing and was neither heard nor seen (`PackedEngine.rebuild`);
     turbos, superchargers and nitrous were silent (`PackBlowers`); the level of every pack and measuring stayed in memory for
     the session, in Create's table of networks (`DesignLevel.forget`); small packs smoked as far as large engines.
   - Not done: what a pack sounds like was checked by which sounds start, how long they last and their levels in the code, not
     by ear, and no client joined a dedicated 1.20.1 server.

   **More depth (author, 2026-12-25).** From a list of seven ideas the author took the heat forecast, the dyno view and a
   draft mode, asked for rows drawn by dragging in place of more building tools and for the red highlights to be toned down,
   and liked the test run.
   - Rows: a drag with a block or a part repeats the click along a straight line, one step to undo (`DesignerStroke`).
     Alt or the middle button turns the view. Nothing is marked until there is an engine; the marks are corner ticks.
   - Heat forecast: each size is run flat out until its block settles (`SustainedRating`, `DesignerMeasuring`).
   - Dyno tab: curves, a pinned run to compare with, the three sizes (`DesignerDyno`).
   - Run tab: a live copy on a throttle and a load, with its sound (`DesignerTrial`, `BenchRun`, `DesignerRunControls`).
   - Draft mode: a whole build is a draft or it is not. It starts on an empty designer, its parts come from a list on the
     screen (`DraftPalette`, the `draft_parts` tag) and are used by a stand-in that pays and receives nothing
     (`DesignerDraft`). It cannot be packed and drops nothing when the designer is broken; leaving it with something built
     buys every part as a printed plan counts them.

   **Servicing in the wear mode (2026-12-26).** The plan's last open piece: "parts wear inside it; they are serviced at the
   designer". Kits and new parts already worked on the build, being the player's own hand on it, but nothing said that
   anything was worn: an engine with a thrown rod read "Ready to pack" and only made less power.
   - `DesignerWear` reads the worn and failed parts off the blocks, on either side, since a block tells a client its wear for
     the goggles; no packet changed. Wear a Service Kit cannot bring lower (up to 10 percent) is not counted.
   - A failure is the verdict and is marked in the view; worn parts are a row in the pane, listed with their cure when it is
     pointed at, and named under the view when the block is (`DesignerWearText`).
   - Fixed on the way: a gasket or rod fitted on the designer, or a part failing in a pack, put the design's level in the
     engines' table of levels, which keeps it for the session (`EngineTopology.untracked`); hints ran off the top of a small
     window (`DesignerHintPlace`); an open designer kept its figures when the wear mode was switched.
   - Tests: `DesignerWearGameTests`, `DesignerHintPlaceTest`.

   **Starters on packs (author, 2026-12-26: "we need a proper way to use starters on packed engines"; chose a starter on the
   casing).** A pack started itself, and again whenever it could, and a Starter beside it said it touched no engine. The
   self-start is gone (`PackStarter`). A Starter or Heavy Starter against any face of any casing cell, pinion towards it, now
   cranks the engine inside by a full engine's rules: stress on its own drive, redstone or a Hand Crank, the design's
   batteries on a spark engine, never from the pack's own shaft, warming by the heavy one (`PackStarters`, handed to the
   engine as its anchor's `EngineMount`). A running pack stays running through a save; one put down from its item, or that
   has been under water, stands. Packs are in no release, so nothing is migrated. The designer's figures and test run still
   start their copy turning. Tests: `PackStartingGameTests`.

**Size:** very large, the biggest 2.9 item after the port. It stays in 2.9 Tier 2 and can ship stage by stage: stages 0 and 1
alone give small engines from blueprints.

**Open for the author:** the figures; the Discord tag (Planned would fit; tags are the author's to change).

#### Differentials, more depth (author, 2026-12-11; approved in part, Torsen built)

The author asked what more the two 2.8 differentials ([above](#differentials-two-engines-on-one-shaft-one-engine-on-two-loads-author-2026-12-03-proposed))
could do. Approved: a torque-sensing tier, the four summing upgrades, and the vehicle ideas below (to be expanded and settled
with the author before building). Every item is a new block or a new option whose default is today's behaviour, so no existing
build changes ([COMPATIBILITY.md](COMPATIBILITY.md)). Every figure here is a first proposal.

**Decided (author, 2026-12-11): no wear on the driveline.** Wear belongs to engine parts; a clutch pack that wears would be the
first driveline part to, and the Dual-Mass Flywheel would have to follow. The old plan's "in wear mode the pack wears while it
slips" (above) is dropped, and so is the "no clutch wear" gap in "Also saved". Heat or failure effects on a slipping clutch are
not proposed either.

##### A torque-sensing differential (Torsen)

A third differential block, above the brass one in the ladder, whose bias is not a setting but follows the loads, as a Torsen
gear set does. Today's `DifferentialSplit.split` takes a bias dial; this block computes the bias from the **load ratio** of the
two sides instead.

- **The law** (`engine/sim`, a new function beside `split`): let the ratio be the heavier side's load over the lighter's, and the
  **bias ratio** (TBR) the most torque the grippy side may carry over the slipping one. While the ratio is within TBR the
  sides turn together (bias 1, locked); past it the bias falls as TBR over ratio, so a side that loses its load is let go
  smoothly, never in a step. Loads are stress per RPM, which does not depend on speed, so the bias cannot feed back on itself.
- **The dial** is the TBR, a Create value box, 1.5 to 5 (first proposal, default 3). Redstone lock and comparator as the other block;
  the comparator reads slip by the same law.
- **Honest limit, shown in Ponder:** a wheel hanging in the air (counted as `AIRBORNE_TORQUE`) gives a ratio far past any TBR,
  so the grippy side gets TBR times almost nothing. A Torsen helps a wheel that loses some grip, not one lifted off the ground;
  that is the locker's job (the redstone lock, or the auto-lock build in the vehicle section).
- **Build:** unit tests of the law (edges: ratio 1, ratio at TBR, a zero load, non-finite input), a GameTest in
  `DifferentialGameTests` style (loads change, the split follows, no flicker through `FlickerBudget`), pitest, goggle lines,
  a Ponder scene, recipe, model, hitbox, translations.

##### The summing differential, four upgrades

**Built (2026-12-11), unseen in game.** `DifferentialSum` takes a share, a `Dropped` state and `overrun` (60% / 75%); the block has two dials (torque to engine A 30 to 70, overrun clutch off/on, stacked on the same faces), goggle lines per engine and `summing_share_a` / `summing_share_b` Display Link sources. Tests: `DifferentialSumTest`, `SummingUpgradeGameTests` (held cranks and one real engine). Item 4's tests are written (2026-12-12): `SummingTwoEngineGameTests` (a governed spark engine against a governed diesel, an inline twin against a single, one engine starved mid-run with the clutch off and on) and the save and reload in `SummingUpgradeGameTests`. The Ponder page shows both dials. A starved engine coasts down slowly under a light load (about a minute from 150 RPM) before the output settles at half.

All four are on the existing block, default off or even, so a saved build behaves as before.

1. **Torque bias dial** (value box, 30 to 70% to engine A, default 50). Speed stays the mean; the dial weights the **load**
   each engine is handed back. At 50 it is today's half and half. The capacity law generalises cleanly: engine *i* carries
   share *wᵢ* of the output, so the output can carry `min(capA / wA, capB / wB)`, which is `2 × min` at 50/50
   (`DifferentialSum.outputCapacity` and `engineLoad` take the weight). A big engine takes 70%, a helper 30%.
2. **Overrun clutch** (an option on the block, default off). Today a stopped engine gives half the other's speed and carries no
   load, so a stalled or idling partner halves the output. With the clutch on, an engine whose speed falls below a set share of
   the other's (first proposal 60%, released again at 75% so it does not chatter) is dropped: the output turns at the running
   engine's speed, its capacity is that engine's alone, and the dropped one is neither driven nor loaded. The engine and its
   starter are untouched. Changes go through `FlickerBudget`. Goggles say when it is out.
3. **Load-sharing readout.** Goggles list each engine's speed, its share of the output torque, and whether it is carrying
   the output or dropped. A Display Link source for each engine's share, so a dashboard can show who is working.
4. **A test with two real engines.** The 2.8 tests use bare cranks with speeds set by hand. Owed in
   `SummingDifferentialGameTests`: a spark engine and a diesel (unmatched speeds, one governor each), a big and a small one, one
   engine starved of fuel mid-run (with and without the clutch), save and reload. The roadmap's open gap in "Also saved" closes
   with it.

`engine/sim` code changes in `DifferentialSum`, so pitest reruns and `compat/behaviour.txt` and `compat/trajectories.txt` must
not move (the new arguments default to today's figures).

##### Vehicle drivelines (Offroad, Aeronautics, Sable), expanded

What Offroad can and cannot show the differential is settled above: a wheel's air state and brake are read, ice and surface grip
are not, and a traction controller block stays dropped. These build on that without reading Offroad's private fields.

1. **A centre differential: all-wheel drive with a torque split.** A real centre differential splits torque unevenly (a planetary
   gives 40/60 or 30/70), and nothing in the mod does that yet. A **Torque Split** dial (30 to 70%, default 50) on the new block,
   implemented as a weight on the loads in `DifferentialSplit` before the law runs (50 is today's equal torque). Front and rear
   axle differentials hang off its two outputs. **Checked 2026-12-11 (author: plan it, verify first):** `DifferentialLoads` follows
   each network member's `source` chain back to the differential, so wheels behind an axle differential reach the centre one
   through that axle's block, and their stress counts on the right side; the axle's own shares do not depend on the centre's, so
   there is no feedback loop, and `ceiling` is per block, so nesting cannot push a block past Create's speed limit. The read of the code
   says nesting works with no change to the loads. `NestedDifferentialGameTests` (written the same day: a centre
   differential, a front one with two presses on its west output, one press on its east) holds it to that; it ran in the full
   GameTest run with no failure of its own, but that run's log keeps no per-test pass record, so rerun it alone before counting it
   as verified. Known, and faithful to a real open differential: an axle with one side unloaded passes almost no torque, so the
   centre one sees it as nearly unloaded and sends it speed. **Plan (author, 2026-12-11):** the Torque Split dial, the block's goggle
   and Ponder lines, and a GameTest of front, centre and rear together.
2. **A steering input.** Brake steering (a wheel braked by redstone) works but wastes the energy as heat in a brake. A steering
   differential instead **forces the split**: redstone strength on a left face and on a right face shifts the shares to
   `1 - s` and `1 + s`, with `s` the strength over 15 times a limit under 1. The shares always add to 2, so the mean speed is the
   input's, as a differential's is, and the driven side's speed is set rather than found from loads. It sits on top of any tier's
   law, then runs through `capped` and `settle`. The outputs are a new block (steering differential), because the existing one's
   faces and its any-face lock must not change. Counter-rotating propellers and tank-style tracks steer by the same signal.
3. **Props and yaw (Aeronautics, Sable).** A helicopter or twin-prop aircraft with a prop on each output turns by running one faster:
   the steering input is the yaw control, a Linked Controller key through a redstone link. Two props on one differential also
   share an engine's torque evenly with no matching, which is the point of the block. Counter-rotation is one gearbox on one side,
   as Create already does; the `ceiling` rule stops a prop being driven past Create's speed limit.
4. **An automatic locker, as a build and a Ponder page (author, 2026-12-11: plan it).** The comparator-back-into-the-lock loop already works on the 2.8 block.
   A Ponder scene showing the three-block build (differential, comparator, repeater or subtractor to set the threshold) costs
   a scene and nothing else, and answers the dropped traction controller without a new block.
5. **Dashboards.** A Display Link source for the slip and each side's speed, so a vehicle can show wheel slip on a board.

**Built (2026-12-12), unseen in game.** Item 1 is its own block, the **Centre Differential** (the Differential with a
torque split dial), not a dial on the Torsen. Item 2 is the **Steering Differential**: the two free faces beside the input
steer (up, south or east speeds up that side's output), the face opposite the input holds it straight, the dial is the
limit (10 to 90%, default 50), and with no signal both turn at the input speed. Item 3 is its Ponder page; no code of its
own. Item 4's loop was already in the Differential's Ponder page. Item 5: `differential_slip`, `differential_speed_a`,
`differential_speed_b` on every two-output differential; the Summing Differential's share sources, registered but never
attached to the block, are attached too. Tests: `DrivelineSplitTest`, `VehicleDifferentialGameTests`. Still owed: a
front, centre and rear build on wheels, and the steering face choice tried in a real vehicle.

**Redesigned (2026-12-12, author: too like the Torsen), before any release.** The block is now the **Center Differential**
(American spelling, id `center_differential`), laid out as a transfer case: rear output straight through, front output out
one side, a planetary set in a copper drum, and a viscous coupling (`DifferentialSplit.viscous`, bias `1.5s / (1 + 1.5s)`
for an unlocked slip `s`) in place of the lock dial. The notes above describe the first build. Unseen in game. The copper drum is now a square
casing (author: needs to be blocky).

**Ports moved (2026-12-12, author), before any release.** The Center Differential takes the drive in on top and sends it out
the front and rear faces, opposite each other; the straight-through rear output is gone. A bevel pair takes each output off
the planetary set. The Torsen's gear train is redrawn with fewer, longer gears.

**Removed (2026-12-12, author: unnecessary), before any release.** The Steering Differential is gone, with its forced split,
its Ponder page (item 3 with it) and its goggle lines; brake steering on the Differential remains. The Centre Differential
stays. No steering face choice is owed any more.

**Not proposed:** reading Offroad's surface grip or ice (a compat feature of its own, as above), a transfer case with gear ranges
(the Transmission was removed on purpose), and any wear on a differential.

**Open for the author:** the Torsen's name, recipe and its place in the ladder (a precision-mechanism block above the brass
one is the guess); the TBR range and default; whether the steering differential and the Torsen are one block with a mode or two
blocks; the overrun clutch's two thresholds; and which of the vehicle items (1 to 5) go in first. The whole list adds a Ponder
page for each new block, goggle lines, hitboxes, recipes, trailer lines, and changelog entries from the real diff.

### Tier 3: lowest priority

#### Starter with a pinion and ring gear (feyscu, "Starter Motor & Battery System", 2026-12-02)

The starter already runs off a charged battery; the ask is physical: a ring gear on the flywheel, a pinion that slides in when
redstone fires and retracts after, a starter that looks like one. Model and animation work with **no new numbers**.

- **The flywheel problem, solved by not touching flywheels.** The mod has three flywheels (Cast, Dual-Mass, Create's own) and
  Create's cannot be re-modelled. So the ring gear is **its own thin block**, a **Ring Gear**, fitted on the shaft beside any flywheel.
  Because it is a separate block it works with all three, and a flywheel is left as it is.
- **The starter** keeps working with no ring gear, exactly as today (existing worlds). When a Ring Gear sits next to the starter's
  pinion side, the starter's model draws a pinion that slides out and meshes on `starter_engage` and withdraws on `starter_release`,
  both sounds that already exist. Visual only: the crank, torque, battery draw and the engage threshold are unchanged.
- **Open:** whether the pinion's reach clashes with parts beside the starter; the Ring Gear's recipe; and whether it needs to be a
  block at all if the author is happy with the pinion drawn alone.
- **Tests:** the starter with no ring gear is unchanged (the starter and cranking tests pass untouched); the ring gear loads, saves
  and joins the line without altering any rating; model and hitbox (`PartBoxes`, `HitboxFitTest`) for both blocks; a Ponder page, a
  trailer part, the changelog line.
- **Not part of this:** the standalone alternator from the same thread, which stays among the written-down ideas below.

#### Two-strokes (CoalDusty, SilverThorn and Kimmo, "2 stroke engine please?", 2026-12-04)

**No design is written, on purpose: the author is not confident about adding them yet.** What is recorded stays as it was: the
two-stroke cylinder is on the Declined list ("no benefit", 2026-11-21); runic's answer in the thread (every part needs a niche or
it is bloat; a two-stroke would be an early-game option that four-strokes power-creep almost at once; it can be an addon today); and
three options in order of least change: leave it to the addon route, a small early-game two-stroke whose niche is something
four-strokes are bad at (cheap, tiny, starts cold, runs on a fuel mixed with oil) with no fuel-mixing minigame, or none. The addon
API above is the route that is being built either way, and it handles a cycle that repeats every 360 degrees on purpose. The thread's
**pony motor** is, as far as I can see, what a Starter and a battery do already. **Reopening the Declined entry is the author's call**
and no part of this plan.

**Reopened (author, 2026-12-25):** planned for 3.0, see "Two-strokes: the Ported Cylinder" under 3.0 below.

### Won't do

- **Smaller engine with two rods on a crank pin** (SilverThorn, "smaller engine idea", 2026-11-20). **Won't do (author,
  2026-12-06).** It sat against the Declined entry on stacked cylinders and one rod serving one size, and against the rotaries'
  niche. It is closed, and is not to be proposed again without a new reason.
- **Chunk pollution affecting engine air** (SilverThorn, 2026-11-21). Already shipped in 2.5 as polluted intake air and the Air
  Filter; the Discord tag was stale and the author has fixed it. Nothing is open.

### Also saved, and not part of this plan's order

These came from earlier versions' plans, checked against the code and the 2.8.1 tag on 2026-12-06, and are carried here so none is
lost. Each is the author's to place; none is given a tier.

- **Faults heard by ear** (2.4; not built). Knock lands on the firing that knocked, a worn rod knocks in time with the crank, a blown
  gasket chuffs in time with its cylinder; wear mode only, sound only. It could go with the subtitles. **Built 2026-12-12**, not
  heard in game.
- **Heat leftovers beyond the toggle:** whether the Radiator's waste heat can warm a basin above it; the Display Link now gives
  degrees where 2.3 gave another number, so a 2.3 board reads differently (the toggle above does not fix that).
- **Differentials, the unfinished half** (2.8): no sound (clutch wear is decided against, 2026-12-11: no wear on the driveline); the
  lock dial stands in for open and limited-slip tiers, so
  whether limited-slip becomes its own upgrade item, and the dial's range and default, are open; the summing block's tests use bare
  cranks; runs with two real engines came with the upgrades (2026-12-12). The deeper plan is under Tier 2, "Differentials, more depth". The 2.8.0 changelog in [LISTING.md](LISTING.md) still calls them "in progress".
- **Reach** (2.5): WTHIT and The One Probe rows are not built (Jade and Forge Energy into batteries shipped); the Pocket Sized (tested at
  0.32.0, players run 0.40.3) and Aeronautics ([COMPAT.md](COMPAT.md) reads red on 1.2.1; the badge reads 1.3.2, players run 1.3.3)
  rows are stale and need a rerun; the Create: Petrochem world pass is open.
- **Translations:** Russian, Chinese and Turkish are complete (1,497 lines each, machine translated, no native review); Portuguese
  (Brazil), Spanish, French, Arabic and Hindi (marked droppable) have no file; credits, taking a reviewed sheet back in and the Azure
  adapter are unbuilt. The new lines from this plan (subtitles, the temperature unit, the flare stack) are the harness's next load.
- **Written down, needing a design** (none is in this plan): **cylinder deactivation** (a signal on one cam lobe cuts that cylinder
  alone; open: whether the saving survives a dyno, and how the goggles tell it from a misfire); **water-methanol injection** (an
  inline part like nitrous; open: whether it overlaps nitrous and the Intercooler too much to earn a block); **emissions and intake
  parts** (catalytic converters and particulate filters as Pollution of the Realms blocks, a cold-air intake, exhaust gas
  recirculation, intake-side counterparts to the Hi-flow exhaust; open for each: its niche, and the 2.8 ruling that manifold layout
  never moves a rating); a **standalone alternator** (a shaft-driven alternator on a plain Create network, a generator that
  has to find a niche next to the dynamo).
- **On hold:** variable valve timing, which needs a dyno sweep that shows it pays.

### What the author settles first

1. The tiers as written, and especially the port's relation to 2.9 (is wave 0 in the 2.9 jar, and does the port wait for nothing).
2. The Display Link's temperature unit (its own choice on the link, or Celsius there for good).
3. The used-oil burn rate and whether it adds pollution.
4. The balanced throw's mechanism (a ripple factor, or a physical reciprocating-mass term) and its niche.
5. API 1.5's shape for the fuel supply (a source names its fuel block) and whether the opposed-piston example is moved or joined by a
   third.
6. Which Tier 2 items go in.

**Tests and docs when built, as always:** every feature ships with its tests, its Ponder line, goggle readout, trailer entry and
changelog line; anything in `engine/sim` re-runs `pitest` (the balanced throw, the addon API's combustion split, the runaway); a
model change moves its hitbox in the same commit; the new lines go through the translation harness; and 2.9's trailer is composed
afresh ([SMOKE.md](SMOKE.md), "The trailer"). Behaviour changes in wear mode only are checked with the mode off to show nothing
moved. Any change to an existing number needs the author's explicit say-so and goes in the release record's Exceptions.

## 2.10 (author, 2026-12-16; planned)

### Prop wash cools a radiator

**Built 2026-12-18** (`compat/sable/PropWash`, `SableBridge.washToward`, `RadiatorBlockEntity.lookForFan`; setting `heat.propWash`,
on by default as the author's 2026-12-16 request names the change; `SablePropWashGameTests`, `PropWashTest`). Read from
Aeronautics 1.3.2's classes: a small propeller's airflow is 0.1 times its RPM at the default config, the Propeller Bearing's
0.05 times the root of its sail power times RPM, so airflow times 10 stands for the fan's RPM, capped at 256. The wash goes along
the propeller's facing when its thrust is positive and the other way when negative (the same sign Aeronautics pushes entities
by). A Propeller Bearing counts only for a radiator in line with its hub, not beside its blades. Not yet seen in game: the
sign of the wash against the visible blades, and what a bearing's real airflow is.

A radiator counts an Encased Fan blowing at it and its own structure's speed, but a Create Aeronautics propeller right in
front of it does nothing. It should count as a fan does (author, 2026-12-16).

- **How it is read:** the small propellers and the Propeller Bearing both implement Sable's
  `dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller` (`getAirflow`, `getBlockDirection`, `isActive`; read from
  Aeronautics 1.3.2's classes). Ask through `SableBridge`, so Aeronautics is never named and any other Sable propeller works.
- **Where:** beside `RadiatorBlockEntity.lookForFan`, same reach and clear-air rule, the strongest source wins and
  nothing stacks. A propeller counts on the side its wash reaches, which is behind it when pushing and in front when its
  thrust is reversed.
- **To settle first, in game:** what `getAirflow` returns at a given RPM, and so how it maps to the fan's RPM scale; and for
  a Propeller Bearing, whose blades are a contraption a few blocks wide, which cells beside the hub count as in the wash.
- **Open for the author:** it only ever cools more, but it does change how a build made before it runs. Proposed: a
  `[compat]` setting, on by default, approved by name and recorded under Exceptions; off by default if not.
- **Tests:** a GameTest in the Sable run (a hot engine, a propeller blowing at its radiator, then stopped, then facing
  away), the goggles line naming the source, the radiator's Ponder page, `CONFIG.md` and the changelog.

### Carburetor

**Built 2026-12-19:** the block, its goggles and recipe, the fixed 1.15 mixture, no Fuel Injector needed on its network, the
overruling of a MAF sensor beside it, the 8% flow cost, the `create_engines:carburetor_fuels` tag with the goggles line for a refused
fuel, the goggles note for an overruled injector, the *Poor Man's Injection* advancement (a carburetted cylinder counts for neither
*Dialed In* nor the MAF rows), Ponder, and the carburetor in `SpeedPassGameTests` (`CarburetorGameTests`). Still to do: the trailer
shot (`later` in `trailer-parts.txt`, with the 2.10 trailer) and the Forge port check.

An intake part that does the fuel mixing, for an early engine with no injectors to tune and no MAF sensor (author,
2026-12-17). One feeds every cylinder on its intake network, however many.

- **What it does:** each cylinder gets its shot from the air it drew in, at a fixed 1.15 times balanced, at the moment an
  injector would have given it, so the cam still times it and compression engines work. The heads on its network need no
  Fuel Injector. This is the MAF sensor's metering with a fixed, rich target, so the burn code does not change.
- **No dial.** A mixture setting at 100% would make it a MAF sensor for less.
- **Costs:** the venturi takes 8% of the intake's flow, the mixture is rich, and there is no precision version or Injector
  Assist, so the most it can give is the plain injector's limit.
- **Fuels:** the early ones (author, 2026-12-17): Plant Oil, Used Oil, Diesel, Biodiesel, Gasoline and Kerosene (easier
  to make than Gasoline, the author). Not Methanol (the author's example), nor Ethanol, the fuels for later builds. An item
  or fluid tag names what it takes, so a pack or addon can add its own; a fuel it refuses gives no shot, and the goggles say why.
- **Fuel cut and throttle:** the camshaft's redstone, the Compression Brake, the governors and the Throttle Body work as
  they do with injectors. It has no throttle of its own.
- **Fuel:** piped into the carburetor, which shares the engine's gallery with the heads.
- **Beside other parts:** a head's injector does nothing on a carburetted network, and a MAF sensor there is ignored (the
  goggles say both). Fuel Metering and the Timing Tool's *Tune fuel* have nothing to set.
- **Recipe:** andesite casing, fluid pipe, copper and iron sheets; early, beside the Fuel Injector.

### Plasma Injection System

**Built 2026-12-17** (the `rpmScale` pass is not yet).

A better spark plug, for later in the game but not the end of it (author, 2026-12-17).

- **What it does:** takes the Spark Plug's place in a head or Rotor Housing. It burns a charge in 0.75 of the time, lights
  down to 0.6 of the plug's leanest mixture (equivalence 0.3), and never fouls.
- **Costs:** 2 sparks a firing against the plug's 1, so one alternator on the crank carries 12 cylinders, against 24 with
  plugs and 16 with coils. A flat battery stops it as it stops a plug.
- **Against the Ignition Coil:** the coil stays the cheaper step (burn 0.9, lean limit 0.35, soot mostly burnt through) and
  does not fit on a Plasma Injection System.
- **What it is not:** a fuel saving. In the sim a lean charge does less work per mB, so the lean limit buys steadiness under
  boost and with worn parts, and the gain in power is at high RPM.
- **Wear mode:** it wears as a plug does, more slowly.
- **Recipe:** a Spark Plug, two electron tubes and a Precision Mechanism, two to a craft.

### Balance, as measured

A crude straight-four on the dyno, sea level, `sim.jar` of 2026-12-17, with the carburetor stood in for by the MAF metering
at 1.15 and 0.92 flow, and the plasma burn by a shortened burn time. Peak power against a MAF sensor at 100%:

| | Plant Oil | Diesel | Gasoline |
|---|---|---|---|
| Injectors at the default 100% | 74% | 91% | 82% |
| Carburetor | 72% | 74% | 74% |
| Injectors at 120% | 94% | 94% | 94% |

- The carburetor's peak is just under an untouched injector's and well under a tuned one's. It is better away from that
  peak: on gasoline, work a cycle at 64 RPM is 40.6 against 28.9 at the default, and at 192 RPM 16.0 against 14.2.
- It does about 30% less work per mB than the MAF sensor.
- On one turbo (0.6 and 1.5 bar; diesel, gasoline, and ethanol before it was left out) it makes 69% to 89% of the MAF engine's peak, never more.
- A burn of 0.75 is worth a few percent of peak power on gasoline and somewhat under a fifth more work at 256 RPM; the coil's
  0.9 is worth about 8% there. The lean limit and the battery cost were not simulated.

The author approved this design on 2026-12-17. The numbers are a first pass and are the author's to tune. Not covered: precision parts, rotaries, stacked boost.

### `rpmScale` pass

Everything that depends on RPM has to behave with `power.rpmScale` and a raised `maxRotationSpeed` (author, 2026-12-17). The
rule is the one [CONFIG.md](CONFIG.md) already states: the engine runs as at 1, and whatever shows or sets a speed uses the
shaft's.

- **The new parts:** neither has a speed of its own to set. The carburetor meters each cycle's air and the Plasma Injection
  System draws charge each firing, so both work in engine speed. An alternator on the engine's shaft is geared with it, so
  the cylinders it carries do not change with the scale.
- **The audit:** every read of a speed, checked for engine or shaft: governors and both idles, starter, alternator,
  supercharger (on the shaft and driven apart), differentials, flywheels and the spring pack, wear pace, sound and rev
  effects, goggles, Dynamometer, Black Box, Display Link, Maker's Plate, Timing Tool, advancements, and what an addon's
  torque source is handed.
- **Tests:** one engine at scale 1, 2 and 8 with the limit raised to match gives the same engine-speed behaviour and the same
  stress, with the new parts and without; and one unscaled engine above 256 RPM.
- **A fix is a fix:** at scale 1 nothing moves. A change to how a scaled build already runs is listed under Exceptions.
- **Not in scope:** the documented quirk that other machines on a faster shaft take more stress, which is Create's.

**Audited and tested without the new parts (2026-12-17).** `SpeedPassGameTests` holds a governed engine at 1, 2 and 8, a
and a starter with its own drive at 8; `SpeedScaleGameTests` keeps the Dynamometer and alternator. An unscaled engine
past 256 is run by a precision cylinder with `bearingFriction` at 0, which tops out at 258: its speed and capacity are
checked there, but not a Governor holding it (no small rig has the speed to spare).
One fault fixed: the least capacity change worth publishing was not geared (list it under Exceptions in the 2.10.0 record).
With the Plasma Injection System fitted (2026-12-18): `SpeedPassGameTests` runs a governed, plasma-lit engine on a battery at 1, 2 and 8 and holds the engine speed, the SU and the bank. The carburetor is held the same way (2026-12-19).

The three faults found, as the author decided them (2026-12-17):

- **Governor under redstone:** the floor is 20 RPM of the engine at any scale (it was 20 of the shaft, 2.5 of the engine at 8).
  The small test engine stalls at that floor at scale 1 too.
- **Maker's Plate and blueprint:** the scale is saved with the stamp. A blueprint carries it only when it is not 1
  (format 3, `CEBP3:`), so a default server's strings still open in 2.9; the price is that a blueprint stamped at 1 is
  read at the server's current scale.
- **Exhaust, smoke, shake and intake effects:** they stay on shaft speed, as the sound does.

The first and second change builds only where `rpmScale` is not 1: list both under Exceptions in the 2.10.0 record.

### Compatibility and what ships with them

Both are new, so existing builds run as they did and `compat/behaviour.txt` and `trajectories.txt` must not move.

- **Advancements:** one for running each. A carburetted cylinder must not count towards *Dialed In* or the MAF sensor's
  rows, which its automatic 1.15 would otherwise hand out.
- **Tests:** sim tests for the figures above (carburetor under MAF and under a tuned injector; plasma against coil),
  GameTests for each block and item, `HitboxFitTest`, `pitest`, the Forge port.
- **The rest:** models, goggles, Ponder pages, blueprints and the Bank Builder, wear (plasma), Sable weights, translations,
  trailer shots, changelog.

## Known bug, not placed: a dry engine lends capacity while driven (found 2026-12-01)

**Closed (2026-12-07).** The four cases the 2.9 plan listed are tested and pass with the 2.8.0 fix as it is; see the 2.9 entry, "The dry engine's last case".

**Partly fixed (2026-12-02, author said "fix both", after a CurseForge report of a starter and crank that ran for ever with
stress of 25 digits).** The units are mended: the capacity is lent per RPM, as a network reads it, with twice the stress asked
for as headroom, where it was lent as a stress and so came out as many times too big as the engine was turning RPM. An engine's
own starters no longer count as a load on that engine, which was a loop that grew without end, and a starter with nothing on its
input stops once its bank is flat (under 1%). **Also fixed (2026-12-03, author said "Yes, fix it"):** an alternator on a spark engine's crank no longer charges while the engine is not burning, nothing else drives it and a powered starter has no drive on its input (it made about three times the starter's draw, so a dry engine turned for ever; the bank went 113 to 200 and the crank held 48 RPM for 1,400 ticks). A shaft-driven or hand-cranked start still charges. Test: `anAlternatorOnABatteryCrankedDryEngineMakesNoCharge`. Release exception owed. **Still open then, since fixed:** a dry engine still lent capacity (up to twice the stress asked of
it) while something else turned it; the 2.8.0 fix below removed that, and what remains to test is planned in [2.9](#29-loose-ends-working-title-author-2026-12-06-proposed). Found while fixing the starter self-loop (`a1f1008`); the author asked for it
to be written down for later.

**Fixed (2026-12-03, for 2.8.0; the author asked for the fix to be worked on).** The carry is lent only while the engine
coasts: while a drive, a starter or another firing engine turns it, it lends only what its own starters put on its own network
(their drag is its own effort coming back round, counted at the theoretical speed; without that a starter looped onto its crank
overstressed the loop). When the hold lets go, the carry is published at once, as for a brake. Tests: `DryCarryGameTests` (red before the fix: 32 SU per RPM lent
against 512 SU; the line still carried once the drive lets go). It changes existing builds that leaned on the borrowed capacity, so
it is a 2.8.0 exception, to be listed in the release record. Not seen in a real world.

- **What happens.** A turning engine with no torque of its own (dry or stalled) publishes stress capacity equal to whatever
  its network asks for (`EngineRating.publishCapacity`). It does so even while another source is what turns it, so it adds
  capacity with no fuel behind it.
- **Seen.** A throwaway GameTest: an unfuelled single cylinder, its crank line turned by a creative motor at 32 RPM, with two
  Mechanical Presses. The crank published 512 SU of capacity against 512 SU of network stress.
- **Suspected, not run.** One weak source, such as a single water wheel, plus a dry engine could carry almost any load. By
  reading, the same borrowed capacity would cover an engine cranked by a Starter, from its batteries too. Start with a
  GameTest on a weak source whose network should be overstressed.
- **Why the carry exists.** Offering no capacity while publishing a speed overstresses a coasting engine's line and stops it
  each time a drive lets go, so removing it outright brings that back.
- **A possible fix.** Lend the capacity only while the engine coasts with nothing turning it, neither another source nor a
  starter.
- **Needs the author's say-so:** it changes how existing builds run ([COMPATIBILITY.md](COMPATIBILITY.md)).

## Written down, not placed (author, 2026-11-29)

**Neither is planned for any release.** The author said each "could have a place" but is unsure, and asked for them to be
written down so they are not lost. They are placed only when the author says so.

- **Cylinder deactivation.** A redstone signal on one cam lobe cuts fuel to that cylinder alone. Today a signal on a camshaft
  line cuts the whole line. At light load a V8 runs as a V4 and burns less fuel, and the note changes with it (the dropped
  cylinders go quiet, the rest lope). The point is fuel economy, which matters because the fuel chain is real work. It would
  add no new dial (redstone, as the fuel cut is), and an engine with no signal on a lobe would run as it does today. Open:
  whether the saving is worth it once measured on the dyno, and how the goggles tell a deliberately dropped cylinder from a
  misfire.
- **Water-methanol injection.** Spraying water, or water with methanol, into the intake cools the charge and holds off
  pre-ignition under boost, so the player spends water to run more boost (the way some WWII aero engines did). Water is not a
  fuel and methanol already is, so the Declined entry "new fuels" is not touched. If it ever comes, it comes with or after 2.7's
  nitrous, because it would use the same route: an inline part on the intake network. Open: whether it overlaps nitrous's
  charge cooling and the intercooler too much to earn a block.

## 3.0 Clean Slate

The one planned breaking release after 2.0. Like 2.0, it is the only place the promise may be broken, so everything lands in one
reviewed change with the author's decision on each line. **Candidates, collected as 2.x goes (none decided):**

- **Drop 1.x migrations.** `PaintMigration`, `ConfigCarryOver`, `AdvancementMigration`, `Gears.fromLegacy` and the 1.x fixtures in
  `compat/world/` exist only to open 1.x worlds. 3.0 can say "open a 2.x world first" and delete them. The author's call: keeping
  `Gears.fromLegacy` was already deemed a decision, not a cleanup.
- **Regenerate the baselines** (`behaviour.txt`, `trajectories.txt`) once, with every balance and step-size change that 2.x had
  to hold back, and list each under Exceptions.
- **API 2.0.** Anything frozen in 2.0 that 2.x showed to be wrong. Prefer a deprecation in 2.x and a removal here.
- **Register cleanup.** Any alias, hidden item or compatibility shim 2.x kept only for 2.0 saves.
- **The Create floor.** Move to whatever Create is current (rule 7) and drop the older range if the two cannot coexist.
- **Fuel retunes held back from 2.1.** Any change to an existing fuel's cold, soot, pollution or tolerance numbers that 2.1 could
  not make additively (plant oil and biodiesel above all), listed under Exceptions with the dyno table.
- **Intake air from the biome on by default** (2.5.1 ships it as an option, off by default), with the dyno table of what it moves.
- **Revisit what stayed on hold:** variable valve timing (only if a dyno sweep shows it pays), the throttle body decision, the basin
  recipes against the refinery numbers, and the dual-mass flywheel's numbers after a year of players.

**The benchtop designer is planned for 3.0 (author, 2026-12-20)**, pushed there from the tier 2 list; its design is under "Benchtop designer for smaller motors" above. It is new blocks and items only, so it does not depend on the cleanup. **3.0 gets a headline feature, not yet chosen** (the author, 2026-11-21: "it should", but none is named yet). It goes here as its
own section once the author picks it, and it is picked early enough that 2.x can lay any groundwork it needs (for example an API
piece or a data format) without breaking anything. Until then 3.0 is only the cleanup above.

**The headline is the benchtop designer (author, 2026-12-25).** Two-strokes and temperature mods, below, are further 3.0
features.

**Decided and built (the author, 2026-12-24).**

- **1.x migrations: kept.** A 1.x world still opens straight in 3.0.
- **Baselines moved** for three things only: intake air from the biome on by default (an older server config is switched on
  once), plant oil forgiving three quarters of a poor mixture (`mixture_tolerance`, new), and a rotor's exhaust counting a
  fifth more for turbos and heat exchangers. The other fuel retunes on the list (plant oil in the cold, a cleaner
  biodiesel) were already in since 2.1.
- **API 2.0:** the addon-facing sim types are in `com.createengines.api.sim`, and the API's classes call `engine.ApiBridge`.
- **Looked at, nothing to change:** there are no aliases or hidden items kept for 2.0 saves; Create's newest release for
  1.21.1 is still 6.0.10 (6.0.11 builds crash Create Aeronautics, so the floor stays); the throttle body and the basin
  recipes were already decided; variable valve timing is still on hold and the dual-mass numbers have no play data yet.
- **Still open:** above about 1500 engine RPM the per-cycle net torque and fuel rate move with the step (the 2.0-era
  finding). Create's limit is far below it.

### Two-strokes: the Ported Cylinder (author, 2026-12-25; planned)

**The Declined entry is reopened by name.** Two-strokes are **a niche, as rotaries are, not a step on the progression**
(author). One barrel gives three good choices: a cheap early engine with very little plumbing that runs on plant oil alone, a
gasoline engine with a spark plug like a dirt bike's, and a late-game blown diesel in the manner of a Detroit. It goes into 3.0
beside the benchtop designer, which is the headline. Everything is additive: new blocks, no existing number moves,
`compat/behaviour.txt` and `compat/trajectories.txt` stay untouched, `compat/manifest.txt` only gains lines.

**The part.** A **Ported Cylinder** goes where a Cylinder goes: same crank throw, same Cylinder Head on top. Its intake ports are
cut in the barrel and it fires **every turn**, where a four-stroke fires every other one. A **Precision Ported Cylinder** is the
precision bore. The precision head, injector and pistons (high and low compression among them) and the piston rings all fit.
A crank line may mix it with other cylinders.

**The camshaft decides which engine it is**, as it does in the real ones:

| | Plant oil (no camshaft) | Dirt bike (no camshaft) | Uniflow (camshaft and Supercharger) |
| --- | --- | --- | --- |
| For | Few parts, early on | A lot of power from a small engine, revving hard | A lot of torque from a short engine |
| Needs | Head, injector, one pipe of plant oil. No spark plug, no battery | Head, injector, spark plug, battery, gasoline, oil | Camshaft at crank speed (1:1), blower, oil, fuel |
| Breathes by | The crankcase pumping each charge through the ports | The same | The blower in through the ports, exhaust valves in the head out |
| Oil | Burns it, blue smoke | Burns it, blue smoke | Keeps it, as a four-stroke does |
| Weak at | Power and fuel economy under load | Low speed, fuel economy, soot and pollution | Does not run at all without the blower; more parts, blower stress |

**Rules.**

- **Diesels are the realistic case** (author). No crankcase push under a uniflow engine: no blower, no running. A Roots blower
  moves air at any speed, so a turning Supercharger must scavenge these cylinders from the first turn; its pressure curve is
  nearly nothing at cranking speed. That rule is for ported cylinders only. A turbo alone cannot start one, but may sit behind
  the blower.
- **Plant oil is the whole plumbing** of the early engine: a head already shares a fluid that is both fuel and oil between its
  two tanks, and a burn-off oil already stays fresh. Any other fuel takes an oil line as well, from the ordinary oil supply (no
  premix, no new fluid).
- **A camshaft locks at 1:1 for ported cylinders only.** A four-stroke geared 1:1 runs exactly as it does today.
- **Gasoline and a spark plug are a first-class use** (author), not a leftover: the dirt-bike engine, on the usual spark rules
  (ethanol and methanol work as they do elsewhere). It loses part of each shot out of the exhaust (soot, pollution), an
  explicit figure; an injected diesel or plant oil loses nothing.
- **The crankcase engine runs either way round**, its ports being symmetrical about bottom dead centre.

**Targets to measure against, not promises** (the author settles the numbers from the Dynamometer table of stage 1): plant
oil, about a crude four-stroke cylinder's peak power or a little more, on more fuel per unit of work; dirt bike, about 1.3
times a crude gasoline four-stroke's peak power on 1.5 times the fuel per unit of work, making it high up and weak low down;
blown diesel, about 1.6 times the torque of the same diesel four-stroke under the same boost. One set of ports has to give
both the slow plant-oil engine and the revving gasoline one; if the measurements show it cannot, that comes back to the
author.

**How it is built.** `CylinderModel.step` already takes the piston's angle and the cam's angle separately, and a camshaft at
1:1 already moves the cam's cycle twice as fast as the crank, which is a two-stroke's cycle. So two new `CycleDrive`s (fixed
ports; fixed intake ports with a cam for exhaust and injection) keep every system that works on a cylinder (fuels, metering
and MAF, boost, nitrous, wear, knock, cold starts, coils and injector assist). What assumes a four-stroke and has to change:

1. **Lighting.** `ported()` now means both "no camshaft" and "spark only" (the Wankel). Split them, so a ported cylinder can
   light by compression and rotors stay as they are.
2. **The end of a cycle** must fall at bottom dead centre, where the ports are open, never in the middle of a burn.
3. **Timing.** `FiringPlanner` and `FiringScore` space firings over 720 degrees and choose which revolution a lobe fires on; a
   two-stroke fires once in 360 (an inline four is even at 90 degrees). Goggle firing intervals and the Bank Builder follow.
4. **Sound.** The exhaust note's cycle is 720 degrees: a two-stroke puts two firings in it, with its own voices (a slow pop on
   plant oil, the dirt bike's ring-ding, a howl over the blower for the diesel).
5. **Brakes.** The uniflow engine takes the compression brake, as Detroits did. The crankcase engine has no valve for it. The
   Exhaust Brake is measured on both, because back-pressure stops a two-stroke's scavenging.

The addon route and `examples/opposed-piston-addon` stay as they are; [ADDONS.md](ADDONS.md) stops saying the mod has no
two-stroke of its own when the block ships. No API change is needed.

**Stages**, each finished, tested and committed on its own:

1. **Simulation.** The two drives, the lighting split, the blower and crankcase push, the oil burn. Unit tests (fires each
   turn; the uniflow engine will not run without a blower and starts with one; the crankcase engine starts cold on plant oil
   and runs on gasoline with a plug; rotors and four-strokes unchanged), the Dynamometer table against the Cylinder, then `pitest`. **The author signs off the
   numbers here.** If cold plant oil will not light by compression alone, a hot-bulb behaviour comes back to the author first.
2. **The blocks.** Models and hitboxes (`PartBoxes`, `HitboxFitTest`), recipes, loot and tags, the scanner, goggle lines and
   faults, ratings, packing by the benchtop designer. GameTests, including the Forge 1.20.1 build.
3. **Timing and readouts.** Timing Tool, firing intervals, Bank Builder, the brakes.
4. **Sound and look.** The three voices, blue smoke, the drawn ports. Heard and seen by the author.
5. **The page.** Ponder, advancements (for running each engine, not for crafting), a trailer pad, shot and caption, a
   `trailer-parts.txt` line, changelog, README, a [DESIGN.md](DESIGN.md) row and the translation harness.

**Recipe (author, 2026-12-25):** a Mechanical Saw cuts the ports into a Cylinder, making a Ported Cylinder; a Precision
Cylinder cut the same way makes the Precision Ported Cylinder.

#### Stage 1 measured (2026-12-25; the numbers await the author)

The simulation is built (`PortedDrive`); no block exists yet. `TwoStrokeTableTest` writes the full table to
`build/reports/two-stroke.md`. Four cylinders on one crank, MAF sensor, injectors wide. Power and fuel per unit of work are
against the Cylinder on the same fuel and parts.

| Engine | Peak SU (Cylinder) | at RPM (Cylinder) | Power | Fuel per work |
| --- | --- | --- | --- | --- |
| Crude, plant oil | 14,200 (12,000) | 80 (80) | 1.19x | 1.12x |
| Crude, gasoline | 26,100 (19,900) | 128 (96) | 1.31x | 1.57x |
| Crude, ethanol | 26,300 (18,700) | 128 (96) | 1.40x | 1.49x |
| Crude uniflow diesel, supercharger 0.5 | 40,100 (25,100) | 144 (112) | 1.59x | 1.03x |
| Crude uniflow diesel, supercharger 1.0 | 53,400 (27,500) | 176 (144) | 1.94x | 0.98x |
| Precision, plant oil | 23,100 (20,900) | 112 (128) | 1.11x | 1.10x |
| Precision, gasoline | 47,500 (33,900) | 176 (160) | 1.40x | 1.29x |
| Precision uniflow diesel, supercharger 0.5 | 65,700 (41,700) | 192 (176) | 1.57x | 0.95x |

- **Low down**, crude gasoline: torque 3.65 at 16 RPM and 3.62 at 64 against the Cylinder's 5.46 and 3.43; at 128, 2.60
  against 1.88.
- **Untuned** (no MAF sensor): with Fuel Metering at its best setting the crude gasoline engine makes 1.32x at a 75% shot
  and plant oil 0.94x at 100%. Left at 100%, the gasoline engine stops pulling by 128 RPM.
- **Cold:** a stone cold crankcase engine starts untuned on the starter alone, on plant oil by compression and on gasoline
  with a plug. No hot bulb is needed to light it.
- **Heat**, five minutes flat out with no coolant: gasoline 0.81 against 0.71, uniflow diesel 0.98 against 0.79. Both are
  under overheating (1.2).

**Figures this stage had to choose, which the design did not name** (each a constant in `PortedDrive`):

- Ports flow 2x a valve's (crankcase) and 3.2x (uniflow); the crankcase pumps at 1.43 atmospheres; a turning blower
  sends at least 1.15.
- A spark fuel loses 30% of its shot out of the port, drawn **on top of** the shot, so tuning and lighting are unchanged.
- One set of ports does **not** give both crankcase engines on its own. Two further figures separate them:
  - a charge lit by compression burns three times longer, which is what keeps plant oil slow;
  - a spark-lit charge loses up to half at a standstill, fading to none at 163 RPM, which makes the dirt bike weak low
    down.
- A crankcase engine burns oil as two more moving parts would. The engine does not draw it until the blocks exist.

**Left for stage 3:** timing error and firing order assume a four-stroke, and the compression brake still acts on a
crankcase engine, which has no valve.

#### Stage 2 built (2026-12-27)

The author said to continue, which is taken as the go-ahead on the stage 1 figures; they are still constants in
`PortedDrive` and can be retuned until 3.0 ships. The Ported Cylinder and Precision Ported Cylinder are in the game: a
`CylinderBlock` with its ports cut (so every system that works on a cylinder takes them), a saw recipe for each, models,
loot, weights, goggle lines, a fault for a blown engine with no Supercharger in its intake, the designer's packing, and
GameTests. `EngineScanner` makes the crankcase engine of one with no cam and the uniflow engine of one with a cam, whose
1:1 camshaft reads as correctly geared. Unchanged from the design: both still take an intake and an exhaust on the head.

Still to come in later stages: the valve stems drawn on a blown engine's head are a four-stroke's pair, a crankcase engine
draws no flash, puffs or gas (it has no cam for them to follow), and neither two-stroke has a voice of its own.

#### Stage 3 built (2026-12-27)

Timing and readouts. The Timing Tool and the firing planner count a two-stroke as two firings a cycle (an inline four is
even at 90 degrees), set a blown engine's lobe to the angle itself and time a crankcase engine by its throws alone. The
goggles, the firing order on the Display Link, the API and computers, the wear sounds and the even-firing advancement read
the same. The Bank Builder fills a two-stroke crank with Ported Cylinders and keeps the ports in a precision build. The
Compression Brake works a blown engine and does nothing to a crankcase one.

**For the author:** the Exhaust Brake was measured on both and takes nothing with the fuel cut, so it stays for rotors
only, and a crankcase engine has no brake at all. With the fuel on it would stop either two-stroke at any signal
([DESIGN.md](DESIGN.md), "How hard the brakes are"): if a redstone shut-off for a crankcase engine is wanted, that is the
way to build it.

Effects that count an engine's firings from its cylinder count (the packed engine's puffs, the exhaust jets, the rumble and
intake roar) still take a two-stroke for a four-stroke: they go with stage 4.

### Temperature mods (author, 2026-12-25; planned)

**Asked for by the author on 2026-12-25** as part of 3.0. **Nothing is built.** The hooks below were read from each mod's
published jar that day; none was run.

**Today.** Engines and batteries read vanilla's biome temperature (`BiomeAir`, `BatteryChemistry`), so a season mod's winter
changes neither. Nothing of this mod warms a player in a temperature mod; only Create: Cold Sweat has a test row.

**Two directions**, built and tested apart:

1. **The season reaches the engine.** The air at the intakes and a battery's cold follow the season.
2. **The engine reaches the player.** Hot parts warm someone standing by them.

**The mods** (Modrinth downloads, 2026-12-25). All have a 1.21.1 NeoForge build, and all but Thermoo a 1.20.1 Forge one, for the
port.

| Mod | Downloads | What it needs | Hook |
| --- | --- | --- | --- |
| Serene Seasons | 8.3M | Direction 1 | `sereneseasons.season.SeasonHooks.getBiomeTemperature` |
| Ecliptic Seasons | 427K | Direction 1 | `EclipticUtil.getTemperatureFloat` |
| Tough As Nails | 2.3M | Direction 2, on or off only | `TemperatureHelper.registerProximityBlockModifier` |
| Cold Sweat | 1.2M | Direction 2, with a strength | a `BlockTemp` registered on `BlockTempRegisterEvent` |
| Homeostatic | 342K | Direction 2 | data: `environment/block_radiation` |
| Legendary Survival Overhaul | 162K | Direction 2 | data: `legendarysurvivaloverhaul/temperature/blocks` |

Thermoo (with Frostiful and Scorchful) has no Forge 1.20.1 build and is left out until someone asks.

**Seasons.**

- One place answers "how warm is the biome here" for both the intake air and the battery: vanilla's figure, plus the season
  mod's shift when one is loaded. With none loaded every figure is exactly today's, and the baselines do not move.
- The shift is taken without the mod's own height cooling, as altitude is already this mod's thin air.
- An engine reads its air when it is built (and again on a Sable structure). With a season mod it also reads it again on a slow
  timer. `RatingKey` already holds the air temperature, so a rating follows.
- No new setting: `altitude.biomeIntakeAir` covers it. Battery cold stays under its own setting.
- **What it moves.** Serene Seasons' default winter takes 0.8 off a biome of 0.8 or less, so a plains winter is as cold as a
  snowy plain: about 13% more peak torque where the fuel follows the air (the 2.5.1 table), some 11% less on a fixed
  gasoline shot of 150%, and a battery as cold as it gets. Hotter and tropical biomes are not shifted. A factory tuned in
  autumn can drift in winter, so the dyno table goes to the author first and the release record lists it under Exceptions.

**Heat on players.**

- **Sources:** the Radiator and the exhaust heat exchanger by the heat level they already show; then Cylinders, Cylinder Heads
  and rotor housings by their engine's block temperature. A cold or long-stopped engine gives nothing. Nothing of this mod
  cools a player.
- **A cap per place, not per block**, so that a V24 is not 24 campfires: Cold Sweat's `BlockTemp` has a maximum effect, and
  Tough As Nails only knows hot or not.
- **Cheap.** These are asked for every block round every player: a cylinder finds its crank by `CylinderSeat` and reads a
  stored temperature, with no scan.
- **Data first, where it can be right.** Homeostatic's data entry scales by Create's heat level for a block whose name holds
  "create", which `create_engines` does. Legendary Survival Overhaul matches block states (or saved block-entity keys) exactly.
  So in both, the Radiator and exchanger are data only. Engine blocks have no on/off state: in Legendary Survival Overhaul
  they need a modifier in code, and in Homeostatic they are left out, as a data entry would heat while the engine is off.
- **No Tough As Nails tags.** Its `heating_blocks` tag reads on/off from a `lit`, `powered`, `enabled` or `active` state; ours
  have none, so a tagged engine would heat while off.
- **One server setting** turns engine heat off.

**Not planned.**

- Engines reading a player mod's world temperature (Cold Sweat's, Tough As Nails'): it holds campfires, night and the
  engine's own heat, so output would follow them.
- Climate changing the block's temperature or the Radiator's cooling: that moves the Running Hot model, which biome air left
  alone.
- Items of this mod for insulation, warmth or drinking.

**Stages**, each finished, tested and committed on its own:

1. Seasons: Serene Seasons, then Ecliptic Seasons. The dyno table, and the author signs off the winter figures.
2. The Radiator and heat exchanger as heat sources, in all four player mods.
3. Running engine blocks: Cold Sweat, Tough As Nails, Legendary Survival Overhaul.
4. Test rows ([COMPAT.md](COMPAT.md)), the port's copy of each hook, README, the listing and [CONFIG.md](CONFIG.md).

**Tests.** A row per mod, with the existing Cold Sweat one extended: a running engine raises the reading, a stopped and cold
one does not, a tank of this mod's fuel still reads as empty, winter cools the intake air and a battery, and without the mod
nothing differs. The compile-only dependencies are optional, and no mod's jar is bundled.

**Open for the author** (proposal first):

1. Do seasons move engine figures without being asked? Yes, under `biomeIntakeAir`; the other way is a setting of its own,
   off.
2. May an engine room overheat a player? It is a new hazard where a temperature mod is installed. Yes, on by default, capped
   below what harms on its own in a temperate biome.
3. Which rows join `compatMatrix` and the gate? Cold Sweat (already in), Tough As Nails and Serene Seasons; the other three
   are run by hand.

## Not on this roadmap

The Declined list in [ROADMAP.md](ROADMAP.md) stands, less two-strokes (reopened 2026-12-25). Nothing new is added to it. Two things to *not* assume from this draft:

- **The dual-mass flywheel is not a clutch.** A part that disengages the crank from the network is a different feature with its own
  consequence (a stalling or slipping drivetrain) and would need the author's say against rule 3. It is offered here only as a
  possible later idea, and only if the transmission work asks for it.
- **One flywheel dial, and only one.** This draft said no value box; the author reversed that on 2026-11-23 and the Dual-Mass
  Flywheel has a spring-pack dial (see [DESIGN.md](DESIGN.md)). It is a single dial that moves the resonance and the secondary
  mass together, so it is a trade and not a free number. No second dial, no clutch.

## Open questions for the author

All questions are settled (2026-11-21): the four flywheel decisions (see 2.1), the order above, a 3.0 headline still to be
chosen (see 3.0), and the numbering rule (see "Direction").
