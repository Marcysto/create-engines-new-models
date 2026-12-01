# Jade 15.10.6: 80.0% (20/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/46670391746), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Failed in the client audit

~~~text
[models] block air_intake - state Block{create_engines:air_intake}[facing=north] has the missing texture as its break-particle sprite
[models] an intake manifold breaks in block/engine_casing - state Block{create_engines:intake_manifold}[casing_style=plain,down=false,east=false,encased=true,north=false,south=false,up=false,west=false] breaks in block/copper_panel
~~~
