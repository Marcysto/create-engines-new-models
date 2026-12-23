# KubeJS 2101.7.2: 80.9% (17/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/51443272806), with its logs and reports.

## Failed in the client audit

~~~text
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has a face with the missing texture (down)
[models] block jerry_can - state Block{create_engines:jerry_can}[facing=north] has the missing texture as its break-particle sprite
[models] item jerry_can - has a face with the missing texture
[render] gallery_0 has no missing-texture pink - 0.069% of the frame is the missing-texture colour
[render] gallery_1 has no missing-texture pink - 0.087% of the frame is the missing-texture colour
~~~

## Errors in the log

~~~text
[23Dec2026 21:35:22.976] [Worker-Main-2/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:37:11.598] [Worker-Main-3/WARN] [net.minecraft.client.resources.model.ModelBakery/]: Unable to load model: 'create_engines:block/jerry_can/item' referenced from: create_engines:block/jerry_can/item: java.io.FileNotFoundException: create_engines:models/block/jerry_can/item.json
[23Dec2026 21:38:23.417] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:23.423] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:23.426] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:28.227] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:28.258] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:48.316] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:48.388] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:58.001] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null (x2)
[23Dec2026 21:38:58.002] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:38:58.018] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:39:14.104] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:39:14.193] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:39:15.433] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:39:15.458] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:44:36.931] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:44:36.958] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:44:36.981] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[23Dec2026 21:44:37.006] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
~~~
