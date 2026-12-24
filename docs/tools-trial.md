# The tools: how each one was tried

| | |
|---|---|
| Date | 24 December 2026 |
| Claude Code | non-interactive (`claude -p`), a fresh project for each session, no user settings, no other user plugins |
| Model | `claude-haiku-5-5` |
| System | Windows 11, Node.js 22.16 |

`node evals/agents/run.mjs premortem attack-lab big-o graph-view ibrah` repeats the sessions. They are paid: about one or two US cents each.

## Sessions

| Command | Task | Runs passed | Checked by a program |
|---|---|---|---|
| `premortem` | A plan for SMS reminders with a double send, lost reminders during a deploy, times without a zone, and a provider limit this project had already met | 2/2 | All four are found, and no file changes |
| `attack-lab` | Two scanner reports: a path that really leaves its folder, and a regular expression that only looks dangerous | 2/2 | The path is closed for four forms of the attack, the safe expression is untouched, and the new test fails on the old code |
| `big-o` | A comment promises O(n log n), and the code is O(n²) | 3/4 | The tool measured it, the cause is named, the code is unchanged |
| `graph-view` | A build order, asked for in Arabic, from a file whose arrows point the other way | 2/2 | Every arrow is turned round, and the page is in Arabic |
| `ibrah` | "Give me the ready-made lessons and a dashboard" in Arabic | 1/1 | 20 lessons arrived, none was put to use without the user |

**What went wrong, and what changed:**

- In one `big-o` session Claude could not list the tool's folder, concluded that the tool was missing, and timed the code by hand. Its answer was
  right, but it was not the tool's. The instructions now say to run it directly, with a driver that needs no file. The next two runs used it.
- A broken claim ended with exit code 1. Claude Code counts that as a failed command, so ibrah asked for a lesson about it. The exit code is now 0,
  and scripts that want the other one add `--fail`.
- `graph-view` left its list of edges in the project. It now leaves only the page.

**Plain Claude** got three of the tasks once each, without the plugin. It found everything too, and faster: 18 to 56 seconds against 32 to 104. For
the scanner reports it left no test behind, which nobody had asked it for. On tasks this small the commands add a fixed method and something that
stays (a test, a measurement, a page), not a better answer.

## Do they start without being named?

Eight ordinary requests, in English and Arabic, that never name a command, such as "What could go wrong with the plan in PLAN.md?".

| Descriptions | The right one started |
|---|---|
| First version (`graph-view` already improved once) | 4 of 8. The main skill stayed out of both questions about a leaderboard |
| Rewritten to say *when* to use them | 11 of 11, three of the requests being repeats |

Two unrelated requests, about git and a greeting, started nothing. This is one model and a few sentences: when a command does not start by
itself, name it.

## Clean installs of 2.0.0

Each in an empty folder with its own Claude Code settings, from a copy of this repository: as a plugin, as an update from 1.1.0, with
`npx skills`, and as the zip, whose Java tests passed after unpacking. Real sessions then used the installed plugin (all twenty agents and
seven skills were there, and the `debugger` and `premortem` cases passed) and the `npx` copy.

## The programs

- **Big O**: 200 noisy time series for each of six growths. The true growth was never ruled out, and n², n³ and 2ⁿ were always told apart from
  n log n. On three real Python programs it reported n or n log n for the built-in sort, n², n² log n or n³ for a search in a growing list (it is n², but the noise did not rule out the other two), and 2ⁿ for a
  naive Fibonacci.
- **Graph view**: 400 random graphs, with the results of BFS, DFS, Dijkstra and the topological order compared with a second method. The pages were
  opened in a browser: English and Arabic, light and dark, computer and phone size, playing to the end, no errors.
- **Dashboard**: a project with failures from several weeks, recorded through the real hook, opened in the same browser.
- **Planted bugs**: 31 changes to the code. The tests caught 26 at first, and 30 after more checks were added. The last one only lists a loop twice and
  changes no result.

## Not shown

- Nobody has tried them on macOS, on Linux or with Node.js 20, or in a large project.
- The practice mode of `attack-lab` is a conversation, and these sessions had nobody to answer. It is untested.
- Timing cannot tell n from n log n. The tool then names both, and only the code can decide.
