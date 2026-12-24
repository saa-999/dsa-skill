# Code for the data-structures-java skill

Every class here is real, compiles on Java 17 or newer with zero warnings under `-Xlint:all`, and is covered by tests.
Tests sit in the same package as the code they test (`src/test/java/dsa/linear/LinearTests.java` tests `dsa.linear`, and so
on), so they can call the package-private `checkInvariants()` methods. `dsa.tests.AllTests` runs all of them.

## Layout

| Package | What is inside |
|---|---|
| `dsa.adt` | Abstract data types as interfaces: `Stack`, `Queue`, `SymbolTable`, `OrderedSymbolTable` |
| `dsa.linear` | Dynamic array, linked lists, skip list, stack, queue, ring-buffer deque, classic array patterns |
| `dsa.hash` | Separate-chaining and linear-probing hash maps, LRU cache, Bloom filter |
| `dsa.tree` | Binary tree traversals, BST, AVL, left-leaning Red-Black, B-Tree, Trie, Segment tree, Fenwick tree |
| `dsa.heap` | Binary heap / priority queue |
| `dsa.graph` | Weighted graph, compressed rows, bit matrix and computed graphs; BFS/DFS/Dijkstra/topological sort/Kruskal/Prim, Union-Find; 0-1 BFS, Bellman–Ford, DAG paths, Floyd–Warshall, A*; strong components, bridges, articulation points, bipartite check, Euler path, lowest common ancestor; maximum flow and minimum cut, matching, colouring, PageRank, travelling salesman |
| `dsa.os` | Operating-system simulators: CPU scheduling, every interleaving of small threads, deadlock detection and the banker's algorithm, page replacement, page table with TLB, free-list and buddy allocators, disk scheduling, a journaling file system on a disk that loses power |
| `dsa.ideas` | Small programs behind the chapters on ideas: one question with three representations, finding the smallest failing input, an ugly checkout and its clean version with the same answers |
| `dsa.algo` | Eight sorting algorithms, binary search variants, a small sort benchmark, dynamic programming (knapsack, coins, LCS, edit distance, LIS, matrix chain, Kadane) |
| `dsa.casestudies` | Eight design case studies, each designed before coding (see `references/examples/design-case-studies.md`): leaderboard (order-statistic treap), sliding-window and token-bucket rate limiters, autocomplete trie with cached top-k, versioned key-value store, interval set, LFU cache, running median, timer queue with lazy cancellation |
| `dsa.patterns.*` | The 23 GoF patterns, each tied to a data-structure example |
| `dsa.security` | 122 weaknesses as `vulnerable…` / `fixed…` method pairs, grouped in 13 files |

## Build and run the tests (no Maven, no internet needed)

From this `code/` folder:

```
javac -encoding UTF-8 -d out --release 17 $(find src -name "*.java")
java -cp out dsa.tests.AllTests
```

On Windows PowerShell:

```
javac -encoding UTF-8 -d out --release 17 (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp out dsa.tests.AllTests
```

Run the sorting benchmark:

```
java -cp out dsa.algo.SortBenchmark
```

## Security examples

The `vulnerable…` methods in `dsa.security` exist only to show the mistake next to its fix.
They are never called by production code. Do not copy them anywhere.
