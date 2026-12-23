"""The main build's GameTest sources the port leaves out, each with why. Every other file in gametest/ is carried, so a new
test runs on 1.20.1 without being listed anywhere. A new one that cannot compile or pass there goes here with its cause;
one that only needs a rewrite gets a rule in rules.py instead. port.py fails when a name here has no file any more.
"""

SKIP = {}


def _skip(why, *names):
    SKIP.update(dict.fromkeys(names, why))


_skip('its mod has no 1.20.1 Forge build',
      'AtmosphericsCompatGameTests', 'DeepSeasCompatGameTests', 'ElectroEnergeticsCompatGameTests', 'PetrochemCompatGameTests',
      'PowerGridCompatGameTests')
_skip('Create: Pocket Sized needs Sable, which has no 1.20.1 build', 'PocketCompatGameTests', 'PocketPlaceGameTests',
      'PocketTestSupport')
# Its own fuel does not turn TFMG 1.0.2's engines in this rig either: they are other blocks than the 1.21 ones it builds
_skip('builds the 1.21 TFMG engines; 1.20.1 has others', 'CompatTfmgEngineGameTests')
_skip('needs Sable, which has no 1.20.1 build',
      'EngineHealthGameTests', 'LoadedEdgeGameTests', 'MovedBlockDropGameTests', 'SableDryHullGameTests',
      'OffroadRollGameTests', 'SableGameTests', 'SableIntakeGameTests', 'SablePropWashGameTests', 'SableTestSupport', 'SpeedFreezeSableGameTests', 'SubmergedHull')
_skip('drives the tutorial video, recorded on the main build only',
      'TutorialGameTests', 'TutorialHotbar', 'TutorialParts', 'TutorialScript', 'TutorialSteps')
_skip('Create: Copycats+ is not carried yet: its 1.20.1 build is untried here (see compat_rules.py)', 'CopycatsPlusGameTests')
_skip('fuzzes 1.21 codecs the port does not have', 'CodecFuzzGameTests')
