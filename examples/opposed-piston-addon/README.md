# Opposed piston addon: an example addon for Create: Engine Engineer

A complete, separate mod that adds an **Opposed Piston Cylinder**: a two-stroke diesel with two pistons in one bore, each on a
crankshaft of its own, and no head. Where the [racing addon](../racing-addon) changes the mod's own parts with data, this one
brings a new kind of engine, with its own gas, timing, burning and fuel tank. It is built against the finished jar, not the source,
and needs **API 1.5**: the cylinder's source supplies only the shape of its bore, and the mod does the gas, injection and burn (`Chamber`), from the diesel in the cylinder's own tank (`fuelAt`).

## Building one in game

1. Two crankshafts side by side with one block between them, geared together so they turn as one: three cogwheels in a row at one
   end does it.
2. A **Crank Throw** in each, facing each other across the gap.
3. The **Opposed Piston Cylinder** in the gap, its bore running from one throw to the other.
4. An oil pan beside a crankshaft, with engine oil: with no head, the pan is where this engine's oil lives.
5. Diesel piped into the cylinder itself (1000 mB), and a starter on a crankshaft.

More cylinders go between more pairs of throws along the same two cranks; they share the turn out evenly. A redstone signal on a
cylinder closes its injectors, wide open at no signal and shut at 15. The goggles on the crankshaft show each cylinder's diesel.

## What it contains

| File | What it is |
| --- | --- |
| `OpposedPistonSource.java` | the engine: a `TorqueSource` that is the shape of the bore (a `Chamber.Geometry`), fires once a turn through the mod's combustion, and offers itself to the dynamometer (`ratingCopy`) |
| `OpposedPistonProvider.java` | an `EngineSourceProvider` that finds the cylinders between an engine's two cranks and names each one's tank (`fuelAt`) |
| `OpposedCylinderBlock.java`, `OpposedCylinderBlockEntity.java` | the block, its fluid tank and its redstone throttle |
| `OpposedControl.java` | the throttle and the tank level the block entity tells the source |
| `OpposedAddon.java` | registration |
| `OpposedGameTests.java` | builds the engine and checks it runs, offers stress capacity, burns its diesel, does neither when dry, and loses the cylinder when it is broken |

The guide is [docs/ADDONS.md](../../docs/ADDONS.md), "A provider and a source".

## What it does not do

It is an example, kept short: there are no moving pistons (an addon's renderer would turn them by `EngineApi.crankAngle`) or sounds, it ignores the crank throws' angle dials, it does not
breathe through intake pipes or take a turbocharger of its own, and it burns diesel only. Its figures are not balanced against
the mod's engines.

## Running its GameTests

Build the mod's jar once, then run the addon's tests. From the repository root:

```bash
./gradlew jar
./gradlew -p examples/opposed-piston-addon runGameTestServer
```

Look for `All 4 required tests passed` in the output. The game does not fail the build when a test fails, so search the log for it
every time. To test against a different jar, pass `-Pce_jar=<path to the create_engines jar>`.

The build is not part of the mod's own build, so it never ships and the mod's tests do not run it. The mod's
`ExampleAddonUsesOnlyTheApiTest` does check that it names nothing outside the public API.
