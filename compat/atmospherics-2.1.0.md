# Atmospherics 2.1.0: 88.8% (8/9)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/50795167256), with its logs and reports.

## Failed GameTests

~~~text
arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent failed at 8844193, -60, -13526341! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit failed at 8844246, -60, -13526341! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
arevvedrotarycarriedintoastructurekeepsitsshaftcurrent failed at 8844140, -60, -13526287! At tick 1585 the engine stopped: engine 0.0 rpm, STALLED
adrycellisnotwornbythecoldbutaplainbatteryis failed at 8844355, -60, -13526287! Both are in the cold: 0.0
apropellerblowingataradiatorcoolsitandflippingitmovesthewash failed at 8844224, -60, -13526065! the wash is on exactly one side of a propeller, got false then false when reversed; first thrust 15.999995231628418 airflow 1.5999995470046926 active true facing north airflow 1.0, then thrust -15.999995231628418 airflow -1.5999995470046926 active true facing north motor -16.0
dryenginerunsslowerthananoiledone failed at 8844288, -60, -13522729! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@c3198b4, lines=1, thinning=0.0, roughness=0.38546 ...
~~~
