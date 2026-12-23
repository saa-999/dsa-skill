# Review checklists

Use with `critique-style.md`. Each item points to the file that explains it. Tick only what you actually checked.

## 1. Correctness and edge cases
- [ ] Empty input, one element, two elements
- [ ] Duplicates, all-equal input, already sorted, reverse sorted
- [ ] Minimum/maximum values (`Integer.MIN_VALUE`, `MAX_VALUE`, 0, −1), very large n
- [ ] `null` arguments and `null` elements: rejected or handled as documented
- [ ] Loop bounds: half-open `[lo, hi)`, no `<=` on lengths, every loop terminates (write the invariant)
- [ ] After every mutation the representation invariant still holds (`checkInvariants()` exists and is tested)

## 2. Complexity
- [ ] Time of every public operation stated and correct (best/average/worst; amortized where relevant) — `../foundations/complexity-big-o.md`
- [ ] No hidden O(n) inside loops: `List.contains/indexOf/remove(Object)`, `remove(0)`, `get(i)` on linked lists, `String +=`
- [ ] Recursion depth bounded (balanced structure) or replaced by iteration
- [ ] Space: auxiliary arrays allocated once, not per call; no needless boxing in hot paths
- [ ] Growth strategy geometric; shrink at ¼, not ½

## 3. Data-structure specifics
- **Arrays / dynamic arrays** (`../structures/arrays.md`): indexes validated; size arithmetic overflow-safe; vacated slots nulled; internal array never returned.
- **Linked lists** (`linked-lists.md`): head/tail/size consistent on first/last/only element; next saved before overwrite; removed nodes cleared; no unbounded walks on possibly cyclic data.
- **Stacks/queues** (`stacks-queues-deques.md`): correct end used; empty behaviour documented; ring-buffer index wraps without `%` on negatives; bounded when fed by untrusted producers.
- **Hash tables** (`hash-tables.md`): `equals`/`hashCode` consistent; keys immutable; index never negative; load factor bounded; flooding defence if keys are attacker-chosen; no reliance on iteration order.
- **Trees** (`trees-binary-trees.md`, `search-trees.md`): balanced or iterative; comparator is a total order with tie-breaks; cached fields (height/size/color) updated bottom-up after rotations; BST check uses min/max bounds.
- **Heaps** (`heaps-priority-queues.md`): heapify O(n) for bulk builds; comparator overflow-safe; nobody iterates expecting sorted order; no mutation of priorities in place.
- **Graphs** (`graphs.md`, `graph-types.md`): the vertex holds everything the next step depends on; loops, parallel edges and several components handled; computed graphs have a limit on states; representation fits density; BFS marks on enqueue; Dijkstra only with non-negative finite weights; DFS iterative for large graphs; vertex ids validated.
- **Union-Find** (`disjoint-set.md`): union by rank/size and path compression both present; `find` iterative.

## 4. Java specifics
- [ ] Generics: no raw types; `Comparable<? super K>`; unchecked casts confined and justified — `../design/project-structure.md` §3
- [ ] `equals`/`hashCode`/`compareTo` contracts; records for value types — `../design/class-design.md` §5
- [ ] Strings compared with `equals`, boxed values with `Objects.equals`, arrays with `Arrays.equals`
- [ ] Exceptions: specific types; never swallowed; no `return` in `finally`; messages without secrets — `../security/05-null-and-exceptions.md`
- [ ] Resources in try-with-resources; locks released in `finally`
- [ ] Fail-fast iterators; no modification during for-each
- [ ] Immutability where possible; defensive copies of mutable inputs/outputs
- [ ] Compiles with `-Xlint:all` and zero warnings

## 5. Concurrency (only if shared between threads) — `../security/06-concurrency.md`
- [ ] Thread-safety documented (immutable / thread-safe / not thread-safe)
- [ ] Compound actions atomic (`compute`, `merge`, locks), shared flags `volatile`
- [ ] Consistent lock ordering; private lock objects; no blocking while holding locks
- [ ] Bounded pools and queues

## 6. Security quick scan — `../security/index.md`
- [ ] Input reaching SQL/shell/LDAP/XPath/XML/paths/regex/templates? (S01)
- [ ] Arithmetic or casts on input-derived numbers? (S02)
- [ ] Input controls sizes, key sets, nesting depth, sort order? (S03)
- [ ] Internal state reachable by callers? (S04)
- [ ] Error paths fail closed and leak nothing? (S05)
- [ ] Deserialization, file handling, uploads, archives? (S07, S08)
- [ ] Randomness, hashing, encryption, TLS? (S09)
- [ ] Every action authorized per object? Sessions, passwords, secrets? (S10)
- [ ] HTML output, redirects, headers, CORS, cookies, outbound fetches? (S11)
- [ ] Logging of input or secrets? Security events logged? (S12)
- [ ] Dependency versions, integrity, debug flags, defaults? (S13)

## 7. Design — `../design/oop-and-solid.md`, `../design/gof/`
- [ ] Each class has one responsibility you can state in a sentence
- [ ] Clients depend on interfaces (ADT) not implementations
- [ ] Inheritance only for true "is-a" with designed-for-extension parents; otherwise composition; classes `final` by default
- [ ] Patterns justified by a real variation; participants named in domain terms; known pattern risks checked
- [ ] No god classes, no speculative generality, no duplicated logic
- [ ] A design exists and the code matches it: dominant operations named, at least two candidates costed, decision
      written down, invariants stated (`../design/design-before-code.md`; full 20-question gate in §3)
- [ ] When reviewing someone else's code with no design: reconstruct the design (what operations, what structure,
      what invariant) and ask whether a cheaper or simpler candidate was missed (`../design/design-approaches.md`)

## 8. Tests — `../design/class-design.md` §8
- [ ] Edge cases from §1, invalid input (`assertThrows`)
- [ ] Differential test against a JDK reference with a seeded random generator
- [ ] Invariant check after random operation sequences
- [ ] Performance sanity check for claimed complexity (e.g. tree height on sorted input)
- [ ] Tests would have caught the bugs found in this review

## 9. Documentation
- [ ] Class Javadoc: representation, invariants, cost table, thread safety, null policy
- [ ] Method Javadoc: contract, exceptions, complexity
- [ ] Comments explain decisions and proofs, not what the next line does

## 10. Before submitting a course project (for example IT245)
- [ ] The program runs from a clean checkout with the documented command
- [ ] Every algorithm's complexity is stated and justified (with the recurrence or sum)
- [ ] Measurements: machine, JDK, sizes, runs, median; input shapes (random, sorted, reversed, duplicates) — `../algorithms/sorting.md` §6
- [ ] Results explained with theory, anomalies discussed
- [ ] Code formatted, warnings fixed, no dead code, sources of borrowed ideas cited
