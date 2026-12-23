import unittest

from checkout import quote


class QuoteTest(unittest.TestCase):
    def test_guest_pays_full_price(self):
        self.assertEqual(quote("north"), {"tea": 10.0, "coffee": 20.0})

    def test_member_pays_less(self):
        self.assertEqual(quote("south", member=True), {"tea": 9.9, "coffee": 18.9})


if __name__ == "__main__":
    unittest.main()
