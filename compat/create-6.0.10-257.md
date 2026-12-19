# Create 6.0.10-257: 92.3% (12/13)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/50484097250), with its logs and reports.

## Failed GameTests

~~~text
adrycellisnotwornbythecoldbutaplainbatteryis failed at -4375921, -60, 9610699! Both are in the cold: 0.0
dryenginerunsslowerthananoiledone failed at -4375988, -60, 9614257! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@2438b971, lines=1, thinning=0.0, roughness=0.38546 ...
~~~
