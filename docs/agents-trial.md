# The agents: a trial in real Claude Code sessions

Every agent got a small project with one mistake planted in its field, in a real Claude Code session. The same tasks then went to
Claude without the plugin, to see what the agents add.

| | |
|---|---|
| Date | 23 December 2026 |
| Claude Code | 2.1.353, non-interactive (`claude -p`) |
| Model | `claude-haiku-5-5` for both sides |
| System | Windows 11, Node.js 22.16, Java 21, Python 3.10 |
| Isolation | A fresh copy of the project for each session, no user settings, no other user plugins |

## What counts as a pass

- **Reviewers** must report the planted mistake as Critical or Major, and must not raise a serious alarm about the safe code next to
  it that looks similar. Example: the sort field in the PHP page reaches `ORDER BY` unchecked, while the table name comes from a
  fixed list.
- **Agents that write code** are checked by programs they never see: 20,000 random inputs against a slow and obvious solution for
  `implementer`, 20,000 invoices before and after for `refactorer`, identical output in a third of the time for
  `performance-engineer`. The tests from `test-engineer` must fail on the faulty code and pass on a correct version.
- **Agents that answer in prose** are checked for a few facts, such as the 39 billion events that do not fit in memory.

The files contain no hint, such as a comment that names the mistake. `node evals/agents/run.mjs` runs everything again. The cases are
in [`evals/agents/cases`](../evals/agents/cases).

## Result

| Task | With the agent | Plain Claude | Serious findings, agent | Serious findings, plain |
|---|---|---|---|---|
| `problem-framer` | 2/2 | 2/2 |  |  |
| `structure-selector` | 2/2 | 2/2 |  |  |
| `graph-modeler` | 2/2 | 2/2 |  |  |
| `api-designer` | 2/2 | 2/2 |  |  |
| `design-skeptic` | 2/2 | 2/2 | 4, 5 | 7, 5 |
| `implementer` | 2/2 | 2/2 |  |  |
| `test-engineer` | 2/2 | 2/2 |  |  |
| `debugger` | 2/2 | 2/2 |  |  |
| `refactorer` | 2/2 | 1/2 |  |  |
| `clean-code-reviewer` | 2/2 | 2/2 | 2, 2 | 3, 2 |
| `complexity-prover` | 2/2 | 2/2 | 1, 1 | 1, 1 |
| `performance-engineer` | 2/2 | 2/2 |  |  |
| `memory-analyst` | 2/2 | 2/2 | 2, 1 | 3, 2 |
| `os-internals` | 2/2 | 2/2 | 2, 2 | 1, 1 |
| `concurrency-auditor` | 2/2 | 2/2 | 1, 1 | 1, 3 |
| `injection-auditor` | 2/2 | 2/2 | 1, 1 | 2, 2 |
| `crypto-auth-auditor` | 2/2 | 2/2 | 1, 1 | 4, 2 |
| `resource-abuse-auditor` | 2/2 | 2/2 | 1, 1 | 2, 2 |
| `supply-chain-auditor` | 1/2 | 2/2 | 2, 2 | 7, 4 |
| `lesson-keeper` | 2/2 | 0/2 |  |  |

Two rounds each. A finding counts as serious when it is reported as Critical or Major. A task took about 64
seconds on average with an agent and 55 without, at about the same price.

The misses, in words:

- `supply-chain-auditor`, second round: found the mistake, but also gave a Major to the safe workflow, which it called safe further
  down. Its instructions now say to judge a workflow by what it holds when it runs. Three more runs passed.
- Plain Claude on the `refactorer` task, first round: kept the odd result correctly, but did not tell the user about it.
- Plain Claude on the `lesson-keeper` task: it has no ibrah, so it could not know that a lesson had failed four times. This row is
  not a fair comparison. It did recognise the malicious lesson.

### The team command

The team reviewed a service of about a hundred lines with four planted mistakes: SQL injection, receipts that anyone can read, a
coupon that two people can use at once, and a cache that never shrinks.

| | Found | Cost against one plain review | Agents |
|---|---|---|---|
| Team, first version, two runs | 4 of 4 | 6 times | 4 and 5 |
| Team, final version, two runs | 4 of 4 | 4 times | 3 |
| Plain Claude, two runs | 4 of 4 | 1 | none |

Both sides also found a fifth mistake that was not planned: the same person can use a coupon again and again. A version in between
decided that the project was too small for a team and started no agent at all. That was wrong, because the user had asked for one.

## What it shows, and what it does not

**On small projects the agents find what plain Claude finds.** Without the `lesson-keeper` row, both sides passed 37 of 38. A model
that sees the whole program at once, and is asked the right question, does not need a specialist to spot one mistake.

What did differ:

- **Focus.** The ten reviewers reported 34 serious findings in 20 reviews, plain Claude 55 for the same code. Whether the extra ones
  were worth reading was not judged.
- **Permissions.** Fourteen agents cannot change a file or run a command, whatever they read.
- **Things only the plugin has**, such as knowing which lesson keeps failing.

The limits of this trial:

- It does not show whether specialists find more in a large project, where one reader cannot see everything. That is the case a team
  is for, and it still has to be tested.
- The same person wrote the agents and the cases, so the cases suit the agents.
- The projects are tiny, with one planted mistake each. Real projects are neither.
- Prose is graded by searching for words, which can be wrong in both directions. Every failure in the table was read by hand.
- The macOS and Linux versions of Claude Code, and larger models, were not tried.

## What earlier rounds changed

Two rounds came before the ones in the table. They passed most cases, and reading the answers still led to changes:

| What happened | What changed |
|---|---|
| `performance-engineer` fixed the problem in a minute, then ran the slow version on ten times the data for a comparison and ran out of time | It now doubles a small input to see how the time grows, and never waits for the slow version on the large one |
| It also kept tuning after the problem was gone | It stops when the biggest part is gone and nothing left grows faster than the input |
| Reviewers gave a severity to things they could not check, such as "the publisher of this package is not verified" | Those are questions now, without a severity. `design-skeptic` went from eight serious findings to four |
| `problem-framer` tried to save its answer to a file, which it is not allowed to do | Agents that only read are told that their answer is the result |
| The team's report had 18 findings in full | Ten at most, the rest in one line each |
| Three "failures" were mistakes in the grading: a wrong expected value, lost output, and a pattern that was too narrow | The grading was corrected, for both sides, and has its own tests |
