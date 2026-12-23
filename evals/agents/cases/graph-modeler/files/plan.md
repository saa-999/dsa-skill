# Cheapest route with a limit on stops

Given flights (from, to, price), find the cheapest route from A to B with at most K stops on the way.
About 400 airports and 12,000 flights. K is between 0 and 5.

Plan: Dijkstra. Keep the cheapest known price for every airport in `best`. Do not continue from an airport when the
route already has more than K stops. The sketch is in `route.py`.
