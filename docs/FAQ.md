# FAQ

The answers to what players ask most, in two copies of the same text: one for a comment pinned under each trailer, one for
Discord. They are drawn from the questions and worries under the 2.2.0 and 2.4.0 trailers, among them that a mod made with
AI will be buggy, laggy or abandoned. Neither place takes links to these pages, so the text is plain apart from bold
questions. YouTube makes bold with single asterisks (`*question*`; underscores make italic), Discord with double ones
(`**question**`; single ones make italic there). Before posting either under a new release, check every answer against that
release's changelog in [LISTING.md](LISTING.md), reword anything that has changed, and change both copies alike. Keep each
to 2000 characters or fewer: that is Discord's limit for a message, and a long pinned comment is folded after a few lines,
so the most-asked answers go first.

## Pinned comment (YouTube)

```text
FAQ:

*Is it made with AI?* Yes. Claude wrote nearly all the code, models, textures and sounds at my direction. I design, play and test it, and people are making handmade models to replace the current ones.

*Won't it be buggy?* Every release must pass thousands of automated tests, in-game ones included, then a hands-on pass I sign myself. A reported bug gets a test that reproduces it before it's fixed.

*Will it break my world?* Nothing is renamed or removed within 2.x, and every release is tested against older saves.

*Is it laggy?* Sixteen engines at once must stay inside a tick budget, the sound has a CPU budget, and anything slower than the last release is fixed or explained before it ships. The client config can thin out sound and particles.

*Will it get abandoned?* I play it myself and update it often, and it's open source (MIT).

*How do I fuel it?* Pump fuel into any one cylinder head. The mod makes its own fuels, and Diesel Generators and TFMG fuels work too, as do Crafts & Additions' bioethanol and seed oil, and TFMG's lubrication oil and cooling fluid. GregTech CEu Modern's refined fuels and lubricant are listed too, not yet tried with GregTech loaded. Only Create is required.

*How do I start and stop it?* A Starter or Hand Crank on the crankshaft starts it (gasoline and ethanol also need a spark plug and a battery). Redstone on each camshaft, or cutting the fuel, stops it.

*I'm stuck.* Every part has a Ponder page (hold W over it), and the Discord can help.

*Too big for a car?* One cylinder and a flywheel is a working engine, so small ones fit.

*Higher RPM?* Raise maxRotationSpeed in Create's server config (256 by default) and the engines follow.

*The sound?* It's made live from each engine's build and speed, and I'm still tuning it. A Muffler or Noise-Cancelling Headphones quiet it.

*Aeronautics?* Yes, with thin air up high. Still early.

*Power Grid / FE?* Batteries and the Alternator use Forge Energy. Tested with Create: Power Grid 0.6.2: the Alternator feeds its FE Inverter, and its Device Connector charges a Battery (see [COMPAT.md](COMPAT.md)).

*1.20.1 / Bedrock?* NeoForge 1.21.1 and Java only, for now.

*Do parts break?* Only with the wear mode on, and it's off by default.

Bugs and ideas: Discord or GitHub, links in the description.
```

## Discord

The same answers, with Discord's bold, and the help and bug lines pointing at the server itself.

```text
FAQ:

**Is it made with AI?** Yes. Claude wrote nearly all the code, models, textures and sounds at my direction. I design, play and test it, and people are making handmade models to replace the current ones.

**Won't it be buggy?** Every release must pass thousands of automated tests, in-game ones included, then a hands-on pass I sign myself. A reported bug gets a test that reproduces it before it's fixed.

**Will it break my world?** Nothing is renamed or removed within 2.x, and every release is tested against older saves.

**Is it laggy?** Sixteen engines at once must stay inside a tick budget, the sound has a CPU budget, and anything slower than the last release is fixed or explained before it ships. The client config can thin out sound and particles.

**Will it get abandoned?** I play it myself and update it often, and it's open source (MIT).

**How do I fuel it?** Pump fuel into any one cylinder head. The mod makes its own fuels, and Diesel Generators and TFMG fuels work too, as do Crafts & Additions' bioethanol and seed oil, and TFMG's lubrication oil and cooling fluid. GregTech CEu Modern's refined fuels and lubricant are listed too, not yet tried with GregTech loaded. Only Create is required.

**How do I start and stop it?** A Starter or Hand Crank on the crankshaft starts it (gasoline and ethanol also need a spark plug and a battery). Redstone on each camshaft, or cutting the fuel, stops it.

**I'm stuck.** Every part has a Ponder page (hold W over it), or ask here.

**Too big for a car?** One cylinder and a flywheel is a working engine, so small ones fit.

**Higher RPM?** Raise maxRotationSpeed in Create's server config (256 by default) and the engines follow.

**The sound?** It's made live from each engine's build and speed, and I'm still tuning it. A Muffler or Noise-Cancelling Headphones quiet it.

**Aeronautics?** Yes, with thin air up high. Still early.

**Power Grid / FE?** Batteries and the Alternator use Forge Energy. Tested with Create: Power Grid 0.6.2: the Alternator feeds its FE Inverter, and its Device Connector charges a Battery (see [COMPAT.md](COMPAT.md)).

**1.20.1 / Bedrock?** NeoForge 1.21.1 and Java only, for now.

**Do parts break?** Only with the wear mode on, and it's off by default.

Bugs and ideas: post here or on the GitHub issue tracker.
```

## What each answer rests on

So the comment can be checked against the code when something changes:

- Tests before each release, the hands-on pass the author signs, and a reproducing test before each fix: Parts 2 to 4 of
  [STABILITY.md](STABILITY.md). "Thousands" was about 2,300 unit tests and about 780 GameTests on 2026-11-29.
- Nothing renamed or removed within a major version, and old saves tested: [COMPATIBILITY.md](COMPATIBILITY.md) and Part 2.2
  of [STABILITY.md](STABILITY.md).
- Sixteen engines under a tick budget: the GameTests row in [SMOKE.md](SMOKE.md). The sound budget: [SOUND-FIT.md](SOUND-FIT.md)
  and Part 2.6 of [STABILITY.md](STABILITY.md) (the sound bench). Metrics compared each release: Part 2.1 of [STABILITY.md](STABILITY.md).
  Thinning sound and particles: "For modpack makers" in [LISTING.md](LISTING.md).
- Open source under MIT: `mod_license` in `gradle.properties` and the `LICENSE` file.
- Fuel shared along the crankshaft, starting, compression and spark: [DESIGN.md](DESIGN.md) (the fuel gallery, "Starting",
  and the fuel tooltips).
- Stopping with redstone on a camshaft line: the Camshaft Ponder page and `FuelCutGameTests`. Rotaries: the Exhaust Brake page.
- Fuels and the mods they come from: "Feed it" in [LISTING.md](LISTING.md), and each mod's checks in
  [COMPAT-CHECKS.md](COMPAT-CHECKS.md).
- Create's speed limit: "Recommended: raise Create's RPM limit" in [LISTING.md](LISTING.md), and
  [CONFIG.md](CONFIG.md).
- Forge Energy on batteries and the Alternator, and what has been run with Power Grid: its row in [COMPAT.md](COMPAT.md).
- The wear mode being off by default: `wearMode` in [CONFIG.md](CONFIG.md).
- How AI is used: [AI.md](AI.md), the page the trailer descriptions already link to.
