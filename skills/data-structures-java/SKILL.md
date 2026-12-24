---
name: data-structures-java
description: "Use before answering any question about data structures, algorithms or Big O, and before designing, writing or reviewing code in any language, even when the answer seems obvious. Examples: which structure fits (TreeMap or HashMap), design a leaderboard, a cache or a class, prove a cost, pick a design pattern, review code for quality or security. Gives the required design steps, costed alternatives, tested code, the 23 GoF patterns, 122 known weaknesses with fixes, and sources. Java is the reference language of its examples."
---

# Data Structures — map of the skill

This file is a map. It holds the rules that always apply and tells you which file to open.
Do not load every file. Open only the files the current question needs.

**This skill is for every language.** The examples are in Java because it shows contracts, types and visibility clearly.
Answer in the language of the user's project; use Java only when no other language is visible. How to carry a design over,
and which traps change on the way: `references/foundations/languages.md`.

All paths below are relative to this skill's folder.

## Always-on rules

1. **Design before you code. No code is written before its design.** For every request that ends in code, first
   follow `references/design/design-before-code.md`: understand the problem (operations, frequencies, sizes,
   constraints), write the contract, cost **at least two candidate designs** in a table, pick one and say why
   (name the dominant operation), write the invariants, and pass the design review gate (§3 of that file).
   Then show the design to the user before the code, in the short form of §5 of that file. For a tiny function the
   design is a few lines; it is never skipped, only shortened. Generate candidates with
   `references/design/design-approaches.md` and `references/structures/choosing-a-structure.md`.
2. **Show the math when it matters.** Any Big O claim beyond the obvious gets a one-line justification
   (a recurrence, a sum, or an amortized argument). Tools are in `references/foundations/math-toolkit.md`.
3. **Write code the way this skill's code is written**, in the idiom of the target language: an interface for the abstract
   data type, invariants checked, inputs validated, English comments that explain *why*, not *what*.
   In Java that means Java 17+, generics and no raw types.
   Full conventions: `references/design/project-structure.md` and `references/design/class-design.md`.
4. **Security is part of correctness.** Every piece of code that touches input, sizes, indexes, files, threads,
   hashing or serialization is checked against `references/security/index.md`.
5. **Teach with examples.** Every explanation includes at least one concrete example: a worked trace, a short
   snippet from `references/examples/worked-examples.md`, or a case study from
   `references/examples/design-case-studies.md`. Prefer real code from `code/` over code written from memory.
6. **Cite sources.** Name the source of a bound, rule or definition in a short form ("CLRS ch. 17", "Pugh 1990",
   "CERT OBJ05-J"). The full list of 225 sources is `references/sources.md`. Never invent page numbers or quotes.
7. **Critique your own code before you hand it over**, using `references/critique/critique-style.md`.
   When asked to review someone's code, use the same file and `references/critique/review-checklists.md`.
8. **Explaining to the user:** answer in the language they write in, in plain, clear words, with the full reasoning behind
   each idea: the "why" is what makes a concept stay. In Arabic too, write simply,
   avoid jargon-heavy wording, and keep code identifiers and code comments in English.
   For diagrams use real drawing tools, never ASCII art. For written exam answers in English, keep sentences short and simple.

## Where to look

| The question is about | Open | Working code |
|---|---|---|
| Big O, Ω, Θ, best/average/worst, amortized cost, analysing a loop | `references/foundations/complexity-big-o.md` | — |
| Sums, logs, recurrences, Master Theorem, induction, loop invariants, probability for hashing | `references/foundations/math-toolkit.md` | — |
| Why arrays beat linked lists in practice, object size, boxing, cache | `references/foundations/java-memory-model.md` | — |
| Arrays, dynamic arrays, 2D, sparse, circular buffers, strings, array problem patterns | `references/structures/arrays.md` | `code/src/main/java/dsa/linear/DynamicArray.java`, `ArrayPatterns.java` |
| Singly, doubly, circular linked lists, skip lists | `references/structures/linked-lists.md` | `dsa/linear/SinglyLinkedList.java`, `DoublyLinkedList.java`, `SkipList.java` |
| Stacks, queues, deques, ring buffers | `references/structures/stacks-queues-deques.md` | `dsa/linear/ArrayStack.java`, `LinkedQueue.java`, `CircularDeque.java` |
| Hash tables, collisions, load factor, LRU cache, Bloom filter | `references/structures/hash-tables.md` | `dsa/hash/ChainingHashMap.java`, `LinearProbingHashMap.java`, `LRUCache.java`, `BloomFilter.java` |
| Trees in general, binary trees, traversals | `references/structures/trees-binary-trees.md` | `dsa/tree/BinaryTreeTraversals.java` |
| BST, AVL, Red-Black, Splay, Treap | `references/structures/search-trees.md` | `dsa/tree/BinarySearchTree.java`, `AVLTree.java`, `RedBlackTree.java` |
| B-Tree, B+ Tree, disk-based indexes | `references/structures/b-trees.md` | `dsa/tree/BTree.java` |
| Heaps and priority queues | `references/structures/heaps-priority-queues.md` | `dsa/heap/BinaryHeap.java` |
| Tries and radix trees | `references/structures/tries.md` | `dsa/tree/Trie.java` |
| Segment tree, Fenwick tree, interval tree, sparse table | `references/structures/range-query-trees.md` | `dsa/tree/SegmentTree.java`, `FenwickTree.java` |
| **Is my problem a graph?** Modelling vertices and states, types of graphs, representations, which algorithm fits | `references/structures/graph-types.md` | `dsa/graph/Graph.java`, `CompressedGraph.java`, `AdjacencyMatrix.java`, `ImplicitGraph.java` |
| Graph basics: BFS, DFS, Dijkstra, topological sort, MST | `references/structures/graphs.md` | `dsa/graph/GraphAlgorithms.java` |
| 0-1 BFS, Bellman–Ford, Floyd–Warshall, A*, strong components, bridges, Euler path, LCA, maximum flow, minimum cut, matching, colouring, PageRank, travelling salesman | `references/algorithms/graph-algorithms.md` | `dsa/graph/ShortestPathAlgorithms.java`, `AStar.java`, `Connectivity.java`, `EulerPath.java`, `LowestCommonAncestor.java`, `FlowNetwork.java`, `BipartiteMatching.java`, `GraphColoring.java`, `PageRank.java`, `TravellingSalesman.java` |
| Union-Find (disjoint sets) | `references/structures/disjoint-set.md` | `dsa/graph/DisjointSet.java` |
| Operating systems: scheduling, races, deadlock, paging and caches, address translation, allocation, disks, files that survive a power cut | `references/foundations/operating-systems.md` | `dsa/os/*.java` |
| k-d trees, suffix arrays, bitsets, persistent structures, ropes | `references/structures/specialized.md` | — (uses JDK where possible) |
| **Any language other than Java**: porting a design, the matching library type, traps that change (heap direction, sort stability, overflow, recursion) | `references/foundations/languages.md` | — |
| Which JDK class to use and how it works inside | `references/structures/java-collections.md` | — |
| Picking the right structure for a problem | `references/structures/choosing-a-structure.md` | — |
| **Why structures work**: twelve ideas about time, order, information, invariants, one home for each fact, identity, data that outlives code | `references/foundations/philosophy-of-structuring.md` | `dsa/ideas/WhenToPay.java` |
| Sorting algorithms, stability, comparing sorts | `references/algorithms/sorting.md` | `dsa/algo/Sorts.java`, `SortBenchmark.java` |
| Binary search and its variants | `references/algorithms/searching.md` | `dsa/algo/Searching.java` |
| Dynamic programming: the four steps, memo vs table, knapsack, coins, LCS, edit distance, LIS, matrix chain | `references/algorithms/dynamic-programming.md` | `dsa/algo/DynamicProgramming.java` |
| **The required design phase**: problem analysis, contract, candidate table, decision record, design review gate, design document template | `references/design/design-before-code.md` | — |
| **Design approaches** (21): brute force first, paradigms, stepwise refinement, spec first, contracts, invariants, composing and augmenting structures, information hiding, TDD, property-based tests, immutability, type-driven, state machines, generics, data-oriented, functional core, concurrency, CRC, hexagonal | `references/design/design-approaches.md` | — |
| **Design case studies** (8, requirements → candidates → decision → tested code): leaderboard, rate limiter, autocomplete, versioned store, interval set, LFU cache, running median, timer queue | `references/examples/design-case-studies.md` | `dsa/casestudies/*` |
| **Worked examples** (36 short problems, designed then coded) for arrays, hashing, stacks, queues, lists, trees, heaps, graphs, DP | `references/examples/worked-examples.md` | — |
| Full list of sources (books, papers, specs, courses) | `references/sources.md` | — |
| **Thinking like an engineer**: the problem behind the request, estimates, trade-offs, failure, debugging, a complete example | `references/design/engineer-thinking.md` | `dsa/ideas/SmallestFailure.java` |
| **Clean code**: names, functions, comments, errors, abstraction, cleaning up an ugly function step by step, when not to | `references/design/clean-code.md` | `dsa/ideas/CheckoutBefore.java`, `CheckoutAfter.java` |
| OOP principles, SOLID, coupling and cohesion | `references/design/oop-and-solid.md` | — |
| Packages, interface vs implementation, generics, iterators, exceptions, test layout | `references/design/project-structure.md` | `dsa/adt/*` |
| Designing one class: contracts, invariants, equals/hashCode, immutability | `references/design/class-design.md` | — |
| GoF principles (program to an interface, composition over inheritance, causes of redesign) | `references/design/gof/gof-foundations.md` | — |
| Creational patterns (Abstract Factory, Builder, Factory Method, Prototype, Singleton) | `references/design/gof/creational.md` | `dsa/patterns/creational/*` |
| Structural patterns (Adapter, Bridge, Composite, Decorator, Facade, Flyweight, Proxy) | `references/design/gof/structural.md` | `dsa/patterns/structural/*` |
| Behavioral patterns (Chain of Responsibility … Visitor) | `references/design/gof/behavioral.md` | `dsa/patterns/behavioral/*` |
| Which patterns live inside data structures and the JDK | `references/design/gof/patterns-in-data-structures.md` | — |
| Any security question, or reviewing code for weaknesses | `references/security/index.md` (then the category file it points to) | `dsa/security/S01…S13*.java` |
| How to critique code, severity, feedback format | `references/critique/critique-style.md` | — |
| Ready-made review checklists | `references/critique/review-checklists.md` | — |

Code paths in the table that start with `dsa/` live under `code/src/main/java/`.
Tests mirror the packages under `code/src/test/java/dsa/` (same package as the class they test, so they can call the
package-private `checkInvariants()` methods); the runner is `dsa.tests.AllTests`. How to build and run: `code/README.md`.

## How to answer a question about one data structure

Use this order, and skip parts the question does not need:

1. What it is, in one or two sentences, and the problem it solves.
2. How it is laid out in memory (draw it with a real diagram tool when a picture helps).
3. Operations table: time (best / average / worst) and space.
4. The math behind the key bounds.
5. Strengths, weaknesses, and when *not* to use it.
6. Common bugs and security traps.
7. The code: for Java, from `code/` (read the file, do not rewrite it from memory); for another language, port that file with
   `references/foundations/languages.md`. Then walk through the important parts.
8. A short self-critique or a question that checks understanding.

## How to write new code with this skill

**Phase 1: design (no code yet)** — `references/design/design-before-code.md`

1. Understand the problem: inputs, outputs, sizes, operations and how often each runs, constraints, two worked examples.
2. Write the contract: interface, preconditions, postconditions, complexity of every public method.
3. Generate at least two candidates (`references/design/design-approaches.md`) and cost them in a table.
4. Decide, and write a short decision record: why this one, and when to revisit.
5. Detail it: representation invariant, abstraction function, algorithm sketch with loop invariants, proof of each
   bound, error behaviour, security review, test plan with a brute-force oracle.
6. Pass the 20-question design review gate. If any answer is "no", go back.

**Phase 2: code**

7. Implement inside-out: interface, `checkInvariants()`, private helpers, public methods, iterator.
8. Validate every argument at the public boundary. Fail fast with a clear exception.
9. Test: empty, one element, two elements, duplicates, boundaries, large random input compared against a JDK
   reference or the brute-force oracle, with `checkInvariants()` after each batch.
10. Run the self-critique, and check the code still matches the design (update the design if it changed).

**How the answer looks:** design first (assumed requirements, candidate table, decision, invariants), then the code,
then the self-critique. `references/examples/design-case-studies.md` shows eight complete examples of this shape.

## Twenty specialists

`agents/` holds twenty short briefs, one per job. When the skill is installed as a Claude Code plugin, they are real agents named
`java-dsa-skill:<name>`, and `/java-dsa-skill:team` picks three to six of them for a task and merges their reports. Everywhere
else, open `agents/<name>.md` and follow it as your own brief, or give it to a general agent.

| Agent | Job | May change files |
|---|---|---|
| `problem-framer` | Goal, sizes, limits, contradictions and open questions | no |
| `structure-selector` | Three candidate structures, costed on the real operations | no |
| `graph-modeler` | Vertex, edge, representation and algorithm | no |
| `api-designer` | Contracts, errors, retries, limits, room to change | no |
| `design-skeptic` | Attacks a design before it is built | no |
| `implementer` | Code that meets a contract, proved by running it | yes |
| `test-engineer` | Tests that find bugs | yes |
| `debugger` | The root cause, then the fix | yes |
| `refactorer` | Better shape, same behaviour | yes |
| `clean-code-reviewer` | Equality, exposed state, errors, structure (S04, S05) | no |
| `complexity-prover` | Proves or disproves a claimed cost | no |
| `performance-engineer` | Measures, changes one thing, measures again | yes |
| `memory-analyst` | Leaks, growth without a limit, layout | no |
| `os-internals` | What the operating system really promises | no |
| `concurrency-auditor` | Races, deadlocks, lost updates (S06) | no |
| `injection-auditor` | Untrusted input that gets executed (S01, S07, S11) | no |
| `crypto-auth-auditor` | Who may do what, and secrets (S09, S10, S12) | no |
| `resource-abuse-auditor` | Small requests with a large cost (S02, S03, S08) | no |
| `supply-chain-auditor` | What enters the build (S13) | no |
| `lesson-keeper` | Keeps the ibrah lessons useful | lessons only |

Use one specialist for a narrow question and the team for a wide one. For a quick question, answer it yourself.

The plugin has four more commands: `/java-dsa-skill:premortem` finds out why a plan would fail, `/java-dsa-skill:attack-lab` proves a
suspected weakness with a local test, `/java-dsa-skill:big-o` measures how the cost of real code grows, and
`/java-dsa-skill:graph-view` draws a graph and walks through an algorithm on one offline page.

## Sources this skill is built on

Full list with what each is used for: `references/sources.md` (225 books, papers, specifications and courses). The main ones:

CLRS *Introduction to Algorithms* (4th ed.), Sedgewick & Wayne *Algorithms* (4th ed., Java), Goodrich, Tamassia & Goldwasser
*Data Structures and Algorithms in Java* (6th ed.), Knuth *TAOCP*, Bloch *Effective Java* (3rd ed.), the Java SE API docs and OpenJDK source,
Gamma, Helm, Johnson & Vlissides *Design Patterns* (the GoF book; page numbers in the pattern files refer to it),
the SEI CERT Oracle Coding Standard for Java, OWASP Top 10:2025, the 2025 CWE Top 25, and the original papers named in each file.
