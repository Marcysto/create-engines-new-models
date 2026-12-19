# Create 6.0.11-346: 96.4% (27/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/50484097250), with its logs and reports.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 244054, -60, -14257091! At tick 1506 the engine stopped: engine 0.0 rpm, STALLED
adrycellisnotwornbythecoldbutaplainbatteryis failed at 244004, -60, -14257037! Both are in the cold: 0.0
dryenginerunsslowerthananoiledone failed at 243937, -60, -14253479! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@102d126f, lines=1, thinning=0.0, roughness=0.38546 ...
~~~
