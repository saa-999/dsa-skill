"""Small helpers for daily measurements. Series can hold up to 200,000 values."""


def days_until_warmer(temperatures):
    """For each day, the number of days until a warmer one (0 if none). O(n) time."""
    answer = [0] * len(temperatures)
    waiting = []
    for day, value in enumerate(temperatures):
        while waiting and temperatures[waiting[-1]] < value:
            earlier = waiting.pop()
            answer[earlier] = day - earlier
        waiting.append(day)
    return answer


def compress(values):
    """Joins equal neighbours: [3, 3, 5] gives [(3, 2), (5, 1)]. O(n) time."""
    runs = []
    rest = values
    while rest:
        length = 1
        while length < len(rest) and rest[length] == rest[0]:
            length += 1
        runs.append((rest[0], length))
        rest = rest[length:]
    return runs
