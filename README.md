<p align="center"><img src="docs/images/icon.png" alt="Create: Engine Engineer" width="160"></p>

# Create: Engine Engineer

[![Verify](https://github.com/R-unic/create-engines/actions/workflows/verify.yml/badge.svg?branch=master)](https://github.com/R-unic/create-engines/actions/workflows/verify.yml?query=branch%3Amaster)
[![Latest release](https://img.shields.io/github/v/release/R-unic/create-engines)](https://github.com/R-unic/create-engines/releases/latest)
[![CurseForge downloads](https://img.shields.io/curseforge/dt/1780905?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/create-engine-engineer)
[![License](https://img.shields.io/github/license/R-unic/create-engines)](LICENSE)
[![Discord](https://img.shields.io/badge/Discord-join-5865F2?logo=discord&logoColor=white)](https://discord.gg/QYVpy2dqGE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/runic_)

An addon for [Create](https://github.com/Creators-of-Create/Create) that lets you build working internal combustion
engines out of individual parts and turn them into Create rotational force. Start with a crude single cylinder, finish
with a boosted, precision-built V12.

Other versions and loaders: none is released yet. [docs/PORTS.md](docs/PORTS.md) says what is planned and what to expect from a port.

Minecraft 1.21.1 · NeoForge 21.1.219 or newer · Create 6.0.10 (build 257 or newer, not 6.1)

> [!NOTE]
> **Built with AI.** Nearly all of the code, models, textures, sounds, Ponder scenes and docs were written by an AI
> (Claude) at my direction. I have played, tested and reworked almost all of it over many passes, and it ships with
> unit tests and in-world GameTests. It is still a young mod, but you shouldn't have to expect things to break. If something
> does, please report it on the issue tracker. Block, item and fluid IDs, config keys and ranges, advancement IDs, the
> data-map formats and the public API stay stable within a major version. 2.0 was the one release that renamed things
> (advancement IDs, config files): it carries your advancements, config and casing dye across, and a release that changes how
> an existing engine behaves says so in its changelog. [How AI is used, and what is guaranteed](docs/AI.md).

## Preview

![A coupled two-crankshaft engine](docs/images/engine_coupled_overview.png)

| | |
|---|---|
| ![Engine with management sensors](docs/images/engine_management_overview.png) | ![Engine built from precision parts](docs/images/engine_precision_overview.png) |
| Intake and exhaust management | Precision parts |
| ![Flywheel, dynamometer and turbos](docs/images/engine_new_parts.png) | ![Goggle readout on a firing cylinder](docs/images/engine_goggles_cylinder.png) |
| Flywheel, dynamometer and turbos | Diagnostics with Engineer's Goggles |

## Features

**Build an engine**
- Crankshafts, throws, cylinders, heads, pistons, rods, camshafts and valves, assembled block by block; cylinders fire
  in order and the crank animates with them
- Inline, V, flat, W, X and rotary (Wankel) layouts, with coupled crankshafts for bigger engines
- **Torsional flex**: a crank twists under load, so past eight throws on one unbroken crankshaft an engine's rating
  falls by 2.5 percent a throw, to at most 35 percent. A straight twelve loses about a tenth; a V12 or flat twelve (six throws) loses nothing,
  and cranks geared together one to one count as separate lines. It takes from the rating only, never harms anything
- **Crank types**, each best at something:
  - **Lightweight Crank Throw**: half the inertia and less friction. Revs soonest and makes the most of a short engine that
    already runs smooth (up to five throws, on a flywheel or with many cylinders); counts as one and a half throws towards flex
  - **Crank Throw**: the all-rounder and the cheapest, ahead on a line of six to eight throws
  - **Heavy-Duty Crank Throw**: twice the inertia and counts as half towards flex. Best for very long lines; more friction,
    slow to rev
  - **Balanced Crank Throw** (a Crank Throw with a zinc ingot deployed on it): counterweights cancel 30 percent of its
    cylinders' ripple without a flywheel's mass. Best for one or two cylinders with no flywheel, even on a slow network; a
    little more friction and a little more inertia
- **Split Pin** (an iron nugget above an iron ingot makes two): right-click a Crank Throw and it has two pins, set apart by its
  Split Pin Angle (5 degree steps, a second value box that shows once a pin is fitted), half either side of the throw angle. The
  two rods of a V on the throw ride one each, side by side along the shaft. A V-twin, V4 or V6 whose banks are not at the angle
  its cylinder count wants can then fire evenly; the Timing Tool sets the angle too, and goggles show the pin on the throw and
  which pin a cylinder's rod rides
- **Rotor choices**: high and low compression, lightweight and precision rotors
- Cam lobes that sit beside the cylinder block, so a V can run one camshaft in its valley and keep every head face
  free for pipes
- **Breathing with diminishing returns**: one intake or exhaust opening is enough for four heads (about 99 percent; one
  for eight about 90), so a V8 needs only two of each. Openings that touch count half, so a tidy layout beats a forest of
  mouths. The loss is mostly at the top of the rev range
- A **Bank Builder** that lays out a whole inline, V, flat, W or X bank in one click (it fits the spark plugs you carry, and
  lays a cam line beside the bank if you carry a camshaft and cam lobes), and a **Timing Tool** that sets the
  firing order for you

**Feed and tune it**
- Air, fuel and exhaust plumbing with pipes, throttle bodies (a pedal that can also open past the plain intake, to help a big engine turn faster) and fuel metering; diesel, plant oil, gasoline, kerosene, ethanol and methanol,
  with spark ignition for the ones that need it. Kerosene is the all-rounder between diesel and gasoline that holds out
  against boost better than gasoline; methanol carries the least in the bucket and cools the charge most, so it is the
  fuel to push a boosted build with, at a heavy fuel bill
- Stopping an engine: a redstone signal on any block of a camshaft line closes that line's fuel rack, and full strength cuts
  the fuel, so a lever stops the engine without emptying anything (an engine with a camshaft per bank needs a signal on each).
  Goggles then say "Fuel cut: redstone on the camshaft"
- Braking: a **Compression Brake** on a camshaft line opens the exhaust valves at the top of compression once the fuel is
  cut, and an **Exhaust Brake** in a rotary's exhaust cuts its fuel and shuts a valve on it. Both are graded by redstone,
  stop an engine sooner, and load a network that something else is turning, never past what it has to spare. Each is heard:
  a compression brake rattles with a hard bark at every release, an exhaust brake claps shut and rushes
- A craftable fuel chain: seeds (or saplings, sunflowers, cocoa beans, dried kelp) to plant oil to diesel, diesel to kerosene with glowstone, sugar crops to ethanol, logs and
  water to methanol over a superheated base, and biodiesel (from ethanol or methanol) with glycerin on the
  side, all in Create basins. The loop closes: glycerin goes into engine oil and coolant, and used oil is burned as fuel or recycled into oil or charcoal
- A **Refining Column**, a multiblock that makes the same fuels better than a basin: a square of Reboilers (1 to 3
  wide) on a Blaze Burner or heat exchanger (or, slower, a Create: Low-Heated Basic Burner), layers of Column Sections (which may lean a block to the side, and glow with
  the fluid inside), and Condensers on top. Plant oil to diesel, diesel to gasoline or kerosene, sugar mash to ethanol and
  water to methanol (or wood liquor to methanol through a Catalyst Section), using a little catalyst (coal, blaze powder or glowstone dust, nether wart, a log) a funnel can feed in. Routes are the data recipe type
  `create_engines:refining`, so a pack can add its own, and JEI and EMI list them. A **Flare Stack** on a working
  Condenser burns a flame (and burns off used oil piped into it), a **Soot Trap** on a rich engine's exhaust catches soot for dye, gunpowder and coal, and a
  **Jerry Can** carries four buckets of a fluid. Basin ethanol is weaker than it was, since the column is the way to make it
- An **Exhaust Heat Exchanger** that turns engine exhaust into basin heat, so an engine can cook its own fuel, and
  into boiler heat, so the exhaust can make steam for Create steam engines on top of the engine's own power
- Oil film and lubrication, starters, batteries and alternators. **Batteries join into banks** like tanks (capacity adds up,
  a comparator or a Create Threshold Switch reads the charge, lamps on the lid show it), a cold battery gives less and a cold engine costs more charge per
  spark, and a starter cranking a spark engine draws charge (both can be switched off). A starter on a hand crank needs no redstone, and none cranks from its own engine's output
- Forge Energy out of an alternator, in and out of batteries, and other mods' fuels (anything tagged `c:diesel`, `c:gasoline`, `c:ethanol`, `c:kerosene`, `c:methanol`, `c:naphtha` or `c:plantoil`, or given an entry in the fuel data map) in the engines. GregTech CEu
  Modern's refined fuels are in those tags, and its lubricant in the lubricant tag (not yet tried with GregTech loaded)
- An **oil sump that is the engine's service port**: one block against the engine takes its oil, its coolant and its
  pilot fuel from any face, so the cylinder heads keep their faces for air and fuel. Create: The Factory Must Grow's
  lubrication oil and cooling fluid, and Create: Petrochem's lubricant, work as oil and coolant
- **Oil that goes off**: a spent charge drags a little more (never stops or damages anything). Set the sump's Oil
  Exchange dial and a running engine changes its own oil, pushing out **Used Oil** that you burn, refine, coke into
  charcoal or let go. An Oil Filter slows the ageing and cleans fuel out of the oil
- **Engine temperature**: a cold engine drags until it warms through, and a cooled one breathes better (about 6 to 9
  percent more power). Coolant, or just water, goes into the same sump and is spent carrying heat away. Goggles read
  the block in degrees. Heat follows the fuel burned, and from 140 degrees an overheating engine loses power, up to
  about a quarter at 165, until it cools (a server can turn that off). With the wear mode off, heat breaks nothing
- A **Radiator** (copper sheets and fluid pipes round a Propeller): a closed coolant loop against the crankshaft, a
  cylinder or a head that uses nothing up unless the engine is critically hot. An Encased Fan blowing at it, or speed on
  a moving Aeronautics structure, makes it shed more, and on top of it a basin can run heated recipes or a boiler take its heat
- **Warm-up and cooling**: a cold block burns fuel a little worse (ethanol and pressed oil most, gasoline least) and
  warms quickest at idle. A Blaze Burner against the heat exchanger preheats it. A stopped engine ticks, shimmers and
  its turbine wheel glows red as it cools, and goggles call it Cooling down
- **Plain-language diagnosis**: goggles name an engine Healthy, Running rough or Failing with the one cause to fix
  first, say why a cylinder misfired, and the Dynamometer shows how a new run compares with the last. Two Ponder
  pages cover why an engine will not start and why it runs badly
- **Dual-fuel pilot injection**: pipe diesel into the sump's pilot tank and a compression engine with no spark plug
  lights gasoline or ethanol with a small pilot shot
- **Noise-cancelling headphones** (head slot, or Curios' head slot): everything the wearer hears from the world is muffled and
  turned down, never silenced; music, menu sounds and voice chat are left alone. A **Transmission** shift profile dial
  (Economy, Normal, Sport) tunes its Auto mode, the **Black Box** replays back through a recorded run, and Display Links read
  an engine's boost, rated torque, fault and gear and a battery's charge
- **Differentials** for vehicles and two-engine builds: open and limited-slip, torque-sensing, a planetary Center Differential
  with a torque split and a Summing Differential for two engines on one load; Display Links read the slip and each side's speed
- A forgiving early game: spark plug soot clears itself, goggles suggest fuel settings, and the Timing Tool can tune
  every injector in one click
- **Blueprints**: a Blueprint records a built engine's layout and every dial, copies the whole tune onto another engine of the
  same build, and shows as a drafting sheet (the plan, the parts, the Maker's Plate figures). A Bank Builder with one in the
  other hand lays the engine out from the parts you carry, it exports as a Create schematic, it copies out as text and pastes
  in again (the server checks every block and dial), and a Framed Blueprint hangs it on a wall
- Governors and MAF sensors for the late game, and a Variable Governor that takes redstone as a hand throttle
- **Wear and tear, opt-in** (`wear.wearMode`, off by default): pistons, connecting rods, head gaskets, spark plugs,
  turbochargers, apex seals and batteries wear with speed, heat, load, boost and lack of oil. Knock, a worn rod and a blown
  gasket are each heard in the engine's note, at their own cylinder's place in its rhythm. A badly worn rod can be
  thrown, a gasket blown or a turbo failed, a diesel run away on a leaking turbo seal, a dry piston seized, and a spark engine that knocks wears faster. A very hot
  block can blow a sound gasket, seize an oiled piston and warp a head. Four head gaskets (stock, cardboard, rubber,
  copper), Apex Seals and a Service Kit to put light wear right (and a Creative Service Kit that mends anything). Off, nothing wears. `wear.wearRate` sets how
  fast parts wear, and speed is measured against the engine's own RPM limit. The numbers are in
  [docs/WEAR.md](docs/WEAR.md)
- **Light and Heavy Connecting Rods**: a light rod drags a little less and gives the crank less to swing, so the engine
  revs up sooner but runs rougher. A heavy one drags a little more and adds mass, so it runs smoother (a lumpy engine
  keeps more of its stress) but changes speed slower. Both work with the wear mode off; with it on, a light rod also
  wears fast under load and a heavy one slowly
- **Engine readouts**: a Display Link set against a crankshaft shows an engine's state, speed, load, temperature and
  oil on a display board or nixie tubes, and a comparator reads any of an oil sump's tanks, so a pump or an alarm can
  keep the oil topped up
- Fuel buckets say what they are on hover: their energy, whether they light by compression or need a spark plug, and
  how they take a cold start (other mods' fuels too)

**Make it powerful**
- Turbochargers (stacked, twin, variable-geometry, with anti-lag), superchargers (plain and variable-drive) and intercoolers, with the sound to
  match: a turbo whistle that climbs with the wheel, a blow-off flutter when redstone dumps the boost or the throttle lifts, anti-lag
  crackle, and a supercharger whine that climbs with its shaft and surges with boost
- Precision cylinders, heads, pistons and injectors, whose effects are data files a pack can retune
- **Hi-flow Intake and Exhaust Manifolds**: wider pipes that drop in where the standard ones were. A run that is wide all
  through breathes more the faster it turns (about a quarter more torque on a V8 at full speed with both sides wide) and
  gives back a few percent when slow. A wide body behind a standard mouth, or a wide mouth on a standard body, sits between.
  Goggles on a Hi-flow pipe say which side holds the engine back, and the coated exhaust takes more heat before it glows
- **Thin air**: above y 128 the air thins (to about 0.85 of sea level at the build limit, and less beyond it), so a
  naturally aspirated engine loses power as it climbs and a turbocharger or supercharger earns its place. It matters most
  for engines on Create Aeronautics aircraft, where the air is Sable's own air pressure at the engine's height. Without Sable,
  engines at or below y 128 are unaffected. The thinnest air an engine is given is a quarter of sea level. `altitude.altitudeThinning`
  turns it off, and `sableAirPressure`, `altitudeStart`, `altitudeScale` and `altitudeFloor` tune it
- **Warm and cold air** (a server setting, `altitude.biomeIntakeAir`, off by default): the biome at the intakes sets how
  warm the air is. An engine with a MAF Sensor gains in the snow and loses in a desert or the Nether, where an intercooler
  earns its place; one on a fixed fuel shot runs leaner in the cold and richer in the heat
- Flywheels that matter: a rough engine is rated for less, and rotating mass smooths it out
- A 13-gear transmission with an Auto mode that shifts to suit the engine, and a **Dynamometer** that draws an engine's torque and power curves
- A **Black Box** flight recorder that keeps ten minutes of an engine's speed, load and temperature and says why it stalled
  (and, in the wear mode, how fast the build is wearing on average)
- An exhaust note made up from the engine's speed, firing order and build, rising in pitch as it revs and growling with many cylinders at speed, so a V-twin lopes, a six
  hums and a dead cylinder limps; each exhaust run rings its own pipe (a crossplane V8 burbles where a flat-plane does not), a diesel knocks,
  casing dulls it, distance muffles it, a passing engine rises and then drops in pitch (Doppler), and a build full of engines blends
  into one sound instead of a wall of bangs. Standing beside a big, slow engine under load, the view shakes very slightly.
- Where firings are heard apart, as on a single, each one hits with a growl and a steady low thud.
- An open exhaust barks: louder and raspier than a muffled one, a straight pipe most of all, and it stays loud when held
  steady.
- A **Muffler** that quiets the note, the bangs and the pops (and dulls the note) without costing the engine any power, and **Engine Casing**
  that joins into one plate and clads cylinders, pipes, cams, and Create's own shafts and cogwheels to hide the sprawl, in
  plain, riveted, louvred and window styles and any of Create's dye colours. A **Rain Cap** flaps on an exhaust outlet, and
  a **Maker's Plate** carries an engine's name, its builder, the figures from its last Dynamometer run and a class from D to X,
  in any dye on its face and rim, with glowing text if you like, joins its neighbours into a bigger plate, and fades
  when the engine is changed. All of it is
  cosmetic and never changes an engine's rating
- Exhaust that tells the truth: a thin haze when the mixture is right, black when it is rich, white vapour until the
  block warms, a blue cast when fuel has thinned the oil, and a crack of flame when unburned fuel meets a hot pipe.
  Engines cough as they catch and knock as they die (a cold start, a stall under load and running dry each sound
  their own way, and size shows), tick as they cool, squeal and spark when they run dry, draw the
  air in at their intakes and steam in the rain. Pistons slap about in their bores by how rough the engine is, a V's
  valley cam shows its pushrods, and every cause the goggles name (rich, lean, a fouled plug, a dry sump, a flood, a
  blocked exhaust, a gasoline pre-ignition spit, an overload) has a sight or a sound of its own
- Nothing burns underwater: water against a cylinder, a head or a rotor housing stops the engine wherever its pipes
  lead, and so does an intake or exhaust that opens in it. A flood stops an engine; it does not wash it away

**Learn it**
- Engineer's Goggles diagnostics on every part, Ponder scenes for every part, and advancements that reward actually
  using what you build, grouped into tracks (builder, power, tuning, driveline, fuel, service) that each end in a
  capstone, and a Chief Engineer advancement for finishing them all

| | |
|---|---|
| ![Bank Builder Ponder scene](docs/images/engine_ponder_bank_builder_800.png) | ![Firing order Ponder scene](docs/images/engine_ponder_firing_order_960.png) |
| ![Rotary engine Ponder scene](docs/images/engine_ponder_rotor_560.png) | ![Vanes and anti-lag Ponder scene](docs/images/engine_ponder_turbo_tuning_650.png) |

## Configuration

The server config (`config/create_engines-v2-server.toml`; a world's `serverconfig/` folder can hold its own copy) is grouped
by what a setting is about, and the comment at the top of the file says what is where: `[power]`, `[crankshaft]`, `[fuel]`,
`[induction]`, `[heat]`, `[oil]`, `[electrical]`, `[exhaust]`, `[altitude]`, `[wear]` and `[limits]`. A switch sits in the same
section as the numbers that tune it, and every setting with its default and range is in [docs/CONFIG.md](docs/CONFIG.md), so a
modpack can rebalance without code. Turning a feature off never removes blocks; they stop doing that job. A file from an
earlier version keeps all its values: they move to the new sections the first time it loads, and a 1.x file is read once and
carried over. The log says what happened. The client config (`create_engines-v2-client.toml`: `[effects]` `particles`,
`density` and `photosensitive`, `[volume]` `bang`, `engineNote`, `mechanical` and `boost`, `[units]` `temperature`) thins out engine sound and particles
on a big engine. `photosensitive` takes out everything that flashes or flickers (firing flashes, flame and sparks, the glowing
gas inside the cylinders).
Fuel properties are a datapack data map (`data_maps/fluid/fuel.json`), so other mods' fluids can be made into fuels.

For pack makers, three config presets ship in the jar (`config_presets/casual.toml`, `standard.toml`, `expert.toml`): apply
one with `/ce preset <name>`, or copy its lines into the same sections of the config. **Frozen at 2.0 and only added to since (the API's own version is in docs/API.md):**
parts as data (`part_effects/<part>.json` for the four precision parts, the two compression factors and the lightweight and precision rotors, and a part stats data map,
`data_maps/block/part_stats.json`, with optional scales on a cylinder's stats, keyed by `create_engines:cylinder`,
`create_engines:precision_cylinder` or `create_engines:rotor_housing`), and a public API (`com.createengines.api`:
`EngineApi.viewAt`, two events, `EngineStateChangeEvent` and `EngineMilestoneEvent`, on `NeoForge.EVENT_BUS`, and an
extension point, `EngineSourceProvider` with `TorqueSource`, so another mod can put its own kind of engine on a crankshaft,
with boost, goggle lines and blueprint support). JEI and EMI show the refining routes, every fuel and every engine part.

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
| Create: Electro Energetics | [![Electro Energetics 1.1.4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Felectroenergetics-1.1.4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/electroenergetics-1.1.4.md) |
| Create: Atmospherics | [![Atmospherics 2.1.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fatmospherics-2.1.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/atmospherics-2.1.0.md) |
| Create: Deep Seas | [![Deep Seas 3.4.8](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fdeepseas-3.4.8.json)](https://github.com/R-unic/create-engines/blob/badges/compat/deepseas-3.4.8.md) |
| Create: Power Grid | [![Power Grid 0.6.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fpowergrid-0.6.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/powergrid-0.6.2.md) |
| Create Crafts & Additions | [![Crafts & Additions 1.6.0](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreateaddition-1.6.0.json)](https://github.com/R-unic/create-engines/blob/badges/compat/createaddition-1.6.0.md) |
| Create: Diesel Generators | [![Diesel Generators 1.3.16](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreatedieselgenerators-1.3.16.json)](https://github.com/R-unic/create-engines/blob/badges/compat/createdieselgenerators-1.3.16.md) |
| Create Ultimate Factory | [![Ultimate Factory 2.2.4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Ffactory-2.2.4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/factory-2.2.4.md) |
| Create: Low-Heated | [![Low-Heated 6.0.10-4](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Flowheated-6.0.10-4.json)](https://github.com/R-unic/create-engines/blob/badges/compat/lowheated-6.0.10-4.md) |
| Create: Cold Sweat | [![Create: Cold Sweat 1.1.2](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2Fcreate-cold-sweat-1.1.2.json)](https://github.com/R-unic/create-engines/blob/badges/compat/create-cold-sweat-1.1.2.md) |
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

## For pack makers and addon authors

- **[docs/INTEGRATIONS.md](docs/INTEGRATIONS.md)**: what KubeJS scripts and CC: Tweaked computers can read from an engine.
- **[docs/PACKS.md](docs/PACKS.md)**: the pack maker's guide: rebalance engines, add another mod's fuel, retune parts, add
  refining routes, where the files go, and what to do when something does not work.
- **[docs/CONFIG.md](docs/CONFIG.md)**: every setting with its default and range, the three presets side by side, and where
  the 1.x keys went. **[docs/DATA.md](docs/DATA.md)**: every data file (fuels, part effects, part stats, refining recipes, tags).
- **[docs/ADDONS.md](docs/ADDONS.md)**: the addon author's guide: depend on the mod, write an `EngineSourceProvider` and a
  `TorqueSource` (a working example is built and tested with the mod), listen to engines, and what is frozen.
  **[docs/API.md](docs/API.md)** lists the frozen surface and the API's own version. Two whole example addons are in
  [examples/](examples): [a parts addon](examples/racing-addon) and [an opposed-piston engine](examples/opposed-piston-addon).
- In game, **`/ce`** (game master) shows what the config and the data packs are really doing: `/ce config`, `/ce fuels`,
  `/ce parts`, `/ce api`, and `/ce preset <casual|standard|expert>` (admin) to apply a preset.

Featured modpacks: [Create Aeronautics Skyforge Chronicles](https://www.curseforge.com/minecraft/modpacks/create-aeronautics-skyforge-chronicles)
by XsilverthornX.

## Recommended: raise Create's RPM limit

Create caps rotation at 256 RPM by default, and engines hit that ceiling. We recommend raising it: in
`serverconfig/create-server.toml` (or the world's `serverconfig` folder) under `[kinetics]`, set `maxRotationSpeed` to
512 (higher works too). The engine simulation is built to stay cheap at speed, and its torque rating follows the
limit you set. Everything else on the kinetic network still obeys Create's own rules.

For faster shafts without stronger engines, set `power.rpmScale` ([docs/CONFIG.md](docs/CONFIG.md)): at 2, with Create's
limit at 512, an engine that gave its SU at 256 RPM gives the same SU at 512. Other machines on its shaft turn faster too
and take more SU, so a build can overstress where it did not at 1.

## Building

```bash
./gradlew build
```

Other useful tasks: `./gradlew test` (simulation unit tests), `./gradlew runGameTestServer` (in-world GameTests),
`./gradlew smoke` (unit tests, GameTests and the client audit, each verified; run it in a private copy of the checkout,
see docs/SMOKE.md) and `./gradlew runVisualSmokeTest` (builds an engine and saves screenshots to `run/screenshots/`).

The trailer is made by a harness, so it can be cut again when the mod changes: `python tools/trailer/record.py` plays the
game with shaders, records it and writes the full trailer, a teaser, the thumbnail and the video description (and a vertical cut when there is one) to
`run/trailer/` (it needs ffmpeg and Pillow; the full cut is kept to 90 seconds). `python tools/release_art.py` retakes the mod
page's pictures (engines and every Ponder page) and the listing art, each kept under 2 MB. Both are in [docs/SMOKE.md](docs/SMOKE.md) and open a real game window, so do not run
them while doing something else on the machine.

To report a bug, suggest a change or send a model, a translation or some code, see [CONTRIBUTING.md](CONTRIBUTING.md); fixing
a translated line or adding a language is explained in [docs/TRANSLATING.md](docs/TRANSLATING.md). The mod ships in English, Russian, Simplified Chinese, Turkish, Brazilian Portuguese, Spanish, French and Arabic; all but English are machine translated and checked by Claude, not yet by native speakers, and where each stands is on that page.

**Translation progress** (click a badge for its numbers):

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
Design notes and how the simulation works are in [docs/DESIGN.md](docs/DESIGN.md). Every fuel, build and induction setup measured side by side, regenerated by a test, is in [docs/BALANCE-SWEEP.md](docs/BALANCE-SWEEP.md). Where the project is going is in
[docs/ROADMAP-3.0.md](docs/ROADMAP-3.0.md). How a release is checked is in [docs/STABILITY.md](docs/STABILITY.md), with the test
layers in [docs/SMOKE.md](docs/SMOKE.md) and the rules that keep old worlds loading in
[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md). Each release's signed record is in [docs/releases](docs/releases).

## License

[MIT](LICENSE). Use it, change it, ship it in modpacks, no permission needed.
