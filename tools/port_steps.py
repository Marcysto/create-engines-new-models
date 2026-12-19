"""The Forge 1.20.1 build's checks, as words for ce_run.py (docs/PORTS.md). CI and the release gate use the same words.

Each word is Gradle arguments for forge1201/, which is generated from the main build's source on every run, so there is
nothing to port by hand first.
"""

FOLDER = 'forge1201'

# The optional-mod rows: the client audit with one mod loaded
ROWS = ['jei', 'emi', 'jade', 'curios', 'cc', 'kubejs']

STEPS = {
    # The quick one after a change: every rewrite rule still matches, it compiles, the data and assets port
    'port-compile': ['compileJava', 'processResources'],
    # simTest: the main build's tests of the shared simulation, on the port's Java 17
    'port-build': ['build', 'simTest'],
    'port-gametest': ['runGameTestServer'],
    'port-audit': ['runSmokeAudit'],
    **{f'port-{row}': [f'runSmokeAudit{row.capitalize()}', f'-P{row}'] for row in ROWS},
    # Need the Forge and NeoForge installs beside the checkout (forge1201/PORT-STATUS.md), so CI does not run them
    'port-jar': ['jarServer', 'jarClient'],
    'port-jar-neo': ['jarServer', 'jarClient', '-Pneoforge'],
}

GROUPS = {
    'port': ['port-build', 'port-gametest', 'port-audit'],
    'port-rows': [f'port-{row}' for row in ROWS],
}

GATE = GROUPS['port'] + GROUPS['port-rows'] + ['port-jar', 'port-jar-neo']


def gradle_args(word):
    """Arguments after the task list's own, for a port word."""
    return ['--project-dir', FOLDER, '-Pgenerated']


def expand(words):
    return [step for word in words for step in GROUPS.get(word, [word])]
