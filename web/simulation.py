"""Gnomonic projection and stereoscopic parallax from Constellations3D.java."""

import json
from collections.abc import Sequence
from math import cos, sin, tau
from pathlib import Path
from typing import Any, cast

import numpy as np
from numpy.typing import NDArray

Array = NDArray[np.float64]
Mask = NDArray[np.bool_]
INFINITY = 1_000_000.0
MILKY_RADIUS = 0.011
DATA_FILES = (
    "catalog",
    "notes",
    "CONSTLABEL.CLA",
    "DefaultConstL.cln",
    "constb.cby",
    "NebulaNames.txt",
    *(f"mw_sh{i}.dat" for i in range(1, 6)),
)


def angular_cartesian(ra: Array, dec: Array, distance: Array | float) -> Array:
    phi = tau * (90 - dec) / 360
    theta = tau * ra / 24
    horizontal = distance * np.sin(phi)
    return np.stack(
        (
            horizontal * np.cos(theta),
            horizontal * np.sin(theta),
            distance * np.cos(phi),
        ),
        axis=-1,
    )


def cartesian(rows: Sequence[tuple[float, float]], distance: float = INFINITY) -> Array:
    angles = np.asarray(rows)
    return angular_cartesian(angles[:, 0], angles[:, 1], distance)


def project(positions: Array, ra: float, dec: float, sun_distance: float) -> Array:
    ra, dec = tau * ra / 24, tau * dec / 360
    x, y, z = np.moveaxis(positions, -1, 0)
    with np.errstate(invalid="ignore", divide="ignore"):
        east = -sin(ra) * x + cos(ra) * y
        axial = cos(ra) * x + sin(ra) * y
        north = -sin(dec) * axial + cos(dec) * z
        depth = cos(dec) * axial + sin(dec) * z + sun_distance
        denominator = np.abs(depth)
        parallax = 1 / np.sqrt(east * east + north * north + depth * depth)
        return np.stack(
            (-east / denominator, north / denominator, np.sign(depth), parallax),
            axis=-1,
        )


def magnitude(absolute: Array, parallax: Array) -> Array:
    with np.errstate(invalid="ignore", divide="ignore"):
        return cast(Array, absolute + 5 * (np.log10(1 / parallax) - 1))


def arc(hours: str, minutes: str, seconds: str) -> float:
    return float(hours) + float(minutes) / 60 + float(seconds) / 3600


def observer_range(
    stars: Array,
    edges: Array,
    midpoint: Array,
    star_members: Mask,
    edge_members: Mask,
) -> float:
    extent = np.concatenate((stars[star_members, :2], edges[edge_members, :2]))
    if np.isinf(extent).any() or not len(extent):
        raise ValueError("The selected chart has a point on its projection horizon.")
    # The legacy viewport starts at [1, -1] and expands max before min.
    high = np.maximum(-1, np.max(np.where(np.isnan(extent), -np.inf, extent), axis=0))
    low = np.minimum(1, np.min(np.where(np.isnan(extent), np.inf, extent), axis=0))
    high += 0.1 * (high - low)
    low -= 0.1 * (high - low)
    half_range = float(max(*(high - midpoint[:2]), *(midpoint[:2] - low)))
    if half_range <= 0 or not np.isfinite(half_range):
        raise ValueError("The selected chart has no finite viewport.")
    return half_range


def near(points: Array, cx: float, cy: float, radius: float) -> Mask:
    return (
        (points[:, 2] > 0)
        & (np.abs(points[:, 0] - cx) < radius)
        & (np.abs(points[:, 1] - cy) < radius)
    )


def polyline(points: Array) -> list[list[float]]:
    return cast(list[list[float]], points[points[:, 2] > 0, :2].tolist())


class Sky:
    def __init__(self, files: dict[str, str]) -> None:
        # Bright Star Catalogue rows are indexed by their original HR number.
        stars: dict[int, tuple[float, float, float, float, str, str]] = {}
        for line in files["catalog"].splitlines():
            declination = arc(line[84:86], line[86:88], line[88:90])
            stars[int(line[:4])] = (
                arc(line[75:77], line[77:79], line[79:83]),
                -declination if line[83] == "-" else declination,
                float(line[102:107]),
                float(line[162:166].strip() or "0.00001"),
                line[129:130].strip(),
                line[11:14].strip().upper(),
            )
        stars[0] = (0, 0, -26.7, 1 / 4.85e-6, "G", "")
        names = {0: "SUN", 7417: "ALBERIO"}
        for line in files["notes"].splitlines():
            if line[6:9] == "1N:":
                number = int(line[1:5])
                if number in stars and number != 7417:
                    names[number] = line[12:].split(";", 1)[0]
        self.ids = sorted(stars)
        self.star_names = [names.get(number, "") for number in self.ids]
        rows = [stars[number] for number in self.ids]
        observations = np.asarray([row[:4] for row in rows], dtype=np.float64)
        with np.errstate(divide="ignore", invalid="ignore"):
            distance = 1 / observations[:, 3]
            self.star_positions = angular_cartesian(
                observations[:, 0], observations[:, 1], distance
            )
            self.observed_magnitude = observations[:, 2].copy()
            # The Java Sun record keeps its default origmag of zero.
            self.observed_magnitude[0] = 0
            self.absolute_magnitude = observations[:, 2] - 5 * (np.log10(distance) - 1)
        self.spectra = [row[4] for row in rows]
        self.star_codes = np.asarray([row[5] for row in rows])

        self.centers: list[tuple[float, float]] = []
        self.constellations: list[str] = []
        for line in files["CONSTLABEL.CLA"].splitlines():
            self.centers.append((float(line[:6]), float(line[9:16])))
            self.constellations.append(line[25:].strip())
        self.label_positions = cartesian(self.centers)
        self.edge_codes: list[str] = []
        edge_coords = []
        for line in files["constb.cby"].splitlines():
            edge_coords.append((float(line[:10]), float(line[11:22])))
            self.edge_codes.append(line[23:27].strip())
        self.chart_codes = [
            code
            for i, code in enumerate(self.edge_codes)
            if not i or code != self.edge_codes[i - 1]
        ]
        self.edges = cartesian(edge_coords)
        self.edge_members = np.asarray(self.edge_codes)

        line_points: list[tuple[float, float]] = []
        for line in files["DefaultConstL.cln"].splitlines():
            line_points.extend(
                (
                    (float(line[:8]), float(line[9:17])),
                    (float(line[18:26]), float(line[27:35])),
                )
            )
        self.lines = cartesian(line_points).reshape(-1, 2, 3)

        nebula_points = []
        self.nebula_labels = []
        for line in files["NebulaNames.txt"].splitlines():
            nebula_points.append((float(line[:11]), float(line[14:26])))
            self.nebula_labels.append(
                (line[38:].strip(), line[29:32].strip(), line[35])
            )
        self.nebula = cartesian(nebula_points)

        self.milky = []
        for i in range(1, 6):
            positions = []
            for line in files[f"mw_sh{i}.dat"].splitlines():
                declination = arc(line[7:9], line[9:11], line[11:13])
                positions.append(
                    (
                        arc(line[:2], line[2:4], line[4:6]),
                        -declination if line[6] == "-" else declination,
                    )
                )
            self.milky.append(cartesian(positions))

        tilt = 17 + 2 / 60 + 37.7 / 3600
        ecliptic = [(3, tilt), (9, tilt), (15, -tilt), (21, -tilt), (3, tilt)]
        self.ecliptic = cartesian(ecliptic)
        self.grid = [
            cartesian([(2 * line, -75 + (150.0 * i) / 499) for i in range(500)])
            for line in range(12)
        ] + [
            cartesian([((24.0 * i) / 499, -75 + 15 * line) for i in range(500)])
            for line in range(11)
        ]

    def chart(
        self,
        chart: int,
        stereo: float,
        distance: float,
        lines: bool,
        nebulae: bool,
        milky: bool,
    ) -> dict[str, Any]:
        ra, dec = self.centers[chart]
        stars = project(self.star_positions, ra, dec, distance)
        edge = project(self.edges, ra, dec, distance)
        labels = project(self.label_positions, ra, dec, distance)
        center = labels[chart]
        cx, cy = center[:2]
        code = self.chart_codes[chart]
        radius = observer_range(
            stars, edge, center, self.star_codes == code, self.edge_members == code
        )
        apparent = magnitude(self.absolute_magnitude, stars[:, 3])
        candidates = np.flatnonzero(
            (stars[:, 2] > 0)
            & (apparent < 7)
            & (np.abs(stars[:, 1] - cy) < radius + 0.1)
            & (np.abs(stars[:, 0] - cx) < radius + abs(stereo) * stars[:, 3] + 0.1)
        )
        star_rows = []
        for i in candidates:
            x, y, _, parallax = stars[i]
            name = (
                self.star_names[i]
                if apparent[i] < 1.5 or self.observed_magnitude[i] < 1.5
                else ""
            )
            star_rows.append(
                [
                    x,
                    y,
                    0.002 * (7 - apparent[i]),
                    self.spectra[i],
                    stereo * parallax,
                    name,
                    self.ids[i],
                ]
            )

        edge_lines: list[list[list[float]]] = []
        constellations: list[list[list[float]]] = []
        grid = []
        ecliptic = []
        constellation_labels = []
        if lines:
            mask = (
                (edge[1:, 2] > 0)
                & (edge[:-1, 2] > 0)
                & (self.edge_members[1:] == self.edge_members[:-1])
            )
            pairs = np.stack((edge[:-1, :2], edge[1:, :2]), axis=1)
            edge_lines = pairs[mask].tolist()
            pairs = project(self.lines, ra, dec, distance)
            constellations = pairs[np.any(pairs[..., 2] > 0, axis=1), :, :2].tolist()
            grid = [polyline(project(row, ra, dec, distance)) for row in self.grid]
            ec = project(self.ecliptic, ra, dec, distance)
            ecliptic = [
                ec[i : i + 2, :2].tolist()
                for i in range(4)
                if np.all(ec[i : i + 2, 2] > 0)
            ]
            constellation_labels = [
                [*labels[i, :2], self.constellations[i]]
                for i in np.flatnonzero(near(labels, cx, cy, radius))
            ]

        objects = []
        if nebulae:
            points = project(self.nebula, ra, dec, distance)
            objects = [
                [*points[i, :2], *self.nebula_labels[i]]
                for i in np.flatnonzero(near(points, cx, cy, radius))
            ]

        galactic = []
        if milky:
            for layer in self.milky:
                points = project(layer, ra, dec, distance)
                galactic.append(
                    points[near(points, cx, cy, radius + MILKY_RADIUS), :2].tolist()
                )
        return {
            "name": self.constellations[chart],
            "stars": star_rows,
            "edges": edge_lines,
            "lines": constellations,
            "center": center[:2].tolist(),
            "radius": radius,
            "labels": constellation_labels,
            "nebulae": objects,
            "grid": grid,
            "ecliptic": ecliptic,
            "milky": galactic,
        }

    def names(self) -> str:
        return json.dumps(self.constellations)

    def render(self, raw: str) -> str:
        data = json.loads(raw)
        if not isinstance(data, dict):
            raise ValueError("Choose a chart.")
        chart, stereo, sun = data.get("chart"), data.get("stereo"), data.get("sun")
        if type(chart) is not int or not 0 <= chart < len(self.constellations):
            raise ValueError("Choose a valid constellation.")
        if (
            isinstance(stereo, bool)
            or not isinstance(stereo, (float, int))
            or not -10 <= stereo <= 10
        ):
            raise ValueError("Use a parallax factor from −10 to 10.")
        if (
            isinstance(sun, bool)
            or not isinstance(sun, (float, int))
            or not 0 <= sun <= 100_000
        ):
            raise ValueError("Use a Sun distance from 0 to 100,000 parsecs.")
        result = self.chart(
            chart,
            stereo,
            sun,
            data.get("lines") is True,
            data.get("nebulae") is True,
            data.get("milky") is True,
        )
        return json.dumps(result, allow_nan=False)


def load(directory: str) -> Sky:
    root = Path(directory)
    return Sky(
        {name: (root / name).read_text(encoding="latin-1") for name in DATA_FILES}
    )
