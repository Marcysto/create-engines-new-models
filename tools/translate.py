"""Translate the mod's new and changed text. See docs/TRANSLATING.md.

    python tools/translate.py --dry-run               what would be sent, and how many characters
    python tools/translate.py                         translate what is missing or stale in every machine language
    python tools/translate.py --lang zh_cn --fake     a free trial with the fake translator
    python tools/translate.py --keys 'create_engines.goggles.dyno.*' --lang ru_ru    redo only those lines
    python tools/translate.py --build                 rebuild the shipped files from the sources; no translator, no cost
    python tools/translate.py --check [--strict]      the offline check the release gate and CI run
    python tools/translate.py --audit export --lang zh_cn    batches for Claude to audit; then --audit ingest, apply, report
    python tools/translate.py --export zh_cn          a sheet of key, English and translation to fix in a spreadsheet

Never part of the Gradle build. The default engine asks a model server you run (Ollama): set CE_LLM_MODEL, and optionally
CE_LLM_URL and CE_LLM_KEY. --engine azure reads AZURE_TRANSLATOR_KEY and AZURE_TRANSLATOR_REGION."""
import argparse
import sys

from i18n.runner import run


def parse(argv):
    p = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    p.add_argument('--lang', help='comma separated codes (default: every language the table marks as machine translated)')
    p.add_argument('--dry-run', action='store_true', help='count what would be sent; send and write nothing')
    p.add_argument('--engine', choices=('llm', 'azure', 'fake'),
                   help='llm (default; Ollama or any OpenAI-compatible server, free), azure, or fake; or set CE_TRANSLATOR')
    p.add_argument('--fake', action='store_true', help='same as --engine fake: nothing sent, nothing paid')
    p.add_argument('--keys', help='comma separated key patterns to translate again, e.g. create_engines.goggles.dyno.*')
    p.add_argument('--retry', action='store_true', help='translate lines again that failed the checks')
    p.add_argument('--full', action='store_true', help='translate everything again (needs --confirm-chars)')
    p.add_argument('--confirm-chars', type=int, default=-1, help='the character count --full printed, to go ahead')
    p.add_argument('--build', action='store_true', help='rebuild the shipped files from the sources only')
    p.add_argument('--check', action='store_true', help='check the committed files; send nothing')
    p.add_argument('--strict', action='store_true', help='with --check: anything not up to date is a problem (the release gate)')
    p.add_argument('--adopt', action='store_true',
                   help='keep lines typed straight into a shipped lang file as your own (in human.json), then rebuild it')
    p.add_argument('--vocabulary', action='store_true',
                   help="read Create's own names for shared terms from its jar into translations/<code>/create_terms.json")
    p.add_argument('--audit', choices=('export', 'ingest', 'learn', 'apply', 'report'),
                   help='check the translations with a second reader (Claude): export batches, ingest its verdict files, apply '
                        'its fixes, or report where the audit stands; see docs/TRANSLATING.md')
    p.add_argument('--audit-files', nargs='*', default=[], help='with --audit ingest or learn: the verdict files to read')
    p.add_argument('--audit-size', type=int, default=60, help='with --audit export: lines per batch (default 60)')
    p.add_argument('--audit-severity', default='minor,major,critical', help='with --audit apply: which findings to apply')
    p.add_argument('--audit-by', default='', help='with --audit ingest: the name of the reader, recorded with each verdict')
    p.add_argument('--badges', metavar='DIR', help='write each language\'s progress badge (<code>.json) and page (<code>.md) into DIR; CI publishes them')
    p.add_argument('--export', metavar='LANG', help='print a tab separated sheet for one language')
    return p.parse_args(argv)


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')
    sys.exit(run(parse(sys.argv[1:])))
