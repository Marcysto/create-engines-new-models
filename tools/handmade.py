"""Keeps the generators off hand-made assets.

Every script that writes a model or a texture asks may_write(path) first. tools/handmade.txt lists the files made by hand;
see docs/HANDMADE-MODELS.md.
"""
import json
import os
import re

TOOLS = os.path.dirname(os.path.abspath(__file__))
LIST = os.path.join(TOOLS, "handmade.txt")
ASSETS = "src/main/resources/assets/create_engines/"


def patterns(path=None):
    """The entries of the list: paths under ASSETS, where * stands for any run of characters, slashes included."""
    with open(path or LIST, encoding="utf-8-sig") as fh:
        lines = (line.split("#", 1)[0].strip() for line in fh)
        return [line for line in lines if line]


def relative(path):
    """path as the list writes it: forward slashes, from the mod's asset folder."""
    clean = os.path.normpath(path).replace("\\", "/")
    at = clean.find(ASSETS)
    return clean[at + len(ASSETS):] if at >= 0 else clean


def listed(path, entries=None):
    name = relative(path)
    return any(re.fullmatch(".*".join(re.escape(part) for part in entry.split("*")), name)
               for entry in (patterns() if entries is None else entries))


def from_blockbench(path):
    """Whether the file already there is a model Blockbench exported: it signs them with a "credit" key."""
    if not path.endswith(".json") or not os.path.isfile(path):
        return False
    try:
        with open(path, encoding="utf-8-sig") as fh:
            model = json.load(fh)
    except ValueError:
        return False
    return isinstance(model, dict) and "credit" in model


def may_write(path, entries=None):
    """False for a listed file, which stays as it is. Stops the run at an unlisted Blockbench export, which is someone's
    work that was not listed yet."""
    if listed(path, entries):
        print("kept (hand-made)", relative(path))
        return False
    if from_blockbench(path):
        raise SystemExit("%s was exported from Blockbench but is not listed in tools/handmade.txt. Add the line\n"
                         "    %s\nto keep it, or delete the file to have it generated again." % (path, relative(path)))
    return True
