# Art audit: looking like Create

Step one of the rework in [ROADMAP-3.0.md](ROADMAP-3.0.md), "Looking like Create". Audited 2026-11-28; the list shows the art as
it was then. What has been redrawn since is recorded there, and each further batch still needs a sample and the author's say-so.

## The complaint

As the author reported it on 2026-11-28, most players say three things: it **looks AI-made**, it is **over-modelled**, and it
**does not fit Create's style**.

## How this was checked

Every block item was rendered from its model next to a sample of Create's blocks (`tools/preview_models.py`), with some assembled
and damage models and a sheet of this mod's textures. This was **not** checked in game. The renderer draws vanilla glass flat
grey, so glass was not judged. The gallery pictures predate the redraws and were not used to judge a block. Element counts are
from the model files ("thin" is an element a pixel or less across).

## What gives it away

Create builds a block from a casing frame with an inset panel, two or three big forms, and a moving part you can see. Where this
mod misses, it is mostly one of these:

1. **Corner studs.** One-pixel brass nubs on the corners of the alternator, black box, dyno, governor, sump, transmission, both
   superchargers and both turbochargers. The same ornament on everything reads as generated, and Create does not do it.
2. **Stacked bands and slivers.** Rings, hoops, collars and rows of tiny boxes where one box with a painted face would do.
3. **Ruled stripes and checkers.** Evenly spaced lines (`grille`, `finned_core`, `pleats`, `intake_bell`, `heat_wrap`, the
   louvred casing, battery sides) and a ring of alternating light and dark dots (`rivet_plate`).
4. **Stuck-on plates.** Flat rectangles floating a pixel off a face, standing for a hatch, window or terminal.
5. **No casing.** Dark flat boxes with no frame, so the block does not belong to any Create material family.

## The list, worst first

### 1. Rebuild the model

| Block | Elements (thin) | What is wrong | Direction |
|---|---|---|---|
| Dual-Mass Flywheel | 156 (80) | Rows of tiny bolts, striped spring packs, eight-part red rim, many crossing bars. The most over-modelled thing in the mod | Heavy rim, four spokes, springs as a few big blocks |
| Turbocharger, Variable Turbocharger | 64 and 68 (49, 52); wheel 43 (38) | Wheel is a stepped pinwheel of slivers. Outside is two boxes with a gap, the lower one a featureless black tray; it does not read as a turbo. Studs | A housing that reads as a snail with an inlet; wheel of a few blades |
| Battery, Large Battery, Dry Cell | 35 (31) each | Almost all slivers: ruled side stripes, rows of cell caps, a proud brass band | One box, two terminals, detail painted |
| Supercharger, Variable Supercharger | 26 and 29 (10, 12) | Thin hoops around a barrel, stuck-on plates, studs. Reads as a crate, not a blower | Visible rotor behind a window, no hoops |
| Alternator | 20 (13) | Stacked bands and slots, a protruding collar, stray knobs, studs | Casing frame with the winding and a shaft end showing |

### 2. Simplify the model and repaint

| Block | What is wrong | Direction |
|---|---|---|
| Black Box | Checkered speckle lid, flat red sides, studs | Calm painted lid, one screen |
| Dyno | Plain black rollers, the screen looks detached from one side, studs | Rollers that read as turning, screen on a visible post |
| Governor | Flat tan lid, two grey stuck-on plates, studs | Brass casing; keep the flyballs, they read well |
| Soot Trap | Five or so stacked bands | Two bands at most |
| Condenser, Reboiler, Column Section | `rivet_plate` checker frame; stepped copper cap on the condenser; stuck-on brass and copper rectangles | Create casing frame, one real port each |
| Muffler | Stacked caps, mottled `cast_iron` | One can, calmer paint |
| Heat Exchanger | Thin bars hanging in a loose frame | Chunkier core |

### 3. Repaint only

| Block or texture | What is wrong |
|---|---|
| Radiator, Intercooler | Perfectly even slats |
| `grille`, `finned_core`, `heat_wrap`, louvred and riveted casings | Ruled or gridded patterns |
| `cast_iron`, `rivet_plate` | Noise-like speckle and checker. Used widely, so fix these early |
| `enamel_red`, `enamel_blue` | Flat fill with one hard highlight |
| Engine Casing family | Plain grey with four dots beside Create's framed, panelled casings. A common block; judge it in game before changing it |

### 4. Low priority

- Transmission (studs and flat black panels), Flare Stack (stacked collars).
- Items: Bank Builder reads as a remote control; the four gaskets are the same ring in different colours.
- Damage models (blown gasket, warped head, wrecks): flat black silhouettes and floating slivers when rendered alone. Judge in
  game, where they sit inside the block.

## Left alone

- Already redrawn and approved: intake and exhaust parts, rotor housing, rotor, ignition coil, injector assist, crankshaft, crank
  throw, compression pistons and rotors (these and the other pistons and rotors were redrawn again that day), intake pipe textures, both starters, the Sump, the three batteries and the Alternator (2026-11-29). The roadmap records each batch.
- The precision head's redraw was refused, so it keeps its bolts.
- Cam parts and Cast Flywheel: uncommitted changes were in the working copy during the audit, so they were not judged.
- Cylinder, Cylinder Head and their precision versions use Create's casings and read well in render.

## Suggested order

1. **Sample:** Battery and Alternator (the Sump, the third, is done). Small jobs that show most of the faults.
2. **Shared textures:** `cast_iron`, `rivet_plate` and the studs, which change many blocks at once.
3. **The rest of tier 1,** the turbochargers and flywheel one at a time.
4. Tiers 2 to 4.
