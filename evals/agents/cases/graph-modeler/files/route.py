import heapq


def cheapest(flights, start, goal, max_stops):
    best = {start: 0}
    queue = [(0, start, 0)]
    while queue:
        price, airport, used = heapq.heappop(queue)
        if airport == goal:
            return price
        if price > best[airport] or used > max_stops:
            continue
        for to, cost in flights.get(airport, []):
            if price + cost < best.get(to, float("inf")):
                best[to] = price + cost
                heapq.heappush(queue, (price + cost, to, used + 1))
    return None
