#!/usr/bin/env python3
"""Dissolve Dartrip's administrative polygons into one South Korea outline for the map mask."""
from __future__ import annotations

import argparse
import json
from pathlib import Path

from shapely.geometry import MultiPolygon, Polygon, mapping, shape
from shapely.ops import unary_union
from shapely.validation import make_valid

PROJECT_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_BOUNDARIES = PROJECT_ROOT / "src/main/resources/data/korea-administrative-boundaries.geojson"
DEFAULT_OUTPUT = PROJECT_ROOT / "src/main/resources/data/korea-outline.geojson"
# 이웃한 읍·면·동 경계 사이의 미세한 틈(약 50m 이하)을 메운 뒤 원래 크기로 되돌린다.
GAP_CLOSE_DEGREES = 0.0005
# 외곽선 단순화 허용 오차(약 100m). 전국~시군구 배율에서는 차이가 보이지 않는다.
SIMPLIFY_DEGREES = 0.001
COORDINATE_DIGITS = 5


def load_polygons(path: Path) -> list:
    data = json.loads(path.read_text(encoding="utf-8"))
    return [make_valid(shape(feature["geometry"])) for feature in data["features"]]


def dissolve(polygons: list) -> MultiPolygon:
    merged = unary_union(polygons).buffer(GAP_CLOSE_DEGREES).buffer(-GAP_CLOSE_DEGREES)
    simplified = merged.simplify(SIMPLIFY_DEGREES, preserve_topology=True)
    parts = simplified.geoms if hasattr(simplified, "geoms") else [simplified]
    # 내부 구멍은 경계 데이터의 틈일 뿐 실제 국외 영역이 아니므로 바깥 고리만 남긴다.
    shells = [Polygon(part.exterior) for part in parts if isinstance(part, Polygon) and not part.is_empty]
    return MultiPolygon(shells)


def rounded(coordinates):
    if isinstance(coordinates[0], (int, float)):
        return [round(value, COORDINATE_DIGITS) for value in coordinates]
    return [rounded(item) for item in coordinates]


def build_outline(boundaries: Path, output: Path) -> int:
    outline = dissolve(load_polygons(boundaries))
    geometry = mapping(outline)
    feature = {
        "type": "Feature",
        "properties": {
            "name": "대한민국",
            "source": "admdongkor 행정동 경계(SGIS, KOGL 제1유형 / CC BY 4.0)를 합친 외곽선",
        },
        "geometry": {"type": geometry["type"], "coordinates": rounded(geometry["coordinates"])},
    }
    output.write_text(json.dumps(feature, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
    return len(outline.geoms)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--boundaries", type=Path, default=DEFAULT_BOUNDARIES)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()
    count = build_outline(args.boundaries, args.output)
    print(f"wrote {count} polygons to {args.output}")


if __name__ == "__main__":
    main()
