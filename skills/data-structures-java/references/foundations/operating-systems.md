# Operating systems, through eight small simulators

An operating system shares one machine among many programs and hides the sharing. Almost every part of it is a data structure plus a
policy: a queue and who goes next, a cache and who leaves, a tree of names and the order of writes.

Code: `code/src/main/java/dsa/os/`. The simulators show the ideas; they do not control a real machine. Each one reproduces worked
examples from textbooks and is compared with a slow, obvious version on random input (`ProcessTests`, `MemoryTests`, `StorageTests`).

| # | Topic | Data structure | Class |
|---|---|---|---|
| 1 | CPU scheduling | sorted set, queues by level | `CpuScheduler` |
| 2 | Synchronization | graph of states | `Interleavings` |
| 3 | Deadlock | tables of held and wanted | `Deadlock` |
| 4 | Page replacement | a cache | `PageReplacement` |
| 5 | Address translation | two-level table, LRU map | `VirtualMemory` |
| 6 | Allocation | sorted free list, buddies | `FreeListAllocator`, `BuddyAllocator` |
| 7 | Disk scheduling | sorted requests | `DiskScheduler` |
| 8 | File system | inodes, bitmap, journal | `MiniFileSystem`, `CrashingDisk` |

**Which one do I need?**

| What you see | Look at |
|---|---|
| Small tasks wait behind a large one | 1: convoy |
| Some task never runs | 1: starvation |
| A wrong result once in a thousand runs | 2: race |
| Everything stops and the processor is idle | 3: deadlock |
| A cache that got larger and did not help | 4 |
| The same work is slower over scattered memory | 5: TLB |
| "Out of memory" while memory is free | 6: fragmentation |
| An empty or half-written file after a power cut | 8 |

## 1. CPU scheduling

There is no best policy, because the goals conflict. **Turnaround** (arrival to end) matters for a nightly job, **response** (arrival to
first run) for a person at a keyboard.

*Three jobs of length 24, 3 and 3 arrive together.* First come, first served: they wait 0, 24 and 27, on average 17. Shortest first: 3.
Nothing got faster; only the order changed. This is the **convoy effect**, and it appears in every queue you own.

*Three jobs of length 5.* Round robin with quantum 1 answers after 1 on average and finishes them after 14. Shortest first answers after 5
and finishes them after 10.

- **Shortest remaining time first** has the lowest average turnaround of all policies. It needs lengths that nobody knows, and long
  jobs can starve.
- **Multilevel feedback** (Corbató et al., 1962) learns the length: start every job at the top, move it down when it uses up its
  quantum. Two details decide whether it works. Move all jobs back to the top now and then, or long jobs starve. Count the quantum across
  interruptions, or a job that pauses just before the end keeps its place for ever.
- **Quantum:** too short, and switching eats the time; too long, and round robin becomes first come, first served.

*In your code:* a thread pool with one queue is first come, first served. If some tasks take 10 ms and others 10 minutes, give them
separate pools. Current Linux shares time in proportion to weights instead of using fixed levels.

*Trap:* **priority inversion.** A low-priority thread holds a lock that a high-priority one needs, and a middle one keeps the low one from
running. Remedy: the holder inherits the priority of the waiter.

## 2. Synchronization

`count++` is a read and a write. Two threads can both read 0 and both write 1. A stress test may miss that for years, so
`Interleavings` tries **every** order and returns the shortest one that fails:

```java
record Shared(boolean locked, int inside) { }

List<Step<Shared>> enter = List.of(
        Interleavings.waitUntil("see it free", s -> !s.locked(), s -> s),       // check ...
        Interleavings.step("lock it", s -> new Shared(true, s.inside())),       // ... then act: too late
        Interleavings.step("enter", s -> new Shared(s.locked(), s.inside() + 1)));

var report = Interleavings.explore(new Shared(false, 0), List.of(enter, enter), s -> s.inside() <= 1, 1000);
report.violation(); // both see it free, both lock it, both enter
```

Put the check and the act into one step, as a real lock does with one atomic instruction, and `violation()` is empty.

| Tool | Use it for |
|---|---|
| Atomic variable | one number or reference |
| Mutex | several fields that must change together |
| Semaphore (Dijkstra, 1965) | at most n at a time; "there is an item" |
| Condition variable (Hoare, 1974) | wait until something holds |
| Queue between threads | hand over data and share nothing; try this first |

- **Bounded buffer:** wait for an item, *then* take the lock. The other way round, the consumer sleeps with the lock in its hand, and
  the producer can never bring the item. The test shows this deadlock in two steps.
- Wait in a **loop**: `while (!ready) wait();`. A thread can wake without a reason, or somebody was faster.
- The same check-then-act bug exists outside threads: `if (!exists(path)) create(path)`, or `SELECT` followed by `INSERT`.
- *Limit:* the model assumes that everybody sees the steps in order (sequential consistency; Lamport, 1979). Real machines and compilers
  reorder. Peterson's algorithm (1981) is correct in the model and broken with plain variables. Use the locks of your language.

## 3. Deadlock

Four conditions have to hold together (Coffman et al., 1971). Break one:

| Condition | How to break it |
|---|---|
| Only one at a time | share read-only copies |
| Hold one, wait for the next | take everything at once |
| Nobody can take it away | `tryLock` with a timeout, release, retry after a random pause |
| A circle of waiters | **always lock in one fixed order**; the usual answer |

*Example:* a transfer from A to B locks A, then B. At the same moment a transfer from B to A locks B, then A. Remedy: lock the smaller
account number first, whatever the direction.

- **Avoidance** (`safeOrder`, `mayGrant`): the banker's algorithm grants a request only if everybody could still finish. It needs every maximum
  in advance, so it is rare in practice, but the question is useful: "if all of them now ask for everything, who can finish?"
- **Detection** (`stuck`): databases do this, then cancel one transaction. So your code must be ready to **repeat a transaction**.
- *Not only locks:* tasks that wait for other tasks in the same full thread pool; two processes that each wait for the other to read a
  full pipe.

## 4. Page replacement, and every other cache

On the textbook string `7 0 1 2 0 3 0 4 2 3 0 3 2 1 2 0 1 7 0 1` with three frames, FIFO misses 15 times, LRU 12 and the optimum 9
(Belady, 1966). The optimum needs the future. Use it as a yardstick on a recorded trace: if LRU is close to it, a smarter policy will not help.

- **Belady's anomaly** (1969): on `1 2 3 4 1 2 5 1 2 3 4 5`, FIFO misses 9 times with three frames and **10 with four**. LRU cannot do this,
  because what it keeps in n frames is always part of what it keeps in n + 1.
- **LRU has a cliff:** in a loop over 5 pages with 4 frames, *every* access misses. With 5 frames, only the first five do. One large scan
  can likewise push everything useful out of a cache.
- **Clock** is nearly LRU with one bit per page. It exists because moving a list node on every memory access would cost more than it saves.
- **Thrashing:** when the pages in active use (the working set; Denning, 1968) do not fit, the machine only moves pages. Run fewer
  programs at once; more threads make it worse.

## 5. Address translation

A program sees its own addresses. The upper bits choose a **page**, a table says which **frame** holds it, and the lower bits stay the same:
`0x00403678` is page `0x00403`, offset `0x678`; if the page is in frame `0x12345`, the memory address is `0x12345678`.

- **Why two levels:** a flat table for 32-bit addresses takes 4 MB for each process. With two levels, a small program needs a directory and
  a few tables of 4 KB. It is a tree in which empty parts do not exist. 64-bit systems use four or five levels.
- **Why a TLB:** two levels are two extra memory accesses. With 1 ns for the TLB and 100 ns for memory, an access takes 111 ns at 95 % hits and
  201 ns at 50 %. This is a second reason, besides the data cache, why arrays beat scattered nodes.
- **A page fault is not an error.** It loads a page on first use, grows the stack, and copies a shared page on the first write after `fork`.
- *Trap:* change the table and forget the TLB, and the program still writes to a page that now belongs to somebody else. Every cache has this
  bug: **update the source, then drop the copy.**

## 6. Allocation

`FreeListAllocator` hands out exact sizes; `BuddyAllocator` (Knowlton, 1965) only powers of two.

| | Free list | Buddy |
|---|---|---|
| Waste between pieces (external) | yes | yes: free neighbours that are not buddies cannot join |
| Waste inside a piece (internal) | none here | up to nearly half: 33 bytes take 64 |
| Finding a piece | O(free pieces) | O(log size) steps |
| Joining neighbours | look left and right | flip one bit: `address ^ size` |

- *Example:* ten pieces of 10 bytes fill 100 bytes. Free every second one: 50 bytes are free, and a request for 11 fails.
- First, best and worst fit choose differently, and none always wins. Best fit tends to leave crumbs; worst fit uses up the large pieces.
- **Better than a clever policy:** a pool of equal pieces cannot fragment externally. Or free everything together at the end of a request
  (an arena).
- A garbage collector that moves objects closes the gaps. C, C++ and Rust do not move them.
- Freeing twice, or freeing a pointer into the middle, damages a real heap silently and can be exploited (CWE-415, CWE-761). Here it throws.

## 7. Disk scheduling

Requests `98 183 37 122 14 124 65 67`, arm at 53, 200 tracks: in order of arrival 640 tracks, nearest first 236, SCAN 331, LOOK 299,
C-SCAN 382, C-LOOK 322. Nearest first is short but lets far requests starve; the lift (LOOK) is nearly as good and fair.

An SSD has no arm, so this order does not matter there. Two ideas stay: **sort and combine work before you do it**, and reading one after the
other beats jumping around.

## 8. File systems and power cuts

- The **inode** *is* the file: type, size and block numbers. The name is only an entry in a directory (Ritchie & Thompson, 1974). So a rename
  is cheap for a file of any size, and on Unix a program can go on reading a file that was deleted.
- Creating one file changes a data block, the bitmap, an inode and a directory. A disk writes one block at a time, and the power can fail
  in between.
- The **journal** makes it one step: write copies, *flush*, write "the copies are complete", *flush*, write the real places, *flush*, erase the
  mark. After a crash, repeat it if the mark is there and ignore it if not. Databases call this a write-ahead log.
- **A write is not on the disk until a flush returns.** Before that, any part of the recent writes may survive, in any order. `CrashingDisk`
  does exactly this, and the test lets the power fail at every single step, sometimes again during the repair. Leave out one of the
  flushes, and the test fails.

**Saving a file safely**, in any language (Pillai et al., 2014, found this wrong in many well-known programs):

1. Write a temporary file **in the same folder**, and check that everything was written.
2. `fsync` the file. Without this, the new name can point to an empty file.
3. Rename it over the old one. Readers see the old or the new file, never half of one.
4. `fsync` the folder (on Linux), or the rename itself may be lost.

```python
fd, tmp = tempfile.mkstemp(dir=folder)
with os.fdopen(fd, "wb") as f:
    f.write(data)
    f.flush()              # from Python to the system
    os.fsync(f.fileno())   # from the system to the disk
os.replace(tmp, path)
```

`MiniFileSystem` flushes on every operation, which is safe and slow. Real ones collect many operations, and by default many of them protect their
own structure, not the content of your file. That is why you still have to call `fsync`.

## What to take along

1. Name the policy of every queue and every cache you write. "Whatever the library does" is one too.
2. Ask who can starve, and what a full queue does.
3. A bug that depends on the order of events needs all orders, not more runs.
4. Several changes that belong together need one moment at which they count: a lock, a rename, a commit mark.
5. Measure with your own trace. Every policy here wins on some input.

What programs get wrong about real systems (signals, pipes, sockets, clocks) is the work of the `os-internals` agent. Java details are in
`java-memory-model.md`, attacks through races in `../security/06-concurrency.md`.

Sources: Silberschatz, Galvin & Gagne (2018) and Arpaci-Dusseau & Arpaci-Dusseau (*Operating Systems: Three Easy Pieces*, free at ostep.org)
for the examples; the papers named above are 190–205 in `../sources.md`.
