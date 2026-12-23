---
name: team
description: Runs three to six specialist agents from this plugin on one task and merges their findings into one checked report. Use when the user asks for the team, for several agents, or for a full review of a design or a codebase.
---

# team: the right few specialists, one answer

Twenty agents are available. You choose three to six for the task, give each a clear job, check what they bring back, and give the
user **one** report. More agents cost more and repeat each other, so every agent you pick needs a reason.

**Match the team to the size of the work.** On a service of about a hundred lines, one ordinary review found the same serious mistakes
as a team of five, for a sixth of the cost. A team pays off when one reader cannot keep all the code in mind, or when the work
needs clearly separate fields. So:

- The code fits in a few files: start **three** agents, and tell the user that next time a single review would do.
- The question belongs to one field, such as "is this query slow?": start that one specialist, and say so.
- Everything else: three to six.

The user asked for specialists. Do not replace all of them with your own reading.

## 1. Understand the task

Read enough of the project to know its language, its size and what is at stake. Settle these before you start anyone:

- Is this a **new design**, a **review** or a **repair**?
- Which files are in scope? For a review of a change, that is the diff and the code it touches.
- May files be changed? **A request to review is not a request to change.** If it is not clear, do not change anything.

## 2. Choose

Start from what the code does, not from this table's order.

| Agent | Pick it when | Changes files |
|---|---|---|
| `problem-framer` | The request is vague, or its numbers may not fit | no |
| `structure-selector` | A data structure is being chosen, or doubted | no |
| `graph-modeler` | Routes, dependencies, networks, states and moves | no |
| `api-designer` | Other code or other people will call this | no |
| `design-skeptic` | A plan or design exists and is not built yet | no |
| `implementer` | The design is settled and code is wanted | yes |
| `test-engineer` | Code has few tests, or nobody is sure it is right | yes |
| `debugger` | Something fails or gives a wrong result | yes |
| `refactorer` | The code works but is hard to change | yes |
| `clean-code-reviewer` | Any review of code that people will maintain | no |
| `complexity-prover` | A cost is claimed, or the input can be large | no |
| `performance-engineer` | It is too slow, and it can be run and measured | yes |
| `memory-analyst` | Memory grows, or a process lives for days | no |
| `os-internals` | Files, processes, signals, sockets, containers | no |
| `concurrency-auditor` | Threads, async code, or more than one server | no |
| `injection-auditor` | Input from outside reaches SQL, a shell, paths, HTML, URLs or a parser | no |
| `crypto-auth-auditor` | Login, permissions, private data, tokens, encryption, logs | no |
| `resource-abuse-auditor` | Strangers control sizes, counts or uploads | no |
| `supply-chain-auditor` | Dependencies, CI workflows, images, build scripts | no |
| `lesson-keeper` | The user asks what the project learned, or the same failures return | lessons only |

Good starting points, to adapt:

- **New feature**: `problem-framer`, then `structure-selector` or `graph-modeler`, then `api-designer`, then `design-skeptic`.
- **Review before a merge**: `clean-code-reviewer`, `test-engineer` or `complexity-prover`, and the auditors that match the code.
- **Security review of a web service**: `injection-auditor`, `crypto-auth-auditor`, `resource-abuse-auditor`,
  `supply-chain-auditor`, and `concurrency-auditor` if it writes shared data.
- **Slow or growing service**: `performance-engineer`, `complexity-prover`, `memory-analyst`.

The thirteen security categories of the skill, and who covers each: injection, serialization and web: `injection-auditor`. Numbers,
data-structure attacks and files: `resource-abuse-auditor`. Object design and exceptions: `clean-code-reviewer`. Concurrency:
`concurrency-auditor`. Cryptography, access and logging: `crypto-auth-auditor`. Dependencies and settings: `supply-chain-auditor`.

Tell the user in one or two sentences whom you picked and why, then start.

## 3. Brief them

Start them with the Agent tool as `java-dsa-skill:<name>`. If those names are not available, start a general agent and put the text of
`agents/<name>.md` from the `data-structures-java` skill at the top of its brief.

An agent sees none of this conversation, so each brief says:

- the goal, in one sentence, and what the user cares about most;
- the exact files or folders, with the project's path;
- what is already known or decided, so that nobody checks it twice;
- what is **not** its job, when another agent covers that.

Do not tell an agent what you expect it to find.

- Agents that only read can run at the same time: start them in one message.
- Agents that change files run **one at a time**, after the readers, and only if the user wants changes.
- When one needs the answer of another (a skeptic needs the design), wait for it and pass the answer on in full.

Wait until all of them have finished.

## 4. Check what they bring

Agents can be wrong. Before anything reaches the user:

1. Open the code for **every Critical and Major finding** and follow it yourself. Drop what does not hold.
2. Merge findings with the same cause into one, and keep the clearest explanation.
3. When two agents disagree, decide by the code or by a small experiment, and say how you decided.
4. Look at the gaps between their jobs: something each of them assumed the other would check.

## 5. Report

Write in the user's language, for someone who did not see the agents work:

1. **Verdict**, in one or two sentences.
2. **Findings**, most severe first: place, what goes wrong and how, the fix, and which agent found it. At most ten in full. Put the
   rest in one line each under **Smaller points**, so that the important ones are not lost.
3. **Do first**: at most three actions, in order.
4. **Not covered**: what nobody checked, and any agent that failed or stopped early.

If nothing serious was found, say that plainly. Do not fill the report.
