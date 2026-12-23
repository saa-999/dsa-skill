# Seventeen more graph algorithms

BFS, DFS, Dijkstra, topological sort and spanning trees are in `../structures/graphs.md`. To find out which algorithm a problem needs,
start with `../structures/graph-types.md`.

Code: `code/src/main/java/dsa/graph/`. Every result is compared with exhaustive search or a direct definition on thousands of
random graphs, with loops and parallel edges (`ShortestPathTests`, `ConnectivityTests`, `OptimizationTests`).
Nothing recurses along the input: a path of 200,000 vertices does not overflow the stack.

| # | Algorithm | Time | Class |
|---|---|---|---|
| 1 | 0-1 BFS | O(V + E) | `ShortestPathAlgorithms` |
| 2 | Bellman–Ford | O(V · E) | `ShortestPathAlgorithms` |
| 3 | DAG paths | O(V + E) | `ShortestPathAlgorithms` |
| 4 | Floyd–Warshall | O(V³) | `ShortestPathAlgorithms` |
| 5 | A* | depends on the estimate | `AStar` |
| 6 | Strong components (Tarjan) | O(V + E) | `Connectivity` |
| 7 | Bridges | O(V + E) | `Connectivity` |
| 8 | Articulation points | O(V + E) | `Connectivity` |
| 9 | Bipartite check | O(V + E) | `Connectivity` |
| 10 | Euler path (Hierholzer) | O(V + E) | `EulerPath` |
| 11 | Lowest common ancestor | O(V log V) once, then O(log V) | `LowestCommonAncestor` |
| 12 | Maximum flow (Dinic) | O(V² · E), usually far less | `FlowNetwork` |
| 13 | Minimum cut | comes with the flow | `FlowNetwork` |
| 14 | Bipartite matching (Hopcroft–Karp) | O(E · √V) | `BipartiteMatching` |
| 15 | Colouring (DSATUR, exact search) | O(V² + E); exponential | `GraphColoring` |
| 16 | PageRank | O(V + E) per round | `PageRank` |
| 17 | Travelling salesman (Held–Karp, 2-opt) | O(2ⱽ · V²); no promise | `TravellingSalesman` |

## Shortest paths

**1. 0-1 BFS.** *Fewest walls to break in a maze:* a step into a free cell costs 0, through a wall 1. BFS works because its queue is
sorted by distance. A 0-edge does not change the distance, so its target goes to the **front** of a deque; a 1-edge goes to the back.
The deque stays sorted without a heap.

**2. Bellman–Ford** (Bellman, 1958). Relax all edges, V − 1 times. *Why V − 1:* a shortest path without a negative cycle has at most
that many edges, and round i settles all paths of i edges. If round V still improves something, a negative cycle feeds it.
`bellmanFord` gives −∞ to every vertex such a cycle can reach, and `negativeCycle` returns the cycle itself.
- *Example:* currency exchange with weight −log(rate). A negative cycle is a series of trades that ends with more than it started.
- *At most k edges:* stop after k rounds, and read from a **copy** of the previous round (`cheapestWithin`). Without the copy, one round
  can use several edges.
- *Trap:* with fractions, a cycle of weight 0 can look negative through rounding. Use whole numbers where you can.

**3. DAG paths.** Relax in topological order; one pass is enough, negative weights included. *Example:* the critical path of a project,
the **longest** path: negate the weights and the answer.

**4. Floyd–Warshall** (Floyd, 1962). `dist[i][j] = min(dist[i][j], dist[i][k] + dist[k][j])`, with **k in the outer loop**: after step k,
paths may pass through 0..k. With k inside, the result is wrong on some graphs and right on most, which makes the bug hard to see.

**5. A\*** (Hart, Nilsson & Raphael, 1968). Dijkstra ordered by *cost so far + estimate of the rest*.
- **Admissible** (never too high) is enough for an optimal answer, as long as a state may be reopened. This code allows that.
- *Good estimates:* |Δrow| + |Δcolumn| on a grid with four directions, the straight line on a map.
- An estimate of 0 is Dijkstra. One that is too high is fast and silently wrong.
- States are computed (`ImplicitGraph`), so the search needs a limit. Reaching it throws, because "no route" would be a lie.

```java
record Stop(int airport, int flightsLeft) { }          // everything the next step depends on

ImplicitGraph<Stop> trips = s -> s.flightsLeft() == 0
        ? List.of()
        : flights.neighbors(s.airport()).stream()
                .map(e -> new ImplicitGraph.Move<>(new Stop(e.to(), s.flightsLeft() - 1), e.weight()))
                .toList();
Optional<AStar.Route<Stop>> cheapest =
        AStar.search(trips, new Stop(from, 3), s -> s.airport() == to, s -> 0, 100_000);
```

## Structure

**6. Strong components** (Tarjan, 1972). Two vertices belong together when each reaches the other. One depth-first search keeps
`low[v]`, the earliest vertex that v's subtree can get back to. If v cannot get above itself, everything found since v is one
component.
- *Example:* modules that import each other in a circle and can only be built together.
- `condensation` shrinks each component to one vertex. The result is **always a DAG**, so every DAG algorithm becomes usable.

**7–8. Bridges and articulation points** (Hopcroft & Tarjan, 1973). The same low-link. For a tree edge v–w:
- `low[w] > found[v]`: w's part has no other way back, so the edge is a **bridge**.
- `low[w] >= found[v]`: it cannot get *above* v, so v is an **articulation point**. The root is one if it has two or more subtrees.
- *Example:* the cable or the router whose failure splits the network.
- *Trap:* skip the arrival **edge** once, not the parent vertex. With two cables between the same routers, neither is a bridge.

**9. Bipartite check.** Colour along BFS with two colours. Two neighbours with the same colour prove an odd cycle. *Example:* can
people who refuse to work together be split into two teams?

**10. Euler path** (Hierholzer, 1873). Walk until stuck, then insert detours at vertices that still have unused edges. A stack does that
in one pass, and the walk comes out backwards. The degrees decide whether it exists (see `EulerPath`), **and** all edges must be in one
piece; the code checks that by counting the edges it used. *Example:* a snow plough that clears every street once.

**11. Lowest common ancestor.** Store the ancestors 1, 2, 4, 8, … steps up, lift the deeper vertex to the same depth, then jump both
while they stay different. *Example:* the closest common manager of two employees. Distance in a tree = depth(a) + depth(b) −
2 · depth(lca). There is an O(V) / O(1) solution (Bender & Farach-Colton, 2000); it pays off only with a great many questions.

## Flow and matching

**12–13. Maximum flow and minimum cut** (Ford & Fulkerson, 1956; Dinic's version, see Dinitz, 2006). Push flow along paths with room.
Every push also opens room **backwards**: later flow may undo it, and that is why greedy pushing still ends at the optimum. Dinic
pushes along all shortest paths of a round together.

**The theorem that makes it useful:** the largest flow equals the smallest total capacity whose removal separates source from sink. The
code returns both, so each proves the other.
- *Example of a flow:* how many people per hour can leave a stadium?
- *Example of a cut:* which roads must be widened, or which links must an attacker cut?

**Many problems become flows:**

| Problem | Model |
|---|---|
| Several sources or sinks | one extra source joined to all of them, with unlimited capacity |
| A limit on a **vertex** | split it into "in" and "out", with an edge of that capacity between them |
| How many paths share no edge? | capacity 1 on each edge |
| Assign people with limits per person and per task | source → person → task → sink, limits as capacities |

**14. Bipartite matching** (Hopcroft & Karp, 1973). An augmenting path alternates between free and used pairs and starts and ends
unmatched. Swapping along it gives one pair more; if none exists, the matching is maximum (Berge, 1957). *Example:* drivers and
trips. *Trap:* giving everyone the first free option is not optimal. A can take 1 or 2, B only 1: if A takes 1, B gets nothing.
For the *cheapest* assignment you need min-cost flow or the Hungarian method, which are not in this code.

## Hard problems, honestly

These two are NP-hard (Karp, 1972): no known method is both fast and always optimal. Say which one you give up.

**15. Colouring.** *Example:* exams that share students need different time slots. `quick` (DSATUR; Brélaz, 1979) colours the vertex
with the least choice first, never needs more than highest degree + 1 colours, and is optimal on bipartite graphs. `exact` finds out
whether k colours are enough, for up to 40 vertices, and may still take very long on hard ones.

**17. Travelling salesman.** `exact` (Held & Karp, 1962): *the cheapest way to have visited this set and stand here* does not depend on
the order of the visits before. That turns 19! orders into 2¹⁹ · 19 table entries, about 80 MB for 20 vertices, which is the limit.
`quick`: go to the nearest unvisited vertex, then use 2-opt (Croes, 1958) to replace two edges by a cheaper pair while that helps. It
gives no guarantee. In the tests, on ten maps of 12 random points, the total stays within 15 % of the best.

## Importance

**16. PageRank** (Brin & Page, 1998). A random visitor follows links and sometimes jumps anywhere; the rank is the share of time spent on
a vertex. *Traps:* vertices **without outgoing edges** swallow rank unless it is spread again, and the ranks must add up to 1, which is a
cheap check to keep. *Example:* which module does most of the code base lean on?

## Before you hand it over

1. Does the condition of the algorithm hold (weights, direction, cycles), and does the code check it?
2. What happens with a second component, a loop, a parallel edge, an empty graph?
3. Can the path be rebuilt, and does its cost match the distance? Test that, not only the distance.
4. For small random graphs, does it agree with the slow and obvious solution?
5. Is there a limit on states, vertices or time when the input comes from outside?
