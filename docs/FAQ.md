# FAQ

The answers to what players ask most, written for a comment pinned under each trailer (and for Discord). They are drawn
from the questions under the 2.2.0 and 2.4.0 trailers. YouTube comments take no links to these pages and no markdown
beyond `*bold*`, so the text below is plain. Before pinning it under a new trailer, check every answer against that
release's changelog in [LISTING.md](LISTING.md), and reword anything that has changed. Keep it short: a long pinned comment
is folded after a few lines, so the most-asked answers go first.

## Pinned comment

```text
FAQ, since a lot of the same questions come up:

*Is it made with AI?* Yes. Claude wrote nearly all of the code, models, textures and sounds, at my direction. I design it, play it and test it, and every release has to pass automated tests and a hands-on checklist I sign before it goes out. Some people are making handmade models to replace the current ones over time. More in the description.

*How do I fuel it?* Pump fuel into any cylinder head. One head is enough, the fuel is shared along the crankshaft. Nothing connects to the injector itself.

*What fuel does it need?* It makes its own, all from plants: plant oil, diesel, ethanol and biodiesel. Fuels from Create: Diesel Generators (biodiesel too) and TFMG work as well. Create is the only mod you need.

*How do I start it?* A Starter or a Hand Crank on the crankshaft. Gasoline and ethanol need a spark plug and a battery. Diesel and plant oil light from compression.

*How do I stop it?* Put a redstone signal on the camshaft, which cuts the fuel (an engine with two camshafts needs one on each). Cutting the fuel line or choking the intake works too.

*I'm stuck building one.* Every part has a Ponder page (hold W over it in your inventory). The Discord in the description is the place to ask.

*Isn't it too big for a car?* A single cylinder and a flywheel is a working engine, and the cams can sit beside the cylinders instead of on top, so small engines fit. The big ones are for ships, trucks and aircraft.

*Can it rev to thousands of RPM?* Create caps shafts at 256 RPM by default. Raise maxRotationSpeed in Create's server config and the engines follow it. The mod's rpmScale setting spins the shaft faster for the same SU.

*What about the sound?* It isn't recordings. It's made live from each engine's speed, firing order and build, and I'm still tuning it. For quiet, there's a Muffler and Noise-Cancelling Headphones. For walls and rooms, use Sound Physics Remastered.

*Create Aeronautics?* Yes. Engines lose power in thin air up high, and a turbo or supercharger wins it back. Still early, so tell me what breaks.

*Electricity / Power Grid?* Batteries and the Alternator use Forge Energy, so most power mods can charge them or draw from them. Power Grid itself is untested.

*Forge 1.20.1 / Bedrock?* NeoForge 1.21.1 only for now. Java only.

*Do parts break?* Only if a server turns on the wear mode. It's off by default.

Bugs and ideas: the Discord or the GitHub issue tracker, both in the description.
```

## What each answer rests on

So the comment can be checked against the code when something changes:

- Fuel shared along the crankshaft, starting, compression and spark: [DESIGN.md](DESIGN.md) (the fuel gallery, "Starting",
  and the fuel tooltips).
- Stopping with redstone on a camshaft line: the Camshaft Ponder page and `FuelCutGameTests`.
- Fuels and the mods they come from: "Feed it" and "Works with" in [LISTING.md](LISTING.md).
- Create's speed limit and `rpmScale`: "Recommended: raise Create's RPM limit" in [LISTING.md](LISTING.md), and
  [CONFIG.md](CONFIG.md).
- Forge Energy on batteries and the Alternator, and Power Grid untested: [COMPAT.md](COMPAT.md), with the Power Grid row
  planned in [ROADMAP-3.0.md](ROADMAP-3.0.md) under 2.6.
- The wear mode being off by default: `wearMode` in [CONFIG.md](CONFIG.md).
- How AI is used: [AI.md](AI.md), the page the trailer descriptions already link to.
