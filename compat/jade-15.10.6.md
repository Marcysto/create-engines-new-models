# Jade 15.10.6: 72.0% (18/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/51443272806), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Failed in the client audit

~~~text
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has a face with the missing texture (down)
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has the missing texture as its break-particle sprite
[models] item jerry_can - has a face with the missing texture
[render] gallery_0 has no missing-texture pink - 0.061% of the frame is the missing-texture colour
[render] gallery_1 has no missing-texture pink - 0.070% of the frame is the missing-texture colour
~~~

## Errors in the log

~~~text
[23Dec2026 21:40:06.715] [Worker-Main-1/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:41:56.915] [Worker-Main-2/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
~~~
