import unittest

from shapely.geometry import Polygon
from shapely.strtree import STRtree

from tools.import_place_data import FIELDS, Catalog, classify, clean


class PlaceDataImportTest(unittest.TestCase):
    def test_classifies_food_tourism_and_activity_tags(self):
        self.assertEqual(("RESTAURANT", "korean"),
                         classify({"amenity": "restaurant", "cuisine": "korean"}))
        self.assertEqual(("CAFE", "정보 없음"), classify({"amenity": "cafe"}))
        self.assertEqual(("TOURIST_SPOT", "박물관"),
                         classify({"tourism": "museum"}))
        self.assertEqual(("ACTIVITY", "공원"),
                         classify({"leisure": "park"}))
        self.assertEqual(("ACTIVITY", "캠핑장"),
                         classify({"tourism": "camp_site"}))
        self.assertIsNone(classify({"amenity": "school"}))

    def test_cleans_multiline_fields_for_tsv(self):
        self.assertEqual("한글 이름 과 설명", clean("한글\t이름\n과 설명"))

    def test_assigns_coordinates_to_the_containing_administrative_region(self):
        polygon = Polygon([(126.0, 37.0), (127.0, 37.0), (127.0, 38.0), (126.0, 38.0)])
        catalog = Catalog([polygon], ["1111053000"], STRtree([polygon]))

        self.assertEqual("1111053000", catalog.region_for(126.5, 37.5))
        self.assertIsNone(catalog.region_for(128.0, 37.5))

    def test_keeps_rounded_coordinates_with_each_place(self):
        polygon = Polygon([(126.0, 37.0), (127.0, 37.0), (127.0, 38.0), (126.0, 38.0)])
        catalog = Catalog([polygon], ["1111053000"], STRtree([polygon]))

        catalog.add("1111053000", "CAFE", "테스트 카페", "", "", "", "OSM", 37.5123456, 126.9876543)

        row = next(iter(catalog.rows.values()))
        self.assertEqual(len(FIELDS), len(row))
        self.assertEqual(("37.51235", "126.98765"), row[-2:])


if __name__ == "__main__":
    unittest.main()
