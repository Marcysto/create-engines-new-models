"""Tests for what keeps machine translation faithful: units and names that stay, and Create's own wording as a hint.
python -m unittest discover -s tools -p "test_*.py" """
import io
import json
import unittest
import zipfile

from i18n import checks
from i18n.languages import Glossary, Language, load_glossary
from i18n.layout import Layout, write_json
from i18n.llm import system_prompt, used_in
from i18n.placeholders import phrase_pattern
from i18n.translators import mark_up
from i18n.vocabulary import terms_in

import test_i18n as base

RU = Language('ru_ru', 'Russian', 'ru', 'cyrillic', machine=True)
ZH = Language('zh_cn', 'Simplified Chinese', 'zh-Hans', 'han', machine=True)
UNITS = Glossary(keep=('Create: Engine Engineer', 'Forge Energy', 'RPM', 'FE', 'SU'))


def check(english, text, lang=RU, glossary=UNITS):
    return checks.check('create_engines.goggles.x', english, text, lang, glossary)


class UnitsStay(unittest.TestCase):
    def test_a_unit_the_model_translated_is_refused(self):
        # the first live trial turned "FE" into the Russian letters "ФЭ"
        why = check('Charging batteries with %1$s FE a tick', 'Заряжает батареи на %1$s ФЭ за тик')
        self.assertTrue(any('"FE" must stay as written' in p for p in why), why)

    def test_a_phrase_the_model_translated_is_refused(self):
        why = check('Supplying Forge Energy from its shaft', 'Поставляет Энергию Кованья через свой вал')
        self.assertTrue(any('Forge Energy' in p for p in why), why)

    def test_the_unit_kept_passes(self):
        self.assertEqual(check('Charging batteries with %1$s FE a tick', 'Заряжает батареи: %1$s FE за тик'), [])

    def test_a_unit_beside_chinese_letters_still_counts_as_kept(self):
        self.assertEqual(check('Runs at %1$s RPM now', '现在以每分钟%1$sRPM运行', ZH), [])

    def test_a_unit_inside_another_word_is_not_demanded(self):
        self.assertEqual(check('The FEED pipe is wide', 'Труба подачи широкая'), [])

    def test_kept_phrases_do_not_count_as_english_left_in_a_line(self):
        # a Russian line made of a name and a unit has no Cyrillic, and must not be refused as untranslated
        self.assertEqual(check('Create: Engine Engineer FE', 'Create: Engine Engineer FE'), [])

    def test_phrase_pattern_joins_only_on_latin_letters_and_digits(self):
        import re
        pattern = re.compile(phrase_pattern('FE'))
        self.assertTrue(pattern.search('на 5 FE за тик'))
        self.assertTrue(pattern.search('每秒FE'))
        self.assertFalse(pattern.search('FEED'))
        self.assertFalse(pattern.search('BFE'))

    def test_azure_marks_a_whole_word_unit_only(self):
        self.assertEqual(mark_up('5 FE per FEED', ('FE',), {}),
                         '5 <span class="notranslate">FE</span> per FEED')


class PromptCarriesOnlyWhatABatchUses(unittest.TestCase):
    glossary = Glossary(keep=('RPM', 'FE'), terms={'flywheel': {'ru_ru': 'маховик'}, 'camshaft': {'ru_ru': 'распредвал'}},
                        soft={'Shaft': {'ru_ru': 'Вал'}, 'Cogwheel': {'ru_ru': 'Шестерня'}})

    def test_only_the_terms_in_the_batch_are_listed(self):
        prompt = system_prompt(RU, self.glossary, ['The flywheel turns the shaft at %1$s RPM'])
        self.assertIn('flywheel = маховик', prompt)
        self.assertNotIn('camshaft', prompt)
        self.assertIn('Shaft = Вал', prompt)
        self.assertNotIn('Cogwheel', prompt)
        self.assertIn('RPM', prompt.split('Never translate')[1])
        self.assertNotIn('; FE', prompt)

    def test_create_wording_is_a_hint_not_a_rule(self):
        prompt = system_prompt(RU, self.glossary, ['A shaft'])
        self.assertIn("Create's own names", prompt)
        self.assertIn('grammatical form', prompt)

    def test_a_hard_term_wins_over_a_hint_for_the_same_word(self):
        glossary = Glossary(terms={'shaft': {'ru_ru': 'ось'}}, soft={'Shaft': {'ru_ru': 'Вал'}})
        self.assertEqual(glossary.soft_for_language('ru_ru'), {'Shaft': 'Вал'})   # different case: both listed; hard is stricter
        self.assertEqual(used_in({'Shaft': 'Вал'}, ['no such word here']), {})

    def test_terms_match_whole_words_in_any_case(self):
        self.assertEqual(used_in({'Shaft': 'Вал'}, ['the SHAFT turns']), {'Shaft': 'Вал'})
        self.assertEqual(used_in({'Shaft': 'Вал'}, ['a shaftless thing']), {})


class GlossaryTermsSurviveGrammar(unittest.TestCase):
    glossary = Glossary(terms={'torque': {'ru_ru': 'крутящий момент', 'zh_cn': '扭矩'},
                               'cylinder': {'ru_ru': 'цилиндр', 'zh_cn': '气缸'}},
                        notes={'torque': 'Torque is the turning force of a shaft.'})

    def ok(self, english, text, lang=RU):
        return checks.check('create_engines.goggles.x', english, text, lang, self.glossary)

    def test_a_russian_word_in_another_case_still_counts(self):
        for text in ('Крутящий момент двигателя', 'Предел крутящего момента', 'Отдаёт крутящему моменту'):
            self.assertEqual(self.ok('Engine torque', text), [], text)

    def test_the_wrong_word_is_refused_with_what_the_glossary_wants(self):
        why = self.ok('Engine torque', 'Мощность двигателя')
        self.assertTrue(any('крутящий момент' in p for p in why), why)

    def test_the_plural_of_a_term_counts_as_the_term(self):
        self.assertTrue(self.ok('Four cylinders', 'Четыре камеры'))
        self.assertEqual(self.ok('Four cylinders', 'Четыре цилиндра'), [])
        self.assertEqual(self.ok('Fits a box', 'Подходит'), [])      # unrelated English triggers nothing

    def test_chinese_terms_must_match_exactly(self):
        self.assertTrue(self.ok('Engine torque', '引擎力量', ZH))
        self.assertEqual(self.ok('Engine torque', '引擎扭矩', ZH), [])

    def test_a_note_reaches_the_model_only_when_a_line_uses_the_word(self):
        self.assertIn('turning force', system_prompt(RU, self.glossary, ['The torque is high']))
        self.assertNotIn('turning force', system_prompt(RU, self.glossary, ['The piston moves']))
        self.assertIn('turning force', system_prompt(RU, self.glossary, ['Peak Torques']))

    def test_the_committed_glossary_covers_both_pilots_with_the_same_terms(self):
        terms = load_glossary(Layout()).terms
        self.assertTrue(terms)
        for term, by in terms.items():
            self.assertTrue(by.get('ru_ru') and by.get('zh_cn'), term)

    def test_every_committed_note_names_a_word_the_english_really_uses(self):
        import re
        with open(Layout().english, encoding='utf-8') as f:
            english = ' '.join(json.load(f).values())
        for word in load_glossary(Layout()).notes:
            self.assertTrue(re.search(r'(?i)(?<![a-z])%ss?(?![a-z])' % re.escape(word), english), word)


class CreatesOwnWording(unittest.TestCase):
    def archive(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, 'w') as z:
            z.writestr('assets/create/lang/en_us.json', json.dumps({
                'block.create.shaft': 'Shaft', 'block.create.cogwheel': 'Cogwheel', 'block.create.fluid_tank': 'Fluid Tank',
                'block.create.shaft.tooltip.summary': 'Shaft summary', 'create.generic.speed': 'Speed',
                'block.create.very_long_name': 'A Very Long Block Name Indeed', 'block.create.gone': 'Gone Block',
                'item.create.goggles': "Engineer's Goggles"}))
            z.writestr('assets/create/lang/ru_ru.json', json.dumps({
                'block.create.shaft': 'Вал', 'block.create.cogwheel': 'Шестерня', 'block.create.fluid_tank': 'Жидкостный бак',
                'block.create.shaft.tooltip.summary': 'Сводка', 'create.generic.speed': 'Скорость',
                'block.create.very_long_name': 'Длинное', 'item.create.goggles': 'Инженерные очки'}))
        return zipfile.ZipFile(io.BytesIO(buffer.getvalue()))

    def test_only_short_names_the_mod_mentions_are_taken(self):
        blob = "The shaft and the Engineer's Goggles show a Cogwheel. Speed matters. A Very Long Block Name Indeed. Gone Block."
        found = terms_in(self.archive(), 'ru_ru', blob)
        self.assertEqual(found, {'Cogwheel': 'Шестерня', "Engineer's Goggles": 'Инженерные очки', 'Shaft': 'Вал'})

    def test_a_term_the_mod_never_says_is_left_out(self):
        self.assertNotIn('Fluid Tank', terms_in(self.archive(), 'ru_ru', 'a shaft'))

    def test_a_language_create_lacks_is_none(self):
        self.assertIsNone(terms_in(self.archive(), 'hi_in', 'a shaft'))

    def test_terms_saved_per_language_are_loaded_as_hints(self):
        import tempfile
        from pathlib import Path
        with tempfile.TemporaryDirectory() as d:
            layout = Layout(Path(d))
            write_json(layout.translations / 'ru_ru' / 'create_terms.json', {'Shaft': 'Вал'})
            write_json(layout.translations / 'zh_cn' / 'create_terms.json', {'Shaft': '传动轴'})
            glossary = load_glossary(layout)
            self.assertEqual(glossary.soft_for_language('ru_ru'), {'Shaft': 'Вал'})
            self.assertEqual(glossary.soft_for_language('zh_cn'), {'Shaft': '传动轴'})
            self.assertEqual(glossary.soft_for_language('fr_fr'), {})
            self.assertEqual(glossary.terms, {})      # hints never become rules the checks enforce


class RealRepo(unittest.TestCase):
    def test_the_committed_glossary_keeps_the_units_the_first_trial_mistranslated(self):
        keep = load_glossary(Layout()).keep
        for word in ('FE', 'RPM', 'SU', 'Forge Energy'):
            self.assertIn(word, keep)

    def test_the_committed_create_terms_say_cogwheel_and_shaft_in_the_pilot_languages(self):
        soft = load_glossary(Layout()).soft
        for term in ('Cogwheel', 'Shaft'):
            for code in ('ru_ru', 'zh_cn'):
                self.assertIn(code, soft.get(term, {}), (term, code))


if __name__ == '__main__':
    unittest.main()


class StaysInItsOwnScript(unittest.TestCase):
    def test_a_chinese_phrase_in_a_russian_line_is_refused(self):
        # the second live trial slipped a Chinese phrase into a Russian goggle line
        why = check('Redstone is dumping the boost now', 'Редстон сбрасывает под压强 сейчас')
        self.assertTrue(any('another script' in p for p in why), why)

    def test_russian_in_a_chinese_line_is_refused(self):
        self.assertTrue(any('another script' in p for p in check('Redstone is dumping the boost now', '红石正在 сбрасывает 增压', ZH)))

    def test_units_and_names_in_latin_letters_are_welcome_in_every_script(self):
        self.assertEqual(check('Peak at %1$s RPM now', 'Пик при %1$s RPM сейчас'), [])
        self.assertEqual(check('Peak at %1$s RPM now', '峰值转速%1$s RPM', ZH), [])

    def test_a_language_nobody_described_may_use_any_script(self):
        uk = Language('uk_ua')
        self.assertEqual(check('The engine runs smoothly now, said the mechanic', 'Двигун працює плавно, сказав механік', uk), [])
        ja = Language('ja_jp')
        self.assertEqual(check('The engine runs smoothly now, said the mechanic', 'エンジンは滑らかに動いている', ja), [])

    def test_a_latin_language_refuses_any_other_script(self):
        es = Language('es_es', 'Spanish', 'es', 'latin')
        self.assertTrue(any('another script' in p for p in check('The engine runs smoothly now', 'El motor funciona 很好 ahora', es)))


class ContextFromTheModItself(unittest.TestCase):
    """A short name is ambiguous; the mod's own lines about the same thing say what it is."""
    english = {
        'block.create_engines.crank_throw': 'Crank Throw',
        'create_engines.tooltip.part.crank_throw': 'The all-rounder: best on a line of six to eight throws',
        'block.create_engines.cam_lobe': 'Cam Lobe',
        'create_engines.ponder.cams.text_2': 'A Cam Lobe touching a cylinder head opens its valves as the camshaft turns.',
        'block.create_engines.lonely': 'Lonely Part',
        'advancement.create_engines.builder.bank_builder': 'Assembly Line',
        'advancement.create_engines.builder.bank_builder.desc': 'Use a Bank Builder on a crankshaft.',
        'create_engines.ponder.cams.header': 'Cams',
        'create_engines.ponder.cams.text_1': 'A camshaft times the valves.',
    }

    def explain(self, key):
        from i18n import related
        return related.explain(key, self.english, related.index(self.english))

    def test_a_name_gets_its_own_tooltip(self):
        self.assertIn('six to eight throws', self.explain('block.create_engines.crank_throw'))

    def test_a_name_with_no_lines_of_its_own_borrows_lines_that_mention_it(self):
        self.assertIn('opens its valves', self.explain('block.create_engines.cam_lobe'))

    def test_a_pun_title_gets_its_description(self):
        self.assertEqual(self.explain('advancement.create_engines.builder.bank_builder'), 'Use a Bank Builder on a crankshaft.')

    def test_a_ponder_title_gets_its_first_line(self):
        self.assertEqual(self.explain('create_engines.ponder.cams.header'), 'A camshaft times the valves.')

    def test_ordinary_lines_and_names_nobody_mentions_get_nothing(self):
        self.assertEqual(self.explain('create_engines.ponder.cams.text_1'), '')
        self.assertEqual(self.explain('block.create_engines.lonely'), '')

    def test_the_model_is_told_the_context(self):
        from i18n import related, runner
        context = runner.context_of('block.create_engines.crank_throw', self.english, related.index(self.english))
        self.assertIn('the name of a block', context)
        self.assertIn('six to eight throws', context)


class Thinking(unittest.TestCase):
    def test_qwen3_is_told_not_to_think_and_other_models_are_left_alone(self):
        from test_i18n_llm import server
        from i18n.llm import LlmTranslator
        for model, expected in (('qwen3:8b', True), ('qwen2.5:7b', False)):
            seen = []
            LlmTranslator(model=model, opener=server('["a"]', seen)).translate(['x'], RU, Glossary())
            self.assertEqual('/no_think' in seen[0][2]['messages'][0]['content'], expected, model)
