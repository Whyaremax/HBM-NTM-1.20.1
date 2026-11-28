import unittest

from normalize_missing_obj_uv import MODELS, ROOT, normalize, validate


class ObjUvNormalizationTest(unittest.TestCase):
    def test_normalization_preserves_geometry_normals_and_face_order(self):
        before = "v 0 0 0\nv 1 0 0\nv 0 1 0\nvt 0.5 0.5\nvn 0 0 1\nf 1//1 2//1 3//1\nf 1/1/1 2/1/1 3/1/1\n"
        fixed, count = normalize(before)
        self.assertEqual(count, 3)
        self.assertIn("f 1/2/1 2/3/1 3/4/1", fixed)
        self.assertIn("f 1/1/1 2/1/1 3/1/1", fixed)
        self.assertTrue(fixed.startswith(before.split("f ")[0]))
        validate(fixed)
        self.assertEqual(normalize(fixed), (fixed, 0))

    def test_bad_or_absent_indices_are_rejected(self):
        with self.assertRaises(ValueError):
            validate("v 0 0 0\nvt 0 0\nvn 0 1 0\nf 1//1 1//1 1//1\n")
        with self.assertRaises(ValueError):
            validate("v 0 0 0\nvt 0 0\nvn 0 1 0\nf 1/2/1 1/1/1 1/1/1\n")

    def test_actual_repaired_models_have_explicit_valid_indices(self):
        for model in MODELS:
            text = (ROOT / model).read_text(encoding="utf-8")
            validate(text)
            self.assertEqual(normalize(text), (text, 0))


if __name__ == "__main__":
    unittest.main()
