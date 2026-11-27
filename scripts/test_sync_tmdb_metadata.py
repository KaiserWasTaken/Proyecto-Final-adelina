import unittest
from unittest.mock import patch
from urllib.error import HTTPError

from sync_tmdb_metadata import sync


class SyncMetadataTests(unittest.TestCase):
    def test_paginates_and_refreshes_only_linked_titles(self):
        pages = [
            {"content": [{"tmdbMediaType": "movie", "tmdbId": 11},
                         {"tmdbMediaType": None, "tmdbId": None}], "totalPages": 2},
            {"content": [{"tmdbMediaType": "tv", "tmdbId": 22}], "totalPages": 2},
        ]
        with patch("sync_tmdb_metadata.request", side_effect=[pages[0], None, pages[1], None]) as request:
            processed, failed = sync("https://example.test", "token")

        self.assertEqual((processed, failed), (2, []))
        paths = [call.args[1] for call in request.call_args_list]
        self.assertEqual(paths, [
            "/api/titles?page=0&size=100&sort=id,asc",
            "/api/tmdb/movie/11/metadata",
            "/api/titles?page=1&size=100&sort=id,asc",
            "/api/tmdb/tv/22/metadata",
        ])

    def test_reports_failed_titles_and_continues(self):
        page = {"content": [{"tmdbMediaType": "movie", "tmdbId": 11},
                            {"tmdbMediaType": "tv", "tmdbId": 22}], "totalPages": 1}
        failure = HTTPError("", 503, "unavailable", {}, None)
        with patch("sync_tmdb_metadata.request", side_effect=[page, failure, None]):
            processed, failed = sync("https://example.test", "token")
        self.assertEqual(processed, 1)
        self.assertEqual(failed, [("movie", 11, 503)])


if __name__ == "__main__":
    unittest.main()
