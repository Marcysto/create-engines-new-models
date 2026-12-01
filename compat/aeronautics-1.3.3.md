# Aeronautics 1.3.3: 89.4% (17/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/46670391746), with its logs and reports.

## Failed in the client audit

~~~text
[models] block air_intake - state Block{create_engines:air_intake}[facing=north] has the missing texture as its break-particle sprite
[models] an intake manifold breaks in block/engine_casing - state Block{create_engines:intake_manifold}[casing_style=plain,down=false,east=false,encased=true,north=false,south=false,up=false,west=false] breaks in block/copper_panel
~~~

## Failed GameTests

~~~text
readingredstoneattheedgeloadsnochunk failed at -9098359, -60, 13723422! reading the redstone at 0,0 loaded the chunk at offset -1,0
~~~
