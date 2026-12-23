# Choosing a data structure

Use this when the right structure is not obvious. Then open the structure's own file for details.

## 1. Ask these questions, in this order

1. **What are the operations, and how often each?** Write them down with rough frequencies (e.g. 10⁶ lookups, 10³ inserts).
   The dominant operation decides.
2. **Do I need order?** None → hashing. Insertion order → list/deque/`LinkedHashMap`. Sorted order or ranges → tree/skip list.
   Priority only → heap.
3. **Access by position, by key, or by property (prefix, range, nearest)?**
4. **How big is n, and does it fit in memory?** Disk-sized → B+ tree / database. Memory-tight → arrays, bitsets, sketches.
5. **What worst case can I afford?** Expected O(1) with adversarial input may not be acceptable (`hash-tables.md` §5).
   Real-time code avoids amortized spikes.
6. **Is the data static or changing?** Static → sort once + binary search, prefix sums, sparse table. Changing → dynamic structures.
7. **Concurrency?** Single thread, confined, or shared (`java-collections.md` §2).
8. **Is there a JDK class that does it?** Prefer it unless you have a measured reason.

## 2. Cheat sheet (average / worst)

| Structure | Access i | Search | Insert | Delete | Min/max | Ordered iteration | Space |
|---|---|---|---|---|---|---|---|
| Array (unsorted) | O(1) | O(n) | O(1)* end / O(n) | O(n) | O(n) | no | n |
| Sorted array | O(1) | O(log n) | O(n) | O(n) | O(1) | yes | n |
| Singly linked list | O(n) | O(n) | O(1) at head | O(1) at head | O(n) | no | ~3n words |
| Doubly linked list | O(n) | O(n) | O(1) at a held node | O(1) at a held node | O(n) | no | ~4n words |
| Stack / queue / deque | ends only | O(n) | O(1)* | O(1)* | O(n) | no | n |
| Hash table | — | O(1) / O(n) | O(1)* / O(n) | O(1) / O(n) | O(n) | no | ~2n–3n |
| BST (unbalanced) | — | O(log n) / O(n) | O(log n) / O(n) | O(log n) / O(n) | O(log n) / O(n) | yes | ~4n words |
| AVL / red-black | — | O(log n) | O(log n) | O(log n) | O(log n) | yes | ~4–5n words |
| Skip list | — | O(log n) exp. | O(log n) exp. | O(log n) exp. | O(1) min | yes | ~2n pointers |
| B-tree | — | O(log n) | O(log n) | O(log n) | O(log n) | yes | 50–100 % full nodes |
| Binary heap | — | O(n) | O(log n) | O(log n) min | O(1) | no | n |
| Trie | — | O(L) | O(L) | O(L) | O(L) | yes | large |
| Union-Find | — | find O(α(n)) | — | — | — | no | n |
| Bloom filter | — | O(k), false positives | O(k) | no | — | no | ~10 bits/elem for 1 % |

`*` amortized. "exp." = expected.

## 3. Problem → structure

| Problem | Structure |
|---|---|
| "Have I seen x?" | `HashSet`; Bloom filter when memory is tight and false positives are acceptable |
| Count occurrences | `HashMap<K, Integer>` with `merge(k, 1, Integer::sum)`; array when keys are small ints |
| Sorted data with inserts, floor/ceiling, ranges | `TreeMap` |
| Top-k / k-th smallest / running median | heap(s) |
| Undo / redo, nested structure, matching brackets | stack |
| Process in arrival order, BFS | queue (`ArrayDeque`) |
| Sliding-window max/min | monotonic deque |
| LRU / LFU cache | `LinkedHashMap` (LRU) or hash map + linked lists |
| Autocomplete / prefix search | trie |
| Many range sums with updates | Fenwick tree |
| Range min/max with updates | segment tree |
| Connectivity as edges are added | Union-Find |
| Shortest path / dependencies / networks | graph + BFS / Dijkstra / topological sort; the full table is in `graph-types.md` §3 |
| Assign people to tasks, find a bottleneck | bipartite matching, maximum flow (`../algorithms/graph-algorithms.md`) |
| Scheduling by time | heap (priority queue) |
| Database index on disk | B+ tree |
| Nearest points | k-d tree (low dimensions), spatial index |
| Huge distinct counts | HyperLogLog |

## 4. Worked example (how to present a choice)

> **Task:** a leaderboard with 10⁶ players: update a score often, show the top 10, show a player's rank.
> **Operations:** update score (very frequent), top 10 (frequent), rank (occasional).
> **Choice:** a balanced tree keyed by (score desc, playerId) for order + a `HashMap<playerId, score>` to find the old
> entry on update. Update = remove old key + insert new key, O(log n). Top 10 = first 10 keys, O(log n + 10). Rank needs
> subtree sizes (order-statistic tree) for O(log n); with plain `TreeMap`, `headMap(key).size()` is O(n).
> **Rejected:** heap — top 1 is cheap, but updates and rank need O(n) search. Sorted array — rank is O(log n) but
> updates shift O(n) elements.
> **Risks:** comparator must break ties by playerId, or players with equal scores overwrite each other in the tree.

Always present: the operations, the choice, the cost of each operation, at least one rejected alternative and why, and
the main risk.
