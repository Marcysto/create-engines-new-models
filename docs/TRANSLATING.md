# Translating the mod

Every language here is **machine translated first and corrected by players**. The mod has no paid translators, so a line
you fix is worth more than one the machine got right. This page says how to fix a line or add a language (no API key, no
Java), and how the harness that makes the machine's part works.

**You never need the harness to build the mod or to send a translation.** `./gradlew build` does not run Python and needs no
key or account; the harness is a separate tool (Python 3, nothing to install) that only the maintainers need.

Anything a person wrote **always wins** over the machine's version of the same line, and the harness never overwrites it.

## Fix one line, or write a whole language

Everything a person writes goes in one plain file per language, `translations/<code>/human.json`, where `<code>` is the file
name Minecraft reads: `zh_cn`, `ru_ru`, `pt_br`, `es_es`, `fr_fr`, `tr_tr`, `ar_sa`, `hi_in`, or any other
[Minecraft language code](https://minecraft.wiki/w/Language#Languages) for a new language.

```json
{
  "block.create_engines.sump": "Отстойник",
  "create_engines.goggles.dyno.delta_power": "Пиковая мощность %1$s%% (%2$s SU)"
}
```

1. **Find the key and the English.** `python tools/translate.py --export ru_ru` prints a sheet of key, English and what ships
   now (tab separated, so it opens in a spreadsheet). The English alone is
   `src/generated/resources/assets/create_engines/lang/en_us.json`.
2. **Write only the lines you want to fix.** Leave out the rest: a line you do not write stays with the machine's version,
   or English where there is none.
3. **Keep the arguments.** `%1$s`, `%2$s` and `%s` are filled in by the game with numbers and names. Every one in the English
   must appear in your line, the same number of times, and you may move them to fit your grammar (use the numbered form to
   reorder). A percent sign is written `%%`. Do not write anything in `< >`.
4. **Send it.** Open a pull request with the changed `human.json`; or, if you do not use Git, send the lines on the
   [Discord](https://discord.gg/QYVpy2dqGE) or in an [issue](https://github.com/R-unic/create-engines/issues) with the
   language and the key (or the English) of each line.

A pull request is checked by CI (`python tools/translate.py --check`), which names the key and what is wrong in plain words:
`arguments differ: English %1$s x1, %2$s x1, translation %1$s x1`. A line with a mistake like that would show as "Format error"
in game, so it is held back until fixed.

Whoever merges runs `python tools/translate.py --build` to rebuild the file that ships (no translator, no key, nothing
sent). You may run it too, if you have Python 3, and include the result.

**Prefer to edit a normal Minecraft lang file?** That works too. Copy `en_us.json` to
`src/main/resources/assets/create_engines/lang/<code>.json`, translate the lines you want and send it. The harness never
overwrites a line it did not make: `python tools/translate.py --check` will say the lines were typed straight into the file,
and `python tools/translate.py --adopt --lang <code>` (or the maintainer running it) moves them into `human.json` and rebuilds
the file with them in. The build itself checks the file (`TranslationFilesTest`) and names any line with a wrong argument.

**A new language** is a new folder `translations/<code>/` with a `human.json` in it. Nothing else is needed: the language is
found by its folder (or by a plain lang file, above), the harness only checks it and never machine translates it. A language that is only partly done is
fine: Minecraft shows English for what is missing.

**When the English changes** under a line you wrote, your line is set aside (not deleted, not shipped) and reported until
you edit it again, so players never read a translation of text that no longer says that. Editing the line, even to the same
words with a space changed, confirms it against the new English.

## How the harness works

The harness is `tools/translate.py` (Python 3, no packages). It is **never part of the Gradle build**: the build and CI only
check the committed files, and the translations are committed and reviewed like any other change.

| File | Made by | What it is |
| --- | --- | --- |
| `src/generated/resources/assets/create_engines/lang/en_us.json` | `runData` | the English, the source of everything |
| `translations/languages.json` | the author | each language: its file code, the translator's code, its script, copies (`es_es` also ships as `es_mx`), and whether the machine translates it |
| `translations/glossary.json` | the author | terms that are never translated (`keep`) and the word wanted for an engineering term in each language |
| `translations/<code>/human.json` | people | corrections and whole languages, as above |
| `translations/<code>/state.json` | the harness | the machine's text, each with the hash of the English it came from; lines that failed the checks; what was last seen of each person's line |
| `translations/usage.json` | the harness | characters sent each month |
| `src/main/resources/assets/create_engines/lang/<code>.json` | the harness | what ships in the jar: a person's line where there is one, otherwise the machine's, otherwise nothing (the player reads English) |

**Finding work** is by the hash of the English, not by key. A line that only moved to another key (a Ponder text inserted
above it) keeps its translation without a new request; a line whose English changed is translated again; a removed key is
pruned.

```powershell
python tools/translate.py --dry-run
```

shows, for every machine language, how many lines would be sent and how many characters that is. Then:

```powershell
python tools/translate.py
python tools/translate.py --lang ru_ru --keys "create_engines.goggles.dyno.*"
python tools/translate.py --build
python tools/translate.py --check --strict
```

- No option: translate what is **missing or stale** in every machine language, check it, write the files. This is all the release
  gate runs.
- `--fake` uses a translator that sends nothing and costs nothing (it marks each line with its language), for trying
  everything out. `--engine llm` (the default) and `--engine azure` are described under "The translator".
- `--keys PATTERN` (comma separated, `*` allowed) with `--lang` translates only the matching lines (again, if they were
  translated), to fix a fault in a few lines or to try a few without doing the rest.
- `--retry` translates again the lines that failed the checks (they are never retried by themselves, so a line the machine
  cannot get right is not paid for every run).
- `--build` rebuilds the shipped files from what is on disk. It never contacts the translator, and it stops (exit 4) rather
  than overwrite a line someone typed straight into a shipped file; `--adopt` keeps those lines as the person's own first.
- `--check` reads the committed files and reports problems: a person's line with the wrong arguments, a machine line that fails
  the checks, a shipped key the English has not got. A stale line, a line set aside or rejected, a key left over, and a file
  that does not match its sources are warnings. With `--strict`, the release gate's form, those are problems too, and so is a
  machine language with untranslated lines.
- `--export CODE` prints the sheet of key, English and translation.
- **`--full` is never routine.** It translates every line again, prints the character count and stops; it goes ahead only
  when run again with `--confirm-chars N` for that count, which is the author's yes. One full regeneration of eight
  languages is about 750,000 characters, over a third of a month's free allowance.

### The translator

The translator is behind a small interface (`tools/i18n/translators.py`), chosen with `--engine` or `CE_TRANSLATOR`.

**`llm`, the default, is free with no account.** It asks any OpenAI-compatible chat server: [Ollama](https://ollama.com) or LM
Studio on your own machine (no cap, nothing leaves it), or a hosted free tier that needs no card. Unlike Azure it is told what
each line is (an item name, a goggle line, a Ponder caption) and which terms the glossary wants. A small model asked for a
list can lose count, so a batch it gets wrong is split until it gets it right, and a line it still cannot do is left in English
and listed. Set it in PowerShell:

```powershell
$env:CE_LLM_MODEL = "qwen2.5:7b"          # a model the server has (`ollama list`)
$env:CE_LLM_URL = "http://localhost:11434/v1"   # optional; this is the default
$env:CE_LLM_KEY = "..."                   # optional; only a hosted server wants one
```

A model that thinks before answering is slow (about ten hours for one language on a mid-range graphics card in the first
trial), so prefer one that answers directly. A hosted server that says its free allowance is used up (HTTP 429) stops the run
and keeps what was finished.

**`azure`** is Azure Translator's free tier (F0). It needs an Azure account, which asks for a card and sometimes refuses to
sign up at all, so it is optional. Its key is read from the environment, never from a file:

```powershell
$env:AZURE_TRANSLATOR_KEY = "..."
$env:AZURE_TRANSLATOR_REGION = "..."   # for a regional resource
```

Only the English text is sent. Arguments (`%1$s`) and the mod's name are marked as not to be translated, and the glossary's
terms go through Azure's dynamic dictionary. The harness counts the characters it sends and **stops before the allowance runs out**
(1,800,000 a month by default, under the free tier's 2,000,000; `CE_TRANSLATE_LIMIT` changes it), keeping what it finished. The
count only knows runs made from this checkout; the key's own count is on Azure's side.

### The checks

Nobody reviews the machine's work, so each line must pass these before it is written. A line that fails is **left in English and
listed**, never written anyway:

- not empty, and no stray spaces at the ends;
- the same arguments as the English, the same number of times;
- no `%` that is not an argument or `%%`;
- no translator markup left in it;
- the right script for the language (Cyrillic for Russian, Han for Mandarin and so on), and not the English unchanged;
- phrases in the glossary's `keep` list still there; the glossary's wanted word used where its term appears;
- a length limit by place (a block name, an advancement, a Ponder line each have their own), where Chinese characters count
  double. The figures are in `tools/i18n/checks.py` and are a starting point to tune from real screenshots.

The same checks run on a person's lines. The build has its own guard on the committed files, `TranslationFilesTest` (keys
exist, nothing empty, arguments match) and `LangTemplateTest` (every `%` is valid), and the harness's tests are
`tools/test_i18n.py`.

## Not built yet

- The baseline translations themselves (the eight languages), the glossary's terms and the per-language smoke pass that
  screenshots text for overflow. The roadmap (`docs/ROADMAP-3.0.md`, "Translations: the baseline") has the plan.
- Credits for contributors, and a way to take a sheet back in (`--export` goes out only; for now someone pastes the lines into
  `human.json`).
- Text built in code (the gasket tier name, the blueprint's messages, the "Chief Engineer" name) is not translatable yet.
- The Azure adapter has not been run against the live service: its request and answer are tested against a recorded shape only.
- The `llm` adapter has had one small live run (12 Russian lines on a local Ollama model, all passed the checks). Quality across
  all lines and languages, and which model to use, are not settled; the glossary has no terms yet, so "Forge Energy" was
  translated literally.
