"""Tests of tools/handmade.py, and that every asset generator goes through it.

    python -m unittest discover -s tools -p "test_*.py"
"""
import io
import json
import os
import tempfile
import unittest
from contextlib import redirect_stdout

import handmade
from models import core

# Every script that writes models or textures into the mod. A new one belongs here.
WRITERS = ("models/core.py", "models/casing.py", "derive_cased_models.py", "derive_cog_casing.py",
           "generate_textures.py", "generate_wear_textures.py", "generate_apex_seal_texture.py")

ASSETS = handmade.ASSETS


class Handmade(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = folder.name

    def file(self, name, content):
        path = os.path.join(self.folder, name)
        with open(path, "w", encoding="utf-8") as fh:
            fh.write(content)
        return path

    def quietly(self, call, *args):
        with redirect_stdout(io.StringIO()):
            return call(*args)

    def test_comments_and_blank_lines_are_not_entries(self):
        path = self.file("list.txt", "# a comment\n\nmodels/block/a.json  # why\n  textures/b.png\n")
        self.assertEqual(["models/block/a.json", "textures/b.png"], handmade.patterns(path))

    def test_an_entry_matches_the_whole_path_only(self):
        entries = ["models/block/piston/block.json"]
        self.assertTrue(handmade.listed(ASSETS + "models/block/piston/block.json", entries))
        self.assertTrue(handmade.listed((ASSETS + "models/block/piston/block.json").replace("/", "\\"), entries))
        self.assertFalse(handmade.listed(ASSETS + "models/block/piston/block.json.bak", entries))
        self.assertFalse(handmade.listed(ASSETS + "models/block/forged_piston/block.json", entries))

    def test_a_star_covers_a_folder_and_a_dot_is_only_a_dot(self):
        self.assertTrue(handmade.listed(ASSETS + "models/block/turbo/a/b.json", ["models/block/turbo/*"]))
        self.assertFalse(handmade.listed(ASSETS + "models/block/turbo_port/b.json", ["models/block/turbo/*"]))
        self.assertFalse(handmade.listed(ASSETS + "textures/aXpng", ["textures/a.png"]))

    def test_a_listed_file_may_not_be_written(self):
        self.assertFalse(self.quietly(handmade.may_write, ASSETS + "models/block/x.json", ["models/block/x.json"]))
        self.assertTrue(handmade.may_write(ASSETS + "models/block/y.json", ["models/block/x.json"]))

    def test_an_unlisted_blockbench_export_stops_the_run(self):
        path = self.file("x.json", json.dumps({"credit": "Made with Blockbench", "elements": []}))
        with self.assertRaises(SystemExit):
            handmade.may_write(path, [])
        self.assertTrue(handmade.may_write(self.file("y.json", '{"elements": []}'), []))

    def test_the_model_writers_leave_a_listed_file_alone(self):
        saved = core.OUT, handmade.LIST
        self.addCleanup(lambda: (setattr(core, "OUT", saved[0]), setattr(handmade, "LIST", saved[1])))
        core.OUT = os.path.join(self.folder, ASSETS, "models/block").replace("\\", "/")
        handmade.LIST = self.file("list.txt", "models/block/mine*\n")
        os.makedirs(core.OUT)
        writers = (("mine", lambda name: core.write(name, {}, [])),
                   ("mine_composite", lambda name: core.write_composite(name, {}, {})),
                   ("mine_item", lambda name: core.write_item(name, "x")),
                   ("mine_child", lambda name: core.write_child(name, "x", {})))
        for name, call in writers:
            path = os.path.join(core.OUT, name + ".json")
            with open(path, "w") as fh:
                fh.write("by hand")
            self.quietly(call, name)
            with open(path) as fh:
                self.assertEqual("by hand", fh.read(), name)
        self.quietly(core.write, "theirs", {}, [])
        self.assertTrue(os.path.isfile(os.path.join(core.OUT, "theirs.json")))

    def test_every_generator_asks_before_writing(self):
        for name in WRITERS:
            with open(os.path.join(handmade.TOOLS, name), encoding="utf-8") as fh:
                source = fh.read()
            writes = source.count('open(path, "wb")') + source.count('open(full, "wb")') + source.count('"w", newline')
            self.assertGreater(writes, 0, name)
            self.assertGreaterEqual(source.count("may_write("), writes, name)


if __name__ == "__main__":
    unittest.main()
