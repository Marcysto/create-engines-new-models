"""The gate's optional translation step: what it calls, and that being behind is only ever a report."""
import contextlib
import io
import unittest

import gate_translations as t

BEHIND = (1, 'PROBLEM: ru_ru: 3 lines are not translated yet: a, b, c\ntranslations: 1 problem(s), 0 warning(s)')
CLEAN = (0, 'translations: 0 problem(s), 0 warning(s)')


def run_step(checks, env, translate=True):
    """checks: what each --check --strict answers, in order. Returns (summary, the other calls made)."""
    answers, calls = list(checks), []

    def fake(root, *args):
        if args[0] == '--check':
            return answers.pop(0)
        calls.append(args)
        if args[0] == '--audit':
            return 0, 'ru_ru: 10 shipped lines'
        return 1, 'Stopped: the free allowance is used up'

    with contextlib.redirect_stdout(io.StringIO()):
        summary = t.step('.', translate, env, fake)
    return summary, [c for c in calls if c[0] != '--audit']


class OptionalTranslations(unittest.TestCase):
    def test_nothing_is_sent_when_up_to_date(self):
        summary, calls = run_step([CLEAN], {'CE_LLM_MODEL': 'm'})
        self.assertEqual([], calls)
        self.assertIn('up to date', summary)
        self.assertIn('audit ru_ru', summary)

    def test_translates_when_a_translator_is_configured(self):
        summary, calls = run_step([BEHIND, CLEAN], {'CE_LLM_MODEL': 'm'})
        self.assertEqual([('--engine', 'llm')], calls)
        self.assertIn('up to date', summary)

    def test_a_used_up_allowance_is_only_reported(self):
        summary, _ = run_step([BEHIND, BEHIND], {'CE_TRANSLATOR': 'azure'})
        self.assertIn('behind', summary)
        self.assertIn('3 lines are not translated yet', summary)

    def test_only_rebuilds_without_a_translator_or_when_told_not_to(self):
        for env, translate in (({}, True), ({'CE_LLM_MODEL': 'm'}, False), ({'CE_TRANSLATOR': 'fake'}, True)):
            _, calls = run_step([BEHIND, BEHIND], env, translate)
            self.assertEqual([('--build',)], calls, (env, translate))


if __name__ == '__main__':
    unittest.main()
