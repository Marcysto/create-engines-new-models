# Balance sweep

Every fuel, cylinder build, induction setup and ignition mode of one 6-cylinder in-line engine, run on the dynamometer with
unlimited fuel, an air-matched shot and Create's usual 256 RPM limit. Power is SU at the best speed; a steam engine is 16384 SU. Economy is SU
of power for each mB per second of fuel. The ignition modes are a spark plug, compression alone, and a pilot shot (no plug: the main fuel is lit by a
small shot of diesel from a pilot tank, which costs diesel as well as the main fuel). A dash means the engine does not run in that mode. This file is
written by `BalanceSweepTest` from the real simulation and the test fails if it no longer matches: after a change you meant, run the test with
`BALANCE_SWEEP_REGEN=1` and the diff of this file is the review. It only measures. The limits that hold the tiers are in
`ProgressionBalanceTest` and `CombustionOutputTest`.

## What a bucket costs

A bucket (1000 mB) of each fuel through the shipped column recipes in `data/create_engines/recipe/refining/`, walked back to the raw feed:
gasoline and kerosene are made from diesel, which is made from plant oil. Read from the recipe files, so it moves when they do. Catalyst
items are added up with the prices below, which are the author's ordering and first-pass numbers. Biodiesel and naphtha have no
column recipe here (biodiesel is made in a basin, naphtha comes from other mods) and have no cost in this sweep. Costs count heat, a turning Compression Condenser and the zinc a Catalyst Section takes to keep (see below) but not
the cost of building the column. A pilot-shot engine's work per cost adds the diesel its pilot shots burn, at diesel's own cost.

Prices, in units where a coal is 1: coals 1.0, logs that burn 0.5, blaze powder 10.0, glowstone dust 3.0, nether wart 3.0, plant oil 4.0 per bucket, sugar mash 4.0 per bucket, water 0.5 per bucket, zinc ingot 2.0. Coal is the lowest tier of catalyst, nether wart the middle, blaze powder the high; sugar mash
costs more than water, and plant oil and sugar mash cost about the same (the author's ordering). Glowstone dust and burnable logs were not
ranked by the author: glowstone is priced as wart (a nether item) and logs at half a coal (a coal is one extra step on a log, the author's figure). Change `PRICE` in `BalanceSweepTest` and regenerate to retune.
Heat is priced per bucket of feed through a route, divided by the route's speed (a slow route holds the burner longer): no heat 0.0, heated 1.0, superheated 3.0. So the same recipe
at a hotter heat costs more. These are first-pass figures for the author to tune (`HEAT_PRICE` in `BalanceSweepTest`).
A route that compresses a gas is priced 1.0 per bucket of feed, divided by its speed, for the condenser's load on its shaft. A route that needs a Catalyst Section adds the zinc that keeps it: a zinc ingot takes one step of wear off, one step is 16000 mB of feed, and a zinc ingot is priced at its entry above (the upkeep applies in the wear mode; out of it the bed never wears, and the section's one-off crafting cost is not counted).
Electricity is not priced: the injector assist and ignition coil show the charge they draw (below).

| Fuel | Raw feed per bucket (mB) | Catalyst items per bucket | What the column needs | Cost per bucket |
| --- | ---: | --- | --- | ---: |
| Plant oil | 1000 plant oil | none | none | 4.0 |
| Biodiesel | no column recipe | — | — | — |
| Diesel | 909 plant oil | 0.91 #coals | heated base | 5.5 |
| Kerosene | 826 plant oil | 0.91 glowstone_dust, 0.83 #coals | heated base | 8.8 |
| Naphtha | no column recipe | — | — | — |
| Gasoline | 826 plant oil | 0.91 blaze_powder, 0.83 #coals | heated base | 15.3 |
| Ethanol | 5882 sugar mash | 5.88 nether_wart | heated base | 52.9 |
| Methanol | 3788 water | 94.70 #logs_that_burn | superheated base | 72.0 |
| Methanol, synthesis | 3571 wood liquor | 0.22 zinc_ingot | superheated base, turning Compression Condenser, Catalyst Section | 64.7 |
| Ethanol, superheated | 2941 sugar mash | 2.94 nether_wart | superheated base | 38.2 |

## Crude / Naturally aspirated / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18173 | 1.11 | 96 | 2.21 | 8207 | 2051739 |
| Biodiesel | 19586 | 1.20 | 96 | 2.09 | 9393 | — |
| Diesel | 22368 | 1.37 | 96 | 2.09 | 10718 | 1965046 |
| Kerosene | 26888 | 1.64 | 96 | 2.29 | 11734 | 1340236 |
| Naphtha | 27858 | 1.70 | 96 | 2.45 | 11371 | — |
| Gasoline | 29916 | 1.83 | 96 | 2.37 | 12627 | 827366 |
| Ethanol | 28627 | 1.75 | 96 | 3.86 | 7411 | 139990 |
| Methanol | 29609 | 1.81 | 96 | 5.35 | 5530 | 76841 |

## Crude / Naturally aspirated / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18057 | 1.10 | 80 | 1.98 | 9143 | 2285675 |
| Biodiesel | 19330 | 1.18 | 80 | 1.86 | 10394 | — |
| Diesel | 22022 | 1.34 | 96 | 2.09 | 10552 | 1934510 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / Naturally aspirated / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18057 | 1.10 | 80 | 1.98 | 0.00 | 9143 | 2285675 |
| Biodiesel | 19330 | 1.18 | 80 | 1.86 | 0.00 | 10394 | — |
| Diesel | 22022 | 1.34 | 96 | 2.09 | 0.00 | 10552 | 1934510 |
| Kerosene | 25776 | 1.57 | 96 | 2.29 | 0.18 | 11248 | 1223654 |
| Naphtha | 26694 | 1.63 | 96 | 2.45 | 0.20 | 10895 | — |
| Gasoline | 28702 | 1.75 | 96 | 2.37 | 0.19 | 12113 | 771650 |
| Ethanol | 27289 | 1.67 | 96 | 3.86 | 0.31 | 7064 | 132342 |
| Methanol | 28123 | 1.72 | 96 | 5.35 | 0.43 | 5252 | 72539 |

## Crude / 1 turbo / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 16440 | 1.00 | 96 | 3.16 | 5199 | 1299856 |
| Biodiesel | 17892 | 1.09 | 96 | 2.98 | 5995 | — |
| Diesel | 20722 | 1.26 | 96 | 3.00 | 6907 | 1266353 |
| Kerosene | 47258 | 2.88 | 128 | 4.03 | 11729 | 1339623 |
| Naphtha | 48829 | 2.98 | 128 | 4.31 | 11330 | — |
| Gasoline | 52413 | 3.20 | 128 | 4.17 | 12566 | 823345 |
| Ethanol | 50428 | 3.08 | 128 | 6.70 | 7521 | 142067 |
| Methanol | 52093 | 3.18 | 128 | 9.07 | 5740 | 79762 |

## Crude / 1 turbo / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 32009 | 1.95 | 112 | 3.59 | 8917 | 2229293 |
| Biodiesel | 34378 | 2.10 | 112 | 3.39 | 10155 | — |
| Diesel | 38930 | 2.38 | 112 | 3.40 | 11461 | 2101115 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / 1 turbo / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 32009 | 1.95 | 112 | 3.59 | 0.00 | 8917 | 2229293 |
| Biodiesel | 34378 | 2.10 | 112 | 3.39 | 0.00 | 10155 | — |
| Diesel | 38930 | 2.38 | 112 | 3.40 | 0.00 | 11461 | 2101115 |
| Kerosene | 44834 | 2.74 | 112 | 3.74 | 0.30 | 11978 | 1303117 |
| Naphtha | 46262 | 2.82 | 112 | 4.00 | 0.32 | 11553 | — |
| Gasoline | 49575 | 3.03 | 112 | 3.88 | 0.31 | 12788 | 814644 |
| Ethanol | 47623 | 2.91 | 112 | 6.23 | 0.50 | 7643 | 143190 |
| Methanol | 46847 | 2.86 | 128 | 9.09 | 0.73 | 5155 | 71192 |

## Crude / 2 turbos / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18754 | 1.14 | 96 | 3.33 | 5631 | 1407683 |
| Biodiesel | 20202 | 1.23 | 96 | 3.14 | 6437 | — |
| Diesel | 23019 | 1.40 | 96 | 3.15 | 7319 | 1341859 |
| Kerosene | 49626 | 3.03 | 128 | 4.15 | 11958 | 1365766 |
| Naphtha | 51194 | 3.12 | 128 | 4.43 | 11556 | — |
| Gasoline | 54822 | 3.35 | 128 | 4.29 | 12778 | 837286 |
| Ethanol | 52781 | 3.22 | 112 | 6.41 | 8229 | 155441 |
| Methanol | 54664 | 3.34 | 128 | 9.34 | 5851 | 81295 |

## Crude / 2 turbos / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 34310 | 2.09 | 112 | 3.72 | 9221 | 2305357 |
| Biodiesel | 36688 | 2.24 | 112 | 3.51 | 10467 | — |
| Diesel | 41260 | 2.52 | 112 | 3.51 | 11754 | 2154906 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / 2 turbos / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 34310 | 2.09 | 112 | 3.72 | 0.00 | 9221 | 2305357 |
| Biodiesel | 36688 | 2.24 | 112 | 3.51 | 0.00 | 10467 | — |
| Diesel | 41260 | 2.52 | 112 | 3.51 | 0.00 | 11754 | 2154906 |
| Kerosene | 47167 | 2.88 | 112 | 3.86 | 0.31 | 12223 | 1329726 |
| Naphtha | 48600 | 2.97 | 112 | 4.13 | 0.33 | 11777 | — |
| Gasoline | 51939 | 3.17 | 112 | 3.99 | 0.32 | 13011 | 828819 |
| Ethanol | 49933 | 3.05 | 112 | 6.42 | 0.51 | 7782 | 145786 |
| Methanol | 49188 | 3.00 | 128 | 9.35 | 0.75 | 5262 | 72680 |

## Crude / Supercharger / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 17797 | 1.09 | 80 | 2.80 | 6349 | 1587171 |
| Biodiesel | 18740 | 1.14 | 80 | 2.64 | 7101 | — |
| Diesel | 21161 | 1.29 | 80 | 2.64 | 8016 | 1469616 |
| Kerosene | 45878 | 2.80 | 128 | 3.89 | 11787 | 1346193 |
| Naphtha | 47387 | 2.89 | 128 | 4.16 | 11391 | — |
| Gasoline | 50729 | 3.10 | 128 | 4.02 | 12622 | 827025 |
| Ethanol | 47773 | 2.92 | 128 | 6.48 | 7372 | 139255 |
| Methanol | 48378 | 2.95 | 128 | 8.84 | 5473 | 76050 |

## Crude / Supercharger / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31239 | 1.91 | 112 | 3.51 | 8892 | 2222976 |
| Biodiesel | 33400 | 2.04 | 112 | 3.31 | 10101 | — |
| Diesel | 37588 | 2.29 | 112 | 3.31 | 11369 | 2084244 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / Supercharger / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31239 | 1.91 | 112 | 3.51 | 0.00 | 8892 | 2222976 |
| Biodiesel | 33400 | 2.04 | 112 | 3.31 | 0.00 | 10101 | — |
| Diesel | 37588 | 2.29 | 112 | 3.31 | 0.00 | 11369 | 2084244 |
| Kerosene | 43002 | 2.62 | 112 | 3.63 | 0.29 | 11862 | 1290471 |
| Naphtha | 44348 | 2.71 | 112 | 3.87 | 0.31 | 11445 | — |
| Gasoline | 47402 | 2.89 | 112 | 3.75 | 0.30 | 12657 | 806270 |
| Ethanol | 44540 | 2.72 | 112 | 6.04 | 0.48 | 7377 | 138212 |
| Methanol | 44982 | 2.75 | 112 | 8.23 | 0.66 | 5465 | 75475 |

## Crude / Turbo + intercooler / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18493 | 1.13 | 96 | 3.40 | 5433 | 1358181 |
| Biodiesel | 20066 | 1.22 | 96 | 3.21 | 6243 | — |
| Diesel | 23134 | 1.41 | 96 | 3.23 | 7155 | 1311753 |
| Kerosene | 52280 | 3.19 | 128 | 4.35 | 12015 | 1372242 |
| Naphtha | 53974 | 3.29 | 128 | 4.65 | 11596 | — |
| Gasoline | 57845 | 3.53 | 128 | 4.51 | 12840 | 841325 |
| Ethanol | 56216 | 3.43 | 128 | 7.29 | 7707 | 145570 |
| Methanol | 57650 | 3.52 | 144 | 10.50 | 5489 | 76271 |

## Crude / Turbo + intercooler / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 35593 | 2.17 | 112 | 3.88 | 9183 | 2295634 |
| Biodiesel | 38158 | 2.33 | 112 | 3.66 | 10437 | — |
| Diesel | 43083 | 2.63 | 112 | 3.67 | 11740 | 2152348 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / Turbo + intercooler / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 35593 | 2.17 | 112 | 3.88 | 0.00 | 9183 | 2295634 |
| Biodiesel | 38158 | 2.33 | 112 | 3.66 | 0.00 | 10437 | — |
| Diesel | 43083 | 2.63 | 112 | 3.67 | 0.00 | 11740 | 2152348 |
| Kerosene | 49471 | 3.02 | 112 | 4.05 | 0.32 | 12229 | 1330474 |
| Naphtha | 51014 | 3.11 | 112 | 4.33 | 0.35 | 11788 | — |
| Gasoline | 54597 | 3.33 | 112 | 4.19 | 0.34 | 13030 | 830027 |
| Ethanol | 50858 | 3.10 | 128 | 7.30 | 0.58 | 6963 | 130456 |
| Methanol | 50147 | 3.06 | 144 | 10.51 | 0.84 | 4770 | 65875 |

## Precision / Naturally aspirated / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31988 | 1.95 | 144 | 3.32 | 9643 | 2410713 |
| Biodiesel | 34202 | 2.09 | 144 | 3.12 | 10949 | — |
| Diesel | 38755 | 2.37 | 160 | 3.33 | 11632 | 2132462 |
| Kerosene | 46139 | 2.82 | 160 | 3.66 | 12613 | 1440547 |
| Naphtha | 47713 | 2.91 | 160 | 3.91 | 12199 | — |
| Gasoline | 51087 | 3.12 | 160 | 3.78 | 13507 | 885036 |
| Ethanol | 48896 | 2.98 | 160 | 6.17 | 7930 | 149781 |
| Methanol | 50449 | 3.08 | 160 | 8.55 | 5903 | 82015 |

## Precision / Naturally aspirated / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31423 | 1.92 | 128 | 3.07 | 10226 | 2556578 |
| Biodiesel | 33577 | 2.05 | 144 | 3.12 | 10748 | — |
| Diesel | 37865 | 2.31 | 144 | 3.13 | 12110 | 2220171 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Naturally aspirated / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31423 | 1.92 | 128 | 3.07 | 0.00 | 10226 | 2556578 |
| Biodiesel | 33577 | 2.05 | 144 | 3.12 | 0.00 | 10748 | — |
| Diesel | 37865 | 2.31 | 144 | 3.13 | 0.00 | 12110 | 2220171 |
| Kerosene | 43659 | 2.66 | 160 | 3.66 | 0.29 | 11932 | 1298117 |
| Naphtha | 45132 | 2.75 | 160 | 3.91 | 0.31 | 11537 | — |
| Gasoline | 48388 | 2.95 | 160 | 3.78 | 0.30 | 12791 | 814804 |
| Ethanol | 46017 | 2.81 | 160 | 6.17 | 0.49 | 7461 | 139777 |
| Methanol | 47319 | 2.89 | 160 | 8.55 | 0.68 | 5535 | 76448 |

## Precision / 1 turbo / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30448 | 1.86 | 144 | 4.83 | 6302 | 1575485 |
| Biodiesel | 32718 | 2.00 | 144 | 4.56 | 7179 | — |
| Diesel | 37447 | 2.29 | 176 | 5.21 | 7185 | 1317314 |
| Kerosene | 80248 | 4.90 | 192 | 6.11 | 13135 | 1500242 |
| Naphtha | 82691 | 5.05 | 192 | 6.53 | 12656 | — |
| Gasoline | 88305 | 5.39 | 192 | 6.32 | 13969 | 915282 |
| Ethanol | 85119 | 5.20 | 192 | 10.16 | 8376 | 158211 |
| Methanol | 87847 | 5.36 | 192 | 13.77 | 6380 | 88651 |

## Precision / 1 turbo / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 56468 | 3.45 | 176 | 5.60 | 10081 | 2520320 |
| Biodiesel | 60267 | 3.68 | 176 | 5.28 | 11415 | — |
| Diesel | 67533 | 4.12 | 176 | 5.29 | 12760 | 2339345 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / 1 turbo / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 56468 | 3.45 | 176 | 5.60 | 0.00 | 10081 | 2520320 |
| Biodiesel | 60267 | 3.68 | 176 | 5.28 | 0.00 | 11415 | — |
| Diesel | 67533 | 4.12 | 176 | 5.29 | 0.00 | 12760 | 2339345 |
| Kerosene | 76527 | 4.67 | 176 | 5.82 | 0.47 | 13139 | 1429403 |
| Naphtha | 78772 | 4.81 | 176 | 6.23 | 0.50 | 12645 | — |
| Gasoline | 84050 | 5.13 | 176 | 6.03 | 0.48 | 13944 | 888274 |
| Ethanol | 80774 | 4.93 | 176 | 9.69 | 0.78 | 8336 | 156169 |
| Methanol | 83170 | 5.08 | 176 | 13.13 | 1.05 | 6332 | 87452 |

## Precision / 2 turbos / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33070 | 2.02 | 144 | 5.01 | 6604 | 1650998 |
| Biodiesel | 35473 | 2.17 | 176 | 5.37 | 6601 | — |
| Diesel | 40241 | 2.46 | 176 | 5.38 | 7481 | 1371432 |
| Kerosene | 83007 | 5.07 | 192 | 6.25 | 13285 | 1517307 |
| Naphtha | 85872 | 5.24 | 192 | 6.69 | 12833 | — |
| Gasoline | 91325 | 5.57 | 176 | 6.15 | 14859 | 973598 |
| Ethanol | 87770 | 5.36 | 192 | 10.37 | 8467 | 159936 |
| Methanol | 90943 | 5.55 | 192 | 14.04 | 6477 | 89993 |

## Precision / 2 turbos / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 59065 | 3.61 | 176 | 5.76 | 10255 | 2563717 |
| Biodiesel | 62840 | 3.84 | 176 | 5.41 | 11608 | — |
| Diesel | 70134 | 4.28 | 176 | 5.42 | 12945 | 2373215 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / 2 turbos / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 59065 | 3.61 | 176 | 5.76 | 0.00 | 10255 | 2563717 |
| Biodiesel | 62840 | 3.84 | 176 | 5.41 | 0.00 | 11608 | — |
| Diesel | 70134 | 4.28 | 176 | 5.42 | 0.00 | 12945 | 2373215 |
| Kerosene | 78998 | 4.82 | 176 | 5.94 | 0.48 | 13291 | 1446005 |
| Naphtha | 81588 | 4.98 | 176 | 6.36 | 0.51 | 12830 | — |
| Gasoline | 86667 | 5.29 | 176 | 6.15 | 0.49 | 14094 | 897841 |
| Ethanol | 83331 | 5.09 | 176 | 9.92 | 0.79 | 8399 | 157356 |
| Methanol | 86108 | 5.26 | 176 | 13.41 | 1.07 | 6421 | 88687 |

## Precision / Supercharger / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30108 | 1.84 | 144 | 4.74 | 6346 | 1586621 |
| Biodiesel | 32222 | 1.97 | 160 | 4.80 | 6716 | — |
| Diesel | 36475 | 2.23 | 160 | 4.80 | 7599 | 1393200 |
| Kerosene | 75088 | 4.58 | 192 | 5.82 | 12903 | 1473690 |
| Naphtha | 77394 | 4.72 | 192 | 6.22 | 12443 | — |
| Gasoline | 82542 | 5.04 | 192 | 6.01 | 13735 | 899959 |
| Ethanol | 77943 | 4.76 | 192 | 9.69 | 8044 | 151951 |
| Methanol | 78865 | 4.81 | 192 | 13.22 | 5967 | 82912 |

## Precision / Supercharger / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 53033 | 3.24 | 176 | 5.38 | 9854 | 2463477 |
| Biodiesel | 56476 | 3.45 | 176 | 5.07 | 11150 | — |
| Diesel | 63119 | 3.85 | 176 | 5.06 | 12463 | 2284835 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Supercharger / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 53033 | 3.24 | 176 | 5.38 | 0.00 | 9854 | 2463477 |
| Biodiesel | 56476 | 3.45 | 176 | 5.07 | 0.00 | 11150 | — |
| Diesel | 63119 | 3.85 | 176 | 5.06 | 0.00 | 12463 | 2284835 |
| Kerosene | 71407 | 4.36 | 176 | 5.55 | 0.44 | 12860 | 1399111 |
| Naphtha | 73516 | 4.49 | 176 | 5.93 | 0.47 | 12387 | — |
| Gasoline | 78353 | 4.78 | 176 | 5.74 | 0.46 | 13661 | 870217 |
| Ethanol | 73734 | 4.50 | 176 | 9.25 | 0.74 | 7974 | 149395 |
| Methanol | 74385 | 4.54 | 176 | 12.61 | 1.01 | 5897 | 81438 |

## Precision / Turbo + intercooler / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33814 | 2.06 | 160 | 5.62 | 6019 | 1504871 |
| Biodiesel | 36520 | 2.23 | 176 | 5.60 | 6518 | — |
| Diesel | 41752 | 2.55 | 176 | 5.63 | 7420 | 1360366 |
| Kerosene | 88294 | 5.39 | 192 | 6.60 | 13370 | 1527090 |
| Naphtha | 90937 | 5.55 | 192 | 7.06 | 12876 | — |
| Gasoline | 97020 | 5.92 | 192 | 6.83 | 14197 | 930225 |
| Ethanol | 94384 | 5.76 | 192 | 11.07 | 8529 | 161097 |
| Methanol | 98451 | 6.01 | 192 | 15.14 | 6505 | 90381 |

## Precision / Turbo + intercooler / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 62356 | 3.81 | 176 | 6.05 | 10299 | 2574684 |
| Biodiesel | 66472 | 4.06 | 176 | 5.71 | 11646 | — |
| Diesel | 74338 | 4.54 | 176 | 5.72 | 12989 | 2381399 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Turbo + intercooler / pilot shot

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Pilot diesel (mB/s) | Economy | Work per cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 62356 | 3.81 | 176 | 6.05 | 0.00 | 10299 | 2574684 |
| Biodiesel | 66472 | 4.06 | 176 | 5.71 | 0.00 | 11646 | — |
| Diesel | 74338 | 4.54 | 176 | 5.72 | 0.00 | 12989 | 2381399 |
| Kerosene | 84076 | 5.13 | 176 | 6.30 | 0.50 | 13346 | 1451901 |
| Naphtha | 86503 | 5.28 | 176 | 6.74 | 0.54 | 12838 | — |
| Gasoline | 92215 | 5.63 | 176 | 6.52 | 0.52 | 14143 | 900947 |
| Ethanol | 89438 | 5.46 | 176 | 10.56 | 0.84 | 8470 | 158683 |
| Methanol | 93090 | 5.68 | 176 | 14.45 | 1.16 | 6442 | 88975 |

## Who leads each group

The fuel with the most power, the fuel with the best economy, and the fuel that gives the most work for what a bucket costs (the prices
above) in each group, then any fuel that leads nowhere. A fuel that is never best is either a cheap early fuel by design or a question for
the author. Biodiesel and naphtha have no cost, so they cannot lead on it.

| Group | Most power | Best economy | Most work per cost |
| --- | --- | --- | --- |
| Crude / Naturally aspirated / spark | Gasoline | Gasoline | Plant oil |
| Crude / Naturally aspirated / compression | Diesel | Diesel | Plant oil |
| Crude / Naturally aspirated / pilot shot | Gasoline | Gasoline | Plant oil |
| Crude / 1 turbo / spark | Gasoline | Gasoline | Kerosene |
| Crude / 1 turbo / compression | Diesel | Diesel | Plant oil |
| Crude / 1 turbo / pilot shot | Gasoline | Gasoline | Plant oil |
| Crude / 2 turbos / spark | Gasoline | Gasoline | Plant oil |
| Crude / 2 turbos / compression | Diesel | Diesel | Plant oil |
| Crude / 2 turbos / pilot shot | Gasoline | Gasoline | Plant oil |
| Crude / Supercharger / spark | Gasoline | Gasoline | Plant oil |
| Crude / Supercharger / compression | Diesel | Diesel | Plant oil |
| Crude / Supercharger / pilot shot | Gasoline | Gasoline | Plant oil |
| Crude / Turbo + intercooler / spark | Gasoline | Gasoline | Kerosene |
| Crude / Turbo + intercooler / compression | Diesel | Diesel | Plant oil |
| Crude / Turbo + intercooler / pilot shot | Gasoline | Gasoline | Plant oil |
| Precision / Naturally aspirated / spark | Gasoline | Gasoline | Plant oil |
| Precision / Naturally aspirated / compression | Diesel | Diesel | Plant oil |
| Precision / Naturally aspirated / pilot shot | Gasoline | Gasoline | Plant oil |
| Precision / 1 turbo / spark | Gasoline | Gasoline | Plant oil |
| Precision / 1 turbo / compression | Diesel | Diesel | Plant oil |
| Precision / 1 turbo / pilot shot | Gasoline | Gasoline | Plant oil |
| Precision / 2 turbos / spark | Gasoline | Gasoline | Plant oil |
| Precision / 2 turbos / compression | Diesel | Diesel | Plant oil |
| Precision / 2 turbos / pilot shot | Gasoline | Gasoline | Plant oil |
| Precision / Supercharger / spark | Gasoline | Gasoline | Plant oil |
| Precision / Supercharger / compression | Diesel | Diesel | Plant oil |
| Precision / Supercharger / pilot shot | Gasoline | Gasoline | Plant oil |
| Precision / Turbo + intercooler / spark | Methanol | Gasoline | Kerosene |
| Precision / Turbo + intercooler / compression | Diesel | Diesel | Plant oil |
| Precision / Turbo + intercooler / pilot shot | Methanol | Gasoline | Plant oil |

Leads nowhere: Biodiesel, Naphtha, Ethanol.

## What the injector assist and ignition coil buy

The precision build with each bonus fitted to every cylinder and all the charge it wants, against the same engine without. Both draw from a
battery bank: 0.5 sparks for each assisted shot, 0.5 for each coiled spark (200 FE a spark), and a shot they could not draw charge for is a plain one, so this is the best case. The coil only acts on a spark plug, so it does
nothing in the compression and pilot-shot modes. Charge is for both fitted, FE per second at the engine's best speed. Economy is mB per second
of main fuel for the same power, so a positive change is a better engine. Every engine here has a MAF sensor, so the injector's flow limit
applies, but at the turbochargers' default boost it seldom binds; the assist's main job is raising that limit (1.5 times) on a heavily boosted engine, which the next section measures.

### Precision / Naturally aspirated / spark

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31988 | +3.5% | +1.5% | +5.1% | -1.4% | 1267 |
| Biodiesel | 34202 | +3.3% | +1.6% | +5.1% | -1.4% | 1267 |
| Diesel | 38755 | +3.0% | +1.5% | +5.0% | +5.0% | 1267 |
| Kerosene | 46139 | +3.1% | +1.5% | +5.0% | +5.0% | 1267 |
| Naphtha | 47713 | +3.2% | +1.5% | +5.1% | +5.1% | 1267 |
| Gasoline | 51087 | +3.4% | +1.5% | +4.9% | +4.9% | 1267 |
| Ethanol | 48896 | +3.8% | +1.7% | +6.2% | +6.2% | 1269 |
| Methanol | 50449 | +4.2% | +1.8% | +7.0% | +7.0% | 1271 |

### Precision / Naturally aspirated / compression

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31423 | +5.4% | +0.0% | +5.4% | -2.4% | 570 |
| Biodiesel | 33577 | +5.3% | +0.0% | +5.3% | +5.3% | 570 |
| Diesel | 37865 | +5.1% | +0.0% | +5.1% | +5.1% | 570 |

### Precision / Naturally aspirated / pilot shot

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31423 | +5.4% | +0.0% | +5.4% | -2.4% | 570 |
| Biodiesel | 33577 | +5.3% | +0.0% | +5.3% | +5.3% | 570 |
| Diesel | 37865 | +5.1% | +0.0% | +5.1% | +5.1% | 570 |
| Kerosene | 43659 | +5.6% | +0.0% | +5.6% | +12.5% | 570 |
| Naphtha | 45132 | +5.5% | +0.0% | +5.5% | +12.5% | 570 |
| Gasoline | 48388 | +5.1% | +0.0% | +5.1% | +12.0% | 570 |
| Ethanol | 46017 | +6.3% | +0.0% | +6.3% | +13.2% | 571 |
| Methanol | 47319 | +6.7% | +0.0% | +6.7% | +13.7% | 572 |

### Precision / 1 turbo / spark

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30448 | +3.9% | +1.6% | +5.2% | -7.7% | 1400 |
| Biodiesel | 32718 | +4.5% | +2.0% | +5.7% | -7.2% | 1399 |
| Diesel | 37447 | +4.6% | +2.2% | +5.7% | +5.8% | 1399 |
| Kerosene | 80248 | +4.0% | +2.2% | +5.7% | +5.7% | 1527 |
| Naphtha | 82691 | +4.0% | +2.2% | +5.8% | +5.9% | 1527 |
| Gasoline | 88305 | +3.9% | +2.2% | +5.7% | +5.7% | 1527 |
| Ethanol | 85119 | +4.7% | +2.5% | +6.7% | +6.8% | 1528 |
| Methanol | 87847 | +5.3% | +2.7% | +7.4% | +7.4% | 1530 |

### Precision / 1 turbo / compression

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 56468 | +4.7% | +0.0% | +4.7% | +4.8% | 701 |
| Biodiesel | 60267 | +4.6% | +0.0% | +4.6% | +4.6% | 701 |
| Diesel | 67533 | +4.5% | +0.0% | +4.5% | +4.5% | 701 |

### Precision / 1 turbo / pilot shot

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 56468 | +4.7% | +0.0% | +4.7% | +4.8% | 701 |
| Biodiesel | 60267 | +4.6% | +0.0% | +4.6% | +4.6% | 701 |
| Diesel | 67533 | +4.5% | +0.0% | +4.5% | +4.5% | 701 |
| Kerosene | 76527 | +5.4% | +0.0% | +5.4% | +5.5% | 701 |
| Naphtha | 78772 | +5.5% | +0.0% | +5.5% | +5.6% | 700 |
| Gasoline | 84050 | +5.4% | +0.0% | +5.4% | +5.4% | 700 |
| Ethanol | 80774 | +6.3% | +0.0% | +6.3% | +6.3% | 701 |
| Methanol | 83170 | +6.8% | +0.0% | +6.8% | +6.9% | 702 |

### Precision / 2 turbos / spark

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33070 | +4.6% | +2.1% | +5.8% | -7.1% | 1397 |
| Biodiesel | 35473 | +4.6% | +2.3% | +5.8% | +5.8% | 1397 |
| Diesel | 40241 | +4.5% | +2.2% | +5.6% | +5.6% | 1396 |
| Kerosene | 83007 | +4.2% | +2.1% | +6.0% | +2.5% | 1646 |
| Naphtha | 85872 | +3.6% | +1.9% | +5.8% | +2.6% | 1642 |
| Gasoline | 91325 | +3.5% | +2.0% | +5.5% | -3.2% | 1649 |
| Ethanol | 87770 | +4.8% | +2.6% | +6.6% | +2.9% | 1647 |
| Methanol | 90943 | +5.0% | +2.4% | +7.2% | +6.9% | 1527 |

### Precision / 2 turbos / compression

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 59065 | +5.1% | +0.0% | +5.1% | +5.1% | 701 |
| Biodiesel | 62840 | +4.5% | +0.0% | +4.5% | +4.7% | 698 |
| Diesel | 70134 | +4.7% | +0.0% | +4.7% | +4.5% | 701 |

### Precision / 2 turbos / pilot shot

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 59065 | +5.1% | +0.0% | +5.1% | +5.1% | 701 |
| Biodiesel | 62840 | +4.5% | +0.0% | +4.5% | +4.7% | 698 |
| Diesel | 70134 | +4.7% | +0.0% | +4.7% | +4.5% | 701 |
| Kerosene | 78998 | +5.4% | +0.0% | +5.4% | +5.4% | 699 |
| Naphtha | 81588 | +5.7% | +0.0% | +5.7% | +5.3% | 702 |
| Gasoline | 86667 | +5.7% | +0.0% | +5.7% | +5.6% | 699 |
| Ethanol | 83331 | +6.2% | +0.0% | +6.2% | +6.2% | 702 |
| Methanol | 86108 | +6.7% | +0.0% | +6.7% | +6.7% | 701 |

### Precision / Supercharger / spark

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30108 | +3.5% | +1.5% | +5.2% | -2.0% | 1268 |
| Biodiesel | 32222 | +3.2% | +1.6% | +5.2% | +5.2% | 1268 |
| Diesel | 36475 | +3.0% | +1.5% | +5.0% | +5.0% | 1268 |
| Kerosene | 75088 | +4.0% | +2.1% | +5.8% | +5.8% | 1518 |
| Naphtha | 77394 | +4.0% | +2.2% | +5.9% | +5.9% | 1518 |
| Gasoline | 82542 | +3.9% | +2.1% | +5.7% | +5.7% | 1518 |
| Ethanol | 77943 | +4.6% | +2.4% | +6.8% | +6.8% | 1520 |
| Methanol | 78865 | +5.2% | +2.6% | +7.4% | +7.4% | 1522 |

### Precision / Supercharger / compression

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 53033 | +4.8% | +0.0% | +4.8% | +4.8% | 696 |
| Biodiesel | 56476 | +4.6% | +0.0% | +4.6% | +4.6% | 696 |
| Diesel | 63119 | +4.5% | +0.0% | +4.5% | +4.5% | 696 |

### Precision / Supercharger / pilot shot

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 53033 | +4.8% | +0.0% | +4.8% | +4.8% | 696 |
| Biodiesel | 56476 | +4.6% | +0.0% | +4.6% | +4.6% | 696 |
| Diesel | 63119 | +4.5% | +0.0% | +4.5% | +4.5% | 696 |
| Kerosene | 71407 | +5.3% | +0.0% | +5.3% | +5.3% | 696 |
| Naphtha | 73516 | +5.4% | +0.0% | +5.4% | +5.4% | 696 |
| Gasoline | 78353 | +5.3% | +0.0% | +5.3% | +5.3% | 696 |
| Ethanol | 73734 | +6.1% | +0.0% | +6.1% | +6.1% | 697 |
| Methanol | 74385 | +6.6% | +0.0% | +6.6% | +6.6% | 698 |

### Precision / Turbo + intercooler / spark

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33814 | +4.8% | +2.3% | +6.0% | +0.4% | 1402 |
| Biodiesel | 36520 | +4.6% | +2.2% | +5.8% | +5.9% | 1401 |
| Diesel | 41752 | +4.4% | +2.2% | +5.6% | +5.6% | 1401 |
| Kerosene | 88294 | +3.9% | +2.1% | +5.6% | +5.6% | 1529 |
| Naphtha | 90937 | +3.9% | +2.2% | +5.7% | +5.8% | 1528 |
| Gasoline | 97020 | +3.9% | +2.1% | +5.7% | +2.3% | 1649 |
| Ethanol | 94384 | +4.4% | +2.4% | +6.6% | +6.7% | 1530 |
| Methanol | 98451 | +4.9% | +2.6% | +7.3% | +7.3% | 1532 |

### Precision / Turbo + intercooler / compression

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 62356 | +4.6% | +0.0% | +4.6% | +4.7% | 702 |
| Biodiesel | 66472 | +4.5% | +0.0% | +4.5% | +4.5% | 702 |
| Diesel | 74338 | +4.4% | +0.0% | +4.4% | +4.4% | 702 |

### Precision / Turbo + intercooler / pilot shot

| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 62356 | +4.6% | +0.0% | +4.6% | +4.7% | 702 |
| Biodiesel | 66472 | +4.5% | +0.0% | +4.5% | +4.5% | 702 |
| Diesel | 74338 | +4.4% | +0.0% | +4.4% | +4.4% | 702 |
| Kerosene | 84076 | +5.3% | +0.0% | +5.3% | +5.4% | 701 |
| Naphtha | 86503 | +5.4% | +0.0% | +5.4% | +5.5% | 701 |
| Gasoline | 92215 | +5.3% | +0.0% | +5.3% | +5.4% | 701 |
| Ethanol | 89438 | +6.2% | +0.0% | +6.2% | +6.2% | 702 |
| Methanol | 93090 | +6.7% | +0.0% | +6.7% | +6.7% | 703 |

## Heavy boost and the injector limit

The precision build on spark ignition with a MAF sensor, the turbochargers' boost limit raised, and the injector assist fitted or not. A MAF sensor
asks for the fuel the air needs, and an injector can only deliver so much (`CylinderSpec.maxFuelPerShot` times the fuel's flow figure), so a fuel that
needs a bigger shot (a thin one like methanol or ethanol) runs lean once the air outgrows it. "Held back" is the most of the MAF's shot the injector
refused, in the last third of the run; the assist raises the limit 1.5 times. Charge is what the assist draws, FE per second.

### Precision / 1 turbo + intercooler at 0.6 bar

| Fuel | Power (SU) | Held back | With assist (SU) | Held back | Gain | Assist charge (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33814 | 0% | 35433 | 0% | +4.8% | 702 |
| Biodiesel | 36520 | 0% | 38197 | 0% | +4.6% | 702 |
| Diesel | 41752 | 0% | 43594 | 0% | +4.4% | 702 |
| Kerosene | 88294 | 0% | 91723 | 0% | +3.9% | 766 |
| Naphtha | 90937 | 0% | 94526 | 0% | +3.9% | 766 |
| Gasoline | 97020 | 0% | 100807 | 0% | +3.9% | 826 |
| Ethanol | 94384 | 0% | 98559 | 0% | +4.4% | 766 |
| Methanol | 98451 | 0% | 103302 | 0% | +4.9% | 703 |

### Precision / 1 turbo + intercooler at 1.0 bar

| Fuel | Power (SU) | Held back | With assist (SU) | Held back | Gain | Assist charge (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 41861 | 0% | 43747 | 0% | +4.5% | 708 |
| Biodiesel | 45299 | 0% | 47241 | 0% | +4.3% | 708 |
| Diesel | 51833 | 0% | 53988 | 0% | +4.2% | 707 |
| Kerosene | 110641 | 0% | 114977 | 0% | +3.9% | 830 |
| Naphtha | 113853 | 0% | 118477 | 0% | +4.1% | 830 |
| Gasoline | 121267 | 0% | 126278 | 0% | +4.1% | 830 |
| Ethanol | 117656 | 0% | 122954 | 0% | +4.5% | 830 |
| Methanol | 121678 | 0% | 127207 | 0% | +4.5% | 770 |

### Precision / 1 turbo + intercooler at 1.5 bar

| Fuel | Power (SU) | Held back | With assist (SU) | Held back | Gain | Assist charge (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 44314 | 0% | 46405 | 0% | +4.7% | 840 |
| Biodiesel | 49237 | 0% | 51405 | 0% | +4.4% | 840 |
| Diesel | 59163 | 0% | 61935 | 0% | +4.7% | 904 |
| Kerosene | 136330 | 0% | 141177 | 0% | +3.6% | 836 |
| Naphtha | 139371 | 0% | 145812 | 0% | +4.6% | 836 |
| Gasoline | 149083 | 0% | 155399 | 0% | +4.2% | 835 |
| Ethanol | 141041 | 1% | 150778 | 0% | +6.9% | 836 |
| Methanol | 136167 | 0% | 153273 | 0% | +12.6% | 837 |

### Precision / 2 turbos + intercooler at 1.5 bar

| Fuel | Power (SU) | Held back | With assist (SU) | Held back | Gain | Assist charge (FE/s) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 64162 | 0% | 67713 | 0% | +5.5% | 705 |
| Biodiesel | 68366 | 0% | 71388 | 0% | +4.4% | 824 |
| Diesel | 77993 | 0% | 83063 | 0% | +6.5% | 821 |
| Kerosene | 148924 | 13% | 164384 | 0% | +10.4% | 764 |
| Naphtha | 148876 | 13% | 169666 | 0% | +14.0% | 911 |
| Gasoline | 160186 | 16% | 184091 | 0% | +14.9% | 877 |
| Ethanol | 149897 | 17% | 182188 | 0% | +21.5% | 992 |
| Methanol | 133284 | 20% | 182679 | 0% | +37.1% | 838 |

## Steps between neighbours

What each step up buys on gasoline with spark ignition, so a step that buys little or nothing is easy to see.

| Step | Power before | Power after | Change |
| --- | ---: | ---: | ---: |
| Crude to precision parts | 29916 | 51087 | +70.8% |
| Precision: naturally aspirated to 1 turbo | 51087 | 88305 | +72.9% |
| Precision: naturally aspirated to 2 turbos | 51087 | 91325 | +78.8% |
| Precision: naturally aspirated to supercharger | 51087 | 82542 | +61.6% |
| Precision: naturally aspirated to turbo + intercooler | 51087 | 97020 | +89.9% |
| Precision: add an injector assist | 51087 | 52801 | +3.4% |
| Precision: add an ignition coil | 51087 | 51849 | +1.5% |
