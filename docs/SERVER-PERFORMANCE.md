# Server performance plan (2026-11-29)

What the mod costs a real server: big Create networks and players watching, which no GameTest budget covers. Our code was
read, and Create's and Minecraft's code was checked where a finding says so. **Nothing new has been measured and no code has
changed.** Step 0 measures; every later step waits on its figures or on the author. Each finding says whether it is measured,
verified in library code, read from our code, or still a guess.

## What is already known (measured before this plan)

- JFR server profile, 2026-11-19 ([ROADMAP.md](ROADMAP.md), "Optimization pass"): in the steady 16-engine crowd the mod costs
  0.62 ms a server tick, 0.04 ms an engine. Almost all of that is `CylinderModel.step` and `EngineSimulation.advance`, which
  are table-driven and allocate nothing.
- `aCrowdOfEnginesRunsTogetherWithinABudget` (SmokeAuditGameTests): has a 2 ms limit for 16 small engines and 256 KB of
  allocation a tick (45 KB measured).
- `StressScaleGameTests` logs one tick of a running crank. GameTest logs in the private copies, 2026-11-24 to 11-28: the
  12-cylinder line is 36 to 106 µs (3.7 to 8.7 KB allocated), the 1-cylinder line 5 to 18 µs. The spread is machine load.
- Already done: starters are looked up once a tick (`EngineStarters`), and soot-trap series are cached
  ([ROADMAP-3.0.md](ROADMAP-3.0.md), "Speed work done (2026-11-27)").

**The gap:** every GameTest network is tiny, and the GameTest server has no players. None of the costs below that grow with
network size or with players watching are in any budget.

## Where server time goes (read from code)

- `CrankshaftBlockEntity.tick` calls `EngineController.tick` on the primary only, every tick. The controller reads inputs,
  runs the sim, publishes speed and capacity, and every 10 ticks (`SYNC_INTERVAL`) runs `EngineReadouts.syncDiagnostics`.
- On the server, other parts only run `super.tick()` (Create behaviours). That covers cylinders, heads, turbos,
  superchargers and starters; their own tick bodies are client-only. Server work is done by: sump (signal every
  `SIGNAL_INTERVAL`), battery, alternator, radiator, heat exchanger, sensor, governor, Black Box, dyno, transmission,
  column port, and `EngineTopology` (level tick).

## Findings, most likely to matter first

### F1. Each published speed change walks the whole network twice (verified in Create's code, unmeasured, likely the biggest)

`EngineController.publishSpeed` calls `CrankshaftBlockEntity.publishSpeed`, which calls Create's `updateGeneratedRotation`.
Read in Create's bytecode (`python tools/ce_lib.py code GeneratingKineticBlockEntity -m applyNewSpeed`), one speed change in
the same direction does at least this:

1. `detachKinetics`: `RotationPropagator.propagateMissingSource` walks the whole network breadth-first, and each block gets
   `removeSource` and a `sendData`.
2. `setSpeed`, then `attachKinetics`: `propagateNewSource` walks it again, recursively, and each block gets `setSpeed`,
   `onSpeedChanged` and a second `sendData`. `getConnectedNeighbours` builds a new list at every block.
3. `notifyStressCapacityChange` and `updateStress`: two `KineticNetwork.sync` passes over every member (see F2).

So each published speed touches every block on the network four times and syncs it twice. With a player in range that is a
block-entity update for every network block (the chunk's changed set holds each position once a tick, so once each, not
twice). Our calls are rate-limited: at once on start, stop or reverse, otherwise at most every `PUBLISH_INTERVAL` = 10 ticks,
and only for a change of at least 4% (or at least 1 RPM). Each call still costs time proportional to the size of the
player's factory network. An engine under a changing load, a governor hunting, or a warm-up can republish every half
second. Most Create sources change speed only when a player acts, so an engine is likely the most frequent republisher on
the network it drives. The 2026-11-19 profile saw this as "Create's rotation propagation behind `publishSpeed`" on tiny
networks only.

- **Measure:** A and C in step 0.
- **Options:** all change what Create networks see, so they are **behaviour changes and the author's call** (step 4).

### F2. Capacity changes touch every network member (verified in Create's code, unmeasured)

`EngineRating.publishCapacity` publishes on a change of at least 5% every `CAPACITY_INTERVAL` = 5 ticks, a drift every
`SETTLE_INTERVAL` = 40, or at once when it drops to 0. That calls `notifyStressCapacityChange`, then Create's
`KineticNetwork.updateCapacityFor` and `updateCapacity`, which calls `sync()`. Verified in bytecode: `sync` calls
`updateFromNetwork` on every member, which always calls `setChanged()` and sends data only for a member whose overstressed
state flips. Verified in source: `setChanged` runs `Level.updateNeighbourForOutputSignal`, which reads all six neighbours and
calls `onNeighborChange` on each. So no packets in the normal case, but six neighbour reads for every member, up to 4 times a
second. Measured with F1 (A and C). Changing the cadence is a behaviour change (author's call, step 4).

### F3. Sync traffic is in no budget (verified in Minecraft's and Create's code, unmeasured)

Verified in source: `ChunkHolder.broadcastChanges` builds block-update packets, and the block-entity tags that go with them,
only for players tracking the chunk, and clears the changed set either way. The GameTest server has no players, so every
GameTest budget leaves out building each `getUpdateTag`, which a real server pays on the main thread for each block entity
that called `sendData` that tick. Encoding and compression for each player run on netty threads. Sources per running engine:

- **Every head, about every 8 ticks while fuel drains.** Verified in bytecode: Create's `SmartFluidTankBehaviour` sends
  through `sendDataLazily` with an 8-tick cooldown. The fuel is drawn by `GalleryFuelSupply.draw` (oil by
  `GalleryOilSupply`). The head's update tag carries both tanks plus wear.
- Every block on the driven network, on each published speed (F1).
- The crank summary, at most every 10 ticks, when `EngineSummary.differsFrom` says so. The tag is about 35 fields plus arrays.
- Each cylinder's `CylinderStatus` on change, and turbos, superchargers, cams, batteries and radiators on their own intervals.
- **Measure:** D in step 0.
- **Options (behaviour-preserving for the sim):** sync head tanks less often, or only the fill level the client shows. Keep
  the summary out of update tags that do not need it. Note that the client reads the head fluid for goggles and visuals.

### F4. The alternator allocates and does capability lookups every tick (read from code, cheap to fix)

`AlternatorBlockEntity.tick` calls `batteries()`, which builds two `LinkedHashSet`s and an `ArrayList`, calls
`Direction.values()`, and does an `isLoaded` plus a `getBlockEntity` per side. `supplyEnergy` then does a `getBlockEntity`
and a `level.getCapability(EnergyStorage)` on six sides every tick. **Fix:** step 1.

### F5. Double chunk lookups in the fuel and oil galleries (read from code, minor)

`GalleryFuelSupply.tank` and `GalleryOilSupply` use `level.isLoaded(pos) && level.getBlockEntity(pos)`, which is two chunk
lookups, where `LoadedBlocks.blockEntity` does one. `availableFluid()` walks the heads and does a data-map lookup on every
`fuel()` call. Minor. **Fix:** step 1.

### F6. Rescans: a periodic safety net, plus wide triggers (unmeasured)

- `EngineTopology` rescans every engine in full every `REVALIDATE_INTERVAL` = 100 ticks, spread over ticks by position hash.
  The cost is proportional to engine size, and lands in one tick.
- `gearingChanged`: any `IRotate` block placed or broken (by a player or a deployer) marks every engine within 64 blocks for
  a full rescan. `rebuildNear` walks every layout and segment in the level for each call.
- `CrankshaftBlock.neighborChanged` marks the engine dirty for any neighbour update along the crank axis.
- **Measure:** F in step 0. **Options:** step 3. Both need care, because the revalidation is the safety net for changes no
  block reports.

### F7. Tickers on parts that do nothing on the server (unmeasured, probably small)

Create's `IBE` gives every `SmartBlockEntity` a ticker on both sides. Cylinders, turbos, superchargers and starters only run
behaviours on the server. **Heads must keep ticking:** the tank's sync cooldown lives in `SmartFluidTankBehaviour.tick`.
**Measure:** E in step 0.

### F8. Engine glow can flicker on a misfiring engine (read from code, the flicker is a guess)

`EngineReadouts.syncDiagnostics` sets the glow every sync from `state()`, which is RUNNING (lit) when any cylinder's last
cycle fired and COASTING (dark) otherwise. Nothing smooths it. An engine that misfires often (starved of fuel, soiled plugs, a
lean mix, one cylinder at low RPM) can flip between the two on successive syncs. Each flip is `EngineGlow.set`, a
`setBlock(..., UPDATE_ALL)` on every head and housing: light updates, neighbour updates and a chunk-section rebuild on every
client in range. Clean starts and stops are fine. **Measure:** G in step 0. An observer facing a head sees every flip, so
smoothing the glow changes redstone timing (author's call, step 4).

### Checked and fine

`LoadedBlocks` (one chunk lookup). The battery bank walk (cached for about 1 s, shared by the bank). Speed and capacity
publishing (rate-limited). Summary sync (gated by `differsFrom`). `EngineTopology.tick` (O(engines) each tick, trivial).
`WearModeSync`.

`PaintMigration.onChunkLoad` reads only the palettes, on every chunk load, forever. It is cheap, but could be gated once a
world is migrated. `Operators` events run `BuiltInRegistries.BLOCK.getKey` on every block placed, used or broken in the
world. That is cheap, and could be an `instanceof` or a set. Neither is worth a change of its own: do them only when the
file is being changed anyway.

Also open from [ROADMAP-3.0.md](ROADMAP-3.0.md), "Speed (server tick)": inputs that are read every tick, the status objects
`syncDiagnostics` rebuilds, and `reportMilestones` on every sync. Measured by H in step 0.

## The plan

### When a finding is worth a fix

Proposed bar (the author may set another): a finding is worth fixing when, averaged over a tick, it costs a real build more
than the engine's own simulation does (0.04 ms an engine, measured 2026-11-19); or when it makes a single tick spike past
1 ms (2% of the 50 ms tick); or when an engine sends a watching player more than a Create machine of the same size does (the
references in D). Below the bar, the finding is written off here with its figure, not fixed.

### Step 0. Measure (a probe in a private copy)

Keep it out of the main checkout. `ce_run.py --copy` mirrors over a copy, so:

1. `python tools/ce_run.py compile --copy perfprobe` creates `../create-engines-perfprobe`.
2. Add a GameTest class, PerfProbeGameTests, to the copy's `gametest` package only. Make its tests not required, and have
   them log their results under a marker.
3. Run it with the copy's own script: `python ../create-engines-perfprobe/tools/ce_run.py gametest`, without `--copy`, so the
   copy is not mirrored again. Run it in the background. The copy's first run has a clean `run/`.

Measurements. Repeat each timing at least three times and give the spread, as `StressScaleGameTests` shows machine load
moves single ticks by a factor of three.

- **A. Cost against network size (F1, F2).** Time `crank.publishSpeed(v)` (alternating two values) and `publishCapacity` on
  networks of 0, 64, 256 and about 800 blocks. Build a plane of small cogwheels with axis X in the YZ plane of `empty_large`
  (48x20x48, about 800 cogs), joined to the crank's end shaft. Record µs and bytes allocated per call.
- **B. The reference network.** The same plane driven by a Create creative motor whose speed is changed the same way: the
  cost any Create source pays, so the extra share that is ours is plain.
- **C. How often (F1, F2).** Speed and capacity publishes over 400 ticks: steady, under load steps, warming up from cold,
  and with a governor holding a speed. Poll `getGeneratedSpeed()` and the published capacity each tick.
- **D. Sync traffic with a player (F3).** `GameTestHelper.makeMockServerPlayerInLevel` puts a real `ServerPlayer` in the
  player list on an `EmbeddedChannel`, so the server tracks chunks for it and builds the packets. Drain the channel's outbound
  messages every tick: count packets by type, and size each block-entity tag with `NbtIo.write`. Check first that packets
  reach the queue at all (the connection's protocol state may need setting), and remove the player afterwards, since it is in
  the shared player list. Cross-check by reading `ChunkHolder.changedBlocksPerSection` by reflection at the end of each tick
  (verified: the chunk tick that clears it runs before block entities tick, so the end of a tick sees all of that tick's
  changes). Report packets and bytes a second for the 1-cylinder and 12-cylinder lines, with fuel draining. References: a
  Create fluid tank drained by a pump at the same rate, and network B.
- **E. Idle tickers (F7).** `StressRigs.cost` for every block entity of the 12-cylinder line (copy
  `StressScaleGameTests.buildLine` or call it by reflection), split by part.
- **F. Rescans (F6).** `EngineScanner.scan` µs for the crowd engine and the 12-cylinder line; and how many rescans a deployer
  placing and breaking a cogwheel every 20 ticks within 64 blocks causes over 400 ticks.
- **G. Glow flips (F8).** `setBlock` calls from `EngineGlow.set` over 400 ticks on a fuel-starved one-cylinder engine and on
  one at its lowest running speed.
- **H. The sync tick.** The crank's tick when `ticks % SYNC_INTERVAL == 0` against a plain tick, on the 12-cylinder line:
  the price of `syncDiagnostics` and `reportMilestones`.

Write the figures into a new section of this page, "Measured", with the date, the machine and the copy's commit. Then mark
each finding as over or under the bar.

### Step 1. Behaviour-preserving fixes that need no figures

Each is its own commit with its tests. Neither touches `engine/sim`, so `compat/behaviour.txt` and `compat/trajectories.txt`
cannot move; check they did not.

- **The alternator (F4).** One `BlockCapabilityCache` per side for the FE push (NeoForge keeps it current as blocks change),
  a static `Direction[]` in place of `Direction.values()` (as `Signals` keeps one; `EngineController.SIDES` is
  package-private), and `LoadedBlocks.blockEntity`. Cache the
  neighbouring `BatteryBlockEntity`s, cleared when a neighbour changes or the engine reattaches (`attachToEngine`), but keep
  calling `bank()` on each, since a bank can grow at its far end without the alternator hearing of it. Reuse one list for the
  batteries in place of three new collections. Tests: the alternator GameTests pass unchanged; new GameTests that an FE
  receiver placed beside a running alternator starts receiving at once and one broken stops it cleanly, that a battery placed
  beside it mid-run starts charging, and that a battery added at the far end of an attached bank is charged too; and a
  `StressRigs.cost` check that a running alternator's tick allocates nothing.
- **The galleries (F5).** `LoadedBlocks.blockEntity` in `GalleryFuelSupply` and `GalleryOilSupply`. The fuel GameTests
  must pass unchanged. Leave the data-map lookup unless E shows it.

### Step 2. Budgets, from the figures

Once step 0 has numbers, the costs that grow with network size and players become budgets, in a new GameTest class (not
`SmokeAuditGameTests`, which is already too long), each in its own GameTest batch so the mock player never sits beside
another test:

- **Network size.** The work for one published speed on a 256-block network, and how often a steady engine and a loaded one
  publish over 400 ticks.
- **Sync traffic.** Packets and bytes a second for a running 12-cylinder line with one player watching.

Prefer counts to times: a count of publishes, packets or bytes is the same on every machine, so it can be pinned at the
measured figure. A time limit needs the headroom the crowd budget has (2 ms against 0.62 measured). Each new budget gets a
break in `scripts/smoke-mutations.ps1` that turns it red, and a row in [SMOKE.md](SMOKE.md), "Proof it can fail".

### Step 3. Fixes the figures justify

Only the findings over the bar. Each keeps the sim untouched, and its budget from step 2 shows the gain.

- **Head tank sync (F3).** Sync a head's tanks only when the fill level the client shows changes (or on a longer cooldown),
  in place of Create's 8-tick lazy sync. It changes no factory and no save, but goggles and the fuel visuals update less
  often, so the changelog says by how much. Test: the client-side fill level, read from the update tag, still follows a
  draining head within the new interval, and a fill from empty shows at once.
- **The summary (F3).** Keep it out of update tags that do not carry what changed.
- **Revalidation (F6).** Before the full rescan every 100 ticks, check a cheap hash of the states the scan reads and skip it
  when nothing moved. Narrow `gearingChanged` to engines whose crank network the changed block touches. Both must still catch
  a change no block reports: add a GameTest that swaps an engine part with `setBlock` flags that skip neighbour updates and
  checks that the engine notices within 100 ticks, if none exists.
- **Idle tickers (F7).** Return no server ticker for cylinders, turbos, superchargers and starters, never heads. Test: every
  GameTest for those parts passes, and their Create behaviours (value boxes, goggles) still work on a server.
- **The sync tick (H).** The ROADMAP-3.0 ideas: build a part's status only when it changed, and an early exit for
  `reportMilestones`, which must never miss a milestone (test: each milestone still awards after the change).

### Step 4. The author's decisions

These change what a factory does, so within 2.x each needs the author's yes naming it, an option existing builds do not use,
or 3.0 ([COMPATIBILITY.md](COMPATIBILITY.md), rule 2).

- **Speed publishing (F1).** Options: a wider deadband or longer interval on big networks; quantised published speeds;
  publishing only a settled speed (the mean over the interval). All of them make machines on the network follow the engine
  later or in coarser steps. Recommended, if A and C put it over the bar: a server option, off by default in 2.x and on in
  3.0, that publishes only a settled speed with a wider deadband once the network has more than about 100 members (Create
  keeps the size, `KineticNetwork.getSize`). If C shows a loaded engine rarely republishes, leave it.
- **Capacity publishing (F2).** The same shape. Keep the drop to 0 immediate: it is what stops a network when the engine
  dies.
- **Glow (F8).** If G shows flips, keep a head lit for a few syncs after its last firing. It changes when an observer on a
  head pulses, so it needs the author's yes as an exception, or an option. Recommended as an exception: a flickering light
  is a visible defect, and an observer on a head is a rare build.

Questions for the author, once step 0 is done: is the bar above right; which of F1, F2 and F8 to take, and how (exception,
option, or 3.0).

### Where it ships

Steps 0 to 3 go in 2.5 Open Garage, the release being built on `open-garage`. None needs a release exception, since none
changes what a factory does; the head sync's slower display is said in the changelog. A step 4 change ships in 2.5 only with
its exception recorded in that release's record with the author's approval, or behind its option; otherwise it waits for
3.0. When steps 0 to 3 are done, the open items move to [ROADMAP-3.0.md](ROADMAP-3.0.md), "Speed (server tick)", with
their figures, and this page is deleted.

### Done looks like

- "Measured" filled in, with each finding marked over or under the bar.
- The alternator and gallery fixes committed with their tests.
- The network-size and sync-traffic budgets in the GameTest suite, each proved able to fail.
- Each of F3, F6, F7 and H fixed or written off with its figure.
- The author's answers on F1, F2 and F8, and whatever they chose built and recorded.

## Rules for whoever builds the fixes

- A behaviour-preserving change leaves `compat/behaviour.txt` and `compat/trajectories.txt` untouched. Re-run pitest after
  touching `engine/sim`.
- Anything that changes when or what the engine publishes to Create (F1, F2), or when a block state changes (F8), changes
  what players' factories see. Within 2.x it is the author's call, behind an option, or for 3.0 (CLAUDE.md, "Genuinely
  intended behaviour changes").
- New behaviour gets new tests. A budget is set from a measured figure and never loosened to pass; a flaky one is fixed or
  dropped.
- A new setting goes in `CEConfig`, and [CONFIG.md](CONFIG.md) is regenerated, not hand-edited.
