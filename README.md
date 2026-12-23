<p align="center">
  <img src="assets/logo.png" alt="java-dsa-skill logo: a binary tree with one search path highlighted" width="180">
</p>

# java-dsa-skill

A Claude skill for data structures and clean code in any language. It makes Claude design before it codes: understand the
problem, cost at least two candidate designs, decide, write down the invariants and pass a design review, and only then
write the code. It also backs Big O claims with the math, keeps the code to one consistent design, checks it against
122 known security weaknesses, teaches through worked examples, cites its sources, and reviews code with a fixed
severity scale.

The examples are in Java because it shows contracts and types clearly. The skill answers in the language of your project,
and [`languages.md`](skills/data-structures-java/references/foundations/languages.md) lists what changes when a design
moves to Python, C++, JavaScript, C#, Go or Rust.

The skill has three parts. `SKILL.md` is a short map that tells the model which file to open for a question. The
`references/` folder holds 51 explanation files, including a list of 176 sources. The `code/` folder is a separate Java 17 project with real
implementations and tests, so the model reads working code instead of writing it from memory.

## What it covers

| Area | Contents |
|---|---|
| Any language | How to port a design, the matching library type in seven languages, and the traps that change (heap direction, sort stability, integer overflow, recursion depth) |
| Foundations | Big O, Ω and Θ; best, average and worst case; amortized analysis; sums, recurrences and the Master Theorem; how Java lays out objects in memory |
| Data structures | Dynamic arrays, linked lists, skip lists, stacks, queues and ring buffers, hash tables, LRU caches, Bloom filters, BST, AVL and red-black trees, B-trees, heaps, tries, segment and Fenwick trees, graphs, union-find |
| Algorithms | Eight sorting algorithms with a small benchmark, binary search and its variants, dynamic programming (knapsack, coin change, LCS, edit distance, longest increasing subsequence, matrix chain) |
| Design process | A required design phase before any code (problem analysis, contract, candidate table, decision record, 20-question review gate, design document template) and 21 design approaches, each with a Java example |
| Design | OOP and SOLID, package layout, class contracts and invariants, the 23 GoF patterns with one Java example each |
| Examples | Eight design case studies with tested code (leaderboard, rate limiters, autocomplete, versioned store, interval set, LFU cache, running median, timer queue) and 36 short worked examples |
| Security | 122 weaknesses, each with its CWE and SEI CERT rule where one exists, and a pair of Java methods: one vulnerable, one fixed |
| Review | A critique style with severity levels and checklists for data-structure, Java, concurrency and security reviews |

The Java code compiles on Java 17 and later with no warnings under `-Xlint:all`. About 400,000 test checks run in a few
seconds, and the randomized tests compare each structure against its JDK counterpart (`ArrayList`, `HashMap`,
`TreeMap`, `PriorityQueue` and others). Dynamic programming answers and the design case studies, which have no JDK
counterpart, are compared against brute-force models on random inputs.

## ibrah: lessons from failures

The plugin also installs `ibrah` (Arabic عِبرة, a lesson learned), a small Node.js program that works with Claude Code
hooks. When a command fails, it records the failure. When the problem is solved, it asks Claude to write down the cause
and the fix. The next time the same failure appears, in any later session, Claude sees that lesson at once, and every
session and agent starts with the lessons that matter most for the project.

- Project lessons are plain JSON files in `.ibrah/lessons/`, so a team can review them and share them in git.
- A lesson that comes from git, or that has no real failure behind it, is not used until you approve it.
- Passwords, keys and e-mail addresses are removed before anything is saved, and `ibrah` itself never uses the network.
- `stats` shows which lessons hold and which mistakes keep coming back and need an automatic check.

It needs Node.js 20 or newer and has no other dependency. The hooks run only when this is installed as a Claude Code
plugin. On a computer without Node.js the plugin still works, but Claude Code reports a hook error in every session; there,
install the skill with `npx skills` or by hand instead. Ask Claude "what lessons do we have?" or see [`skills/ibrah/SKILL.md`](skills/ibrah/SKILL.md).

### Tried in real Claude Code sessions

On 22 December 2026 the plugin ran in five real sessions of Claude Code 2.1.353 (Claude Haiku 5.5, Windows 11), in small
projects made for the trial:

| Session | What happened |
|---|---|
| 1. `node app.js` fails because `config.json` is missing | Claude fixed it, and ibrah asked for a lesson, which Claude saved |
| 2. A new session meets the same failure | The lesson was there from the start and came up again at the failure; Claude checked it and used its fix |
| 3. A teammate opens a copy of the project | The lesson was held back until the user reviews it |
| 4. Claude tries to approve that lesson itself | Stopped: only the user can approve |
| 5. An agent hits a bug in a Python project | The agent fixed it, saved its own lesson and still delivered its full report |

In session 2, Claude said:

> The failure matches the recorded lesson: `app.js` reads `config.json` on line 3, and only `config.example.json` exists.
> Before copying it, I'll check the example's contents and the code that reads it.

The trial shows that lessons are saved, kept, shown and used. It does not measure whether they save time. The
[full record](docs/ibrah-trial.md) has the lessons, the hook messages, the problems that earlier rounds uncovered, and the
steps to run it yourself.

## On Agensi

The skill is also listed on the Agensi marketplace:
[Data Structures, Algorithms & Design Patterns (Java)](https://agensi.io/skills/data-structures-algorithms-design-patterns-java).



## Install

### With npx (Claude Code, Cursor, Codex and other agents)

The [skills](https://github.com/vercel-labs/skills) CLI installs skills straight from GitHub:

```bash
npx skills add saa-999/java-dsa-skill
```

Add `-g` to install it for your user account instead of the current project, and `-a claude-code` to install it for
one agent only:

```bash
npx skills add saa-999/java-dsa-skill -g -a claude-code
```

### As a Claude Code plugin

Run these inside Claude Code:

```
/plugin marketplace add saa-999/java-dsa-skill
/plugin install java-dsa-skill@saa-999
```

Run `/plugin marketplace update saa-999` later to pull new versions.

### In the Claude app (claude.ai)

Get `data-structures-java.zip` from the [releases page](https://github.com/saa-999/java-dsa-skill/releases), or build it
from a clone of this repository:

```bash
git archive --format=zip -o data-structures-java.zip HEAD:skills data-structures-java
```

Then upload it in the Skills section of Claude's settings. Upload the zip as it is; it already contains the
`data-structures-java` folder with `SKILL.md` inside.

### Manually

Copy the skill folder into your skills directory:

```bash
git clone https://github.com/saa-999/java-dsa-skill.git
cp -r java-dsa-skill/skills/data-structures-java ~/.claude/skills/
```

Use `.claude/skills/` inside a project instead of `~/.claude/skills/` to install it for that project only.

## Using it

Once installed, Claude loads the skill when a question matches it. Some examples:

- "Should I use a TreeMap or a HashMap for a leaderboard? Show the costs."
- "Explain why AVL tree height stays logarithmic."
- "Write a ring-buffer deque in Java and test it."
- "Review this class for security problems."
- "Which GoF pattern fits this code, and is it over-engineered?"
- "Design a leaderboard with rank queries. Show me the alternatives before any code."
- "Give me three ways to design an LFU cache and compare them."

## Running the Java code

The project needs only a JDK. From `skills/data-structures-java/code`:

```bash
javac -d out --release 17 $(find src -name "*.java")
java -cp out dsa.tests.AllTests
java -cp out dsa.algo.SortBenchmark
```

PowerShell users should see `code/README.md` for the equivalent commands. The folder is also a plain Maven project, so
IntelliJ IDEA, Eclipse and VS Code open it directly.

The tests for `ibrah` need only Node.js. From the repository root:

```bash
node --test skills/ibrah/tests/*.test.mjs
```

## About the vulnerable examples

The `dsa.security` package contains code with security flaws on purpose. Each `vulnerable…` method sits next to a
`fixed…` method so the difference is easy to study. Those methods exist to teach; do not copy them into real software.
See [SECURITY.md](SECURITY.md).

## Sources

The full list of 176 sources, each with what the skill uses it for, is in
[`references/sources.md`](skills/data-structures-java/references/sources.md). The explanations draw mainly on CLRS *Introduction to Algorithms* (4th ed.), Sedgewick and Wayne *Algorithms* (4th ed.),
Bloch *Effective Java* (3rd ed.), the Java SE documentation and OpenJDK source, the SEI CERT Oracle Coding Standard for
Java, OWASP Top 10:2025, the 2025 CWE Top 25, and the original papers named in each file. The design-pattern files
summarize Gamma, Helm, Johnson and Vlissides, *Design Patterns* (1994) in new wording and cite its page numbers; the
book itself is not included.

## License

[MIT](LICENSE). The software is provided as is, without warranty of any kind.
