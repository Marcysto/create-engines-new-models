"""The main build's GameTest sources the port leaves out, each with why. Every other file in gametest/ is carried, so a new
test runs on 1.20.1 without being listed anywhere. A new one that cannot compile or pass there goes here with its cause;
one that only needs a rewrite gets a rule in rules.py instead. port.py fails when a name here has no file any more.
"""

SKIP = {}


def _skip(why, *names):
    SKIP.update(dict.fromkeys(names, why))


_skip('an optional mod\'s test, not wired up for 1.20.1',
      'AtmosphericsCompatGameTests', 'CompatComputer', 'CompatCurios', 'ColdSweatCompatGameTests', 'CompatForeignEngineGameTests',
      'CompatForeignFuelGameTests', 'CompatFuelModGameTests', 'CompatInterferenceGameTests', 'CompatJade',
      'CompatOverlayGameTests', 'CompatScriptGameTests', 'CompatStructure', 'CompatTfmgEngineGameTests',
      'CompatWorldGameTests', 'ElectroEnergeticsCompatGameTests', 'EnergyCompatGameTests', 'LowHeatedCompatGameTests',
      'PetrochemCompatGameTests', 'PocketCompatGameTests', 'PocketPlaceGameTests', 'PocketTestSupport',
      'DeepSeasCompatGameTests', 'PollutionGameTests', 'PowerGridCompatGameTests', 'TfmgCompatGameTests', 'TfmgFluidRigs')
_skip('needs Sable, which has no 1.20.1 build',
      'EngineHealthGameTests', 'LoadedEdgeGameTests', 'MovedBlockDropGameTests', 'SableDryHullGameTests',
      'SableGameTests', 'SableIntakeGameTests', 'SableTestSupport', 'SubmergedHull')
_skip('the engine flywheel parts are not in the port', 'FlywheelBankGameTests', 'OwnPartGameTests')
_skip('drives the tutorial video, recorded on the main build only',
      'TutorialGameTests', 'TutorialHotbar', 'TutorialParts', 'TutorialScript', 'TutorialSteps')
_skip('fuzzes 1.21 codecs the port does not have', 'CodecFuzzGameTests')
