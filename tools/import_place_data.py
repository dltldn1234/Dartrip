#!/usr/bin/env python3
"""Build Dartrip's ODbL place catalog from public Korean data and an OSM extract."""
from __future__ import annotations

import argparse
import json
import math
import re
import urllib.parse
import urllib.request
from collections import Counter
from pathlib import Path

import osmium
from shapely.geometry import LineString, Point, Polygon, shape
from shapely.validation import make_valid
from shapely.strtree import STRtree

PROJECT_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_BOUNDARIES = PROJECT_ROOT / "src/main/resources/data/korea-administrative-boundaries.geojson"
DEFAULT_OUTPUT = PROJECT_ROOT / "src/main/resources/data/places.tsv"
FIELDS = ("regionCode", "category", "name", "address", "description", "detail", "source",
          "latitude", "longitude")
# 소수점 5자리(약 1m)면 지도 핀 위치로 충분하고 파일 크기를 줄일 수 있다.
COORDINATE_DIGITS = 5
DATA_GO_REFERER = "https://www.data.go.kr/"
USER_AGENT = "Dartrip-place-catalog-import/1.0"

TOURISM_TYPES = {
    "attraction": "명소", "museum": "박물관", "gallery": "미술관",
    "viewpoint": "전망대", "zoo": "동물원", "aquarium": "수족관",
    "theme_park": "테마파크", "artwork": "예술작품",
}
HISTORIC_TYPES = {
    "castle": "성곽", "monument": "기념비", "memorial": "기념관",
    "ruins": "유적", "archaeological_site": "고고학 유적", "fort": "요새",
}
NATURAL_TYPES = {"peak": "산·봉우리", "hot_spring": "온천", "beach": "해변"}
RESTAURANT_TYPES = {
    "restaurant": "음식점", "fast_food": "패스트푸드", "food_court": "푸드코트",
    "bar": "바", "pub": "펍", "biergarten": "비어가든", "ice_cream": "아이스크림",
}
ACTIVITY_TYPES = {
    "amusement_arcade": "오락실", "water_park": "워터파크", "theme_park": "테마파크",
    "sports_centre": "스포츠센터", "swimming_pool": "수영장", "bowling_alley": "볼링장",
    "miniature_golf": "미니골프", "playground": "놀이터", "park": "공원",
    "garden": "정원", "nature_reserve": "자연보호구역", "cinema": "영화관",
    "theatre": "공연장", "escape_game": "방탈출", "camp_site": "캠핑장",
    "picnic_site": "피크닉 장소", "golf_course": "골프장", "ice_rink": "아이스링크",
    "horse_riding": "승마장",
}


def clean(value: object, limit: int = 600) -> str:
    text = "" if value is None else str(value)
    text = re.sub(r"[\t\r\n\x00-\x1f]+", " ", text)
    return " ".join(text.split())[:limit]


def fetch_json(url: str) -> object:
    request = urllib.request.Request(
        url,
        headers={"User-Agent": USER_AGENT, "Referer": DATA_GO_REFERER, "Accept": "application/json"},
    )
    with urllib.request.urlopen(request, timeout=90) as response:
        return json.loads(response.read())


def fetch_standard_dataset(public_data_pk: str) -> list[dict[str, str]]:
    header_url = (
        "https://www.data.go.kr/download/columList.json?"
        + urllib.parse.urlencode({"pk": public_data_pk, "ext": "CSV"})
    )
    header = fetch_json(header_url)
    total_count = int(header["totalCount"])
    columns = header["tableVO"]["colNmList"]
    table_name = header["tableVO"]["svcTableNm"]
    per_page = 10_000
    records = []

    for page in range(1, math.ceil(total_count / per_page) + 1):
        parameters = [("publicDataPk", public_data_pk)]
        parameters.extend(("colNmList", column) for column in columns)
        parameters.extend([
            ("totalCount", str(total_count)),
            ("svcTableNm", table_name),
            ("perPage", str(per_page)),
            ("page", str(page)),
        ])
        url = "https://www.data.go.kr/download/standard.json?" + urllib.parse.urlencode(parameters)
        page_records = fetch_json(url)
        if not isinstance(page_records, list):
            raise RuntimeError(f"Unexpected response for public data {public_data_pk}, page {page}.")
        records.extend(page_records)

    if len(records) != total_count:
        raise RuntimeError(
            f"Public data {public_data_pk} returned {len(records)} rows; expected {total_count}."
        )
    return records


def classify(tags):
    amenity = tags.get("amenity", "")
    tourism = tags.get("tourism", "")
    historic = tags.get("historic", "")
    leisure = tags.get("leisure", "")
    natural = tags.get("natural", "")

    if amenity in RESTAURANT_TYPES:
        return "RESTAURANT", tags.get("cuisine", "") or RESTAURANT_TYPES[amenity]
    if amenity in {"cafe", "tea_house"}:
        detail = tags.get("cuisine", "") or tags.get("coffee", "")
        return "CAFE", detail or ("찻집" if amenity == "tea_house" else "정보 없음")
    if tourism in {"camp_site", "picnic_site"}:
        return "ACTIVITY", ACTIVITY_TYPES[tourism]
    if tourism in TOURISM_TYPES:
        return "TOURIST_SPOT", TOURISM_TYPES[tourism]
    if historic in HISTORIC_TYPES:
        return "TOURIST_SPOT", HISTORIC_TYPES[historic]
    if natural in NATURAL_TYPES:
        return "TOURIST_SPOT", NATURAL_TYPES[natural]
    if leisure in ACTIVITY_TYPES:
        return "ACTIVITY", ACTIVITY_TYPES[leisure]
    if amenity in ACTIVITY_TYPES:
        return "ACTIVITY", ACTIVITY_TYPES[amenity]
    return None


class Catalog:
    def __init__(self, polygons, codes, tree):
        self.polygons = polygons
        self.codes = codes
        self.tree = tree
        self.rows = {}
        self.stats = Counter()

    def region_for(self, lon: float, lat: float) -> str | None:
        if not math.isfinite(lon) or not math.isfinite(lat):
            return None
        point = Point(lon, lat)
        for index in self.tree.query(point):
            idx = int(index)
            if self.polygons[idx].covers(point):
                return self.codes[idx]
        return None

    def add(self, code, category, name, address, description, detail, source, lat, lon):
        name = clean(name, 160)
        if not code or not name:
            self.stats[(source, "missing_region_or_name")] += 1
            return
        address = clean(address, 240) or "주소 정보 없음"
        description = clean(description, 600) or "소개 정보 없음"
        detail = clean(detail, 120) or "정보 없음"
        key = (code, category, name.casefold(), address.casefold())
        if key in self.rows:
            self.stats[(source, "duplicate")] += 1
            return
        self.rows[key] = (code, category, name, address, description, detail, source,
                          f"{lat:.{COORDINATE_DIGITS}f}", f"{lon:.{COORDINATE_DIGITS}f}")
        self.stats[(source, category)] += 1

    def add_public_rows(self, tourists, villages):
        for row in tourists:
            try:
                lon = float(row.get("LONGITUDE", ""))
                lat = float(row.get("LATITUDE", ""))
            except (TypeError, ValueError):
                self.stats[("DATA_GO:15021141", "invalid_coordinate")] += 1
                continue
            code = self.region_for(lon, lat)
            self.add(code, "TOURIST_SPOT", row.get("TRRSRT_NM"),
                     row.get("RDNMADR") or row.get("LNMADR"),
                     row.get("TRRSRT_INTRCN") or "공식 관광지 데이터에 소개가 없습니다.",
                     row.get("TRRSRT_SE") or "관광지", "DATA_GO:15021141", lat, lon)
        for row in villages:
            try:
                lon = float(row.get("LONGITUDE", ""))
                lat = float(row.get("LATITUDE", ""))
            except (TypeError, ValueError):
                self.stats[("DATA_GO:15013113", "invalid_coordinate")] += 1
                continue
            code = self.region_for(lon, lat)
            programs = row.get("EXPRN_CN", "")
            detail = row.get("EXPRN_SE", "") or "체험휴양마을"
            self.add(code, "ACTIVITY", row.get("EXPRN_VILAGE_NM"),
                     row.get("RDNMADR") or row.get("LNMADR"),
                     programs or "공식 체험마을 데이터에 프로그램 설명이 없습니다.",
                     detail, "DATA_GO:15013113", lat, lon)


class OSMHandler(osmium.SimpleHandler):
    def __init__(self, catalog):
        super().__init__()
        self.catalog = catalog

    def _consume(self, tags, lon: float, lat: float):
        if tags.get("disused:amenity") or tags.get("abandoned:amenity"):
            return
        if tags.get("disused") in {"yes", "true", "1"}:
            return
        if tags.get("abandoned") in {"yes", "true", "1"}:
            return
        if tags.get("access") in {"no", "private"}:
            return
        classified = classify(tags)
        name = tags.get("name:ko") or tags.get("name")
        if not classified or not name:
            return
        category, detail = classified
        code = self.catalog.region_for(lon, lat)
        address = tags.get("addr:full", "")
        if not address:
            street = tags.get("addr:street", "")
            number = tags.get("addr:housenumber", "")
            address = " ".join(part for part in (street, number) if part)
        description = tags.get("description:ko") or tags.get("description") or "OpenStreetMap 등록 정보"
        self.catalog.add(code, category, name, address, description, detail, "OSM", lat, lon)

    def node(self, node):
        if node.location.valid():
            self._consume(node.tags, node.location.lon, node.location.lat)

    def way(self, way):
        if not classify(way.tags) or not (way.tags.get("name:ko") or way.tags.get("name")):
            return
        coordinates = [
            (node.location.lon, node.location.lat)
            for node in way.nodes if node.location.valid()
        ]
        if len(coordinates) < 2:
            return
        try:
            if len(coordinates) >= 4 and coordinates[0] == coordinates[-1]:
                geometry = Polygon(coordinates)
                if not geometry.is_valid:
                    geometry = make_valid(geometry)
            else:
                geometry = LineString(coordinates)
            point = geometry.representative_point()
            self._consume(way.tags, point.x, point.y)
        except (ValueError, TypeError):
            return


def load_regions(boundary_path: Path):
    data = json.loads(boundary_path.read_text(encoding="utf-8"))
    polygons, codes = [], []
    for feature in data["features"]:
        geometry = shape(feature["geometry"])
        if not geometry.is_valid:
            geometry = make_valid(geometry)
        polygons.append(geometry)
        codes.append(feature["properties"]["adm_cd2"])
    return Catalog(polygons, codes, STRtree(polygons))


def build_catalog(osm_pbf: Path, boundaries: Path, output: Path):
    tourists = fetch_standard_dataset("15021141")
    villages = fetch_standard_dataset("15013113")
    catalog = load_regions(boundaries)
    catalog.add_public_rows(tourists, villages)
    print(f"Official rows: tourism={len(tourists)}, rural-experience={len(villages)}")

    OSMHandler(catalog).apply_file(str(osm_pbf), locations=True, idx="flex_mem")
    rows = sorted(catalog.rows.values(), key=lambda row: (
        row[0], row[1], row[2].casefold(), row[3].casefold()
    ))
    output.parent.mkdir(parents=True, exist_ok=True)
    with output.open("w", encoding="utf-8", newline="") as data_file:
        data_file.write("\t".join(FIELDS) + "\n")
        for row in rows:
            data_file.write("\t".join(clean(value) for value in row) + "\n")

    by_region = {row[0] for row in rows}
    by_category = Counter(row[1] for row in rows)
    print(f"Places: {len(rows)}; regions with places: {len(by_region)}; categories: {dict(by_category)}")
    print(f"Source and filtering counts: {dict(catalog.stats)}")
    print(f"Output: {output} ({output.stat().st_size} bytes)")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--osm-pbf", type=Path, required=True,
                        help="Path to a Geofabrik South Korea OSM .osm.pbf extract")
    parser.add_argument("--boundaries", type=Path, default=DEFAULT_BOUNDARIES)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()
    if not args.osm_pbf.is_file():
        parser.error(f"OSM PBF not found: {args.osm_pbf}")
    if not args.boundaries.is_file():
        parser.error(f"Administrative boundaries not found: {args.boundaries}")
    build_catalog(args.osm_pbf, args.boundaries, args.output)


if __name__ == "__main__":
    main()
