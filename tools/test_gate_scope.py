"""Tests for gate_scope.py: python -m unittest discover -s tools -p "test_*.py" """
import os
import re
import unittest

import ce_run
import gate_scope as g
import port_steps

CONTENT = g.JAVA + 'content/'
# What every release runs: the main build's core and the Forge 1.20.1 build
ALWAYS = g.CORE + ['port']


def diff(changes, files=None):
    """changes: path -> changed lines (marked + or -)."""
    files = files or {}
    return g.Diff(list(changes), changes, lambda p: files.get(p, ''))


def running(result):
    return {name for name, why in result.items() if why}


class ReleaseKind(unittest.TestCase):
    def test_only_a_clear_patch_bump_is_a_patch(self):
        self.assertEqual('patch', g.release_kind('2.5.0', '2.5.1'))
        for old, new in [('2.5.0', '2.6.0'), ('2.5.0', '3.0.0'), ('2.5.0', '2.5.0'), ('2.5.1', '2.5.0'),
                         (None, '2.5.1'), ('2.5.0', None), ('2.5.0', '2.5.1-beta.1'), ('2.5.0', 'x')]:
            self.assertEqual('full', g.release_kind(old, new), (old, new))


class Releases(unittest.TestCase):
    def test_every_release_runs_the_core(self):
        result = g.plan(diff({}), 'patch')
        self.assertEqual(set(ALWAYS), running(result))

    def test_a_minor_release_runs_every_row_but_not_the_rest(self):
        result = g.plan(diff({}), 'full')
        self.assertEqual(set(ALWAYS + g.GAMETEST_ROWS + g.CLIENT_ROWS), running(result))

    def test_full_runs_everything(self):
        result = g.plan(diff({}), 'patch', full=True)
        self.assertEqual(set(result), running(result))

    def test_a_patch_runs_the_row_of_the_changed_integration(self):
        result = g.plan(diff({g.JAVA + 'compat/jade/EngineJadeProvider.java': ['+int x;']}), 'patch')
        self.assertEqual(set(ALWAYS + ['Jade']), running(result))

    def test_rows_follow_changed_lines(self):
        result = g.plan(diff({CONTENT + 'Exhaust.java': ['+PollutionBridge.add(level);']}), 'patch')
        self.assertIn('Pollution', running(result))
        self.assertNotIn('Sable', running(result))

    def test_rendering_runs_the_rendering_rows(self):
        result = running(g.plan(diff({CONTENT + 'crankshaft/CrankshaftVisual.java': ['+int x;']}), 'patch'))
        self.assertTrue({'FlywheelOff', 'Sodium', 'Iris'} <= result)
        self.assertNotIn('Emi', result)

    def test_another_mods_version_runs_its_row_only(self):
        result = g.plan(diff({'gradle.properties': ['-jade_version=a', '+jade_version=b']}), 'patch')
        self.assertEqual({'Jade'}, running(result) & set(g.GAMETEST_ROWS + g.CLIENT_ROWS))
        self.assertIsNone(result['create-range'])

    def test_create_or_neoforge_or_the_build_runs_every_row(self):
        for changes in [{'gradle.properties': ['+create_version=6.0.11-1']}, {'gradle.properties': ['+neo_version=1']},
                        {'build.gradle': ['+x']}, {'src/smoke/log-allowlist.txt': ['+x']}]:
            result = running(g.plan(diff(changes), 'patch'))
            self.assertTrue(set(g.GAMETEST_ROWS + g.CLIENT_ROWS) <= result, changes)

    def test_the_mod_version_alone_runs_no_row(self):
        result = g.plan(diff({'gradle.properties': ['-mod_version=2.5.0', '+mod_version=2.5.1']}), 'patch')
        self.assertEqual(set(ALWAYS), running(result))

    def test_docs_and_the_harness_pictures_run_no_row(self):
        result = g.plan(diff({'docs/COMPAT.md': ['+Jade'], g.JAVA + 'client/ShowcaseRunSoundBench.java': ['+SoundEvent']}),
                        'patch')
        self.assertEqual(set(ALWAYS), running(result))


class CreateRange(unittest.TestCase):
    SOURCE = 'import com.simibubi.create.content.kinetics.base.KineticBlockEntity;\nclass A {}\n'

    def reason(self, line, source=SOURCE, path=CONTENT + 'A.java'):
        return g.create_reason(diff({path: [line]}, {path: source}))

    def test_code_that_calls_into_create(self):
        self.assertTrue(self.reason('+class A extends KineticBlockEntity {'))
        self.assertTrue(self.reason('+\t@Override'))
        self.assertTrue(self.reason('-import com.simibubi.create.AllBlocks;'))

    def test_other_code(self):
        self.assertIsNone(self.reason('+int x = 1;'))
        self.assertIsNone(self.reason('+// like KineticBlockEntity'))
        self.assertIsNone(self.reason('+KineticBlockEntity y;', source='class A {}'))

    def test_harness_code_is_not_create_facing(self):
        for path in [g.JAVA + 'gametest/A.java', g.JAVA + 'smoke/A.java']:
            self.assertIsNone(self.reason('+KineticBlockEntity y;', path=path))

    def test_mixins_and_versions(self):
        self.assertTrue(self.reason('+x', path=g.JAVA + 'mixin/BasinGoggleMixin.java'))
        self.assertTrue(self.reason('+x', path='src/main/templates/META-INF/neoforge.mods.toml'))
        self.assertTrue(g.create_reason(diff({'gradle.properties': ['+ponder_version=2']})))


class Mutations(unittest.TestCase):
    def sets(self, path, line='+x'):
        return set(g.mutation_reasons(diff({path: [line]})))

    def test_only_the_sets_whose_checkers_changed(self):
        self.assertEqual(set(), self.sets(CONTENT + 'A.java'))
        self.assertEqual({'threads'}, self.sets(g.JAVA + 'client/smoke/ThreadChurnAudit.java'))
        self.assertEqual({'client', 'threads', 'crash'}, self.sets(g.JAVA + 'client/smoke/ClientAudit.java'))
        self.assertEqual({'server'}, self.sets(g.JAVA + 'gametest/ServerBudgetGameTests.java'))
        self.assertEqual({'jar'}, self.sets(g.JAVA + 'smoke/JarServer.java'))
        self.assertEqual(set(g.MUTATION_SETS), self.sets(g.JAVA + 'smoke/LogScanner.java'))
        self.assertEqual(set(g.MUTATION_SETS), self.sets('scripts/smoke-mutations.ps1'))
        self.assertEqual(set(), self.sets(g.JAVA + 'smoke/CompatScore.java'))
        self.assertEqual(set(), self.sets('build.gradle', '+org.pitest'))
        self.assertEqual(set(g.MUTATION_SETS), self.sets('build.gradle', "+tasks.register('verifyThing')"))


class Reruns(unittest.TestCase):
    def rerun(self, path, **kw):
        return running(g.plan(diff({path: ['+x']}), 'full', since=True, **kw))

    def test_a_docs_fix(self):
        self.assertEqual({'check'}, self.rerun('docs/SMOKE.md'))

    def test_a_test_fix(self):
        self.assertEqual({'check'}, self.rerun('src/test/java/com/createengines/content/ATest.java'))
        self.assertEqual({'check', 'pitest'}, self.rerun('src/test/java/com/createengines/engine/sim/ATest.java'))

    def test_a_code_fix_runs_pitest_only_for_the_simulation(self):
        self.assertEqual(set(ALWAYS) - {'pitest'}, self.rerun(CONTENT + 'A.java'))
        self.assertEqual(set(ALWAYS), self.rerun(g.SIM + 'java/com/createengines/engine/sim/A.java'))

    def test_a_port_fix_runs_the_port(self):
        self.assertIn('port', self.rerun('forge1201/rules.py'))
        self.assertIn('port', self.rerun('tools/port_steps.py'))
        self.assertNotIn('port', self.rerun('forge1201/PORT-STATUS.md'))

    def test_an_unplaced_file_runs_the_whole_core(self):
        self.assertTrue(set(g.CORE) <= self.rerun('compat/behaviour.txt'))

    def test_the_failed_check_always_runs(self):
        self.assertEqual({'check', 'Sable'}, self.rerun('docs/SMOKE.md', failed=['runGameTestServerSable']))
        self.assertEqual({'check', 'pitest'}, self.rerun('docs/SMOKE.md', failed=['pitest']))
        with self.assertRaises(ValueError):
            self.rerun('docs/SMOKE.md', failed=['nonsense'])


class Wiring(unittest.TestCase):
    def read(self, *path):
        with open(os.path.join(g.REPO, *path), encoding='utf-8') as f:
            return f.read()

    def test_every_compat_matrix_task_has_a_rule(self):
        block = re.search(r"register\('compatMatrix'\).*?\n}", self.read('build.gradle'), re.S).group(0)
        tasks = set(re.findall(r"'(run(?:SmokeAudit|GameTestServer)\w+)'", block.split('dependsOn', 1)[1].split('//')[0]))
        self.assertTrue(tasks)
        self.assertLessEqual(tasks, {g.row_task(r) for r in g.ROW_RULES})
        self.assertEqual(set(g.ROW_RULES), set(g.GAMETEST_ROWS + g.CLIENT_ROWS))
        # and no row of the matrix is dropped from the gate
        self.assertEqual(tasks | {'runGameTestServerPollution', 'runGameTestServerSable'},
                         {g.row_task(r) for r in g.ROW_RULES})

    def test_the_mutation_sets_are_the_scripts_sets(self):
        found = re.search(r"ValidateSet\(([^)]*)\)", self.read('scripts', 'smoke-mutations.ps1')).group(1)
        self.assertEqual(set(re.findall(r"'(\w+)'", found)), set(g.MUTATION_SETS))


class GateSteps(unittest.TestCase):
    def test_the_steps_follow_the_plan(self):
        result = g.plan(diff({g.JAVA + 'compat/jade/A.java': ['+x'], g.JAVA + 'compat/sable/B.java': ['+x']}), 'patch')
        self.assertEqual(['smoke', 'check', 'runGameTestServerSable', 'runGameTestServerAtmospherics', 'runGameTestServerDeepSeas',
                          'clientrows', 'build', 'jarServer',
                          'pitest', 'data'] + port_steps.GATE,
                         ce_run.gate_steps(result))
        self.assertEqual(['runSmokeAuditJade', '--continue'], ce_run.ALIASES['clientrows'])

    def test_a_docs_rerun(self):
        self.assertEqual(['check'], ce_run.gate_steps(g.plan(diff({'docs/A.md': ['+x']}), 'full', since=True)))


class PortSteps(unittest.TestCase):
    def test_every_audit_run_of_the_port_build_is_a_word(self):
        with open(os.path.join(g.REPO, 'forge1201', 'build.gradle'), encoding='utf-8') as f:
            verified = set(re.findall(r"run: 'SmokeAudit(\w*)'", f.read()))
        words = {args[0] for args in port_steps.STEPS.values()}
        self.assertEqual({'runSmokeAudit' + name for name in verified},
                         {w for w in words if w.startswith('runSmokeAudit')})

    def test_ci_runs_every_word_that_needs_no_install(self):
        with open(os.path.join(g.REPO, '.github', 'workflows', 'port.yml'), encoding='utf-8') as f:
            used = set(port_steps.expand(re.findall(r'\bport(?:-\w+)*\b', f.read())))
        self.assertEqual(set(), set(port_steps.STEPS) - {'port-jar', 'port-jar-neo', 'port-compile'} - used)


class Parsing(unittest.TestCase):
    def test_changed_lines_by_file(self):
        text = ('diff --git a/x/A.java b/x/A.java\nindex 1..2 100644\n--- a/x/A.java\n+++ b/x/A.java\n'
                '@@ -1 +1 @@\n-old\n+new\n--- not a header\ndiff --git a/b.png b/b.png\nBinary files differ\n')
        self.assertEqual({'x/A.java': ['-old', '+new', '--- not a header']}, g.parse_diff(text))


if __name__ == '__main__':
    unittest.main()
