# Diesel Generators 1.3.16: 95.8% (23/24)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/Marcysto/create-engines-new-models/actions/runs/50484097250), with its logs and reports.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 8100774, -60, -2052834! At tick 1499 the engine stopped: engine 0.0 rpm, STALLED
dryenginerunsslowerthananoiledone failed at 8100657, -60, -2049222! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@1037076e, lines=1, thinning=0.0, roughness=0.38546 ...
~~~
