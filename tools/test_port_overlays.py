"""Tests for port_overlays.py: python -m unittest discover -s tools -p "test_*.py" """
import os
import tempfile
import unittest

import port_overlays as p


class Drift(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = folder.name
        self.write('src/main/java/a/B.java', 'class B {}\n')
        self.write('forge1201/overlay/a/B.java', 'class B {}\n')
        self.write('forge1201/overlay/a/PortOnly.java', 'class PortOnly {}\n')

    def write(self, path, text):
        full = os.path.join(self.root, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, 'w', newline='') as f:
            f.write(text)

    def test_a_changed_main_file_is_stale_until_accepted(self):
        self.assertEqual(1, len(p.stale(self.root)))
        p.accept(['a/B.java'], self.root)
        self.assertEqual([], p.stale(self.root))
        self.write('src/main/java/a/B.java', 'class B {}\r\n')  # line endings alone are no change
        self.assertEqual([], p.stale(self.root))
        self.write('src/main/java/a/B.java', 'class B { int x; }\n')
        self.assertEqual(1, len(p.stale(self.root)))

    def test_a_deleted_main_file_is_reported_and_can_be_dropped(self):
        p.accept(['a/B.java'], self.root)
        os.remove(os.path.join(self.root, 'src/main/java/a/B.java'))
        self.assertEqual(1, len(p.stale(self.root)))
        p.accept(['a/B.java'], self.root)
        self.assertEqual([], p.stale(self.root))


class Checkout(unittest.TestCase):
    def test_every_hand_ported_file_matches_the_main_build(self):
        self.assertEqual([], p.stale(), 'carry the main file\'s change into forge1201/overlay/, then '
                                        'python tools/port_overlays.py --accept PATH')


if __name__ == '__main__':
    unittest.main()
