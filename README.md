<p align="center"><img src="docs/images/icon.png" alt="Create: Engine Engineer" width="160"></p>

# Create: Engine Engineer

[![Verify](https://github.com/R-unic/create-engines/actions/workflows/verify.yml/badge.svg?branch=master)](https://github.com/R-unic/create-engines/actions/workflows/verify.yml?query=branch%3Amaster)
[![Latest release](https://img.shields.io/github/v/release/R-unic/create-engines)](https://github.com/R-unic/create-engines/releases/latest)
[![CurseForge downloads](https://img.shields.io/curseforge/dt/1780905?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/create-engine-engineer)
[![License](https://img.shields.io/github/license/R-unic/create-engines)](LICENSE)
[![Discord](https://img.shields.io/badge/Discord-join-5865F2?logo=discord&logoColor=white)](https://discord.gg/QYVpy2dqGE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/runic_)

A [Create](https://github.com/Creators-of-Create/Create) addon for building internal combustion engines out of
individual parts. The engine you assemble drives your Create machines. You can start with one crude cylinder and work up
to a boosted V12 made from precision parts.

Minecraft 1.21.1, NeoForge 21.1.219 or newer, Create 6.0.10 (build 257 or newer, not 6.1).

No other version or loader is released yet. [docs/PORTS.md](docs/PORTS.md) says what is planned.

> [!NOTE]
> **Built with AI.** Nearly all of the code, models, textures, sounds, Ponder scenes and docs were written by an AI
> (Claude) at my direction. I have played, tested and reworked almost all of it over many passes, and it ships with
> unit tests and in-world GameTests. It is still a young mod, but you shouldn't have to expect things to break. If
> something does, please report it on the issue tracker. Block, item and fluid IDs, config keys and ranges, advancement
> IDs, the data-map formats and the public API stay stable within a major version. 2.0 was the one release that renamed
> things (advancement IDs, config files): it carries your advancements, config and casing dye across, and a release that
> changes how an existing engine behaves says so in its changelog. [How AI is used, and what is guaranteed](docs/AI.md).

## Screenshots

![A coupled two-crankshaft engine](docs/images/engine_coupled_overview.png)

| | |
|---|---|
| ![Engine with management sensors](docs/images/engine_management_overview.png) | ![Engine built from precision parts](docs/images/engine_precision_overview.png) |
| Intake and exhaust management | Precision parts |
| ![Flywheel, dynamometer and turbos](docs/images/engine_new_parts.png) | ![Goggle readout on a firing cylinder](docs/images/engine_goggles_cylinder.png) |
| Flywheel, dynamometer and turbos | Diagnostics with Engineer's Goggles |

## Building engines

Crankshafts, throws, cylinders, heads, pistons, rods, camshafts and valves are placed block by block. Cylinders fire in
order and the crank animates with them. Layouts are inline, V, flat, W, X and rotary (Wankel), and cranks can be coupled
for bigger engines. A V can run one camshaft in its valley, which keeps every head face free for pipes.

The **Bank Builder** lays out a whole inline, V, flat, W or X bank in one click, fitting the spark plugs you carry and
adding a cam line if you have a camshaft and lobes; it fills a two-stroke crank with Ported Cylinders. The **Timing
Tool** sets the firing order. A **Blueprint** records an
engine's layout and every dial, copies the tune to another engine of the same build, builds it again from the parts you
carry, exports it as a Create schematic or as text, and hangs on the wall in a Framed Blueprint.

The **Benchtop Designer** packs a whole engine into a small block, the **Packed Engine**, at a half, a quarter or an eighth of
its size: it is cranked by a Starter put against it, runs, shows itself in miniature, takes redstone on its faces, makes less
power and sheds much less heat, and
unpacks to full size with a sneak and wrench, into a space outlined while you hold the wrench; an empty-hand right-click says
how to use it. Oil and coolant pipe into any face, a pump draws only used oil back out, and a
bucket or Jerry Can works by hand. With Create: Pipes'n Physics, tanks above or beside a pack fill it and nothing runs back
out but used oil, through the underside or to a pump sucking on it, and an Oil Sump in the world does the same; heads, rotor housings and Radiators fill
the same way, and pipes draw nothing back out of them. A tank piped to the engine is the pack's fuel tank, its level seen in the miniature, and other mods' cogwheels, chains, tanks and silos (Create:
Bits 'n' Bobs, Create: Connected) work inside it. Build on the designer's own 3D grid, belts and chains included, with undo, a preview of each block,
rows drawn by dragging and the engine's torque, power and fuel use worked out before you pack it, or load a Blueprint.
Its dyno tab draws the curves at all three sizes, its run tab lets you try the engine under load before packing, and draft mode designs with parts you have not made yet.
In the wear mode it names the worn and broken parts of a pack loaded onto it, to be mended there. Every pack
takes a pack casing of its size, and the designer prints an **Engine Plan** that a line of Deployers can build the same
pack from, part by part.

One intake or exhaust opening is enough for four heads (about 99 percent; one for eight gives about 90), so a V8 needs two
of each. Openings that touch count half. The loss is mostly at the top of the rev range.

A crank twists under load. Past eight throws on one unbroken crankshaft the rating falls by 2.5 percent a throw, to at
most 35 percent. A straight twelve loses about a tenth; a V12 or flat twelve has six throws and loses nothing, and cranks
geared together one to one count as separate lines. Only the rating is affected.

There are four crank throws:

- **Crank Throw**: the cheap all-rounder, best on a line of six to eight throws.
- **Lightweight**: half the inertia and less friction. Best on a short engine that already runs smooth (up to five throws,
  on a flywheel or with many cylinders). Counts as one and a half throws towards flex.
- **Heavy-Duty**: twice the inertia, counts as half towards flex, more friction, slow to rev. For very long lines.
- **Balanced** (deploy a zinc ingot on a Crank Throw): cancels 30 percent of its cylinders' ripple without a flywheel's
  mass, for a little more friction and inertia. Best for one or two cylinders with no flywheel.

A **Split Pin** (an iron nugget above an iron ingot makes two) gives a Crank Throw two pins, set apart by its Split Pin
Angle in 5 degree steps, half either side of the throw angle. The two rods of a V ride one each, so a V-twin, V4 or V6 with
an awkward bank angle can still fire evenly.

**Light and Heavy Connecting Rods** trade response against smoothness, and there are high and low compression, lightweight
and precision rotors.

## Fuel, air, oil and heat

Engines take diesel, plant oil, gasoline, kerosene, ethanol, methanol and biodiesel through pipes, throttle bodies and
fuel metering, with spark ignition for the fuels that need it. Kerosene sits between diesel and gasoline and stands up to
boost better than gasoline. Methanol has the least energy per bucket but cools the charge most, so it suits heavy boost if
you can pay for it.

A **Spark Plug** lights a charge, an **Ignition Coil** on it makes a hotter spark, and the **Plasma Injection System** is the
later plug: it takes the Spark Plug's place, burns faster, lights a leaner mixture and never fouls, for twice the battery
charge a firing.

Fuel is made in Create basins: seeds, saplings, sunflowers, cocoa beans or dried kelp to plant oil to diesel, diesel to
kerosene with glowstone, sugar crops to ethanol, logs and water to methanol over a superheated base, and biodiesel from
ethanol or methanol. Biodiesel leaves glycerin, which goes into engine oil and coolant, and used oil can be burned or
recycled.

The **Refining Column** is a multiblock that makes the same fuels more efficiently. It is a square of Reboilers, 1 to 3
wide, on a Blaze Burner or heat exchanger (or more slowly on a Create: Low-Heated Basic Burner), with Column Sections above
and Condensers on top. Its routes are the data recipe type `create_engines:refining`, so packs can add their own. A
**Flare Stack** burns off used oil, a **Soot Trap** catches soot from a rich exhaust, and a **Jerry Can** carries four
buckets and can be set down as a tank.

One **oil sump** against the engine takes oil, coolant and pilot fuel from any face. Oil ages: a spent charge adds some
drag but damages nothing, the sump's Oil Exchange dial lets a running engine change its own oil, and an Oil Filter slows
the ageing. Pilot fuel piped into the sump lets a compression engine with no spark plug run on gasoline or ethanol.

A cold engine drags until it warms up, and a cooled one makes about 6 to 9 percent more power. From 140 degrees an
overheating engine loses power, up to about a quarter at 165 (servers can turn this off). A **Radiator** makes a closed
coolant loop, and an **Exhaust Heat Exchanger** turns exhaust into heat for basins and boilers.

A redstone signal on a camshaft line closes its fuel rack, and full strength cuts the fuel. A **Compression Brake** (on
pistons with exhaust valves) or **Exhaust Brake** (on rotaries) is graded by redstone, stops an engine sooner and holds
back a network that something else is turning.

## Power and control

- Turbochargers (stacked, twin, variable-geometry, anti-lag), plain and variable-drive superchargers, and intercoolers.
- Precision cylinders, heads, pistons and injectors, whose effects a data pack can retune.
- **Two-strokes**, which fire every turn. A Mechanical Saw cuts ports into a Cylinder. With no camshaft it is pumped by its
  crankcase and runs on one pipe of plant oil, or on gasoline with a spark plug; with a camshaft geared 1:1 and a
  Supercharger it is a blown diesel, which takes the Compression Brake.
- **Hi-flow manifolds** that drop in for the standard ones. Wide all the way through, they add about a quarter more torque
  on a V8 at full speed and give back a few percent when slow.
- Flywheels. A rough engine is rated for less, and rotating mass smooths it.
- A 13-gear transmission with an Auto mode and Economy, Normal and Sport shift profiles.
- Differentials: open, limited-slip, torque-sensing, a planetary Center Differential with a torque split, and a Summing
  Differential for two engines on one load.
- A Carburetor that mixes the fuel for every head on its intake, so a crude engine needs no injectors.
- MAF sensors and governors, including a Variable Governor that takes redstone as a hand throttle.
- Starters, batteries (which join into banks) and alternators, with Forge Energy in and out.

Above y 128 the air thins, to about 0.85 of sea level at the build limit, so naturally aspirated engines lose power as they
climb. This matters mostly on Create Aeronautics aircraft, where Sable's air pressure is used. `altitude.altitudeThinning`
turns it off. The biome at the intake also sets the air temperature, so cold biomes make more power and hot ones less
(`altitude.biomeIntakeAir`, on by default).

## Diagnostics

Engineer's Goggles call an engine Healthy, Running rough or Failing and name the one cause to fix first. The
**Dynamometer** draws torque and power curves and compares a run with the last one. The **Black Box** keeps ten minutes of
speed, load and temperature and says why an engine stalled. Display Links read an engine's state, speed, load,
temperature, oil, boost, rated torque, fault, firing order and gear and a battery's charge, and comparators read the sump
tanks. A CC: Tweaked computer draws the firing order with the `firingorder` program.

## Sound and looks

The exhaust note is generated from the engine's speed, firing order and build. A V-twin lopes, a six hums, a crossplane V8
burbles where a flat-plane one does not, a diesel knocks and a dead cylinder limps. Idles are low and thumpy, and opening the
throttle turns the note to a growl. Open exhausts are louder and raspier
than muffled ones, slow big engines hit hard on each firing, and a passing engine shifts in pitch. Turbos whistle and
flutter as you lift off, and an open exhaust burbles on the overrun. Exhaust smoke shows the mixture: a
thin haze when right, black when rich, white while the block is cold.

A **Muffler** quiets the note without costing power. **Noise-cancelling headphones** muffle the world for the wearer.
**Engine Casing** clads cylinders, pipes, cams, shafts and cogwheels in plain, riveted, louvred or window styles and any
dye colour. A **Rain Cap** sits on an exhaust outlet, and a **Maker's Plate** shows an engine's name, builder, Dynamometer
figures and class. These are cosmetic.

Water against a cylinder, head or rotor housing, or over an intake or exhaust, stops an engine. It does no damage. Intake
and exhaust parts can be waterlogged, and that water counts too.

## Wear (optional)

With `wear.wearMode` on (off by default), pistons, rods, head gaskets, spark plugs, turbochargers, apex seals and
batteries wear with speed, heat, load, boost and poor oil, and can fail. A **Service Kit** repairs light wear, and
`wear.wearRate` sets the pace. With it off, nothing wears or breaks. The numbers are in [docs/WEAR.md](docs/WEAR.md).

## Learning

There is a Ponder scene for every part, including why an engine will not start or runs badly, and advancement tracks for
builder, power, tuning, driveline, fuel and service.

| | |
|---|---|
| ![Bank Builder Ponder scene](docs/images/engine_ponder_bank_builder_800.png) | ![Firing order Ponder scene](docs/images/engine_ponder_firing_order_960.png) |
| ![Rotary engine Ponder scene](docs/images/engine_ponder_rotor_560.png) | ![Vanes and anti-lag Ponder scene](docs/images/engine_ponder_turbo_tuning_650.png) |

## Configuration

The server config is `config/create_engines-v2-server.toml` (a world's `serverconfig/` folder can hold its own copy). It is
grouped into `[power]`, `[crankshaft]`, `[fuel]`, `[induction]`, `[heat]`, `[oil]`, `[electrical]`, `[exhaust]`,
`[altitude]`, `[wear]` and `[limits]`; [docs/CONFIG.md](docs/CONFIG.md) lists every setting with its default and range.
Turning a feature off never removes blocks. Settings from earlier versions are moved over on first load.

The client config (`create_engines-v2-client.toml`) covers `[effects]` (particles and their density, `photosensitive`,
camera rumble, engine shake, the gas in cylinders and the glow of hot pipes), `[volume]` (the bang, the exhaust note, the
engine's own noises, boost, turbo, supercharger and starter) and `[units]` `temperature`. `photosensitive` removes
everything that flashes or flickers.

## Compatibility scores

Every other mod here is optional; none is needed to play. Each badge is how many of that mod's compatibility checks pass
at that version, updated by CI. **Click a badge to see what failed** in its latest run.
**[Every check and every known gap](docs/COMPAT-CHECKS.md)**; what is counted is in
[docs/COMPAT.md](docs/COMPAT.md#compatibility-scores).

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

| Mod | Score at each tested version |
|---|---|
| Create | [![Create 6.0.10-257](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-6.0.10-257.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-6.0.10-257.md) [![Create 6.0.10-281](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-6.0.10-281.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-6.0.10-281.md) [![Create 6.0.11-346](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-6.0.11-346.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-6.0.11-346.md) |
| Create Aeronautics, with Sable | [![Aeronautics 1.3.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Faeronautics-1.3.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/aeronautics-1.3.2.md) [![Aeronautics 1.3.3](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Faeronautics-1.3.3.json)](https://github.com/R-unic/create-engines/blob/badges/compat/aeronautics-1.3.3.md) |
| Pollution of the Realms | [![Pollution of the Realms 9.1.14.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fpollution-9.1.14.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/pollution-9.1.14.0.md) |
| Create: The Factory Must Grow | [![TFMG 1.3.3a](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Ftfmg-1.3.3a.json)](https://github.com/R-unic/create-engines/blob/badges/compat/tfmg-1.3.3a.md) |
| Create: Petrochem | [![Petrochem 1.3.3](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fpetrochem-1.3.3.json)](https://github.com/R-unic/create-engines/blob/badges/compat/petrochem-1.3.3.md) |
| Create: Pocket Sized | [![Pocket Sized 0.32.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fpocket-0.32.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/pocket-0.32.0.md) |
| Create: Copycats+ | [![Copycats+ 3.0.11](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcopycats-3.0.11.json)](https://github.com/R-unic/create-engines/blob/badges/compat/copycats-3.0.11.md) |
| Create: Electro Energetics | [![Electro Energetics 1.1.4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Felectroenergetics-1.1.4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/electroenergetics-1.1.4.md) |
| Create: Atmospherics | [![Atmospherics 2.1.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fatmospherics-2.1.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/atmospherics-2.1.0.md) |
| Create: Deep Seas | [![Deep Seas 3.4.8](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fdeepseas-3.4.8.json)](https://github.com/R-unic/create-engines/blob/badges/compat/deepseas-3.4.8.md) |
| Create: Power Grid | [![Power Grid 0.6.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fpowergrid-0.6.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/powergrid-0.6.2.md) |
| Create Crafts & Additions | [![Crafts & Additions 1.6.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreateaddition-1.6.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/createaddition-1.6.0.md) |
| Create: Diesel Generators | [![Diesel Generators 1.3.16](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreatedieselgenerators-1.3.16.json)](https://github.com/R-unic/create-engines/blob/badges/compat/createdieselgenerators-1.3.16.md) |
| Create Ultimate Factory | [![Ultimate Factory 2.2.4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Ffactory-2.2.4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/factory-2.2.4.md) |
| Create: Low-Heated | [![Low-Heated 6.0.10-4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Flowheated-6.0.10-4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/lowheated-6.0.10-4.md) |
| Create: Cold Sweat | [![Create: Cold Sweat 1.1.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-cold-sweat-1.1.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-cold-sweat-1.1.2.md) |
| Create: Bits 'n' Bobs | [![Bits 'n' Bobs 2.3.5](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fbits-n-bobs-2.3.5.json)](https://github.com/R-unic/create-engines/blob/badges/compat/bits-n-bobs-2.3.5.md) |
| Create: Connected | [![Create: Connected 1.3.4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-connected-1.3.4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-connected-1.3.4.md) |
| KubeJS | [![KubeJS 2101.7.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fkubejs-2101.7.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/kubejs-2101.7.2.md) |
| CC: Tweaked | [![CC: Tweaked 1.120.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcc-tweaked-1.120.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/cc-tweaked-1.120.2.md) |
| JEI | [![JEI 19.70.0.469](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fjei-19.70.0.469.json)](https://github.com/R-unic/create-engines/blob/badges/compat/jei-19.70.0.469.md) |
| EMI | [![EMI 1.1.24](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Femi-1.1.24.json)](https://github.com/R-unic/create-engines/blob/badges/compat/emi-1.1.24.md) |
| Jade | [![Jade 15.10.6](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fjade-15.10.6.json)](https://github.com/R-unic/create-engines/blob/badges/compat/jade-15.10.6.md) |
| Curios | [![Curios 9.5.1](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcurios-9.5.1.json)](https://github.com/R-unic/create-engines/blob/badges/compat/curios-9.5.1.md) |
| Sodium | [![Sodium 0.8.13](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fsodium-0.8.13.json)](https://github.com/R-unic/create-engines/blob/badges/compat/sodium-0.8.13.md) |
| Iris, with Sodium | [![Iris 1.8.14-beta.1](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Firis-1.8.14-beta.1.json)](https://github.com/R-unic/create-engines/blob/badges/compat/iris-1.8.14-beta.1.md) |
| Flywheel switched off | [![Flywheel 1.0.6 off](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fflywheel-off-1.0.6.json)](https://github.com/R-unic/create-engines/blob/badges/compat/flywheel-off-1.0.6.md) |
| Sound Physics Remastered | [![Sound Physics Remastered 1.5.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fsound-physics-1.5.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/sound-physics-1.5.2.md) |
| AmbientSounds | [![AmbientSounds 6.3.11](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fambientsounds-6.3.11.json)](https://github.com/R-unic/create-engines/blob/badges/compat/ambientsounds-6.3.11.md) |

Fuels tagged `c:diesel`, `c:gasoline`, `c:ethanol`, `c:kerosene`, `c:methanol`, `c:naphtha` or `c:plantoil`, or listed in
the fuel data map, burn in the engines. GregTech CEu Modern's refined fuels and lubricant are in those tags (not yet tried
with GregTech loaded). Create: The Factory Must Grow's lubrication oil and cooling fluid and Create: Petrochem's lubricant
work as oil and coolant.

## For pack makers and addon authors

- [docs/PACKS.md](docs/PACKS.md): rebalancing, adding fuels, retuning parts and adding refining routes.
- [docs/CONFIG.md](docs/CONFIG.md): every setting, the three presets side by side, and where the 1.x keys went.
- [docs/DATA.md](docs/DATA.md): fuels, part effects, part stats, refining recipes and tags.
- [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md): what KubeJS scripts can change (fuels, parts, recipes, new cylinders, heads and
  flywheels) and what they and CC: Tweaked computers can read.
- [docs/ADDONS.md](docs/ADDONS.md): writing an addon. [docs/API.md](docs/API.md) lists the frozen surface and the API's
  version. Example addons: [parts](examples/racing-addon) and [an opposed-piston engine](examples/opposed-piston-addon).

The jar ships three config presets (`config_presets/casual.toml`, `standard.toml`, `expert.toml`); apply one with
`/ce preset <name>`. `/ce config`, `/ce fuels`, `/ce parts` and `/ce api` (game master) show what the config and data packs
are doing.

The public API (`com.createengines.api`) is only ever added to within a major version; 3.0 carries API 2.0, so an addon
written for 2.x changes its imports ([docs/API.md](docs/API.md)). It offers `EngineApi.viewAt`, the
`EngineStateChangeEvent` and `EngineMilestoneEvent` events, and `EngineSourceProvider` with `TorqueSource`, so another mod
can put its own kind of engine on a crankshaft. Parts can also be retuned as data: `part_effects/<part>.json` and the
`data_maps/block/part_stats.json` data map. Fuels are the `data_maps/fluid/fuel.json` data map. JEI and EMI show the
refining routes, fuels and engine parts.

Featured modpacks: [Create Aeronautics Skyforge Chronicles](https://www.curseforge.com/minecraft/modpacks/create-aeronautics-skyforge-chronicles)
by XsilverthornX.

## Raise Create's RPM limit

Create caps rotation at 256 RPM, and engines hit that ceiling. We recommend setting `maxRotationSpeed` to 512 or higher
under `[kinetics]` in `serverconfig/create-server.toml`. The simulation stays cheap at speed and the torque rating follows
your limit.

For faster shafts without stronger engines, set `power.rpmScale` ([docs/CONFIG.md](docs/CONFIG.md)). At 2, with Create's
limit at 512, an engine that gave its SU at 256 RPM gives the same SU at 512. Other machines on the shaft also turn faster
and take more SU, so a build can overstress where it did not before.

## Building from source

```bash
./gradlew build
```

`./gradlew test` runs the simulation unit tests, `./gradlew runGameTestServer` the in-world GameTests,
`./gradlew runVisualSmokeTest` builds an engine and saves screenshots to `run/screenshots/`, and `./gradlew smoke` runs the
tests, GameTests and client audit (use a private copy of the checkout, see [docs/SMOKE.md](docs/SMOKE.md)).

`python tools/trailer/record.py` records and cuts the trailer (needs ffmpeg and Pillow), and `python tools/release_art.py`
retakes the mod page's pictures. Both open a real game window.

## Contributing and translations

See [CONTRIBUTING.md](CONTRIBUTING.md) for bug reports, suggestions, models and code, and
[docs/TRANSLATING.md](docs/TRANSLATING.md) for translations. The mod ships in English, Russian, Simplified Chinese,
Turkish, Brazilian Portuguese, Spanish, French and Arabic. All but English are machine translated and checked by Claude,
not yet by native speakers.

| Language | Lines translated |
|---|---|
| Russian | [![Russian](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Fru_ru.json)](https://github.com/R-unic/create-engines/blob/badges/translations/ru_ru.md) |
| Simplified Chinese | [![Simplified Chinese](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Fzh_cn.json)](https://github.com/R-unic/create-engines/blob/badges/translations/zh_cn.md) |
| Turkish | [![Turkish](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Ftr_tr.json)](https://github.com/R-unic/create-engines/blob/badges/translations/tr_tr.md) |
| Brazilian Portuguese | [![Brazilian Portuguese](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Fpt_br.json)](https://github.com/R-unic/create-engines/blob/badges/translations/pt_br.md) |
| Spanish (Spain) | [![Spanish (Spain)](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Fes_es.json)](https://github.com/R-unic/create-engines/blob/badges/translations/es_es.md) |
| French | [![French](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Ffr_fr.json)](https://github.com/R-unic/create-engines/blob/badges/translations/fr_fr.md) |
| Arabic | [![Arabic](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Far_sa.json)](https://github.com/R-unic/create-engines/blob/badges/translations/ar_sa.md) |
| Hindi | [![Hindi](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Ftranslations%2Fhi_in.json)](https://github.com/R-unic/create-engines/blob/badges/translations/hi_in.md) |

A share counts the lines of the English that have a translation in the file that ships. It says nothing about how good those lines are: a line a person wrote is the only one a native speaker has read.

## Documentation

- [docs/DESIGN.md](docs/DESIGN.md): design notes and how the simulation works.
- [docs/BALANCE-SWEEP.md](docs/BALANCE-SWEEP.md): every fuel, build and induction setup measured side by side.
- [docs/ROADMAP-3.0.md](docs/ROADMAP-3.0.md): where the project is going.
- [docs/STABILITY.md](docs/STABILITY.md), [docs/SMOKE.md](docs/SMOKE.md) and
  [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md): how releases are checked and old worlds keep loading.
- [docs/releases](docs/releases): each release's signed record.

## License

[MIT](LICENSE). Use it, change it, ship it in modpacks, no permission needed.
