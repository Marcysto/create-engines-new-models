"""Create's own wording for the things this mod names too: Cogwheel, Shaft, Flywheel, Engineer's Goggles.

A model that has not seen Create's translation picks its own word and the mod then disagrees with the mod it extends. Create ships
its names in many languages inside its jar, so the harness reads them there, keeps the ones that appear in this mod's English, and
saves them as translations/<code>/create_terms.json, committed, so nobody else needs the jar. They are a hint to the translator,
not a rule the checks enforce, since a word changes form with its sentence (hard rules are in translations/glossary.json)."""
import json
import re
import zipfile

from .layout import read_english, read_json, write_json
from .placeholders import term_pattern

PREFIXES = ('block.', 'item.', 'fluid_type.')
MAX_WORDS = 4


def create_jar():
    """The Create jar this mod builds against (the version in gradle.properties), found the way tools/ce_lib.py does."""
    import ce_lib
    version = ce_lib.properties()['create_version']
    for jar in ce_lib.jars('create-'):
        if version in jar.replace('\\', '/').split('/'):
            return jar
    raise FileNotFoundError('the Create %s jar is not in the Gradle cache: run a Gradle build once' % version)


def terms_in(archive, code, english_blob):
    """term -> Create's translation, for the short names of Create's blocks, items and fluids that this mod's English mentions.
    None when Create has no such language."""
    try:
        theirs = json.loads(archive.read('assets/create/lang/%s.json' % code))
    except KeyError:
        return None
    ours = json.loads(archive.read('assets/create/lang/en_us.json'))
    found = {}
    for key, term in ours.items():
        translated = theirs.get(key)
        if (key.startswith(PREFIXES) and key.count('.') == 2 and translated and translated.strip()
                and 0 < len(term.split()) <= MAX_WORDS and re.search(term_pattern(term), english_blob, re.IGNORECASE)):
            found[term] = translated.strip()
    return dict(sorted(found.items()))


def refresh(layout, codes, out):
    """Write translations/<code>/create_terms.json for each code from Create's jar. Returns the exit code."""
    try:
        jar = create_jar()
    except (FileNotFoundError, ImportError, SystemExit) as e:
        print('Cannot read Create: %s' % e, file=out)
        return 2
    blob = '\n'.join(read_english(layout).values())
    with zipfile.ZipFile(jar) as archive:
        for code in codes:
            found = terms_in(archive, code, blob)
            if found is None:
                print('%s: Create has no translation in this language; no terms.' % code, file=out)
            else:
                write_json(layout.translations / code / 'create_terms.json', found)
                print('%s: %d term(s) from Create.' % (code, len(found)), file=out)
    return 0
