"""The harness itself: find what each language lacks, translate it, check it, write the files. Nothing here is in the Gradle build."""
import dataclasses
import os
import sys
from pathlib import Path

from . import checks
from .languages import load_glossary, load_languages
from .handmade import adopt, advice, unclaimed
from .layout import Layout, read_english, read_json, write_json
from . import related
from .places import describe
from .resolve import State, resolve, restrict
from .translators import Ledger, TranslatorError, batches


class Outcome:
    def __init__(self):
        self.translated = 0
        self.repaired = 0         # lines that failed the checks, were sent back with the reason and then passed
        self.failed = {}          # key -> problems
        self.chars = 0
        self.stopped = ''         # why a run ended early, or ''


def load_state(layout, code):
    return State.load(read_json(layout.state(code), {}))


def plan(layout, language, english, glossary, force=(), retry=False):
    human = read_json(layout.human(language.code), {})
    r = resolve(english, human, load_state(layout, language.code), language, glossary, force, retry)
    return restrict(r, force) if force and '*' not in force else r


def save_state(layout, language, resolved):
    write_json(layout.state(language.code), resolved.state.dump())


def write_outputs(layout, language, resolved):
    """The shipped files: one per code, nothing at all when there is nothing to say."""
    for code in language.codes:
        path = layout.out(code)
        if resolved.out:
            write_json(path, resolved.out)
        elif path.exists():
            path.unlink()


REPAIRS = 2     # how many times a line that failed the checks is sent back with the reason


def known_names(english, out):
    """English name -> its translation, for this mod's blocks, items and fluids translated so far (a person's or the machine's)."""
    return {english[k]: v for k, v in out.items() if k in english and related.object_id(k)}


def context_of(key, english, by_segment):
    """What a translator that takes a hint is told about a line: where it is shown, and what the mod says about the thing."""
    about = related.explain(key, english, by_segment)
    return describe(key) + ('. The mod describes it elsewhere as: ' + about if about else '')


def repair_line(translator, key, english_text, result, problems, language, glossary, context=''):
    """(result, problems, repaired): the model is told what was wrong and asked again, a couple of times at most. Costs only the
    few lines that failed; a translator that cannot repair never gets here."""
    for _ in range(REPAIRS):
        try:
            result = translator.repair(english_text, result, problems, language, glossary, context)
        except TranslatorError:
            break
        problems = checks.check(key, english_text, result, language, glossary)
        if not problems:
            return result, [], 1
    return result, problems, 0


def repair_batch(translator, jobs, language, glossary):
    """jobs: dicts with key, english, result, problems, context; result and problems are updated. Every failed line of a batch
    goes back in one request per round (REPAIRS rounds at most) when the translator can do that, else one request each.
    Returns how many were fixed."""
    fixed = 0
    if not hasattr(translator, 'repair_many'):
        for j in jobs:
            j['result'], j['problems'], n = repair_line(translator, j['key'], j['english'], j['result'], j['problems'],
                                                       language, glossary, j['context'])
            fixed += n
        return fixed
    for _ in range(REPAIRS):
        pending = [j for j in jobs if j['problems']]
        if not pending:
            break
        try:
            answers = translator.repair_many([(j['english'], j['result'], j['problems'], j['context']) for j in pending],
                                             language, glossary)
        except TranslatorError:
            break
        for j, answer in zip(pending, answers):
            j['result'] = answer
            j['problems'] = checks.check(j['key'], j['english'], answer, language, glossary)
            fixed += not j['problems']
    return fixed


def translate_language(layout, language, english, glossary, translator, resolved, ledger):
    """Send what is missing, a batch at a time. The state is saved after every batch, so an interrupted run keeps its work."""
    done = Outcome()
    by_segment = related.index(english)
    # names first, so every later line can be told what its parts are called
    work = sorted(resolved.todo.items(), key=lambda item: not any(related.object_id(k) for k in resolved.todo_keys[item[0]]))
    for batch in batches(work, translator.max_items, translator.max_chars):
        glossary_now = dataclasses.replace(glossary, names=known_names(english, resolved.out))
        chars = sum(len(text) for _, text in batch)
        if translator.counts and chars > ledger.left:
            done.stopped = 'the month\'s allowance (%d of %d characters) would run out' % (ledger.used, ledger.limit)
            break
        try:
            results = translator.translate([text for _, text in batch], language, glossary_now,
                                           [context_of(resolved.todo_keys[h][0], english, by_segment) for h, _ in batch])
        except TranslatorError as e:
            done.stopped = str(e)
            break
        if translator.counts:
            ledger.add(chars)
        done.chars += chars
        jobs = [{'h': h, 'key': key, 'english': text, 'result': result, 'context': '',
                 'problems': checks.check(key, text, result, language, glossary)}
                for (h, text), result in zip(batch, results) for key in resolved.todo_keys[h]]
        if hasattr(translator, 'repair'):
            failed = [j for j in jobs if j['problems']]
            for j in failed:
                j['context'] = context_of(j['key'], english, by_segment)
            done.repaired += repair_batch(translator, failed, language, glossary_now)
        for j in jobs:
            if j['problems']:
                done.failed[j['key']] = j['problems']
                resolved.state.rejected[j['key']] = {'h': j['h'], 't': j['result'], 'why': j['problems']}
            else:
                resolved.state.entries[j['key']] = {'h': j['h'], 't': j['result']}
                resolved.state.rejected.pop(j['key'], None)
                resolved.out[j['key']] = j['result']
                done.translated += 1
        save_state(layout, language, resolved)
    return done


def check_all(layout, strict=False):
    """(problems, warnings) for every language, from the committed files alone. Offline, so the build and CI can run it."""
    english = read_english(layout)
    glossary = load_glossary(layout)
    problems, warnings = [], []
    for code, language in load_languages(layout).items():
        r = plan(layout, language, english, glossary)
        for key, why in sorted(r.bad_human.items()):
            problems.append('%s: translations/%s/human.json, %s: %s' % (code, code, key, '; '.join(why)))
        for key, entry in sorted(r.state.entries.items()):
            why = checks.check(key, english[key], entry['t'], language, glossary)
            if why:
                problems.append('%s: the machine text for %s: %s' % (code, key, '; '.join(why)))
        typed = unclaimed(layout, language, english)
        for key, text in sorted(typed.items()):
            why = checks.check(key, english[key], text, language, glossary)
            if why:
                problems.append('%s: %s.json, %s: %s' % (code, code, key, '; '.join(why)))
        if typed:
            (problems if strict else warnings).append(advice(code, len(typed)))
        for shipped in language.codes:
            have = read_json(layout.out(shipped), {})
            for key in sorted(k for k in have if k not in english):
                problems.append('%s: %s.json has %s, which the English does not' % (code, shipped, key))
            if have != (r.out if r.out else {}) and not typed:
                (problems if strict else warnings).append(
                    '%s: %s.json is out of date with its sources: run python tools/translate.py --build' % (code, shipped))
        gate = problems if strict else warnings
        if r.set_aside:
            gate.append('%s: %d person-made lines are set aside because the English under them changed: %s'
                        % (code, len(r.set_aside), _few(r.set_aside)))
        if r.orphans:
            gate.append('%s: human.json has keys the English no longer has: %s' % (code, _few(r.orphans)))
        if r.rejected:
            gate.append('%s: %d lines failed the checks and show English: %s' % (code, len(r.rejected), _few(r.rejected)))
        if r.stale:
            gate.append('%s: %d lines have a translation made from older English: %s' % (code, len(r.stale), _few(r.stale)))
        if r.missing and language.machine:
            gate.append('%s: %d lines are not translated yet: %s' % (code, len(r.missing), _few(r.missing)))
    from . import audit
    found, noted = audit.gate(layout, load_languages(layout), english, glossary, strict)
    return problems + found, warnings + noted


def _few(items, n=5):
    items = list(items)
    return ', '.join(items[:n]) + (' and %d more' % (len(items) - n) if len(items) > n else '')


def export_sheet(layout, code):
    """Tab separated: key, English, what ships now, and who made it. For translating or fixing in a spreadsheet."""
    english = read_english(layout)
    human = read_json(layout.human(code), {})
    state = load_state(layout, code)
    shipped = read_json(layout.out(code), {})
    rows = ['key\tEnglish\ttranslation\tmade by']
    for key, text in english.items():
        who = 'person' if human.get(key) == shipped.get(key) and key in human else ('machine' if key in shipped else '')
        rows.append('\t'.join([key, text.replace('\t', ' '), shipped.get(key, '').replace('\t', ' '), who]))
    return '\n'.join(rows) + '\n'


def run_audit(args, layout, languages, english, glossary, out):
    """--audit export | ingest | apply | report, for the machine languages (or --lang). Offline: no translator is called."""
    from . import audit
    import json
    wanted = [c for c in (args.lang.split(',') if args.lang else languages) if c and (args.lang or languages[c].machine)]
    unknown = [c for c in wanted if c not in languages]
    if unknown:
        print('Unknown language(s): %s' % ', '.join(unknown), file=out)
        return 2
    code_exit = 0
    for code in wanted:
        language = languages[code]
        if args.audit == 'export':
            paths = audit.export(layout, language, english, glossary, layout.audit_dir, args.audit_size, [p for p in (args.keys or '').split(',') if p])
            print('%s: %d batch file(s) in %s' % (code, len(paths), layout.audit_dir) if paths else '%s: nothing left to audit' % code, file=out)
        elif args.audit == 'ingest':
            total = 0
            for name in args.audit_files:
                path = Path(name)
                if not path.exists():
                    continue
                data = json.loads(path.read_text(encoding='utf-8'))
                if data.get('language') != code:
                    continue
                n, problems = audit.ingest(layout, language, english, glossary, data, args.audit_by)
                total += n
                for p in problems:
                    print('  %s: %s' % (path.name, p), file=out)
                    code_exit = 1
            print('%s: recorded %d verdict(s)' % (code, total), file=out)
        elif args.audit == 'apply':
            severities = tuple(s for s in args.audit_severity.split(',') if s)
            applied, skipped, r, record = audit.apply(layout, language, english, glossary, severities)
            if applied:
                save_state(layout, language, r)
                write_outputs(layout, language, r)
                write_json(layout.audit(code), record)
            print('%s: applied %d fix(es), left %d alone' % (code, len(applied), len(skipped)), file=out)
            for key, why in skipped.items():
                print('  %s: %s' % (key, why), file=out)
        elif args.audit == 'learn':
            from .learn import learn, failing
            lessons = []
            for name in args.audit_files:
                path = Path(name)
                data = json.loads(path.read_text(encoding='utf-8')) if path.exists() else {}
                if data.get('language') == code:
                    lessons += data.get('lessons', [])
            done, conflicts = learn(layout, code, lessons)
            print('%s: %d lesson(s) read, glossary gained: %s' % (code, len(lessons), '; '.join(done) or 'nothing'), file=out)
            for c in conflicts:
                print('  not changed: ' + c, file=out)
            if done:
                bad = failing(layout, language)
                if bad:
                    print('  %d shipped line(s) now fail the checks (audit or retranslate them): %s' % (len(bad), _few(bad)), file=out)
        else:
            c = audit.standing(layout, language, english, glossary)
            opened = {s: len(k) for s, k in c['open'].items()}
            print('%s: %d shipped lines: %d judged right, %d fixed, %d not yet audited; open findings %s'
                  % (code, c['shipped'], c['ok'], c['fixed'], c['unaudited'], opened), file=out)
    return code_exit


def make_translator(engine):
    from .llm import LlmTranslator
    from .translators import AzureTranslator, FakeTranslator
    makers = {'llm': LlmTranslator, 'azure': AzureTranslator, 'fake': FakeTranslator}
    if engine not in makers:
        raise TranslatorError('unknown translator %r: use one of %s' % (engine, ', '.join(makers)))
    return makers[engine]()


def run(args, layout=None, translator=None, out=sys.stdout):
    """args: the parsed command line (see tools/translate.py). Returns the exit code."""
    layout = layout or Layout()
    english = read_english(layout)
    if not english:
        print('No English found at %s: run ./gradlew runData first.' % layout.english, file=out)
        return 2
    languages = load_languages(layout)
    glossary = load_glossary(layout)

    if args.check:
        problems, warnings = check_all(layout, args.strict)
        for w in warnings:
            print('warning: ' + w, file=out)
        for p in problems:
            print('PROBLEM: ' + p, file=out)
        print('translations: %d problem(s), %d warning(s)' % (len(problems), len(warnings)), file=out)
        return 1 if problems else 0

    if getattr(args, 'audit', None):
        return run_audit(args, layout, languages, english, glossary, out)

    if getattr(args, 'badges', None):
        from .badges import make
        codes = make(layout, languages, english, args.badges)
        print('%d language badge(s) written to %s: %s' % (len(codes), args.badges, ', '.join(codes)), file=out)
        return 0

    if args.export:
        out.write(export_sheet(layout, args.export))
        return 0

    if args.vocabulary:
        from .vocabulary import refresh
        return refresh(layout, [c for c in (args.lang.split(',') if args.lang else languages) if c], out)

    wanted = [c for c in (args.lang.split(',') if args.lang else languages) if c]
    unknown = [c for c in wanted if c not in languages]
    if unknown:
        print('Unknown language(s): %s. Known: %s' % (', '.join(unknown), ', '.join(languages)), file=out)
        return 2
    if args.adopt:
        args.build = True       # adopting rebuilds the files with the lines in, and never asks a translator for anything
        for c in wanted:
            added, conflicts = adopt(layout, languages[c], english)
            if added:
                print('%s: kept %d line(s) from %s.json as your own in translations/%s/human.json' % (c, len(added), c, c), file=out)
            if conflicts:
                print('%s: %d line(s) differ from human.json, which was kept: %s' % (c, len(conflicts), _few(conflicts)), file=out)
    selected = [languages[c] for c in wanted if args.build or languages[c].machine]
    held = [(l, unclaimed(layout, l, english)) for l in selected]
    held = [(l, lines) for l, lines in held if lines]
    if held and not args.adopt:
        for language, lines in held:
            print(advice(language.code, len(lines)), file=out)
        return 4
    for c in wanted:
        if args.lang and not args.build and not languages[c].machine:
            print('%s is made by people only: nothing to translate (use --build to rebuild its file).' % c, file=out)
    force = ['*'] if args.full else [p for p in (args.keys or '').split(',') if p]

    plans = {l.code: plan(layout, l, english, glossary, force, args.retry) for l in selected}
    total = sum(p.chars for p in plans.values() if not args.build)
    for code, p in plans.items():
        print('%s: %d to translate (%d characters), %d stale, %d rejected, %d set aside, %d kept'
              % (code, len(p.todo), 0 if args.build else p.chars, len(p.stale), len(p.rejected), len(p.set_aside), len(p.out)),
              file=out)
        for key, why in sorted(p.bad_human.items()):
            print('  human.json %s: %s' % (key, '; '.join(why)), file=out)
    if args.dry_run:
        print('Dry run: nothing sent, nothing written. %d characters would be sent.' % total, file=out)
        return 0

    if args.full and args.confirm_chars != total:
        print('A full regeneration sends %d characters (a month allows about %d). It is never a routine step and waits for the '
              "author's yes. To go ahead run again with --confirm-chars %d." % (total, Ledger(layout.usage_file).limit, total),
              file=out)
        return 3

    exit_code = 0
    if not args.build and any(p.todo for p in plans.values()):
        if translator is None:
            try:
                translator = make_translator('fake' if args.fake else (args.engine or os.environ.get('CE_TRANSLATOR') or 'llm'))
            except TranslatorError as e:
                print(str(e), file=out)
                return 2
        ledger = Ledger(layout.usage_file)
        for language in selected:
            p = plans[language.code]
            if not p.todo:
                continue
            done = translate_language(layout, language, english, glossary, translator, p, ledger)
            print('%s: translated %d (%d after being sent back once or twice), %d failed the checks, %d characters sent'
                  % (language.code, done.translated, done.repaired, len(done.failed), done.chars), file=out)
            for key, why in sorted(done.failed.items()):
                print('  %s: %s' % (key, '; '.join(why)), file=out)
            if done.stopped:
                print('Stopped: %s. What was finished is kept; run again to continue.' % done.stopped, file=out)
                exit_code = 1
                write_outputs(layout, language, p)
                break
    for language in selected:
        p = plans[language.code]
        save_state(layout, language, p)
        write_outputs(layout, language, p)
    return exit_code
