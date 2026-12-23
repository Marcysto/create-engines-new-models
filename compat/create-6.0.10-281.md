# Create 6.0.10-281: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/51443272806), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Failed in the client audit

~~~text
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has a face with the missing texture (down)
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has the missing texture as its break-particle sprite
[models] item jerry_can - has a face with the missing texture
[render] gallery_0 has no missing-texture pink - 0.057% of the frame is the missing-texture colour
[render] gallery_1 has no missing-texture pink - 0.070% of the frame is the missing-texture colour
~~~

## Errors in the log

~~~text
[23Dec2026 21:45:59.909] [Worker-Main-2/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:47:46.770] [Worker-Main-3/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:48:26.119] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[23Dec2026 21:48:27.638] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 92def1fe-cd3a-464a-a90d-84701ed69ff1
[23Dec2026 21:48:27.648] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 5b10cc80-ac5b-44b6-bfb9-6241f5ffe91a
~~~
