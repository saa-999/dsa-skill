# Using this skill in any language

The ideas in this skill do not belong to Java. A contract, an invariant, a recurrence, a graph model or a race condition
is the same in every language. Java is the **reference language**: it is explicit about types, interfaces and visibility,
so the design is easy to see in the code.

Sources: the official language and standard-library documentation of each language named here.

## 1. Which language to answer in

1. The language of the user's project, if one is visible (open files, build files, the code they pasted).
2. Otherwise the language the user names.
3. Otherwise Java, and say that the same design carries over.

Do not introduce Java into a project that does not use it, and do not ask which language to use when the project shows it.

## 2. How to port a design

Port in this order. The first four steps contain no syntax, which is why they carry over unchanged.

1. **Contract:** operations, preconditions, postconditions, the cost of each operation.
2. **Representation invariant:** what is always true between operations.
3. **Algorithm and its proof:** the loop invariant and the bound.
4. **Test plan:** edge cases, and a brute-force oracle for random inputs.
5. **Traps of the target language:** go through §4 and §5 line by line. This is where ports break.
6. **Idiom:** write it the way that language's own standard library is written. A Python class with `getSize()` and
   `setSize()` is Java with different punctuation.

Prefer the standard library over a port. Write your own structure only when the library has no equivalent, the exercise
asks for it, or a measurement shows the library version is the problem.

## 3. The same structure in each standard library

| | Java | Python | C++ | JavaScript / TypeScript | C# | Go | Rust |
|---|---|---|---|---|---|---|---|
| Dynamic array | `ArrayList` | `list` | `std::vector` | `Array` | `List<T>` | slice | `Vec` |
| Hash map | `HashMap` | `dict` | `std::unordered_map` | `Map` | `Dictionary` | `map` | `HashMap` |
| Ordered map | `TreeMap` | none (`bisect` on a list) | `std::map` | none | `SortedDictionary` | none | `BTreeMap` |
| Queue / deque | `ArrayDeque` | `collections.deque` | `std::deque` | none (`shift()` can be O(n)) | `Queue<T>` | slice, `container/list` | `VecDeque` |
| Priority queue | `PriorityQueue` (**min**) | `heapq` (**min**) | `std::priority_queue` (**max**) | none | `PriorityQueue` (**min**) | `container/heap` (you define the order) | `BinaryHeap` (**max**) |
| Interface for an ADT | `interface` | `Protocol`, `abc.ABC` | concept, abstract class | `interface` (TypeScript) | `interface` | `interface` | `trait` |
| Unit and random tests | JUnit, jqwik | pytest, Hypothesis | GoogleTest, RapidCheck | `node:test`, fast-check | xUnit, FsCheck | `go test`, its fuzzing | `cargo test`, proptest |

## 4. Traps that change with the language

| | Java | Python | C++ | JavaScript | C# | Go | Rust |
|---|---|---|---|---|---|---|---|
| Integer overflow | wraps silently; `Math.addExact` throws | integers grow, no overflow | signed: undefined behaviour | exact only up to 2⁵³ − 1; use `BigInt` | wraps; `checked` throws | wraps silently | panics in debug, wraps in release; `checked_add` |
| Deep recursion | `StackOverflowError` | `RecursionError`, default limit 1000 | crash | `RangeError` | process dies, cannot be caught | stack grows to a large limit, then fatal | process aborts |
| Default sort stable? | objects: yes | yes | `std::sort`: **no**; `std::stable_sort`: yes | yes, but the default order compares **strings** | `List.Sort`: **no**; `OrderBy`: yes | `sort.Slice`: **no**; `sort.SliceStable`: yes | `sort`: yes; `sort_unstable`: no |
| Hash map iteration order | unspecified | insertion order | unspecified | insertion order | unspecified | deliberately random | random per map |
| Out-of-range index | exception | exception, but `-1` means the last element | undefined behaviour | `undefined`, no error | exception | panic | panic; `get` returns `Option` |
| Equality of keys | `equals` and `hashCode` together | `__eq__` and `__hash__` together | `==` and `std::hash` | objects compare by identity | `Equals` and `GetHashCode` together | `==`; slices cannot be keys | `Eq` and `Hash` together |
| Unsynchronised sharing | data race, stale reads | compound operations still race, even with the GIL | data race: undefined behaviour | one thread, but state changes across `await` | data race | data race; concurrent map writes are fatal | most data races rejected at compile time |

Three of these cause most wrong ports:

- **Heap direction.** A Dijkstra copied from Java to C++ or Rust pops the *farthest* vertex. Reverse the comparison
  (`std::greater`, `std::cmp::Reverse`).
- **Sorting numbers in JavaScript.** `[10, 9, 1].sort()` gives `[1, 10, 9]`. Pass `(a, b) => a - b`.
- **Recursion depth.** A recursive DFS that passes in Java on 5,000 vertices fails in Python at about 1,000.
  The explicit stack in `GraphAlgorithms.dfsOrder` works in every language.

## 5. Security across languages

The files in `../security/` name each weakness by its CWE. The CWE is the part that carries over; the API name is not.
Search the target language for its own version of the dangerous call:

| Weakness | Java example in this skill | The same weakness elsewhere |
|---|---|---|
| SQL injection (CWE-89) | string-built `Statement` | f-strings in Python, template literals in JavaScript |
| Unsafe deserialization (CWE-502) | `ObjectInputStream` | Python `pickle`, `yaml.load` with an unsafe loader |
| OS command injection (CWE-78) | `Runtime.exec` through a shell | `subprocess` with `shell=True`, `child_process.exec` |
| Path traversal (CWE-22) | `new File(base, name)` | `os.path.join`, `path.join`: both accept `..` |

**Not covered by the Java examples.** These classes barely exist in Java, so check them separately:

- C and C++: out-of-bounds write (CWE-787) and read (CWE-125), use after free (CWE-416), double free (CWE-415).
  Build tests with AddressSanitizer and UndefinedBehaviorSanitizer.
- Rust: the same list, inside `unsafe` blocks only.
- JavaScript: prototype pollution (CWE-1321) when untrusted keys such as `__proto__` are merged into objects.
- Python and JavaScript: `eval` on input (CWE-95).

## 6. Critique questions

1. Is the answer in the language of the project, using its idioms and its standard library?
2. Were heap direction, sort stability, integer range and recursion depth checked for this language?
3. Does the test plan of the original design still run, including the brute-force oracle?
4. Was the security review done against the target language, not against Java's API names?
