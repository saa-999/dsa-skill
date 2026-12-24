import sys

sys.path.insert(0, sys.argv[1])
from checkout import quote

full, less = {"tea": 10.0, "coffee": 20.0}, {"tea": 9.0, "coffee": 18.0}
for member in (False, True, True, False, True, False):
    got = quote("north", member=member)
    assert got == (less if member else full), (member, got)
    got["tea"] = -1
assert quote("north") == full, "a caller can still change the shared prices"
print("prices hold")
