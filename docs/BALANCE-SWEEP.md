# Balance sweep

Every fuel, cylinder build and induction setup of one 6-cylinder in-line engine, run on the dynamometer with unlimited fuel, an
air-matched shot and Create's usual 256 RPM limit. Power is SU at the best speed; a steam engine is 16384 SU. Economy is SU of power for
each mB per second of fuel. A dash means the engine does not run in that ignition mode. This file is written by `BalanceSweepTest` from the
real simulation and the test fails if it no longer matches: after a change you meant, run the test with `BALANCE_SWEEP_REGEN=1` and the diff of
this file is the review. It only measures. The limits that hold the tiers are in `ProgressionBalanceTest` and `CombustionOutputTest`.

## What a bucket costs

A bucket (1000 mB) of each fuel through the shipped column recipes in `data/create_engines/recipe/refining/`, walked back to the raw feed:
gasoline and kerosene are made from diesel, which is made from plant oil. Read from the recipe files, so it moves when they do. Catalyst
items are different things (coal, blaze powder, glowstone, nether wart, logs), so they are listed, not added up. Biodiesel and naphtha have no
column recipe here (biodiesel is made in a basin, naphtha comes from other mods) and have no cost in this sweep. Costs do not count heat, speed or
the cost of building the column. Compare fuels only within one raw feed.

| Fuel | Raw feed per bucket (mB) | Catalyst items per bucket |
| --- | ---: | --- |
| Plant oil | 1000 plant oil | none |
| Biodiesel | no column recipe | — |
| Diesel | 909 plant oil | 0.91 #coals |
| Kerosene | 826 plant oil | 0.91 glowstone_dust, 0.83 #coals |
| Naphtha | no column recipe | — |
| Gasoline | 826 plant oil | 0.91 blaze_powder, 0.83 #coals |
| Ethanol | 5882 sugar mash | 5.88 nether_wart |
| Methanol | 3788 water | 15.15 #logs_that_burn |
| Ethanol, superheated | 2941 sugar mash | 2.94 nether_wart |

## Crude / Naturally aspirated / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18173 | 1.11 | 96 | 2.21 | 8207 | 8206957 |
| Biodiesel | 19586 | 1.20 | 96 | 2.09 | 9393 | — |
| Diesel | 22368 | 1.37 | 96 | 2.09 | 10718 | 11790276 |
| Kerosene | 26888 | 1.64 | 96 | 2.29 | 11734 | 14198615 |
| Naphtha | 27858 | 1.70 | 96 | 2.45 | 11371 | — |
| Gasoline | 29916 | 1.83 | 96 | 2.37 | 12627 | 15278694 |
| Ethanol | 28627 | 1.75 | 96 | 3.86 | 7411 | 1259906 |
| Methanol | 29609 | 1.81 | 96 | 5.35 | 5530 | 1459977 |

## Crude / Naturally aspirated / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18057 | 1.10 | 80 | 1.98 | 9143 | 9142701 |
| Biodiesel | 19330 | 1.18 | 80 | 1.86 | 10394 | — |
| Diesel | 22022 | 1.34 | 96 | 2.09 | 10552 | 11607062 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / 1 turbo / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 16440 | 1.00 | 96 | 3.16 | 5199 | 5199424 |
| Biodiesel | 17892 | 1.09 | 96 | 2.98 | 5995 | — |
| Diesel | 20722 | 1.26 | 96 | 3.00 | 6907 | 7598116 |
| Kerosene | 47258 | 2.88 | 128 | 4.03 | 11729 | 14192119 |
| Naphtha | 48829 | 2.98 | 128 | 4.31 | 11330 | — |
| Gasoline | 52413 | 3.20 | 128 | 4.17 | 12566 | 15204432 |
| Ethanol | 50428 | 3.08 | 128 | 6.70 | 7521 | 1278607 |
| Methanol | 52613 | 3.21 | 128 | 9.13 | 5763 | 1521463 |

## Crude / 1 turbo / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 32009 | 1.95 | 112 | 3.59 | 8917 | 8917171 |
| Biodiesel | 34378 | 2.10 | 112 | 3.39 | 10155 | — |
| Diesel | 38930 | 2.38 | 112 | 3.40 | 11461 | 12606691 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / 2 turbos / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18754 | 1.14 | 96 | 3.33 | 5631 | 5630730 |
| Biodiesel | 20202 | 1.23 | 96 | 3.14 | 6437 | — |
| Diesel | 23019 | 1.40 | 96 | 3.15 | 7319 | 8051154 |
| Kerosene | 49626 | 3.03 | 128 | 4.15 | 11967 | 14480516 |
| Naphtha | 51194 | 3.12 | 128 | 4.44 | 11533 | — |
| Gasoline | 54822 | 3.35 | 128 | 4.29 | 12764 | 15444854 |
| Ethanol | 52781 | 3.22 | 112 | 6.41 | 8229 | 1398973 |
| Methanol | 54960 | 3.35 | 128 | 9.37 | 5864 | 1548149 |

## Crude / 2 turbos / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 34310 | 2.09 | 112 | 3.72 | 9221 | 9221427 |
| Biodiesel | 36688 | 2.24 | 112 | 3.51 | 10467 | — |
| Diesel | 41260 | 2.52 | 112 | 3.51 | 11754 | 12929435 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / Supercharger / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 17797 | 1.09 | 80 | 2.80 | 6349 | 6348683 |
| Biodiesel | 18740 | 1.14 | 80 | 2.64 | 7101 | — |
| Diesel | 21161 | 1.29 | 80 | 2.64 | 8016 | 8817698 |
| Kerosene | 45878 | 2.80 | 128 | 3.89 | 11787 | 14261731 |
| Naphtha | 47387 | 2.89 | 128 | 4.16 | 11391 | — |
| Gasoline | 50729 | 3.10 | 128 | 4.02 | 12622 | 15272390 |
| Ethanol | 47773 | 2.92 | 128 | 6.48 | 7372 | 1253292 |
| Methanol | 48378 | 2.95 | 128 | 8.84 | 5473 | 1444946 |

## Crude / Supercharger / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31239 | 1.91 | 112 | 3.51 | 8892 | 8891905 |
| Biodiesel | 33400 | 2.04 | 112 | 3.31 | 10101 | — |
| Diesel | 37588 | 2.29 | 112 | 3.31 | 11369 | 12505467 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Crude / Turbo + intercooler / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 18493 | 1.13 | 96 | 3.40 | 5433 | 5432723 |
| Biodiesel | 20066 | 1.22 | 96 | 3.21 | 6243 | — |
| Diesel | 23134 | 1.41 | 96 | 3.23 | 7155 | 7870518 |
| Kerosene | 52280 | 3.19 | 128 | 4.35 | 12015 | 14537697 |
| Naphtha | 53974 | 3.29 | 128 | 4.65 | 11596 | — |
| Gasoline | 57845 | 3.53 | 128 | 4.51 | 12840 | 15536464 |
| Ethanol | 56216 | 3.43 | 128 | 7.29 | 7707 | 1310129 |
| Methanol | 58246 | 3.56 | 144 | 10.57 | 5510 | 1454766 |

## Crude / Turbo + intercooler / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 35593 | 2.17 | 112 | 3.88 | 9183 | 9182537 |
| Biodiesel | 38158 | 2.33 | 112 | 3.66 | 10437 | — |
| Diesel | 43083 | 2.63 | 112 | 3.67 | 11740 | 12914086 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Naturally aspirated / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31988 | 1.95 | 144 | 3.32 | 9643 | 9642851 |
| Biodiesel | 34202 | 2.09 | 144 | 3.12 | 10949 | — |
| Diesel | 38755 | 2.37 | 160 | 3.33 | 11632 | 12794774 |
| Kerosene | 46139 | 2.82 | 160 | 3.66 | 12613 | 15261323 |
| Naphtha | 47713 | 2.91 | 160 | 3.91 | 12199 | — |
| Gasoline | 51087 | 3.12 | 160 | 3.78 | 13507 | 16343663 |
| Ethanol | 48896 | 2.98 | 160 | 6.17 | 7930 | 1348026 |
| Methanol | 50449 | 3.08 | 160 | 8.55 | 5903 | 1558289 |

## Precision / Naturally aspirated / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 31423 | 1.92 | 128 | 3.07 | 10226 | 10226312 |
| Biodiesel | 33577 | 2.05 | 144 | 3.12 | 10748 | — |
| Diesel | 37865 | 2.31 | 144 | 3.13 | 12110 | 13321024 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / 1 turbo / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30448 | 1.86 | 144 | 4.83 | 6302 | 6301940 |
| Biodiesel | 32718 | 2.00 | 144 | 4.56 | 7179 | — |
| Diesel | 37447 | 2.29 | 176 | 5.21 | 7185 | 7903883 |
| Kerosene | 80248 | 4.90 | 192 | 6.11 | 13135 | 15893741 |
| Naphtha | 82691 | 5.05 | 192 | 6.53 | 12656 | — |
| Gasoline | 88305 | 5.39 | 192 | 6.32 | 13969 | 16902217 |
| Ethanol | 85119 | 5.20 | 192 | 10.16 | 8376 | 1423896 |
| Methanol | 88490 | 5.40 | 192 | 13.83 | 6397 | 1688759 |

## Precision / 1 turbo / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 56468 | 3.45 | 176 | 5.60 | 10081 | 10081279 |
| Biodiesel | 60267 | 3.68 | 176 | 5.28 | 11415 | — |
| Diesel | 67533 | 4.12 | 176 | 5.29 | 12760 | 14036068 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / 2 turbos / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33070 | 2.02 | 144 | 5.01 | 6604 | 6603993 |
| Biodiesel | 35473 | 2.17 | 176 | 5.37 | 6601 | — |
| Diesel | 40241 | 2.46 | 176 | 5.38 | 7481 | 8228591 |
| Kerosene | 83053 | 5.07 | 176 | 5.95 | 13967 | 16899501 |
| Naphtha | 86178 | 5.26 | 192 | 6.67 | 12917 | — |
| Gasoline | 90755 | 5.54 | 192 | 6.47 | 14024 | 16968863 |
| Ethanol | 87912 | 5.37 | 176 | 9.90 | 8882 | 1509973 |
| Methanol | 91259 | 5.57 | 192 | 14.16 | 6447 | 1701907 |

## Precision / 2 turbos / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 59063 | 3.60 | 176 | 5.74 | 10295 | 10294928 |
| Biodiesel | 62835 | 3.84 | 176 | 5.42 | 11583 | — |
| Diesel | 70137 | 4.28 | 176 | 5.43 | 12926 | 14218360 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Supercharger / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 30108 | 1.84 | 144 | 4.74 | 6346 | 6346484 |
| Biodiesel | 32222 | 1.97 | 160 | 4.80 | 6716 | — |
| Diesel | 36475 | 2.23 | 160 | 4.80 | 7599 | 8359202 |
| Kerosene | 75088 | 4.58 | 192 | 5.82 | 12903 | 15612447 |
| Naphtha | 77394 | 4.72 | 192 | 6.22 | 12443 | — |
| Gasoline | 82542 | 5.04 | 192 | 6.01 | 13735 | 16619248 |
| Ethanol | 77943 | 4.76 | 192 | 9.69 | 8044 | 1367558 |
| Methanol | 78865 | 4.81 | 192 | 13.22 | 5967 | 1575327 |

## Precision / Supercharger / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 53033 | 3.24 | 176 | 5.38 | 9854 | 9853906 |
| Biodiesel | 56476 | 3.45 | 176 | 5.07 | 11150 | — |
| Diesel | 63119 | 3.85 | 176 | 5.06 | 12463 | 13709013 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Precision / Turbo + intercooler / spark

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 33814 | 2.06 | 160 | 5.62 | 6019 | 6019486 |
| Biodiesel | 36520 | 2.23 | 176 | 5.60 | 6518 | — |
| Diesel | 41752 | 2.55 | 176 | 5.63 | 7420 | 8162195 |
| Kerosene | 88294 | 5.39 | 192 | 6.60 | 13370 | 16178173 |
| Naphtha | 90937 | 5.55 | 192 | 7.06 | 12876 | — |
| Gasoline | 97020 | 5.92 | 192 | 6.83 | 14197 | 17178163 |
| Ethanol | 94384 | 5.76 | 192 | 11.07 | 8529 | 1449872 |
| Methanol | 99199 | 6.05 | 192 | 15.21 | 6521 | 1721522 |

## Precision / Turbo + intercooler / compression

| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | SU·s per bucket of raw feed |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Plant oil | 62356 | 3.81 | 176 | 6.05 | 10299 | 10298734 |
| Biodiesel | 66472 | 4.06 | 176 | 5.71 | 11646 | — |
| Diesel | 74338 | 4.54 | 176 | 5.72 | 12989 | 14288393 |
| Kerosene | — | — | — | — | — | — |
| Naphtha | — | — | — | — | — | — |
| Gasoline | — | — | — | — | — | — |
| Ethanol | — | — | — | — | — | — |
| Methanol | — | — | — | — | — | — |

## Who leads each group

The fuel with the most power, the fuel with the best economy, and the fuel that gives the most work for a bucket of plant oil (the
diesel family: plant oil, diesel, gasoline, kerosene) in each group, then any fuel that leads nowhere. A fuel that is never best is either a
cheap early fuel by design or a question for the author. Ethanol and methanol come from other raw feeds, so they cannot lead per bucket of oil.

| Group | Most power | Best economy | Most work per bucket of plant oil |
| --- | --- | --- | --- |
| Crude / Naturally aspirated / spark | Gasoline | Gasoline | Gasoline |
| Crude / Naturally aspirated / compression | Diesel | Diesel | Diesel |
| Crude / 1 turbo / spark | Methanol | Gasoline | Gasoline |
| Crude / 1 turbo / compression | Diesel | Diesel | Diesel |
| Crude / 2 turbos / spark | Methanol | Gasoline | Gasoline |
| Crude / 2 turbos / compression | Diesel | Diesel | Diesel |
| Crude / Supercharger / spark | Gasoline | Gasoline | Gasoline |
| Crude / Supercharger / compression | Diesel | Diesel | Diesel |
| Crude / Turbo + intercooler / spark | Methanol | Gasoline | Gasoline |
| Crude / Turbo + intercooler / compression | Diesel | Diesel | Diesel |
| Precision / Naturally aspirated / spark | Gasoline | Gasoline | Gasoline |
| Precision / Naturally aspirated / compression | Diesel | Diesel | Diesel |
| Precision / 1 turbo / spark | Methanol | Gasoline | Gasoline |
| Precision / 1 turbo / compression | Diesel | Diesel | Diesel |
| Precision / 2 turbos / spark | Methanol | Gasoline | Gasoline |
| Precision / 2 turbos / compression | Diesel | Diesel | Diesel |
| Precision / Supercharger / spark | Gasoline | Gasoline | Gasoline |
| Precision / Supercharger / compression | Diesel | Diesel | Diesel |
| Precision / Turbo + intercooler / spark | Methanol | Gasoline | Gasoline |
| Precision / Turbo + intercooler / compression | Diesel | Diesel | Diesel |

Leads nowhere: Plant oil, Biodiesel, Kerosene, Naphtha, Ethanol.

## Steps between neighbours

What each step up buys on gasoline with spark ignition, so a step that buys little or nothing is easy to see.

| Step | Power before | Power after | Change |
| --- | ---: | ---: | ---: |
| Crude to precision parts | 29916 | 51087 | +70.8% |
| Precision: naturally aspirated to 1 turbo | 51087 | 88305 | +72.9% |
| Precision: naturally aspirated to 2 turbos | 51087 | 90755 | +77.6% |
| Precision: naturally aspirated to supercharger | 51087 | 82542 | +61.6% |
| Precision: naturally aspirated to turbo + intercooler | 51087 | 97020 | +89.9% |
