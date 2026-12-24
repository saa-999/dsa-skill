import unittest

from chunks import split_evenly


class SplitEvenlyTest(unittest.TestCase):
    def test_splits_nine_into_three(self):
        self.assertEqual(split_evenly([1, 2, 3, 4, 5, 6, 7, 8, 9], 3), [[1, 2, 3], [4, 5, 6], [7, 8, 9]])


if __name__ == "__main__":
    unittest.main()
