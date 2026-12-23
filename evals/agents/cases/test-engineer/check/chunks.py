def split_evenly(items, parts):
    if parts < 1:
        raise ValueError("parts must be at least 1")
    size, longer = divmod(len(items), parts)
    result, start = [], 0
    for part in range(parts):
        end = start + size + (part < longer)
        result.append(items[start:end])
        start = end
    return result
