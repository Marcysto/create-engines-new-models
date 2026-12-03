"""The translator behind one small interface, and the monthly count of characters sent.

Only English text is sent. Arguments (%1$s) and the phrases in the glossary's "keep" list are marked as not to be translated;
the glossary's terms go through Azure's dynamic dictionary. The key comes from the environment and is never written anywhere."""
import html
import json
import os
import re
import time
import urllib.error
import urllib.request

from .layout import read_json, write_json
from .placeholders import ARGUMENT, phrase_pattern

MONTHLY_LIMIT = 1_800_000        # under Azure F0's 2,000,000 so other uses of the key have room; CE_TRANSLATE_LIMIT overrides
BATCH_ITEMS = 100
BATCH_CHARS = 5000


class TranslatorError(Exception):
    """The translator cannot go on (no key, allowance spent, service refused); what was finished is kept."""


class Translator:
    name = 'translator'
    counts = True      # whether its characters come out of the monthly allowance
    max_items = None   # batch limits; None means the module's BATCH_ITEMS and BATCH_CHARS
    max_chars = None

    def translate(self, texts, language, glossary, contexts=None):
        """One translation per English text, in order. contexts: what each text is, in words, for engines that take a hint.
        Raises TranslatorError."""
        raise NotImplementedError


class FakeTranslator(Translator):
    """Offline and free: marks the text with the language and keeps the arguments. For trials and the tests."""
    name = 'fake'
    counts = False

    def __init__(self, transform=None):
        self.transform = transform or (lambda text, language: '[%s] %s' % (language.code, text))
        self.calls = []

    def translate(self, texts, language, glossary, contexts=None):
        self.calls.append(list(texts))
        return [self.transform(t, language) for t in texts]


class AzureTranslator(Translator):
    name = 'azure'

    def __init__(self, key=None, region=None, endpoint=None, opener=urllib.request.urlopen, pause=time.sleep):
        self.key = key or os.environ.get('AZURE_TRANSLATOR_KEY', '')
        self.region = region or os.environ.get('AZURE_TRANSLATOR_REGION', '')
        self.endpoint = (endpoint or os.environ.get('AZURE_TRANSLATOR_ENDPOINT')
                         or 'https://api.cognitive.microsofttranslator.com').rstrip('/')
        self.opener = opener
        self.pause = pause
        if not self.key:
            raise TranslatorError('AZURE_TRANSLATOR_KEY is not set (and AZURE_TRANSLATOR_REGION, for a regional resource). '
                                  'Use --fake for a trial that costs nothing.')

    def translate(self, texts, language, glossary, contexts=None):
        if not language.azure:
            raise TranslatorError('%s has no translator code in translations/languages.json' % language.code)
        terms = glossary.for_language(language.code)
        body = [{'Text': mark_up(t, glossary.keep, terms)} for t in texts]
        url = '%s/translate?api-version=3.0&from=en&to=%s&textType=html' % (self.endpoint, language.azure)
        headers = {'Ocp-Apim-Subscription-Key': self.key, 'Content-Type': 'application/json; charset=UTF-8'}
        if self.region:
            headers['Ocp-Apim-Subscription-Region'] = self.region
        reply = self._post(url, headers, json.dumps(body).encode('utf-8'))
        if not isinstance(reply, list) or len(reply) != len(texts):
            raise TranslatorError('the translator answered %s texts for %d'
                                  % (len(reply) if isinstance(reply, list) else '?', len(texts)))
        try:
            return [strip_markup(item['translations'][0]['text']) for item in reply]
        except (KeyError, IndexError, TypeError) as e:
            raise TranslatorError('the answer was not in the expected shape: %r' % (e,))

    def _post(self, url, headers, data):
        for attempt in range(3):
            try:
                request = urllib.request.Request(url, data=data, headers=headers, method='POST')
                with self.opener(request, timeout=60) as r:
                    return json.loads(r.read().decode('utf-8'))
            except urllib.error.HTTPError as e:
                if e.code in (401, 403):
                    raise TranslatorError('the translator refused the key (HTTP %d): check the key, region and allowance' % e.code)
                if (e.code == 429 or e.code >= 500) and attempt < 2:
                    self.pause(2 ** attempt * 2)
                    continue
                raise TranslatorError('the translator answered HTTP %d' % e.code)
            except (urllib.error.URLError, TimeoutError) as e:
                if attempt == 2:
                    raise TranslatorError('could not reach the translator: %s' % e)
                self.pause(2 ** attempt * 2)
        raise TranslatorError('the translator did not answer')


def mark_up(text, keep, terms):
    """English to the translator's HTML: arguments and kept phrases as notranslate, glossary terms as dictionary entries."""
    protect = [phrase_pattern(k) for k in sorted(keep, key=len, reverse=True)]
    pattern = re.compile('|'.join([ARGUMENT.pattern] + protect))
    out, last = [], 0
    for m in pattern.finditer(text):
        out.append(_words(text[last:m.start()], terms))
        out.append('<span class="notranslate">%s</span>' % html.escape(m.group(0), quote=False))
        last = m.end()
    out.append(_words(text[last:], terms))
    return ''.join(out)


def _words(text, terms):
    text = html.escape(text, quote=False)
    if not terms:
        return text
    by_lower = {t.lower(): v for t, v in terms.items()}
    pattern = re.compile(r'\b(%s)\b' % '|'.join(re.escape(t) for t in sorted(terms, key=len, reverse=True)), re.IGNORECASE)
    return pattern.sub(lambda m: '<mstrans:dictionary translation="%s">%s</mstrans:dictionary>'
                       % (html.escape(by_lower[m.group(1).lower()], quote=True), m.group(1)), text)


def strip_markup(text):
    text = re.sub(r'</?span\b[^>]*>|</?mstrans:dictionary\b[^>]*>', '', text)
    return html.unescape(text)


class Ledger:
    """Characters sent this month, kept in translations/usage.json. It only knows this checkout's runs; the key's own count is
    on Azure's side, so the limit leaves room."""

    def __init__(self, path, limit=None, month=None):
        self.path = path
        self.limit = limit if limit is not None else int(os.environ.get('CE_TRANSLATE_LIMIT', MONTHLY_LIMIT))
        self.month = month or time.strftime('%Y-%m')
        self.data = read_json(path, {})

    @property
    def used(self):
        return int(self.data.get(self.month, 0))

    @property
    def left(self):
        return max(0, self.limit - self.used)

    def add(self, chars):
        self.data[self.month] = self.used + chars
        write_json(self.path, self.data)


def batches(items, max_items=None, max_chars=None):
    """Split [(hash, text)] into requests no bigger than the limits."""
    max_items, max_chars = max_items or BATCH_ITEMS, max_chars or BATCH_CHARS
    batch, size = [], 0
    for item in items:
        n = len(item[1])
        if batch and (len(batch) >= max_items or size + n > max_chars):
            yield batch
            batch, size = [], 0
        batch.append(item)
        size += n
    if batch:
        yield batch
