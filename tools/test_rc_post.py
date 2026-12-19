"""Checks of rc_post.py that need no network or build: python tools/test_rc_post.py"""
import json
import unittest

import rc_post


def message(i, *names):
    return {'id': str(i), 'attachments': [{'filename': n} for n in names]}


class RcPostTest(unittest.TestCase):
    def posts(self):
        return rc_post.rc_posts([
            message(3, 'create_engines-2.9.0-rc.1_neoforge-1.21.1.jar', 'create_engines-2.9.0-rc.1_forge-1.20.1.jar'),
            message(1, 'create_engines-2.8.0-rc.1-1.21.1.jar'),
            message(2),
        ])

    def test_each_message_counts_once_oldest_first(self):
        self.assertEqual([(v, rc) for v, rc, _ in self.posts()], [('2.8.0', 1), ('2.9.0', 1)])

    def test_the_number_counts_up_per_version(self):
        self.assertEqual(rc_post.next_rc(self.posts(), '2.9.0'), 2)
        self.assertEqual(rc_post.next_rc(self.posts(), '2.10.0'), 1)

    def test_built_names_are_read_back(self):
        name = rc_post.jar_name('2.10.0', 12, 'forge', '1.20.1')
        self.assertEqual(rc_post.rc_posts([message(1, name)])[0][:2], ('2.10.0', 12))

    def test_the_commit_footer_is_read_back(self):
        content = rc_post.compose('2.10.0-rc.1', '2.9.0-rc.3', '- a thing\n', 'abc12345')
        self.assertIn('2.10.0-rc.1', content)
        self.assertIn('new since 2.9.0-rc.3:\n- a thing', content)
        self.assertEqual(rc_post.FOOTER.search(content).group(1), 'abc12345')
        self.assertIn(f'<@&{rc_post.ROLE}>', content)
        self.assertIn(f'<#{rc_post.INFO}>', content)

    def test_notes_must_be_bullets(self):
        rc_post.check_notes('- one\n- two\n')
        for bad in ('', 'new stuff:\n- one'):
            with self.assertRaises(SystemExit):
                rc_post.check_notes(bad)

    def test_only_the_qa_role_can_be_pinged(self):
        body, content_type = rc_post.multipart('@everyone', [('a.jar', b'\x00\xff')])
        payload = json.loads(body.split(b'\r\n\r\n')[1].split(b'\r\n--')[0])
        self.assertEqual(payload['allowed_mentions'], {'parse': [], 'roles': [rc_post.ROLE]})
        self.assertIn(b'\r\n\r\n\x00\xff\r\n', body)
        self.assertTrue(body.endswith(f'--{content_type.split("=")[1]}--\r\n'.encode()))


if __name__ == '__main__':
    unittest.main()
