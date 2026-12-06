"""A translator that asks any OpenAI-compatible chat server, which makes it free: Ollama or LM Studio on this machine (no
account, no cap), or a hosted free tier that needs no card. Unlike Azure it is told what each line is and which words the
glossary wants, so a goggle readout and a Ponder paragraph are not translated alike.

Set CE_LLM_MODEL (required). CE_LLM_URL defaults to Ollama's http://localhost:11434/v1; CE_LLM_KEY is sent as a bearer token
when the server wants one. The checks still decide what is written: a model that drops an argument gets the line rejected."""
import http.client
import json
import os
import re
import time
import urllib.error
import urllib.request

from .placeholders import phrase_pattern, term_pattern
from .translators import Translator, TranslatorError

DEFAULT_URL = 'http://localhost:11434/v1'


class BadAnswer(Exception):
    """The model answered, but not with one string per line asked."""


class LlmTranslator(Translator):
    name = 'llm'
    counts = False          # a local model has no allowance; a hosted free tier says so with HTTP 429, which stops the run
    max_items = 15          # small batches: a 7 to 9 billion parameter model loses count of a long list
    max_chars = 1800
    no_think = '/no_think'      # added to the prompt for models that reason first (Qwen3); harmless to the others

    def __init__(self, model=None, url=None, key=None, opener=urllib.request.urlopen, pause=time.sleep, timeout=900):
        self.model = model or os.environ.get('CE_LLM_MODEL', '')
        self.url = (url or os.environ.get('CE_LLM_URL') or DEFAULT_URL).rstrip('/')
        self.key = key or os.environ.get('CE_LLM_KEY', '')
        self.opener, self.pause, self.timeout = opener, pause, timeout
        # a big hosted model keeps count of a long list, and fewer requests matter more on a free daily allowance
        self.max_items = int(os.environ.get('CE_LLM_BATCH', 0)) or self.max_items
        self.max_chars = self.max_items * 120 if os.environ.get('CE_LLM_BATCH') else self.max_chars
        self.reasoning = os.environ.get('CE_LLM_REASONING', '') or ('minimal' if 'gemini' in self.model.lower() else '')
        if not self.model:
            raise TranslatorError('CE_LLM_MODEL is not set: name a model the server has (for Ollama, one from `ollama list`).')

    def translate(self, texts, language, glossary, contexts=None):
        contexts = list(contexts) if contexts else [''] * len(texts)
        return self._go(list(texts), contexts, language, glossary)

    def _go(self, texts, contexts, language, glossary):
        try:
            return parse_answer(self._ask(texts, contexts, language, glossary), len(texts))
        except BadAnswer:
            if len(texts) == 1:
                return ['']            # the checks reject an empty line and it is listed, not written
            half = len(texts) // 2
            return (self._go(texts[:half], contexts[:half], language, glossary)
                    + self._go(texts[half:], contexts[half:], language, glossary))

    def repair(self, english, attempt, problems, language, glossary, context=''):
        """Ask again for one line that failed the checks, telling the model what was wrong with its answer. Returns the new
        translation, or the old one when the model still cannot answer in the right shape."""
        system = (system_prompt(language, glossary, [english])
                  + ' A translation you gave was refused. Answer with only a JSON array holding one corrected translation of "text".')
        asked = json.dumps([{'where': context, 'text': english, 'your_translation': attempt, 'refused_because': problems}],
                           ensure_ascii=False)
        try:
            return parse_answer(self._chat([{'role': 'system', 'content': system}, {'role': 'user', 'content': asked}]), 1)[0]
        except BadAnswer:
            return attempt

    def repair_many(self, jobs, language, glossary):
        """jobs: (english, attempt, problems, context) for every line of a batch that failed the checks. One request for all of
        them, since on a free daily allowance a request each costs more than the batch did. A line it gets wrong stays as it was."""
        system = (system_prompt(language, glossary, [j[0] for j in jobs])
                  + ' Translations you gave were refused. Answer with only a JSON array holding one corrected translation of each'
                  + ' "text", in the order given.')
        asked = json.dumps([{'where': j[3], 'text': j[0], 'your_translation': j[1], 'refused_because': j[2]} for j in jobs],
                           ensure_ascii=False)
        try:
            return parse_answer(self._chat([{'role': 'system', 'content': system}, {'role': 'user', 'content': asked}]), len(jobs))
        except BadAnswer:
            return [j[1] for j in jobs]

    def _ask(self, texts, contexts, language, glossary):
        return self._chat([{'role': 'system', 'content': system_prompt(language, glossary, texts)},
                           {'role': 'user', 'content': json.dumps([{'where': c, 'text': t} for t, c in zip(texts, contexts)],
                                                                  ensure_ascii=False)}])

    def _chat(self, messages):
        if os.environ.get('CE_LLM_THINK', '') != '1' and 'qwen3' in self.model.lower():
            messages = [dict(m) for m in messages]
            messages[0]['content'] += ' ' + self.no_think
        body = {'model': self.model, 'temperature': 0, 'stream': False, 'messages': messages}
        if self.reasoning:
            body['reasoning_effort'] = self.reasoning      # Gemini 3 cannot stop thinking, only think as little as it can
        headers = {'Content-Type': 'application/json'}
        if self.key:
            headers['Authorization'] = 'Bearer ' + self.key
        try:
            reply = self._post(self.url + '/chat/completions', headers, json.dumps(body).encode('utf-8'))
        except TranslatorError as e:
            if not self.reasoning or 'thinking level' not in str(e).lower():
                raise
            self.reasoning = ''        # this model does not take the level we chose: let it think as it likes, for the whole run
            return self._chat(messages)
        try:
            return reply['choices'][0]['message']['content'] or ''
        except (KeyError, IndexError, TypeError):
            raise TranslatorError('the model server answered in an unexpected shape: %.200r' % (reply,))

    def _post(self, url, headers, data):
        busy = 0
        for attempt in range(3 + RATE_WAITS):
            try:
                request = urllib.request.Request(url, data=data, headers=headers, method='POST')
                with self.opener(request, timeout=self.timeout) as r:
                    return json.loads(r.read().decode('utf-8'))
            except urllib.error.HTTPError as e:
                if e.code in (401, 403):
                    raise TranslatorError('the model server refused the key (HTTP %d)' % e.code)
                if e.code == 404:
                    raise TranslatorError('the model server has no such model or address (HTTP 404): check CE_LLM_MODEL and CE_LLM_URL')
                if e.code == 429:
                    said = _body(e)
                    if re.search(r'per day|daily', said, re.IGNORECASE):
                        # waiting cannot help: stop now, say when it comes back, keep what was finished
                        raise TranslatorError('the model server says the free allowance for the day is used up (HTTP 429)%s; '
                                              'run again then, or use another model, finished lines are kept' % _comes_back(said))
                    # a per-minute limit passes if we wait, as long as the server says; one still there after a few minutes is the day's
                    if busy < RATE_WAITS:
                        busy += 1
                        self.pause(_retry_after(e, said) or 15 * busy)
                        continue
                    raise TranslatorError('the model server says the free allowance is used up (HTTP 429, still after %d waits); '
                                          'run again later, finished lines are kept' % RATE_WAITS)
                if e.code == 503:
                    # an overloaded hosted model ("high demand") clears in minutes, not seconds; but on Gemini's free tier each
                    # refused request still counts against the day's 20, so wait twice, long, then stop rather than spend the day
                    if busy < OVERLOAD_WAITS:
                        busy += 1
                        self.pause(_retry_after(e) or 60 * busy)
                        continue
                    raise TranslatorError('the model server is still overloaded (HTTP 503, after %d waits)%s; each refused request '
                                          'counts against a free tier\'s daily allowance, so run again later, finished lines are kept'
                                          % (OVERLOAD_WAITS, _reason(e)))
                if e.code >= 500 and attempt - busy < 2:
                    self.pause(2 ** attempt * 2)
                    continue
                raise TranslatorError('the model server answered HTTP %d%s' % (e.code, _reason(e)))
            except (urllib.error.URLError, TimeoutError, ConnectionError, http.client.HTTPException) as e:
                if attempt - busy < 3 and _dropped(e):
                    self.pause(2 ** attempt * 2)       # a hosted server now and then closes a connection: ask again
                    continue
                raise TranslatorError('could not reach the model server at %s (is Ollama running?): %s' % (self.url, e))
        raise TranslatorError('the model server did not answer')


OVERLOAD_WAITS = 2  # waits of 60 and 120 seconds for an overloaded model (HTTP 503)
RATE_WAITS = 6     # waits of 15, 30 ... 90 seconds: about five minutes in all, past any per-minute limit


def _dropped(error):
    """True for a connection that was cut or timed out mid-request, not one that was refused (no server there at all)."""
    cause = getattr(error, 'reason', error)
    if isinstance(cause, ConnectionRefusedError):
        return False
    return isinstance(cause, (TimeoutError, ConnectionError, http.client.HTTPException))


def _reason(error):
    """What the server said was wrong, shortened, so a 400 names its cause (a bad model name, an option it does not take)."""
    try:
        text = error.read().decode('utf-8', 'replace').strip()
    except (OSError, AttributeError, ValueError):
        return ''
    return ': ' + re.sub(r'\s+', ' ', text)[:300] if text else ''


def _body(error):
    """What the server said with an error, whole, or '' when it said nothing."""
    try:
        return error.read().decode('utf-8', 'replace')
    except (OSError, AttributeError, ValueError):
        return ''


def _comes_back(said):
    """' (it says retry in 12h32m1s)' from Google's wording, or ''."""
    m = re.search(r'retry in ((?:\d+h)?(?:\d+m)?[\d.]+s)', said)
    return ' (it says retry in %s)' % re.sub(r'\.\d+s', 's', m.group(1)) if m else ''


def _retry_after(error, said=''):
    """Seconds the server asked us to wait, from a Retry-After header or its 'retry in 30.2s' wording, or 0."""
    try:
        header = float(error.headers.get('Retry-After', 0) or 0)
    except (TypeError, ValueError, AttributeError):
        header = 0
    if not header:
        m = re.search(r'retry in ([\d.]+)s', said)
        header = float(m.group(1)) + 1 if m else 0
    return min(300.0, header)


def used_in(terms, texts):
    """Only the terms a batch contains, so the prompt stays short for a small model."""
    return {t: v for t, v in terms.items() if any(re.search(term_pattern(t), x, re.IGNORECASE) for x in texts)}


FIXES = 4


def corrections_for(rows, texts, glossary):
    """The audit's corrections whose English shares a glossary word (a term or a note) with the batch, a few of the shortest."""
    words = {w for w in list(glossary.terms) + list(glossary.language_terms) + list(glossary.notes) if any(re.search(term_pattern(w), x, re.IGNORECASE) for x in texts)}
    if not words:
        return []
    hits = [r for r in rows if any(re.search(term_pattern(w), r['english'], re.IGNORECASE) for w in words)]
    return sorted(hits, key=lambda r: len(r['english']))[:FIXES]


def system_prompt(language, glossary, texts=()):
    lines = [
        'You translate text for a Minecraft mod about engines, an addon to the Create mod, from English into %s.'
        % (language.name or language.code),
        'The input is a JSON array of {"where": what the text is, "text": the English}. Answer with only a JSON array of '
        'strings: the translation of each "text", in the same order and the same count, nothing before or after it.',
        'Arguments such as %1$s, %2$s, %s and %% are filled in by the game: copy each one exactly, as many times as the '
        'English has it. You may move them to suit the grammar. Never add a % that is not in the English.',
        'Keep the numbers, units (SU, RPM, mB, kPa), item names in quotes and any text in code ticks as they are. '
        'Use the established Minecraft and Create wording of the language. Do not explain or add anything.',
    ]
    keep = [k for k in glossary.keep if any(re.search(phrase_pattern(k), x) for x in texts)] if texts else list(glossary.keep)
    if keep:
        lines.append('Never translate these, write them exactly as they are: ' + '; '.join(keep) + '.')
    terms = used_in(glossary.for_language(language.code), texts) if texts else glossary.for_language(language.code)
    if terms:
        lines.append('Always translate these terms as shown: ' + '; '.join('%s = %s' % (k, v) for k, v in terms.items()) + '.')
    notes = used_in(glossary.notes, texts) if texts else {}
    if notes:
        lines.append('What these words mean in this mod (use the right sense in the translation): '
                     + ' '.join(note for note in dict.fromkeys(notes.values())))
    names = used_in(glossary.names, texts) if texts else {}
    if names:
        lines.append("This mod's own parts, already translated: call them exactly this (changing only the grammatical form): "
                     + '; '.join('%s = %s' % (k, v) for k, v in names.items()) + '.')
    fixes = corrections_for(glossary.fixes.get(language.code, ()), texts, glossary) if texts else []
    if fixes:
        lines.append('A reviewer corrected these before; do not repeat the mistake (English | wrong | right): '
                     + ' ## '.join('%s | %s | %s' % (f['english'], f['was'], f['right']) for f in fixes) + '.')
    hints = used_in(glossary.soft_for_language(language.code), texts) if texts else {}
    if hints:
        lines.append("These are Create's own names for the same things in its %s translation; use them, in whatever grammatical "
                     'form the sentence needs: ' % (language.name or language.code)
                     + '; '.join('%s = %s' % (k, v) for k, v in hints.items()) + '.')
    return '\n'.join(lines)


def parse_answer(content, count):
    """The strings in a model's answer, or BadAnswer. Models wrap answers in thoughts and code fences; both are dropped."""
    content = re.sub(r'<think>.*?</think>', '', content, flags=re.DOTALL)
    start, end = content.find('['), content.rfind(']')
    if start < 0 or end < start:
        raise BadAnswer('no list')
    try:
        items = json.loads(content[start:end + 1])
    except ValueError:
        raise BadAnswer('not JSON')
    if not isinstance(items, list) or len(items) != count or not all(isinstance(i, str) for i in items):
        raise BadAnswer('wrong shape or count')
    return items
