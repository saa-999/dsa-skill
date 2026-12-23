import json
from functools import lru_cache
from pathlib import Path


@lru_cache(maxsize=None)
def prices(region):
    """Price of every product in a region, by product name."""
    return json.loads(Path(__file__).with_name(f"{region}.json").read_text())
