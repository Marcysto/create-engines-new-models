"""Tests for the approve command of qa_roster.py (no network: Discord calls are replaced)."""
import unittest
from unittest import mock

import qa_roster as q

PROFILE = {"name": "its_n1ck or Nick", "aliases": []}


def member(uid, username, nick=None):
    return {"user": {"id": uid, "username": username, "global_name": None}, "nick": nick}


class FindMember(unittest.TestCase):
    def search(self, members):
        return mock.patch.object(q.df, "call", return_value=members)

    def test_an_explicit_id_skips_the_search(self):
        with mock.patch.object(q.df, "call", side_effect=AssertionError):
            self.assertEqual(q.find_member("t", "g", PROFILE, "42"), "42")

    def test_matches_either_side_of_a_name_or_nick_answer(self):
        with self.search([member("1", "its_n1ck"), member("2", "someone_else")]):
            self.assertEqual(q.find_member("t", "g", PROFILE, None), "1")

    def test_two_different_members_are_refused(self):
        with self.search([member("1", "its_n1ck"), member("2", "x", nick="Nick")]):
            with self.assertRaises(SystemExit):
                q.find_member("t", "g", PROFILE, None)

    def test_no_match_is_refused(self):
        with self.search([member("3", "unrelated")]):
            with self.assertRaises(SystemExit):
                q.find_member("t", "g", PROFILE, None)


class Role(unittest.TestCase):
    def test_configured_role_wins(self):
        self.assertEqual(q.qa_role("t", "g", {"qa_role": "9"}), "9")

    def test_role_found_by_name_must_be_unique(self):
        roles = [{"id": "1", "name": "QA"}, {"id": "2", "name": "Mod"}]
        with mock.patch.object(q.df, "call", return_value=roles):
            self.assertEqual(q.qa_role("t", "g", {}), "1")
        with mock.patch.object(q.df, "call", return_value=roles + [{"id": "3", "name": "qa"}]):
            with self.assertRaises(SystemExit):
                q.qa_role("t", "g", {})


class Welcome(unittest.TestCase):
    def test_default_text_mentions_the_member(self):
        self.assertIn("<@42>", q.welcome_text({}, "42"))

    def test_custom_text_replaces_the_placeholder(self):
        self.assertEqual(q.welcome_text({"qa_welcome_message": "hi {mention}!"}, "42"), "hi <@42>!")

    def test_custom_text_without_placeholder_still_pings(self):
        self.assertEqual(q.welcome_text({"qa_welcome_message": "welcome"}, "42"), "<@42> welcome")

    def test_post_pings_only_that_user(self):
        sent = {}

        def fake(req, timeout):
            sent["body"] = __import__("json").loads(req.data)
            return mock.MagicMock()
        with mock.patch.object(q.urllib.request, "urlopen", fake):
            self.assertIsNone(q.discord_post("t", "c", "hi <@42>", "42"))
        self.assertEqual(sent["body"]["allowed_mentions"], {"parse": [], "users": ["42"]})


if __name__ == "__main__":
    unittest.main()
