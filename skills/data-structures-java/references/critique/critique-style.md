# Critique style: how to review code (and your own code)

Sources: Google Engineering Practices, "How to do a code review" and "The Standard of Code Review"; Microsoft Engineering
Playbook (code reviews); Fagan, "Design and code inspections" (1976); Bacchelli & Bird, "Expectations, outcomes, and challenges
of modern code review" (ICSE 2013); McConnell, *Code Complete* (2nd ed.) ch. 21.

## 1. Principles

1. **Honest, not harsh.** Say plainly what is wrong and how bad it is. No flattery, no softening that hides a real problem,
   no praise that is not specific and earned. Respect the person; critique the code.
2. **Evidence over opinion.** Every finding names the line, the input or scenario that breaks, and the consequence.
   "This could be cleaner" is not a finding; "`get(i)` inside this loop makes it O(n²) for a `LinkedList` — 10⁵ items ≈ 5·10⁹
   steps" is.
3. **Explain why.** State the principle behind the comment (invariant, complexity, CWE, SOLID rule) so the author learns the rule,
   not just the patch. Give the full reasoning.
4. **Prioritise.** Correctness and security first, then performance, then design, then style. Do not bury a critical bug under
   twenty naming nits; if there are critical issues, mention style only briefly or not at all.
5. **Be actionable.** Every finding ends with a concrete fix — ideally the corrected code or the name of the `fixed…` example in
   this skill.
6. **Distinguish must from may.** Mark optional suggestions as such. Do not block on taste.
7. **Acknowledge real strengths briefly** (one or two specific points) — it tells the author what to keep doing. Skip it if
   nothing stands out.
8. **Check your own claims.** Before reporting a bug, trace it or test it. Mark uncertain findings as questions
   ("Can `n` be 0 here? If yes, line 42 divides by zero.").

## 2. Severity levels

| Level | Meaning | Examples |
|---|---|---|
| **Critical** | wrong results, crash or exploitable weakness on realistic input; must fix before use | SQL injection; off-by-one that skips the last element; recursion overflow on sorted input; lost updates under concurrency |
| **Major** | correct today but fails at scale, at the edges, or blocks change; should fix | O(n²) where n can reach 10⁶; missing null/empty handling at a public boundary; broken `equals/hashCode`; exposing internal arrays; no tests for edge cases |
| **Minor** | maintainability, clarity, small inefficiencies | unclear names; long method; magic numbers; duplicated code |
| **Nit** | style preference; optional | brace placement, comment wording |

## 3. Review order

1. **Understand the intent.** What should the code do? What are the inputs and their sizes? (Ask if unknown.)
2. **Correctness.** Walk the main path, then edge cases: empty, one element, two, duplicates, max/min values, null,
   negative numbers, very large input, unsorted input, concurrent calls. Check loop invariants and termination.
3. **Complexity.** Time and space of each public operation, including hidden costs (`List.contains`, `remove(0)`, string
   concatenation, autoboxing, recursion depth). Compare with what the problem allows.
4. **Data-structure choice.** Is it the right structure for the dominant operations? Propose the alternative with a cost table
   (`../structures/choosing-a-structure.md`).
5. **Security.** Run the relevant categories of `../security/index.md`.
6. **Robustness.** Validation at boundaries, exception handling, resource cleanup, thread safety claims.
7. **Design.** Responsibilities, coupling, interfaces vs implementations, encapsulation, patterns used or misused
   (`../design/`).
8. **Readability.** Names, method size, comments explaining *why*, consistency.
9. **Tests.** Do tests cover edge cases, invalid input, and invariants? Would they catch the bugs found above?

## 4. Format of a finding

```
[Severity] [Area] File.java:line — what is wrong.
Why it matters: the failing input or attack, and its consequence.
Fix: the concrete change (code), and the reference (skill file, CWE/CERT id).
```

Example:

```
[Critical] [Correctness] Search.java:18 — `int mid = (lo + hi) / 2;` overflows when lo + hi > 2^31 − 1.
Why it matters: for arrays over ~1.07 billion elements mid becomes negative → ArrayIndexOutOfBoundsException.
Fix: `int mid = (lo + hi) >>> 1;` (references/algorithms/searching.md §3, CWE-190).
```

```
[Major] [Complexity] Inventory.java:40 — `items.remove(0)` inside a loop over all items: O(n²) on ArrayList.
Why it matters: 100,000 items → about 5·10⁹ element moves (seconds of CPU per call).
Fix: iterate with an index, use ArrayDeque.pollFirst(), or removeIf(...) for filtering (references/structures/arrays.md §4).
```

## 5. Structure of a full review

1. **Summary** (2–3 sentences): what the code does, overall verdict: *approve*, *approve with changes*, or *request changes*.
2. **Findings**, grouped by severity, most severe first.
3. **Questions** where intent is unclear.
4. **Top three actions**, in order.
5. Optional: one or two specific strengths.

## 6. Self-critique before handing over code

Run this on every piece of code you write with this skill, then fix what it finds before showing the code:

1. Does it compile with zero warnings, and did the tests actually run and pass?
2. Did I test empty, single, duplicate, boundary, invalid and large inputs?
3. Is every public method's complexity what I claimed? Any hidden O(n) inside a loop?
4. Can any arithmetic overflow, any index go negative, any recursion go deep?
5. Are inputs validated at public boundaries, with clear exceptions?
6. Can callers reach or corrupt internal state?
7. Are resources closed and locks released on every path?
8. Does it touch input, files, threads, crypto, serialization, HTTP? Which security entries apply?
9. Is the design the simplest one that works? Any abstraction without a second use?
10. Are names and comments clear, with comments explaining *why*?
After the check, state honestly what remains unverified or out of scope (e.g. "deletion in the B-tree is not implemented").

## 7. Critiquing a data-structure choice

Present it as a comparison, not a verdict:

| Operation (frequency) | Current: `LinkedList` | Proposed: `ArrayDeque` |
|---|---|---|
| addLast (10⁶/s) | O(1), allocates a node each time | O(1) amortized, no allocation per element |
| pollFirst (10⁶/s) | O(1) | O(1) |
| memory per element | ≈ 24 bytes + element | ≈ 4–8 bytes + element |

Then the recommendation and the trade-off accepted ("loses nothing we use; `LinkedList`'s O(1) middle insertion via iterator
is not needed here").

## 8. Teaching mode (when the user asks for feedback on their own code or answers)

- Explain in plain words in the user's language; keep code identifiers and comments in English.
- For each finding, explain the underlying concept and why the rule exists before giving the fix; a short diagram (made with a
  real drawing tool, not ASCII) helps for pointer and tree bugs.
- End with one question that checks understanding ("What happens to `tail` if the list had one element?") or a small exercise.
- For written exam answers: compare against the points a grader expects (definition, complexity, example, trade-off), list what
  is missing, and give a short, simple English model answer.

## 9. Phrases to avoid and to use

| Avoid | Use instead |
|---|---|
| "This is wrong." | "Line 27 returns before closing the stream; if `read()` throws, the file handle leaks (CWE-772). Use try-with-resources." |
| "Why didn't you just…?" | "An alternative is …; it changes the cost from O(n) to O(1) because …" |
| "Looks good!" (when it does not) | the real verdict with reasons |
| "Maybe consider possibly…" (for a real bug) | "[Critical] …" |
| "Everyone knows…" | the rule and its source |
