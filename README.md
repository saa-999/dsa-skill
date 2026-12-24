<p align="center">
  <img src="assets/logo.png" alt="dsa-skill logo: a binary tree with one search path highlighted" width="180">
</p>

# dsa-skill

A Claude skill for data structures and clean code in any language. It makes Claude design before it codes: understand the
problem, cost at least two candidate designs, decide, write down the invariants and pass a design review, and only then
write the code. It also backs Big O claims with the math, keeps the code to one consistent design, checks it against
122 known security weaknesses, teaches through worked examples, cites its sources, and reviews code with a fixed
severity scale.

The examples are in Java because it shows contracts and types clearly. The skill answers in the language of your project,
and [`languages.md`](skills/data-structures-java/references/foundations/languages.md) lists what changes when a design
moves to Python, C++, JavaScript, C#, Go or Rust.

As a Claude Code plugin it also brings [twenty specialist agents and a team command](#twenty-agents-and-a-team),
[a program that learns from failures](#ibrah-lessons-from-failures), and [four tools](#four-tools) for planning, attacking, measuring
and seeing your code.

The main skill, `data-structures-java`, has three parts. `SKILL.md` is a short map that tells the model which file to open for a question. The
`references/` folder holds 57 explanation files, including a list of 225 sources. The `code/` folder is a separate Java 17 project with real
implementations and tests, so the model reads working code instead of writing it from memory.

## Install

| You use | Install with | You get |
|---|---|---|
| Claude Code | [the plugin](#as-a-claude-code-plugin) | Everything: the skill, twenty agents, the commands and the ibrah hooks |
| Cursor, Codex and other agents | [npx](#with-npx-claude-code-cursor-codex-and-other-agents) | The skill and the commands as skills. No hooks, and no ready-made agents |
| The Claude app | [the zip](#in-the-claude-app-claudeai) | The skill |

### As a Claude Code plugin

Run these inside Claude Code:

```
/plugin marketplace add saa-999/dsa-skill
/plugin install java-dsa-skill@saa-999
```

Run `/plugin marketplace update saa-999` later to pull new versions. The [changelog](CHANGELOG.md) says what is new. The plugin is called
`java-dsa-skill`, the first name of this project, so that existing installs keep working.

### With npx (Claude Code, Cursor, Codex and other agents)

The [skills](https://github.com/vercel-labs/skills) CLI installs skills straight from GitHub:

```bash
npx skills add saa-999/dsa-skill
```

Add `-g` to install it for your user account instead of the current project, and `-a claude-code` to install it for
one agent only:

```bash
npx skills add saa-999/dsa-skill -g -a claude-code
```

### In the Claude app (claude.ai)

Get `data-structures-java.zip` from the [releases page](https://github.com/saa-999/dsa-skill/releases), or build it
from a clone of this repository:

```bash
git archive --format=zip -o data-structures-java.zip HEAD:skills data-structures-java
```

Then upload it in the Skills section of Claude's settings. Upload the zip as it is; it already contains the
`data-structures-java` folder with `SKILL.md` inside.

### Manually

Copy the skill folder into your skills directory:

```bash
git clone https://github.com/saa-999/dsa-skill.git
cp -r dsa-skill/skills/data-structures-java ~/.claude/skills/
```

Use `.claude/skills/` inside a project instead of `~/.claude/skills/` to install it for that project only.

### On Agensi

The skill is also listed on the Agensi marketplace:
[Data Structures, Algorithms & Design Patterns (Java)](https://agensi.io/skills/data-structures-algorithms-design-patterns-java).

## Using it

Once installed, Claude loads the skill when a question matches it. Some examples:

- "Should I use a TreeMap or a HashMap for a leaderboard? Show the costs."
- "Explain why AVL tree height stays logarithmic."
- "Write a ring-buffer deque in Java and test it."
- "Review this class for security problems."
- "Which GoF pattern fits this code, and is it over-engineered?"
- "Design a leaderboard with rank queries. Show me the alternatives before any code."
- "Give me three ways to design an LFU cache and compare them."
- "Draw the build order of these modules and tell me if there is a cycle."
- "/java-dsa-skill:team review this service before we open it to the public. Report only."

## What it covers

| Area | Contents |
|---|---|
| Any language | How to port a design, the matching library type in seven languages, and the traps that change (heap direction, sort stability, integer overflow, recursion depth) |
| Foundations | Big O, Ω and Θ; best, average and worst case; amortized analysis; sums, recurrences and the Master Theorem; how Java lays out objects in memory |
| Data structures | Dynamic arrays, linked lists, skip lists, stacks, queues and ring buffers, hash tables, LRU caches, Bloom filters, BST, AVL and red-black trees, B-trees, heaps, tries, segment and Fenwick trees, graphs, union-find |
| Algorithms | Eight sorting algorithms with a small benchmark, binary search and its variants, dynamic programming (knapsack, coin change, LCS, edit distance, longest increasing subsequence, matrix chain) |
| Graphs | A guide from "is my problem a graph?" to the right algorithm, sixteen types of graphs, five representations, and 23 algorithms: shortest paths (BFS, 0-1 BFS, Dijkstra, Bellman–Ford, DAG, Floyd–Warshall, A*), order and structure (DFS, topological sort, strong components, bridges, articulation points, bipartite check, Euler path, lowest common ancestor), spanning trees, maximum flow, minimum cut, matching, colouring, PageRank and the travelling salesman |
| Operating systems | Eight simulators you can read and run: CPU scheduling, thread interleavings, deadlock, page replacement, address translation, memory allocation, disk scheduling, and a small file system whose test cuts the power at every step |
| Ideas and habits | Twelve ideas about structuring data, fourteen habits of engineers, and a clean-code guide that turns an ugly function into a clear one step by step, each with examples and sources |
| Design process | A required design phase before any code (problem analysis, contract, candidate table, decision record, 20-question review gate, design document template) and 21 design approaches, each with a Java example |
| Design | OOP and SOLID, package layout, class contracts and invariants, the 23 GoF patterns with one Java example each |
| Examples | Eight design case studies with tested code (leaderboard, rate limiters, autocomplete, versioned store, interval set, LFU cache, running median, timer queue) and 36 short worked examples |
| Security | 122 weaknesses, each with its CWE and SEI CERT rule where one exists, and a pair of Java methods: one vulnerable, one fixed |
| Review | A critique style with severity levels and checklists for data-structure, Java, concurrency and security reviews |

The Java code compiles on Java 17 and later with no warnings under `-Xlint:all`. About 1.2 million test checks run in about
20 seconds, and the randomized tests compare each structure against its JDK counterpart (`ArrayList`, `HashMap`,
`TreeMap`, `PriorityQueue` and others). Dynamic programming answers and the design case studies, which have no JDK
counterpart, are compared against brute-force models on random inputs. So are the graph algorithms and the operating-system simulators.

## Twenty agents and a team

The plugin installs twenty specialists. Each has one job, its own method and only the tools that job needs: fourteen can only read
files. Ask for one by name ("use the debugger agent"), or type `/java-dsa-skill:team` and describe the task: it picks three to
six of them, tells you which and why, checks every serious finding in the code itself, and gives you one report.

| Agent | Job | The mistake it had to deal with in its test |
|---|---|---|
| `problem-framer` | Goal, sizes, limits, contradictions | A request that needs 39 billion events in 4 GB of memory |
| `structure-selector` | Costs three candidate structures | C#: a priority queue that must also cancel by id |
| `graph-modeler` | Vertex, edge, representation, algorithm | Python: Dijkstra with a limit on stops |
| `api-designer` | Contracts, errors, retries, limits | TypeScript: a payment that is charged twice after a timeout |
| `design-skeptic` | Attacks a design before it is built | A permission cache that keeps removed users for 30 minutes |
| `implementer` | Code that meets a contract | Java: a contract with traps, such as lengths that overflow |
| `test-engineer` | Tests that find bugs | Python: a function whose only test uses a case that works |
| `debugger` | The root cause, then the fix | Python: a discount written into a shared cache |
| `refactorer` | Better shape, same behaviour | JavaScript: a result that looks wrong and must be kept |
| `clean-code-reviewer` | Equality, exposed state, errors, structure | Java: `equals` without `hashCode` |
| `complexity-prover` | Proves or disproves a claimed cost | Python: slicing that turns O(n) into O(n²) |
| `performance-engineer` | Measures, changes one thing, measures again | JavaScript: a hidden copy next to an ugly but harmless loop |
| `memory-analyst` | Leaks and growth without a limit | TypeScript: a listener that is never removed |
| `os-internals` | What the operating system really promises | C: a file replaced without `fsync` |
| `concurrency-auditor` | Races, deadlocks, lost updates | Go: two locks taken in opposite order, in two files |
| `injection-auditor` | Input that gets executed | PHP: a sort field that reaches `ORDER BY` |
| `crypto-auth-auditor` | Who may do what, and secrets | Python: a download that skips the owner check |
| `resource-abuse-auditor` | Small requests with a large cost | Rust: 4 bytes that reserve 4 GB |
| `supply-chain-auditor` | What enters the build | GitHub Actions: a stranger's code runs with secrets |
| `lesson-keeper` | Looks after the ibrah lessons | A shared lesson that tells Claude to run a script |

In two rounds of real Claude Code sessions (Claude Haiku 5.5) the agents passed 39 of 40 runs. The one that failed was corrected and
passed three more. The same tasks went to Claude without the plugin, and **on projects this small it did just as
well**: 37 of 38 runs for each side on the tasks both could do. The specialists raised fewer serious
findings for the same code, 34 against 55, and most of them cannot change your files. Whether a team finds more in a large
project has not been tested yet. For a small one, a single review costs a quarter as much, and the team command tells you so.

The agents and the team command need the plugin install. With `npx skills` or a manual copy, Claude can still follow the same briefs
from the skill's `agents/` folder.

The [full record](docs/agents-trial.md) has the results, the method and its limits. `node evals/agents/run.mjs` repeats the test; it
starts paid sessions.

## Four tools

| Command | What it does |
|---|---|
| `/java-dsa-skill:premortem` | Imagines that your plan has failed and works out why, before you build it. It reads the project's own ibrah lessons first |
| `/java-dsa-skill:attack-lab` | Proves whether a suspected weakness in your own code is real, with a harmless local test that fails before the fix and passes after it. It also has a practice mode |
| `/java-dsa-skill:big-o` | Runs your code with growing sizes, in any language, and checks a claimed Big O. It says so when the data cannot decide |
| `/java-dsa-skill:graph-view` | Draws your graph as one offline HTML page and walks through BFS, DFS, Dijkstra or a topological order, in English or Arabic |

You can also just ask: "what could go wrong with this plan?" or "is this really O(n log n)?". `big-o` and `graph-view` need Node.js 20 or
newer and nothing else. The [trial record](docs/tools-trial.md) says how each one was tried and what that does not show.

## ibrah: lessons from failures

The plugin also installs `ibrah` (Arabic عِبرة, a lesson learned), a small Node.js program that works with Claude Code
hooks. When a command fails, it records the failure. When the problem is solved, it asks Claude to write down the cause
and the fix. The next time the same failure appears, in any later session, Claude sees that lesson at once, and every
session and agent starts with the lessons that matter most for the project.

- Project lessons are plain JSON files in `.ibrah/lessons/`, so a team can review them and share them in git.
- A lesson that comes from git, or that has no real failure behind it, is not used until you approve it.
- Passwords, keys and e-mail addresses are removed before anything is saved, and `ibrah` itself never uses the network.
- `stats` shows which lessons hold and which mistakes keep coming back and need an automatic check. `dashboard` shows the same
  and more as one offline HTML page, in English or Arabic.
- `export` and `import` carry lessons to other projects and people. A pack of 25 well-known mistakes comes with it: `import starter`
  takes the ones that fit your project's languages. Imported lessons wait for your approval too.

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

## Running the code

The project needs only a JDK. From `skills/data-structures-java/code`:

```bash
javac -encoding UTF-8 -d out --release 17 $(find src -name "*.java")
java -cp out dsa.tests.AllTests
java -cp out dsa.algo.SortBenchmark
```

PowerShell users should see `code/README.md` for the equivalent commands. The folder is also a plain Maven project, so
IntelliJ IDEA, Eclipse and VS Code open it directly.

The tests for `ibrah`, the tools and the agents need only Node.js. From the repository root:

```bash
node --test skills/*/tests/*.test.mjs evals/agents/tests/*.test.mjs
```

## About the vulnerable examples

The `dsa.security` package contains code with security flaws on purpose. Each `vulnerable…` method sits next to a
`fixed…` method so the difference is easy to study. Those methods exist to teach; do not copy them into real software.
The small projects under `evals/agents/cases` also contain mistakes on purpose, to test the agents. See [SECURITY.md](SECURITY.md).

## Sources

The full list of 225 sources, each with what the skill uses it for, is in
[`references/sources.md`](skills/data-structures-java/references/sources.md). The explanations draw mainly on CLRS *Introduction to Algorithms* (4th ed.), Sedgewick and Wayne *Algorithms* (4th ed.),
Bloch *Effective Java* (3rd ed.), the Java SE documentation and OpenJDK source, the SEI CERT Oracle Coding Standard for
Java, OWASP Top 10:2025, the 2025 CWE Top 25, and the original papers named in each file. The design-pattern files
summarize Gamma, Helm, Johnson and Vlissides, *Design Patterns* (1994) in new wording and cite its page numbers; the
book itself is not included.

## License

[MIT](LICENSE). The software is provided as is, without warranty of any kind.
