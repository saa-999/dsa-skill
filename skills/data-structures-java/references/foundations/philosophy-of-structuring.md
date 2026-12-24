# The philosophy of structuring data

Twelve ideas that stay true in every language. Each one has an example, a question to ask, and the point where it stops being true.
To pick a concrete structure, use `../structures/choosing-a-structure.md`; this file is about why the picking works.

| # | Idea | Ask |
|---|---|---|
| 1 | A structure is a bet on future questions | What will be asked, and how often? |
| 2 | Work moves, it does not disappear | When do I want to pay? |
| 3 | Order is stored work | How much order do I really need? |
| 4 | You cannot know what you did not store or ask | How many bits does the answer have? |
| 5 | The invariant is the structure | What is always true here? |
| 6 | Meaning and layout are two things | Could I change the layout without telling anybody? |
| 7 | Every fact has one home | If this changes, how many places change? |
| 8 | The shape decides which mistakes are possible | How many states can it have, and how many make sense? |
| 9 | Distance costs | What lies next to what, when it is read? |
| 10 | A value, a thing and its history are different | Is it equal, or the same one? |
| 11 | Big structures are small ones combined | Which two halves does this need? |
| 12 | Data outlives code | Who reads this in five years? |

## 1. A structure is a bet on future questions

Data has no natural shape. *A phone book sorted by name* answers "what is Sara's number?" at once and "whose number is this?" only by reading
everything. Nothing is wrong with the book; it was built for another question.

So start with the questions, and the shape follows. Often it goes further: with the right tables, the algorithm is nearly obvious (Brooks,
1995; Pike, 1989).
- *Limit:* when nobody knows the questions yet, keep the raw facts in a plain form and build shapes from them later.

## 2. Work moves, it does not disappear

"Change one value" and "sum a range", for 1024 values. `dsa/ideas/WhenToPay.java` counts the cells that are touched in the worst case:

| Representation | Change | Sum | You pay |
|---|---|---|---|
| Plain array | 1 | 1024 | at the question |
| Prefix sums | 1024 | 2 | at the change |
| Fenwick tree | 21 | 10 | a little on both sides |

None is the best. A report that runs once a night wants the first; a chart that is read all day over fixed data wants the second. An index, a
cache and a materialized view are the same trade. For storage this is known as the RUM conjecture: among **r**ead, **u**pdate and **m**emory cost, you
can push down two, and the third goes up (Athanassoulis et al., 2016).
- *Limit:* some designs are simply worse on every side. First remove those, then trade.

## 3. Order is stored work

Unsorted, heap, sorted: three amounts of order. A heap knows only the smallest, and that is why it is cheap to keep. **Keep the least order that
answers your question.**
- *Example:* the ten largest of a million numbers. Sorting orders 999,990 numbers nobody asked about. A heap of ten looks at each number once.
- *Limit:* with a small n, sort. It is one line, and everybody can read it.

## 4. You cannot know what you did not store or ask

A yes-or-no question gives at most one bit (Shannon, 1948). A million items can be in 1,000,000! orders, so sorting them by comparisons needs about
18.5 million questions, however clever you are. That number is the lower bound n log n.

It also works backwards: **to beat a bound, find information that it did not count.** Counting sort is faster because it uses the value as an address
and does not compare. A Bloom filter is smaller than the set because it is allowed to be wrong.

## 5. The invariant is the structure

An array is a heap because `a[parent] <= a[child]`, not because of its type. Everything a structure can do quickly follows from what is always true in it.
- *Example:* binary search never checks that the array is sorted. Append one value at the end, and it gives wrong answers without an error.
- In practice: write the invariant in one sentence. Every method may rely on it and has to leave it true. If you cannot write the sentence,
  you do not have a structure yet (`../design/class-design.md`).

## 6. Meaning and layout are two things

"A set of numbers" is the meaning. A sorted array, a tree or a bitmap is the layout. Users should see only the first (Liskov & Zilles, 1974;
Parnas, 1972).
- *Example:* the fraction 1/2 can be stored as 1/2, 2/4 or 0.5. If equality compares the stored numbers, 1/2 and 2/4 differ, and the layout has
  leaked into the meaning.
- *Limit:* cost leaks. A list that takes O(n) for `get(i)` has the same meaning as an array and stops your program anyway. So the
  complexity belongs to the promise.

## 7. Every fact has one home

If a customer's address is in every order row, a move changes a thousand rows, and one is forgotten. Codd (1970) built the relational model
on removing such dependencies.

Copies are allowed under one condition: say which one is the **truth** and how the others are rebuilt from it. A cache, an index and a counter are
copies.
- *Example:* a `likes` column beside a `likes` table. The table is the truth, the column may be recomputed at any time, and a nightly check
  compares them.
- *Limit:* the address **on an invoice** is not a copy. It is a different fact: where it was sent on that day.

## 8. The shape decides which mistakes are possible

Count the states. Three flags `loading`, `failed`, `done` have 8 combinations, of which perhaps 3 make sense; the other 5 are bugs waiting for
somebody. One field with 3 values cannot be wrong. More in `../design/design-approaches.md` §13.
- *Ask it for collections too:* may the list be empty? If not, "first element plus rest" says so. May there be duplicates? Then a set lies.
- *Limit:* rules that depend on other data ("the seat is free") cannot live in a type. Check them at the moment they count.

## 9. Distance costs

On paper every memory access costs the same. In the machine, the neighbour of what you just read is nearly free, and a random place is not
(Drepper, 2007). The same rule repeats at every scale: cache, disk, another computer.
- *Example:* a list of 100 orders on the page, and one query for the customer of each: 101 trips to the database. One query with a join: one trip. The
  "n + 1" problem is a linked list over a network.
- **Store together what is read together.** *Limit:* two readers with different needs want different neighbours. Then you are back at idea 2.

## 10. A value, a thing and its history are different

- A **value** is equal to every other value like it: 5 euros, a date. Make it unchangeable and share it freely.
- A **thing** stays the same while its parts change: a customer, an account. Compare it by its identity.
- Its **history** is what happened: +100, −30. The balance 70 is a summary, and from a summary you cannot get back to the history.

*Example:* two people with the same name are not one customer, and one customer who changes the name is not a new one. *Classic bug:* put a
changeable thing into a hash set by its contents, change it, and it is still inside but cannot be found.
- Keep the history when somebody will ask "why?" or "since when?". *Limit:* it grows for ever, and people have a right to be deleted from it.

## 11. Big structures are small ones combined

There are only two ways to say "next": it lies beside me (array), or I know where it is (reference). All others are mixtures.
- A hash map finds and a linked list orders: together an LRU cache. An array of blocks: a deque. Arrays inside a tree: a B-tree.
- When no structure fits, name the two needs and take one structure for each. The price is a new invariant: **both halves always hold the same
  elements.** Change them only in one place.

## 12. Data outlives code

You can replace a program this evening. The files it wrote last year stay. Programs that are used have to change (Lehman, 1980), and the
data has to survive every version.
- Put a version number into every format. Let old readers ignore new fields. Never give an old field a new meaning.
- *Example:* a field `size` in centimetres is filled with inches from version 3 on. Nothing fails, and half of the data is wrong for ever. A new field
  `size_mm` would have cost one line.
- During an update, old and new programs run at the same time. Add first, move the readers, and remove last.

## The ideas at work: "show unread messages"

A chat shows the number of unread messages in each conversation. The obvious field is `unread`, increased for each message (idea 1: right for the
question). Then two devices read the same conversation, one message arrives twice, and the number is wrong and stays wrong.

- Idea 7: what is the fact? Not the number. It is **how far this person has read**: `last_read = 4711`.
- Idea 8: a position cannot be wrong by one. It can only be old, and the larger one always wins, in any order and however often it arrives.
- Idea 2: the count is now computed at the question: messages after 4711. If that is too slow, store a count too, **as a copy**, and
  recompute it when the position moves.

The change was not a faster structure but a better fact.

Sources: named in the text; full details in `../sources.md` (130, 131, 136, 151, 206–208, 220, 222). Example code: `dsa/ideas/WhenToPay.java`.
