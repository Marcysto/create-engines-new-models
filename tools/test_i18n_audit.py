"""Tests for the translation audit (tools/i18n/audit.py): batches out, verdicts in, fixes applied, all offline."""
import io
import json
import tempfile
import unittest
from pathlib import Path

from i18n import audit, runner
from i18n.languages import Glossary, Language
from i18n.layout import Layout, english_hash, read_json, write_json
from test_i18n import args

RU = Language('ru_ru', 'Russian', 'ru', 'cyrillic', machine=True)
PISTON = 'block.create_engines.piston'
TORQUE = 'create_engines.goggles.torque'
ENGLISH = {PISTON: 'Piston', TORQUE: 'Torque %1$s SU'}
GLOSSARY = Glossary(terms={'torque': {'ru_ru': 'крутящий момент'}, 'piston': {'ru_ru': 'поршень'}})


class AuditTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.layout = Layout(Path(self._tmp.name))
        write_json(self.layout.english, ENGLISH)
        write_json(self.layout.languages_file, {'ru_ru': {'name': 'Russian', 'script': 'cyrillic', 'machine': True}})
        write_json(self.layout.glossary_file, {'terms': {'torque': {'ru_ru': 'крутящий момент'}, 'piston': {'ru_ru': 'поршень'}}})
        write_json(self.layout.state('ru_ru'), {'machine': {
            PISTON: {'h': english_hash('Piston'), 't': 'Поршень'},
            TORQUE: {'h': english_hash('Torque %1$s SU'), 't': 'Мощность %1$s SU'}}})
        runner.run(args(build=True, fake=False), self.layout, out=io.StringIO())
        self.shipped = read_json(self.layout.out('ru_ru'))

    def ingest(self, verdicts):
        return audit.ingest(self.layout, RU, ENGLISH, GLOSSARY, dict(verdicts, language='ru_ru'))

    def test_export_lists_every_unjudged_line_with_what_a_reader_needs(self):
        paths = audit.export(self.layout, RU, ENGLISH, GLOSSARY, self.layout.audit_dir)
        self.assertEqual(len(paths), 1)
        data = json.loads(paths[0].read_text(encoding='utf-8'))
        self.assertEqual({l['key'] for l in data['lines']}, {PISTON, TORQUE})
        line = next(l for l in data['lines'] if l['key'] == PISTON)
        self.assertEqual((line['english'], line['translation'], line['made_by']), ('Piston', 'Поршень', 'machine'))
        self.assertEqual(data['terms'], {'torque': 'крутящий момент', 'piston': 'поршень'})   # the glossary words the batch uses
        self.assertTrue(any('"ok"' in i for i in data['instructions']))

    def test_batches_are_split_by_size_with_names_first(self):
        paths = audit.export(self.layout, RU, ENGLISH, GLOSSARY, self.layout.audit_dir, size=1)
        self.assertEqual(len(paths), 2)
        self.assertEqual(json.loads(paths[0].read_text(encoding='utf-8'))['lines'][0]['key'], PISTON)

    def test_a_line_judged_right_is_not_exported_again(self):
        self.ingest({'ok': [PISTON]})
        self.assertEqual(list(audit.pending(self.layout, RU, ENGLISH, GLOSSARY)), [TORQUE])

    def test_changed_english_or_translation_makes_a_line_unjudged_again(self):
        self.ingest({'ok': [PISTON]})
        entry = audit.load(self.layout, 'ru_ru')[PISTON]
        self.assertTrue(audit.current(entry, 'Piston', 'Поршень'))
        self.assertFalse(audit.current(entry, 'Pistons', 'Поршень'))
        self.assertFalse(audit.current(entry, 'Piston', 'Поршни'))

    def test_a_finding_is_applied_to_the_machine_text_and_the_file_that_ships(self):
        recorded, problems = self.ingest({'ok': [PISTON], 'issues': [
            {'key': TORQUE, 'severity': 'critical', 'why': 'torque is not power', 'fix': 'Крутящий момент %1$s SU'}]})
        self.assertEqual((recorded, problems), (2, []))
        run = runner.run(args(audit='apply', lang='ru_ru', audit_severity='minor,major,critical', audit_files=[], audit_size=60,
                              audit_by='', fake=False), self.layout, out=io.StringIO())
        self.assertEqual(run, 0)
        self.assertEqual(read_json(self.layout.out('ru_ru'))[TORQUE], 'Крутящий момент %1$s SU')
        record = audit.load(self.layout, 'ru_ru')
        self.assertEqual(record[TORQUE]['verdict'], 'fixed')
        self.assertEqual(audit.pending(self.layout, RU, ENGLISH, GLOSSARY), {})     # the fixed text is not judged again

    def test_a_suggestion_that_breaks_the_checks_is_kept_but_never_applied(self):
        self.ingest({'issues': [{'key': TORQUE, 'severity': 'major', 'why': 'x', 'fix': 'Крутящий момент'}]})   # drops %1$s
        entry = audit.load(self.layout, 'ru_ru')[TORQUE]
        self.assertTrue(any('arguments differ' in p for p in entry['fix_problems']))
        applied, skipped, _, _ = audit.apply(self.layout, RU, ENGLISH, GLOSSARY)
        self.assertEqual(applied, [])
        self.assertIn(TORQUE, skipped)
        self.assertEqual(read_json(self.layout.out('ru_ru'))[TORQUE], 'Мощность %1$s SU')

    def test_a_persons_line_is_judged_but_never_rewritten(self):
        write_json(self.layout.human('ru_ru'), {PISTON: 'Поршень двигателя'})
        self.ingest({'issues': [{'key': PISTON, 'severity': 'major', 'why': 'wrong word', 'fix': 'Поршень'}]})
        applied, skipped, _, _ = audit.apply(self.layout, RU, ENGLISH, GLOSSARY)
        self.assertEqual(applied, [])
        self.assertIn('never rewritten', skipped[PISTON])

    def test_a_verdict_about_a_line_that_is_not_shipped_or_a_bad_finding_is_refused(self):
        recorded, problems = self.ingest({'ok': ['no.such.key'], 'issues': [
            {'key': PISTON, 'severity': 'huge', 'why': 'x', 'fix': 'y'},
            {'key': TORQUE, 'severity': 'minor', 'why': '', 'fix': 'Крутящий момент %1$s SU'},
            {'key': TORQUE, 'severity': 'minor', 'why': 'same', 'fix': 'Мощность %1$s SU'}]})
        self.assertEqual(recorded, 0)
        self.assertEqual(len(problems), 4)

    def test_a_verdict_file_for_another_language_is_refused(self):
        recorded, problems = audit.ingest(self.layout, RU, ENGLISH, GLOSSARY, {'language': 'zh_cn', 'ok': [PISTON]})
        self.assertEqual(recorded, 0)
        self.assertTrue(problems)

    def test_the_check_warns_of_open_findings_and_strict_fails_on_a_major_one(self):
        self.ingest({'issues': [{'key': TORQUE, 'severity': 'major', 'why': 'x', 'fix': 'Крутящий момент %1$s SU'}]})
        problems, warnings = runner.check_all(self.layout)
        self.assertFalse([p for p in problems if 'audit' in p])
        self.assertTrue([w for w in warnings if 'audit finding' in w])
        problems, _ = runner.check_all(self.layout, strict=True)
        self.assertTrue([p for p in problems if 'audit finding' in p])

    def test_standing_counts(self):
        self.ingest({'ok': [PISTON], 'issues': [{'key': TORQUE, 'severity': 'minor', 'why': 'x', 'fix': 'Крутящий момент %1$s SU'}]})
        counts = audit.standing(self.layout, RU, ENGLISH, GLOSSARY)
        self.assertEqual((counts['ok'], counts['unaudited'], counts['open']['minor']), (1, 0, [TORQUE]))


if __name__ == '__main__':
    unittest.main()


class AuditTeachesTheHarness(AuditTest):
    """Lessons become glossary entries, and corrected lines become warnings to the translator."""

    def glossary_text(self, text):
        self.layout.glossary_file.write_text(text, encoding='utf-8', newline='')

    START = ('{\n  "keep": [\n    "RPM"\n  ],\n  "notes": {\n    "torque": "Torque is turning force."\n  },\n'
             '  "terms": {\n    "torque": {"ru_ru": "крутящий момент"}\n  },\n  "skip": {\n    "bank": [\n      "a."\n    ]\n  }\n}\n')

    def learn(self, lessons):
        from i18n.learn import learn
        return learn(self.layout, 'ru_ru', lessons)

    def test_a_lesson_adds_a_note_a_term_and_skips_in_place(self):
        self.glossary_text(self.START)
        done, conflicts = self.learn([{'word': 'stress', 'note': 'Stress is load.', 'term': 'нагрузка', 'skip': ['k.']},
                                      {'word': 'bank', 'skip': ['a.', 'b.']}])
        self.assertEqual(conflicts, [])
        text = self.layout.glossary_file.read_text(encoding='utf-8')
        data = json.loads(text)
        self.assertEqual(data['notes']['stress'], 'Stress is load.')
        self.assertEqual(data['language_terms']['stress'], {'ru_ru': 'нагрузка'})
        self.assertNotIn('stress', data['terms'])      # a lesson is one language's; the shared terms stay for every pilot language
        self.assertEqual(data['skip'], {'bank': ['a.', 'b.'], 'stress': ['k.']})
        self.assertIn('"torque": "Torque is turning force.",\n    "stress"', text)    # the old lines are untouched
        self.assertEqual(len(done), 4)

    def test_a_second_language_joins_the_words_line_and_the_glossary_hands_each_its_own(self):
        from i18n.languages import Glossary, load_glossary
        self.glossary_text(self.START)
        self.learn([{'word': 'stress', 'term': 'нагрузка'}])
        from i18n.learn import learn
        learn(self.layout, 'tr_tr', [{'word': 'stress', 'term': 'stres'}, {'word': 'torque', 'term': 'tork'}])
        data = json.loads(self.layout.glossary_file.read_text(encoding='utf-8'))
        self.assertEqual(data['language_terms'], {'stress': {'ru_ru': 'нагрузка', 'tr_tr': 'stres'}, 'torque': {'tr_tr': 'tork'}})
        glossary = load_glossary(self.layout)
        self.assertEqual(glossary.for_language('tr_tr'), {'torque': 'tork', 'stress': 'stres'})
        self.assertEqual(glossary.for_language('ru_ru'), {'torque': 'крутящий момент', 'stress': 'нагрузка'})
        self.assertEqual(Glossary().for_language('ru_ru'), {})

    def test_an_existing_note_or_term_is_never_changed_only_reported(self):
        self.glossary_text(self.START)
        done, conflicts = self.learn([{'word': 'torque', 'note': 'Different.', 'term': 'момент'}])
        self.assertEqual(done, [])
        self.assertEqual(len(conflicts), 2)
        self.assertEqual(json.loads(self.layout.glossary_file.read_text(encoding='utf-8'))['notes']['torque'], 'Torque is turning force.')

    def test_windows_line_endings_survive(self):
        self.glossary_text(self.START.replace('\n', '\r\n'))
        self.learn([{'word': 'dial', 'note': 'A dial is a setting.'}])
        raw = self.layout.glossary_file.read_bytes()
        self.assertNotIn(b'\n', raw.replace(b'\r\n', b''))
        self.assertEqual(json.loads(raw)['notes']['dial'], 'A dial is a setting.')

    def test_apply_keeps_what_it_replaced_and_the_translator_is_told(self):
        from i18n.llm import system_prompt
        from i18n.languages import load_glossary
        self.ingest({'issues': [{'key': TORQUE, 'severity': 'critical', 'why': 'torque is not power', 'fix': 'Крутящий момент %1$s SU'}]})
        audit.apply(self.layout, RU, ENGLISH, GLOSSARY)
        runner.run(args(audit='apply', lang='ru_ru', audit_severity='critical', audit_files=[], fake=False), self.layout, out=io.StringIO())
        entry = audit.load(self.layout, 'ru_ru')[TORQUE]
        self.assertEqual((entry['was'], entry['fix']), ('Мощность %1$s SU', 'Крутящий момент %1$s SU'))
        glossary = load_glossary(self.layout)
        prompt = system_prompt(RU, glossary, ['Peak torque'])
        self.assertIn('Мощность %1$s SU', prompt)
        self.assertIn('Крутящий момент %1$s SU', prompt)
        self.assertNotIn('Мощность %1$s SU', system_prompt(RU, glossary, ['A piston']))      # only a batch that shares a word

    def test_learn_through_the_command_line(self):
        self.glossary_text(self.START)
        verdicts = Path(self._tmp.name) / 'v.json'
        verdicts.write_text(json.dumps({'language': 'ru_ru', 'lessons': [{'word': 'dial', 'note': 'A setting.'}]}), encoding='utf-8')
        out = io.StringIO()
        runner.run(args(audit='learn', lang='ru_ru', audit_files=[str(verdicts)], fake=False), self.layout, out=out)
        self.assertIn('note for "dial"', out.getvalue())
