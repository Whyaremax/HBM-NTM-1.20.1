"""Regression for raw recipes/tags overwriting the generated release pack."""
import io
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile

from validate_release_jar import validate_generated_authority


class ReleaseResourcePriorityTests(unittest.TestCase):
    def verify(self, content, expected):
        with tempfile.TemporaryDirectory() as directory:
            generated = Path(directory)
            source = generated / "data/forge/tags/items/wires_fine/lead.json"
            source.parent.mkdir(parents=True)
            source.write_text('{"values":["#forge:wires/lead"]}', encoding="utf-8")
            stream = io.BytesIO()
            with ZipFile(stream, "w") as archive:
                if content is not None:
                    archive.writestr(source.relative_to(generated).as_posix(), content)
            with ZipFile(stream) as archive:
                if expected:
                    self.assertEqual(validate_generated_authority(archive, generated), 1)
                else:
                    with self.assertRaisesRegex(SystemExit, "differs from generated authority"):
                        validate_generated_authority(archive, generated)

    def test_exact_generated_bytes_are_accepted(self):
        self.verify('{"values":["#forge:wires/lead"]}', True)

    def test_obsolete_carbon_as_lead_tag_is_rejected(self):
        self.verify('{"values":["hbm_m:wire_carbon"]}', False)

    def test_missing_generated_entry_is_rejected(self):
        self.verify(None, False)

    def test_missing_authority_cannot_silently_skip_validation(self):
        stream = io.BytesIO()
        with ZipFile(stream, "w"):
            pass
        with tempfile.TemporaryDirectory() as directory, ZipFile(stream) as archive:
            with self.assertRaisesRegex(SystemExit, "authority is missing"):
                validate_generated_authority(archive, Path(directory) / "absent")


if __name__ == "__main__":
    unittest.main()
