# Release listing (CurseForge / Modrinth)

Copy-paste material for the project pages. Not shipped in the jar.

## Basics

| Field | Value |
|---|---|
| Name | Create: Engine Engineer |
| Slug | create-engine-engineer (check it is free on both sites) |
| Icon | `docs/images/icon.png` (512x512). The jar carries a 256x256 copy as `logo.png` |
| Summary (CurseForge, 250 max) | Build working combustion engines for Create out of individual parts: inline, V, flat and Wankel layouts, turbos and superchargers, and an exhaust note generated from the engine's firing order. |
| Short description (Modrinth, 256 max) | Same as the summary. |
| Categories | Technology, plus the Create addon tag where the site offers one |
| Game version | 1.21.1 |
| Loader | NeoForge |
| Dependencies | Create 6.0.10 (required). Pollution of the Realms (optional; list it as an optional dependency where the site has one). JEI, EMI, KubeJS, CC: Tweaked, Create Aeronautics, Create Ultimate Factory, Create: The Factory Must Grow and Create: Low-Heated are integrations, not dependencies |
| Environment | Client and server (required on both) |
| License | MIT |
| Source | https://github.com/R-unic/create-engines |
| Issues | https://github.com/R-unic/create-engines/issues |
| Release type | Release (stable since 1.0; use Beta or Alpha only for tagged pre-releases, see Publishing) |
| AI disclosure | Yes. The "About this mod" section of the description below, plus the site's own AI-content field where it has one |

Image links in the description use `raw.githubusercontent.com`, so they only work once the repository (with
`docs/images`) is pushed to GitHub. CurseForge's editor wants rich text: paste the description into its source (HTML)
view after converting it, or retype the headings and lists. Modrinth takes the Markdown as it is.

## Description

```markdown
# Create: Engine Engineer

[![Verify](https://github.com/R-unic/create-engines/actions/workflows/verify.yml/badge.svg?branch=master)](https://github.com/R-unic/create-engines/actions/workflows/verify.yml?query=branch%3Amaster)
[![Latest release](https://img.shields.io/github/v/release/R-unic/create-engines)](https://github.com/R-unic/create-engines/releases/latest)
[![CurseForge downloads](https://img.shields.io/curseforge/dt/1780905?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/create-engine-engineer)
[![License](https://img.shields.io/github/license/R-unic/create-engines)](https://github.com/R-unic/create-engines/blob/master/LICENSE)
[![Discord](https://img.shields.io/badge/Discord-join-5865F2?logo=discord&logoColor=white)](https://discord.gg/QYVpy2dqGE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/runic_)

![A V8 from the exhaust side, running](https://raw.githubusercontent.com/R-unic/create-engines/master/docs/images/engine_showcase_v8_exhaust.png)

An addon for Create that adds working internal combustion engines. You place the crankshaft, cylinders, heads, pistons,
cams and valves yourself, pipe in air and fuel, and the engine fires in order and drives your machines.

Turn your sound on. The exhaust note is generated as it plays from the engine's speed, firing order and build, so a V-twin,
a flat six and a crossplane V8 each sound like themselves, and a dead cylinder is audible.

## What you can build

You start with a single diesel cylinder and a flywheel. The early game is forgiving: nothing wears out or breaks unless you
turn on the wear mode. From there you can build inline sixes, V8s, flat, W and X engines, Wankel rotaries, and
coupled-crank V12s, then add turbos, superchargers, intercoolers, precision parts and a 13-gear transmission.

Engines burn diesel, plant oil, gasoline, kerosene, ethanol, methanol and biodiesel, and other mods' fuels. You make them
in Create basins, or more efficiently in a multiblock refining column. Engines also need air and exhaust plumbing, oil, and
ideally coolant. Exhaust heat can be put to work on basins and Create boilers.

## Tools

- **Bank Builder** lays out a whole bank of cylinders in one click.
- **Benchtop Designer** packs a whole engine into a small block, at a half, a quarter or an eighth of its size, running and drawn
  in miniature, and prints it as a plan for a Deployer line.
- **Timing Tool** sets the firing order and can tune every injector at once. A CC: Tweaked computer (`firingorder`) or a
  Display Link shows the order it runs in.
- **Blueprints** save an engine's layout and tune, to copy, rebuild, share as text or export as a Create schematic.
- **Engineer's Goggles** say whether an engine is healthy and what to fix first.
- **Dynamometer** draws torque and power curves.
- **Black Box** keeps the last ten minutes of an engine's run and says why it stalled.

Display Links and comparators can read engines, batteries and oil sumps, and redstone controls the throttle, fuel cut and
brakes. Every part has a Ponder scene, and there are advancements for using what you build.

## Looks

Engine Casing covers up pipes, cylinders, shafts and cogwheels, in several styles and any dye colour. There are also
mufflers, rain caps, noise-cancelling headphones and a Maker's Plate for your engine's name and figures.

## Raise Create's RPM limit

Create caps rotation at 256 RPM, and engines hit that ceiling. Set `maxRotationSpeed` to 512 or higher under `[kinetics]`
in `serverconfig/create-server.toml`. Engine torque follows the limit. For faster shafts without stronger engines, use the
`rpmScale` server setting; other machines on the shaft will turn faster too and take more SU.

## For modpack makers

The server config is grouped by topic, and every feature that changes balance can be tuned without code. Three presets ship
in the jar (casual, standard, expert), applied with `/ce preset <name>`. Fuels, parts and refining recipes are data packs.
On 1.21.1, KubeJS scripts can write them and make cylinders, heads and flywheels of a pack's own.
See [PACKS.md](https://github.com/R-unic/create-engines/blob/master/docs/PACKS.md), [CONFIG.md](https://github.com/R-unic/create-engines/blob/master/docs/CONFIG.md) and [DATA.md](https://github.com/R-unic/create-engines/blob/master/docs/DATA.md).

Featured modpacks: [Create Aeronautics Skyforge Chronicles](https://www.curseforge.com/minecraft/modpacks/create-aeronautics-skyforge-chronicles)
by XsilverthornX.

## For addon authors

There is a public API, frozen since 2.0, for reading engines, listening to their state and putting your own kind of engine
on a crankshaft, with working example addons. See [ADDONS.md](https://github.com/R-unic/create-engines/blob/master/docs/ADDONS.md) and [API.md](https://github.com/R-unic/create-engines/blob/master/docs/API.md).

## Compatibility scores

Every other mod here is optional; none is needed to play. Each badge is how many of that mod's compatibility checks pass
at that version, updated by CI. **Click a badge to see what failed** in its latest run.
**[Every check and every known gap](https://github.com/R-unic/create-engines/blob/master/docs/COMPAT-CHECKS.md)**.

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

## Translations

The mod ships in English, Russian, Simplified Chinese, Turkish, Brazilian Portuguese, Spanish, French and Arabic. Fixes and
new languages are welcome: see [TRANSLATING.md](https://github.com/R-unic/create-engines/blob/master/docs/TRANSLATING.md). Click a badge for its numbers.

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

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.219 or newer.
- Create 6.0.10, build 257 or newer. Tested on 6.0.10-257 to 6.0.10-281 and on 6.0.11-346. 6.0.11 is not recommended
  because Create Aeronautics crashes on it. On builds 217 to 256 the mod loads and runs, but in our tests a Transmission
  moved from Neutral to Auto did not drive the machines behind it, so update Create if you use the Transmission.
- Needed on both client and server.

## About this mod

Nearly all of the code, models, textures, sounds, Ponder scenes and docs were written by an AI (Claude) at my
direction. I have played, tested and reworked almost all of it over many passes, and it ships with unit tests and
in-world GameTests. If something breaks, please report it on the
[issue tracker](https://github.com/R-unic/create-engines/issues). Block, item and fluid IDs, config keys and ranges,
advancement IDs, the data-map formats and the public API stay stable within a major version. 2.0 was the one release that
renamed things (advancement IDs, config files); it carries your advancements, config and casing dye across. 3.0 renames
nothing a world holds: it changes a few things about how engines behave and moves the addon API's types. A release that
changes how an existing engine behaves says so in its changelog. More on
[how AI is used and what is guaranteed](https://github.com/R-unic/create-engines/blob/master/docs/AI.md).

## Links

- [Discord](https://discord.gg/QYVpy2dqGE): help, showcases and suggestions
- [Ko-fi](https://ko-fi.com/runic_): support development
- [Source and issue tracker](https://github.com/R-unic/create-engines)
- [Design notes](https://github.com/R-unic/create-engines/blob/master/docs/DESIGN.md): how the simulation works
```

## Changelog for 3.0.0

- New, **two-strokes: the Ported Cylinder**, which fires every turn where a four-stroke fires every other one. A Mechanical
  Saw cuts intake ports into a Cylinder, or into a Precision Cylinder for the precise one. It sits on the same crank throw
  under the same head and takes the same pistons, rings, rod and injectors. With no camshaft its crankcase pumps it: a few
  parts, one pipe of plant oil, no spark plug or battery, or gasoline with a spark plug for a small engine that revs hard.
  It burns oil as it runs. With a camshaft geared **1:1** to the crank and a Supercharger in its intake it is a blown diesel:
  a lot of torque from a short engine, which does not run at all without the blower. Its goggles say which of the two it is.
  The Timing Tool spaces their firings inside one turn (an inline four fires every 90 degrees), the goggles and the Display
  Link give the firing order over that turn, and the Bank Builder fills a two-stroke crank with Ported Cylinders, keeping the
  ports in a precision build. A blown one takes the Compression Brake; a crankcase one has no valve for a brake to work.
- New, **more for KubeJS** (1.21.1; the 1.20.1 build does not have these): a startup script can make cylinders, cylinder
  heads and flywheels of a pack's own (`create_engines:cylinder`, `cylinder_head` and `flywheel` block types) with their own
  textures, part effects and masses. A server script's `CreateEnginesEvents.data` adds fuels, retunes cylinders and precision
  parts and sets pack sizes and valve timing without a JSON file, and says which entry is wrong. Refining recipes gain a typed
  form, `event.recipes.create_engines.refining(product, feed).heat().speed().catalyst()`; the one-object form works as before.
- New, **small engines: the Benchtop Designer and the Packed Engine**. The designer packs a whole engine into
  a **Packed Engine**, a block that takes the engine's shape at a half, a quarter or an eighth of its size, shows it running
  in miniature, its tanks filling and emptying, takes fuel from a pipe and turns a shaft. It makes 60, 35 or 20 percent of the full engine's output, burns
  10, 20 or 35 percent more fuel for each SU and sheds only 24, 15 or 9 percent of the heat the full engine would, from its
  block and its radiators, so a pack of precision parts worked hard overheats and gives up some of that output. Sneak and
  wrench a pack to set the engine down again at full size, with its fuel and wear as they were. It reaches away from you, so
  walk round the pack to turn where it goes: with a wrench in hand the space is outlined, anything in the way in red. Right-click
  a pack with an empty hand to be told how to start, feed, control and unpack it; its goggles and item tooltips say what it
  unpacks to. With no room at all, load the pack onto the designer and clear it to get the parts back.
  Oil and coolant pipe into any face of a pack, whatever side its fuel pipe is on, and a pump on any face draws off the used
  oil of an Oil Sump in the design and nothing else. A bucket or Jerry Can pours in by hand, and an empty Jerry Can takes the
  used oil out.
  With Create: Pipes'n Physics installed, a pack fills from any tank above its inlet and from a pump, however full its oil
  and coolant are, and its fuel, oil and coolant no longer run out into lower or emptier tanks. Used oil then leaves through
  the underside, to a turning pump sucking it out of any face, or by hand.
  Redstone at a face of a pack reaches whatever stands on that side of the design, so a Throttle or a fuel cut built into it
  still works, and a running pack smokes, pops and breathes from its miniature openings. It sounds like the engine it was made
  from, higher and quieter the smaller it is: a turbo whistles and blows off, a supercharger whines, nitrous hisses. A pack does
  not start itself: put a Starter or Heavy Starter against any side of its casing, pinion towards it, and power it as on a full
  engine: a drive and a redstone signal, a Hand Crank, or, for a spark engine with charged batteries in its design, a signal
  alone. A lever or redstone block beside the starter powers the starter only, not the face of the pack it also touches. It
  then runs on, through saves too. One that stalls, runs dry or goes under water stands until it is cranked again,
  and so does one just put down. In the wear mode a part that fails in a pack is heard and seen at the pack. A datapack can
  retune what each size costs, and there is an advancement for working an eighth-size pack.
  The Benchtop Designer faces you when placed, and the model engine on it shrinks with the size it is set to.
  Use the designer with an empty hand for its editor: a 3D grid, 16 by 16 blocks and 10 high, where you place, turn and take
  out blocks with the parts in your hand, and where it says why a build will not pack, marking the blocks at fault, or,
  once a head has fuel, its torque, its power, the fuel it burns making it, whether its cylinders fire evenly, and how
  much of its power it keeps once worked flat out until its block stops warming. A **Dyno** tab draws its torque and
  power curves, keeps one pinned to compare the next against, and lists all three sizes side by side. A **Run** tab turns
  the model on a throttle and a load of your own, with its sound, speed and temperature; nothing is used up. **Draft**, on
  an empty designer, builds with parts you do not have, picked from a searchable list: every figure, test and printed plan
  works, but a draft cannot be packed and nothing comes out of it until **Buy** takes all its parts, without the fuel.
  Packs and addons add parts to the list with the `create_engines:draft_parts` item tag.
  The held block is shown in place before it is put down, and R turns it. Dragging with a block draws a straight row or
  column of it, every block turned as the first is, shown before you let go and taken back as one step; dragging with a
  part fits one to each block it crosses.
  A middle click takes more of the block pointed at, Ctrl and the wheel sets a block's dial (a throw's angle, a cam's lobe), and the wrench and the Timing
  Tool work on the build. A Mechanical Belt goes on with a click on each of its two shafts, and a chain of Create: Bits 'n' Bobs
  with a click on each cogwheel and on the first again; both cost what they do in the world and come off whole. Placing and
  breaking are heard at the designer. Undo and redo go back up to 32 steps, handing parts back and taking them again. The view turns, moves and
  zooms, can be cut to one layer, and stays where you left it. By keyboard, + and - zoom, the arrows turn the view (with
  Shift they move it), C looks from the next corner and 1, 2 and 3 switch to Build, Dyno and Run. A window with the room
  gets a bigger view, JEI or EMI keep their list beside the editor, and the ? button shows every control on one card,
  building and view apart.
  A Blueprint or a Packed Engine can be loaded onto it, and the build can be recorded into a Blueprint. Using a
  recorded Blueprint on the designer itself still packs it at once. Only one working engine packs, with nothing in the design
  that is not part of it.
  In the wear mode a tired pack is serviced on the designer: load it, and the designer counts its worn parts and names each
  one, what has failed and whether a Service Kit or a new part sets it right. Kits and parts work on the build as they do on
  an engine in the world, for the same cost, and it packs again in the casing it came in.
  Tanks and item vaults set together join into one, as in the
  world. A fluid tank that pipes join to the engine is the pack's fuel tank, and its fuel is what the designer rates and
  tries out the engine on. Gears, chain drives and belts of any mod that turns
  with Create work inside a pack, among them the flanged cogwheels and chains of Create: Bits 'n' Bobs, and so do Create:
  Connected's Fluid Vessels (as tanks) and Item Silos, which keep what they hold.
  Every pack also takes a **pack casing** of its size, crafted from brass, with a precision mechanism for each smaller step and
  a sturdy sheet for the eighth; unpacking gives it back. For a sheet of paper the designer prints what stands on it as an
  **Engine Plan**: a Deployer holding the plan to a casing on a belt or a Depot starts the engine, and Deployers holding the
  parts it asks for, all new ones, finish it; the part it takes next is drawn in the corner of its slot. A plan also builds by hand on the designer, and a half-built engine used on the
  designer comes apart again.
- New, **see the firing order**: run `firingorder` on a CC: Tweaked computer and its screen or monitor draws the sequence,
  the cylinders lighting up in turn where they sit on the crank, and where in the cycle each one fires, with a dead cylinder
  marked. A Display Link has a new *Engine Firing Order* source (`1-3-4-2` on a board or nixie tubes), the peripheral a
  `getFiringOrder()`, KubeJS `CreateEngines.firingOrder` and the API `EngineApi.firingOrder`.
- **Breaking, for addons: API 2.0.** The types a provider returns (`TorqueSource`, `AbstractTorqueSource`, `Breather`,
  `StatusLine`, `FuelFeed` and `Chamber`) moved from `com.createengines.engine.sim` to `com.createengines.api.sim`, so
  everything an addon may name is now under `com.createengines.api`. `EngineEvents`, which only the mod called, left the
  API. An addon changes its imports and rebuilds against `[3.0,4)`; a 2.x addon does not load on 3.0.
- Changed (existing turbocharged and heat-recovering rotaries do more), **rotaries run a hotter exhaust**: a turbo and an
  Exhaust Heat Exchanger get a fifth more from a rotor's exhaust than from the same gas off a piston, so a turbo spools
  sooner and higher (one rotor at 128 RPM: 0.51 to 0.57 bar) and an exchanger yields more. The engine block is not heated
  more, and a naturally aspirated rotary with no exchanger runs as before.
- Changed (existing engines on plant oil with an untuned injector make more power), **plant oil forgives a poor mixture**:
  it gets back three quarters of what a charge leaner than 0.8 or richer than 1.25 loses in energy and flame speed. A
  balanced plant oil engine runs as before, and soot and fuel use are unchanged. The fuel tooltip says so, and a pack can
  give any fuel the same with the new `mixture_tolerance` key of the `fuel` data map (default 0).
- Changed (existing engines outside a temperate biome make different power), **the biome warms or cools the intake air**:
  `altitude.biomeIntakeAir`, there since 2.5.1, is now **on by default**, and a server config written by 2.x has it switched
  on once when 3.0 first reads it. Temperate biomes change nothing, and goggles show the intake air's temperature only
  where the biome is not temperate. On a snowy plain an engine breathes about 11% more
  air; in a desert or the Nether about 6% less, and a boosted spark engine there is nearer to pre-ignition. An engine with a
  MAF Sensor gains in the cold and loses in the heat; on a fixed fuel shot, cold makes the mixture leaner and heat richer.
  Set it to `false` to keep engines as they ran in 2.x; 3.0 does not switch it on again.
- Changed, **engines sound like engines**: every firing is remade against recordings of real ones (crossplane and flat-plane
  V8s, V6s, V10s, V12s, fours, diesels and slow singles; none of them is in the mod). An engine worked hard now blares, with
  an edge that comes from the firings themselves and opens with the throttle, where it used to hum: a revving V10 or V12
  screams, a crossplane V8 snarls, a four rasps. Each firing of a slow engine is a cough of gas instead of a tick, a diesel
  clatters instead of ticking on one note, and the steady hum under fast engines is gone. A long exhaust takes the edge off
  a diesel's knock and a spark engine's crack. Existing engines sound different;
  nothing else about them changes. No ID, key or setting changed.
- Changed (existing engines sound different), **idles thump and throttle growls**: an idle is lower and softer, with more thump
  and less edge, and no two firings are quite alike. On the throttle the note tears into a growl with much more high end,
  with a share of its own for each cylinder. An engine with a Throttle, a governor or a redstone-set fuel rack is now heard to
  open up when it is revved with nothing on its shaft, where it used to keep its idle voice until it was loaded. A muffler
  takes the growl and leaves the thump. A diesel growls less, and still clatters at idle, a little further back. A running engine is about 1 dB
  quieter at any load, to leave room for the growl. No ID or setting changed. New synced key `SoundThrottle`.
- Changed (existing engines sound different), **the note swells and dies away with the throttle**: a pressure plate or a lever
  on a Throttle used to turn the note up and down all at once, like a brake switching in. It now swells over about a second as
  the throttle opens and dies down over about two as it shuts, its crack and growl with it. A load coming onto or off the
  shaft is heard the same way, and the bark of a stabbed throttle is much softer. The overrun's pops still come as soon as you
  let off. No ID, key or setting changed.
- Changed, **turbos and superchargers breathe**: a turbo's whistle was close to a pure tone and is now singing air, never quite
  still, with the blades chopping the rush round it; a supercharger's whir comes a lobeful at a time under the same whine.
  Letting off the throttle, or opening a wastegate, now makes the compressor flutter: a quick run of soft bursts that slows
  down, with the blades heard in each one, dropping as the wheel runs down. There are three takes. No ID or setting changed.
- Changed, **backfires tear instead of thud**: a backfire is a double blast with a ragged, darkening tail, where it had a falling
  note like a drum machine's under it. New with it, an unmuffled spark engine **burbles on the overrun**: let go of the
  throttle after working it hard at speed and it pops and crackles for a second or so as the revs drop. It follows the
  bang volume, shows no extra flame, and comes at most once every four seconds. Diesels and muffled engines do not.
- Changed, **starters sound like starters**: the voice is new, measured from a recording of a real truck's starter and made up as
  it plays. It takes hold, then turns the engine over with a quick "rur-rur-rur", about twelve beats a second like a real one,
  where it used to beat in time with the slow pistons. A **Heavy Starter** is lower and slower, a diesel's a little so, and a
  faster crank raises it a little. The pinion no longer clanks going in. Letting go stops the sound at once: an engine that did not
  catch rocks back on its compression with a few fading knocks. Existing engines sound different; nothing else about them changes,
  and no ID, key or setting did.
- Changed, **hot engines tick instead of tinkling**: the ticks of a cooling engine were small glassy pings and are now short, dry
  ticks of iron, pipe and thin sheet, six of them where there were three. Most are faint with a loud one now and then, and
  about a third are followed at once by a second from the same spot. They follow the `mechanical` volume as before.
- Fixed, **a turbo on a cylinder head hiding the exhaust that works** (a stopped engine can start running): a head with
  two exhausts on it took whichever face came first, so a Turbocharger bolted on with no outlet of its own, or a stub of
  pipe, read as a blocked exhaust beside a good one. A head, or a rotor housing, now takes the first run that reaches a
  clear opening, for intakes too.
- Fixed, **oil leaking out of cylinder heads with Create: Pipes'n Physics**: that mod moves fluid by gravity, so a head's
  oil and fuel ran back down its pipe into an emptier tank. Heads and rotor housings now fill from a tank or a pump as
  before, and with that mod installed pipes and pumps draw nothing back out of them.
- Fixed, **radiators and sumps with Create: Pipes'n Physics**: a Radiator's coolant ran out into a tank beside or below it. It
  now fills from a tank or a pump and pipes draw nothing back out (a bucket or Jerry Can still does). An Oil Sump's four tanks
  were read as one, so a full pan could stop a tank beside it filling the rest. Each tank now fills, and with that mod
  installed used oil leaves through the underside, to a turning pump sucking it out of any face, or by hand.
- Fixed, **goggle readings that stopped following a slow change**: the Engine Governor, MAF Sensor, Carburetor, Supercharger
  and Dynamometer compared each reading with the one just before it instead of the one the goggles last showed, so an engine
  that drifted slowly could go on drifting with the goggles still on the old figure. They now follow it however slowly it moves.
- Fixed, **a possible crash while leaving a world**: a Differential, a plate or an engine's sound drawn or ticked just after
  the world's settings had been unloaded stopped the game with "Cannot get config value before config is loaded". Seen only in
  the mod's own automated client runs.
- Fixed, **an alternator that made nothing after its engine broke**: broken or split while its batteries were cranking it, an
  engine left its alternators switched off, so turning them from something else charged nothing until the engine was whole again.
- Fixed, **the Bank Builder's preview hiding what is in the way**: a cell that something blocks was meant to be outlined through
  the ground and through blocks, and was hidden behind them. It is now drawn over them.
- Fixed, **frost and rime that moved in jerks in an old world**: past some weeks of play, frost on a cold engine and the rime of
  a nitrous leak grew and faded in steps, coarser the older the world.
- Fixed, **a blueprint import refused while the game is frozen**: under `/tick freeze` the wait between two imports never ended.
- Fixed, **endless power from a Summing Differential wired back to itself** (existing builds can be affected): two of them
  feeding each other's sides added the other's output to their own for ever, and an engine at a side whose crankshaft was
  also on the output's line was counted twice. A side that the output is wired back into, directly or through other Summing
  Differentials, now gives nothing, as a shaft looped straight back already did. Unhook that side from the output.
- Fixed, **a Summing Differential handing out power an engine had already used** (existing builds can be affected): each
  differential on an engine was offered its whole rating, so two on one crankshaft, or one beside machines on the engine's
  own shaft, took more than the engine made, and the overstressed engine then burned fuel for none of it. A side now gives
  only what its engine has left. A load switched on only between the differential's looks at its engines is charged too.
- Fixed, **free charge from a dry engine on its batteries** (existing builds can be affected): an Alternator further along
  the line of an engine that a battery starter was cranking made several times what the starter drew. Every Alternator on
  that line now makes nothing until the engine fires, and a Summing Differential gets nothing from the starter's carry.
- Fixed, **firing intervals of cylinders that fire together**: goggles and the Benchtop Designer counted them as 720° apart
  instead of 0° (two pairs read `720° / 360° / 720° / 360°`, now `0° / 360° / 0° / 360°`). The sneaking goggles' hint for a
  rough engine blames the spacing whenever two fire together. Reported by Levi.
- Fixed, **a Transmission that left its redstone gear**: with a chunk beside it not loaded, it took its signal for gone and
  shifted to the gear on its panel. It now holds its gear until it can read the signal.
- Fixed, **the mod's own flywheels behind a shaft led to no engine**: with a shaft between it and the crank, a Dynamometer, Black
  Box or Timing Tool on a Cast, Dual-Mass or pack-made flywheel found no engine, and one set there by a machine took up to
  five seconds to count. They now work as Create's flywheel does.
- Fixed, **a Jerry Can poured where its player may not build**: in adventure mode a can in hand still poured its fluid out into
  the world. It now asks the same permission as a bucket.
- Changed, **empty Jerry Cans stack**: empty cans stack to 16 like empty buckets; a can with fluid in it still stacks to one.
- New, **more settings**, whose defaults keep the mod looking, sounding and behaving as it did without them. Client:
  `effects.cameraRumbleStrength` and `effects.engineShakeStrength` turn the view's rumble and a rough engine's piston slap
  up or down; `effects.chamberGas` can stop drawing the gas and fire inside cylinders while keeping the other particles;
  `effects.exhaustGlow` can stop hot pipes glowing; and `volume.turbo`, `volume.supercharger` and `volume.starter` set
  those sounds on their own. Server: with `fuel.fuelFireLeavesFire` off, lit spilled fuel is used up without leaving fire
  behind, so a spill cannot set a build alight.
- Fixed, **dye on a Create: Copycats+ copycat**: 2.10.0 made a dye tint an Engine Casing inside a Create copycat, but a copycat from Create: Copycats+ (single-material and multi-state ones alike, every casing in it) ignored it. A dye now tints the casing it copies, a bucket of water washes it, and the dye is kept. Copycats+ is optional and nothing changes without it.
- Fixed, **text that stayed English on a server**: what a blueprint could not build and why, why a blueprint would not import,
  what a Catalyst Port holds and the grade of a gasket were put into words by the server, so players of a dedicated
  server read them in English whatever their language. The Turbocharger's anti-lag dial and the Summing Differential's
  clutch dial can now be translated too.
- Changed (speed only), **less work for the server**: a Summing Differential sends its readout when it changes, not every few
  ticks; a Catalyst Port with nothing to refine no longer searches the recipes every tick, and one that is working
  picks up a changed recipe within two seconds of a data pack reload; the basin hint looks at mixing recipes only. A bank of
  Radiators no longer looks round itself for a fan all in the same tick.
- Changed (code only), **less code to carry**: methods and constructors that nothing called were taken out, a cylinder's and a
  rotor chamber's goggle status are worked out in one place, three tanks share one comparator formula, and the JEI refinery
  page draws its arrow with JEI's current call in place of one marked for removal. Nothing a player sees or a world saves
  changes.
- Changed (looks only), **new art by Marcysto**: the Black Box and the Radiator are redrawn, the intake pipes are repainted
  (Intake Manifold, Hi-flow Intake Manifold, and the joints of the Throttle, Carburetor and MAF Sensor), and the mod's cast iron
  and red enamel have new paint wherever they are used. The Intake Manifold's tees now show its riveted junction. The Black
  Box's outline moves to match its new shape, and no saved data or number changes. Resource
  packs that retexture these will show differences.
- Changed (existing builds with a covered intake behave differently), **the Air Intake is an air filter**: a square drum of
  white pleated cloth between a copper base plate and a closed copper end cap, clamped to a copper stub. It breathes through
  its four sides. A block on its end no longer shuts it; it is shut only when all four sides are covered, so an intake boxed
  in round its sides with the end left open, which ran before, now starves. It is flooded when waterlogged, with water over
  it, or with water on all four sides; water at its end or beside it no longer floods it. Its outline moves to match the
  new shape. Cleaning polluted air is still the Air Filter's job.
- Changed (looks only), **the Cylinder Head**: two copper rocker covers on an iron deck in place of its four panes, and riveted
  iron panels inside the copper casing of its sides, from art by Marcysto. The Precision Cylinder Head and both outlines are
  unchanged.

## Changelog for 2.10.0

- Fixed (looks only), **casing on a crankshaft, camshaft, cased shaft or cogwheel drew its borders in the wrong places**: these parts turn their model onto the shaft's axis, which turned the casing texture with it, so Create's connected textures picked tiles for the wrong sides, leaving a border where casing joined and no border where it ended (a cased shaft beside a clad cylinder or plain casing showed the wrong corner piece). The texture now stays upright on every face, as on a plain casing block. No ID, key or saved data changes, and the outline is unchanged.
- Changed (existing engines answer a throttle sooner; the author approved moving this), **an engine answers a throttle that
  opens further within the cycle**: a cylinder whose intake valve has shut and which has not yet fired takes in the air the
  wider throttle would have let it draw, no more than the intake itself fills it to, so the first rise in speed comes sooner
  after the signal (in the test four, 11 ticks instead of 20 from a nearly closed throttle, 13 instead of 19 from a third
  open). It cannot remove the rest of the delay, which is the crank's weight and the next firing. An engine already breathing
  freely, a steady throttle and a closing throttle are unchanged, and so is every steady-state figure. New option
  `crankshaft.quickThrottle` (default on); turn it off for the 2.9 response exactly.
- Changed (existing engines sound different at idle), **a throttled engine sounds harder than an idling one**: the engine
  note's level was held so even that the same engine at idle and at full load differed by about a decibel at one speed.
  The note now follows the load: an engine running under 10% load is turned down by about 5 dB, and the level rises
  smoothly to what it was by 90% load, so full load is as loud as before and only idle is quieter. Load also brings in more
  of the crack of each firing and the rush of gas down the pipes, and an idling engine cracks softer than it did, so at the
  same speed a loaded engine is 5 to 6.5 dB louder and 13 to 16.6 dB brighter than an idling one (it was 0 to 1 and 5 to 6). Coasting,
  cranking and braking engines and dense engines at full load are unchanged. Stabbing the throttle also makes the note bark, louder and with a harder crack, for about half a second before it settles. No ID, key or setting changed.
- Changed (sound only), **the supercharger whines like a supercharged Hemi**: the whine keeps its 520 Hz lobe tone but now has fuller
  overtones up to 2.1 kHz, the metallic scream of a Hellcat's blower, and the intake breathes in under it. Same loudness
  ceiling, still rounded and steady, no wobble. No ID, key or setting changes.
- New, **a preload dial on the Torsen Differential**: a second value box, 0 (default, as before) to 16 stress per RPM,
  the torque each side always carries before the gear set senses a load. A small difference between the sides, as on
  uneven ground, then counts for less, so the bias and the shares stay steady instead of twitching with every bump; a big
  difference, such as a wheel off the ground, is still let go. The bias-ratio dial moves up a little to make room.
- Changed (existing Offroad cars corner differently), **differentials follow the wheels through a corner**: with Create
  Aeronautics (Sable) and Offroad, a car's wheels no longer scrub when it turns. A Differential splits its speed by how fast
  each side's wheels roll along the ground, so the outside wheel turns faster and the inside slower whatever the loads (a
  lock still locks). The **Torsen Differential** now holds its sides to those rolling speeds instead of an even speed while
  the loads are within its bias ratio, so it grips and still corners; a side that loses its load past the ratio is let go
  as before. The **Center Differential**'s open part follows the axles' rolling speeds the same way, and its viscous coupling
  still pulls an axle that loses its grip back toward the other; its torque split dial still tilts the speeds, with the corner
  added on top. Nothing changes when no wheel is on a moving structure, a
  wheel is braked or in the air, or the car is nearly at rest.
- New, **a Jerry Can can be set down**: right-click a block with one and it stands there as a block, facing you. It keeps
  its fuel: a full can placed is full, and breaking it drops a can with the same fluid in it. A bucket or any fluid item
  fills or empties it by right-click, and pipes, Spouts and Item Drains see it as a four-bucket tank on every side. Sneaking
  with a can that holds a bucket or more still pours it on the ground as before; a can with less sets down. The item, its ID
  `jerry_can`, its name key and its saved `can_fluid` are unchanged; new IDs are the block and block entity `jerry_can`.
- Changed, **the Jerry Can is redrawn** to fit Create's chunky look: a plain red slab with one steel strap, a solid handle and a
  brass spout cap, without the thin pressed ribs. The set-down block's outline is a quarter pixel wider to wrap the strap.
- New, **prop wash cools a Radiator**: with Create Aeronautics (Sable) installed, a propeller or Propeller Bearing blowing
  straight at a Radiator through clear air, within the same three blocks as an Encased Fan, counts as a fan of the same RPM
  (a small propeller at 128 RPM cools like a fan at 128). A Propeller Bearing blows a disc as wide as its farthest sail,
  so a Radiator beside the bearing's axis but inside its sails is cooled too, not only one dead in line. It counts on the side its wash goes to, which turns round when the
  propeller is reversed; the strongest source counts and nothing stacks. The goggles read "Prop wash" and the Radiator's
  Ponder page names it. It only ever cools more, so a build made before it can run cooler beside a propeller; setting
  `heat.propWash` to false in the server config puts that back. Nothing else moved.
- Fixed, **a Transmission turned with a wrench after an engine drove it passes drive again**: it remembered the end the engine drove it
  from, and after the turn that face was no end of its shaft, so it refused every drive it was given (and for good if the block beside
  the old end was a shaft). It now forgets an end that is off its shaft. The Transmission ratio settings also refuse values that would
  overflow a speed (a first gear past 1000 to 1, a reverse under 0.01 to 1); the config ranges are narrower, so no setting changes.
- Fixed, **a Transmission waits to shift while a block beside it or its source is in an unloaded chunk**: a shift takes the box
  off the network and puts it back a tick later, and Create can only detach what is loaded, so on a busy server the box could
  come back attached to a stale side and turn its line with nothing driving it. Reported on a server by SilverThorn. It tries
  again on the next look; no setting, number or saved key moved.
- Changed, **the plain Rotor no longer needs a Precision Mechanism**: it is now a brass sheet over two iron sheets and an
  andesite alloy (it was three brass sheets around a Precision Mechanism). The Precision Rotor still takes a Rotor and a
  Precision Mechanism, so the precision grade is where that part belongs. Only the recipe moved; no number, ID or saved
  key did.
- Changed, **Apex Seals no longer need a Precision Mechanism**: two iron sheets and a brass sheet over a copper sheet.
  Recipe only.
- Changed, **the Summing Differential and Dual-Mass Flywheel no longer need a Precision Mechanism**: the Summing Differential
  takes a cogwheel in its place, the Dual-Mass Flywheel a large cogwheel. Recipes only.
- Changed, **dyeing a casing keeps the dye**: dyeing any casing block, or casing clad onto a part, no longer uses up the
  dye (it was one dye per use outside creative). Water still washes it off and keeps the bucket. The same goes for
  dyeing a Maker's Plate (face or rim); glow ink and ink sacs are still used up.
- New, **Plasma Injection System** (`create_engines:plasma_injection_system`): a better spark plug, right-clicked into a
  Cylinder Head or Rotor Housing where a plug goes. It burns a charge in 0.75 of the time, lights down to 0.6 of the plug's
  leanest mixture and never fouls, for 2 sparks a firing against the plug's 1, so one alternator on the crank carries 12
  cylinders. An Ignition Coil does not fit on it. In wear mode it wears half as fast as a plug. Recipe: a Spark Plug between
  two electron tubes over a Precision Mechanism, two to a craft. New head state `plasma` (default false) and Rotor Housing
  saved key `Plasma`, so built engines are unchanged.
- New, **Carburetor** (`create_engines:carburetor`): an intake pipe that mixes the fuel itself, for an early engine with no
  injectors to tune. Every cylinder on its intake network gets its shot from the air it drew in at a fixed 1.15 times
  balanced, when an injector would have given it, so the heads on it need no Fuel Injector. It has no dial, and it overrules
  a MAF sensor on the same intake. Goggles show the air charge and how far each shot was moved. Recipe: an iron sheet, a fluid
  pipe and a copper sheet over an andesite casing. The venturi takes 8% of the intake's flow, and it takes only the early
  fuels (used oil, plant oil, diesel, biodiesel, gasoline and kerosene; a pack adds one by tagging it
  `create_engines:carburetor_fuels`): any other gives no shot, and the goggles say so, and say when a head's injector is
  overruled. Cylinders it feeds do not count for *Dialed In* or a MAF sensor's advancements. No saved data of an existing block changes. It is drawn as a carburettor: a steel throat under a dark top plate, a wider brass float bowl with a copper lid, a red choke stem and a fuel inlet on one side, and its outline follows that.
- New, **dyeable casing in a Create copycat**: a dye used on a copycat that is copying an Engine Casing tints the copy, and a
  bucket of water washes it, just as on the casing itself. The dye is kept. A copycat of any other block is unchanged.
- New, advancement **Poor Man's Injection**: run an engine whose fuel is mixed by a Carburetor.
- New, advancement **Fourth State of Matter**: run an engine lit by a Plasma Injection System.
- Changed, **backfires burble**: a backfire's follow-up bangs are now a run of up to four (mostly none to two) at uneven gaps,
  each softer than the last by a different amount, and the weaker ones are smaller, rounder bangs with the thud a little off
  the pipe's note, where before every one was a copy of the first at fixed gaps. Sound only; no saved data or setting moves.
- Fixed, **brass edges on dyed Maker's Plates**: a dyed plate's edges, and its rim's sides, now take the finish too, where
  only the top faces did. Looks only; the outline and saved data do not move.
- Fixed, **connected textures on windowed casing**: a crank or cam part clad in Window Casing was treated as plain casing
  when joining, so its window faces drew no connected edges and a plain casing block beside it drew an edge toward it that
  the part did not match. It now joins by its window plate like the Window Casing block. Looks only; no saved data moves.
- Fixed (only builds with `power.rpmScale` other than 1 are affected), **capacity on a geared shaft**: the smallest change
  an engine told its network about was not geared with the shaft, so at a high scale a small engine could offer a few
  percent more or less than it is rated at. It now follows its rating as closely as at 1.
- Fixed (only builds with `power.rpmScale` other than 1 are affected), **Governor under redstone**: a signal never turns a
  Governor below 20 RPM of the engine, where the floor was 20 RPM of the shaft, which at a high scale stalled it.
- Fixed, **class and stale mark after `power.rpmScale` changes**: a Maker's Plate now records the scale it was stamped at,
  so changing the setting no longer moves its class or marks it out of date. Plates stamped before this read as they did.
  A blueprint stamped at a scale other than 1 records it too and is written as `CEBP3:`, which older releases cannot
  open; one stamped at 1 is still `CEBP2:` and is read at the server's current scale.

- Changed (existing builds can be affected, asked for by the author), **a battery starter can carry the pumps that start
  the engine**: an engine a starter is turning from the batteries now carries its line's load up to 16 SU per RPM per
  starter (four mechanical pumps; a Heavy Starter more), so fuel, oil and coolant can be pumped into the heads to start it.
  Anything heavier on the line (presses, a generator) is still not carried until the engine fires, and a starter turned by
  a shaft carries nothing extra. It lasts a minute from the engine's last firing, so batteries kept full by another mod's
  generator cannot run a dry engine's line for ever.
- Changed (only games with Pym, the library under Create: Pocket Sized, are affected; existing builds sound different,
  approved by the author), **engine note late on a scaled structure**: Pym time-stretches the stream of any sound whose
  source and listener are at different scales, which held an engine note back by about an eighth of a second more (93 to 163
  ms in Pym 0.8.5's stretcher, none at equal scale), on top of the seventh of a second the note is already made ahead for.
  The note and the shared room voice now tell Pym they have no scale, so it passes them through, and their pitch no longer
  follows the size of the structure or the listener. Sound only; no saved data or setting moves.
- Fixed, **engine note still seconds late on a scaled structure with Pym**: Pym wraps the engine's stream even when it
  leaves the audio alone, so the short-buffer fix did not recognise the stream and the game queued about a second of audio
  ahead. It now sees the engine stream inside the wrapper.

- Changed, **a differential follows each wheel's ground speed in a corner** (Create Aeronautics' Offroad wheels on a moving
  structure): an open differential lets each side turn as fast as its wheels roll, so on a turn the outside wheels now spin
  up and the inside ones slow, as a car's does, whichever way the wheels are steered or which end is steered (front, rear or
  all-wheel). It reads how fast the structure carries each wheel along the way that wheel rolls, from Sable, so it needs no
  setting and no forward direction. The lock dial still locks toward even, a brake signal, a wheel in the air or a
  structure at rest leave the loads to decide as before, and the Torsen and Center Differentials are unchanged. **This moves
  how an existing build with a differential on Offroad wheels drives in a corner**; before, the sides only parted
  for a brake or a wheel in the air. Also fixed: the differential was meant to watch its wheel mounts every tick (2.10.0)
  but never kept the list, so it still only noticed a wheel leaving the ground at its fifth-of-a-second look.
- Fixed (existing builds are affected, approved by the author), **free energy from a dry engine's flywheel**: another
  mod's motor, a water wheel or any other drive could wind up an engine with no fuel at no cost in stress, and the engine
  then carried machines or a generator while it coasted down. An engine now carries nothing on speed something else gave
  it, until it has fired again, so its line reads overstressed instead. An engine that runs out of fuel still carries its
  line as it winds down. A build that used a dry engine as a flywheel store needs a real source. Reported by jl.
- Changed (effects only), **a backfire is at most one per engine every 60 ticks (3 s)**: a rich or misfiring engine used to be able to crackle nonstop; only a turbo's anti-lag keeps the cylinders firing without that gap.
- Changed (existing builds can be affected), **an overstressed line lifts only once its engine clears the load by 15%**: while a network is overstressed the engine offers 1/1.15 of its rating, so the line stops cycling (rev up, rating steps up, load returns, slow down, rating steps down, overstressed again, seen at `power.rpmScale` 12). A load that was only just inside the rating takes slightly longer to lift.
- Changed (sound only), **the engine note hears a throttle change within ticks**: for 3 s after a throttle change the engine's sound summary goes out every 2 ticks instead of waiting for a new shaft speed or the 10-tick beat, so a stab of the throttle is heard at once.
- Fixed (display only), **the shown speed dipped about 2% after a throttle change**: the quicker mean shown for 60 ticks was switched at once to the steadier one, which lags a climb or fall; its lead now fades out over 100 ticks. It reaches the shaft, goggles and readouts; the simulation does not move.
- Fixed, **a battery's cold could read zero for up to 40 ticks after its data loaded**: a block entity's data can load after its first tick and its read then set the cold to the saved value (0 when none). The battery now looks at the air again on the next tick.
- Fixed (looks only), **the injector assist on a rotor housing was not drawn**: it is block entity data there, so the block's model never showed it; it is now a partial model, as the Plasma Injection System is.

## Changelog for 2.9.2

- Changed, **weights on Create Aeronautics (Sable) structures:** the Light Crank Throw and both hi-flow manifolds now weigh
  0.5 (they weighed 1.0), and the Heavy Crank Throw weighs 2.0 (it weighed 1.0). A vehicle or aircraft built with these
  parts weighs differently after updating, so check its balance.
- Fixed, **engine sound seconds behind the engine:** where another mod or the launcher filled larger sound buffers than
  the game does, throttle changes, firings and backfires were heard late. Engine sound is now queued in the same short
  buffers either way, so throttle changes are heard at once again.
- Fixed, **engine note gone after walking away and back:** an engine unloaded and loaded again while its note was still
  playing, as on a moving vehicle, kept that old note, which stayed silent while the other engine sounds went on. The note
  is now started afresh.
- Fixed, **oil thinning at high RPM, worst on a rotary with a MAF Sensor:** an engine turning too fast for the flame to
  finish had the fuel still burning when the exhaust opened counted as fuel the mixture could not burn, so a perfectly
  balanced engine thinned its oil from about 2000 RPM, a rotary sooner than a piston engine. Fuel a lit flame was still
  burning no longer thins the oil, only a rich charge's surplus and fuel that never lit do. The burn itself, power and
  smoke are unchanged. A MAF Sensor on a spark engine now also gives no shot at all into air too thin to light, which
  used to be wasted into the oil. Existing engines run the same except where the oil was being thinned this way: their
  friction, fuel use and heat follow the cleaner oil, by up to about 1.4% in the recorded behaviour runs.
- Added, **waterlogged intake and exhaust parts:** manifolds, the Throttle, MAF Sensor, Heat Exchanger, Exhaust Brake, Air
  Intake, Exhaust Outlet, Rain Cap, Muffler, Soot Trap, Intercooler, Air Filter, Nitrous Vaporiser, turbochargers and
  superchargers can be waterlogged. A clad pipe cannot: cladding a waterlogged one takes its water. It is still water: a
  waterlogged Air Intake or Exhaust Outlet counts as flooded, and a waterlogged part against a cylinder, head or rotor
  housing means the engine is underwater. A blueprint does not record the water.

- Fixed, **liquid nitrous oxide never lies in the world:** a bucket or a dispenser already boiled it off, but an open pipe
  or a Hose Pulley still poured pools of it. Its block now boils away at once however it is placed, with the same hiss and
  cloud, and the liquid poured is used up. Pools already in a world go at their next neighbour update or random tick.
- Fixed, **one fluid as both fuel and oil:** Plant Oil, or any fluid that is both, piped into a Cylinder Head or a rotor
  housing filled one tank first and left the other the overflow, so a running engine could run its oil tank dry or starve
  its fuel tank. The fluid is now shared between the two, the emptier one first.
- Fixed, **several Nitrous Vaporisers multiplying the gas:** every vaporiser on connected intake pipes added its boost to
  every cylinder there, so one on each runner of a shared manifold compounded (a MAF Sensor could read thousands of percent
  of a full breath) and starved the engine of fuel. A cylinder now takes the gas once, however many vaporisers its intake
  passes, and only one of them spends liquid on it; another takes over when that one runs dry.
- Fixed, **nitrous stalling a boosted spark engine:** one at its injector's limit could run without the gas and misfire lean
  with it. The plug now judges the mixture without the gas's share, so nitrous never stops an engine lighting. Fuel use and
  the injector's limit are unchanged.
- Changed, **pressing sunflowers into Plant Oil:** anything tagged as a sunflower now presses like one, two for 50 mB:
  the `create_engines:sunflowers` item tag, which takes in other mods' `c:sunflowers`, `c:flowers/sunflower` and
  `c:crops/sunflower`. Sunflower seeds are not sunflowers and are not in it.
- Fixed, **column windows with other mods' fluids:** a refining column running another mod's fluid, or one a KubeJS
  script made, glowed amber, which looks like Plant Oil. Its windows now take that fluid's own colour, from its texture and
  tint.
- Fixed, **the MAF Sensor's reading just after the throttle moves:** opening it could show the sensor cutting each shot
  for one update before showing it adding, because the new pedal position was compared with air drawn in through the old
  one. The reading now compares each shot with the pedal as that air came in. Fuelling and power are unchanged.
- Fixed, **the Transmission's gear dial naming:** its panel showed a translation key instead of "Gear".
- Fixed, **a Radiator's goggles not updating:** when the heat fell by a unit as the airflow rose by ten, or the like, the
  Radiator did not tell the client, and its goggles kept the old figures until something else moved.
- Fixed, **memory held after a dimension change:** the engine notes, machine loops, starter whirs and camera rumble of the
  world left behind were only forgotten on leaving the game, so they kept that world's machines in memory. They are now
  forgotten when the world unloads.
- Changed, **differentials with Offroad wheels:** a differential found out whether each member of its network is an
  Offroad wheel mount by walking its class and looking up a field by name a few times a second; that is now found once per
  kind of block.
- Changed, **a sound that fails is logged:** an engine note, starter whir or sting whose synthesizer throws still plays
  silence rather than crash the sound thread, and now says so once in the log. A machine loop the sound engine refuses,
  and a failed fuel tooltip line or Basin hint, are logged once too.
- Fixed, **nitrous frost on other mods' tanks:** a Create: Connected Fluid Vessel lying on its side was frosted as if it
  stood upright, and now wears its frost over its own length and height. Other mods' tanks that show their liquid to the
  game through the fluid capability frost too.
- Changed (looks only), **frost that keeps up:** it now appears within a fifth of a second of the liquid arriving (it was
  up to a second), builds in 1.5 seconds (was 3), melts in 2.5 (was 5), and its line follows the liquid's level more
  closely. A tank that joins another loses its old frost at once.

## Changelog for 2.9.1

- Fixed, **engine sound cutting out every second or so:** where another mod or the launcher reads sound in larger pieces
  than the game does, every healthy engine voice was taken for a dead one and restarted. It is now given the time the
  audio it was already handed takes to play.
- Fixed, **recipes in the recipe book:** the mod's crafting recipes now unlock in survival, each when you first hold the
  part or material it is built on (the Cam Lobe with a Camshaft, the Cylinder Head with a Copper Casing). Before, none
  of them appeared, and with the `doLimitedCrafting` game rule none could be crafted. Existing worlds unlock them from
  what you carry.
- Changed (looks only), **exhaust parts after Create's industrial iron:** the Exhaust Manifold, Hi-flow Exhaust
  Manifold, Exhaust Outlet, Rain Cap, Muffler, Soot Trap, Exhaust Brake and Heat Exchanger have framed iron flanges,
  dark metal pipes and iron collars in place of the heat wrap. Shapes and outlines are unchanged.

## Changelog for 2.9.0

- Changed (the file only), **a smaller download:** the NeoForge jar is about 0.4 MB smaller. Its JSON goes out without
  indentation, the engine note's grains are stored so they pack better (the same samples), and the classes no longer carry
  local-variable tables (crash reports still show line numbers).
- New (wear mode only; sound only), **faults heard by ear:** the engine's note now sounds each fault at its own place in the
  engine's rhythm. A knocking cylinder pings on its own firing (the separate knock recording is now heard only from an engine
  without a note), a worn rod knocks twice every cycle from 30 percent wear, louder with wear and load and well before it can
  be thrown, and a blown head gasket chuffs where its cylinder used to fire. These are warnings, so a note that has settled
  back, or many engines together, does not turn them down. A sound engine, or any engine with the wear mode off, sounds
  exactly as before. New synced key `SoundFaults`.
- New, **Brazilian Portuguese, Spanish** (`es_es`, also used for `es_mx` and `es_ar`), **French and Arabic:** the whole mod is translated. Russian,
  Simplified Chinese and Turkish are filled in for everything added since 2.8. All are machine translated and checked by Claude,
  not yet read by native speakers.
- New, **the creative tab is split into titled sections:** Engine, Engine Parts, Casings, Airflow and Cooling, Fuel and
  Refining, and Power and Tools, each under its own name plate. Starters, differentials, batteries and instruments now come
  after the fuels, beside the blueprints and service kits; search and recipe viewers list the items as before.
- Fixed, **engine notes rise and fall in pitch without stairs:** the game hears an engine's speed only every half second,
  and the note stepped to each one. It now glides between them, and an engine firing too fast to hear each firing follows
  its own speed instead of the drawn crankshaft's.
- Fixed, **the Summing Differential no longer makes power from nothing** (existing builds can be affected, approved by the
  author). A plain shaft on a side gave its network's spare to the output without putting any load back; that network now
  carries what the output takes from it, so a stressometer on it shows the load, and it has less for its other machines.
  One network geared to both sides has its spare once, not once a side, and the output's own network geared back to a side
  gives no capacity. With the torque dial off 50%, the output now turns at the mean weighted by the dial (it turned at the
  plain mean, so a slow engine at 70% and a fast one at 30% were asked for less power than the output gave). Two engines at
  50% behave as before.
- Fixed, **the shafts on a differential's outputs line up with the shafts joined to them:** an output turning at a share of the
  input's speed was drawn at an angle of its own, so the joint looked broken. The gears inside follow.
- Fixed, **a wrench that turns a part now joins the pipes beside its newly open faces,** as placing it that way would:
  the Air Intake, Exhaust Outlet, Cylinder Head, Supercharger and Rotor Housing left a pipe already standing there
  shut until it was broken and placed again.
- Fixed, **the goggle line of a differential held locked by a loop says which loops do that:** an output geared back to
  the input locks it as one geared to the other output does, but the line named only the second.
- Fixed, **the supercharger Ponder scene puts the Intercooler after the blower:** it stood upstream of the Supercharger while
  the text said to fit it after the compressors. The scene now shows a plain intake pipe there and swaps the Intercooler in.
- New, **two Ponder pages on plumbing a Turbocharger,** on both turbos: one piped from an exhaust manifold with neither port
  on the turbo (and an Intercooler in its charge pipe), and twin turbos sharing an intake pipe. The first page says that
  bolting both ports straight on is only the shortest way.
- Fixed, **both Hi-flow pipes of an engine with every intake (or exhaust) opening blocked name the blocked side:** the pipe on
  the other side said intake and exhaust were even. A pipe that leaves its engine also no longer goes on showing the old
  reading.
- Fixed, **the Timing Tool times a big engine in a fraction of the time:** a 64-cylinder engine held the game for a couple of
  seconds, and about ten with split pins. It now takes about a quarter of a second, or one with split pins, and sets the same
  angles as before.
- Fixed, **blueprints keep the light or heavy connecting rod and the gasket fitted in an engine.** A blueprint recorded only the
  block state and the value-box dials, so a build from one put a standard rod in every cylinder and no gasket in any head, which
  changes drag, mass and seal with the wear mode on or off. A recording now notes each rod that is not standard and each gasket
  fitted (`rod` and `gasket` beside the dials; a plain engine's blueprint is unchanged), and a build fits them. A survival build pays for
  the light or heavy rod in place of the standard one, and for each gasket, as new parts only. Applying a blueprint to an
  engine already standing still leaves them alone.
- New, **Balanced Crank Throw** (a Crank Throw with a zinc ingot deployed on it): counterweights that cancel 30 percent of the
  speed ripple of the cylinders on it, scaled by the share of an engine's throws that have them, without the mass of a flywheel.
  It has 15 percent more inertia than a Crank Throw (a Heavy-Duty one has twice), a little more friction (0.0145 where the
  Heavy-Duty throw has 0.015) and counts as one throw towards torsional flex. It is best for a rough one or two cylinder engine
  with no flywheel: about 6.6 percent more rating than a Crank Throw on one cylinder at 64 RPM (the Heavy-Duty throw: 3.1) and
  1.7 at 256. It loses to the Crank Throw on a line of six to eight, to the Lightweight one on a short smooth engine with a
  flywheel and to the Heavy-Duty one on twelve. **The Heavy-Duty Crank Throw's one and two cylinder niche at 64 RPM moved to
  the Balanced one** (the author approved this on 2026-12-11): the Heavy-Duty throw's own numbers are unchanged, and it still
  beats the Crank Throw and the Lightweight one there; only its tooltip, Ponder line and listing stop naming that job.
  The engine's goggle ripple and its rated roughness both read the cut. Blueprints keep it, and it has a model whose outline and
  collision are the Crank Throw's.
- New, **Split Pin** (an iron ingot with an iron nugget above it makes two): right-click a Crank Throw (any of the four) and it has
  two pins, set apart by the throw's **Split Pin Angle**, a second value box in 5 degree steps (the throw angle's are 15) that
  shows only while a pin is fitted. The pins sit half the angle either side of the throw angle, and of the two cylinders on the
  throw the one whose bank is ahead rides the pin ahead and the other the pin behind; a throw with one cylinder, three or more,
  or two straight across from each other gets nothing from the pin. The throw is drawn as a hub with two half-length pins and
  the two rods lie side by side along the shaft, each over its own pin. Goggles on the throw say the pin is fitted and how far
  apart the pins are (and that it has no effect, when it has none), and goggles on a cylinder say which pin its rod rides. It is for a V
  whose banks are not the angle its cylinder count wants: a V-twin at any of 45, 60, 75 or 90 degrees, and a V4 or V6 at 60 or
  90, can all fire evenly (`SplitPinPlannerTest`; on one pin none of the V-twins can). The Timing Tool's smooth style picks the
  split angles together with the throws, cams and revolutions; the other styles leave them as built. Sneak with an empty hand
  to take a pin off the throw. Blueprints keep the pin (a block state of the throw) and the angle, and a turn or a mirror needs
  no change to the angle, as the pins sit either side of the throw angle. Nothing in the simulation changed: the pin only moves
  two rods' top dead centres, and `compat/` is untouched. An engine with no split pin plans and fires as before.
  Its own Ponder page, **Fitting a Split Pin**, opens first from the item: a 90 degree V-twin firing 270 and 450 degrees
  apart on one pin, the pin going on the throw, the Split Pin Angle's value box, and the same engine firing every 360 degrees. The item
  is drawn as the forged part: two steel half-pins set off from each other on a thin web.
- Fix, **an engine in a sealed compartment of Create: Deep Seas runs under water**: the engine read the sea outside the hull
  and stalled as submerged. It now asks the mod which compartments it holds dry, as it already did for dry spaces registered
  with Sable (Create: Atmospherics). A compartment the mod floods still stops the engine, and an intake or exhaust that opens
  outside the hull still counts as flooded. The mod only finds compartments on a submarine with one of its controller blocks.
- New, for addons (**API 1.5**, additive: a 1.4 addon loads and runs unchanged):
  - `EngineApi.crankAngle` and `crankDirection` give an addon's renderer the angle the mod draws a crankshaft block at, and its
    direction, so an addon engine's pistons move in step with the mod's own parts.
  - `EngineSourceProvider.fuelAt` and `TorqueSource.setFuelFeed`: an addon's source draws from the engine's fuel gallery or the
    fluid tank of a block it names, and learns which fuel it is and how much it really got.
  - `engine.sim.Chamber`: a source supplies only the shape of its chamber over a cycle of its own length (a two-stroke's 360
    degrees, two pistons in one bore) and gets the mod's gas, injection, ignition and burn, its fuels, boost and cold starts.
- **Changed, rough running costs less of the rating, and says why (the author approved moving these numbers):** the loss is now a
  smooth curve (`Roughness.knee`): no free zone and no corner, about 1% at 4% speed ripple (was nothing), half the 40% cap at 25%
  ripple, and within about 6 points of the old line from 10% to 30% ripple. Past about 60% ripple it costs a little less than
  before; it only reaches 40% at very large ripple (was a hard 40% at 44%). Existing engines near the old 4% line rate a hair lower.
  New option `power.smoothRoughness` (default on); turn it off for the 2.8 curve exactly. Sneaking with goggles on a crankshaft
  that is losing 2% or more now also names the likely cause (cylinders not firing, unevenly spaced firings, few cylinders, or an
  even engine too light) and what to change.
- Changed, example addon `opposed-piston-addon`: now built on all three (needs API 1.5): its source is only the shape of the
  bore, it burns from its tank through the fuel feed, and it burns any fuel in the data map that compression can light. Its
  numbers moved with it, because the mod's own burn replaced its hand-made one.
- Changed (Ponder text only), **the Ponder pages catch up with 2.8 and 2.9**: Packing a V Engine shows the Split Pin and its
  angle, and opens from the Split Pin. The Riveted, Louvred and Window casings open Cladding an Engine, as plain casing did.
  Pages now say that used oil can be burned off in a Flare Stack (the refinery page called the stack "for looks"), that
  methanol makes diesel as ethanol does, that a lit campfire or other heat warms a heat exchanger, that an Injector Assist fits
  a rotor housing, that a lever or pressure plate fits on a throttle, that Engine Temperature reads in the link's unit, that sneaking
  with goggles on a rough engine names the cause, that a Balanced throw flexes as a plain one, and that an engine runs in a
  sealed Create: Deep Seas compartment. Clearer wording: a diesel pilot shot moves from "nothing turning it" to "no spark" on
  Why Won't It Start?, and the camshaft, piston, rotor and radiator pages each lose a confusing sentence. New test
  `PonderIndexTest`: every item opens a Ponder page.
- Changed (Ponder scene only), **the Exhaust Heat Exchanger's page now shows pre-heating**: the engine stops and a lit Blaze
  Burner is set beside the exchanger while the page explains warming a cold engine.
- **Added, diesel runaway (wear mode only; with it off nothing changes):** a turbocharger worn past half on a diesel, or any engine
  without a spark plug, can lose an oil seal instead of failing outright (half as likely as a failure, on the same wear and boost).
  The engine then burns its own oil, from the sump first, as fuel that no governor, redstone rack or sensor meters, and runs away
  past its governor, trailing thick blue-black smoke with a higher whine. Stop it by starving it of air (a Throttle at its lowest
  idle stop with no signal, or a broken or blocked intake); it also stops when the oil runs out. Only a new turbocharger cures it;
  a broken-off turbo's item keeps the leak. Spark engines and rotors are never affected. The goggles on the turbo say so, and the
  wear Ponder page covers it. New: item component `seal_leak`, saved key `WearSealLeak` on turbochargers.
- **Added, used oil into the Flare Stack (existing builds are not affected):** a Flare Stack now takes used oil by pipe on its sides and
  foot (not its top; nothing else goes in and nothing can be drawn out), holds up to 1000 mB and burns it off at 50 mB a second, lit
  whether or not it stands on a column. The oil is simply gone, no engine oil comes back. While it burns the flame is bigger and the
  smoke thick and black. With Pollution of the Realms installed, burning used oil puts carbon and sulfur into the air above the stack
  (two times an engine's figures for the same oil, under the same area cap and the same off switch as an engine's outlet); under
  water, or with fluid on top, it releases none. A stack on a Condenser still burns the column's gas as before. New: block entity
  `flare_stack`, saved key `OilFlame` (and the tank's own) on it. Goggles on the stack say whether it is burning off Used Oil (and the
  50 mB a second) or has none to burn, with what it takes on sneak; the refinery page already says it.
- **Added, config for the transmission's gear ratios (existing builds are not affected):** `transmission.firstGearRatio` (12 by default)
  sets the ratio of first gear, with the thirteen forward gears spaced evenly down to the direct thirteenth, and `transmission.reverseRatio`
  (3 by default) sets reverse. The defaults are the ratios as they were, so nothing moves until you change them.
- **Added, a temperature unit setting (looks only):** the client setting `units.temperature` (`CELSIUS` by default, or `FAHRENHEIT`)
  changes the unit of the temperatures goggles show on an engine, a cylinder's charge and ignition temperatures, the intake air,
  the Black Box's warmth and replay figures, and the fuel pre-ignition lines in the recipe viewers. Nothing changes for anyone who
  leaves it alone. The Ponder text, the API and saved data stay in Celsius; a Display Link has its own choice (next entry).
- **Added, a unit choice on the Display Link's Engine Temperature source (looks only):** a second scroll input, °C or °F, beside the Number / Progress Bar
  choice. Every link made before keeps reading Celsius (the saved key `TemperatureUnit` is absent, which reads as Celsius). The progress bar is unchanged.
- **Added, subtitles for the mod's sounds (looks only):** with Subtitles on in Accessibility settings, every sound the mod makes now
  shows a caption, such as "Engine catches", "Starter whirs", "Turbo whistles" or "Gasket blows". Sounds themselves are unchanged.
- **Changed, `power.rpmScale` goes up to 12 (existing builds are not affected):** the top of the range was 8. Values from 0.25 to 8
  behave as before, and the alternator and supercharger gearing saved in a world now keeps scales up to 12 too. Create's
  `maxRotationSpeed` still has to be raised to match (3072 for 12 from the default 256).
- **Changed, throttle response (existing builds are affected):** for 3 seconds after a throttle, fuel rack or governor signal
  changes, an engine now sends its shaft a new speed every quarter second instead of every half second, on a network of up to
  100 blocks. On the one-cylinder test engine the shaft started to climb 13 ticks after a fuel rack or Throttle Body change,
  where it took 21 and 41; a governor answers as before. A running engine's own speed changes no longer count towards
  Create's overspeed flicker limit (a real start or stop, or a shift, still does), so lines whose blocks used to sit near it
  no longer wait on it. Engines do not climb faster, and their torque, stress capacity and steady speed are unchanged.
- **Changed, throttle response on evenly firing engines (existing builds are affected):** in those 3 seconds the speed sent to
  the shaft is averaged over the shortest part of the cycle that still smooths out the crank's pulses (half a cycle on an even
  twin, a quarter on an even four), not always the whole cycle, so it follows the crank sooner. An even twin built on the test
  engine answered a fuel rack in 20 ticks where it took 23; on a simulated even four the shown speed trailed the crank by 2
  ticks where it trailed by 9. Single-cylinder engines, uneven firing orders and engines with a dead cylinder keep the whole
  cycle and answer as before. Torque, stress capacity and steady speed are unchanged.
- **Changed, hot exhaust glow (looks only):** the glow on an exhaust run hotter than its pipes take now fades in over 3
  seconds instead of appearing at once, and fades out over the same time when the run cools instead of going out at once. A
  pipe already hot when you come across it shows its full glow. The glow is no longer drawn more than 192 blocks away.
- New, **the Torque-Sensing Differential**: the Differential with a bias that follows the loads instead of a
  dial, as a Torsen gear set does. It has a dark casing and its own train of two long side gears with a pair of long element gears above and
  below them. While the heavier side's load is within the bias ratio of the lighter side's, the sides
  turn together, locked; past it the bias falls as the ratio over the load ratio, so a side that loses its grip is let go
  smoothly and never in a step. A side with no load at all is let go fully, like an open differential. The dial is the bias
  ratio, 1.5:1 to 5:1 (default 3:1). A wheel hanging in the air is past any ratio, so a torque-sensing differential helps a
  wheel that loses some grip, not one lifted off the ground: that is the redstone lock's job, which works as on the
  Differential, as do the comparator, the faces and the Offroad brake. Goggles show the ratio and the sensed bias. Crafted
  from a Differential, a precision mechanism, two large cogwheels and a shaft.
- New, **the Center Differential**, the transfer case of an all-wheel drive: drive goes in **on top** and
  leaves to the **front and rear**, on opposite faces (a wrench on either swaps which is the front). Inside is a planetary
  set you can see, driving a bevel pair to each end. Its dial is the **torque split**, 30 to 70% to the front (default 50);
  the output given more turns faster on equal loads. A **viscous coupling** locks it, harder the faster front and rear
  differ: nothing while they turn together, little in a corner, up to 75% when one end has no load at all, so it never
  goes dead with a wheel off the ground. A redstone signal locks it fully, and the comparator, Offroad brake and Display
  Link sources work as on the Differential. Put a Differential on each output for the two axles. Crafted from a
  Differential, a brass sheet, two cogwheels and a shaft.
- New, **Display Link sources on the differentials with two outputs:** the slip between the sides (a percentage or a bar)
  and each side's speed in RPM.
- New, **Summing Differential upgrades** (all default to how it behaved in 2.8): a **torque dial**, 30 to 70% to engine A
  (the negative side), so a big engine takes 70% and a helper 30% (the output then carries the least of each engine's
  capacity over its share, and turns at the mean of the speeds weighted the same way); an **overrun clutch** option that drops
  an engine falling below 60% of the other's speed (picked up again above 75%), so the output turns at the running engine's
  speed with its capacity alone, instead of halving; goggles that list each engine's speed, its share of the output and
  whether it is dropped; and Display Link sources for each engine's share.
- Fixed, **differentials under load:** a side spun up past the input no longer breaks a block when the input revs (it is held
  to Create's RPM limit as it turns); an output geared back to the input is held locked, and a removed loop unties; a loop
  built while stopped is not broken on restart; a Display Link reads 0 for the speed of a side nothing passes to. A Summing
  Differential's loads are dropped when it stops loading the crank, two on one engine add up, and they are not counted twice
  after a reload.
- Changed (looks only), **the differentials' casings:** flanges are thinner and sit further in, so each shaft stands clear of
  the casing and visibly plugs into it (the outline is unchanged).
- Changed (sound only), **the supercharger whine** has a wider pitch range that climbs with its shaft and surges with boost.
- Fixed, **writing a blueprint as a schematic never overwrites one:** with all 999 copy names taken it now refuses.
- New, experimental, **a Forge 1.20.1 build**, released as a beta (Create 6.0.8 or newer; the same jar runs on NeoForge 1.20.1) is made from the same source. It
  passes the GameTests and client checks and has been played by hand by the author and QA testers. It has no integration with Create Aeronautics
  and Sable, Create: Pocket Sized, Deep Seas, Atmospherics, Electro Energetics, Petrochem or Power Grid, none of which
  has a 1.20.1 Forge build we found. ([PORTS.md](PORTS.md) lists what differs).
- Tested, **Create: Cold Sweat 1.1.2** with Cold Sweat 2.4.5: an engine runs beside it and neither mod loses or gains
  recipes. Engines do not warm players.
- Changed (existing builds can differ very slightly, approved by the author), **the same numbers on every computer:** the
  simulation's powers, logarithms and sines no longer differ in the last digit between CPUs. Some builds with three
  turbochargers rate slightly differently from 96 RPM up, mostly by under 1%, and the high pressure plate class moved by
  about 0.2%.
- For pack makers and addons, **new names in 2.9** (nothing renamed or removed). Blocks and block entities
  `balanced_crank_throw` (block only), `torsen_differential`, `center_differential` and `flare_stack` (block entity only);
  item `split_pin`; item component `seal_leak`; block properties `split_pin` (Crank Throw) and `flipped` (Center
  Differential); Display Link sources `differential_slip`, `differential_speed_a`, `differential_speed_b`,
  `summing_share_a` and `summing_share_b`; saved keys `SoundFaults`, `OilFlame`, `Assist` (rotor housing), `Sensed`,
  `Coupled`, `Dropped`, `ShareA`, `ShareB` and `WearSealLeak`.

## Changelog for 2.8.1

- Fix, **a crash in the sound engine that 2.8.0 still had** (`ConcurrentModificationException` in `SoundEngine.tickNonPaused`,
  seen beside Sable and Create Aeronautics, with no Create Engines line in the crash report): the sound engine loops over its
  list of ticking sounds and calls each one's tick, and a ticking sound added to that list from inside one of those ticks
  stopped the loop and closed the game. 2.8.0 held back the ticking sounds that were played that way, but not one that reached the
  list some other way, which another mod can do. The same crash could also come from a delayed sound that starts another when it
  ticks, or from a sound listener that changes the listeners while a sound starts. The sound engine's lists of ticking sounds,
  queued sounds, queued ticking sounds and listeners can now be changed while they are walked, so a sound added or removed
  mid-walk takes effect on the next tick instead of crashing. Nothing about how any sound plays changes.

## Changelog for 2.8.0

- New, **Russian, Simplified Chinese and Turkish**: every line of the mod (names, goggles, tooltips, advancements and the Ponder pages)
  is translated, with Create's own words for shared terms. They are machine translated and then checked line by line, not yet read by
  native speakers, so a few lines may read oddly: corrections are welcome (see docs/TRANSLATING.md).
  English is unchanged and no ID or key moved.
- Change (existing builds can be affected, approved by the author), **Auto no longer climbs on a timer alone**: an Auto Transmission used to step up a
  gear every second and a half while the next gear still looked light enough, whether or not the engine had finished answering the
  last shift. It now also waits until the engine's speed has stopped changing (within 2 percent between two looks, every half
  second) before it climbs. Which gear it settles in, its three shift profiles and every downshift are as they were: a downshift never waits.
- New, **each fuel's fire has its own look**: where an engine's fire leaves the pipe (a lick of flame, a backfire) gasoline and naphtha burn
  the usual orange, ethanol a pale blue root under yellow with few sparks, methanol a faint violet-blue that barely lights what is
  around it, with almost no sparks or smoke, diesel, plant oil and biodiesel a deep orange going to red with a sooty tail, and kerosene a
  bright yellow-white. Another mod's fuel burns like the built-in fuel it resembles. An engine whose fuel is not known looks as it did.
- New, **biodiesel from methanol too**: 250 mB of plant oil, 20 mB of methanol and bone meal in a heated basin make the same 300 mB of
  diesel and 50 mB of glycerin as the ethanol recipe (which takes 17 mB). Methanol is no longer only for burning.
- Change (existing builds can be affected, approved by the author), **methanol burns cool**: 15 percent less of its burn heat leaves
  through the exhaust, so a methanol engine runs a little cooler and a turbo on it spools a little more slowly (peak power on one turbo
  about half a percent lower; unboosted, none), and in the wear mode a head gasket on methanol wears 15 percent faster, as methanol is
  corrosive. Ethanol and every other fuel are as they were. It gives ethanol the hotter exhaust, the better fuel to drive a turbine or
  recover heat from, and methanol the cooler block and the higher pre-ignition limit.
- Fix, **refining column sections and catalyst sections broke into oil-coloured particles** (an oak-log brown): the tint that lights
  a column's sight windows was also applied to its break particles. Only the windows take it now, so a section breaks into its own
  plate. The lit windows are the same colour as before.
- Fix, **clouds painting over exhaust smoke**: the mod's smoke, steam and air puffs now hide the clouds behind them as vanilla
  smoke does, in place of the clouds showing through in patches. A flame at the pipe mouth still shows over the puffs.
- Change (existing builds can be affected, approved by the author), **a lit campfire, fire, lava or magma block counts as a heat
  source for an exhaust heat exchanger and a battery**, as Create already counts them for a boiler or basin: each warms at
  smouldering, the lowest level, where only a blaze burner did before. An engine whose exchanger sits against one now preheats, and a
  cold battery beside one gives some capacity back. An unlit campfire still gives none. With Create: Low-Heated, which has a basin ignore
  them, they still warm the exchanger and battery, and its lit Basic Burner warms them too.
- Fix, **a crash when a sound starts during another sound's tick** (a ConcurrentModificationException in `SoundEngine.tickNonPaused`,
  reported on 2.7.1 with Sable and Aeronautics): a ticking sound played while the sound engine walks its list of them is now held for
  the engine's next tick instead of joining the list mid-walk, whichever mod starts it.
- Fix, **the throttle's two dials were hard to hit with the cursor**: they floated on the block's face, four sixteenths off the
  throttle's outline, so a cursor on the outline fell just outside both. They now sit on the housing itself (the idle dial a little
  lower, so the two never overlap). Their values and what they do are unchanged.
- New, **levers, buttons and pressure plates can be placed on a throttle**: every face of the throttle now holds one, so a
  lever on its side or a plate on top works as the pedal the throttle already reads. The throttle's outline and collision are
  unchanged, and nothing existing moves.
- Change (existing builds sound different), **engines sound livelier and more distinct**: each firing now drifts in strength over
  a few tenths of a second, so a smooth multi-cylinder engine held at one speed breathes instead of holding one level (slow
  engines, which already varied, keep a tenth of it); the thump of a fast engine gains its octave so small speakers play it; and
  the single, twin, three, four, five, six and eight each have their tone pushed further from the others'.
- Change (existing builds can be affected, approved by the author), **methanol takes about six times the logs**: a log now covers
  40 mB of water in a refining column (was 250) and makes 10 mB with 250 mB of water in a basin (was 60). The column still gives
  264 mB from 1000 mB of water, now with about 25 logs in place of 4. Before, a bucket of methanol cost less than half a bucket of
  ethanol (a log is cheap with a tree farm) and methanol matched or beat it on power as well, so there was no reason to burn
  ethanol. A bucket now costs a little over what ethanol's does, and ethanol is still the one that burns less to the second.
  Engines, their ratings and methanol's figures do not change, and methanol already in tanks or buckets is as it was.
- Fix (existing builds are affected, looks only), **nitre solution is pale yellow and wood liquor is see-through**: nitre solution
  shipped pale blue though this changelog called it pale yellow, and is now pale yellow in the world, tanks and a column's sight windows.
  Wood liquor was an opaque blood red and is now a thin, translucent tea-amber. Both buckets showed white and are now drawn in their fluid's
  colour (every bucket the mod adds now gets its colour, so a new one cannot be missed). No ID or number changes. Not seen in game.
- New, **JEI and EMI show what a refining route needs besides fluids**: a route that compresses a gas or needs a catalyst bed shows the Compression
  Condenser and the Catalyst Section as catalyst slots (not used up) and a "Needs" line. Seen in neither viewer running.
- New, **methanol by synthesis, a longer and cheaper-in-logs way to make it**: six logs (and no water) in a superheated basin are
  dry-distilled into 500 mB of **Wood Liquor** (a new inert fluid with a bucket) and a charcoal. A refining column on a Seething base
  turns 1000 mB of liquor into 280 mB of methanol at half speed, but only with a turning Compression Condenser against it and a
  **Catalyst Section** in its body. The Catalyst Section is a Column Section packed with copper-zinc catalyst (a Column Section,
  two copper sheets and two zinc ingots), and it stacks and glows like any section. In the wear mode it wears as feed passes through
  (three steps, 16,000 mB of feed to a step), a spent one stops the route ("no working Catalyst Section" on the goggles), and a
  zinc ingot packed in by hand takes a step off. A bucket costs about 65 in the balance sweep, over ethanol's 53, with the heat,
  the condenser's load and the zinc that keeps the section counted (the section's own crafting is not). The old water-and-logs recipes stay as they were, the crude way, at about 72.
  The section's plate shows its wear (fresh copper, darkened, verdigris, then a spent grey), and a Ponder page, "Making Methanol the Long
  Way", opens from the Catalyst Section and the Wood Liquor and Methanol buckets. New refining-recipe field `bed` (default false). Not seen in game.
- Change (existing builds can be affected, approved by the author), **a turbo's wastegate reads the charge, and stacked turbos
  have a ceiling**: each turbocharger's wastegate now holds the boost the cylinders get from every turbo on them, as a real one
  reads the manifold, not its own wheel's boost, so turbos stacked in series hold the highest limit set on any of them, and
  together they never give the cylinders more than 2.5 bar, what one turbo reaches at most. Before, every stage's ratio
  multiplied: two turbos at 0.6 bar gave 1.56 bar, four reached 49 bar on one cylinder, and eight 193 bar, which drove the
  pistons on the pressure alone and rated a twelve-cylinder diesel at about 89 million SU. A single turbo, a bank side by side
  and a turbo with a supercharger run as before. Stacked builds now give about one turbo's boost at the strongest limit set,
  sooner: three-stage builds' peak torque moved between 24 percent lower and 31 percent higher (median 2 percent lower; crude
  stacks that choked on their own back-pressure gain). For more boost than 0.6 bar, raise the limit on the turbo.
- Change (existing builds can be affected, approved by the author), **plain shafts and cogwheels geared to the crank one to
  one are part of the engine**: a Create Flywheel, Cast Flywheel, Dual-Mass Flywheel or a pack's own flywheel on a Create
  shaft or cogwheel (bare or encased) that turns at exactly the crank's speed, either way, now adds its mass, and an alternator
  touching one of those shafts, cogwheels or flywheels is one of the engine's and charges its batteries. Before, a flywheel
  counted only on the crank's own axis through plain shafts, and an alternator only touching the crank, a head or a flywheel.
  A gearbox, chain drive, belt, clutch or a large-to-small gear change ends the driveline, and a starter still has to sit on the
  crankshaft itself. An existing build with a flywheel or alternator geared to its crank one to one gains that mass or
  alternator when the world loads.
- Change (existing builds can be affected, approved by the author), **a dry engine lends capacity only while it coasts**: a
  turning engine with no torque of its own (dry or stalled) still carries its line when nothing else turns it, so a coasting
  engine's line is not overstressed when its drive lets go, but while a motor, a wheel, a starter or another firing engine
  turns it, it now offers its network nothing. Before, it lent up to twice the stress its network asked of it with no fuel
  behind it, so one weak source with a dry engine on it could carry almost any load. A build that leaned on that now reads
  overstressed until a real source carries the load.
- Change (looks only), **frost on tanks and pipes holding liquid nitrous oxide is redrawn**: a cold, see-through film of
  rime that builds up from the bottom, with fine ice crystals where it is thick, instead of a white film with a twinkling
  layer. It fades smoothly above a tank's liquid, and each block's frost is laid differently, so a long pipe does not
  repeat. Shader packs now light and shadow it like the metal under it (one drew the old frost nearly solid white), and it
  has normal and specular maps for packs that read them. How fast it builds and melts, and where it reaches on a tank, are
  unchanged.
- Change (looks only, asked for by the author 2026-12-04), **liquid nitrous oxide boils in tanks**: small see-through 3D
  bubbles start on the floor of a Create fluid tank that holds it, rise with a little wobble, swell, and pop at the
  surface, seen through the tank's window. More liquid and a wider tank make more bubbles (at most 40 a tank, and at most
  the 12 nearest tanks are drawn). Looks only; a tank with another fluid, or no window, shows none.
- Change (looks only, asked for by the author 2026-12-04), **exhaust leaves the pipe at real speed, and air drawn into an
  intake is drawn as faint streaks**: exhaust puffs now leave at about 3 m/s at idle to 15 m/s flat out (before, 1 to 3 m/s) and are bigger
  and the air outside stops them within a block or two, a lone puff sooner than the steady jet of an engine firing many
  times a second, before they drift and rise as smoke. The air at an intake is no longer pale glowing blobs that swirled in
  but thin grey streaks from all round the front of the mouth, creeping in from a block out and rushing in over the last
  stretch. They are lit like the world around them, so they do not glow at night, and shader packs draw them like any
  other particle. Nothing an engine does changes.
- Change (looks only, asked for by the author 2026-12-04), **the Supercharger and Variable-Drive Supercharger are
  redrawn**: each is now a casing frame, andesite or brass, with a square window on every side where the rotor shows
  turning, in place of a banded box with pipe flanges and corner studs. The variable's drive is a copper drum set into its
  top. Their selection outline is now the whole block. Intake pipes join the same faces, and nothing an engine makes or
  does changes. A resource pack that retextured the old models will look wrong on the new shapes.
- Change (looks only, asked for by the author 2026-12-04), **the Reboiler, Column Section, Condenser and Flare Stack are
  redrawn**: still riveted plate and steel bands, but simpler, and built to read as one tower when stacked wide: the bands
  and plate run across every block, the ports are flat plates, the Condenser has a finned copper jacket with one flat lid,
  and the Flare Stack is a thicker stack with a wider cup whose flame is now particles only. Nothing a column makes or
  does changes. A resource pack that retextured the old models will look wrong on the new shapes.
- Change (looks only, asked for by the author 2026-12-04), **the Timing Tool and Bank Builder are redrawn** in the slim
  style of Create's own tools: the Timing Tool is a ratchet (a brass head with a steel socket on a dark handle) and is held
  like Create's Wrench, and the Bank Builder is a clipboard with the bank's blueprint on it, held face on. What they do is
  unchanged. A resource pack that retextured the old models will look wrong on the new shapes.
- New, **the Maker's Plate can be dyed**: a dye colours the face, a dye used while sneaking colours the rim, and a bucket of
  water washes both back to brass. A glow ink sac makes the text glow and an ink sac puts it out. The text is picked to
  stand out on the paint. A stamped plate now also shows its peak torque, taking turns with peak power every three seconds.
  A plate with no paint looks and saves as before.
- New, **the Maker's Plate has a class**: a stamped plate shows a rating from 100 to 999 and a class from it, worst to best
  D, C, B, A, S1, S2 and X, scored from its peak power and peak torque. One crude cylinder on plant oil rates 100, and a
  32-cylinder precision gasoline engine with two turbos and an intercooler rates 999, which is X. The class is on the plate,
  in goggles, on the Blueprint sheet and on a framed blueprint. `power.rpmScale` does not move it. Plates stamped before get
  one without being stamped again.
- New, **a Maker's Plate notices a changed engine**: when the engine it is on has been changed since it was stamped (a part
  swapped, a cylinder added, another fuel, a dial turned) so that its peak power or torque moves by more than 2%, the
  figures and class fade and goggles say the stamp is out of date, until it is stamped again. Wear never counts, nor do heat,
  oil, the air or a flat battery: the plate compares the engine as built and as new. While a plate is on an engine, the
  engine measures that as-new curve as well, only when it is built differently and on ticks its own rating is not being
  measured, so an engine with no plate does no more work than before.
- New, **Maker's Plates join into bigger plates**, as framed blueprints do: plates side by side on the same face, making a
  full rectangle up to 8 by 8, become one plate with no rims or bolts between them. The first part with a name or a stamp,
  reading from the top left, shows across all of it, its lettering larger on a plate two or more high; stamping any part
  stamps that one, a dye, glow ink or water on any part finishes every part, and goggles on any part read it. An L or a
  gap leaves each plate on its own. Plates already side by side in a world join when it loads. The outline of a joined
  plate runs out to the edges it joins on; a plate on its own keeps its outline.
- Changed, **dyed Maker's Plates join seamlessly**: the dye sits on a seamless tile, a plate added to a dyed one takes its
  dye, and the lettering picks dark or pale by contrast with the dye.
- Changed, **the Maker's Plate is easier to read**: its face is a paler brushed brass with near-black lettering, and the
  face and rim no longer show a line where the parts of a joined plate meet. A plate with a name now also shows who built
  it ("Built by" under the name), above its figures and class.
- Changed, **goggle readouts are shorter**: the long explanations move behind sneaking. A rotor's compression and make are one
  short name (the item tooltip says what they do), the Injector Assist and Ignition Coil lines are a few words with their
  explanation on the sneak hint, the Flywheel and Dual-Mass lines are shorter, and the one thing to look at on a rough engine
  shows when you sneak (a failing engine still says it at once). A readout still taller than the screen is drawn smaller.
- Fixed, **a Dual-Mass Flywheel's resonance follows the Speed Scale setting** in what you see: the engine holds it at the same
  point of its own speed range whatever `power.rpmScale` is, so its shaft passes it that many times faster; goggles on a flywheel
  and the twist of its secondary disc used the unscaled figure and now show it in shaft RPM. Nothing in a simulation moves.
- Changed, **a crowd of engines is quieter** (sound bench, 2026-12-05): the sound bench measured sixteen engines 6.4 to 7.7 dB louder than one against a limit of 6, as the engines' notes grew fuller in 2.8. All the engines in earshot together are now at most about 1.6 dB louder than the loudest alone (4 dB before), and two engines, not three, are mixed into the shared voice past the three that each have a note, which also costs the sound thread less. One engine, two or three alone sound as before.
- New, **an Injector Assist fits a rotor housing's injector**, as it does a head's: the same bonus on each chamber's shot, the same
  battery draw, and goggles line and hints. Housings and engines without one run as before. (The housing's model shows no can: the assist is kept in the block entity, not the block state, so the housing's memory use stays as it was.)
- Changed, **a differential holds back an Offroad wheel that is in the air**: a wheel mount with nothing under its wheel asks
  nothing, but its shaft reported a grounded wheel's stress, so a spinning wheel in the air and one gripping the ground looked
  alike and both sides stayed at 100%. An airborne mount now counts as sixteen times the load it asks, and never less than a fixed heavy load (256 per RPM), because an airborne mount can report no more than a grounded one: it creeps and the speed goes to the
  wheel that grips. It reads the wheels every fifth of a second and holds a landed wheel as airborne for half a second, so the sides follow a wheel leaving or touching the ground quickly. Only wheel mounts of Create Aeronautics' Offroad are read, by name, so nothing changes without it.
- New, **goggles say when the injector is what runs an engine lean**: where they used to suggest more metering, a cylinder
  or rotor housing whose MAF Sensor asked for more fuel than the injector passes (by 5% or more, as hard boost does) now
  names what would pass more: a Precision Injector, an Injector Assist, charge for an assist that has none, or, with all of
  them working, less boost. A head without a MAF Sensor that runs lean at its top metering is told that a MAF Sensor lets
  those parts pass more. Only what goggles say changes; no engine runs differently.
- New, **Hi-flow Intake and Exhaust Manifolds**: wider pipes that drop in where an Intake or Exhaust Manifold was and join
  the same heads, pipes and openings. A wide run lets a cylinder fill further at high speed, and its slower air rams a
  little less in when slow. On a V8 with both sides wide all through: 3.6% less torque at 16 RPM, even at about 64 RPM,
  6% more at 128 and 24% more at 256. One side alone gains less (the intake alone about 10% at 256), since the other side
  then holds the engine back. A run partly wide breathes by its share of wide pipe and by where it is: a wide body behind
  a standard mouth (the pipes against the opening) is a restrictive inlet, with some of the gain; a wide mouth on a
  standard body is a flared mouth (a velocity stack, or a megaphone on an exhaust), with a smaller gain and nothing lost
  when slow. Throttles, sensors and other fittings on a run do not count either way. Goggles on a Hi-flow pipe show the
  run's gain, its loss when slow, which side holds the cylinders back, and on an exhaust how hot the run is. The wide
  exhaust rings deeper, and the intake roar from a wide mouth is fuller and lower. Made by sequenced assembly from the
  standard manifold: a Brass Sheet deployed on, pressed, then polished with Sand Paper; the exhaust is then coated with
  50 mB of lava. More air needs more fuel: where goggles name the injector, fit an Injector Assist or a MAF Sensor.
- New, in progress, **the Differential**: a gearbox with no straight output. Drive goes in at its single shaft and out of
  the two faces either side, both turning the same way, each at its own share of the input. Open, both sides get the same
  torque, so a side that loses its load spins up to twice the input and the loaded one creeps; a dial from 0 to 100% blends
  that towards locked, and any redstone signal locks it. A comparator reads how far the sides would differ unlocked (0 for
  none, 15 for a gap of a whole input speed), so one wired back into the lock, through a repeater or subtractor to set the
  threshold, makes an automatic locking differential that holds steady. The Ponder page now walks through all of this. Outputs geared back round to each other keep it locked. Driven through a side, it
  passes nothing. With Create Aeronautics' Offroad wheels on its outputs, a wheel mount whose brake has a redstone signal
  above it counts as extra load on its side (a full signal adds about what a mechanical press asks), so braking the left
  wheels slows the left side and sends the speed to the right, as a steering differential does. Crafted from a brass casing,
  a large cogwheel, two cogwheels, two brass sheets and a shaft.
- New, in progress, **the Summing Differential**: two engines onto one load without making them one engine. Put the end of
  a crankshaft, or of any other shaft, against each of its two side faces (a plain shaft gives its speed and what its network can spare, but takes no load back; a shaft end shows in the socket); its single shaft is the output. The output turns at the mean of the two
  engines' speeds and each engine carries half the output's torque, so each keeps its own simulation, throttle and governor
  (a diesel and a spark engine, or a big one and a small helper, can share a load). It offers twice what the weaker engine
  can carry, so a weak engine caps it; one engine stopped gives half the other's speed. Its side faces carry no shaft, so
  the engines stay in networks of their own. It has no redstone of its own; the page says so. Crafted from a Differential, a precision mechanism, a brass casing and two shafts.
- Change (looks only, approved by the author 2026-12-04), **an exhaust run hotter than its pipes take glows faintly along
  its flanges and wrapping**: when the exhaust heat on a run passes 4 heat units a second for each head it serves (a naturally
  aspirated cylinder at speed makes about 3, so mostly boosted, nitrous or hot-fuel engines), its Exhaust Manifolds glow
  dimly red, an ember rim on each flange and one band on the wrapped pipe behind it, until it cools below 85% of that. A Hi-flow Exhaust Manifold takes half as much again. Nothing an
  engine makes or does changes. The Exhaust Manifold block gains a `hot` blockstate property; an old world reads it as
  not glowing.
- Fix (existing builds can be affected, approved by the author 2026-12-03), **gearboxes, transmissions and shafts no longer break from Create's flicker limit** in a line that is stopped by more
  than one thing, such as two transmissions in a row or a transmission shifting behind a revving engine.
  Each new engine speed stops and starts the whole line, which by itself only just drained; anything on top climbed until
  Create broke a block. A new engine speed, and a transmission's shift, now waits while any block of the network is close to
  the limit (before, a shift looked only at the blocks beside its own box). A line where that happens answers a throttle or
  a shift a little later; any other line is answered as before.

## Changelog for 2.7.1

- Fix, **a crash in the sound engine** (`ConcurrentModificationException` in `SoundEngine.tickNonPaused`): the shared voice
  that plays the farther engines could start a fresh copy of itself from inside its own sound tick, which changed the sound
  engine's list of ticking sounds while it was being walked. It was likeliest with a short render distance, where no
  running engine is ticking to start the voice first. It now waits for the start of the sound engine's next tick.
- Fix, **engines no longer fall silent after a stutter**: a hitch longer than a fifth of a second (a garbage collection, a
  burst of chunk loading, a busy computer) ran every engine note dry, and the game took a dry note for a finished one, so
  all the engines went quiet together and came back a second or more later; a game that stuttered every second or so
  kept them quiet most of the time. A note that runs dry now plays on as soon as the game is back. Other sounds are
  untouched.

## Changelog for 2.7.0

- Change (existing builds are affected, looks only), **each fuel, oil and coolant has a fluid sprite of its own**: gasoline, diesel, kerosene, methanol, ethanol, plant oil,
  engine oil, used oil and coolant no longer share two greyscale sprites tinted in different colours. Gasoline ripples fast with flaring glints, diesel runs in slow bands with a
  sheen across it, kerosene in long smooth waves, methanol in rising wisps, ethanol in a slow web of light, plant oil is thick with
  impurities drifting in it, engine oil is glossy with a sheen gliding over it, used oil is gritty sludge, and coolant is a lively current with
  bubbles rising in it. Tanks, buckets and flowing fluid show them; colours, IDs and every number are unchanged. Glycerin, sugar mash
  and nitre solution keep the shared sprites.
- Change (existing builds are affected, creative tab only), **the creative tab is grouped by use**: engine blocks (crank, cylinders,
  heads, cams, flywheels), parts fitted into them (pistons, rods, rotors, gaskets, plugs, injectors), casings, intake and forced
  induction, exhaust and engine brakes, cooling and oil, control and instruments, batteries, fuel (containers, refinery, buckets),
  then Blueprints and service kits. It was in the order the items were registered. No ID, recipe or saved data changes.
- Change (Ponder text only), **the Ponder pages are reworked to cover everything their items do, in shorter steps**: every text
  box now fits in 250 characters and stays up long enough to read (the longest said 474 characters in under ten seconds), and a page
  that sends you elsewhere names the page ("see Choosing a Fuel"). Added where the page left them out: the alternator's 25 to 100%
  rate panel; a battery bank's FE for other mods, its Threshold Switch reading and its wear; the Timing Tool's tune mode; the Bank
  Builder building from a Blueprint, and its layout cycle explained; the Dynamometer comparing a run with the last; the Engine
  Horsepower, Smoothness and Wear readouts; Light and Heavy Crank Throws; Light and Heavy Connecting Rods; the plain and Forged
  Piston and every rotor; casing styles, cladding, dye and washing; soot's uses (dyes, coal, gunpowder); pouring a Jerry Can; every
  refining catalyst; plant oil from sunflowers, cocoa and kelp; Engine Oil from magma cream, clay and other mods' lubricants; the
  Creative Service Kit; a Blaze Burner preheating a cold engine through a Heat Exchanger; and stopping a rotary with the Exhaust
  Brake. Fixed where a page was wrong: the basin page's ethanol and used-oil recipes (the sugar and the clay go in the heated
  recipes, and over superheat they must be left out), biodiesel (it comes from other mods), soot (it is crafted into dye, not
  ground), the readouts page (Battery Charge reads a battery, not the crankshaft) and the thin-air step (with Sable it follows
  Sable's air pressure). The Spark page is now about spark plugs, batteries and the alternator, with Fuel Metering left to its
  own page; the Radiator page is now Engine Temperature and the Radiator, and the Sump and coolant bucket open it too.

- Change (existing builds are affected, display only), **horsepower readouts are recalibrated**: one horsepower is now 350 SU
  where it was 1,140, so every engine reads about 3.3 times the hp it did (goggles, Display Link, Dynamometer, Maker's Plate and
  Blueprint). It is scaled to real engines at half a litre a cylinder: a precision twin-turbo diesel V6 (3.0 L) reads about 350 hp
  where it read 110, and a boosted methanol W24 (12 L) about 2,800. Nothing an engine delivers changes, only the number shown.
  The Stampede advancement keeps its place: it asks for 1,600 hp (560,000 SU) where it asked for 500 hp (570,000 SU).
- Fix (existing builds are affected), **a starter looped onto its own engine's crank no longer runs away**: with a spark engine
  and a charged battery bank, a Starter geared back onto the crank turned the engine for ever, and the stress on the line climbed
  without end (tens of digits in a long run). The engine counted its own starter's drag as a load, so the drag asked for more
  effort, which was a bigger load again. It no longer does, and the stress holds at the starter's own drag.
- Fix (existing builds are affected), **a dry or stalled engine that something else turns lends the right amount of capacity**:
  it was lent as a stress where a network reads a capacity per RPM, so it came out as many times too big as the engine turned
  RPM. It is now twice what the network asks for.
- Fix (existing builds are affected), **a starter with nothing on its input stops on a flat bank**: it drew less and less as
  the bank ran down but never stopped. Under 1% of the bank's charge it no longer turns the engine over. A weak bank (under 10%)
  still cranks.
- Change (existing builds are affected), **a blueprint build is refused while a mob or another player stands where a solid block
  would go**, naming the place, as for any block you lay by hand. It used to wall them in. You do not count, and an item on the
  ground does not.
- Change (existing builds are affected), **a blueprint's name and builder lose section signs, invisible and direction-changing
  characters** when read (a pasted name could dress up as a game message). Letters of every script and emoji stay.
- Change (existing builds are affected), **one blueprint import a second for each player**: a flood of pastes from a client was
  answered in full each time, a full check and re-pack on the server thread. Pasting by hand never notices.
- Fix, **writing a blueprint as a schematic** refuses a player name that is not a plain folder name (a server that lets in names
  on its own authority could have one with a slash, which picked the folder).
- Fix, **the paste box says when the text is too long** instead of cutting it short (so it read as damaged), and no longer
  sends a long non-English paste that is over the connection's byte limit, which got the player disconnected.
- Fix, **the Bank Builder's outline preview** draws the 1,500 cells nearest the crankshaft on a huge blueprint, as it was
  documented to (it drew the first 1,500 by height).
- Change (existing builds are affected, sound only), **the starter sounds like a car's turning over**: every compression stroke
  of the engine it cranks drags the motor, so its whine sags and strains in time with the engine's own cylinders and speed, deeper
  on a diesel, with a buzz and a chuff of air at the top of each stroke so the rhythm is heard on any speaker at the slow speed
  a starter turns, not only the whir. The pinion is heard clunking in as it takes hold and clacking out as it lets go, with the
  motor winding down.
- Faster, no change in what is shown: recording a big engine, applying a blueprint to a different engine, and the drawing on the
  drafting sheet and in a Framed Blueprint (only the top block of each column is painted, and the box is measured once).
- New, **nitrous oxide**: a short, strong burst of power for any engine. Make soot and bone meal and rotten flesh into Compost
  Cakes (2 soot, 1 bone meal, 1 rotten flesh in a basin make 2), wash a cake in a fan for Nitre (2, and a quarter of a chance of a
  third), make Nitre Solution from 4 nitre and a bucket of water, and refine it in a column over a heated base (half speed, no
  catalyst) with a Compression Condenser turning against the column, which puts 4 SU per RPM on its shaft only while it works.
  The column's sight windows glow the solution's pale yellow and the liquid's pale blue.
  1000 mB of solution makes 250 mB of Liquid Nitrous Oxide, so a bucket of it is 16 nitre. Pipe the liquid into the side of a
  Nitrous Vaporiser set in an intake run and switch it on with redstone: every cylinder on that intake draws a denser, colder
  charge (about 30% more power on the dyno), a high compression engine may pre-ignite sooner, and the liquid is used 2 mB for
  each firing (both settings, `induction.nitrousGain` and `induction.nitrousUse`, are in the server config), so a V8 at 128 RPM uses about 17 mB a second and a full vaporiser (1000 mB) lasts about a minute. It opens with a
  hiss of cold gas, keeps hissing while the engine draws on it, and shuts with a click; its cold vapour sinks and spreads
  like dry ice. The liquid frosts the tanks and pipes that hold it. Poured out in the open (a bucket or a
  dispenser) it boils off at once, as water does in the Nether but in a bigger cloud of white vapour, so keep it in tanks and pipes.
  The Vaporiser and the Condenser have
  crafting recipes, and two Ponder pages (Nitrous Vaporiser, Making Nitrous Oxide) explain it. Nothing else changes: an engine with
  no vaporiser runs as before. The chain's figures were approved by the
  author on 2026-12-02; the gas's own (13% more charge, 5% colder, 2 mB a firing) are proposals not yet approved, and none of it
  has been tuned in play.

## Changelog for 2.6.0

2.6 "Stop and Go".

- **New block, the Variable Governor:** a Governor that redstone works as a hand throttle. It has two value panels, Low
  Idle and High Idle (60 and 160 RPM as placed, any speed the Governor's panel takes). With no signal it holds the low
  idle, at 15 the high idle, and between them in a straight line; under load it settles back on the speed asked. Beside
  other governors the lowest speed asked governs. Crafted from a lever, a Governor and a brass sheet; it has a Ponder page.
  The Governor works as before.
- **New block, the Compression Brake:** a length of camshaft. With the camshaft's fuel cut (a signal of 15 on the rest of
  the line), redstone on the brake opens the exhaust valves as each piston reaches the top of compression, 1 to 15 for how
  hard. The engine stops sooner, its exhaust rattling with a hard, raspy bark at each release, which a Muffler quiets.
  While something else turns the crank it takes stress from that network, rising with speed and never more than the
  network has to spare; an engine turning only itself is never charged. Bigger, higher-compression and boosted engines
  brake harder. Rotors ignore it. Made from a Brake Rocker (new item) and an andesite casing; it has a Ponder page.
- **New block, the Exhaust Brake:** a butterfly valve piped into an exhaust, for rotaries. Any redstone signal cuts the
  fuel of the rotors on that exhaust, and a higher one brakes them harder; it loads a driven network the same way.
  Pistons on the same exhaust are left alone. Its valve claps shut, the exhaust chokes down behind it and rushes past with
  each pulse, and letting go releases the pressure in one breath; a Muffler quiets it. Made from a Butterfly Valve (new
  item) and an andesite casing; it has a Ponder page.
- **Bangs hit harder:** where firings are heard apart, as on a single, each has more growl and low end, without the
  bubbly falling thump. Muffled and many-cylindered engines at speed sound as they did.
- Fixed, with some other mods installed the Alternator made a little garbage every tick looking for the batteries beside it.
  It now keeps the ones it has found. How it charges is unchanged.
- Tested, **Create: Electro Energetics 1.1.4**: its Converter takes Forge Energy from the Alternator and from a Battery into
  its circuit, and charges a Battery out of it; a bank its Alternator is charging takes nothing back. Tried on a test server,
  not yet in a world.
- **Changed, throttle response (existing builds are affected):** an engine's shaft now answers a throttle, fuel rack or governor
  signal sooner. Redstone on a camshaft is read every tick (before, every half second), and for 3 seconds after any of these
  signals changes, the shaft, goggles and sound follow smaller changes of speed with less lag. On a one-cylinder test engine
  the shaft started to climb after about 1 to 2 seconds where it took 2.5 to 3.5. Engines do not climb faster, and their torque,
  stress capacity and steady speed are unchanged. At all other times speeds are sent as before.
- New (existing builds are affected), **Create: Low-Heated under a Refining Column**: its Basic Burner, and anything else it
  counts as low heat, now runs a column's heated routes at half speed. Superheated routes still need a seething Blaze
  Burner or a hot enough heat exchanger. Goggles say "Low heat base". Before, a column over one stayed cold.
- Fix (existing builds are affected), **no perpetual motion through a starter**: an engine with its output geared back into
  its own Starter or Heavy Starter turned for ever with no fuel and carried whatever was on its network. Two dry engines
  driving each other's starters could do the same. A starter now cranks only from a drive outside its own engine: another
  source, or another engine that is running. Its goggles say when its input doesn't count.
- Changed, **the V layout**: the Bank Builder's Vee now stands two upright banks diagonal to the crank, one block out and one
  to each side, with the cam lobes straight out from the throw between them. It was an L: one bank on the clicked face and one
  a quarter turn round. L-shaped engines already built run as before. A cylinder with nothing behind it that stands diagonal to
  exactly one crankshaft now joins that crank's engine, where it used to join nothing.
- New, **diagonal cylinders**: sneak and click near the side edge of a Crank Throw's face to place a cylinder diagonally by hand. A
  camshaft between the banks is geared from a small cogwheel beside the crank to a large one on the camshaft.
- Fix, **pipes break in their own colour**: breaking a bare Intake Manifold or any other pipe part threw Engine Casing
  particles instead of the pipe's (copper for the intake). A pipe under casing throws its casing's, riveted and louvred
  included.
- Sound (existing builds are affected), **a quieter intake roar**: about 4 dB lower at every speed and load.
- Sound (existing builds are affected), **a harder open exhaust**: an engine with no Muffler is a little louder and clearly
  raspier, a straight pipe of three blocks or more most of all. In the world it is also played louder: about 4 dB at a
  steady speed, where it used to settle quieter, and about 1 dB while its speed or load changes. Muffled engines sound as
  before.
- Look (existing builds are affected), **rockers work visible valves**: a cylinder head whose cam is beside the block or in a
  valley now shows its two valve stems over the rockers, each pushed in by a short finger on its rocker's end. Before, only a
  head with a cam lobe against it showed valves.
- Look (existing builds are affected), **exhaust flame over smoke**: a flame now shows over the mod's smoke, steam and air
  puffs, even ones nearer to you. Before, a puff could cover it or cut it off.
- Look, **the Piston Rings item redrawn**: one thick ring lying at an angle and split at the front, in
  the steel of Create's own parts. Rings fitted to a piston look as before. Resource packs that retexture the item will
  show differences.
- Look, **the Apex Seals item redrawn**: three thick seals in a triangle with a brass corner piece at each tip, in place of
  the thin outline, in the colours of Create's own parts. Resource packs that retexture the item will show differences.
- Fix, **a wide Refining Column keeps its tanks**: a column two or three blocks wide held only 1,000 mB of feed and of product
  after its world was loaded again (it should hold 4,000 and 9,000), so one with more in it took no feed and could stop until it
  was drained. Goggles named the smaller size too.
- Fix, **no free piston rings**: a precision Bank Builder swapping a standard cylinder with rings for a precision one dropped the
  rings and kept them on the new piston as well.
- Fix, **the Bank Builder keeps out of claims**: it asked a claim or protection mod about the crankshaft you clicked and not about
  the blocks it built or fitted along it. A place it may not build in is now left alone and counted as blocked, as a Blueprint's
  places always were.
- Fix, **a Rain Cap, Maker's Plate and Framed Blueprint turn with what they are on**: in a schematic, a structure or a contraption
  that turned and stopped they went on facing the old way. A battery's joins now turn in a schematic too.
- Fix, **a battery's charge is always saved**: charge that moved by less than a lamp of the strip could be lost when its chunk
  unloaded.
- Fix, **an engine across chunks keeps its oil, heat and speed**: when its chunks had unloaded and something looked at the rest of
  it before the chunk with its primary crankshaft was back, the engine came back stopped, cold and dry. It took a quick trip away
  and back, or a change beside the engine at the wrong moment, so it was rare.
- Fix (existing builds are affected), **an engine's rating follows its air, heat and wear**: what an engine offers its network
  was measured again for its fuel, oil and a cold block, but not when it overheated, when it climbed into thin air on a moving
  structure, when the biome's or dirty air changed at its intakes, when its parts or turbos wore, or when the server's settings
  changed. It could go on offering stress it no longer had, or not offer what it had gained.
- Fix (existing builds are affected), **an Exhaust Heat Exchanger goes cold without its engine**: on an engine that broke (a
  shaft in its crankshaft) or lost part of itself to an unloaded chunk it kept the last heat it had for as long as that lasted. It now cools within
  two seconds. A MAF Sensor's reading clears the same way, and a Radiator loaded without its engine is cold.
- Fix, **a broken engine falls silent**: its turbochargers went on whistling, its superchargers went on loading their shaft and
  its rotors could still show flashes.
- Fix, **the health line counts failed parts**: an engine with a thrown rod, a blown gasket, a seized piston or failed seals
  could read Healthy. It is now Running rough or Failing, and says to look at the cylinder. An incomplete engine no longer
  lists cylinders as firing.
- Fix, for scripts and addons: rebuilding a running engine (a part placed beside it, a part failing) no longer announces that it
  has started (`EngineStateChangeEvent`, `CreateEnginesEvents.stateChanged`).
- Fix, **the Black Box no longer blames an empty tank for a reload**: the change of state as a world loads was recorded as no fuel.
- Fix, goggles: an Alternator turned down by its dial showed the Forge Energy of full output; an Exhaust Heat Exchanger's heat
  stopped updating once its level had settled; a Variable Supercharger showed the wrong overdrive with `power.rpmScale` above 1;
  a thrown rod or seized piston was listed twice.
- Fix, performance: redstone beside a part at the edge of the loaded world, an Auto Transmission looking for its engine and the
  casing advancement could load the next chunk again and again.

## Changelog for 2.5.1

- Fix, **a Transmission no longer breaks when it shifts while the speed behind it changes**: an engine sends a new shaft
  speed as it revs, and one sent just as the box shifted could destroy it, most often on Auto. It happened in some gears at
  some speeds, so a hand-picked gear could seem unaffected.
- Fix, **a Transmission no longer breaks the shafts behind it by shifting too often**: Create breaks a block that stops
  and starts too many times in a few seconds, which shifts and a revving engine's new speeds could add up to. A shift,
  by Auto, the panel or redstone, now waits while the line beside the box is close to that, usually only a moment and at
  most a few seconds longer than the engine goes on changing speed quickly.
- Fix, **a throttled engine no longer stops when you rejoin its world**: an engine loaded back, or rejoined to a part of
  itself that was in an unloaded chunk, now keeps its speed for its first two cycles (four turns) while its cylinders
  fill again. Before, they started with stale air and no fuel, and a slow idle could stop before it fired.
- Fix, **a throttled spark engine no longer stalls from running too lean when slow**: a slow cylinder fills nearly full
  through a part-closed Throttle Body while its linkage still cuts the fuel, so a gasoline or ethanol engine could miss,
  slow further and stop, for instance after a slow start at the default 20% idle stop. Where the linkage's cut alone would
  leave a shot too lean to light, the shot is now raised just enough to light, never above what it would be with no
  throttle. Such an engine uses a little more fuel there and runs and rates better at low speed. Engines with a MAF Sensor,
  compression engines and shots that already lit are unchanged.
- Visual, **the Cast Flywheel's rim has six sides** where it had eight: two flats and a corner each way, with a brass bolt in
  the middle of each side. Its four spokes, hub, mass, place on the crank line and outline are unchanged.
- New, **Create: The Factory Must Grow's lubrication oil and cooling fluid work**: an engine's oil tanks take its
  lubrication oil, which oils as well as engine oil (an oil exchange burns it off and makes no used oil), and an Oil Sump
  or a Radiator takes its cooling fluid, which cools as well as Engine Coolant. Before, both were refused. Packs can add
  other fluids to the new `create_engines:coolants` fluid tag.
- New, **GregTech CEu Modern's fuels and lubricant are tagged**: its bio diesel as biodiesel, its seed oil as plant oil,
  its cetane boosted diesel as diesel and its high octane gasoline as gasoline (all with the numbers of those fuels, no
  bonus for the boosted ones), and its lubricant as full-strength oil. Its diesel, gasoline, ethanol, methanol and naphtha
  are listed too, and the `c:biodiesel` and `c:naphtha` fluid tag files are new. Crude and unrefined oils are not. Not yet
  tried with GregTech loaded.
- New, **a Create Threshold Switch reads a battery bank**: the whole bank's charge, 0 to 100 percent. Before, it read nothing
  from a battery.
- New, **Create Crafts & Additions' bioethanol burns as ethanol**, with ethanol's numbers. Before, it was refused. The
  mod's other fuel tag, `c:biofuel`, is still not read.
- Fix, **an engine in the dry hull of a Sable structure runs under water**: where another mod registers a space inside a
  moving structure with Sable as dry, the sea outside the hull no longer submerges the engine in it or floods an intake or
  exhaust that opens into it. An opening outside the hull, and a space that has flooded, count as before.
- New, **intake air from the biome**, a server setting, `altitude.biomeIntakeAir`, **off by default**. On, the air at an
  engine's intakes is as warm as its biome: temperate biomes change nothing, a snowy plain is -10°C, a desert or the Nether
  40°C. With a MAF Sensor, which fuels the air an engine gets, a naturally aspirated gasoline four makes about 13% more peak
  torque in the snow and 7% less in a desert (nearly all of which an intercooler takes back on a turbocharged one), and the
  cold pays a boosted engine only if its injector has fuel to spare. On a fixed fuel shot the mixture moves instead: an
  engine tuned lean in a temperate biome gets leaner in the cold and loses power. Cold air never stops a diesel lighting.
  Goggles show the intake air while it is on.
- Tested, **Create: Power Grid 0.6.2** (with Architectury API 13.0.8): the Alternator feeds its FE Inverter, its Device
  Connector charges a Battery, and no energy is gained going round. Not tried in a world.

## Changelog for 2.5.0

- Changed behaviour, **the MAF Sensor puts out no redstone**: no signal on any side and nothing to a comparator. A sensor
  sits in the intake run, so its signal reached a Turbocharger or Supercharger beside it and dumped the boost. Anything wired
  to a sensor's output now reads nothing. Its fuel metering and goggle readings are unchanged, less the goggles' signal line.
- Fix, **moving an engine no longer copies its parts**: when a Create contraption or an Aeronautics (Sable) structure took an
  engine, its pistons, rods, rings, injectors, plugs, ignition coils, rotors and casing plates also dropped as items, while the
  moved engine kept them. A Sable structure also spilled a head's gasket, a sump's oil filter, a soot trap's soot, a framed
  blueprint and a refining column's catalyst the same way. A moved block now drops nothing; breaking one drops what it did before.
- Changed behaviour, **batteries take Forge Energy**: another mod's generator or cable can now charge a battery, 200 FE to the
  spark, into whatever room its bank has, a reserve battery first. Before, a battery only gave energy. A bank that a turning
  Alternator charges takes nothing from a wire until the Alternator stops, so nothing charges twice, and an Alternator pushes
  no energy into a battery beside it, which it charges as before.
- **All electricity in FE:** battery sizes, charge and charge rates, in goggles and Ponder, now read in Forge Energy (200 FE to
  the old spark): a Battery holds 40,000 FE, a Dry Cell 20,000 and a Large Battery 160,000, and rates are per tick instead of
  per second. Only the figures read differently; batteries hold, charge and drain as before. A spark now means only ignition.
- Fix, **plant oil as engine oil**: plant oil piped into a cylinder head (or a sump) now keeps the oil condition fresh as
  long as it keeps arriving, with no oil exchange. Before, it aged like engine oil and only a sump's exchange renewed it.
- New server setting, `wear.wearRate` (1 by default, 0 to 10): scales how fast parts wear in the wear mode.
- Changed behaviour, **wear and RPM limits**: wear now goes by the engine's speed against its own limit (Create's
  `maxRotationSpeed` and `power.rpmScale`). With a limit of 512 an engine at 256 RPM wears as one at 128 did, a quarter
  as fast. Nothing changes at the default limit of 256, and failure chances and running dry keep to the real speed.
- New, Black Box: in the wear mode it shows the average wear rate, in percent of the build's life an hour of running. Repairs,
  swapped parts and failures are left out of it.
  Suggested, like the two above, by SilverThorn.
- New, for addons (API 1.4): a `TorqueSource` can offer a copy of itself to the dynamometer (`ratingCopy`, `ratingState`), so an
  engine type of an addon's own adds stress capacity, which until now only the mod's cylinders did. An addon source that does
  not override them is rated as before: not at all.
- Fix, for addons: an engine whose own source says it fired now shows as Running. Before, only the mod's cylinders could, so an
  engine made of an addon's sources read Coasting while running itself, and one with no cylinders at all read as failing to
  be built.
- New example addon, `examples/opposed-piston-addon`: an opposed-piston two-stroke diesel between two geared crankshafts.
- New, **Lightweight Crank Throw** (a Crank Throw on a Mechanical Saw) and **Heavy-Duty Crank Throw** (a block of iron deployed
  on one), each best at something. The lightweight one has half the inertia and less friction on each cylinder, so it picks up
  speed soonest and makes about 3% more stress on a short engine that already runs smooth, but counts as one and a half
  throws towards torsional flex (free up to 5 on a line) and runs a long rough one worse. The heavy-duty one has twice the
  inertia, counts as half (free up to 16) and has more friction: it is best for one or two cylinders on a slow network and
  for very long lines, and slow to rev. The Crank Throw is unchanged and stays ahead on a line of six to eight throws.
- Changed behaviour, **breathing**: an engine now needs far fewer intake and exhaust openings. One opening for four heads
  breathes at about 99 percent (was 44), so a V8 with two of each makes virtually what one with eight of each does. One
  opening per head is 100 percent (was 90), one for two heads 99.99 (was 67), one for eight 90 (was 25). Openings that
  touch still count half. Existing engines with fewer than about two openings per head make more power than before, most
  at the top of the rev range.
- Fix, `power.rpmScale`: an engine's own alternator on its shaft is now geared with it. Above 1 it took more of the engine
  than at 1, and could overstress it; it now takes the same SU and makes the same charge and Forge Energy as at 1. At 2 that is
  half the charge and energy it gave before; below 1 it gives and takes more than before. Nothing changes at 1.
- Visual, cast flywheel: the rim is now an even octagon where it was a square with stepped corners. Same size, mass and
  collision shape.
- Looks, **the camshaft and cam lobes simplified**: the camshaft is two journals and a strapped bearing, and each cam is a
  stepped body and nose with no spacer rings between them. Nothing about timing or how they work changes. Resource packs
  that retexture them will show differences.
- Effects, **flames and sparks** redrawn. Exhaust flames are the mod's own tongues of fire instead of vanilla's torch flame:
  they leave the pipe as a jet, cool from yellow to red and break up. Sparks are streaks that bounce and skid along the floor. A
  backfire now flashes at the mouth, throws a cone of flame and a few sparks, and leaves a dirty puff, and exhaust smoke
  billows a little as it ages. The photosensitive setting still turns all the flame and sparks off.
- Effects, **anti-lag flames** now come out of the exhaust openings as well as the turbocharger's turbine end: a tongue of
  flame out of one of them with each flicker, and a longer one with each crack. No extra sparks.
- Sound, **louder backfires**: a cylinder's backfire and anti-lag's crack are about 3 dB louder. Spits and every other
  sound are as before. This changes how existing engines sound.
- Governor: the Governed Speed can now be set as high as Create's `maxRotationSpeed`, so with a limit of 1024 you can set 1024.
  Before, it stopped at 1000. With a limit of 1000 or less the panel is as it was.
- New, other mods' lubricants: an engine's oil tanks now take Create: Petrochem's lubricant, which oils as well as engine oil. An oil
  exchange burns it off and makes no used oil. Packs can add other fluids to the new `create_engines:lubricants` fluid tag. Before,
  the tanks refused it.
- Sound: every wear failure and the dry piston's warning are re-made to sound like machinery, not a cartoon: the thrown rod, blown
  gasket, piston seizure and its warning, failed apex seals, warped head and failed turbocharger. The sweeping squeals and whistles,
  long bell-like rings and evenly timed rattles are gone: metal now strikes short and dull, scraping is rough, and leaks hiss and spit
  unevenly. The sounds play at the same moments, at the same loudness and range. This changes how existing builds sound.
- New, **High-Compression Piston** and **Low-Compression Piston**, each made from a new Forged Piston (an iron sheet deployed on it, or
  a Mechanical Saw). Both keep the forged piston's light weight and longer life, and change the compression: 20% more or 20% less.
  The high compression piston is also harder to crank and pays off with speed: extra drag that fades out by 96 RPM, and about a third
  less of the drag that grows with speed. On a four cylinder precision engine on the Dynamometer, against forged pistons with no boost:
  high compression has about 4 to 6% less torque at 16 RPM, draws level near 60, and is ahead by about 7% at 128 RPM and 19% at 256
  (29% on diesel), about 9% more peak power. On gasoline it makes about 4 to 5% less peak power from 1.0 of boost, and still gains on
  ethanol. Low compression keeps the forged piston's drag, makes about 6% less with no boost and about 6% more on gasoline at 1.5. A
  diesel with no spark plug lights on a low compression piston as it does on a forged one.
- New, **High-Compression Rotor** and **Low-Compression Rotor**, made from a Rotor the same two ways. Without boost, high makes about
  8% more and low about 11% less. A rotor's charge runs too cool to light early on its own, so these two carry their boost trade
  directly on fuels that light early sooner than ethanol: with a blower, high makes about 4 to 6% less than a stock rotor and low
  about 5 to 9% more. High shows its loss as pre-ignition in the goggles. The stock rotor is unchanged.
- New, **Lightweight Rotor** (a brass sheet deployed on a Rotor) and **Precision Rotor** (a Rotor, a precision mechanism and two
  brass sheets). Both have 30% less inertia; the precision one also has 20% less standing drag and 30% less of the drag that grows
  with speed. On one rotor with a precision injector on the Dynamometer, the precision rotor makes about 17% more peak power and
  the lightweight one the same as stock. Unloaded from 96 to 192 RPM they take about 11% and 19% less time.
- Every rotor but the stock one gives a turbo and an Exhaust Heat Exchanger 15% more from its exhaust, without heating the engine
  more. This includes the compression rotors above. In the same measurement a turbo held at 256 RPM reaches about 14% more boost
  with a lightweight or precision rotor.
- New, **Piston Rings** (an iron sheet with a zinc nugget deployed on it): right-click a fitted piston with up to three. Each adds
  about 1.3% power, about 4% with all three. They work with the wear mode off and never wear. With the rod out, sneak with an empty
  hand to take them off one at a time; they come out with a seized piston, drop when the cylinder is broken and are destroyed with the
  piston when a rod is thrown.
- New, a Ponder scene, "Choosing a Piston", goggle lines and item tooltips for all of the above.
- New, **Air Filter**, for packs with Pollution of the Realms, and polluted intake air for it to clean: a new server setting,
  `exhaust.pollutedIntake`, **off by default**. On, carbon and sulfur in the air in front of an intake cost an engine up to 8% of its
  air density (a running engine feels about two and a half times that), reaching the most at `pollutionAreaCap` steps of gas, or 150
  with no cap. A filter in the intake run takes 80% of that back, or 40% where the air can go round it. It never wears or clogs. The
  crankshaft's goggles say what dirty air is costing. Wool or paper, coal or charcoal and copper sheets; without the pollution mod
  it cannot be crafted and is not in the creative tab, and a placed one is a plain length of intake pipe.
- New, Creative Service Kit (`creative_service_kit`, creative only, no recipe, never runs out): sets any wear back to new on whatever it is used
  on, and mends a blown gasket, a broken or warped head, a seized piston, failed apex seals and a failed turbo in place. It clears a thrown
  rod's wreck (the lost piston and rod still have to be fitted). It also mends a whole stack held in the other hand, and a Deployer can use
  it. Sneaking with it on a head takes the gasket out, as with the Service Kit.
- Packs can retune the two compression pistons with `part_effects/high_compression.json` and `low_compression.json`.
- The server's `precisionBonus` setting scales the new compression parts as it does the precision ones.
- Looks, **intake and exhaust parts redrawn** to be simpler and closer to Create: manifolds, throttle, MAF sensor, heat exchanger,
  air intake (with a thicker neck, and an outline to match), intercooler, air filter, exhaust outlet, muffler and soot trap.
  Nothing about how they work or connect changes. Resource packs that retexture them will show differences.
- Looks, **cylinder heads and the rotor housing redrawn** the same way. The rotor housing is now two thick copper casing plates
  on four corner posts, with its injector and spark plug low on one edge, and the rotor has broader steps. Ignition coils and
  injector assists are single cans with a painted winding. Nothing about how they work changes. Resource packs that retexture
  them will show differences.
- Looks, **intake pipes repainted**: the intake manifold, air intake, and the pipe arms of the throttle and MAF sensor have
  framed flanges, jointed tubes and a banded bell in place of plain copper. Shapes and workings are unchanged. Resource packs
  that retexture them will show differences.
- Looks, **both starters redrawn** to be simpler: a plain motor between two casing flanges, a solenoid on the side and a cross
  pinion. The Heavy Starter is told apart by its brass flanges. The outline follows the new shape; nothing about how they work
  changes. Resource packs that retexture them will show differences.
- Looks, **the crankshaft and crank throw redrawn** to be simpler: the main bearing loses its bolts, joint line, oil feeds and
  thrust collars, and each web is an arm and a counterweight with a plain pin between them. Nothing about how they work changes.
  Resource packs that retexture them will show differences.
- Looks, **all pistons and rotors redrawn**: every piston has a crown with two ring grooves over a skirt cut back round the wrist
  pin, and fitted Piston Rings sit in the crown. Rotors have painted end faces, unframed flanks, thin dark apex seals and no hub
  box. The compression pistons show a stepped dome or a dish, and they and the compression rotors carry a red or blue band.
  Nothing about how they work changes. Resource packs that retexture them will show differences.
- Looks, **the Oil Filter redrawn** as a spin-on canister: painted red with a cream label, with its gasket and inlet holes painted
  on the base, in place of the grey can with a brass band. Resource packs that retexture it will show differences.
- Looks, **the Oil Sump simplified**: one rib in place of two, no corner studs and no dipstick tube. It now turns: a pan you
  place puts its drain plug towards you, and a wrench on its top turns it. Pans already placed face south, as before. Which way
  a pan faces changes nothing about the engine, and a blueprint treats it as the same build. Resource packs that retexture it
  will show differences.
- Looks, **the batteries and the Alternator simplified**: the Battery, Dry Cell and Large Battery lose the brass band, the
  hold-down straps and the stepped terminals, keeping the body, the charge lamps, the six cell caps and two plain terminals; the
  Dry Cell's positive terminal is now brass. The Alternator loses its cooling slots, corner studs, mounting lugs and output stud,
  and its outline no longer reaches out to the lugs. Nothing about how they work changes. Resource packs that retexture them will
  show differences.
- Changed, outlines: the selection outline and collision of the **intake and exhaust parts** follow their models again after the
  redraw: Air Intake, Exhaust Outlet, Air Filter, Intercooler, Muffler, Soot Trap, both Turbochargers (open at the waist), both
  Superchargers (out to their pipe flanges), and the body on a Throttle, Mass Airflow Sensor and Heat Exchanger. No IDs, saved
  data or engine numbers change.
- Sound, **backfires and spits** retuned: they start softer, no longer clip and have much less hiss. A backfire is a deeper bang with
  burning gas behind it, sometimes with one or two smaller ones after; a spit is one soft breath. Where the engine's own note plays
  them, their flame and sparks now wait until the bang is heard instead of showing up to a quarter of a second early.
- Sound, **engines sound less alike**: each kind (by how many cylinders fire, whether the banks fire evenly, the exhaust runs, the
  fuel) has its own exhaust resonances, and every firing now has a rush of gas behind it. A crossplane V8 burbles, a flat-plane V8
  is brighter, and a rotary buzzes instead of sounding like a four. Timing and firing rhythm are as before. This changes how
  existing engines sound.
- Sound, **one continuous engine instead of a row of clicks**: set beside recordings of real engines, the note fell nearly
  silent between firings. Each firing now spreads through the exhaust and has a rumble of gas under it that is still dying
  when the next arrives, the top end is softer, and casing dulls a little more to stay as noticeable. At low speeds,
  where it would be heard bare, that rumble is quieter and smoother. A crossplane V8 keeps its deep idle and opens up as
  it revs instead of seeming to go quiet, and a diesel has a deeper body and a duller knock. A straight six and a V12
  have less top, and a rotary has far less noise in it.
  This changes how existing engines sound.
- Sound, **revving is heard as pitch**: the exhaust and its rumble now rise as an engine revs and fall as it slows or
  stalls, where before the same sound only came faster. The rise is measured against the fastest your shafts may turn
  (Create's speed limit and the mod's RPM scale), so 64 to 256 RPM sounds the same rise as 512 to 2048 with the limit
  raised to match. At that limit the voice is where it was; slower engines, idles included, now sound deeper. This
  changes how existing engines sound.
- Sound, **many cylinders at high revs growl**: from about 36 firings a second, big or fast engines lose most of their
  airy hiss and the tones that whistled, each cylinder is heard a little differently, and they are slightly louder. A
  revved four loses some of its hiss too. Slow engines are unchanged by this. This changes how existing engines sound.
- Sound, **slow engines no longer fall silent between firings**: you now hear the other strokes of the cycle, a quiet
  steady bed of gas, bearings and gears, and a longer tail on each firing. Engines firing often are as before. This
  changes how existing engines sound.
- Sound, **no more clipping**: blower whine on a loud engine could be cut off flat, and some failure, stall and backfire
  recordings could clip when played back. Those recordings were made again, a little lower at their sharpest moments.
- Sound, **dry bearings** no longer shriek: the loop that plays while an engine is short of oil is now a quieter, lower grind
  with a short rough chirp on each turn, in place of a high squeal that never let up. It plays at the same times and range.
- Sound, **intake roar** turned down by about 5 dB at every speed and load. It swells and quickens as before.
- Fixed engine and machine sounds staying silent for a long while after being cut off, for instance by changing resource
  packs, while the server was lagging.
- Fixed a small gap between a turbocharger's side and an exhaust outlet or pipe joined to it: a joined side now has a port
  flange.
- Fixed flickering faces on a MAF sensor with a pipe joined to its top, and smaller overlaps of the same kind on the
  throttle body and the exhaust heat exchanger.
- **The server config is regrouped by what a setting is about**: `[power]`, `[crankshaft]`, `[fuel]`, `[induction]`,
  `[heat]`, `[oil]`, `[electrical]`, `[exhaust]`, `[altitude]`, `[wear]` and `[limits]`, with a comment at the top of the
  file saying what is where. It replaces `[calibration]`, `[balance]`, `[features]` and `[compat]`. **No setting resets**:
  the first time an existing file loads, each value moves to its new section (the game keeps a backup of the old file),
  including a world's own copy in `serverconfig/` and a pack's `defaultconfigs/`. No setting changed its name or meaning,
  but anything that names one by its path needs the new section; [CONFIG.md](CONFIG.md) lists every move.
- Many more server settings, all 1 by default so engines run as before. Starting and electrics: `starterStress`,
  `electricStarterSpeed`, `crankingDrawRate`, `batteryColdLoss`, `sparkCost`, `sparkFoulingRate`, `alternatorCharge` and
  `alternatorStress`. Fuel, oil, heat and running: `refiningSpeed`, `oilUse`, `oilAgeRate`, `oilDilutionRate`,
  `coolantUse`, `radiatorStrength`, `coldFriction`, `dryFriction`, `sootYield` and `roughnessPenalty`. Forced induction:
  `turboResponse`, `turboBackPressure`, `antiLagFuel`, `intercooling` and `superchargerStress`. Wear: a rate for each kind
  of part (`pistonWear`, `rodWear`, `gasketWear`, `sealWear`, `turboWear`, `plugWear`, `knockWear` and `batteryWear`),
  `failureChance` and `seizeRate`.
- New client settings: `engineShake`, `exhaustFlames` and `heatSteam`, each on by default, turn off a rough engine's bucking,
  the flame and sparks at openings, and the steam of a hot engine.
- New server setting, `crankshaft.revResponse` (1 by default, 0.5 to 4): how many times as quickly engines speed up and slow
  down. At 2 an engine answers its throttle about twice as fast, as if its crank weighed half as much, and runs rougher
  for it, most of all at idle, so a rough one is rated for less stress. At 1 engines rev as before.
- New server setting, `heat.heatPerFuel` (1 by default, 0 to 10): scales the heat that burning fuel puts into an engine's
  block, for every fuel, on top of a pack's per-fuel `heat_factor`. At 1 engines heat as before.
- Sound, **pouring**: a bucket of any of the mod's fluids is now heard, with the game's bucket sounds, as it fills or
  empties a sump, a tank or any other fluid holder. It was silent.
- Sound, **walls and rooms are left to sound mods**: an engine's note is no longer muffled by blocks between you and it, and
  no longer gets a reflection indoors. Distance still dulls it, and casing and mufflers work as before. Without a mod such
  as Sound Physics Remastered, an engine behind a wall is now heard as clearly as one in the open.
- Sound, **Doppler**: an engine's note, with its bangs and blower whine, and the turbo, supercharger, bearing and intake
  loops rise in pitch while the engine and you close on each other and fall while you part, so an Aeronautics craft flying
  past rises and then drops. It goes by how fast the distance between the two changes, so riding the craft whose engine it
  is, you hear no shift. Under 3 blocks a second (a walk) nothing changes, a teleport is ignored, and the shift is at most a
  fifth either way. A shifted note stays in time with its engine. Engines heard only in the shared voice of a big room of
  engines, and one-off sounds such as failures, are not shifted.
- Effects, **a very subtle rumble**: standing within a few blocks of a big, slow engine under load, the view shakes very
  slightly (a tenth of a degree or so at the most). A diesel is felt most, an engine of two cylinders or one past 1000 RPM
  not at all, and several engines shake no more than the strongest. Vanilla's Distortion Effects slider scales it (at 0
  there is none), and a new client setting, `effects.cameraRumble` (on by default), turns it off.
- Faster: **engine sound costs less processor time**. Generating an engine's note takes about a tenth less, a turbo or
  supercharger's whine about a sixth less, and the game no longer rebuilds part of each engine's sound every tick, which
  mattered most with many large engines in earshot. They sound the same.
- Faster: **the Alternator costs a server less**. A running one no longer builds new lists of its batteries or asks each
  neighbour for its energy storage anew every tick, and an engine's fuel and oil galleries look each head up once. They work
  as before.
- No ID or saved data key was removed or renamed, but **existing builds do not all behave as before**: see the lines above on
  the MAF Sensor, breathing, batteries and the Alternator, plant oil, wear and RPM limits, `power.rpmScale`, the server
  config's new sections,
  and how engines sound and look.

## Changelog for 2.4.0

2.4 "Running Hot": heat that follows work, overheating and a Radiator, the second part of the
wear mode, two new connecting rods, a rework of the engine sound, fixes, new gasket recipes, and less work for a server. New IDs: a block
(`radiator`), three items (`incomplete_copper_gasket`, `light_connecting_rod`, `heavy_connecting_rod`), a data component
(`create_engines:failed`) and sound events (`engine_catch_hard`, `engine_stall_lugged`, `engine_stall_starved`, `engine_settle`,
`exhaust_spit`, `head_warp`, `turbo_fail`). No ID, key or saved format is renamed or removed. Changes to existing builds are listed first.
- New server setting, `balance.rpmScale` (1 by default, 0.25 to 8): turns every engine's shaft that many times as fast with its SU per RPM
  divided to match, so the same engine gives the same total SU on the same fuel, at 2 reaching at 512 RPM what it gave at 256. Above 1 it
  needs Create's `maxRotationSpeed` raised to match, and goes no further than that limit divided by 256, so at Create's default it does
  nothing. Goggles, the Dynamometer, governors and other readouts use shaft speed. Machines on the shaft turn faster and ask for more SU.
- Fixed, engines on contraptions: after an engine was moved into a moving structure, its shaft could stand still for seconds while the engine
  ran on. Create stops a crankshaft it moves, and the engine only set it turning again when its speed matched the last one it had sent.
- Fixed (wear mode), free repairs. A worn or wrecked part no longer comes out new by any of these:
  - Crafting: the Forged Piston, Precision Cylinder, Large Battery, Variable Turbocharger and Copper Gasket recipes take only a new piston,
    cylinder, battery, turbocharger and rubber gasket. A cylinder with a thrown rod's wreck in it is not new.
  - Building from a blueprint, or with a Schematicannon, takes only new parts, batteries and turbochargers.
  - Bank Builder: its swap to precision blocks no longer drops the fitted parts while also keeping them in the new block, and keeps their
    wear. It no longer fits parts into or swaps a wrecked cylinder or head, swaps out a seized piston, or places a wrecked cylinder.
- **Changed, overheating, with the wear mode on or off.** From 140 degrees an engine's block loses part of the heat of every burn: up to about
  a quarter of its power at 165 degrees and above, and none below 140. It comes back as the engine cools, and nothing breaks or stops. A boosted
  spark engine that hot also lights its charge a little earlier. A server can scale or turn this off with `balance.overheatPenalty`. **An existing
  engine that runs very hot without coolant makes less power than before**; coolant or a Radiator puts it right.
- **Changed, the speed a rough engine gives, in every world.** An engine now gives its network the mean speed of its firing cycle. Before, it
  gave whatever the speed was as a game tick ended, which lands somewhere else on a rough engine's surge each time, so its speed wandered and
  was sent again and again, twitching every shaft on the line. It now holds steady, and so do the goggles, Display Link, Black Box and sound
  that show it. **What an existing rough engine's network gets, speed and stress capacity, no longer wanders with the surge**, and after a
  throttle or load change it follows up to one firing cycle later. Smooth engines look as before. The simulation is unchanged.
- Changed, how a crank is drawn: when its speed does change, it now catches up with Create's shafts over a few frames instead of jumping in
  one. A rough engine's crank throws and pistons now visibly surge with each firing, by a few degrees. Drawing only.
- Changed, one set of heat units: every temperature is now in degrees Celsius, including the charge and ignition temperatures in the cylinder
  goggles (they were in kelvin) and the boost limit in the recipe viewer (it was a bare number), and amounts of heat are in HU, heat units
  (HU/s on the Exhaust Heat Exchanger and Radiator). Only what is shown changed: data packs and scripts read the same numbers.
- Changed, heat follows work: a block is now heated by the fuel its cylinders burn, so more boost and more fuel run hotter. Friction counts as
  before on a slow engine and much less on a fast one. An engine near 100 RPM settles where it did; fast engines settle cooler than before,
  and big boosted ones are the hottest. In a measurement with the crank held at 512 RPM, uncooled: a crude four settled near 146 degrees
  (235 before) and a twin-turbo gasoline W24 near 166 (253 before). A block starved of oil now heats up much faster. Cylinder performance,
  ratings and fuel figures are unchanged.
- Changed, temperature is shown in degrees Celsius: goggles (with new Hot, Overheating and Critical readings), the Display Link's temperature
  and status sources, and the Black Box. An overheating block steams, harder the hotter it is. The Display Link temperature source now
  gives degrees where it gave a percentage of warm; its progress bar is as before.
- Changed, the sound rework (author, 2026-11-25): **every engine's exhaust note changes**, and is the author's to tune by ear. Only the sound;
  no engine runs any differently.
  - Each exhaust run rings its own pipe, pitched by how long the run is (the first few blocks of pipe change it most) and how big the cylinders are, so engines with the same cylinders
    sound different when their banks go out of different exhausts (a crossplane V8 with an exhaust a bank burbles; a flat-plane does not).
    Banks that share an exhaust sound smoother.
  - Cylinders without a spark plug (compression ignition) knock, loudest at idle.
  - The valve sounds are gone: the note has no valve tick, and the old valve clatter no longer plays.
  - No two firings are alike: each varies a little in strength and timing, more at idle, on a rough engine and with crude parts.
  - A Muffler now makes the note duller as well as quieter. It works on its own exhaust run only: on a V with one bank muffled,
    that bank's firings are the quiet, dull ones.
  - The length of an exhaust, from the head to its opening, changes the note: a stub barks higher, a long run sounds deeper and a
    little hollow. Notes ring and echo only briefly, on every length of run.
  - The note's sound itself is new. Every firing is one of many short synthesized firings, never the same one twice in a
    row, sent through a model of its exhaust pipe, so a run's length is a real resonance. Nothing is recorded.
  - The backfire is new from scratch: a crack, the hollow pock of the pipe, a soft rush of flame and the sparks
    fizzing after it. Five takes in place of three, some with a smaller pop or two of their own.
  - An engine heard through its own note now makes its backfires and spits in that note, out of its own exhaust pipe, and
    its crank rocking to a stop after a stall. The recordings that play otherwise are remade from the same sound.
  - One-off sounds, failures and warnings included, are evened out in loudness, no longer start on a hard edge, and vary
    much less in pitch from one time to the next.
  - Under boost, a charge that lights early now leaves the exhaust as a short hiss and fizz with its orange flashes, in
    place of a run of ringing taps. Wear mode's knock at a cylinder sounds as before.
  - The note's firings keep time with the engine you see, and the nearest engines are the ones that get a note of their own.
  - Far off, the crack and knock fade first and only the boom carries. An engine clad in Engine Casing is heard duller and a
    little quieter.
  - The recorded bangs give way wherever the note is heard. With `engineNote` at 0 the bangs play as before.
  - The note is heard sooner: at most 0.2 s is queued where up to 0.4 s was, and it reaches ahead along a rising or
    falling throttle, so a blip, a catch or a stall sounds closer to when you see it.
  - Fades are smooth, with no 20-a-second steps. An engine passes between its own note and the shared sound at the same
    loudness, and two engines about as far away no longer trade notes as you walk between them.
  - A turbo's whistle and a supercharger's whine are part of the engine's own note where it has one, gliding in pitch with
    no loop.
  - The note is heard from the exhaust openings, no longer from the crankshaft.
  - The world is in it. Far off, the air takes the edge off the note until little but the boom carries. A wall between you
    and an engine muffles it, more for each block of it. Indoors, the walls and roof send back a short reflection; out in
    the open there is none.
  - If a lag spike cuts an engine's note off, it comes back at once.
- Fix: the shared sound of many engines could play on, heard from anywhere, after all its engines had stopped or unloaded.
- Fix: on a Create Aeronautics (Sable) moving structure, an engine's note, loops and starter were started again on top of
  themselves every second or two, piling up until the game ran out of sound channels.
- Changed, the turbo and supercharger sounds:
  - A turbo's whistle is a new breathy tone that keeps its bright, airy top, and climbs further as the wheel spools:
    more than an octave from a slow wheel to full speed.
  - A supercharger's whine is lower, rounder and quieter: a soft singing tone that follows its shaft, with a low thrum
    and the whir of air under it.
  - The blow-off valve is now all air, with none of the old thump: a full rush that flutters softly and slows down. There
    are three takes, each fluttering at its own rate, with a little whine under them that falls as the wheel runs down.
    The wastegate's chuff is made from them too.
  - Many turbos venting together no longer add up to a roar: of those close together in place and time, the first is
    heard in full, the next two more softly and the rest not at all. Every one is still seen to vent.
- Changed, big engines are deeper. A V8 rumbles: each exhaust has a low boom that carries from one firing to the next,
  a crossplane's uneven banks burble harder, and its crack is softer. Every engine of two or more cylinders is voiced
  lower than before, since more cylinders no longer make each one sound much smaller.
- Changed, the sounds of an engine catching and stalling are new, three takes of each. A catch coughs, stumbles, then fires
  quicker and quicker as it flares; a stall's last firings come unevenly with a cylinder or two not lighting, and the crank
  knocks to a stop and rocks back.
- New, starts and stalls follow what happened. A cold engine, or one long on the starter, labours through more coughs before
  it catches. An engine stalled by its load thuds hard and slow into a dead stop, and one out of fuel or too lean sputters out.
  Engines with more cylinders start and die deeper and louder, compression ignition and cold ones deeper, and a faster engine
  stalls louder. An engine with its own exhaust note plays its start and stall through it, keeping time: the coughs come at
  its own speed and firing order, and a stall's firings spread out from the speed it was playing until the crank stops.
- Changed, many engines (author, 2026-11-25): past the three engines that each get their own note, the nearest three more are mixed into
  one shared sound, and any further ones make it fuller, instead of each playing a bang per firing. All engines together are held to
  about 4 dB above the loudest alone, and an engine held at one speed and load settles about 3 dB quieter
  over half a minute, coming straight back up when its speed, load or firing changes.
- New, an optional `heat_factor` in the `fuel` data map (default 1) for pack makers. API version 1.3.0.
- Clearer fuel shut-off. Redstone on a camshaft already cut the fuel; now the Camshaft Ponder page has its own "shutting the engine down"
  part with a lever, the cylinder, head and injector page points to it, the camshaft and cam lobe items say it when hovered, and goggles on
  the camshaft, cylinder or head say "Fuel cut: redstone on the camshaft". No engine behaves differently.
- Changed (wear mode), the failure chance: a worn rod or gasket is far less likely to fail in any one minute, so heavy wear is now a warning
  and not a near certainty. Before, a part 80% worn at 256 RPM was certain to fail within a minute; now that chance is about 5% while warm. It
  grows in proportion to speed (before, with the square), and with heat. Apex seals fail as they did.
- Changed (wear mode), heat: past a hot block, pistons, gaskets and now connecting rods wear much faster. From a critical temperature a gasket
  can blow however sound it is, an oiled piston counts towards seizing, and a head left there warps. A **warped head** leaks part of every
  burn until it is replaced; a Service Kit cannot mend it, and breaking it gives no head back.
- Changed (wear mode), connecting rods wear with how hard the engine is pulling: less spinning free, more under full load. At half load on a
  warm engine they wear as before.
- New (wear mode), spark plugs wear with hours, a coil and soot. A badly worn plug lights a narrower range of mixtures and misses some sparks.
  It never stops an engine by itself.
- New (wear mode), turbochargers wear with boost, heat and poor oil. A worn one makes less boost, and a badly worn one can fail and make none
  until it is replaced. A Service Kit sets light wear right on a turbo or a plug.
- New, **Light Connecting Rod** and **Heavy Connecting Rod**. With the wear mode on or off, a light rod has a little less of the friction that
  grows with speed and adds less inertia to the crank (it revs up sooner and runs rougher), and a heavy one has a little more friction and adds
  more inertia (it runs smoother, so an uneven engine keeps more of its stress, and changes speed slower). In wear mode a light rod also wears
  fast under load and a heavy one slowly. The Bank Builder fits them when you carry no standard rod. A blueprint does not record the kind of rod.
  In the cylinder a light rod is slim brass and a heavy one is stout steel.
- New, the Black Box records a warped head and a failed turbocharger as events, and both, with plug wear, count in the build's wear figure.
- Fixed (wear mode): breaking a battery, rotor housing or turbocharger and placing it again no longer makes it new, and a thrown rod's wreck
  stays in a cylinder that is broken and placed. Their items now carry `create_engines:wear` and `create_engines:failed`.
- New saved keys, absent on older worlds: cylinder `Rod`, head `Warped` and `PlugWear`, rotor housing `PlugWear`, turbocharger `Wear` and
  `WearFailed`, and the Radiator's `Heat`, `Boiling`, `OnEngine`, `FanRpm` and `AirSpeed`. The engine summary's `Failures` is now a long; a
  saved int reads the same. What a server sends players also gained `FuelCut`, `ExhaustMuffle` and the engine's `Sound*` values; each reads
  as off or zero when absent.
- Changed, gasket recipes (author, 2026-11-25): the **Rubber Gasket** is sawn from a Mechanical Belt (a Mechanical Saw cuts one belt into two
  gaskets) instead of crafted from two slime balls and a paper. The **Cardboard Gasket** is crafted from one of Create's Cardboard instead of three
  paper. The **Copper Gasket** is a Create sequenced assembly on a Rubber Gasket: a Deployer puts a copper sheet on, a Press presses it, a second
  sheet goes on and is pressed (four steps, one pass), through a new in-progress item, `incomplete_copper_gasket`. The old slime and paper recipes
  are gone, and 2.3.0's copper recipe never loaded (its pattern rows were uneven), so this is the first way to make one.
- Changed, very large battery banks: a new setting, `limits.maxBankBatteries` (see [CONFIG.md](CONFIG.md)), limits how many touching batteries act as
  one bank. A bank bigger than that now acts as more than one.
- Changed, Black Box: it remembers the engine it found instead of searching for it again every second. It searches again when that engine is gone,
  when a block beside the box changes, and every ten seconds, so after a pipe is broken further along it can take that long to notice that it no
  longer touches the engine.
- Changed, Pollution of the Realms with `pollutionAreaCap` set: an outlet reads the air every 3 seconds, not at every release, and counts what it has
  released since. Gas that has thinned, or that another outlet put there, is seen at the next reading.
- Fixed (wear mode): a new piston no longer takes over the old one's dry-running time and seizes early.
- Fixed (wear mode), Bank Builder: swapping a standard piston for a Forged Piston now hands the old one back with its wear. Before, it came back as new,
  and the Forged Piston took over its wear.
- Fixed (wear mode): a gasket fitted while the mode is off, on a head that a thrown rod had broken, now leaves a sound head. Before, the head was
  broken again when the mode came back on, and the gasket was lost with it.
- Fixed (wear mode): a stock gasket that was fitted by hand is now lost with a head a rod goes through. Before, it could be had back, new, by breaking
  the head with the mode off.
- Fixed (wear mode): an engine no longer runs for a tick without its saved failures after the mode is switched.
- Fixed (wear mode): switching the mode while players are connected to a server now reaches them at once. Before, their goggles, item wear bars and
  wrecked parts showed the old setting until they joined again. The server and the player both need this version.
- Fixed: reloading sounds, stopping them all or closing the game while sounds play no longer logs `OpenAlUtil: Stop: Invalid name parameter`. The
  cause is a race in Minecraft's own sound engine, which engines' long-playing sounds made easier to hit.
- Fixed (wear mode): battery wear is sent to players only when the figure their goggles show moves.
- Faster on servers: a battery bank is walked once a second for the whole bank (before, once for every battery in it), and placing or breaking a battery
  no longer has every other bank walked again. Switching the wear mode no longer has every engine search every other. An engine with nothing loaded
  to wear is no longer read every tick, a Transmission no longer reads its neighbours' redstone to decide on a shift, and an engine that has not changed
  costs less to check, as does finding geared cranks. None of these was timed.
- Fixed: buttons and levers go onto a Starter or Heavy Starter again. Since 2.1.0, when its outline began to follow its model, neither could be placed
  on it. The outline is unchanged, so on a side of the starter they sit slightly out from the motor.
- Fixed, damaged saves: a starter, supercharger, crankshaft, crank throw, rotor housing, governor, MAF sensor, heat exchanger, reboiler or condenser
  whose save held a number that is not a number (NaN) or an infinity now reads it as zero (a governor's rack position as wide open) instead of
  running with it and writing it back. Sound saves read exactly as before.
- Added, Ignition Coil on rotary engines: it now goes onto a Rotor Housing's spark plug as it does onto a head's, and comes off before the plug. All
  three chambers use it, and each spark with fuel to light spends the same half spark more. New housing state `coil` (default false), so housings
  already built are unchanged.
- New, Radiator (`create_engines:radiator`; copper sheets and fluid pipes round a Create Propeller): touching an engine's crankshaft, a cylinder or a
  cylinder head, it cools the whole engine, and an engine can have several. Its closed loop holds 1000 mB of water or Engine Coolant and uses none
  unless the engine is critically hot, when it boils some off. An Encased Fan blowing at it (up to two blocks of air between) or the speed of a
  moving Sable or Aeronautics structure makes it shed more. While it sheds enough, a basin on top runs heated recipes, never superheated ones, and a boiler on top takes it
  as a heated source. It has its own Ponder page. Engines without one run as before.
- Added, Bank Builder: W and X layouts. W lays three banks (the base face and the faces a quarter turn either side), X all four faces; sneak-use
  cycles inline, vee, flat, W and X before the grade of parts. Inline, vee and flat build exactly as before.
- Changed (wear mode), easier to spot from a distance: a **blown gasket** is now a bright red one, squeezed out all round the head with torn
  tongues sticking out and a glowing hole above it. **Failed apex seals** are now thick pale strips sprung out across all four sides of the
  rotor housing, with a bent length of copper rim. Looks only.

## Changelog for 2.3.0

A feature release, "Wear and Tear": an **opt-in** wear mode (off by default), head gaskets, a Service Kit and apex seals, with a few other changes found
on the way. No ID, key or saved format is renamed or removed. With `wearMode` off nothing wears or fails, no gasket or seal is needed, and an engine
with no gasket fitted runs exactly as it did. Changes to existing builds are listed first.
- Changed behaviour, naphtha: a fluid tagged `c:naphtha` (Create: The Factory Must Grow's, for one) now burns in an engine as a spark fuel just under
  gasoline (37 energy to the mB, 2.9 autoignition, 1.45 air, cold sensitivity 0.7). Before, it did nothing. This mod makes none.
- Changed, blueprints: recording an engine now also records the pipes, pumps, valves and tanks that feed its heads, rotor housings, oil pan and heat
  exchanger (up to 256 blocks), any Black Box set against it and any transmission on the end of its shaft. Blueprints saved before still apply as they did.
- Changed, spectators: a player in spectator mode now sees exhaust, steam and sparks.
- Changed, casings: riveted, louvred and window casings, and casing-clad shafts and cogwheels, now draw their seams by the plate they wear, so a seam no
  longer appears on one side of a joint only.
- **Changed, transmission redstone (existing builds are affected):** Auto can now be picked by redstone, at strength 15. Strength 1 to 13 is now that gear
  (before, 1 was neutral and 2 to 14 were first to thirteenth), 14 is reverse (before, 15), and 15 is Auto. No strength picks neutral any more: set it on the
  panel, with no signal. Check any redstone wired to a Transmission after updating; a lever or torch on one, which gave reverse, now gives Auto.
- Fixed, transmission: while a redstone signal picks Auto, goggles and Display Links say so, and an Auto panel overridden by a signal no longer reads as automatic.
- Fixed, transmission: while a redstone signal picks the gear, the gear dial now shows that gear. The hand setting is kept and shown again when the signal
  goes.
- New setting, `features.wearMode` (default off). On: pistons, connecting rods, head gaskets, apex seals and batteries wear. Wear grows with speed, heat,
  lack of oil and (for gaskets) boost. Worn parts cost power and drag. Every number is a first pass; the tables are in `docs/WEAR.md`.
- Switching the wear mode off puts running engines back at once: saved wear and failures stop counting and are no longer shown, so failed cylinders and
  rotors run again. A fitted gasket is still named and still adds its power. What was saved comes back if the mode is switched on again, except a wreck
  that a new piston or rod went in over while it was off.
- New, head gaskets: `stock_gasket`, `cardboard_gasket`, `rubber_gasket`, `copper_gasket`, right-clicked onto a head. **A fitted gasket adds power with
  the wear mode on or off** (1%, 2.5%, 4% and 6% of each burn's heat when new). With the mode on a head with none ever fitted counts as holding a stock
  one; better gaskets last longer and hold more boost.
- New, failures (wear mode only). A badly worn rod can be thrown: the piston and rod are lost, the head breaks and must be replaced, and the wreck is
  cleared with a Service Kit. A gasket can blow, stopping its cylinder until a new one is fitted. A piston run dry seizes, after about two minutes at 128 RPM (longer
  when slower, and 2.5 times as long for a forged piston), crying out from half way; a Service Kit
  takes the piston out, still badly worn. A rotor's apex seals can fail, stopping all three chambers until new ones are fitted; the wreck drags
  on the shaft, so a single rotor stops within seconds, while a second sound rotor can keep the engine running. Each has its own sound, particles and
  wreck model; a thrown rod burns where there is fuel only with `fuelFire` on. Nothing is thrown, blown or failed on a stopped engine.
- New, Service Kit (`service_kit`, 24 uses): sets light wear (35% or less) back to 10% on a piston, rod, gasket, set of seals or battery, clears a thrown
  rod, pulls out a seized piston, and sneak-removes a gasket. A Create Deployer holding one repairs a lightly worn part on a belt, depot or basin. Held with a
  worn part in the other hand it repairs that part.
- New, Apex Seals (`apex_seals`): right-clicked onto a rotor housing, a new set replaces whatever is there.
- New, worn parts keep their wear as items (component `create_engines:wear`; a part without it is new). Forged Pistons last 2.5 times as long as standard
  ones. The Bank Builder fits gaskets and uses only unworn parts. A schematic of a head with a gasket prices the gasket.
- New, batteries (wear mode only): drawing on one slowly lowers what it holds, down to half at worst, never to nothing; each size has its own weakness.
  Its goggles show the wear from 0%, with a decimal below 10%.
- New, readouts: goggles show each part's wear; the Display Link has an engine wear source (`engine_wear`); the Black Box records the build's wear and
  each failure.
- New, Ponder: "Wear and Tear".
- New saved keys (all absent or zero on older worlds): `PistonWear`, `RodWear`, `Thrown`, `Seized`, `Gasket`, `GasketWear`, `Blown`, `Broken`,
  `StockFitted`, `ApexWear`, `ApexFailed`, battery and Black Box `Wear`, engine summary `Wear` and `Failures`.
- New, knock (wear mode only): a spark engine whose boost lights the charge early wears its pistons faster, from 4% of the burn lost; from 7% the
  cylinder pings, and goggles say the piston is knocking. At the worst knock and 128 RPM a standard piston wears out from knock in 20 minutes, a Forged
  Piston in 50. Knock never breaks a part by itself. A rotor does not knock.
- Known limit (wear mode), to be fixed in 2.3.1: a worn battery or rotor housing that is broken and placed again comes back as new, failed apex seals
  included. A thrown rod's wreck is likely cleared the same way; its rod and piston stay lost.
- Known issues (wear mode only), found by reading the code and to be fixed in 2.3.1: a new piston can take over the old one's dry-running time and
  seize early; a gasket fitted to a head that broke before the mode was switched off can be lost when the mode comes back on; and for one tick after
  the mode is switched, an engine can run without its saved failures.
- New sound events: `apex_fail`, `gasket_blow`, `piston_seize`, `rod_thrown` and `seize_warning`.
- Not in this release: spark plug wear and turbocharger wear (their rules are written and tested but no engine reads them).
- New logo.
- `compat/manifest.txt` has 48 lines added and none changed or removed; `compat/behaviour.txt` has 61 lines added (the `wearMode` default and naphtha,
  which had no baseline) and none changed.

## Changelog for 2.2.0

A feature release, "Charge": the Dry Cell and Large Battery, a reserve setting for batteries, a starter that turns a spark engine from the batteries,
and two parts that spend charge, the Injector Assist and the Ignition Coil, with fixes found on the way. No ID, key or saved format is renamed or
removed, and no setting is added. Two things change for existing builds and are listed first.
- Changed behaviour, batteries and other mods' wires: every battery now offers Forge Energy on all faces, take only (a wire can draw the bank's
  charge that is not a reserve, at 200 FE to the spark; it cannot fill a battery). Before, no other mod could touch a battery. Nothing happens
  unless a wire from another mod is touching one. (Release record Exception 2.12.)
- Changed, parts on a moving structure: a part on a Sable/Aeronautics structure is posed every frame and never skipped for being out of view, as in 1.4.
  2.0.1 and 2.0.2 skipped parts the camera could not see and parts still froze. It costs frame time with large contraptions, and changes nothing in
  the simulation. (Exception 2.13.)
- New, Dry Cell (`create_engines:dry_cell`): 100 sparks, half a Battery, and the cold does not touch it. Recipe (shapeless): zinc ingot, copper sheet and
  redstone. Medium weight on a structure.
- New, Large Battery (`create_engines:large_battery`): 800 sparks, four Batteries in one block, but the deepest cold holds back up to three quarters
  of it. Recipe: three Batteries and a brass casing (`BB` over `BC`). Heavy on a structure.
  Batteries of all three sizes that touch are one bank (capacity adds up, the lamps show each one's charge, a Comparator reads the bank), with 53
  models each for the joins. The plain Battery is exactly what it was: 200 sparks, half lost to the cold. Goggles on any battery say how many sparks it holds.
- New, reserve batteries: a Wrench on a battery toggles it as a **reserve** (sneak with it still picks the battery up), said on the action bar. A reserve is kept
  for **essential** draws (a spark plug, a starter) and is closed to optional ones (an assist, a coil, another mod's wire); an essential draw takes
  from the open batteries first, and an Alternator's charge fills a reserve first. With no reserve set, every draw and fill is the even share it always was.
  Saved key `Reserve` (written only when set). Goggles say how many of the bank are reserves.
- New, starters from the batteries: on a spark engine with charge in its batteries, a Starter or Heavy Starter with nothing on its input turns the engine over at 48 RPM
  when it has a redstone signal, spending charge. A flat bank or a compression engine still needs rotation, and a starter with rotation behaves as before. Goggles say when
  it is spending charge. Saved keys `DrawingCharge` and `ElectricReady`.
- New, Injector Assist (`create_engines:injector_assist`): right-click onto a head (or precision head) that has an injector. Each shot spends half a spark: ignition delay
  x0.85, burn duration x0.8, and the injector's limit x1.5. With no charge to spare, or no injector, the shot is exactly the old one. Recipe: electron tube over brass
  sheet, fuel injector, brass sheet over redstone. New head state `assist` (default false).
- New, Ignition Coil (`create_engines:ignition_coil`): right-click onto a head that has a spark plug (it says so otherwise). Each spark with fuel to light spends half a spark more: the
  lean limit x0.7, burn duration x0.9, and soot narrows the rich limit by 0.4 of what it did. Pre-ignition is unchanged. With no charge to spare the spark is the plug's own, bit for bit.
  Recipe: spark plug over copper sheet, redstone, copper sheet over brass sheet. New head state `coil` (default false). Neither part applies to rotor housings.
  The dyno rates them only while the bank can spare the charge; the scanner counts one only with the part it sits on.
- New, Ponder: "Batteries: Three Sizes" (with the reserve step), "Spending Charge: Injector Assist and Ignition Coil", and the starter pages say the battery start. The fuel buckets
  open on "Choosing a Fuel", then the refinery, then the Basin page (renamed "Making Fuel in a Basin"); the ingredient fluids keep only the Basin page.
- New, goggles: the crankshaft shows the oil the engine is using in mB a minute (new synced key `OilUse`, 0 when absent); a part that cannot go on says why ("Fit an injector first").
- Fix, alternators: alternators that touch an engine's alternator now charge its batteries too, down the chain.
- Fix, rebuilding a running rotary: an engine rebuilt while it ran (a battery added to its bank) gave all three chambers of a rotor the first chamber's gas and lost speed. It now matches them one by one.
- Fix, flywheel goggles: a Cast Flywheel on a Sable contraption claimed a readout it had not written, which crashed the goggle overlay (it came from 2.1.0). The client audit now checks it.
- Tests added: `BatteryEnergyTest`, `ChargePriorityTest`, `IgnitionCoilTest`, `InjectorAssistTest`, more `BatteryTierTest` and `BatteryModelsTest`, and GameTests `BatteryDepthGameTests`,
  `BatteryPriorityGameTests`, `BatteryTierBlocksGameTests`, `IgnitionCoilGameTests`, `InjectorAssistGameTests`, `RebuildKeepsSpeedGameTests`, an alternator chain, oil use through the sync.
  `compat/manifest.txt` has 23 lines added and none changed or removed; `compat/behaviour.txt` has 67 lines added (biodiesel, a 2.1 fuel with no baseline) and none changed.

## Changelog for 2.1.0

A feature release, "Twin Mass": a Dual-Mass Flywheel, a charge-rate dial on the alternator, new fuel character (biodiesel, plant oil, spill fire), a way for an
addon to add a flywheel of its own, outlines that follow the models, and changes to existing behaviour (the spark-fuel rule, biodiesel, plant oil and the default flywheel masses), each listed as "Changed behaviour".
No ID, key or saved format is renamed or removed; everything else is new.
- Changed behaviour, spark fuels: an engine with **no spark plug and no pilot shot** no longer runs on a fuel that needs a spark
  (gasoline, kerosene, ethanol, methanol), however much boost has heated the charge. Before, a plugless engine with enough
  superchargers or turbos lit them by compression, at several times the power, with no plug, battery or timing. A plug-fitted engine
  is unchanged (heat past the autoignition point is still pre-ignition, which costs power), and so are diesel, plant oil and used oil
  and an engine lit by a pilot shot. Six lines of the behaviour baseline moved (plugless blown kerosene).
- New, Dual-Mass Flywheel (`create_engines:dual_mass_flywheel`): a flywheel built as two masses on a spring pack, on the crank line
  like the Cast Flywheel. The primary mass (0.45) joins the crank, so it sets rev response, spool and starter load; the secondary
  mass (1.4) joins only the speed ripple the network sees, and only above the spring pack's resonance (48 RPM, full from three times
  it). It is never worse than a plain flywheel of its primary mass, is the weaker part for a slow, heavy engine (a Cast Flywheel
  still suits that), and suits a fast, quick-revving or boosted one. An end-game part. Recipe (mechanical crafter): 2 Cast
  Flywheels, a precision mechanism and 6 brass sheets. The Cast Flywheel is unchanged. The secondary
  disc is drawn lagging the primary through the resonance, for looks only; nothing about the rating depends on it. Three new server
  settings: `dualMassPrimaryInertia`, `dualMassSecondaryInertia`, `dualMassResonance`. The flywheel has a spring-pack dial (a value
  box, nine settings, "Standard" in the middle and what the settings above give): softer resonates lower and isolates less, stiffer
  resonates higher and isolates more (32 RPM and 1.12 at the softest, 72 RPM and 1.75 at the stiffest), so neither end is better at
  every speed. It is a blueprint dial (`spring_pack`), and the flywheel's goggles show the setting, its resonance and secondary mass.
- New, readouts: the goggles of an engine with any flywheel say what ripple it has and what it would have without the flywheel
  mass, and what share of the rating that keeps; a Dual-Mass Flywheel adds how much of its secondary mass is isolating now. A new
  Display Link source, Engine Smoothness, on every crankshaft block. Information only. The flywheel's Ponder page gained two texts.
- New, alternator charge rate: a value box sets the alternator to 25, 50, 75 or 100% of its output. The charge, the Forge Energy
  and the stress on the shaft all scale with it, so a lower setting is a lighter load for a smaller charge. 100% is the default
  and what every alternator did before; an alternator saved before reads as 100%.
- New, for addons and packs (API 1.2): `PartBlocks.flywheel` makes a flywheel block of your own, and a new `flywheel` data map
  (`primary_inertia`, optional `secondary_inertia`) gives it its masses. A flywheel block no entry names adds nothing, and no block of this mod is
  one. The example addon has a Racing Flywheel and a test that runs an engine with it. See ADDONS.md, DATA.md and API.md.
- Changed, outlines: the selection outline and collision of thirteen existing parts now follow their models instead of one cube
  (alternator, black box, governor, flare stack, starter, air intake, exhaust outlet, turbocharger, cam lobe, crank throw, and the
  body of a throttle, a MAF sensor and a heat exchanger), and the flange on the end of a pipe arm is a little wider. No engine's
  numbers move; what you can aim at and stand against does.
- Fix, advancements: the milestones that read engine speed now use the speed the engine makes under its own power, so an engine
  held up to speed by a starter or another source no longer earns them.
- Changed behaviour, flywheel masses (deliberate): the default `flywheelInertia` goes from 1.5 to 2.5 and `castFlywheelInertia` from 1.0 to 1.6, because two
  Create Flywheels on an inline-4 only took its roughness loss from 11.3% to 5.4%. Only the config default moves: a world whose config file already
  holds a value keeps it, and a fresh one spins up more slowly and needs more starter effort (release record Exception 2.8).
- Changed behaviour, biodiesel (deliberate): biodiesel (anything in `c:biodiesel`, such as Create: Diesel Generators' biodiesel,
  which is also in `c:diesel`) used to burn as diesel exactly. It is now the clean diesel: 33 energy to the mB (diesel is 36), half
  diesel's soot, and no sulfur for the Pollution of the Realms compat. Its autoignition, air and cold figures are diesel's, so it
  lights and starts the same; an engine on it makes about a twelfth less power for the same fuel flow, and its exhaust is cleaner.
  Anything in `c:diesel` alone is unchanged.
- Changed behaviour, plant oil (deliberate): plant oil becomes the tolerant, dirty fuel. A cold block costs it less: its cold
  sensitivity goes from 1.5 (the worst of the common fuels) to 0.9, so a stone-cold block burns 89% of its heat release against 82%
  before (diesel 88%, gasoline 90%). Its soot and sulfur go from 1 to 1.3, so it makes more pollution than diesel. Its energy, air
  and ignition are unchanged. Fourteen of the forty seeded engine trajectories in `compat/trajectories.txt` moved with it.
  (A fuel-level tolerance for a poor mixture was not built: nothing in the simulation takes a mixture tolerance per fuel.)
- New, spill fire by fuel (a new server setting, `fuelFireByVolatility`, on by default; `fuelFire` must also be on): a spill of
  fuel lying in the world now burns by how flammable the fuel is. Gasoline and methanol (flammability 2.0) catch at once and burn off
  in a quick wave (about two ticks a block), ethanol (1.5) a little slower, and diesel, biodiesel, kerosene, plant oil and used oil (0.5)
  are slow to catch (they can fail a try and need another), six ticks a block, so they are safer to store and slower to spread. Before, every fuel burned
  alike at three ticks a block. It only reads fuel lying in the world as a fluid block: an engine's tank and a running engine are
  never touched. Off, every spill burns alike as in 2.0.2. A fuel gets its own figure with the new optional data map key
  `flammability` (default 1, which is how every fuel burned before).
- New, Ponder page "Choosing a Fuel" on the plant oil, diesel, gasoline, kerosene, ethanol and methanol buckets: what each fuel is for.
- New, fuel tooltips: a fuel's tooltip now also says when its exhaust is dirty or cleaner than diesel's and how a spill of it burns
  (volatile, a little slower, or hard to light). Information only.
- New, setting `meterAllHeads` (off by default): with it on, setting the fuel metering of one cylinder head (or rotor housing)
  sets every other injector of that engine to the same figure. Each head keeps its own dial and can be changed alone afterwards;
  heads held by a MAF sensor or a closed fuel rack are left alone, and the Timing Tool's tune mode still sets each head on its own.
  Off, nothing changes and no engine is rewritten.
- Tests added: `FuelCharacterTest`, `MeteringFollowGameTests`, three more `FuelFireGameTests`, and the fuel data entries are now
  checked against their constants. Guards moved by hand for the two fuel changes: the fuel line of `compat/manifest.txt`, fourteen
  lines of `compat/trajectories.txt`, `ThermalTest`'s cold-burn ordering, `FuelSpecTest`'s soot figure, and the biodiesel assertion in
  `EngineGameTests` (release record Exception 2.9).
- Tests added: `DualMassTest`, `FlywheelSpecTest`, `PluglessBoostTest`, `BatteryTierTest`, `ChargeRateTest`, `HitboxFitTest`, the
  dual-mass model tests and `SpringPackLagTest`, a property and a config-extremes case for the dual-mass settings,
  `BatteryTierGameTests`, GameTests for the flywheel readout, the data flywheel, the charge-rate dial and the v2.0.0 world fixtures
  (`engine_v2_0_0_*.snbt`, which an old engine must still load and run as before).
  `compat/manifest.txt` has lines added and none changed or removed; `compat/behaviour.txt` has the six lines above moved by hand.

## Changelog for 2.0.2

A small patch for 2.0.1: more ways to make plant oil and engine oil, two fuel recipes that cost differently, and a longer Heat
Exchanger Ponder page. No ID, key or saved format is renamed or removed. Four existing recipes change, listed first.
- Changed behaviour, used-oil recycling: engine oil from used oil over a superheated burner now takes used oil and charcoal
  only (no clay) and returns 400 mB of engine oil (was 300 with clay). The heated recipe now also takes the clay ball, so adding
  clay over a superheated burner runs the heated recipe instead.
- Changed behaviour, ethanol: the superheated recipe no longer takes sugar (it is 250 mB mash and a fermenting item, still 70 mB
  of ethanol), and the heated recipe now does. Over a superheated burner, add sugar to run the heated recipe.
- New, plant oil: two sunflowers, four cocoa beans or six dried kelp press to 50 mB of plant oil each, in a basin with a
  press, beside the six seeds (100 mB) and two saplings (50 mB) that already did. None of the new ones gives more per item than
  a sapling.
- New, engine oil: 250 mB plant oil with a magma cream, heated, makes 250 mB of engine oil (as with a slime ball); 250 mB plant
  oil with two clay balls, heated, makes 200 mB.
- Ponder: the Heat Exchanger page says how to get the most heat (more burning cylinders on one exhaust; one exchanger per
  exhaust). Two new lines were added, so the boiler line is now `create_engines.ponder.heat_exchanger.text_8` (was `text_6`);
  these are generated text keys, not saved data.
- Fix, Create Aeronautics: the 2.0.1 fix for pistons, rods and cams freezing on a moving structure tested the part against the
  wrong origin. Sable draws a structure inside a Flywheel embedding whose origin is the structure's plot, and the camera's view
  is relative to the main origin, so the part was called out of view from most angles and animated only when the camera happened
  to face the right place (it stopped and resumed). The part's real position is now taken against the main origin. Drawing only;
  no engine's numbers move. Not seen in a running game yet (see the release record).
- New, for finding a bug: starting the game with `-Dcreateengines.animationDiagnostic=true` logs once a second why one cylinder
  is or is not animating, with the camera's distance and the angle off its view. Off by default; changes nothing that is drawn.
- Create Ultimate Factory is named in the README and this page as a recommended companion. Nothing depends on it, and the two
  have not been tested together.
- Tests added: `PlantOilSourcesTest`, `EngineOilSourcesTest`, `AnimationDiagnosticGameTests` (the diagnostic's report and the in-view test); `FuelRecipeGameTests` follows the ethanol and used-oil changes, and `SableGameTests` the corrected in-view test.
  `compat/manifest.txt` has 5 lines added and 4 changed (the four recipes above).

## Changelog for 2.0.1

A patch for 2.0.0: Create Aeronautics fixes, finer control of thin air and pollution, Create: Diesel Generators fuels, a Heavy
Starter Ponder page, a fix for a turbocharger that could run away, and fuel that burns when lit. No ID, key or saved format is
renamed or removed. Three behaviours change by default, listed first.
- Changed behaviour, thin air: the thinnest air an engine is given is now a quarter of sea level (was a fifth). Engines below
  about y 1800 are exactly as they were; above that they get a little more air than in 2.0.0 (the baseline sweep of a six-cylinder
  spark engine in the thinnest air starts at 0.48, was 0.08). This is `compat.altitudeFloor`, which can be set back to 0.2.
- Changed behaviour, pollution: the default `compat.pollutionRate` is 0.25 (was 1.0), so a new config puts out a quarter of the
  gas. A config file that already holds a value keeps it. The rate's meaning is unchanged: 1 is the full amount.
- Changed behaviour, fuel fire: liquid fuel lying in the world now burns. A pool of one of this mod's fluids that engines
  burn (plant oil, diesel, gasoline, kerosene, methanol, ethanol, used oil; not engine oil, sugar mash, glycerin or coolant) that
  has fire, lava, magma, a lit campfire or burning fuel beside it catches within a moment and burns off block by block, a few
  ticks apart, leaving fire where it was. A source block on top of a pillar burns out instead of pouring for ever. Fuel inside
  tanks, pipes and engines is not a block and does not burn. `compat.fuelFire` (default on) turns it off, and fuel then lies
  there as it did in 2.0.0. Every fuel burns alike; none is harder to light than another.
- Fix, turbochargers: a big or stacked engine could throw a turbo's wheel far past its boost limit in a single tick, and the extra
  intake pressure made still more heat, until the boost was tens of bar and then not a number. The wheel's energy is now held to
  that of one atmosphere above the limit (a wastegate that is working never lets the boost that high, so a normal turbo is
  unchanged), and a wheel that is not a number is stopped.
- New, pollution (only with Pollution of the Realms installed; nothing is read back into an engine): `compat.pollutionAreaCap`,
  off by default (0). Set above 0, an outlet stops releasing while the 7 by 7 by 7 block cube in front of it already holds that
  many steps of carbon and sulfur together, and starts again as the gas thins, so a factory stays hazy instead of growing
  unlivable. 150 is a starting guess (about 15 percent of the cube's capacity), not a tuned number, and the cube counts blocks,
  not the chunks the pollution mod itself counts, so it may be reworked.
- New, Create Aeronautics: with Sable installed, the air an engine breathes is Sable's own air pressure at its height, so a
  datapack that changes the dimension's pressure curve changes the engine. If Sable does not answer, the height curve is used
  and one warning is logged. `compat.sableAirPressure` (default on) turns it off.
- New config, `[compat]`: `fuelFire` (true), `sableAirPressure`, `altitudeStart` (128, -64 to 100000), `altitudeScale` (1200, 1 to 100000),
  `altitudeFloor` (0.25, 0.01 to 1), `carbonRate` and `sulfurRate` (1.0, 0 to 10, each on top of `pollutionRate`),
  `pollutionAreaCap` (0, off; 0 to 100000) and `pollutionEngineCeiling` (0, off; the most steps of each gas one engine may release per minute).
  The defaults leave the height curve as it was in 2.0.0, apart from the floor above.
- Fix, Create Aeronautics: the pistons, rods, cams and rotor of an engine on a moving structure froze while its shaft kept
  turning. Flywheel tested the part's position in the structure's plot, millions of blocks from where it is drawn; on a
  structure the part is now tested where it really is.
- Fix, crank and shaft alignment: the crank is turned from Flywheel's clock, which Create's shafts use, instead of Create's
  animation clock, which differs by however many ticks passed before the world was joined. The crank now stays lined up with
  the shafts around it at high speed. This is drawing only; no engine's numbers move. It needs a new access transformer for
  `LevelRenderer.ticks`.
- Fuels: Create: Diesel Generators' diesel, biodiesel, gasoline, ethanol and plant oil (and their flowing forms) are added to
  the `c:diesel`, `c:gasoline`, `c:ethanol` and `c:plantoil` fluid tags as optional entries, so they burn in these engines and
  the tags still load without that mod. Only the tags were checked; a game with that mod has not been run.
- New Ponder page for the Heavy Starter (it had none).
- Tests added: the turbo's runaway ceiling (`TurbochargerTest`), fuel fire on and off (`FuelFireGameTests`, `ConfigMatrixTest`,
  `SharedStateConcurrencyTest`), air pressure and curve (`AltitudeTest`), config extremes for the new settings (`ConfigMatrixTest`,
  `SharedStateConcurrencyTest`), gas rates and the engine ceiling (`EmissionsTest`), the area cap (`PollutionGameTests`, run with the mod), crank phase (`RenderRotationTest`), the Heavy Starter page
  (`PonderCoverageTest`), the optional fuel tags (`DieselGeneratorsFuelTagsTest`) and two Sable GameTests (pressure falls with
  height; a part on a structure is in view where the structure is). `compat/behaviour.txt` changed on three lines (the altitude at 5000 and two thin-air sweeps), all from the floor.

## Changelog for 2.0.0

**Open Throttle.** Methanol and kerosene to burn, and a public API for addons to build their own engines and parts. It is the
release where the mod becomes a platform (a public API, engine types from other mods, parts as data), and 2.0 is the one
release that breaks the 1.x promise, so the cleanup that needed breaking is done here. Every world, config and advancement
from 1.x carries over. These change how something that already exists behaves or is named, each marked "Breaking" or "Changed"
below: advancement IDs, config files and groups, how many intake and exhaust openings an engine needs, thin air above y 128,
where casing dye is stored, what a battery and a starter draw, a starter on a hand crank, a sensor beside a camshaft, the power
a dry rotary engine offers its line, a wrench on a framed blueprint, and a refining column taking water and logs. Everything
else is new.
- Breaking, advancements: the 110 advancement IDs of 1.x are gone. The tab is regrouped into tracks and each row is
  `<track>/<row>` (for example `builder/vee_engine`; the tab root is `root` and `chief_engineer` is unchanged): 64 rows plus the
  root. The 46 hidden advancements are deleted, and `driveline/every_gear` is now shown. A player's progress carries over by
  itself, silently (no toast, chat line or sting), the first time they load in 2.0. A datapack, command or other mod that names an
  old ID breaks.
- Breaking, config: the server file is now `create_engines-v2-server.toml` and the client file `create_engines-v2-client.toml`.
  Server `[engine]` is split into `[calibration]` (`stressPerTorque`, the inertias, `bearingFriction`) and `[limits]` (how far the
  scanner follows a crankshaft, a manifold or a coupling); `[balance]` and `[features]` are unchanged and `[compat]` is new.
  Client `[effects]` keeps `particles` and `density` (were `engineParticles` and `effectDensity`) and a new `[volume]` holds
  `bang`, `engineNote`, `mechanical` and `boost` (were `bangVolume`, `engineNoteVolume`, `mechanicalVolume` and `boostVolume`).
  The first time a 2.0 file loads it reads the 1.x file beside it, copies every value across and logs what moved; the 1.x files
  are left as they were. A pack's `defaultconfigs/create_engines-server.toml` no longer applies: ship the `-v2-` file. The
  presets still copy over.
- Changed behaviour, breathing: an engine's intake and exhaust openings now have diminishing returns (`1 - e^(-2.3 r)` for `r`
  openings per head), and an opening that touches another counts half. One opening per head breathes at about 90 percent (was
  100), two at about 99, and one opening for two heads at about 67 (was 100). Every engine with fewer than about two openings
  per head makes a little less power, mostly at the top of the rev range (a six-cylinder sweep: peak torque 6.1, 7.6 and 7.9
  with the openings at 0.2, 0.5 and 1.0). The constant is a first choice.
- Changed behaviour, thin air: above y 128 an engine's intake charge falls with height, by a factor of e every 1200 blocks, to a
  floor of 0.2 (about 0.85 at the build limit), so a naturally aspirated engine loses power as it climbs and boost offsets it.
  It uses the block's height, in any world. Engines at or below y 128 are exactly as they were. `compat.altitudeThinning` turns it
  off. The numbers are a first choice (one measurement: a four-cylinder crude engine lost 43 percent of its peak torque at a density
  of 0.7).
- Changed, casing dye: the dye of a clad cylinder, crankshaft, crank throw, rotor housing, camshaft, cam lobe, manifold, cased
  shaft and cased cogwheel (all four casing styles) is no longer a block state but is kept in the part's block entity. A pipe has
  17 times fewer block states, which is what costs memory. A world saved in 1.x keeps its dye: it is read out of the saved chunk
  when the chunk loads. A part inside a saved moving contraption, and parts in saved structure or schematic files, lose their
  tint (the part itself works as before). The manifolds gained a block entity that holds only the dye. Plain Engine Casing
  blocks keep the dye as a state, as before.
- The platform, engine types: a mod can register an `EngineSourceProvider` with a `TorqueSource` and put its own kind of engine on a
  crankshaft, with a scanner watch on its blocks, goggle lines, and a rebuild when a watched block changes. The rotary chamber now
  runs on the same seam, with no change in how it behaves. A source can be attached to an intake or exhaust network (`Breather`) so
  turbochargers, superchargers and intercoolers act on it. A block a provider claims within reach of the crankshaft is recorded in
  blueprints, and the server accepts it in a pasted blueprint while the provider is installed (never another mod's block
  otherwise). `AbstractTorqueSource` is a base class that answers everything but the work a source does.
- The platform, frozen API: `com.createengines.api` is version 1.1.0 under its own semantic version (`ApiVersion`, read at run time
  so an addon sees the installed version, `isAtLeast` for later features). 1.1 added `PartBlocks` (make and register a cylinder
  or cylinder head block of your own, and read which part effect a block names) and `EngineBuilding` (time a cam lobe from code),
  so an addon never has to name an internal class. `examples/racing-addon` is a separate project that builds against the jar
  using only that package, adds a Racing Cylinder and runs its own GameTests. A guard test holds every public declaration, and
  another holds the names a KubeJS script uses (the `CreateEnginesEvents` events, the `CreateEngines` global and the fuel and
  `part_stats` keys). Methods that were internals (`reportFailuresTo`, `reportSourceFailure`, `blockChanged`, `sourcesFor`) moved
  from `api.EngineExtensions` to `engine.EngineProviders`; they were for the mod and its tests. The 1.4 preview parts are frozen
  as they were.
- The platform, parts as data: the four precision parts (bore, head, piston, injector) are `part_effects/<part>.json`, each a set
  of optional scales from 0.1 to 10 (`compression_ratio`, `breathing`, `ignition_delay`, `burn_duration`, `friction_static`,
  `friction_viscous`, `inertia`, `injector_flow`). The shipped files hold the old numbers exactly. A pack changes a part by providing
  the same path; a broken file is logged and the part keeps its built-in values. The rotary chamber is retuned through the
  `part_stats` data map with an entry for `create_engines:rotor_housing`; with no entry nothing changes. The two cam profiles are
  data too (`cam_profiles/basic.json` and `rotary.json`, the shipped files equal the old curves; they time the simulation on
  the server, and the valves a client draws keep the built-in shape). A third tier is a block of an addon's own that names a
  `part_effects` file of its own through the new `part_effect` block data map (`Cylinder` takes the extra effects after the four
  precision parts). A pack cannot make a block, so the block comes from an addon. `/ce parts` lists the cam profiles and `/ce
  dump` writes the mods, API, config, fuels and parts reports to one file for a bug report.
- Pack makers: `/ce` (game master) with `help`, `config`, `fuels`, `parts` and `api`, and `/ce preset <casual|standard|expert>` (admin)
  to apply a preset and save it. A data-pack fuel with an impossible number is warned about at start-up (the fuel is still used as
  written). New guides in the repository: `PACKS.md`, `CONFIG.md` (every setting with default and range, checked against the source by a test),
  `DATA.md` and `ADDONS.md` (its example addon is built and run with the mod).
- Create Aeronautics: the thin-air rule above is the compat. The engine blocks also weigh something on an aircraft: weights
  for Sable are data (`sable/physics_block_properties`, over four block tags `create_engines:weight/*`: the cast flywheel 4.0;
  cylinder, crankshaft, turbochargers, superchargers, heat exchanger, battery, heavy starter and transmission 2.0; precision
  cylinder, rotor housing, alternator and sump 1.5; pipework 0.5). On a structure, a battery's biome cold, the rain on a hot head,
  the water an engine stands in and the gas Pollution of the Realms is given use the world where the structure is and not its
  plot (without Sable nothing changes). A new Ponder page, `moving_engine`, explains it. The GameTests run with Aeronautics 1.3.2
  and Sable 2.0.6. By hand (on Aeronautics 1.2.1), one precision V-twin on one wheeled contraption ran, drew correctly and
  survived a save and reload. Other engine types, propellers and flying contraptions, an engine sinking, assembling with the
  engine running and multiplayer are not tried, and the client audit with Aeronautics loaded is not green yet.
- Pollution of the Realms (optional, mod id `adpother`, tested with 9.1.14.0): with it installed, a running engine puts carbon in
  proportion to the fuel it burns, and sulfur in proportion to how dirty the fuel is, into the air in front of an open, unflooded
  exhaust outlet. Rich-running soot that no Soot Trap caught adds carbon; a Soot Trap takes it off, so a trap visibly cleans the air.
  `compat.pollution` (on or off) and `compat.pollutionRate` (0 to 10) control it. The fuel data map gains an optional `sulfur`
  (missing means the fuel's soot factor, so every 1.x fuel map loads and releases what it would have). Nothing in the engine reads
  any of it. The rates (0.5 carbon and 0.25 sulfur steps per mB) were chosen from one diesel engine at one speed; tell us if it is
  too thick or too thin. Without the mod, none of this loads.
- Fix: an engine coasting under water no longer lets exhaust gas out through a mouth with fluid in front of it (with Pollution of
  the Realms installed).
- New fuel, Kerosene (`kerosene`, with a bucket and the tag `c:kerosene`): the cut between diesel and gasoline. A spark fuel
  (it needs a plug and cannot be lit by a diesel pilot shot) with 38 energy to the mB (diesel 36, gasoline 40), a touch slower
  to warm in a cold block than gasoline, and it holds out against a hot, boosted charge better than gasoline (it lights early past
  3.6, gasoline past 2.7). Make it in a refining column over a heated base with glowstone dust in the slot (1000 mB of diesel
  makes 1100 mB at speed 0.85) or in a basin (250 mB of diesel and a glowstone dust over a heated blaze burner make 250 mB). A
  column now goes the way of the catalyst in its slot, so diesel with blaze powder, or an empty slot, still makes gasoline and
  a column that runs out of glowstone keeps its route.
- New fuel, Methanol (`methanol`, with a bucket and the tag `c:methanol`): the boost fuel with the least in the bucket. A spark
  fuel with 22 energy to the mB (the least of any fuel; ethanol is 27), so an injector has to pass about 1.9 times the usual flow
  for the same air, and it is the slowest to warm in a cold block. In return it cools the charge more than any other fuel, leaves
  no soot and no sulfur, and a hot charge will hardly light it early (past 6.5; ethanol 5.0). On a dyno rig it makes about 3
  percent more peak power than ethanol, unboosted and on a turbo, and about the same as gasoline: a small edge for a heavy fuel bill,
  not a power step. Make it from water and logs (any log that burns) over a superheated base, as over a big engine's Exhaust Heat
  Exchanger: 250 mB of water and a log make 60 mB in a basin, and a column makes 264 mB from 1000 mB of water, a log to each 250 mB.
  Neither new fuel is in the pinned `fuel.json`; they come in through their tags, so `/ce fuels` reports them "from the tag", and a
  pack can still give either a data map entry of its own.
- Changed, refining column: because water and logs are now a route, a column accepts water as feed and logs in its catalyst
  slot (before, it rejected both). With no log in the slot it makes nothing and uses none of the water. A basin of plain water is
  told no hint about a column.
- Battery depth: batteries that touch are one bank, like tanks and item vaults. Capacity is the sum, charging and drawing share
  across it, and an engine or alternator touching any one of them reaches all of them. A lone battery is a bank of one with the
  numbers it had. Each battery shows what it joins to (a model for each of 32 combinations, no seam) and four lamps on each free
  face of the lid light with that battery's own charge. A comparator on a battery reads the bank's charge, 0 to 15. The goggles show the
  bank's size and charge, the rate it is filling or draining, the time left at that rate and whether it is cold.
- Changed, cold battery: a battery's coldness is its biome's temperature less a heat source beside it (a block heater, a heat
  exchanger). A cold battery keeps back up to half of what it can deliver (the charge stays in it), and a cold engine block makes
  each spark cost up to twice as much charge. `features.batteryCold` turns it off (the casual preset does).
- Changed, cranking draw: a starter turning a spark engine that has a battery draws 0.15 sparks a tick from it (up to twice that
  cold), and nothing from an empty bank. Compression engines and engines with no battery are as they were. A flat battery does not
  slow the cranking. `features.crankingDraw` turns it off (the casual preset does).
- Changed, starter on a hand crank: a starter whose shaft is turned by a Create hand crank engages without redstone, so a flat
  battery is a problem to work around. One on a motor still needs redstone.
- Alternators and boost: alternator goggles show the charge made a second and the share of the engine's rated torque it takes,
  and with several alternators on one engine each says how many there are and its share. Turbocharger and supercharger goggles
  show "Working at N% of its boost limit", so the limit and anti-lag dials can be set by reading.
- Turbocharger blow-off is now a burst and a thinning jet of air (longer and fuller for more boost), and the wastegate chuff
  has a small grey puff off the turbine end. Particles only: no rating changes.
- Transmission, Auto shift profile: a second dial under the gear's, Economy, Normal or Sport (default Normal), changes where
  Auto downshifts and climbs and how long it waits. Normal is exactly the old behaviour, so existing transmissions shift as they did.
- Black Box, Replay: a dial on the box (5 seconds a notch, the whole ten minutes) shows the state, speed, load, warmth and fault
  at that moment in the goggles while the tape runs on. The tape now keeps the fault second by second.
- Display Link: new sources Engine Boost and Engine Rated Torque (every crankshaft block), Battery Charge (a percentage or a
  progress bar), Engine Fault (every crankshaft block) and Transmission Gear (the transmission).
- Noise-cancelling headphones (`headphones`): worn in the head slot, or in Curios' head slot when Curios is installed. Everything
  the wearer hears from the world, this mod's sounds included, is rolled off at the top and turned down, never silenced. The
  game's music, menu and interface sounds and voice chat are left alone. Three iron sheets, two brass sheets and two wool make a
  pair. It is client-side, uses OpenAL's low-pass filter (a volume cut only if the device lacks it) and has a Ponder page. The
  filter numbers are a first choice, not tuned by ear.
- Photosensitive mode: a client setting, `effects.photosensitive` (off by default), takes out everything that flashes or flickers:
  the flash and fireball of a firing, the flame and sparks at the exhaust and intake, and the glowing gas and flame tongues inside
  each cylinder. Smoke, steam and sound are unchanged.
- Jade: with Jade installed, looking at a crankshaft, cylinder, cylinder head or rotor housing shows the engine's state, speed,
  boost (when it has any) and whether it is running rough or failing, in the goggles' words. Optional. Compatibility rows now also
  cover Iris, Sound Physics and AmbientSounds, and a test row can run the alternator's Forge Energy output against another mod's
  energy blocks.
- Visual, crank lines: a crank, its pistons and rods, a rotor's eccentric and a rotor housing's effects are now drawn in step with
  the Create shafts and cogwheels joined to them. Create gives every shaft a phase of 22.5 degrees on half its lines and jumps the
  instant a speed changes; the crank had neither, so it sat a quarter-step off on half the lines and was out of step for good after
  any speed change. It now matches the phase and jumps to the nearest quarter turn with them. The simulation does not read the
  drawn angle.
- Visual, cast flywheel: redrawn as a thin spoked wheel (the mass and place on the crank line are unchanged), and now drawn in
  Ponder and with Flywheel off, where only its shaft showed. Its shaft no longer flickers where it meets the collars. The air
  intake and exhaust outlet are redrawn too.
- Changed, framed blueprint: a wrench on a frame that holds a blueprint now turns the drawing a quarter at a time (on a joined
  sheet too), where it used to turn the frame. A frame with nothing to show is wrenched as before. New saved key `Turn`.
- Fix: the dials on one block no longer act as one. Create sends a setting to the first value box with a matching network id, so
  the second dial on the throttle, the oil sump, the transmission and the rotor housing (its fuel metering and throw angle) used
  to change the first. Each dial has its own network id and clipboard key now.
- Changed, sensors: a sensor beside a camshaft block no longer closes that line's fuel rack. A MAF sensor puts its reading out as
  redstone on every side, so one touching the camshaft cut the fuel to about 30 percent (an engine ran 3.7 times lean while the
  sensor read "balanced"). Any other redstone source beside the camshaft still closes it.
- Fix, rotary engines: a rotary line no longer destroys itself under a hand crank or a second engine. Create destroys a source it
  finds faster than, or against, the network it is part of; an engine now holds back a speed that would overrun or run against the
  speed it is driven at.
- Changed, rotary capacity: a rotary or other engine that is turning but has no torque of its own (dry, stalled) now offers its
  network the stress the network asks for, where it offered nothing. Offering a speed with no capacity overstressed the line each
  time a hand crank let go, until Create broke a block. Nothing else about publishing changes.
- Fix: a fuel from a data pack or a part stack with an extreme number can no longer turn an engine's figures to NaN (energy, air,
  cold sensitivity and charge cooling are clamped where the simulation uses them; the fuel is still reported as written).
- Under the hood, memory: the tables kept for each cylinder shape and cam profile (about 90 KB each, one per distinct value, never
  freed) now keep the 128 most recently used of each, so a pack or config reload that makes new values no longer grows memory for good.
  Reading redstone and building engine sync data no longer makes garbage every tick.
- Goggles: a long list of firing intervals is summarised, and identical rotary chambers are said once.
- Faster: a starter with nothing to do no longer builds a list every tick, engine parts outside the camera's view are not posed, and
  camshaft lobes no longer allocate an array every frame. In a profile of 16 engines on a server, the mod took about 0.6 ms a tick.
- Visual: the precision cylinder head's spark plug, injector and injector-plug models are redrawn (the plug a pixel and a half taller,
  an injector terminal cap) so they no longer z-fight with the cam covers and bolts. Nothing else about the parts changes.
- Under the hood: the NeoForge minimum stays 21.1.219 (the build uses 21.1.228 for Aeronautics 1.3.2 and Sable) and Create stays
  `[6.0.10,6.1)` on build 6.0.10-281. Create 6.0.11 is not recommended, because Create Aeronautics crashes on it. A client-only
  goggle mixin moved to its own mixin config. New tests cover the advancement migration, the config carry-over, the altitude and
  port curves, emissions, the dye migration (a real saved chunk rewritten to the 1.x layout and loaded), the API and script surface,
  the addon example, `/ce`, and a fuzzed blueprint decoder.
- Known limits: JEI has not run in an automated game on this build (it needs NeoForge 21.1.238); a real 1.x world has been opened
  by hand, a real 1.x client config has not.
- New IDs and keys (they join the 2.x promise): the advancement IDs `<track>/<row>` in the tab above, block entity `manifold`, the
  command `/ce`, config keys `compat.altitudeThinning`, `compat.pollution`, `compat.pollutionRate`, `calibration.*`, `limits.*`,
  `volume.*`, `effects.particles`, `effects.density` and `meta.carriedOver` (in both files), the files `create_engines-v2-server.toml`
  and `create_engines-v2-client.toml`, the data folder `part_effects/` with `bore`, `head`, `piston` and `injector`, the
  `part_stats` key `create_engines:rotor_housing`, the optional fuel field `sulfur`, the optional dependency `adpother`, a mixin
  config `create_engines.client.mixins.json`, and API version 1.1.0 (`PartBlocks`, `EngineBuilding`). Saved key: `Paint` in the block entity of each part that holds a dye.
  Added after that list: fluids and buckets `kerosene` and `methanol`, the tags `c:kerosene` and `c:methanol`, the recipes
  `mixing/kerosene`, `mixing/methanol`, `refining/kerosene` and `refining/methanol`, and a sight-window tint for each; item
  `headphones` with its recipe and Ponder page, using the Curios tag `curios:head` and an optional dependency on `curios`; the
  Ponder page `moving_engine`; the block tags `create_engines:weight/*` and the Sable files
  `physics_block_properties/create_engines_*`; the data folder `cam_profiles/` (`basic`, `rotary`) and the block data map
  `part_effect`; config keys `features.batteryCold`, `features.crankingDraw` and the client `effects.photosensitive`; battery block
  state properties `charge` (0 to 4) and `north`, `east`, `south`, `west`, `up`; the dials `shift_profile` and `replay`; the command
  `/ce dump`; an access transformer (three lines, the first the mod has). Saved keys: `Cold` and `Rate` on the battery, `BatteryWeak`
  on the starter, `ChargeRate`, `EngineShare`, `Fellows` and `FellowRate` on the alternator, `Faults` on the Black Box, `ShiftProfile`
  on the transmission and `Turn` on the framed blueprint.

## Changelog for 1.4.0

The Drawing Office: blueprints for engines, and tools for pack makers. IDs and config keys already in 1.3 are unchanged.
Two things change how something that already exists behaves, each named below: an oil sump no longer turns plant oil
into used oil, and a refining column keeps and reports its catalyst better. Everything else is new.
- Blueprint (item `blueprint`, paper and blue dye): use it on any block of a built engine to record the whole layout and
  every dial (throw and lobe angles, fuel metering, idle and wide throttle, MAF and governor targets, turbo and
  supercharger limits, the transmission gear, the sump's oil exchange and signal tank) as a pasteable string, `CEBP2:...`.
  The Maker's Plate figures and the engine's name ride along. The shafts, cogwheels, chain drives and gearboxes that turn each
  camshaft or gear one crank line to another are recorded with the engine; a line reachable only through a belt is left out
  and counted as skipped. The fluid system is recorded too: the Create pipes, pumps, valves and tanks that run to the heads,
  oil pan and heat exchanger (at most 256 blocks, nearest first), a Black Box set against the engine, and a transmission on the end of its shaft. The fuel, oil and
  coolant in them are not.
  Use a recorded blueprint in the air to read it as a drafting sheet (the plan from above, the parts counted, the figures),
  sneak and use to record over it.
- Apply: use a recorded blueprint on an engine built the same way to set every dial that differs, checked on the server
  first. A copy built turned a quarter, half or three quarters of a turn is recognised as the same build. If the build
  differs it changes nothing and names the first five differences.
- Build from it: hold a Bank Builder with a recorded blueprint in the other hand and use it on a face. The whole site is
  checked first (loaded, free, protection and every part in your inventory) and nothing is placed unless all of it passes;
  creative players pay nothing. The engine is built turned by the way you face (north is as recorded), and an outline
  preview shows it before anything is placed, green where it is free and red where something is in the way. A turn that would
  make a crank run the other way is built mirrored across the crank, which is the same engine. With an Empty Schematic in the other hand, using the blueprint in the air writes a Create
  schematic of the engine's blocks (dials are not in a schematic; apply the blueprint after).
- Share: a blank blueprint used in the air opens a box to paste a string into; the server decodes it, checks every rule
  (this mod's blocks only, every state and dial real and in range, at most 4096 parts, 30,000 characters, one import a second
  for each player) and refuses bad ones with a reason. Sneak and use a recorded one in the air copies its string. The string carries a format version, so a
  later release reads this one.
- Framed Blueprint (block `framed_blueprint`, iron nuggets round paper): hang a recorded blueprint on any wall, floor or
  ceiling; it draws the plan and the plate figures on the paper. Frames that touch edge to edge and make a full
  rectangle, up to 8 by 8, draw one enlarged picture across the whole sheet (the top-left frame's blueprint, or the first one
  reading left to right and down); a ragged group or a gap leaves every frame drawing alone. Empty hand reads it, sneak with
  an empty hand takes it back, and breaking it drops the frame and the blueprint.
- Ponder page for the blueprint (recording, reading, applying, building, sharing and the frame).
- For pack makers: three config presets in the jar (`config_presets/casual.toml`, `standard.toml`, `expert.toml`; tables to
  copy over `[balance]` and `[features]`, `standard` equal to the shipped defaults); a **preview** part stats data map
  (`data_maps/block/part_stats.json`, keyed by `create_engines:cylinder` or `create_engines:precision_cylinder`, scales from 0.1
  to 10 on a cylinder's compression, flows, fuel per shot, ignition delay, burn time, friction, inertia, displacement and injector
  flow; with no entry nothing changes); and a **preview** `api` package (`EngineApi.viewAt`, a read-only `EngineView`, and the
  events `EngineStateChangeEvent` and `EngineMilestoneEvent` on `NeoForge.EVENT_BUS`; a listener that throws is logged and never
  stops an engine). Preview parts may still change before 2.0.
- Script and computer integrations (both read-only, both optional, neither mod is needed): KubeJS server scripts get
  `CreateEnginesEvents.stateChanged` (`level`, `pos`, `from`, `to`, `started`, `stalled`) and `CreateEnginesEvents.milestone`
  (`level`, `pos`, `milestone`), and a `CreateEngines.engineAt(level, pos)` global that returns the read-only engine view.
  CC: Tweaked computers get a `create_engines_engine` peripheral on a crankshaft, cylinder, cylinder head or rotor housing
  that answers for the whole engine (`getEngine`, `getStatus`, `getRpm`, `getAvailableTorque`, `getLoadTorque`, `getCylinders`,
  `getFiring`, `getTemperature`, `getOilCondition`, `getBoost`, `getHealth`, `getCause`; nil when the block is not part of a
  built engine). Tested against KubeJS 2101.7.2 and CC: Tweaked 1.120.2 (a test listener and a test peripheral call, not a
  player's script or program); see `docs/INTEGRATIONS.md`. Preview, like the `api` package under them.
- Fix: pushrods, rockers, valves, pistons, connecting rods, the plugs and injectors on cylinder heads and rotor housings,
  the oil sump and the variable turbocharger could show a purple and black patch (or stray colours from a neighbouring texture),
  depending on what else was loaded. Parts drawn partly outside their block had texture coordinates running off the edge of
  their texture; they now stay inside it. Nothing else about them changes.
- Fix: intake manifolds and pipes now turn and mirror with a structure, a schematic or a turned blueprint build; before, their
  connection arms stayed pointing the old way when the block was rotated. Placed pipes in existing worlds are not touched.
- JEI and EMI show every fuel (energy, how it lights, cold start, boost tolerance) and every installable part with the
  blocks it goes into. EMI ran in testing; JEI has not run in a game (it needs a newer NeoForge than this build).
- Refining column: putting catalyst in a Reboiler by hand now plays a sound and shows what it holds (or says the slot is full
  or holds a different catalyst); a catalyst that is not the route's shows "wrong catalyst" in the goggles instead of "no
  catalyst"; and when a column grows so that its controller moves to another corner, the catalyst in the old controller
  is passed to the new one (or dropped) instead of being left in a block nothing reads. New saved key `WrongCatalyst` on the
  column port (missing reads as false). An empty hand on a Reboiler now takes the catalyst back out (up to a stack), and
  a hopper or funnel can now pull catalyst out of it; before, the slot only took catalyst in and never gave it back.
- Changed behaviour: an Oil Sump's oil exchange only wears engine oil into used oil. Plant oil and the other poor lubricants
  burn off instead, so they can no longer be turned into recyclable used oil, and they do not need room in the used tank.
  Engine oil exchanges exactly as before.
- Memory: every state of one of this mod's multipart blocks (the pipes above all) now shares one baked model, about 108 MB less
  settled heap in our audit (1269 to 1161 MB), checked by comparing every quad a sample of states draws before and after. Most of
  the 440 MB that casing styles cost on pipes in 1.3 remains: it is the block states themselves (a pipe has one for every
  connection shape, casing, style and dye), and cutting them needs a state property removed, which waits for 2.0.
- Known limit: a Transmission shifting to Neutral while a fast source (about 200 RPM forward) drives its output side, or
  while the engine is slowing with a 64 RPM source on the output, is not supported: Create can break the shaft beside the
  transmission before the shift completes. Slow sources (16 RPM either way), a 200 RPM reverse source, a stalled engine and
  two controllers are tested and work.
- Under the hood: the new `engine.blueprint` package is plain Java with unit tests, including a fuzzed decoder and frozen
  strings for each format version; the audits cover the drafting sheet and import screen; the world corpus gains the
  engines 1.3.0 saved and the ones 1.4 saves.
- New IDs and keys (they join the 1.x promise): item `blueprint`, block `framed_blueprint` and its block entity, data component
  `blueprint`, recipes `blueprint` and `framed_blueprint`, loot table for `framed_blueprint`, data map `create_engines:part_stats`
  (preview), the CC peripheral type `create_engines_engine` and its method names (preview), the KubeJS event group
  `CreateEnginesEvents` with `stateChanged` and `milestone`, and the global `CreateEngines` (preview), the client-to-server packet `create_engines:import_blueprint`, the string format `CEBP1:` and `CEBP2:` and every
  dial name above, the files `config_presets/*.toml`, a Ponder page `blueprint`, block state property `facing` on the frame.
  Saved keys: `Plan` on the framed blueprint; `WrongCatalyst` on the column port. Config keys: none added.

## Changelog for 1.3.0

The Refinery: a column that turns feed into fuel more efficiently than a basin. IDs and config keys are unchanged, and
diesel and gasoline from a basin make exactly what they did. Three things change how something that already exists
behaves, and each is named below: basin ethanol gets weaker, ethanol on a boosted spark engine pre-ignites later (more
power at the top of the curve), and two engines on one kinetic network no longer hold each other turning.
- Refining column: a square of Reboilers (1 to 3 wide) on a heat source, layers of Column Sections, and a layer of
  Condensers on top. Pipe feed into any Reboiler and take product from any Condenser. The heat under the base
  picks the route, and a wider or taller column runs faster. Plant oil to diesel and diesel to gasoline use about a
  tenth less feed than a basin and a quarter of the catalyst (coal, blaze powder); ethanol from sugar mash takes
  Nether Wart. A funnel or hopper can feed catalyst. Sight windows glow while it works and goggles name what is
  stopping it.
- Routes are a data recipe type, `create_engines:refining`, so packs can add their own.
- JEI and EMI show every refining route as a page (tested running with EMI; the JEI page is not yet tested running): the feed (each fluid of a tag in turn), the catalyst and how much of
  it is used, the product, the heat the base needs, the speed and the feed-to-product ratio, with the Reboiler, Column
  Section and Condenser as the blocks that run it. Neither is required; with neither installed nothing changes.
- Leaning columns: a layer may sit one block to the side of the one below. Sections join like Create chutes, with no
  joint block.
- The sight windows glow the colour of the fluid in the column: the lower layers show the feed, the upper layers the
  product. A comparator on a Reboiler reads the feed level and on a Condenser the product level.
- Flare Stack: burns on a working Condenser, with a soft whoosh now and then.
- Soot Trap: catches the soot a rich engine would send out of the exhaust (50 mB of unburned fuel is one Soot, up to 64).
  Empty it by hand, hopper or funnel. Soot grinds to black dye, and also makes gray dye, gunpowder (heated basin mixing, with sugar) and coal (basin compacting over a blaze burner), and burns as a weak furnace fuel. A caught lump makes a small clink.
- Jerry Can: four buckets of one fluid in an item, for fuel that has to go where there is no pipe. Its bar takes the
  colour of the fluid, and sneak-use on a block pours one bucket onto the ground as a source block.
- Basin ethanol is weaker: 35 mB per 250 (heated) and 70 mB per 250 (superheated), and biodiesel asks for 17 mB of
  ethanol instead of 25, so Glycerin and what is made from it cost what they did. A column is the better way to
  make ethanol.
- Goggles on a Create Basin say when a column would make more of a fuel from what it holds, and fuel buckets say
  when a column makes them.
- Ponder pages for the refining column, leaning columns, the Soot Trap, the Jerry Can and the Maker's Plate (which had none).
- Plant oil, and any fluid in the new `create_engines:poor_lubricants` tag, now lubricates an engine at 0.6 of engine
  oil's strength. Engine oil is unchanged.
- Fix: an engine split by an unloaded chunk (crankshaft chunk loaded, far half not) used to have its crank speed zeroed
  every tick and came back stalled for good. It now keeps its speed and carries on when the chunk loads again, as an
  engine unloaded whole already did.
- Fix: an engine could lose its whole exhaust note, and the bangs that give way to it, when one cylinder's firing angle
  rounded up to the full 720 degree cycle on its way to the client (any angle from 719.95 up). 1.2.1 made the note
  refuse such an angle by going silent; the angles are now wrapped into the cycle and kept in firing order before they
  are sent and when they are read.
- Sound: the cylinder firing sound is redesigned (a sharp crack per firing that fades as firings merge into a tone, with
  engine size and sharpness, load and boost, shaping it), and the engine clatter sample is regenerated. The note is now
  locked to the cam's place in the 720 degree cycle (it used to keep its own clock, a tenth of a second behind), so its
  firings land with the exhaust flames and puffs instead of drifting against them; an engine whose cam is not geared 1:2
  to its crank, and rotary engines, have no such place and are unchanged. Machine and
  starter loops wait out the sound engine's settle delay, fade out beyond 48 blocks, ignore bad pitch and volume values,
  and drop finished instances instead of keeping them until you leave the world.
- Advancements: each one earned plays a short synthesised sting. Eighteen minor ones (such as Bottom End, Bore Ambition, Turn the Key and Oil Pan) show a toast without a line in chat; every other shown one still announces. Ten that were hidden before are now shown (Smoke Signals, Fouled Up, Gas in the Oil, Overworked, Under the Hood, Psssht, Gear Up, Always Fresh, Cool Running, Block Heater). Six keep their IDs and criteria but sit under a new parent in the tab (Let It Shift, Gearhead, Full Driveline and Reverse Engineering under Gear Up, Tucked In under Under the Hood, Gas in the Oil under Smoke Signals). Chief Engineer now also hands over an engraved Maker's Plate named Chief Engineer, from the new loot table `create_engines:advancement/chief_engineer`.
- Ethanol under boost: ethanol now starts to light early under boost at its own temperature (5.0), where it used to
  use its autoignition point (3.4), which compression and pilot ignition still use. Only boosted spark engines burning
  ethanol are affected, and only at the top of the speed range: the last few of the sixteen measured speeds gain
  torque (a one-cylinder crude build goes from 0.26 to 0.49 at its top speed, a six-cylinder one from 1.21 to 2.08). Gasoline,
  diesel, biodiesel and every other fuel and speed are exactly as they were. A fuel can set its own point with the new
  optional `preignition_temperature` field in the fuel data map; leaving it out means its autoignition point, as before.
- Fix: two engines on one kinetic network no longer keep each other turning with no fuel. An engine holds its crank to
  the network's speed only when something other than an engine (a motor, a wheel, a hand crank) is driving it. An engine
  split by a missing chunk also stops its starter cranking while it is split.
- Fix: a network of coupled engines could go on turning for good with nothing driving it. When two crank lines are
  geared into a ring (shafts or chain drives at both ends), Create can leave every block following its neighbour with no
  generator left in the ring: the engines read stalled while the whole network kept turning, and a saved world brought it
  back after a restart. Every second, a crank or alternator now looks at its network; if it is turning and no generator in
  it publishes a speed, on two looks in a row, the whole network is brought to rest. It does nothing if any generator is
  running, if a source that is not a Create generator is present, or if a neighbouring chunk of any block is not loaded.
  A crank that is not its engine's primary also stops publishing a speed and stress capacity, so a stale value saved on a
  coupled line cannot keep driving the network.
- Fix: the two dials on an Oil Sump (oil exchange and comparator signal) shared one save key and overwrote each other, so
  the screen could show the other dial's value. Each has its own key now; a sump saved before this still loads, and both
  dials read the old shared key when they have none of their own.
- Casing styles on shafts and cogwheels: Riveted, Louvred and Window Engine Casing can now clad a Create shaft, cogwheel
  and large cogwheel, nine new blocks (`engine_<style>_cased_shaft`, `_cased_cogwheel` and `_cased_large_cogwheel`),
  and connect to their own style.
- Sound: the cooling tick of a stopped hot engine is higher and brighter (its three samples retuned from about 1.8 to 2.6 kHz up to 2.5 to 3.6 kHz, and played at 1.0 to 1.5 pitch instead of 0.75 to 1.35). A new pre-ignition knock sound set replaces the metal tick on a rattling exhaust. The exhaust backfire sound (`exhaust_pop`, three samples) is rebuilt from layered noise: a hard-driven burst weighted in the low mids, a few close reflections and a crackle of tiny pops, with no fixed tones, so it no longer sounds synthetic (sound files only; the event and when it plays are unchanged). Engine notes and machine
  loops share a budget so a flapping engine cannot start and drop voices every few ticks: at most 16 machine loops at
  once, a rest of two seconds after a voice ends, and at most four starts a second. The quiet loops (clatter, squeal,
  intake roar) start at a level of 0.05 instead of 0.02.
- Rendering: the gas drawn inside each cylinder is cut with fewer sides and rings from 16 blocks away, and is not drawn
  beyond 40 blocks, where it is a smudge in a bore. Stopped engines no longer re-pose and re-upload their shafts, crank
  throws, cam lobes, valves, pistons and rods every frame, and a cylinder without pushrods stops posing four hidden
  parts every frame. Heat shimmer, rock dust, intake draught and exhaust effects are not built when no player is within
  40 blocks (48 for exhaust).
- Goggles: several lines are shorter (power, torsional flex, muffled, roughness, cold, cool, warm, cooling down,
  coasting, overloaded). They say the same things.
- Saves: a damaged engine save with infinity or NaN in its saved motion is read as zero, instead of an engine that never
  stalls or settles. The Soot item model is now a flat item sprite.
- Under the hood: `EngineSimulation` and `CylinderModel` are split into smaller parts with no change in behaviour, and
  the layout-derived muffling and soot-trap runs are cached. New tests cover compatibility with every earlier release's
  saved engines, exact simulation values, fuzzed network and save data, and engines run with Sodium and without Flywheel.
- New IDs and keys (they join the 1.x promise): blocks `reboiler`, `column_section`, `condenser`, `flare_stack`, `soot_trap` and the nine `engine_<riveted|louvred|window>_cased_<shaft|cogwheel|large_cogwheel>`; items `jerry_can` and `soot`; block entities `column_port` and `soot_trap`; sound events `advancement_sting`, `flare_whoosh`, `preignition_knock` and `soot_catch`; recipe type `create_engines:refining` with the routes `diesel`, `gasoline`, `ethanol` and `ethanol_superheated`; data component `can_fluid`; fluid tag `create_engines:poor_lubricants`; loot table `create_engines:advancement/chief_engineer`; recipes `reboiler`, `column_section`, `condenser`, `flare_stack`, `soot_trap`, `jerry_can`, `black_dye_from_soot`, `gray_dye_from_soot`, `gunpowder_from_soot` and `coal_from_soot`; block state properties `casing_style` (plain, riveted, louvred, on every clad part), and `active`, `tint`, `lean_up` and `lean_down` on the column section and `lit` on the flare stack; fuel data-map field `preignition_temperature`; a mixin config `create_engines.mixins.json` (the Basin goggle line, which fails soft if Create changes). Saved keys: `Width`, `Height`, `Fault`, `BaseX/Y/Z`, `BlockedX/Y/Z`, `Lean`, `Heat`, `Limit`, `Rate`, `Catalyst` and `Size` on the column port; `Stored` and `Gathered` on the soot trap; `OilExchange` and `SumpSignal` on the oil sump (an older sump save still loads through the old shared key). Config keys: none added.

## Changelog for 1.2.1

Stability fix for 1.2.0. No rating, recipe, ID, config key or simulation number changes.
- Fixed the frame rate collapsing near running engines and Minecraft's sound engine dying until the game was restarted:
  the synthesized engine note allocated native memory ten times a second per engine and could run the JVM out of it.
  It now reuses one buffer.
- A bad number from an engine can no longer silence its note for good, and a failing synthesizer gives silence
  instead of an error on the sound thread.
- Leaving a world and joining another no longer leaves stale engine voices that block new engines from sounding, and
  no longer keeps the old world's machines in memory.

## Changelog for 1.2.0

Dress Parts: two builds no longer have to look alike. Everything here is cosmetic: no rating, recipe of an existing
item, ID, config key or simulation number changes, and worlds from 1.1.x load as they are.
- Casing plates: Riveted Engine Casing (a rivet in each corner) and Louvred Engine Casing (slatted like a vent) join
  the plain one. Each connects to its own kind. Riveted and louvred are shapeless recipes: casing plus an iron nugget,
  or casing plus iron bars.
- Window Engine Casing: a glazed plate. Used on a crankshaft, crank throw, camshaft or cam lobe it clads the part and
  you still see it turning through the glass. Shapeless: a casing plus a glass pane.
- Dyed casing: use any dye on any casing block, or on casing clad onto a part (cylinders, cranks, cams, manifolds,
  cased shafts and cogwheels) to tint it in Create's sixteen colours. A bucket of water washes it back to bare steel.
  The dye is not used up; a broken dyed block drops plain casing.
- Rain Cap: a hinged cap that goes on the mouth of an exhaust outlet. It kicks open with each exhaust pulse and
  drops shut when the engine stops. It never seals the mouth: the exhaust leaves from under it. Has a Ponder page.
- Maker's Plate: a brass plate screwed to the side of an engine. Name it on an anvil before placing it and the name is
  stamped on, with the placer as the builder. Use it with an empty hand to stamp the engine's peak torque and peak
  power, each with its speed, taken from the same finished curve the Dynamometer shows. Goggles read the plate.

## Changelog for 1.1.0

Light and Noise: a running engine is now worth standing next to, and the things that go wrong now show it. Nothing here
changes a rating or adds a failure; the simulation's numbers do not move. Worlds from 1.0.x load as they are.
- Pushrods: a cam beside the block, or in the valley of a V, shows a pushrod from each lobe up to a brass rocker on the
  head, rising and falling with the valve.
- Engines rock: pistons and rods slap about in their bores by the roughness rating, with a pinch of dust shaken off.
  A flywheel calms both. The block itself does not shake.
- Intake roar: a gulping sound at the open intake mouth that swells with throttle and boost. One voice per engine,
  silent at rest, untouched by the Muffler.
- Smoke rings: a slow single puffs rings from its stack at idle.
- Louder consequences: a rich engine at full load holds a steady stack flame; a fouled plug puffs black smoke on each
  miss; a too-lean charge spits flame back through the intake; a dry engine smokes from the crankcase; a blocked
  exhaust chuffs back out of the intake; gasoline lighting early under boost rattles and flashes orange; a flooded
  engine gulps, steams and clunks; an overloaded engine gives one last belch as it stalls.
- Advancement declutter: the tab shows 54 advancements instead of 110. The rest keep their IDs and criteria, so
  nothing that refers to them breaks, but no longer appear.

## Changelog for 1.0.1

Casing that looks like casing, a few engine-behaviour fixes and livelier fire and air. No IDs, config keys or
advancements change, and worlds from 1.0.0 load as they are.
- Engine Casing now uses connected textures: a run of casing, and everything clad in it, reads as one riveted plate.
- Casing clads more. Besides crankshafts, throws, camshafts and cam lobes, it now covers cylinders, plain intake and
  exhaust manifolds, and Create's own shafts, cogwheels and large cogwheels (use it on them as you would Create's
  casings; they drop the shaft or cogwheel when broken). Throttles and sensors stay uncovered.
- Cam lobes are drawn as separate intake, exhaust and injector lobes, each turning to its own valve timing, so you can
  watch a valve open as its lobe comes round.
- Wrenching a casing off: sneak with a wrench to remove the casing and keep the part inside, instead of breaking it.
- The turbo wastegate chuffs when it swings open to hold the boost limit.
- Fixed: a stopped engine kept firing its effects on the client, and a crank zeroed by a rotation conflict now asks to
  turn again instead of staying still.
- Fixed: the slowest dyno point set the roughness loss peak, so a smooth even-firing engine could read about 18% rough at
  speed. The rating itself is unchanged, but smooth engines now read as smooth.
- Effects: fire in rotor housings and air drawn into intakes are drawn with new glowing particles, and intakes pull in a
  curling vortex of pale mist.
- Docs: the Modrinth summary and description are now pushed from this file on a release tag.

## Changelog for 1.0.0

The first stable release. Nothing in the engine's behaviour changes from 0.4.0; what changes is the promise.
- Stable from here through 1.x: block, item and fluid IDs, config keys and ranges, advancement IDs and the fuel data-map
  format. A release that changes how an existing engine behaves will say so here.
- The Transmission is back. It was removed in 0.4.0, and a player asked for it: it is compact, and its Auto mode shifts
  for you, which a Rotation Speed Controller does not. It is the same block with the same ID, recipe and advancements
  (Gear Up, Reverse Engineering, Gearhead, Let It Shift), and Full Driveline asks for every gear again. One placed before
  0.4.0 and lost on load does not come back by itself; place a new one.
- The Rev Limiter and Lambda Sensor existed only in development builds before 0.1.0. A world from one of those builds
  loses them on load too.
- Docs: the README lists every server config key group, including `alternatorEnergy`.

## Changelog for 0.4.0

Create's Rotation Speed Controller holds a shaft at a set speed and trades speed for torque at any ratio, and it keeps
what an engine drives steady however the engine's own speed moves. The Transmission did the same job worse, so it is
gone.
- Removed: the Transmission and its recipe, Ponder page and advancements (Gear Up, Reverse Engineering, Gearhead and Let
  It Shift). Any in an existing world disappear when it loads. Put a Rotation Speed Controller after the crankshaft
  instead. The Governor stays: it holds the engine's own speed, which a Rotation Speed Controller downstream does not.
- Full Driveline no longer asks for every gear: it wants a charged battery, a flywheel that smooths the engine and a
  governor under redstone.
- New: an exhaust heat exchanger under a fluid tank heats a boiler like a blaze burner (kindled is one level, seething
  two), so exhaust can run Create steam engines. Advancement: Combined Cycle.
- New: Display Link sources for engines (Engine Status, Speed, Load, Temperature, Oil Condition) on any crankshaft
  block, and Oil Sump Levels on a sump. A sump also gives a comparator signal for the tank its new dial names, so a pump
  or alarm can watch the oil. Advancements: Instrument Panel, Dipstick.
- New: the Muffler quiets an engine's exhaust note, bangs and pops and costs it no power. Engine Casing is plain cladding
  for hiding the sprawl. Advancements: Hush Now, Under the Hood.
- New: fuel buckets show their energy, how they ignite and how they take a cold start when hovered.
- The Bank Builder fits spark plugs and lays a cam line beside the bank (in the valley of a vee) when you carry them.
  Advancement: Cam Included. A cogwheel placed or broken between cranks now couples or uncouples them at once.
- Fixed: a schematic cannon built a finished cylinder, head or rotor housing with its pistons, rods, injectors, plugs
  and rotor for free. It now asks for them.
- A burning engine glows faintly: heads and rotor housings give off a little light while the charge fires.
- Engines at the edge of loaded chunks no longer pull in chunks nobody is near, and an engine whose chunk has unloaded no longer pulls it back in.
- Raise Create's maxRotationSpeed to 512 (higher works too) to let engines run past 256 RPM.
- Fuel recipes: plant oil takes six seeds or two saplings (100 mB and 50 mB), ethanol ferments from an apple or any
  mushroom and makes 50 mB a batch, biodiesel needs 25 mB of ethanol, and gasoline needs only a Blaze Burner's heat.

## Changelog for 0.3.0

Livelier engines. Exhaust tells the truth: a thin haze when the mixture is right, black when rich, white vapour until the
block warms, a blue cast when fuel has thinned the oil, and a crack of flame when unburned fuel meets a hot pipe. Engines
cough as they catch, knock as they die, tick as they cool, squeal and spark when they run dry, and draw air in at their
intakes. New recordings and white puff and spark particles back all of it.
- Warm-up and cooling: a cold block burns fuel a little worse and warms quickest at idle. A Blaze Burner against the heat
  exchanger preheats it. A stopped engine ticks and shimmers, and its turbine wheel glows red as it cools.
- Plain-language diagnosis: goggles name an engine Healthy, Running rough or Failing with the one cause to fix first, and
  say why a cylinder misfired. The Dynamometer shows how a new run compares with the last. Two new Ponder pages cover why
  an engine will not start and why it runs badly.
- Nothing burns underwater. Water against a cylinder, head or rotor housing stops the engine wherever its pipes lead, and a
  flooded intake or exhaust shuts as well. Engine parts are no longer washed away by flowing water.
- New advancements: Hard Start, Preheated and Flooded.
- New client settings: `engineNoteVolume` and `mechanicalVolume`.

## Changelog for 0.2.0

New art. The mod's metals are repainted to match Create's, with the same rims and strokes in Create's own colours. Vanilla's
copper, magma, lava, smooth stone and trapdoor are gone from the models, the fluids have their own thin and thick textures in
place of tinted water, and hot metal on a heat exchanger gives its own light. The advancement tab has a tread plate background.

## Changelog for 0.1.0

First public release. Everything in the description above.

## Publishing

Uploads are automatic, from `.github/workflows/publish.yml`. It builds with the tests, then uploads the jar to
Modrinth and CurseForge. The changelog is the `## Changelog for X.Y.Z` section of this file when one matches the tag,
otherwise the commit subjects since the last tag.

The same run then builds the Forge 1.20.1 jar ([PORTS.md](PORTS.md)) and uploads it as `X.Y.Z-1.20.1` (loaders Forge and
NeoForge), with a link to PORTS.md above the same changelog. The port is experimental, and its upload is named and
described as such. On a release tag its channel is the `Forge 1.20.1 channel:`
line of the release record (`skip` uploads none); beta, alpha and prototype builds use their own channel.

| Do this | You get |
|---|---|
| `git tag v0.2.0 && git push origin v0.2.0` | a release |
| `git tag v0.2.0-beta.1 && git push origin v0.2.0-beta.1` | a beta (`-alpha` makes an alpha, `-rc` a beta) |
| push to the `prototype` branch, or run the workflow by hand | an alpha named `<mod_version>-prototype.<run number>` |

On a release tag, `.github/workflows/gallery.yml` also pushes the summary and the description above to the Modrinth page
(`scripts/sync-modrinth-description.sh`) and replaces the gallery. This needs the token's "Write projects" scope. CurseForge
has no API for either, so its description and gallery are still pasted in by hand.

The version in the jar comes from the tag, so `mod_version` in `gradle.properties` only needs bumping for the
prototype names.

One-time setup in the GitHub repository (Settings, Secrets and variables, Actions):

- Secret `MODRINTH_TOKEN`: a Modrinth personal access token with the "Create versions" scope
  (modrinth.com/settings/pats).
- Secret `CURSEFORGE_TOKEN`: a CurseForge API token (authors.curseforge.com/account/api-tokens).
- Variable `CURSEFORGE_ID`: the numeric project ID, on the CurseForge project page under About Project.
- Variable `MODRINTH_ID` is optional; it defaults to the slug `create-engine-engineer`.

Push the repository first so the description's image links resolve. Both sites review a project before it goes
public, and Modrinth may not accept uploads until its first review passes. While a Modrinth project is unapproved, the slug
cannot be looked up without the token's "Read projects" scope: add that scope, or set `MODRINTH_ID` to the project's ID.

A failed upload does not stop the other site, but the run still fails. Rerunning it uploads again to any site that
succeeded, so when one site worked, upload to the other by hand with the jar from the run's artifacts. The 1.20.1 jar is
a separate job (`port`): if only it fails to build, rerun that job alone.
