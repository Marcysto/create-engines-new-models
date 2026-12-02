"""What a key is for, in words, so a translator that takes context can be told. Only ever sent as a hint; nothing depends on it."""
import re

PLACES = (
    (r'^create_engines\.ponder\..*\.header$', 'the title of an in-game tutorial scene (Ponder); keep it short'),
    (r'^create_engines\.ponder\.', 'a caption in an in-game tutorial scene (Ponder), shown beside an animation'),
    (r'^advancement\..*\.desc$', 'the description of an advancement'),
    (r'^advancement\.', 'the title of an advancement; keep it short'),
    (r'^(block|item|fluid)\.', 'the name of a block, item or fluid; keep it short'),
    (r'^tag\.', 'the name of an item or block tag'),
    (r'^create_engines\.goggles\.', 'a line of the Engineer\'s Goggles readout shown over an engine part'),
    (r'^create_engines\.tooltip\.', 'a line in an item tooltip'),
    (r'^create_engines\.(blueprint|message|tool)\.', 'a chat or action-bar message'),
    (r'^create_engines\.display', 'text on a Create Display Link board'),
)


def describe(key):
    for pattern, words in PLACES:
        if re.match(pattern, key):
            return words
    return 'text in the game'
