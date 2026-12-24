# Is my problem a graph? Types and representations

Code: `Graph.java`, `CompressedGraph.java`, `AdjacencyMatrix.java`, `ImplicitGraph.java` in `code/src/main/java/dsa/graph/`.
Sources: CLRS ch. 20; Sedgewick & Wayne ch. 4; Skiena ch. 7–8; Hogan et al., "Knowledge graphs" (2021); Karp (1972) for NP-hardness.
Next: core algorithms in `graphs.md`, the other seventeen in `../algorithms/graph-algorithms.md`.

## 1. Is it a graph?

A graph is **things** (vertices) and **relations between pairs of them** (edges). Ask these in order and stop at the first yes.

| Question about the problem | If yes |
|---|---|
| Can I answer it by looking at each thing alone, or by sorting? | Not a graph. Use an array, a sort or a hash table |
| Do I only ask "are these two in the same group?", while groups only merge? | Union-Find is enough (`disjoint-set.md`) |
| Does every thing have exactly one parent? | A tree: simpler than a graph (`trees-binary-trees.md`) |
| Do I ask who can be reached, in what order, how far, how much fits through, or who goes with whom? | A graph. Continue with section 2 |
| Is there a **state** that changes by **moves** (a puzzle, a plan, a game)? | A graph that you compute instead of store: section 5 |

**The words give it away:** "depends on", "before", "connected", "route", "reach", "friend of", "conflicts with", "assigned to",
"fewest steps", "bottleneck".

**Example that is not a graph.** "Print the ten cities with the most people." Cities sound like a map, but no question is about a
*pair* of cities. Sort, or keep a heap of ten.

**Example that hides one.** "Change COLD into WARM, one letter at a time, always a real word." Vertex: a word. Edge: two words that
differ in one letter. Question: fewest steps. So: BFS.

## 2. Write the model before the algorithm

Fill in four lines in the words of the problem. If one of them is hard to write, the model is not ready.

| | Course planner | Cheapest flight with at most 2 stops |
|---|---|---|
| Vertex | a course | (airport, flights left) |
| Edge | "must be taken before" | one flight, which uses one of the flights left |
| Weight | none | price |
| A path means | a chain of courses in order | a trip that respects the limit |

**The rule that prevents most wrong models: a vertex holds everything the next step depends on.** With only the airport as
vertex, a cheap arrival with no flights left hides a dearer arrival that could still go on. The same goes for fuel left, keys held,
or the last colour used. The price is size: V becomes airports × (limit + 1).

## 3. From the model to the algorithm

| The question | Condition | Algorithm | Code |
|---|---|---|---|
| Fewest steps | no weights | BFS | `GraphAlgorithms.bfsDistances` |
| Cheapest path | weights 0 and 1 | 0-1 BFS | `ShortestPathAlgorithms.zeroOneBfs` |
| | weights not negative | Dijkstra | `GraphAlgorithms.dijkstra` |
| | one target, and a lower bound is known | A* | `AStar.search` |
| | no cycles | DAG paths | `ShortestPathAlgorithms.dagPaths` |
| | negative weights | Bellman–Ford | `ShortestPathAlgorithms.bellmanFord` |
| | at most k edges | k rounds of Bellman–Ford | `ShortestPathAlgorithms.cheapestWithin` |
| | between all pairs, up to about 1,000 vertices | Floyd–Warshall | `ShortestPathAlgorithms.floydWarshall` |
| A valid order, or a circular wait | directed | Topological sort | `GraphAlgorithms.topologicalOrder` |
| Who reaches each other | directed | Strong components | `Connectivity.strongComponents` |
| Single points of failure | undirected | Bridges, articulation points | `Connectivity.weakPoints` |
| Connect everything cheaply | undirected | Minimum spanning tree | `GraphAlgorithms.kruskalMST` |
| Split into two camps | undirected | Two sides | `Connectivity.twoSides` |
| How much fits through, where is the bottleneck | capacities | Max flow, min cut | `FlowNetwork.maxFlow` |
| Pair up two groups | two groups | Matching | `BipartiteMatching.maximum` |
| Neighbours must differ | undirected | Colouring | `GraphColoring` |
| Use every **edge** once | | Euler path | `EulerPath.find` |
| Visit every **vertex** once | NP-hard | Held–Karp up to 20, 2-opt above | `TravellingSalesman` |
| Which vertex matters most | directed | PageRank | `PageRank.ranks` |
| Common ancestor, distance in a tree | rooted tree | Binary lifting | `LowestCommonAncestor` |

## 4. Types of graphs

One graph can be several of these at once: a road map is directed, weighted, sparse and nearly planar.

**By their edges**

| Type | What it means | Example | What changes |
|---|---|---|---|
| Undirected | the relation goes both ways | friendship | each edge is stored twice; Σ degree = 2E |
| Directed | one way | "follows", "imports" | in-degree and out-degree differ; "connected" splits into weak and strong |
| Weighted | an edge has a cost, length or capacity | road length | fewest edges and cheapest path are different questions |
| Multigraph | several edges between the same pair, or loops | two flights a day between two cities | give edges numbers. "Skip the parent *vertex*" is wrong when looking for bridges: a second edge is a real way back |
| Flow network | directed, with capacities, a source and a sink | pipes, bandwidth | what enters a vertex must leave it |
| Hypergraph | one edge joins any number of vertices | a chat group, a paper with five authors | turn each hyperedge into a vertex and link it to its members: the result is bipartite, and all normal algorithms work |
| Knowledge graph | edges have a type: (subject, relation, object) | (Riyadh, capital of, Saudi Arabia) | queries follow patterns of relations. Index by subject, by object and by relation, or use a graph database |

**By their shape.** A special shape is good news: hard problems become easy.

| Type | What it means | How to recognise it | What it gives you |
|---|---|---|---|
| Tree | connected without cycles | connected and E = V − 1 | exactly one path between two vertices |
| DAG | directed without cycles | topological sort succeeds | longest path in O(V + E); on general graphs it is NP-hard |
| Bipartite | two sides, edges only between them | `twoSides`, no odd cycle | matching in O(E√V), two colours |
| Complete | every pair is joined | E = V(V − 1)/2 | nothing to search for; use a matrix. Typical input for the salesman |
| Planar | can be drawn without crossing edges | E ≤ 3V − 6 is necessary for a simple graph with V ≥ 3, but not sufficient | always sparse; four colours are enough |
| Eulerian | a walk uses every edge once and returns | connected, all degrees even | the walk in O(V + E) |
| Hamiltonian | a round trip visits every vertex once | no quick test is known: NP-complete | only small sizes exactly |

**By how you hold them**

| Type | What it means | Example | What changes |
|---|---|---|---|
| Implicit | neighbours are computed on demand | chess, a sliding puzzle, a grid | V may be endless: always set a limit on visited states |
| Dynamic | edges come and go while you ask | a social network, live traffic | only additions: Union-Find for "connected?". With removals too: recompute in batches first, and use special structures only when measurements demand it |

**Eulerian and Hamiltonian look alike and are worlds apart.** Every *street* once (a snow plough) is easy. Every *house* once (a
courier) is NP-hard. Before you give up on a Hamiltonian problem, try to turn things into edges instead of vertices.

## 5. Representations

| | Adjacency list | Matrix (bits) | Edge list | Compressed rows (CSR) | Implicit |
|---|---|---|---|---|---|
| Class | `Graph` | `AdjacencyMatrix` | `Graph.edges()` | `CompressedGraph` | `ImplicitGraph` |
| Space | O(V + E), an object per edge | V² / 8 bytes | O(E) | 4(V + 1) + 12E bytes | only what the search visits |
| Neighbours of v | O(deg v) | O(V / 64 + deg v) | O(E) | O(deg v), side by side | as long as computing them takes |
| Is u–v an edge? | O(deg u) | O(1) | O(E) | O(deg u), or O(log deg u) when sorted | depends on the rule |
| Add an edge | O(1) amortized | O(1) | O(1) amortized | rebuild, O(V + E) | — |
| Choose it when | default | dense and small, or many edge tests | you sort or scan all edges: Kruskal | large and fixed | the states do not fit in memory |

**Measured** with 200,000 vertices and 2,000,000 random directed edges (Java 21, one Windows PC): the list took 94 MB, of which part is
the extra edge list that `Graph` keeps, and CSR took 26 MB. One BFS took 125 ms on the list and 21 ms on CSR. Same algorithm, same
O(V + E): the difference is memory layout. Your numbers will differ; the direction will not.

**Quick sizes for a matrix of bits:** 10,000 vertices take 12.5 MB, 1,000,000 take 125 GB.

**Names become numbers at the border.** Algorithms want vertices 0..V−1. Keep one `HashMap<String, Integer>` and one array for the way
back, and do not carry strings through the inner loop.

## 6. Traps in the model

1. **State left out of the vertex** (section 2). The program runs, and is wrong only on some inputs.
2. **Undirected by habit.** "A follows B" is not "B follows A".
3. **One start is not enough.** Real graphs come in several pieces, so loop over all vertices as starts.
4. **Loops and parallel edges** in real data. Decide: allowed, merged or refused.
5. **Fewest edges mistaken for cheapest.** BFS on a weighted graph gives an answer, just not the right one.
6. **Input from strangers** (CWE-400): limit V, E and the visited states, and keep recursion out of the search.
