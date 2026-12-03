"""Tests for the free translator (tools/i18n/llm.py), against a fake chat server:
python -m unittest discover -s tools -p "test_*.py" """
import io
import json
import os
import unittest
import urllib.error

from i18n import runner
from i18n.languages import Glossary, Language
from i18n.layout import read_json
from i18n.llm import BadAnswer, LlmTranslator, parse_answer, system_prompt
from i18n.places import describe
from i18n.translators import TranslatorError

import test_i18n as base

RU = Language('ru_ru', 'Russian', 'ru', 'cyrillic', machine=True)
NONE = Glossary()


def server(answer, seen=None):
    """An opener standing in for urllib that answers like an OpenAI-compatible chat server."""
    def opener(request, timeout):
        body = json.loads(request.data)
        if seen is not None:
            seen.append((request.full_url, dict(request.header_items()), body))
        text = answer(body) if callable(answer) else answer

        class Reply:
            def __enter__(self):
                return self

            def __exit__(self, *exc):
                return False

            def read(self):
                return json.dumps({'choices': [{'message': {'content': text}}]}).encode('utf-8')
        return Reply()
    return opener


class Llm(unittest.TestCase):
    def test_a_model_name_is_required(self):
        old = os.environ.pop('CE_LLM_MODEL', None)
        self.addCleanup(lambda: old is None or os.environ.__setitem__('CE_LLM_MODEL', old))
        with self.assertRaisesRegex(TranslatorError, 'CE_LLM_MODEL'):
            LlmTranslator(model='')

    def test_the_request_goes_to_ollama_with_the_context_and_the_glossary(self):
        seen = []
        glossary = Glossary(keep=('Create: Engine Engineer',), terms={'flywheel': {'ru_ru': 'маховик'}})
        t = LlmTranslator(model='m', opener=server('["Маховик"]', seen))
        self.assertEqual(t.translate(['Flywheel of Create: Engine Engineer'], RU, glossary, ['the name of a block']), ['Маховик'])
        url, headers, body = seen[0]
        self.assertEqual(url, 'http://localhost:11434/v1/chat/completions')
        self.assertNotIn('Authorization', headers)
        self.assertEqual(body['model'], 'm')
        self.assertEqual(body['temperature'], 0)
        system = body['messages'][0]['content']
        self.assertIn('Russian', system)
        self.assertIn('flywheel = маховик', system)
        self.assertIn('Create: Engine Engineer', system)
        self.assertEqual(json.loads(body['messages'][1]['content']), [{'where': 'the name of a block', 'text': 'Flywheel of Create: Engine Engineer'}])

    def test_a_key_is_sent_as_a_bearer_token_only_when_given(self):
        seen = []
        LlmTranslator(model='m', key='k', opener=server('["a"]', seen)).translate(['x'], RU, NONE)
        self.assertEqual(seen[0][1]['Authorization'], 'Bearer k')

    def test_thoughts_and_code_fences_around_the_answer_are_dropped(self):
        self.assertEqual(parse_answer('<think>hmm [1]</think>\n```json\n["а", "б"]\n```', 2), ['а', 'б'])

    def test_a_wrong_count_or_shape_is_a_bad_answer(self):
        for bad in ('no list here', '["а"]', '[1, 2]', '{"a": 1}', '[unclosed'):
            with self.assertRaises(BadAnswer, msg=bad):
                parse_answer(bad, 2)

    def test_a_batch_the_model_gets_wrong_is_split_until_it_gets_it_right(self):
        def answer(body):
            asked = json.loads(body['messages'][1]['content'])
            return json.dumps(['т:' + a['text'] for a in asked] if len(asked) <= 2 else ['too few'], ensure_ascii=False)
        t = LlmTranslator(model='m', opener=server(answer))
        self.assertEqual(t.translate(['a', 'b', 'c', 'd', 'e'], RU, NONE), ['т:a', 'т:b', 'т:c', 'т:d', 'т:e'])

    def test_a_line_it_cannot_do_alone_comes_back_empty_so_the_checks_list_it(self):
        t = LlmTranslator(model='m', opener=server('garbage'))
        self.assertEqual(t.translate(['a', 'b'], RU, NONE), ['', ''])

    def test_a_server_that_is_not_running_says_so(self):
        def opener(request, timeout):
            raise urllib.error.URLError('refused')
        with self.assertRaisesRegex(TranslatorError, 'Ollama running'):
            LlmTranslator(model='m', opener=opener).translate(['a'], RU, NONE)

    def test_a_dropped_connection_is_asked_again(self):
        calls, waits = [], []

        def opener(request, timeout):
            calls.append(1)
            if len(calls) < 3:
                raise urllib.error.URLError(ConnectionResetError('closed'))
            return io.BytesIO(json.dumps({'choices': [{'message': {'content': '["x"]'}}]}).encode())
        self.assertEqual(LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE), ['x'])
        self.assertEqual(len(calls), 3)

    def test_a_connection_that_keeps_dropping_stops_the_run(self):
        def opener(request, timeout):
            raise urllib.error.URLError(ConnectionResetError('closed'))
        with self.assertRaisesRegex(TranslatorError, 'could not reach'):
            LlmTranslator(model='m', opener=opener, pause=lambda s: None).translate(['a'], RU, NONE)

    def test_a_used_up_free_tier_stops_the_run_after_waiting_a_few_minutes(self):
        waits = []

        def opener(request, timeout):
            raise urllib.error.HTTPError(request.full_url, 429, 'limit', {}, io.BytesIO())
        with self.assertRaisesRegex(TranslatorError, 'allowance'):
            LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE)
        self.assertEqual(waits, [15, 30, 45, 60, 75, 90])

    def test_an_overloaded_model_is_waited_out_for_minutes_not_seconds(self):
        calls, waits = [], []
        said = b'{"error": {"code": 503, "message": "This model is currently experiencing high demand."}}'

        def opener(request, timeout):
            calls.append(1)
            if len(calls) < 3:
                raise urllib.error.HTTPError(request.full_url, 503, 'busy', {}, io.BytesIO(said))
            return io.BytesIO(json.dumps({'choices': [{'message': {'content': '["x"]'}}]}).encode())
        self.assertEqual(LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE), ['x'])
        self.assertEqual(waits, [60, 120])

    def test_a_model_overloaded_for_long_stops_after_three_requests_not_the_days_allowance(self):
        calls, waits = [], []

        def opener(request, timeout):
            calls.append(1)
            raise urllib.error.HTTPError(request.full_url, 503, 'busy', {}, io.BytesIO(b'{"error": {"message": "high demand"}}'))
        with self.assertRaisesRegex(TranslatorError, r'still overloaded \(HTTP 503.*high demand'):
            LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE)
        self.assertEqual(waits, [60, 120])
        self.assertEqual(len(calls), 3)

    def test_a_refused_request_says_why_the_server_refused_it(self):
        def opener(request, timeout):
            raise urllib.error.HTTPError(request.full_url, 400, 'bad', {}, io.BytesIO(b'{"error": {"message": "model not found"}}'))
        with self.assertRaisesRegex(TranslatorError, r'HTTP 400: .*model not found'):
            LlmTranslator(model='m', opener=opener).translate(['a'], RU, NONE)

    def test_a_model_that_refuses_our_thinking_level_is_asked_again_without_one(self):
        bodies = []

        def opener(request, timeout):
            body = json.loads(request.data)
            bodies.append(body)
            if 'reasoning_effort' in body:
                raise urllib.error.HTTPError(request.full_url, 400, 'bad', {},
                                             io.BytesIO(b'{"error": {"message": "Thinking level MINIMAL is not supported for this model."}}'))
            return io.BytesIO(json.dumps({'choices': [{'message': {'content': '["а"]'}}]}).encode())
        t = LlmTranslator(model='gemini-x', opener=opener)
        self.assertEqual(t.translate(['a'], RU, NONE), ['а'])
        t.translate(['b'], RU, NONE)
        self.assertEqual(['reasoning_effort' in b for b in bodies], [True, False, False])

    def test_a_daily_limit_stops_the_run_at_once_and_says_when_it_returns(self):
        waits = []
        said = b'{"error": {"message": "Generate content requests per day limit exceeded on Free Tier. Please retry in 12h32m1.47s."}}'

        def opener(request, timeout):
            raise urllib.error.HTTPError(request.full_url, 429, 'limit', {}, io.BytesIO(said))
        with self.assertRaisesRegex(TranslatorError, r'allowance for the day.*retry in 12h32m1s'):
            LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE)
        self.assertEqual(waits, [])

    def test_a_per_minute_limit_waits_as_long_as_the_server_says(self):
        calls, waits = [], []
        said = b'{"error": {"message": "requests per minute limit exceeded. Please retry in 30.28s."}}'

        def opener(request, timeout):
            calls.append(1)
            if len(calls) == 1:
                raise urllib.error.HTTPError(request.full_url, 429, 'limit', {}, io.BytesIO(said))
            return io.BytesIO(json.dumps({'choices': [{'message': {'content': '["x"]'}}]}).encode())
        self.assertEqual(LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE), ['x'])
        self.assertEqual(waits, [31.28])

    def test_every_refused_line_of_a_batch_is_sent_back_in_one_request(self):
        asked = []

        def opener(request, timeout):
            asked.append(json.loads(request.data)['messages'][1]['content'])
            return io.BytesIO(json.dumps({'choices': [{'message': {'content': '["один", "два"]'}}]}).encode())
        t = LlmTranslator(model='m', opener=opener)
        fixed = t.repair_many([('one', 'x', ['bad word'], 'item'), ('two', 'y', ['too long'], 'item')], RU, NONE)
        self.assertEqual(fixed, ['один', 'два'])
        self.assertEqual(len(asked), 1)
        self.assertIn('bad word', asked[0])
        self.assertIn('too long', asked[0])

    def test_a_batch_repair_that_comes_back_wrong_leaves_the_lines_as_they_were(self):
        t = LlmTranslator(model='m', opener=server('garbage'))
        self.assertEqual(t.repair_many([('one', 'x', ['p'], ''), ('two', 'y', ['p'], '')], RU, NONE), ['x', 'y'])

    def test_the_runner_repairs_a_whole_batch_in_one_request_per_round(self):
        class Fake:
            calls = 0

            def repair_many(self, jobs, language, glossary):
                Fake.calls += 1
                return ['Поршень'] * len(jobs)
        jobs = [{'key': 'item.create_engines.k%d' % i, 'english': 'Piston', 'result': 'bad', 'context': '', 'problems': ['p']}
                for i in range(5)]
        self.assertEqual(runner.repair_batch(Fake(), jobs, RU, NONE), 5)
        self.assertEqual(Fake.calls, 1)
        self.assertTrue(all(not j['problems'] for j in jobs))

    def test_a_word_that_drops_a_vowel_is_still_the_glossary_word(self):
        from i18n.checks import _uses
        self.assertTrue(_uses('Поршневое кольцо', 'поршень'))
        self.assertTrue(_uses('Двенадцать разгневанных поршней', 'поршень'))
        self.assertFalse(_uses('Кольцо', 'поршень'))

    def test_a_word_with_two_meanings_is_not_insisted_on_where_the_glossary_skips_it(self):
        from i18n import checks
        g = Glossary(terms={'bank': {'ru_ru': 'ряд цилиндров'}},
                     skip={'bank': ['create_engines.goggles.battery.']})
        batteries = 'Блок из аккумуляторов'
        self.assertEqual(checks.check('create_engines.goggles.battery.bank', 'Bank of batteries', batteries, RU, g), [])
        self.assertTrue(checks.check('create_engines.goggles.dyno.bank', 'Bank of cylinders', batteries, RU, g))

    def test_a_per_minute_limit_is_waited_out(self):
        calls, waits = [], []

        def opener(request, timeout):
            calls.append(1)
            if len(calls) < 3:
                raise urllib.error.HTTPError(request.full_url, 429, 'slow down', {'Retry-After': '7'}, io.BytesIO())
            return server('["готово"]')(request, timeout)
        self.assertEqual(LlmTranslator(model='m', opener=opener, pause=waits.append).translate(['a'], RU, NONE), ['готово'])
        self.assertEqual(waits, [7.0, 7.0])                  # what the server asked for, not our own guess

    def test_gemini_is_asked_to_think_as_little_as_it_can_and_others_are_not_asked(self):
        for model, expected in (('gemini-3.8-flash', 'minimal'), ('qwen3:8b', None)):
            seen = []
            LlmTranslator(model=model, opener=server('["a"]', seen)).translate(['x'], RU, NONE)
            self.assertEqual(seen[0][2].get('reasoning_effort'), expected, model)

    def test_bigger_batches_can_be_asked_for(self):
        os.environ['CE_LLM_BATCH'] = '60'
        self.addCleanup(os.environ.pop, 'CE_LLM_BATCH', None)
        t = LlmTranslator(model='m')
        self.assertEqual((t.max_items, t.max_chars), (60, 7200))

    def test_the_prompt_tells_the_model_to_keep_arguments(self):
        self.assertIn('%1$s', system_prompt(RU, NONE))

    def test_every_kind_of_line_has_a_description(self):
        self.assertIn('Ponder', describe('create_engines.ponder.x.text_1'))
        self.assertIn('advancement', describe('advancement.create_engines.x.desc'))
        self.assertIn('Goggles', describe('create_engines.goggles.dyno'))
        self.assertEqual(describe('weird.key'), 'text in the game')

    def test_the_engine_is_chosen_by_name(self):
        with self.assertRaisesRegex(TranslatorError, 'unknown translator'):
            runner.make_translator('nope')
        self.assertEqual(runner.make_translator('fake').name, 'fake')


class WholeRun(base.Folder):
    def test_a_whole_run_through_the_harness_with_a_fake_server(self):
        def answer(body):
            return json.dumps(['Перевод: ' + a['text'] for a in json.loads(body['messages'][1]['content'])], ensure_ascii=False)
        self.assertEqual(self.go(LlmTranslator(model='m', opener=server(answer)), lang='ru_ru'), 0, self.out.getvalue())
        self.assertEqual(read_json(self.layout.out('ru_ru'))[base.SUMP], 'Перевод: Sump')
        self.assertEqual(len(read_json(self.layout.out('ru_ru'))), len(base.ENGLISH))

    def test_a_model_that_drops_an_argument_gets_that_line_rejected_and_listed(self):
        def answer(body):
            return json.dumps(['Момент' if '%' in a['text'] else 'Перевод: ' + a['text']
                               for a in json.loads(body['messages'][1]['content'])], ensure_ascii=False)
        self.go(LlmTranslator(model='m', opener=server(answer)), lang='ru_ru')
        self.assertNotIn(base.TORQUE, read_json(self.layout.out('ru_ru')))
        self.assertIn('arguments differ', self.out.getvalue())


if __name__ == '__main__':
    unittest.main()


class Repair(base.Folder):
    """A line that fails the checks is sent back to the model with the reason before it is given up on."""

    def model(self, repaired):
        calls = []

        def answer(body):
            asked = json.loads(body['messages'][1]['content'])
            calls.append(asked)
            if 'your_translation' in asked[0]:
                return json.dumps([repaired(asked[0])], ensure_ascii=False)
            return json.dumps(['Момент' if '%' in a['text'] else 'Перевод: ' + a['text'] for a in asked], ensure_ascii=False)
        return LlmTranslator(model='m', opener=server(answer)), calls

    def test_the_reason_is_sent_back_and_the_fixed_line_is_kept(self):
        translator, calls = self.model(lambda ask: 'Момент %1$s при %2$s')
        self.assertEqual(self.go(translator, lang='ru_ru'), 0, self.out.getvalue())
        self.assertEqual(read_json(self.layout.out('ru_ru'))[base.TORQUE], 'Момент %1$s при %2$s')
        sent_back = [c for c in calls if 'your_translation' in c[0]]
        self.assertEqual(len(sent_back), 1)
        self.assertEqual(sent_back[0][0]['your_translation'], 'Момент')
        self.assertIn('arguments differ', sent_back[0][0]['refused_because'][0])
        self.assertIn('1 after being sent back', self.out.getvalue())

    def test_a_line_that_stays_wrong_is_tried_twice_then_listed(self):
        translator, calls = self.model(lambda ask: 'Всё ещё неверно')
        self.go(translator, lang='ru_ru')
        self.assertEqual(len([c for c in calls if 'your_translation' in c[0]]), 2)
        self.assertNotIn(base.TORQUE, read_json(self.layout.out('ru_ru')))
        self.assertIn('arguments differ', self.out.getvalue())

    def test_a_model_that_cannot_repair_in_the_right_shape_changes_nothing(self):
        t = LlmTranslator(model='m', opener=server('rubbish'))
        self.assertEqual(t.repair('Sump', 'Старое', ['empty'], RU, NONE), 'Старое')

    def test_translators_that_cannot_repair_are_not_asked(self):
        self.assertFalse(hasattr(base.FakeTranslator(), 'repair'))


class NamesStayTheSame(base.Folder):
    """A part is called the same in its name line and in every line that mentions it."""

    def test_names_go_first_and_later_lines_are_told_them(self):
        self.english.update({'item.create_engines.bank_builder': 'Bank Builder',
                             'create_engines.tool.bank_builder.hint': 'Use the Bank Builder on a crank'})
        self.save_english()
        prompts = []

        def answer(body):
            prompts.append(body['messages'][0]['content'])
            asked = json.loads(body['messages'][1]['content'])
            return json.dumps(['Перевод: ' + a['text'] for a in asked], ensure_ascii=False)
        t = LlmTranslator(model='m', opener=server(answer))
        t.max_items = 1
        self.assertEqual(self.go(t, lang='ru_ru'), 0, self.out.getvalue())
        first_two = ' '.join(prompts[:2])
        self.assertNotIn('already translated', first_two)            # the two names go first, with nothing to be told yet
        hint = [p for p in prompts if 'Use the Bank Builder' in p or 'Bank Builder =' in p]
        self.assertTrue(any('Bank Builder = Перевод: Bank Builder' in p for p in hint), prompts)

    def test_a_persons_name_is_what_the_machine_is_told(self):
        from i18n.layout import write_json
        self.english.update({'item.create_engines.bank_builder': 'Bank Builder',
                             'create_engines.tool.bank_builder.hint': 'Use the Bank Builder on a crank'})
        self.save_english()
        write_json(self.layout.human('ru_ru'), {'item.create_engines.bank_builder': 'Сборщик рядов цилиндров'})
        prompts = []

        def answer(body):
            prompts.append(body['messages'][0]['content'])
            return json.dumps(['Перевод: ' + a['text'] for a in json.loads(body['messages'][1]['content'])], ensure_ascii=False)
        self.go(LlmTranslator(model='m', opener=server(answer)), lang='ru_ru')
        self.assertTrue(any('Bank Builder = Сборщик рядов цилиндров' in p for p in prompts))
