# Power Grid 0.6.2: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/46519598477), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Errors in the log

~~~text
[30Nov2026 21:56:16.518] [modloading-sync-worker/ERROR] [net.neoforged.fml.javafmlmod.FMLModContainer/]: Exception caught during firing event: Found unused register callbacks, see logs
[30Nov2026 21:56:16.519] [modloading-sync-worker/ERROR] [net.neoforged.fml.ModContainer/LOADING]: Caught exception during event net.neoforged.neoforge.registries.RegisterEvent@73c6be44 dispatch for modid create
[30Nov2026 21:56:17.669] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Failed to register some entries, see suppressed exceptions for details
[30Nov2026 21:56:17.673] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Rolling back to VANILLA state
[30Nov2026 21:56:17.678] [main/FATAL] [net.neoforged.fml.ModLoader/LOADING]: Failed to wait for future Registry initialization, 1 errors found
[30Nov2026 21:56:17.920] [main/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (0/21)
[30Nov2026 21:56:17.930] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID d1f4f72a-00c3-4d79-85f0-9669e6e29ed1
[30Nov2026 21:56:17.930] [main/FATAL] [net.neoforged.neoforge.server.loading.ServerModLoader/]: Crash report saved to ./crash-reports/crash-2026-11-30_21.56.17-fml.txt
[30Nov2026 21:56:17.931] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 6dd47ff7-70e6-4597-826a-187f0815c686
[30Nov2026 21:56:17.931] [main/ERROR] [net.minecraft.server.Main/FATAL]: Failed to start the minecraft server
~~~
