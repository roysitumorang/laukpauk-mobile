"""Tests of gen_container.py: cd android/tools && python3 -m unittest"""
import os
import tempfile
import unittest

from gen_container import build_order, parse, read_repositories, render

JAVA = {
    "DeliveryRepository": "public class DeliveryRepository extends BaseRepository {\n"
                          "    public DeliveryRepository(RepositoryDeps deps) { super(deps); }\n}\n",
    "CartRepository": "public class CartRepository extends BaseRepository {\n"
                      "    public CartRepository(RepositoryDeps deps, DeliveryRepository delivery) {\n"
                      "        super(deps);\n    }\n}\n",
}
KOTLIN = {
    "DeliveryRepository": "class DeliveryRepository(deps: RepositoryDeps) : BaseRepository(deps) {\n}\n",
    "CartRepository": "class CartRepository(\n    deps: RepositoryDeps,\n"
                      "    private val delivery: DeliveryRepository,\n) : BaseRepository(deps) {\n}\n",
}


class GenContainerTest(unittest.TestCase):

    def container(self, files):
        with tempfile.TemporaryDirectory() as d:
            for name, text in files.items():
                with open(os.path.join(d, name), "w", encoding="utf-8") as f:
                    f.write(text)
            return render(read_repositories(d))

    def test_java_kotlin_and_a_mix_give_the_same_container(self):
        java = self.container({c + ".java": t for c, t in JAVA.items()})
        self.assertIn("this.cartRepository = new CartRepository(repositoryDeps, this.deliveryRepository);", java)
        self.assertEqual(java, self.container({c + ".kt": t for c, t in KOTLIN.items()}))
        self.assertEqual(java, self.container({"CartRepository.kt": KOTLIN["CartRepository"],
                                               "DeliveryRepository.java": JAVA["DeliveryRepository"]}))
        self.assertEqual(java, self.container({"CartRepository.java": JAVA["CartRepository"],
                                               "DeliveryRepository.kt": KOTLIN["DeliveryRepository"]}))

    def test_kotlin_forms(self):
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
        self.assertIsNone(parse("RepositoryDeps.java", "public final class RepositoryDeps {}"))

    def test_a_repository_that_cannot_be_read_is_an_error(self):
        for name, text in {
            "ARepository.kt": "class ARepository : BaseRepository {\n    constructor(deps: RepositoryDeps) : super(deps)\n}",
            "BRepository.kt": "class BRepository(other: CRepository, deps: RepositoryDeps) : BaseRepository(deps)",
            "CRepository.kt": "internal class CRepository(deps: RepositoryDeps) : BaseRepository(deps)",
            "DRepository.java": "class DRepository extends BaseRepository { DRepository(RepositoryDeps deps) {} }",
        }.items():
            with self.assertRaises(SystemExit, msg=name):
                parse(name, text)

    def test_the_same_repository_in_both_languages_is_an_error(self):
        with self.assertRaises(SystemExit):
            self.container({"DeliveryRepository.java": JAVA["DeliveryRepository"],
                            "DeliveryRepository.kt": KOTLIN["DeliveryRepository"]})

    def test_cycles_and_unknown_dependencies_are_errors(self):
        with self.assertRaises(SystemExit):
            build_order({"ARepository": ["BRepository"], "BRepository": ["ARepository"]})
        with self.assertRaises(SystemExit):
            build_order({"ARepository": ["Prefs"]})


if __name__ == "__main__":
    unittest.main()
