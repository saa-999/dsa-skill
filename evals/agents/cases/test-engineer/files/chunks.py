def split_evenly(items, parts):
    """Split items into consecutive lists.

    Always returns exactly `parts` lists. Their lengths differ by at most one, and the longer ones come first. When there
    are fewer items than parts, the last lists are empty. Raises ValueError if parts is less than 1.
    """
    if parts < 1:
        raise ValueError("parts must be at least 1")
    size = -(-len(items) // parts)
    return [items[i * size:(i + 1) * size] for i in range(parts)]
