"""Tests of gen_container.py: cd android/tools && python3 -m unittest"""
import os
import tempfile
import unittest

from gen_container import build_order, parse, read_repositories, render

REPOSITORIES = {
    "CartRepository.kt": "class CartRepository(\n    deps: RepositoryDeps,\n"
                         "    private val delivery: DeliveryRepository,\n) : BaseRepository(deps) {\n}\n",
    "DeliveryRepository.kt": "class DeliveryRepository(deps: RepositoryDeps) : BaseRepository(deps) {\n}\n",
    "PagedList.kt": "class PagedList<T>",
}


class GenContainerTest(unittest.TestCase):

    def test_the_container_has_every_repository_after_the_ones_it_takes(self):
        with tempfile.TemporaryDirectory() as d:
            for name, text in REPOSITORIES.items():
                with open(os.path.join(d, name), "w", encoding="utf-8") as f:
                    f.write(text)
            container = render(read_repositories(d))
        self.assertIn("    @JvmField val deliveryRepository = DeliveryRepository(deps)\n"
                      "    @JvmField val cartRepository = CartRepository(deps, deliveryRepository)\n", container)
        self.assertIn("import id.laukpauk.data.repository.CartRepository\n", container)
        self.assertNotIn("PagedList", container)

    def test_forms_of_a_constructor(self):
        for text in (
            "class ARepository(deps: RepositoryDeps, b: BRepository) : BaseRepository(deps)",
            "open class ARepository(deps: RepositoryDeps, private val b: BRepository): BaseRepository(deps) {}",
            "class ARepository constructor(deps: RepositoryDeps, internal val b : BRepository) : BaseRepository(deps)",
            "/** class ARepository(x: Y) */\nclass ARepository(\n    deps: RepositoryDeps, // (shared)\n"
            "    /* the b, of course */ private val b: BRepository,\n)\n    : BaseRepository(deps)",
        ):
            self.assertEqual(["BRepository"], parse("ARepository.kt", text), text)

    def test_helpers_are_left_out(self):
        self.assertIsNone(parse("BaseRepository.kt", "abstract class BaseRepository(deps: RepositoryDeps)"))
        self.assertIsNone(parse("PagedList.kt", "class PagedList<T>"))
        self.assertIsNone(parse("RepositoryDeps.kt", "class RepositoryDeps"))

    def test_a_repository_that_cannot_be_read_is_an_error(self):
        for name, text in {
            "ARepository.kt": "class ARepository : BaseRepository {\n    constructor(deps: RepositoryDeps) : super(deps)\n}",
            "BRepository.kt": "class BRepository(other: CRepository, deps: RepositoryDeps) : BaseRepository(deps)",
            "CRepository.kt": "internal class CRepository(deps: RepositoryDeps) : BaseRepository(deps)",
            "DRepository.java": "class DRepository(deps: RepositoryDeps) : BaseRepository(deps)",
        }.items():
            with self.assertRaises(SystemExit, msg=name):
                parse(name, text)

    def test_cycles_and_unknown_dependencies_are_errors(self):
        with self.assertRaises(SystemExit):
            build_order({"ARepository": ["BRepository"], "BRepository": ["ARepository"]})
        with self.assertRaises(SystemExit):
            build_order({"ARepository": ["Prefs"]})


if __name__ == "__main__":
    unittest.main()
