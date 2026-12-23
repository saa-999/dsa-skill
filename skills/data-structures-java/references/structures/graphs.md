# Graphs: representations and core algorithms

Code: `code/src/main/java/dsa/graph/Graph.java`, `GraphAlgorithms.java`, `DisjointSet.java`.
Sources: CLRS ch. 20–23 (4th ed.; ch. 22–25 in 3rd ed.); Sedgewick & Wayne ch. 4; Dijkstra (1959); Kruskal (1956); Prim (1957);
Kahn, "Topological sorting of large networks" (1962); Tarjan (1972) on DFS algorithms.

Not sure whether the problem is a graph, or which type and representation fits: `graph-types.md`. Seventeen more algorithms, from A* to
maximum flow: `../algorithms/graph-algorithms.md`.

## 1. Vocabulary

Graph G = (V, E). Directed or undirected; weighted or unweighted; simple (no self-loops or parallel edges) or not.
Path, cycle, connected component (undirected), strongly connected component (directed), DAG (directed acyclic graph),
degree (in/out). Dense: E ≈ V². Sparse: E ≈ V. Handshake lemma: Σ deg(v) = 2E.

## 2. Representations

| | Adjacency list (`Graph.java`) | Adjacency matrix | Edge list |
|---|---|---|---|
| Space | O(V + E) | O(V²) | O(E) |
| Iterate neighbours of v | O(deg v) | O(V) | O(E) |
| Test edge (u, v) | O(deg u) | O(1) | O(E) |
| Best for | most algorithms, sparse graphs | dense graphs, Floyd–Warshall, bit tricks | Kruskal, Bellman–Ford, input/output |

Implementation choices in `Graph.java`: vertices are 0..V−1 (map names to indices with a `HashMap` at the boundary);
edges are immutable records; weights must be finite (NaN breaks every comparison, CERT NUM07-J); `neighbors()` returns an
unmodifiable view so callers cannot corrupt the graph (CWE-495); undirected edges are stored in both lists.

## 3. Traversals

| | BFS | DFS |
|---|---|---|
| Container | queue | stack (explicit, or the call stack) |
| Order | by distance (layers) | deep first, then backtrack |
| Gives | shortest paths in number of edges; bipartite test | cycle detection, topological order, components, bridges, SCCs |
| Time / space | O(V + E) / O(V) | O(V + E) / O(V) |

BFS must mark a vertex when it is **enqueued**, not when dequeued; otherwise a vertex can enter the queue many times
(worst case O(E) duplicates). The iterative DFS in `dfsOrder` may push a vertex several times and skips already-seen ones
when popped. Recursive DFS on a long path (V = 10⁵–10⁶) overflows the stack (CWE-674); `GraphTests` runs DFS on a
300,000-vertex path to prove the iterative version is safe.

## 4. Shortest paths

| Algorithm | Graph | Time | Notes |
|---|---|---|---|
| BFS | unweighted | O(V + E) | edge counts |
| 0-1 BFS | weights 0 or 1 | O(V + E) | `ShortestPathAlgorithms.zeroOneBfs` |
| Dijkstra (binary heap) | non-negative weights | O((V + E) log V) | `GraphAlgorithms.dijkstra` |
| Bellman–Ford | negative weights allowed | O(V·E) | `ShortestPathAlgorithms.bellmanFord`; one more round that still improves reveals a negative cycle |
| DAG relaxation | DAG, any weights | O(V + E) | `ShortestPathAlgorithms.dagPaths` |
| Floyd–Warshall | all pairs | O(V³) time, O(V²) space | `ShortestPathAlgorithms.floydWarshall`; small V |
| A* | with a heuristic | depends on heuristic | `AStar.search`; admissible heuristic (never overestimates) ⇒ optimal |

**Why Dijkstra needs non-negative weights:** when the vertex with the smallest tentative distance is removed from the
queue, every other path to it passes through vertices that are at least as far, and non-negative edges can only add
length — so its distance is final. One negative edge can make a later path shorter, breaking that argument.
`dijkstra` rejects negative weights instead of returning wrong answers.

**Lazy deletion:** Java's `PriorityQueue` has no decrease-key, so we insert a new entry with the smaller distance and
skip stale entries when they are polled (`cur.dist() > dist[v]`). The queue can hold up to E entries; cost stays O(E log V).

## 5. Topological sort (DAGs)

Kahn's algorithm: repeatedly remove a vertex with in-degree 0. If vertices remain, they lie on a cycle — the same pass
detects cycles (`hasDirectedCycle`). DFS alternative: reverse postorder. Uses: build systems, course prerequisites,
task scheduling, spreadsheet recalculation, dependency resolution (and cycle reporting) in package managers.

## 6. Minimum spanning trees (undirected)

**Cut property:** for any partition of the vertices, the lightest edge crossing it belongs to some MST. Both classic
algorithms are applications of it.
- **Kruskal:** sort edges, add each edge unless it connects two vertices already in the same component (Union-Find).
  O(E log E). Stops after V − 1 edges.
- **Prim (lazy):** grow one tree; always add the lightest edge leaving it (priority queue of edges). O(E log E).
  The eager version with an indexed heap is O(E log V).

**Disconnected input:** there is no spanning tree, only a minimum spanning *forest* with V − (number of components) edges.
Both methods here return that forest. A Prim that starts once from vertex 0 silently returns only that vertex's
component, so check the edge count against V − 1 when the caller needs one connected tree.

Uses: network design, clustering (stop Kruskal early), approximation for the travelling salesman problem.

## 7. Beyond the core

Strong components, bridges, articulation points, bipartite check, Euler path, lowest common ancestor, maximum flow, minimum cut, matching,
colouring, PageRank and the travelling salesman are implemented and explained in `../algorithms/graph-algorithms.md`.

## 8. Traps

1. Recursion depth in DFS on large graphs.
2. Using Dijkstra with negative weights, or with a `double` that is NaN/Infinity.
3. Forgetting that undirected edges appear twice in adjacency lists (degree, edge counts, "visited edge" logic).
4. Marking visited too late in BFS.
5. Integer overflow when summing large integer weights — use `long`.
6. Building a dense O(V²) matrix for a sparse graph with 10⁶ vertices (4 TB of ints).
7. Untrusted graph input (user-supplied dependency lists): bound V and E, detect cycles, and limit work (CWE-400, CWE-834).

## 9. Critique questions

1. Is the representation right for the density and the dominant operation?
2. Are traversals iterative or provably shallow?
3. Does the chosen shortest-path algorithm match the weight constraints?
4. Are vertex indices validated at the boundary?
5. Is the output (paths, trees) checked: V − 1 edges in a spanning tree (fewer means the graph is disconnected), paths reconstructed from parents?
