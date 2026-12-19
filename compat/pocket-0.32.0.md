# Pocket Sized 0.32.0: 72.7% (8/11), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/50484097250), with its logs and reports.

## Failed checks

~~~text
An engine pocketed while running and set down on another plot keeps its drive train: Pocket Sized keeps Create's rotation links to the old plot, so a turning drive train comes apart (plain Create shafts do too)
An engine shrunk to the smallest size and left to gravity stays on the ground: it fell below the world in 6 of 6 tries (rows of plain shafts in 3 of 6)
~~~

## Failed GameTests

~~~text
arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent failed at -11123497, -60, -10189203! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit failed at -11123444, -60, -10189203! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
arevvedrotarycarriedintoastructurekeepsitsshaftcurrent failed at -11123550, -60, -10189149! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
adrycellisnotwornbythecoldbutaplainbatteryis failed at -11123335, -60, -10189149! Both are in the cold: 0.0
apropellerblowingataradiatorcoolsitandflippingitmovesthewash failed at -11123466, -60, -10188927! the wash is on exactly one side of a propeller, got false then false when reversed; first thrust 15.999995231628418 airflow 1.5999995470046926 active true facing north airflow 1.0, then thrust -15.999995231628418 airflow -1.5999995470046926 active true facing north motor -16.0
dryenginerunsslowerthananoiledone failed at -11123402, -60, -10185591! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@6dcdae22, lines=1, thinning=0.0, roughness=0.38 ...
~~~
