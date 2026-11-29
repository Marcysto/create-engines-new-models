# Server performance plan (2026-11-29)

What the mod costs a real server: big Create networks and players watching, which no GameTest budget covers. Our code was
read, and Create's and Minecraft's code was checked where a finding says so. Step 0, the measurements, was done on 2026-11-29
(see [Measured](#measured-2026-11-29)), and steps 1 and 2 were built the same day (see [Built](#built-2026-11-29)). Step 3
and step 4 wait on the author. Each finding says whether it is measured, verified in library code, read from our code, or
still a guess. The findings and figures below are as measured, before step 1.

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

### F1. Each published speed change walks the whole network twice (verified in Create's code; measured, over the bar)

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
and only for a change of at least 4% (or at least 1 RPM). Most Create sources change speed only when a player acts, so an
engine is likely the most frequent republisher on the network it drives.

**Measured** (A to C): about 2 ms a publish on a 79-block network and 8 to 13 ms (4.5 MB allocated) on an 815-block one, the
same as a Create creative motor pays on the same network, so the cost is Create's propagation and the lever is how often we
call it. An engine publishes 15 times while it starts, 4 while it warms up, none once steady, and up to 14 times in 20 s when
starved of fuel. Changing that is a **behaviour change and the author's call** (step 4).

Create also breaks a block whose speed flickers too often (`propagateNewSource` destroys it once its flicker score passes
128). The probe tripped that by publishing every tick; the 10-tick interval keeps engines clear of it, so no change may
publish more often than that.

### F2. Capacity changes touch every network member (verified in Create's code; measured, under the bar)

`EngineRating.publishCapacity` publishes on a change of at least 5% every `CAPACITY_INTERVAL` = 5 ticks, a drift every
`SETTLE_INTERVAL` = 40, or at once when it drops to 0. That calls `notifyStressCapacityChange`, then Create's
`KineticNetwork.updateCapacityFor` and `updateCapacity`, which calls `sync()`. Verified in bytecode: `sync` calls
`updateFromNetwork` on every member, which always calls `setChanged()` and sends data only for a member whose overstressed
state flips. Verified in source: `setChanged` runs `Level.updateNeighbourForOutputSignal`, which reads all six neighbours and
calls `onNeighborChange` on each. So no packets in the normal case, but six neighbour reads for every member.

**Measured** (A, C): 0.2 to 0.35 ms a publish on an 815-block network, and at most 14 publishes in 20 s (a governed engine):
about 0.01 ms a tick. Under the bar; leave it.

### F3. Sync traffic is in no budget (verified in Minecraft's and Create's code; measured, over the bar for heads only)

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

**Measured** (D): a running engine sends a watching player about 0.9 KB/s (one cylinder) or 1.8 KB/s (twelve), and building
those tags costs the main thread next to nothing. The head is the part over the bar: it sends 2.6 times what a Create fluid
tank sends when drained at the same rate. The crank summary is the other large share (400 B/s on one cylinder).

- **Options (behaviour-preserving for the sim):** step 3. The client reads the head fluid for its goggles only.
- **The comparison was not a fair one** (2026-11-29, building step 2). The probe filled the head up every 10 ticks and
  never filled the reference tank, so about half the head's packets answered fills the tank never had. See
  [Built](#built-2026-11-29).

### F4. The alternator allocates and does capability lookups every tick (read from code, cheap to fix)

`AlternatorBlockEntity.tick` calls `batteries()`, which builds two `LinkedHashSet`s and an `ArrayList`, calls
`Direction.values()`, and does an `isLoaded` plus a `getBlockEntity` per side. `supplyEnergy` then does a `getBlockEntity`
and a `level.getCapability(EnergyStorage)` on six sides every tick. **Fix:** step 1.

### F5. Double chunk lookups in the fuel and oil galleries (read from code, minor)

`GalleryFuelSupply.tank` and `GalleryOilSupply` use `level.isLoaded(pos) && level.getBlockEntity(pos)`, which is two chunk
lookups, where `LoadedBlocks.blockEntity` does one. `availableFluid()` walks the heads and does a data-map lookup on every
`fuel()` call. Minor. **Fix:** step 1.

### F6. Rescans: a periodic safety net, plus wide triggers (measured, under the bar but for one case)

- `EngineTopology` rescans every engine in full every `REVALIDATE_INTERVAL` = 100 ticks, spread over ticks by position hash.
  The cost is proportional to engine size, and lands in one tick.
- `gearingChanged`: any `IRotate` block placed or broken (by a player or a deployer) marks every engine within 64 blocks for
  a full rescan. `rebuildNear` walks every layout and segment in the level for each call.
- `CrankshaftBlock.neighborChanged` marks the engine dirty for any neighbour update along the crank axis.

**Measured** (F): one scan of the 12-cylinder line is 0.15 to 0.43 ms and allocates 173 KB. Spread over 100 ticks, that is
about 3 µs a tick: under the bar. Worked out, not measured: one kinetic block placed beside sixteen such engines rescans all
of them in one tick, about 4 ms, which is over the spike bar but happens only while someone builds beside a big bank. Step 3.

### F7. Tickers on parts that do nothing on the server (measured, under the bar)

Create's `IBE` gives every `SmartBlockEntity` a ticker on both sides. Cylinders, turbos, superchargers and starters only run
behaviours on the server. **Measured** (E): 52 to 92 ns a part, 4.5 to 7.9 µs a tick for all of the 12-cylinder line's parts
together. Under the bar; leave them.

### F8. Engine glow flickers on a starved engine (read from code; measured, under the bar on the server)

`EngineReadouts.syncDiagnostics` sets the glow every sync from `state()`, which is RUNNING (lit) when any cylinder's last
cycle fired and COASTING (dark) otherwise. Nothing smooths it. Each flip is `EngineGlow.set`, a `setBlock(..., UPDATE_ALL)` on
every head and housing: light updates, neighbour updates and a chunk-section rebuild on every client in range.

**Measured** (G): an engine fed half the fuel it burns flips 9 times in 20 s; fed a quarter, 5; fed nearly all, 0 to 2. A flip
costs the server 3 to 5 µs, so the server cost is under the bar. The client's rebuild and light work per flip were not
measured. The flicker is visible, and an observer facing a head sees every flip, so smoothing it changes redstone timing
(author's call, step 4).

### Checked and fine

`LoadedBlocks` (one chunk lookup). The battery bank walk (cached for about 1 s, shared by the bank). Speed and capacity
publishing (rate-limited). Summary sync (gated by `differsFrom`). `EngineTopology.tick` (O(engines) each tick, trivial).
`WearModeSync`.

`PaintMigration.onChunkLoad` reads only the palettes, on every chunk load, forever. It is cheap, but could be gated once a
world is migrated. `Operators` events run `BuiltInRegistries.BLOCK.getKey` on every block placed, used or broken in the
world. That is cheap, and could be an `instanceof` or a set. Neither is worth a change of its own: do them only when the
file is being changed anyway.

Also open from [ROADMAP-3.0.md](ROADMAP-3.0.md), "Speed (server tick)": inputs that are read every tick, the status objects
`syncDiagnostics` rebuilds, and `reportMilestones` on every sync. **Measured** (H): under the bar.

## Measured (2026-11-29)

Three runs of the probe (step 0) on the GameTest server, on the author's development machine, in the private copy
`../create-engines-perfprobe`. It was mirrored from the working tree at `b5fb6a5`, which also held another session's
uncommitted config work, and every required GameTest passed in each run. Each probe test ran in a batch of its own, so no
other test shared its ticks. Times are the smallest to the largest sample of run 3 unless a range says it spans runs; counts
were the same in every run that took them. The engines are the 1-cylinder `TestEngine` and the 12-cylinder line of
`StressScaleGameTests`, both on diesel, running at about 164 RPM. The probe itself is not committed: step 2 turns the parts
worth keeping into tests.

**Probe faults, fixed for run 3.** Run 1 changed speeds several times inside one tick, and run 2 once a tick. Create's flicker
rule broke a block after six publishes and cut the engine off its network (see F1). Run 3 publishes every 10 ticks, as an
engine may. Run 1 also timed the 12-cylinder sync test out, and run 2 counted another test's alternator nearby; run 3 counts
only positions inside the test.

**A and B. One publish against the size of the network.** The network is a plane of small cogwheels on the engine's output
shaft, which is a dense worst case: every cog meshes with four. A line of shafts was not measured. Every publish marked
every block of the network to be sent.

| Network (blocks) | A speed publish | Allocated | A capacity publish | Update tags, built once for watching players |
| --- | --- | --- | --- | --- |
| 12 (the engine alone) | 0.11 to 0.18 ms | 39 KB | 7 to 14 µs | 0.08 ms, 2.3 KB |
| 79 (64 cogs) | 1.3 to 2.7 ms | 390 KB | 21 to 37 µs | 0.10 ms, 9.2 KB |
| 271 (256 cogs) | 2.5 to 4.6 ms | 1.5 MB | 0.07 to 0.18 ms | 0.42 ms, 29 KB |
| 815 (800 cogs) | 8.0 to 13.2 ms | 4.5 MB | 0.21 to 0.35 ms | 0.56 ms, 84 KB |
| 801, B: a creative motor in place of the engine | 10.3 to 11.6 ms (10.5 to 12.7 in run 2) | 4.5 MB | | 0.70 ms, 82 KB |

**C. How often an engine publishes,** in 400-tick windows (20 s), on the 1-cylinder engine:

| Phase | Speed publishes | Capacity publishes |
| --- | --- | --- |
| Starting: cranking and catching, 80 to 139 RPM (300 ticks) | 15 | 9 |
| Warming, 139 to 163 RPM | 4 | 1 |
| Steady | 0 | 1 |
| Load steps: three presses through a clutch, switched four times (142 to 164 RPM) | 2 | 0 |
| Governed at 80 RPM | 0 | 14 (9 while warming) |
| Starved (from G): fed half, a quarter, an eighth of what it burns | 1 to 4, 8 to 11, 11 to 14 | 3 to 10 |

Together with A, an engine driving 800 cogs pays about 0.5 ms a tick while it starts, 0.1 ms while it warms, nothing once
steady and up to 0.35 ms when starved, in ticks that each take 8 to 13 ms. With a player watching, each publish also sends
that player about 84 KB.

**D. What one watching player is sent,** a mock player with the server building real packets, measured as uncompressed bytes
in the play protocol, over 400 ticks of a running engine:

| Source | 1 cylinder | 12 cylinders |
| --- | --- | --- |
| Heads | 381 B/s (1.3 packets a second) | 1406 B/s (4.8 a second, 0.4 a head) |
| Crank summary | 400 B/s (0.65 a second) | 161 B/s (0.2 a second) |
| Cylinders | 29 B/s | 173 B/s |
| Other engine parts, and the block updates sent with each | 94 B/s | 64 B/s |
| The engine in all | about 0.9 KB/s | about 1.8 KB/s |
| Reference: a Create fluid tank drained at the 1-cylinder head's rate | 146 B/s (0.55 a second) | |

A further 145 B/s was not sorted by position: Create's chain conveyor and server speed and NeoForge's time (136 B/s, not
ours), and a few sounds (8 B/s). Building one update tag costs about 0.7 µs (from A), so a few a second is nothing on the
main thread.

**E. Idle tickers.** Every block entity of the 12-cylinder line but the primary crank (37 camshafts, 35 crank blocks, 12
cylinders, 12 heads, a starter, the motor and a few shafts): 52 to 92 ns each, 4.5 to 7.9 µs a tick together (three runs).

**F. Rescans.** `EngineScanner.scan` of the 12-cylinder line: medians 0.15, 0.27 and 0.27 ms over the three runs (0.43 ms at
most), 173 KB allocated. Of the 1-cylinder engine: 23 to 64 µs, 24 KB.

**G. Glow flips** in 400 ticks, fuel cut to 1 mB every 40, 80, 160 or 320 ticks (about 93%, 47%, 23% and 12% of the burn):
0 to 2, 9, 5, and 2 to 3. One flip: 3 to 5 µs (the first, 48 µs).

**H. The sync tick.** Two crank ticks in every ten stand out: on the 12-cylinder line, 46 to 84 µs and 34 to 58 µs against
16 to 26 µs for the rest; on one cylinder, 6 to 13 µs and 5 to 9 µs against 2.6 to 4.4 µs. About 8 µs a tick averaged on the
12-cylinder line, 1.3 µs on one cylinder.

**Against the bar:**

| Finding | Verdict |
| --- | --- |
| F1 speed publishing | **Over.** 2 ms at 79 blocks and 8 to 13 ms at 815, against the 1 ms spike bar; 0.1 to 0.5 ms a tick averaged on 815 blocks while starting, warming or starved, against 0.04 ms. |
| F2 capacity publishing | Under: about 0.01 ms a tick at most. |
| F3 sync traffic | **Over for heads** by the Create comparison (2.6 times a Create tank). Small in bytes, and no main-thread cost. The comparison was unfair: see [Built](#built-2026-11-29). |
| F6 rescans | Under for the periodic rescan. The gearing trigger is worked out at about 4 ms beside sixteen 12-cylinder engines, over the spike bar but rare. |
| F7 idle tickers | Under: 5 to 8 µs a tick for a whole 12-cylinder line. |
| F8 glow | Under on the server. The flicker itself is real when fuel runs short; its client cost is unmeasured. |
| H sync tick | Under: about 8 µs a tick. |

## Built (2026-11-29)

**Step 1.** The alternator (F4) and the galleries (F5) are fixed. One change from the plan below: neighbouring batteries are
looked up each tick, not remembered. One lookup a side allocates nothing, and a remembered neighbour could miss a battery
placed without a block update, or one in a chunk that loaded later. A running alternator with nothing to charge allocates
nothing a tick (`AlternatorGameTests`; it was 3.2 bytes until the last iterator went). Sharing charge between batteries
with room still allocates (`BatteryBank.fill`), which was not part of this plan.

**Step 2.** `ServerBudgetGameTests` pins the publish counts of C (all six windows came out as measured), the positions one
publish marks (79 of 79 on a 79-block network), and what a watching player is sent over 400 ticks:

| | 1 cylinder | 12 cylinders |
| --- | --- | --- |
| Cylinder heads | 26 packets, 7618 bytes | 96 packets, 28128 bytes |
| Crank summary | 13 packets, 7999 bytes | 4 packets, 3212 bytes |
| Cylinders | 2 packets, 578 bytes | 12 packets, 3468 bytes |
| Other block entities | 9 packets, 1378 bytes | none |
| Changed blocks of the mod | 45 | 112 |

Block changes are counted as blocks, not packets or bytes: GameTests are placed at a random spot each run, which decides how
many changes share a packet.

**F3 measured again, fairly.** Two Create fluid tanks given every fill and drain the head's fuel and oil tanks got sent
**26 packets, the same as the head**, and 6594 bytes against its 7618: the head sends 16% more, in bigger packets, not 2.6
times as much. Most of the 2.6 was the probe's own refilling. By the bar below the head is only just over it (about 50 B/s
a running 1-cylinder engine), and step 3's aim of the single drained tank's 146 B/s no longer has a fair reference.
**Recommended: write step 3's head fix off**, since it would make goggles lag for little saved. The author's call.

## The plan

### When a finding is worth a fix

Proposed bar (the author may set another): a finding is worth fixing when, averaged over a tick, it costs a real build more
than the engine's own simulation does (0.04 ms an engine, measured 2026-11-19); or when it makes a single tick spike past
1 ms (2% of the 50 ms tick); or when an engine sends a watching player more than a Create machine of the same size does (the
references in D). Below the bar, the finding is written off here with its figure, not fixed.

### Step 0. Measure (done, 2026-11-29)

The figures are in [Measured](#measured-2026-11-29). How it was run, so it can be run again:

1. `python tools/ce_run.py compile --copy perfprobe` creates `../create-engines-perfprobe`.
2. A GameTest class, PerfProbeGameTests, in the copy's `gametest` package only: five tests, none required, each in a batch
   of its own, logging under the marker `[perfprobe]`. Running `--copy perfprobe` again mirrors over the copy and deletes it.
3. Run with the copy's own script: `python ../create-engines-perfprobe/tools/ce_run.py gametest`, without `--copy`, in the
   background. A run takes about 4.5 minutes with the rest of the suite.

The parts that needed care:

- **D:** the probe's player is a `ServerPlayer` on an `EmbeddedChannel`, as in `GameTestHelper.makeMockServerPlayerInLevel`,
  but built by hand so that NeoForge's ad-hoc channel set can be set to one that holds every channel before the player
  joins. Otherwise NeoForge refuses modded payloads to it ("may not be sent to the client"). The probe acknowledges chunk
  batches and sends chunks itself each tick, since nothing ticks the player's connection, and sizes every packet with the
  play protocol's codec.
- **A:** at most one publish every 10 ticks (Create's flicker rule, F1), and the positions marked are read from
  `ChunkHolder.changedBlocksPerSection` by reflection. The chunk tick that clears it runs before block entities tick, so the
  end of a tick sees all of that tick's changes.

### Step 1. Behaviour-preserving fixes that need no figures (done)

Each is its own commit with its tests. Neither touches `engine/sim`, so `compat/behaviour.txt` and `compat/trajectories.txt`
cannot move; check they did not.

- **The alternator (F4).** One `BlockCapabilityCache` per side for the FE push (NeoForge keeps it current as blocks change),
  a static `Direction[]` in place of `Direction.values()` (as `Signals` keeps one; `EngineController.SIDES` is
  package-private), and `LoadedBlocks.blockEntity`. Cache the neighbouring `BatteryBlockEntity`s, cleared when a neighbour
  changes or the engine reattaches (`attachToEngine`), but keep calling `bank()` on each, since a bank can grow at its far
  end without the alternator hearing of it. Reuse one list for the batteries in place of three new collections. Tests: the
  alternator GameTests pass unchanged; new GameTests that an FE receiver placed beside a running alternator starts receiving
  at once and one broken stops it cleanly, that a battery placed beside it mid-run starts charging, and that a battery added
  at the far end of an attached bank is charged too; and a `StressRigs.cost` check that a running alternator's tick allocates
  nothing.
- **The galleries (F5).** `LoadedBlocks.blockEntity` in `GalleryFuelSupply` and `GalleryOilSupply`. The fuel GameTests
  must pass unchanged. Leave the data-map lookup: E shows the parts' own ticks are already cheap.

### Step 2. Budgets, from the figures (done)

The costs that grow with network size and players become budgets, in a new GameTest class (not `SmokeAuditGameTests`,
which is already too long), each in its own GameTest batch so the mock player never sits beside another test:

- **Publishing.** Speed and capacity publishes over each window of C, pinned at the counts measured (15 and 9 starting, 4
  and 1 warming, 0 and 1 steady, 0 and 14 governed). A change that publishes more often fails.
- **Network size.** One publish marks every block of the network and no more (the marked count equals the network's size).
- **Sync traffic.** Packets and bytes a second for a running 1-cylinder and 12-cylinder engine with one player watching,
  pinned at the figures in D. The mock player must be set up as in step 0.

All three are counts, which are the same on every machine, so they can be pinned at the measured figure; the times in A are
not budgets (a time limit would need the headroom the crowd budget has, 2 ms against 0.62 measured). Each new budget gets a
break in `scripts/smoke-mutations.ps1` that turns it red, and a row in [SMOKE.md](SMOKE.md), "Proof it can fail".

### Step 3. Fixes the figures justify (not built: see [Built](#built-2026-11-29))

- **Head tank sync (F3).** Sync a head's tanks only when the fill level the client shows changes (or on a longer cooldown),
  in place of Create's 8-tick lazy sync, aiming at no more than a Create tank sends at the same drain (146 B/s against the
  head's 381). It changes no factory and no save, but goggles and the fuel visuals update less often, so the changelog says
  by how much. Test: the client-side fill level, read from the update tag, still follows a draining head within the new
  interval, and a fill from empty shows at once. The sync-traffic budget from step 2 is lowered to the new figure.
- **The gearing trigger (F6), only if a real bank shows it.** Narrow `gearingChanged` to engines whose crank network the
  changed block touches. It must still catch a change no block reports: add a GameTest that swaps an engine part with
  `setBlock` flags that skip neighbour updates and checks that the engine notices within 100 ticks, if none exists.

Written off with their figures (under the bar): capacity publishing (F2), the periodic rescan (F6), idle tickers (F7), the
glow's server cost (F8), and the sync tick with its milestone scan (H). The crank summary's 400 B/s is the next-largest
share of F3; it is under the bar on its own and stays as it is unless step 3's head fix leaves the engine over.

### Step 4. The author's decisions

These change what a factory sees, so within 2.x each needs the author's yes naming it, an option existing builds do not use,
or 3.0 ([COMPATIBILITY.md](COMPATIBILITY.md), rule 2).

- **Speed publishing (F1).** Every publish is Create's full propagation, so the only lever is publishing less often, and
  never more often than every 10 ticks (Create's flicker rule). Options: a wider deadband on big networks; a longer interval
  on big networks; quantised published speeds; publishing only a settled speed. All of them make machines on the network
  follow the engine later or in coarser steps. Recommended: a server option, off by default in 2.x and on in 3.0, that
  widens the 4% deadband to about 10% once the network has more than about 100 members (Create keeps the size,
  `KineticNetwork.getSize`). Start, stop and reverse stay immediate. Estimated from C, not measured: starting would drop
  from 15 publishes to about 6, warming from 4 to about 2. The publishing budget from step 2 gets a second set of counts with
  the option on.
- **Glow (F8).** Keep a head lit for a few syncs after its last firing, so a starved engine stops flickering. The server
  saves almost nothing (3 to 5 µs a flip); the reason is the visible flicker and the client's rebuilds. It changes when an
  observer on a head pulses, so it needs the author's yes as an exception, or an option. Recommended only if the author
  wants the flicker gone; otherwise leave it.

Questions for the author: is the bar above right; is F1 taken, and how (option, exception, or 3.0); is F8 worth an exception.

### Where it ships

Steps 1 to 3 go in 2.5 Open Garage, the release being built on `open-garage`. None needs a release exception, since none
changes what a factory does; the head sync's slower display is said in the changelog. A step 4 change ships in 2.5 only with
its exception recorded in that release's record with the author's approval, or behind its option; otherwise it waits for
3.0. When steps 1 to 3 are done, the open items move to [ROADMAP-3.0.md](ROADMAP-3.0.md), "Speed (server tick)", with
their figures, and this page is deleted.

### Done looks like

- ~~"Measured" filled in, with each finding marked over or under the bar.~~ Done 2026-11-29.
- ~~The alternator and gallery fixes committed with their tests.~~ Done 2026-11-29.
- ~~The publishing, network-size and sync-traffic budgets in the GameTest suite, each proved able to fail.~~ Done 2026-11-29.
- The head sync fixed and its budget lowered; the gearing trigger fixed or written off with a figure from a real bank.
- The author's answers on the bar, F1 and F8, and whatever they chose built and recorded.

## Rules for whoever builds the fixes

- A behaviour-preserving change leaves `compat/behaviour.txt` and `compat/trajectories.txt` untouched. Re-run pitest after
  touching `engine/sim`.
- Anything that changes when or what the engine publishes to Create (F1, F2), or when a block state changes (F8), changes
  what players' factories see. Within 2.x it is the author's call, behind an option, or for 3.0 (CLAUDE.md, "Genuinely
  intended behaviour changes").
- New behaviour gets new tests. A budget is set from a measured figure and never loosened to pass; a flaky one is fixed or
  dropped.
- A new setting goes in `CEConfig`, and [CONFIG.md](CONFIG.md) is regenerated, not hand-edited.
