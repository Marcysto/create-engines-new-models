# Contributing to Create: Engine Engineer

Thank you for wanting to help. Bug reports, ideas, models and textures, and code are all welcome. This page says how to
send each, and the few rules that keep old worlds and factories working.

The mod is made at the author's direction, much of it written by an AI, and the same rules apply to every change however it
is made ([how AI is used](docs/AI.md)). Questions are welcome on the [Discord](https://discord.gg/QYVpy2dqGE).

## Reporting a bug

Open an issue on [GitHub](https://github.com/R-unic/create-engines/issues). The more of this you give, the sooner it is fixed:

- the mod's version, and Minecraft, NeoForge and Create versions (Create's build number matters), and the other mods you run;
- what you did, what you expected and what happened, and whether it happens in a new world with only Create and this mod;
- `logs/latest.log` (or the crash report in `crash-reports/`) from the run it happened in;
- for an engine that misbehaves, a screenshot of the Engineer's Goggles readout on it, and a picture of the build.

A world that stopped loading, a factory that changed after an update, a crash, a lag spike or a sound that stopped are the
bugs the author cares about most. Say so in the title.

## Suggesting a change

Open an issue or ask on the Discord. [docs/ROADMAP-3.0.md](docs/ROADMAP-3.0.md) says what is planned and what was turned
down, so you can see whether it is already on the list. The author decides what goes into the mod and how it should look, sound and
play, so for anything bigger than a fix, **ask before you write it**. Models and textures are the exception: you need not ask
first.

## Models and textures

Replace any model or texture with your own, made in [Blockbench](https://www.blockbench.net) or any editor, with no code.
[docs/HANDMADE-MODELS.md](docs/HANDMADE-MODELS.md) is the step by step guide. When a model changes shape, its selection outline
and collision change with it in the same pull request.

## Translations

Every language is machine translated first and corrected by players, and a line a person wrote always wins. Fixing one line or
adding a language is editing one plain JSON file (or an ordinary Minecraft lang file), with no API key and no Java, and
building the mod never needs Python: [docs/TRANSLATING.md](docs/TRANSLATING.md) says
how, and how the harness that translates new and changed text works. The first set of languages is planned for 2.7 (see the
roadmap).

## Code

You need a Java 21 JDK. From a clone of the repository:

```
./gradlew build
```

- `./gradlew test` runs the unit tests (the simulation, the parsers, the sound synthesis, the harness's own checks).
- `./gradlew runGameTestServer` runs the in-world GameTests.
- `./gradlew smoke` runs both and the client audit. It opens a game window and shares `run/` and `build/` with anything else, so
  run it in a private copy of the checkout ([docs/SMOKE.md](docs/SMOKE.md)).
- `python tools/ce_run.py unit` (or `gametest`, `data`, `check`, `--copy NAME` for a private copy) runs the same Gradle tasks and
  prints only the verdict and the failures.

How the simulation works is in [docs/DESIGN.md](docs/DESIGN.md), and the public API for addons in [docs/API.md](docs/API.md).

A change is finished when it has:

1. **Tests.** A new simulation behaviour gets unit tests; a new world behaviour gets GameTests; a new setting is tested at both
   ends of its range. Anything on the sound or render thread, or run every tick, also gets tests for bad input (NaN, huge, empty) and
   for allocating nothing per call. Keep the simulation, recorder and synthesizer classes free of `net.minecraft` imports so the
   unit tests can run them.
2. **Docs in the same change.** Search `README.md` and `docs/` for every name, number and behaviour you touched and fix each hit.
   Say a figure once and link to the page that owns it. The generated tables (`docs/CONFIG.md`, `docs/WEAR.md`) are regenerated,
   never edited by hand, and their tests must pass. A change players will notice goes in the changelog in
   [docs/LISTING.md](docs/LISTING.md).
3. **Small files.** New work goes in a new class split by responsibility, not onto the end of a long one; past about 800 lines,
   split first.

### Old worlds and factories come first

Within a major version (2.x until 3.0) nothing a world or a factory depends on may be removed or renamed: block, item and fluid
IDs, block state properties, saved data keys, config keys, recipe results, advancement IDs and data-map formats. A new saved key
reads as the old behaviour when it is missing. The rules, and the guards that hold them
(`src/test/resources/compat/manifest.txt`, `behaviour.txt`, `trajectories.txt` and the old-world fixtures), are in
[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).

- **A failing guard is a question, not an obstacle:** did the change alter something it should not have? Fix the code. Never
  loosen a test, widen a tolerance, delete an assertion or raise a budget to make a red check pass.
- **A change to how an existing engine behaves** (a number, a sound level, a model) is the author's decision. It goes behind a
  new block, item or option that existing builds do not use, or waits for 3.0, unless the author says otherwise, naming the
  change. Say in your pull request that your change is one.
- New blocks, items and saved keys are appended to the manifest in the same change; existing lines are never edited.

## Sending your work

1. Fork the repository and branch from `master`.
2. Keep each pull request to one thing, with its tests and docs. Describe what it does and why, and list any exception: a test
   that still fails, a rule your change bends, a screenshot or recording if it looks or sounds different.
3. Open the pull request against `master`. The `Verify` check runs `./gradlew check` (the unit tests, the architecture rules and the coverage floor) and a check
   that the generated files are up to date.
4. The author reviews it there. Merging it is the approval, and a behaviour change is only approved if the author says so.

Releases follow [docs/STABILITY.md](docs/STABILITY.md): a machine gate, then a hands-on pass by the author, then a signed
record in [docs/releases](docs/releases). You do not need to do any of that, but it is why a release can wait on a test or a
listen.

## License

The mod is under the [MIT license](LICENSE). Your contribution comes in under the same one.
