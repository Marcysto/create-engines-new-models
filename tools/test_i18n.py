"""Tests for the translation harness (tools/i18n), against a fake translator and a temporary folder:
python -m unittest discover -s tools -p "test_*.py" """
import argparse
import io
import json
import os
import tempfile
import unittest
import urllib.error
from pathlib import Path

import i18n.translators as translators
from i18n import checks, runner
from i18n.languages import Glossary, Language, load_glossary, load_languages
from i18n.layout import Layout, english_hash, read_json, write_json
from i18n.placeholders import bare_percent, tokens
from i18n.resolve import State, resolve
from i18n.translators import AzureTranslator, FakeTranslator, Ledger, TranslatorError, batches, mark_up, strip_markup

ZH = Language('zh_cn', 'Simplified Chinese', 'zh-Hans', 'han', machine=True)
RU = Language('ru_ru', 'Russian', 'ru', 'cyrillic', machine=True)
ES = Language('es_es', 'Spanish', 'es', 'latin', ('es_mx',), machine=True)
NONE = Glossary()

ENGLISH = {
    'block.create_engines.sump': 'Sump',
    'create_engines.goggles.torque': 'Delivering %1$s SU of torque at %2$s RPM',
    'create_engines.ponder.cooling.text_1': 'The radiator carries heat away from the engine into the air around it.',
    'create_engines.ponder.cooling.text_2': 'Pipe coolant through it and place it where air can pass.',
}
SUMP = 'block.create_engines.sump'
TORQUE = 'create_engines.goggles.torque'


def args(**kw):
    base = dict(lang=None, dry_run=False, fake=True, engine=None, adopt=False, vocabulary=False, keys=None, retry=False, full=False, confirm_chars=-1, build=False,
                check=False, strict=False, export=None, badges=None)
    base.update(kw)
    return argparse.Namespace(**base)


def russian(text, language):
    """A stand-in that changes the words but keeps the arguments, as a real translator should."""
    return 'Перевод: ' + text


def chinese(text, language):
    return '中文 ' + text


class Folder(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.layout = Layout(Path(self._tmp.name))
        self.english = dict(ENGLISH)
        self.save_english()
        write_json(self.layout.languages_file, {
            'ru_ru': {'azure': 'ru', 'script': 'cyrillic', 'machine': True},
            'zh_cn': {'azure': 'zh-Hans', 'script': 'han', 'machine': True},
            'es_es': {'azure': 'es', 'script': 'latin', 'copies': ['es_mx'], 'machine': False},
        })
        self.out = io.StringIO()

    def save_english(self):
        write_json(self.layout.english, self.english)

    def go(self, translator=None, **kw):
        self.out = io.StringIO()
        return runner.run(args(**kw), self.layout, translator or FakeTranslator(russian), self.out)

    def shipped(self, code='ru_ru'):
        return read_json(self.layout.out(code), {})

    def small_batches(self):
        old = translators.BATCH_ITEMS
        translators.BATCH_ITEMS = 1
        self.addCleanup(setattr, translators, 'BATCH_ITEMS', old)


class Arguments(unittest.TestCase):
    def test_tokens_count_arguments_and_escapes(self):
        self.assertEqual(tokens('%1$s of %2$s at 50%% %s'), {'%1$s': 1, '%2$s': 1, '%%': 1, '%s': 1})

    def test_a_bare_percent_is_found(self):
        self.assertTrue(bare_percent('stock 1%, cardboard'))
        self.assertFalse(bare_percent('stock 1%% of %1$s'))


class Checks(unittest.TestCase):
    def ok(self, text, english='Delivering %1$s SU at %2$s RPM now', key='create_engines.goggles.x', lang=RU, glossary=NONE):
        return checks.check(key, english, text, lang, glossary)

    def test_a_good_line_passes(self):
        self.assertEqual(self.ok('Отдаёт %1$s SU при %2$s RPM'), [])

    def test_empty_is_refused(self):
        self.assertEqual(self.ok('   '), ['empty'])

    def test_a_dropped_or_added_argument_is_refused(self):
        self.assertIn('arguments differ', self.ok('отдаёт %1$s')[0])
        self.assertIn('arguments differ', self.ok('отдаёт %1$s %2$s %3$s')[0])

    def test_a_changed_position_is_refused(self):
        self.assertTrue(self.ok('отдаёт %s при %2$s'))

    def test_a_bare_percent_is_refused(self):
        self.assertTrue(any('Format error' in p for p in self.ok('на 50% %1$s %2$s')))

    def test_markup_left_by_the_translator_is_refused(self):
        self.assertTrue(any('markup' in p for p in self.ok('<span class="notranslate">%1$s</span> %2$s да')))

    def test_the_wrong_script_is_refused(self):
        self.assertTrue(any('script' in p for p in self.ok('Delivering %1$s SU at %2$s RPM now', lang=RU)))

    def test_unchanged_english_is_refused_in_a_latin_language(self):
        self.assertTrue(any('unchanged' in p for p in self.ok('Delivering %1$s SU at %2$s RPM now', lang=ES)))

    def test_a_short_name_may_stay_the_same(self):
        self.assertEqual(self.ok('Dyno', english='Dyno', lang=ES), [])

    def test_a_line_that_outgrows_its_place_is_refused(self):
        self.assertTrue(any('too long' in p for p in self.ok('д' * 400, english='Sump', key=SUMP)))

    def test_chinese_counts_double_width(self):
        self.assertEqual(checks.width('飞轮ab'), 6)

    def test_glossary_terms_must_be_used(self):
        glossary = Glossary(terms={'flywheel': {'ru_ru': 'маховик'}})
        english = 'The flywheel stores energy for the next stroke'
        self.assertTrue(any('glossary' in p for p in self.ok('Диск хранит энергию для такта', english, glossary=glossary)))
        self.assertEqual(self.ok('Маховик хранит энергию для такта', english, glossary=glossary), [])

    def test_kept_phrases_must_stay(self):
        glossary = Glossary(keep=('Create: Engine Engineer',))
        self.assertTrue(any('must stay' in p for p in
                            self.ok('Мод для двигателей и техники', 'Create: Engine Engineer is a mod about engines',
                                    glossary=glossary)))


class Resolving(unittest.TestCase):
    def state_of(self, english):
        return State({k: {'h': english_hash(v), 't': 'T ' + v} for k, v in english.items()})

    def test_everything_is_missing_at_first(self):
        r = resolve(ENGLISH, {}, State(), RU, NONE)
        self.assertEqual(sorted(r.missing), sorted(ENGLISH))
        self.assertEqual(r.out, {})

    def test_unchanged_lines_are_kept_and_nothing_is_asked_for(self):
        r = resolve(ENGLISH, {}, self.state_of(ENGLISH), RU, NONE)
        self.assertEqual(r.todo, {})
        self.assertEqual(len(r.out), len(ENGLISH))

    def test_a_changed_line_is_stale_and_asked_for_again(self):
        english = dict(ENGLISH, **{SUMP: 'Oil Sump'})
        r = resolve(english, {}, self.state_of(ENGLISH), RU, NONE)
        self.assertEqual(r.stale, [SUMP])
        self.assertNotIn(SUMP, r.out)
        self.assertEqual(list(r.todo.values()), ['Oil Sump'])

    def test_a_line_that_only_moved_keeps_its_translation(self):
        inserted = 'A new first line that was inserted above everything else here.'
        english = {k: v for k, v in ENGLISH.items() if 'ponder' not in k}
        english['create_engines.ponder.cooling.text_0'] = inserted
        english['create_engines.ponder.cooling.text_1'] = ENGLISH['create_engines.ponder.cooling.text_2']
        r = resolve(english, {}, self.state_of(ENGLISH), RU, NONE)
        self.assertEqual(r.out['create_engines.ponder.cooling.text_1'], 'T ' + ENGLISH['create_engines.ponder.cooling.text_2'])
        self.assertEqual(list(r.todo.values()), [inserted])

    def test_removed_keys_are_pruned(self):
        english = {k: v for k, v in ENGLISH.items() if k != SUMP}
        r = resolve(english, {}, self.state_of(ENGLISH), RU, NONE)
        self.assertNotIn(SUMP, r.state.entries)
        self.assertEqual(r.pruned, [SUMP])

    def test_a_person_wins_over_the_machine_and_costs_nothing(self):
        human = {SUMP: 'Отстойник'}
        r = resolve(ENGLISH, human, State(), RU, NONE)
        self.assertEqual(r.out[SUMP], 'Отстойник')
        self.assertNotIn('Sump', r.todo.values())

    def test_a_persons_line_is_set_aside_when_the_english_under_it_changes(self):
        human = {SUMP: 'Отстойник'}
        first = resolve(ENGLISH, human, State(), RU, NONE)
        english = dict(ENGLISH, **{SUMP: 'Oil Sump'})
        second = resolve(english, human, first.state, RU, NONE)
        self.assertEqual(second.set_aside, [SUMP])
        self.assertNotIn(SUMP, second.out)
        self.assertEqual(human, {SUMP: 'Отстойник'})      # never rewritten
        # the person looking at it again (editing the text) brings it back
        edited = {SUMP: 'Масляный отстойник'}
        third = resolve(english, edited, second.state, RU, NONE)
        self.assertEqual(third.out[SUMP], 'Масляный отстойник')
        self.assertEqual(third.set_aside, [])

    def test_a_persons_broken_line_is_not_shipped(self):
        r = resolve(ENGLISH, {TORQUE: 'Момент %1$s'}, State(), RU, NONE)
        self.assertIn(TORQUE, r.bad_human)
        self.assertNotIn(TORQUE, r.out)

    def test_orphans_are_reported_not_deleted(self):
        r = resolve(ENGLISH, {'gone.key': 'x'}, State(), RU, NONE)
        self.assertEqual(r.orphans, ['gone.key'])

    def test_force_asks_again_only_for_the_matching_keys(self):
        r = resolve(ENGLISH, {}, self.state_of(ENGLISH), RU, NONE, force=['create_engines.ponder.*'])
        self.assertEqual(sorted(k for keys in r.todo_keys.values() for k in keys),
                         ['create_engines.ponder.cooling.text_1', 'create_engines.ponder.cooling.text_2'])

    def test_a_rejected_line_is_not_paid_for_again_until_retried(self):
        state = State(rejected={SUMP: {'h': english_hash('Sump'), 't': 'x', 'why': ['empty']}})
        self.assertEqual(resolve({SUMP: 'Sump'}, {}, state, RU, NONE).rejected, [SUMP])
        self.assertEqual(resolve({SUMP: 'Sump'}, {}, state, RU, NONE).todo, {})
        self.assertEqual(list(resolve({SUMP: 'Sump'}, {}, state, RU, NONE, retry=True).todo.values()), ['Sump'])
        self.assertEqual(list(resolve({SUMP: 'Sump 2'}, {}, state, RU, NONE).todo.values()), ['Sump 2'])

    def test_identical_english_in_two_places_is_sent_once(self):
        r = resolve({'a': 'Same words here', 'b': 'Same words here'}, {}, State(), RU, NONE)
        self.assertEqual(len(r.todo), 1)
        self.assertEqual(r.chars, len('Same words here'))


class WholeRuns(Folder):
    def test_first_run_translates_everything_and_writes_the_files(self):
        self.assertEqual(self.go(lang='ru_ru'), 0)
        self.assertEqual(set(self.shipped()), set(ENGLISH))
        self.assertEqual(self.shipped()[SUMP], 'Перевод: Sump')
        self.assertEqual(self.shipped()[TORQUE].count('%'), 2)

    def test_a_second_run_changes_nothing_and_asks_for_nothing(self):
        self.go(lang='ru_ru')

        def snapshot():
            return {p: p.read_bytes() for d in (self.layout.translations, self.layout.out_dir) for p in d.rglob('*.json')}
        before = snapshot()
        translator = FakeTranslator(russian)
        self.go(translator, lang='ru_ru')
        self.assertEqual(translator.calls, [])
        self.assertEqual(before, snapshot())

    def test_only_new_and_changed_text_is_sent(self):
        self.go(lang='ru_ru')
        self.english[SUMP] = 'Oil Sump'
        self.english['item.create_engines.new'] = 'A brand new item'
        self.save_english()
        translator = FakeTranslator(russian)
        self.go(translator, lang='ru_ru')
        self.assertEqual(sorted(sum(translator.calls, [])), ['A brand new item', 'Oil Sump'])
        self.assertEqual(len(self.shipped()), len(self.english))

    def test_a_line_that_breaks_its_arguments_is_left_in_english_and_listed(self):
        def broken(text, language):
            return 'Момент' if '%' in text else russian(text, language)
        self.go(FakeTranslator(broken), lang='ru_ru')
        self.assertNotIn(TORQUE, self.shipped())
        self.assertIn(TORQUE, read_json(self.layout.state('ru_ru'))['rejected'])
        self.assertIn('arguments differ', self.out.getvalue())
        again = FakeTranslator(russian)
        self.go(again, lang='ru_ru')                    # a rerun does not pay for it again
        self.assertEqual(again.calls, [])
        self.go(again, lang='ru_ru', retry=True)        # --retry does
        self.assertEqual(len(again.calls), 1)
        self.assertIn(TORQUE, self.shipped())

    def test_a_spent_allowance_stops_the_run_and_keeps_what_was_done(self):
        class Paid(FakeTranslator):
            counts = True
        limit = len('Sump') + 5
        os.environ['CE_TRANSLATE_LIMIT'] = str(limit)
        self.addCleanup(os.environ.pop, 'CE_TRANSLATE_LIMIT', None)
        self.small_batches()
        self.assertEqual(self.go(Paid(russian), lang='ru_ru'), 1)
        self.assertIn('allowance', self.out.getvalue())
        self.assertEqual(list(self.shipped()), [SUMP])
        ledger = Ledger(self.layout.usage_file)
        self.assertEqual(ledger.used, len('Sump'))
        self.assertLessEqual(ledger.used, limit)

    def test_an_interrupted_run_keeps_finished_batches(self):
        self.small_batches()

        class Dies(FakeTranslator):
            def translate(self, texts, language, glossary, contexts=None):
                if len(self.calls) == 2:
                    raise TranslatorError('connection lost')
                return super().translate(texts, language, glossary, contexts)
        self.assertEqual(self.go(Dies(russian), lang='ru_ru'), 1)
        self.assertEqual(len(self.shipped()), 2)
        later = FakeTranslator(russian)
        self.assertEqual(self.go(later, lang='ru_ru'), 0)
        self.assertEqual(len(sum(later.calls, [])), len(ENGLISH) - 2)
        self.assertEqual(len(self.shipped()), len(ENGLISH))

    def test_dry_run_sends_and_writes_nothing(self):
        translator = FakeTranslator(russian)
        self.assertEqual(self.go(translator, dry_run=True), 0)
        self.assertEqual(translator.calls, [])
        self.assertFalse(self.layout.out('ru_ru').exists())
        self.assertIn('characters would be sent', self.out.getvalue())

    def test_a_full_regeneration_waits_for_the_count_to_be_confirmed(self):
        self.go(lang='ru_ru')
        again = FakeTranslator(russian)
        self.assertEqual(self.go(again, lang='ru_ru', full=True), 3)
        self.assertEqual(again.calls, [])
        total = sum(len(v) for v in set(ENGLISH.values()))
        self.assertIn('--confirm-chars %d' % total, self.out.getvalue())
        self.assertEqual(self.go(again, lang='ru_ru', full=True, confirm_chars=total), 0)
        self.assertEqual(len(sum(again.calls, [])), len(set(ENGLISH.values())))

    def test_keys_redoes_only_the_matching_lines(self):
        self.go(lang='ru_ru')
        again = FakeTranslator(russian)
        self.go(again, lang='ru_ru', keys='block.*')
        self.assertEqual(sum(again.calls, []), ['Sump'])

    def test_keys_on_a_fresh_language_translates_only_the_matching_lines(self):
        translator = FakeTranslator(russian)
        self.go(translator, lang='ru_ru', keys='block.*')
        self.assertEqual(sum(translator.calls, []), ['Sump'])
        self.assertEqual(list(self.shipped()), [SUMP])

    def test_languages_are_translated_in_the_tables_order(self):
        self.layout.languages_file.write_text(json.dumps({     # by hand: write_json sorts, and the order is the point
            'zh_cn': {'azure': 'zh-Hans', 'script': 'han', 'machine': True},
            'ru_ru': {'azure': 'ru', 'script': 'cyrillic', 'machine': True},
        }), encoding='utf-8')
        asked = []

        def note(text, language):
            asked.append(language.code)
            return chinese(text, language) if language.code == 'zh_cn' else russian(text, language)

        self.assertEqual(self.go(FakeTranslator(note)), 0)
        self.assertEqual(list(dict.fromkeys(asked)), ['zh_cn', 'ru_ru'])

    def test_a_language_made_by_people_is_never_translated_but_is_built(self):
        write_json(self.layout.human('es_es'), {SUMP: 'Sumidero'})
        translator = FakeTranslator(russian)
        self.go(translator, lang='es_es')
        self.assertEqual(translator.calls, [])
        self.go(translator, build=True)
        self.assertEqual(self.shipped('es_es'), {SUMP: 'Sumidero'})
        self.assertEqual(self.shipped('es_mx'), self.shipped('es_es'))
        self.assertEqual(translator.calls, [])

    def test_a_folder_with_a_human_file_is_a_language(self):
        write_json(self.layout.human('de_de'), {SUMP: 'Sumpf'})
        self.assertIn('de_de', load_languages(self.layout))
        self.assertFalse(load_languages(self.layout)['de_de'].machine)

    def test_export_has_the_english_beside_each_key(self):
        self.go(lang='ru_ru')
        rows = [r.split('\t') for r in runner.export_sheet(self.layout, 'ru_ru').splitlines()]
        self.assertEqual(rows[0], ['key', 'English', 'translation', 'made by'])
        self.assertIn([SUMP, 'Sump', 'Перевод: Sump', 'machine'], rows)


class Checking(Folder):
    def test_a_fresh_run_checks_clean_even_when_strict(self):
        self.go(lang='ru_ru')
        self.go(FakeTranslator(chinese), lang='zh_cn')
        self.assertEqual(runner.check_all(self.layout, strict=True)[0], [])

    def test_a_key_the_english_does_not_have_is_a_problem(self):
        self.go(lang='ru_ru')
        write_json(self.layout.out('ru_ru'), dict(self.shipped(), **{'made.up.key': 'что-то'}))
        problems, _ = runner.check_all(self.layout)
        self.assertTrue(any('made.up.key' in p for p in problems))

    def test_a_stale_line_is_a_warning_and_a_problem_when_strict(self):
        self.go(lang='ru_ru')
        self.english[SUMP] = 'Oil Sump'
        self.save_english()
        problems, warnings = runner.check_all(self.layout)
        self.assertEqual(problems, [])
        self.assertTrue(any('older English' in w for w in warnings))
        self.assertTrue(any('older English' in p for p in runner.check_all(self.layout, strict=True)[0]))

    def test_a_persons_broken_line_is_always_a_problem_and_names_the_key(self):
        write_json(self.layout.human('es_es'), {TORQUE: 'Par %1$s'})
        problems, _ = runner.check_all(self.layout)
        self.assertTrue(any(TORQUE in p and 'arguments differ' in p for p in problems))

    def test_a_contributors_line_not_yet_built_is_only_a_warning(self):
        write_json(self.layout.human('es_es'), {SUMP: 'Sumidero'})
        problems, warnings = runner.check_all(self.layout)
        self.assertEqual(problems, [])
        self.assertTrue(any('out of date' in w for w in warnings))
        self.assertTrue(runner.check_all(self.layout, strict=True)[0])

    def test_check_exits_with_the_verdict(self):
        self.assertEqual(self.go(check=True), 0)
        write_json(self.layout.human('es_es'), {TORQUE: 'Par %1$s'})
        self.assertEqual(self.go(check=True), 1)
        self.assertIn('PROBLEM', self.out.getvalue())


class Azure(unittest.TestCase):
    def reply(self, payload):
        class Reply:
            def __enter__(self):
                return self

            def __exit__(self, *exc):
                return False

            def read(self):
                return json.dumps(payload).encode('utf-8')
        return Reply()

    def test_arguments_and_kept_phrases_are_marked_not_to_translate(self):
        marked = mark_up('Create: Engine Engineer gives %1$s SU & 50%%', ('Create: Engine Engineer',), {})
        self.assertEqual(marked, '<span class="notranslate">Create: Engine Engineer</span> gives '
                                 '<span class="notranslate">%1$s</span> SU &amp; 50<span class="notranslate">%%</span>')

    def test_glossary_terms_go_in_the_dynamic_dictionary(self):
        marked = mark_up('The Flywheel turns', (), {'flywheel': '飞轮'})
        self.assertEqual(marked, 'The <mstrans:dictionary translation="飞轮">Flywheel</mstrans:dictionary> turns')

    def test_the_markup_comes_back_out(self):
        self.assertEqual(strip_markup('扭矩 <span class="notranslate">%1$s</span> &amp; 速度'), '扭矩 %1$s & 速度')

    def test_a_request_has_the_right_shape_and_the_key_stays_in_the_header(self):
        seen = {}

        def opener(request, timeout):
            seen.update(url=request.full_url, headers=dict(request.header_items()), body=json.loads(request.data))
            return self.reply([{'translations': [{'text': '你好', 'to': 'zh-Hans'}]}])
        t = AzureTranslator(key='secret', region='westeurope', opener=opener)
        self.assertEqual(t.translate(['Hello'], ZH, NONE), ['你好'])
        self.assertIn('to=zh-Hans', seen['url'])
        self.assertIn('textType=html', seen['url'])
        self.assertNotIn('secret', seen['url'])
        self.assertEqual(seen['headers']['Ocp-apim-subscription-key'], 'secret')
        self.assertEqual(seen['headers']['Ocp-apim-subscription-region'], 'westeurope')
        self.assertEqual(seen['body'], [{'Text': 'Hello'}])

    def test_no_key_is_an_error_that_says_how_to_try_for_free(self):
        old = os.environ.pop('AZURE_TRANSLATOR_KEY', None)
        self.addCleanup(lambda: old is None or os.environ.__setitem__('AZURE_TRANSLATOR_KEY', old))
        with self.assertRaisesRegex(TranslatorError, '--fake'):
            AzureTranslator(key='')

    def test_a_refused_key_stops_at_once(self):
        calls = []

        def opener(request, timeout):
            calls.append(1)
            raise urllib.error.HTTPError(request.full_url, 401, 'no', {}, io.BytesIO())
        with self.assertRaisesRegex(TranslatorError, 'refused'):
            AzureTranslator(key='k', opener=opener, pause=lambda s: None).translate(['x'], ZH, NONE)
        self.assertEqual(len(calls), 1)

    def test_a_busy_service_is_retried_then_given_up(self):
        calls = []

        def opener(request, timeout):
            calls.append(1)
            raise urllib.error.HTTPError(request.full_url, 429, 'slow down', {}, io.BytesIO())
        with self.assertRaises(TranslatorError):
            AzureTranslator(key='k', opener=opener, pause=lambda s: None).translate(['x'], ZH, NONE)
        self.assertEqual(len(calls), 3)

    def test_a_wrong_count_in_the_answer_is_an_error(self):
        t = AzureTranslator(key='k', opener=lambda r, timeout: self.reply([]), pause=lambda s: None)
        with self.assertRaises(TranslatorError):
            t.translate(['x'], ZH, NONE)


class Badges(Folder):
    def test_a_badge_and_a_page_for_every_language_in_the_table(self):
        write_json(self.layout.out('ru_ru'), {SUMP: 'Отстойник', TORQUE: 'x %1$s %2$s'})
        write_json(self.layout.human('ru_ru'), {SUMP: 'Отстойник'})
        write_json(self.layout.out('zh_cn'), {SUMP: '油底壳', 'gone.key': 'not in the English'})
        out = self.layout.root / 'badges'
        self.assertEqual(0, runner.run(args(badges=str(out)), self.layout, None, io.StringIO()))
        self.assertEqual(['es_es.json', 'es_es.md', 'ru_ru.json', 'ru_ru.md', 'zh_cn.json', 'zh_cn.md'], sorted(p.name for p in out.iterdir()))
        ru = json.loads((out / 'ru_ru.json').read_text(encoding='utf-8'))
        self.assertEqual({'schemaVersion': 1, 'label': 'ru_ru', 'message': '50%', 'color': 'yellow'}, ru)
        # a key the English no longer has does not count, and 25% is not 100%
        self.assertEqual('25%', json.loads((out / 'zh_cn.json').read_text(encoding='utf-8'))['message'])
        self.assertEqual({'schemaVersion': 1, 'label': 'es_es', 'message': 'not started', 'color': 'lightgrey'},
                         json.loads((out / 'es_es.json').read_text(encoding='utf-8')))
        page = (out / 'ru_ru.md').read_text(encoding='utf-8')
        self.assertIn('| of which written by people | 1 |', page)
        self.assertIn('| of which made by the machine | 1 |', page)

    def test_one_missing_line_never_reads_100(self):
        from i18n import badges
        self.assertEqual(99, badges.percent({'total': 1497, 'shipped': 1496}))
        self.assertEqual(100, badges.percent({'total': 4, 'shipped': 4}))
        self.assertEqual(0, badges.percent({'total': 0, 'shipped': 0}))
        self.assertEqual(['brightgreen', 'green', 'yellow', 'orange', 'lightgrey'],
                         [badges.colour(p) for p in (100, 80, 50, 1, 0)])


class Batching(unittest.TestCase):
    def test_batches_respect_both_limits(self):
        got = list(batches([(str(i), 'x' * 1000) for i in range(12)]))
        self.assertTrue(all(sum(len(t) for _, t in b) <= 5000 for b in got))
        self.assertEqual(sum(len(b) for b in got), 12)

    def test_a_translator_can_ask_for_smaller_batches(self):
        self.assertEqual([len(b) for b in batches([(str(i), 'x') for i in range(7)], 3, 100)], [3, 3, 1])

    def test_one_huge_text_still_goes_alone(self):
        self.assertEqual([len(b) for b in batches([('a', 'x' * 9000), ('b', 'y')])], [1, 1])


class RealRepo(unittest.TestCase):
    """The committed files, as the real checkout has them. Offline; the translator is never involved."""

    def test_committed_translations_pass_the_checks(self):
        problems, _ = runner.check_all(Layout())
        self.assertEqual(problems, [])

    def test_machine_languages_name_a_translator_code(self):
        for lang in load_languages(Layout()).values():
            if lang.machine:
                self.assertTrue(lang.azure, lang.code)

    def test_machine_languages_run_in_the_authors_priority(self):
        # A day's free allowance runs out part way, so the table's order decides which language finishes first
        # (author, 2026-12-03: Russian, then Chinese, then Turkish, everything else after).
        machine = [c for c, lang in load_languages(Layout()).items() if lang.machine]
        self.assertEqual(machine[:3], ['ru_ru', 'zh_cn', 'tr_tr'])

    def test_the_glossary_keeps_the_mods_name(self):
        self.assertIn('Create: Engine Engineer', load_glossary(Layout()).keep)


if __name__ == '__main__':
    unittest.main()
