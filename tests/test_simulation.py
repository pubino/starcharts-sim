import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path
from typing import ClassVar

import numpy as np

from web.simulation import Sky, load, magnitude, project

ROOT = Path(__file__).resolve().parents[1]


class ChartTest(unittest.TestCase):
    sky: ClassVar[Sky]

    @classmethod
    def setUpClass(cls) -> None:
        cls.sky = load(str(ROOT / "StarCharts/data"))

    def test_original_catalog_and_all_chart_entries(self) -> None:
        self.assertEqual(len(self.sky.ids), 9097)
        self.assertEqual(len(self.sky.constellations), 89)
        self.assertEqual(len(self.sky.nebula_labels), 90)
        self.assertEqual(
            [len(layer) for layer in self.sky.milky], [44365, 9860, 3610, 943, 247]
        )
        for index, name in enumerate(self.sky.constellations):
            with self.subTest(chart=name):
                chart = self.sky.chart(index, 0.1, 15, False, False, False)
                self.assertEqual(chart["name"], name)
                self.assertGreater(chart["radius"], 0)
                self.assertGreater(len(chart["stars"]), 0)
        for line in ("CONSTLABEL.CLA", "catalog", "constb.cby"):
            self.assertEqual(
                (ROOT / "build/site/data" / line).read_bytes(),
                (ROOT / "StarCharts/data" / line).read_bytes(),
            )

    def test_projection_and_viewport_match_java(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(
                [
                    "javac",
                    "--release",
                    "25",
                    "-d",
                    directory,
                    ROOT / "StarCharts/Constellations3D.java",
                    *sorted((ROOT / "myutil").glob("*.java")),
                    ROOT / "tests/ChartReference.java",
                ],
                check=True,
                timeout=60,
            )
            for target, sun, factor in (
                ("Andromeda", 15, 0.1),
                ("Orion", 15, 0.1),
                ("Ursa Major", 80, -0.27),
            ):
                with self.subTest(target=target, sun=sun):
                    index = self.sky.constellations.index(target)
                    output = subprocess.check_output(
                        [
                            "java",
                            "-Djava.awt.headless=true",
                            "-cp",
                            os.pathsep.join((directory, str(ROOT))),
                            "StarCharts.ChartReference",
                            str(index),
                            str(sun),
                            str(factor),
                        ],
                        text=True,
                        timeout=30,
                    )
                    ref = json.loads(output.splitlines()[-1])
                    bbox = ref["bounds"]
                    chart = self.sky.chart(index, factor, sun, True, True, True)
                    cx, cy = chart["center"]
                    radius = chart["radius"]
                    np.testing.assert_allclose(
                        [cx - radius, cx + radius, cy - radius, cy + radius],
                        bbox,
                        atol=1e-11,
                        rtol=1e-11,
                    )
                    coords = project(
                        self.sky.star_positions, *self.sky.centers[index], sun
                    )
                    apparent = magnitude(self.sky.absolute_magnitude, coords[:, 3])
                    by_id = {row[0]: row[1:] for row in ref["stars"]}
                    indices = [
                        i for i, number in enumerate(self.sky.ids) if number in by_id
                    ]
                    expected = [by_id[self.sky.ids[i]] for i in indices]
                    actual = np.column_stack((coords[indices], apparent[indices]))
                    np.testing.assert_allclose(actual, expected, rtol=2e-10, atol=9e-9)
                    for row in chart["stars"]:
                        x, y, _, _, shift, _, number = row
                        rx, ry, _, parallax, _ = by_id[number]
                        np.testing.assert_allclose(
                            [x - shift, x + shift, y],
                            [rx - factor * parallax, rx + factor * parallax, ry],
                            atol=2e-11,
                            rtol=2e-11,
                        )

    def test_rejects_invalid_chart_and_distance(self) -> None:
        with self.assertRaisesRegex(ValueError, "constellation"):
            self.sky.render('{"chart":100}')
        with self.assertRaisesRegex(ValueError, "parsecs"):
            self.sky.render('{"chart":0,"stereo":0.1,"sun":-2}')
