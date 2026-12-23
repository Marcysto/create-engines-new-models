# AmbientSounds 6.3.11: 80.0% (12/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/51443272806), with its logs and reports.

## Failed in the client audit

~~~text
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has a face with the missing texture (down)
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has the missing texture as its break-particle sprite
[models] item jerry_can - has a face with the missing texture
[render] gallery_0 has no missing-texture pink - 0.064% of the frame is the missing-texture colour
[render] gallery_1 has no missing-texture pink - 0.074% of the frame is the missing-texture colour
~~~

## Errors in the log

~~~text
[23Dec2026 21:49:17.085] [Worker-Main-1/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:51:05.329] [Worker-Main-2/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:51:46.270] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[23Dec2026 21:51:46.651] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[23Dec2026 21:51:46.661] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID d3f82753-dae1-4d41-8998-8b03ea884032
~~~
