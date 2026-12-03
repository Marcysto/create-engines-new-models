"""Tests for the way of working a contributor tries first: typing a translation straight into a shipped lang file.
python -m unittest discover -s tools -p "test_*.py" """
import unittest

from i18n import runner
from i18n.handmade import unclaimed
from i18n.languages import load_languages
from i18n.layout import read_json, write_json

import test_i18n as base


class HandTypedFile(base.Folder):
    def type_into_shipped(self, code, lines):
        write_json(self.layout.out(code), dict(self.shipped(code), **lines))

    def test_a_lang_file_with_no_folder_is_a_language_people_made(self):
        write_json(self.layout.out('de_de'), {base.SUMP: 'Sumpf'})
        languages = load_languages(self.layout)
        self.assertIn('de_de', languages)
        self.assertFalse(languages['de_de'].machine)

    def test_a_copy_of_a_language_and_the_english_are_not_languages(self):
        write_json(self.layout.out('es_mx'), {base.SUMP: 'Sumidero'})
        write_json(self.layout.out('en_ud'), {base.SUMP: 'dɯnS'})
        self.assertNotIn('es_mx', load_languages(self.layout))
        self.assertNotIn('en_ud', load_languages(self.layout))

    def test_a_hand_typed_line_is_found_and_a_rebuild_refuses_to_overwrite_it(self):
        self.go(lang='ru_ru')
        self.type_into_shipped('ru_ru', {base.SUMP: 'Отстойник'})
        self.assertEqual(self.go(build=True), 4)
        self.assertIn('--adopt', self.out.getvalue())
        self.assertEqual(self.shipped()[base.SUMP], 'Отстойник')        # untouched

    def test_translating_also_refuses_and_sends_nothing(self):
        self.go(lang='ru_ru')
        self.type_into_shipped('ru_ru', {base.SUMP: 'Отстойник'})
        self.english['item.create_engines.new'] = 'A brand new item'
        self.save_english()
        translator = base.FakeTranslator(base.russian)
        self.assertEqual(self.go(translator, lang='ru_ru'), 4)
        self.assertEqual(translator.calls, [])

    def test_adopting_keeps_the_line_as_the_persons_own_and_the_file_still_has_it(self):
        self.go(lang='ru_ru')
        self.type_into_shipped('ru_ru', {base.SUMP: 'Отстойник'})
        self.assertEqual(self.go(adopt=True, lang='ru_ru'), 0)
        self.assertEqual(read_json(self.layout.human('ru_ru')), {base.SUMP: 'Отстойник'})
        self.assertEqual(self.shipped()[base.SUMP], 'Отстойник')
        self.assertEqual(self.go(build=True), 0)            # nothing is held any more
        translator = base.FakeTranslator(base.russian)
        self.go(translator, lang='ru_ru')
        self.assertEqual(translator.calls, [])
        self.assertEqual(self.shipped()[base.SUMP], 'Отстойник')

    def test_a_whole_new_language_typed_as_a_plain_lang_file_is_adopted(self):
        write_json(self.layout.out('de_de'), {base.SUMP: 'Sumpf', base.TORQUE: 'Drehmoment %1$s bei %2$s'})
        self.assertEqual(self.go(adopt=True, lang='de_de'), 0)
        self.assertEqual(read_json(self.layout.human('de_de')),
                         {base.SUMP: 'Sumpf', base.TORQUE: 'Drehmoment %1$s bei %2$s'})
        self.assertEqual(set(self.shipped('de_de')), {base.SUMP, base.TORQUE})

    def test_a_hand_typed_line_with_the_wrong_arguments_is_named_by_check_and_not_kept_in_the_jar(self):
        write_json(self.layout.out('de_de'), {base.TORQUE: 'Drehmoment %1$s'})
        problems, _ = runner.check_all(self.layout)
        self.assertTrue(any(base.TORQUE in p and 'arguments differ' in p for p in problems))
        self.go(adopt=True, lang='de_de')
        self.assertNotIn(base.TORQUE, self.shipped('de_de'))
        self.assertIn('arguments differ', self.out.getvalue() + ' '.join(runner.check_all(self.layout)[0]))

    def test_check_is_only_a_warning_for_an_otherwise_good_hand_typed_file(self):
        write_json(self.layout.out('de_de'), {base.SUMP: 'Sumpf'})
        problems, warnings = runner.check_all(self.layout)
        self.assertEqual(problems, [])
        self.assertTrue(any('--adopt' in w for w in warnings))
        self.assertTrue(any('--adopt' in p for p in runner.check_all(self.layout, strict=True)[0]))

    def test_taking_a_line_out_of_human_json_is_not_mistaken_for_a_hand_edit(self):
        write_json(self.layout.human('es_es'), {base.SUMP: 'Sumidero'})
        self.go(build=True)
        write_json(self.layout.human('es_es'), {})
        self.assertEqual(unclaimed(self.layout, load_languages(self.layout)['es_es'], self.english), {})
        self.assertEqual(self.go(build=True), 0)
        self.assertEqual(self.shipped('es_es'), {})

    def test_a_machine_line_that_went_stale_is_not_mistaken_for_a_hand_edit(self):
        self.go(lang='ru_ru')
        self.english[base.SUMP] = 'Oil Sump'
        self.save_english()
        translator = base.FakeTranslator(base.russian)
        self.assertEqual(self.go(translator, lang='ru_ru'), 0)
        self.assertEqual(sum(translator.calls, []), ['Oil Sump'])

    def test_adopting_never_replaces_a_line_already_in_human_json(self):
        write_json(self.layout.human('es_es'), {base.SUMP: 'Sumidero'})
        self.go(build=True)
        self.type_into_shipped('es_es', {base.SUMP: 'Pozo'})
        write_json(self.layout.human('es_es'), {base.SUMP: 'Colector'})
        self.go(adopt=True, lang='es_es')
        self.assertEqual(read_json(self.layout.human('es_es')), {base.SUMP: 'Colector'})
        self.assertIn('human.json, which was kept', self.out.getvalue())


if __name__ == '__main__':
    unittest.main()
