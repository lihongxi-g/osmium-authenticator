"""Guard the Arabic resource catalog against partial translations and format drift."""
from collections import Counter
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
FORMAT = re.compile(r"%(?:%|\d+\$[+\-]?[ds])")
ISOLATE = re.compile(r"\\u206[6789]", re.IGNORECASE)


def catalog(folder):
    return [(node.attrib["name"], node.text or "")
            for node in ET.parse(RES / folder / "strings.xml").getroot()]


class ArabicLocalizationTest(unittest.TestCase):
    def test_every_app_language_can_name_arabic(self):
        with self.subTest(locale="values-ar"):
            self.assertTrue((RES / "values-ar/strings.xml").is_file(), "missing Arabic catalog")
        for file in sorted(RES.glob("values*/strings.xml")):
            with self.subTest(locale=file.parent.name):
                self.assertEqual(dict(catalog(file.parent.name)).get("lang_ar"), "العربية")

    def test_arabic_strings_are_complete_and_can_format_the_same_arguments(self):
        source = dict(catalog("values"))
        self.assertTrue((RES / "values-ar/strings.xml").is_file(), "missing Arabic catalog")
        entries = catalog("values-ar")
        arabic = dict(entries)
        self.assertEqual(len(entries), len(arabic), "duplicate resource names")
        self.assertEqual(source.keys(), arabic.keys())
        for key, value in arabic.items():
            with self.subTest(key=key):
                self.assertTrue(value.strip(), "empty translation")
                self.assertEqual(Counter(FORMAT.findall(source[key])), Counter(FORMAT.findall(value)))
                self.assertEqual(
                    source[key].count(r"\n") + source[key].count("\n"),
                    value.count(r"\n") + value.count("\n"),
                    "changed line breaks",
                )
                self.assertNotRegex(value, r"(?<!\\)['\"]", "unescaped Android string quote")
                depth = 0
                for marker in ISOLATE.findall(value):
                    depth += -1 if marker.endswith("9") else 1
                    self.assertGreaterEqual(depth, 0, "unmatched end of bidi isolate")
                self.assertEqual(depth, 0, "unclosed bidi isolate")


if __name__ == "__main__":
    unittest.main()
