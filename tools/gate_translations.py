"""The release gate's optional translation step (docs/STABILITY.md 2.7). It never fails the gate.

When lines are behind the English and a translator is configured (CE_LLM_MODEL, or CE_TRANSLATOR), they are translated
before the gate's private copy is made, so the gate tests what will be committed. With no translator, or --no-translate,
the shipped files are only rebuilt (offline, free), so outdated lines show English. A used-up allowance or a server that
is off only leaves lines behind. The audit by a second reader costs Claude tokens and is never run from here.
"""
import os
import subprocess
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PREFIX = 'translations (optional, never fails the gate):'


def translator(env):
    """The engine to use, or None. The fake one is never used here: its text would ship."""
    engine = env.get('CE_TRANSLATOR') or ('llm' if env.get('CE_LLM_MODEL') else None)
    return None if engine == 'fake' else engine


def translate_py(root, *args):
    """(exit code, output). Output is echoed as it comes, because a local model can take a long time."""
    process = subprocess.Popen([sys.executable, '-B', os.path.join(root, 'tools', 'translate.py'), *args], cwd=root,
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding='utf-8',
                               errors='replace', env={**os.environ, 'PYTHONIOENCODING': 'utf-8'})
    lines = []
    for line in process.stdout:
        lines.append(line.rstrip('\n'))
        if '--check' not in args and '--audit' not in args:
            print('  ' + lines[-1], flush=True)
    return process.wait(), '\n'.join(lines)


def step(root=REPO, translate=True, env=os.environ, run=translate_py):
    """Brings the translations up to date if it can. Returns the summary to print and paste into the release record."""
    code, output = run(root, '--check', '--strict')
    if code:
        engine = translator(env) if translate else None
        if engine:
            print(f'translating what is behind ({engine})', flush=True)
            run(root, '--engine', engine)
        else:
            why = '--no-translate' if not translate else 'no translator: CE_LLM_MODEL is not set'
            print(f'not translating ({why}); rebuilding the shipped files only', flush=True)
            run(root, '--build')
        code, output = run(root, '--check', '--strict')
    summary = [f'{PREFIX} {"behind" if code else "up to date"}']
    if code:
        summary += ['  ' + line for line in output.splitlines() if line.startswith(('PROBLEM:', 'translations:'))]
    audit_code, audit = run(root, '--audit', 'report')
    if not audit_code:
        summary += ['  audit ' + line for line in audit.splitlines()]
    return '\n'.join(summary)


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')
    print(step(translate='--no-translate' not in sys.argv[1:]))
