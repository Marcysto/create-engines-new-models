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
| `translations/languages.json` | the author | each language: its file code, the translator's code, its script, copies (`es_es` also ships as `es_mx`), and whether the machine translates it. Machine languages are translated in the table's order, so when a day's allowance runs out the first ones are finished |
| `translations/glossary.json` | the author | `keep`: phrases never translated (the mod's name, units such as RPM and FE, "Forge Energy"); `terms`: the word wanted for an engineering term in both `ru_ru` and `zh_cn` (a test keeps them level), which the checks insist on; `language_terms`: the same shape for a word one language wants (what an audit taught it), checked the same way but not required in the others; `notes`: a sentence on what an English word means in this mod, told to the model whenever a line uses it ("torque is the turning force of a shaft, not power"); `skip`: for a word with two meanings, the key prefixes where the checks do not insist on its term (a bank of batteries is not a bank of cylinders) |
| `translations/<code>/create_terms.json` | `--vocabulary` | what Create's own translation calls the things this mod names too (Cogwheel, Shaft, Flywheel, Engineer's Goggles), read from Create's jar and committed so nobody else needs it; a hint to the translator, not a rule |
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

- No option: translate what is **missing or stale** in every machine language, check it, write the files. The release gate runs
  this, and nothing wider, when a translator is configured; it is optional and never holds a release
  ([STABILITY.md](STABILITY.md) 2.7).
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
  that does not match its sources are warnings. With `--strict`, which the release gate reports without failing on, those are problems too, and so is a
  machine language with untranslated lines.
- `--vocabulary` rereads Create's names for shared terms from its jar (needs one Gradle build, so the jar is in the cache). Run it
  when the English gains a new name that Create also has.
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
$env:CE_LLM_MODEL = "qwen3:8b"            # a model the server has (`ollama list`); the tested choice for an 8 GB card
$env:CE_LLM_URL = "http://localhost:11434/v1"   # optional; this is the default
$env:CE_LLM_KEY = "..."                   # optional; only a hosted server wants one
```

Each request carries only the glossary terms, kept phrases and Create names (from `create_terms.json`) that its lines use, so a
small model's prompt stays short. A model that thinks before answering is slow (about ten hours for one language on a mid-range graphics card in the first
trial), so prefer one that answers directly.

A hosted free tier works the same way. A busy answer (HTTP 429) is waited out, as the server asks or for 15, 30 ... 90
seconds, which outlasts a per-minute limit. An overloaded model (HTTP 503, Gemini's "high demand") is waited out only twice, 60
and 120 seconds, because each refused request still counts against the free tier's daily 20 (measured December 2026: a
morning of 503s used up the day with nothing translated); one still there after that is the day's allowance, and the run stops and keeps
what was finished. `CE_LLM_BATCH` sends more lines per request (a big model keeps count of 400), so a language costs fewer of
the day's requests (and the lines a batch gets refused for are sent back together, one request for all of them), and `CE_LLM_REASONING` sets how much a model that thinks may think (Gemini models get `minimal`, the
least they allow; a model that refuses that level is asked again without one). For Google's free Gemini tier, with a key from AI Studio (no card; free-tier content may be used to
improve Google's products, which costs nothing here since the mod's text is public):

```powershell
$env:CE_LLM_URL = "https://generativelanguage.googleapis.com/v1beta/openai"
$env:CE_LLM_KEY = $env:GEMINI_API_KEY
$env:CE_LLM_MODEL = "gemini-3.5-flash"     # tried live: 17 lines in seconds; 3.8-flash refuses the minimal level and was slow
                                          # (AI Studio lists each free-tier model's daily limit)
$env:CE_LLM_BATCH = "400"
```

What the free tier allows decides the workflow, so it was measured (December 2026): `gemini-3.5-flash` gets **20 requests a
day**, and a request carries any number of lines, so the batch size is the lever; at 400 a language takes about four requests
and a day finishes several. `gemini-3.5-flash-lite` gets 15 a minute and answered a 150-line batch in about two seconds, but it
is not as accurate: against `gemini-3.5-flash` on 73 item and advancement lines it gave the same text for 35, and for the rest
it made errors the bigger model did not ("Ведро бензинов", a wrong gender in "жидкого закиси азота", a pun translated word for
word, "Кит обслуживания" for Service Kit). Use it to try the harness, not for lines that ship. A daily limit stops the run at
once and says when it resets; a per-minute limit waits as long as the server says.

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

### Keeping the machine faithful

The first live trials showed what a small model gets wrong, and each fault has its own fix in the harness:

| Fault seen | Fix |
| --- | --- |
| a unit translated (`FE` became the Russian letters for it) and "Forge Energy" translated literally | `keep` list; the check refuses a line that changes one, and the prompt names the ones a batch uses |
| a word that has a Create name translated differently from Create's own translation | `--vocabulary` reads Create's names from its jar; they go to the model as a hint, in whatever form the sentence needs |
| the wrong sense of an engine word ("Air Intake" became an intake *valve*, torque became *power*) | `notes` tell the model the sense; `terms` fix the word, and the check refuses a line without it |
| a glossary word refused because Russian declines it | the check compares word stems for scripts with endings (`крутящий момент` passes as `крутящего момента`), and a plural counts as its term; Chinese matches exactly |
| a short name translated in the wrong sense ("Crank Throw", "Cam Lobe") | each line is sent with what the mod itself says about the thing: a name with its tooltip or a Ponder line that mentions it, a pun title with its description, a Ponder title with its first line (90 of 125 names have such a line) |
| the mod's own nouns still wrong after the notes ("Bank Builder" as a money bank) | the glossary covers the mod's nouns (35 terms for `ru_ru` and `zh_cn`: bank, cam lobe, crank throw, head, rod, boost, idle and so on) |
| one part called two things in two lines | names are translated first, and every later line that mentions a part is told what its name line calls it (a person's name for it wins) |
| a line refused by the checks stays in English | the line goes back to the model with the exact reasons, twice at most (`llm` only; it costs only the few lines that failed), then is listed |
| a Chinese phrase inside a Russian line | the check refuses letters of a script the language does not use (Latin stays welcome for units and names; a language nobody described in `languages.json` is not checked, so a contributor's Ukrainian or Japanese is never refused for its script) |
| a model that thinks first, so one language takes hours | `qwen3:8b` told not to think (`/no_think`; `CE_LLM_THINK=1` turns it back on), and short batches with only the terms they use |

**Choosing the model** (an RTX 3060 Ti with 8 GB, 18 hard lines, 2026-12-02): `qwen2.5:7b` made meaning errors no check
could see; `qwen3:8b` with the glossary and context got the mod's nouns right in both languages and was fast once loaded
(about 30 seconds for the 18 lines); `translategemma:12b` read more naturally in Russian but does not fit in 8 GB, ran about ten
times slower and inverted a meaning ("dumping the boost" as supplying it). A model has to fit wholly on the graphics card to be
fast: check with `ollama ps` (PROCESSOR should say 100% GPU).

The 35 terms in `glossary.json` for `ru_ru` and `zh_cn` were **seeded by Claude and have not been read by a native speaker**. They
are the plainest engine words, but a wrong one forces its word everywhere, so a player's correction to one is the fix: change it
in `terms` and run `--keys` over the lines that use it.

### The audit

The checks above catch what a program can see. They cannot see a wrong sense ("Air Intake" as a valve), a pun translated word
for word or a wrong grammatical case. The audit adds a second reader, Claude, that reads every shipped line next to its
English, what the mod says about the thing, the glossary terms, Create's own names and what the mod's other lines call the same
part. The harness never calls Claude itself: it needs no key and no allowance, and a person can read what was said before it
lands.

```powershell
python tools/translate.py --audit export --lang ru_ru                      # batches of 60 lines into build/audit/ (ignored by Git)
# a Claude session or subagent reads each build/audit/ru_ru-NNN.json and writes ru_ru-NNN.verdict.json beside it
python tools/translate.py --audit ingest --lang ru_ru --audit-files build/audit/*.verdict.json --audit-by claude
python tools/translate.py --audit apply --lang ru_ru                       # put the fixes in; add --audit-severity major,critical to take only some
python tools/translate.py --audit learn --lang ru_ru --audit-files build/audit/*.verdict.json   # lessons into the glossary
python tools/translate.py --audit report                                   # judged right, fixed, open, not yet audited
```

A batch file carries its own instructions. The reader answers `{"language", "ok": [keys], "issues": [{"key", "severity",
"why", "fix"}]}`, where severity is `critical` (wrong or misleading meaning), `major` (wrong term, case or an unnatural phrase a
player would notice) or `minor` (polish), and `fix` is the whole corrected line.

- `translations/<code>/audit.json` is the record, committed. Each entry holds the hash of the English and of the translation it
  judged, so a line that changed since is exported again; a line judged right is never sent twice.
- A suggested line goes through the same checks as the translator's (arguments, glossary words, script, length). One that fails
  stays a finding with its problems listed and is never applied.
- `apply` writes a fix into the machine's text and rebuilds the shipped file. **A person's line is judged and reported, never
  rewritten**: change `human.json` yourself. A finding for a line that changed since it was judged is skipped.
- `--check` warns of open findings; `--check --strict` makes an open critical or major one a problem. Lines
  never audited are not reported there; `--audit report` counts them. Do not run `apply` while a translation run is writing
  the same language's state.
- **The audit teaches the harness.** A reader that sees the same fault in several lines, or a word with two meanings, adds
  `"lessons": [{"word", "note", "term", "skip"}]` to its verdict file, and
  `python tools/translate.py --audit learn --lang ru_ru --audit-files build/audit/*.verdict.json` puts them in
  `translations/glossary.json`: a `note` (told to the model whenever a line uses the word), a `term` (goes in `language_terms` for that language; the checks then
  insist on) and `skip` key prefixes (where a two-meaning word is not insisted on). It only adds: a note or term the glossary
  already has is never changed, and the command names the disagreement instead. The file is edited line by line, so its layout
  survives. A new term can make shipped lines fail the checks; the command lists them, and the next audit or a `--keys` run fixes
  them. Every line `apply` corrects also keeps what it replaced (`was`, `fix`, `why` in `audit.json`), and the translator is shown
  up to four of those corrections, whichever share a glossary word with the batch, as "mistakes not to repeat" in its prompt, so
  a retranslation does not make the same fault again.
- The audit is only as good as its reader: a wrong fix is the same as a wrong translation, so read `git diff` of the shipped
  file before committing, and a native speaker's correction in `human.json` still wins over everything.

### The checks

Nobody reviews the machine's work, so each line must pass these before it is written. A line that fails is **left in English and
listed**, never written anyway:

- not empty, and no stray spaces at the ends;
- the same arguments as the English, the same number of times;
- no `%` that is not an argument or `%%`;
- no translator markup left in it;
- the right script for the language (Cyrillic for Russian, Han for Mandarin and so on), and not the English unchanged;
- phrases in the glossary's `keep` list still there as written (a unit next to Chinese or Arabic letters still counts, and `FE`
  is not demanded inside `FEED`); the glossary's wanted word used where its term appears;
- a length limit by place (a block name, an advancement, a Ponder line each have their own), where Chinese characters count
  double. The figures are in `tools/i18n/checks.py` and are a starting point to tune from real screenshots.

The same checks run on a person's lines. The build has its own guard on the committed files, `TranslationFilesTest` (keys
exist, nothing empty, arguments match) and `LangTemplateTest` (every `%` is valid), and the harness's tests are
`tools/test_i18n.py`.

## Progress badges

Each language in `translations/languages.json` has a row in a table in the README and on the mod page, its badge beside its name, like the compatibility scores.
`python tools/translate.py --badges DIR` writes a `<code>.json` badge and a `<code>.md` page for each of them from the committed
files alone (no game, no translator, no key): the share is the lines of the English that have a translation in the file that ships,
rounded down (so one missing line never reads 100%), and the page splits them into lines written by people and lines made by the
machine. A language with nothing shipped reads "not started". The `Translation badges` workflow
(`.github/workflows/translations.yml`) runs it on a push to master that touches the translations and publishes the result with
`scripts/publish-translation-badges.sh` to `translations/` on the `badges` branch, beside the `compat/` folder of the compatibility
scores. A share says nothing about how good a line is, and the pages say so. A new language in the table needs a row with its badge
added to the tables in the README and `docs/LISTING.md` (`TranslationBadgeDocsTest` fails until it is).

## Where the languages stand

Seven languages ship, all machine translated, mostly with Gemini (`gemini-3.5-flash`; about half of French and all of Arabic with `gemini-3.8-flash`), and then read line by line by Claude
(the audit above). Spanish also ships as `es_mx` and `es_ar`. None has been read by a native speaker yet, so a line you fix in
`human.json` is still the most valuable thing here.

| Language | Shipped lines | Judged right | Corrected by the audit | Waiting |
|---|---|---|---|---|
| Russian (`ru_ru`) | 1921 | 1717 | 204 | none |
| Simplified Chinese (`zh_cn`) | 1921 | 1662 | 259 | none |
| Turkish (`tr_tr`) | 1921 | 1711 | 210 | none |
| Brazilian Portuguese (`pt_br`) | 1921 | 1741 | 180 | none |
| Spanish (`es_es`) | 1921 | 1689 | 232 | none |
| French (`fr_fr`) | 1921 | 1804 | 117 | none |
| Arabic (`ar_sa`) | 1921 | 1804 | 117 | none |

The counts come from `python tools/translate.py --audit report`; run it for today's figures. Lines added since the first
Gemini run were translated by a local `translategemma:12b` (2026-12-11) or by `gemini-3.5-flash` (2026-12-27), and audited the
same way.

What the audits taught the harness is in `translations/glossary.json` (for example Turkish "sneak" is always `çömel`, friction
"drag" is `sürtünme`, "valve" is `supap`; Russian "Wood Liquor" is `щелок`). The faults found most
often were an engine word taken in the wrong sense (a "dry" oil translated as "without water") and Minecraft's own word for a
thing left in English. A term in the glossary makes the checks insist on it, so adding one can make shipped lines fail: run
`--keys` over the lines it names.

## Not built yet

- Hindi (`languages.json` marks it as not machine translated), the review by native speakers, and the
  per-language smoke pass that screenshots text for overflow. The roadmap (`docs/ROADMAP-3.0.md`, "Translations: the baseline") has the plan.
- Credits for contributors, and a way to take a sheet back in (`--export` goes out only; for now someone pastes the lines into
  `human.json`).
- Text built in code (the gasket tier name, the blueprint's messages, the "Chief Engineer" name) is not translatable yet.
- The Azure adapter has not been run against the live service: its request and answer are tested against a recorded shape only.
- The `llm` adapter has had small live runs only: 75 lines of each pilot on `qwen2.5:7b`, then 18 hard lines on three models (above).
  With `qwen3:8b`, the glossary and the context, the hard lines came out right in both pilots, with one Russian line refused and left in
  English. Advancement puns are still translated word for word, and none of the output has been read by a native speaker.
