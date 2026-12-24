---
name: big-o
description: Measures how the cost of real code grows, in any language, and checks a claimed Big O such as O(n log n) against it. Use when the user asks for the Big O of code that can run, doubts a claimed complexity, or wants to know why something gets slow with more data.
---

# big-o: measure the growth, then explain it

The program runs with n, 2n, 4n and so on. It then says which growth fits, and admits when the data cannot decide. It works with any
language, needs Node.js 20 or newer, and uses no other package.

```
node "${CLAUDE_SKILL_DIR}/scripts/big-o.mjs" --expect "n log n" -- python driver.py {n}
```

Run it directly. It can work even where its folder may not be listed or read, so do not replace it with a timing loop of your own.
`{n}` becomes the size. Leave out `--expect` when nothing is claimed. `--help` lists the other options.

## Steps

1. **Read the code first** and write down the growth you expect, and for which input. Say what n is; with two sizes (rows and columns,
   nodes and edges), fix one and grow the other.
2. **Write a small driver.** It takes n, builds an input of that size, and calls the user's real code once. Do not copy the code into the
   driver, and do not change the project's files. A short driver needs no file:

   ```
   node "${CLAUDE_SKILL_DIR}/scripts/big-o.mjs" --expect "n log n" -- node -e "const f = require('./src/x.js').f; const n = +process.argv[1]; const a = Array.from({ length: n }, (_, i) => i); const t = performance.now(); f(a); console.log('cost=' + (performance.now() - t))" {n}
   ```

   With `python -c`, n is `sys.argv[1]`. For a language that must be compiled, compile once and run the program with `{n}`. A driver that
   needs a file gets one new file, which you delete at the end.
3. **Choose the input on purpose.** The worst case and a usual case are two measurements. Sorted, reversed, all equal and all different are
   the first ones to think of. A fixed seed makes random input repeatable.
4. **Let the driver print `cost=<number>`** where you can: counted steps, or its own time in milliseconds around the call alone.
   Steps are exact, so they show the growth with small sizes. Without that line the whole run is timed, start-up and input included,
   and building the input must then be cheaper than the work itself.
5. **Run it** for each input, one run at a time: two at once disturb each other.
6. **Compare with step 1.** If they differ, find out why before you answer: a hidden loop in a library call, a warm-up, a cache, or a wrong
   expectation.

## Reading the result

| It says | It means | Tell the user |
|---|---|---|
| HOLDS | The growth is not faster than claimed, for this input | Which input was tried |
| POSSIBLE | The claim fits, and so does something faster | What the code says, since the numbers cannot decide |
| BROKEN | The growth is faster than claimed | The line that causes it, and a fix |
| Not enough data | The start-up hides the work | Nothing yet: use larger sizes or print `cost=` |

A measurement is **not a proof**. It cannot tell n from n log n by time alone, and it says nothing about inputs you did not try. Never turn
"HOLDS" into "it is proven": the reason must come from the code.

## Answer

In the user's language: what n is, the growth and why the code has it, the input you measured, two or three rows of the table, and what
the measurement leaves open. Delete a driver file afterwards, unless the user wants to keep it.
