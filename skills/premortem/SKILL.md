---
name: premortem
description: "Use whenever the user asks what could go wrong with a plan (وش ممكن يخرب), asks for a pre-mortem, or is about to build, launch, migrate or change something important. Imagines that the plan has already failed, works out why from the plan, the code and this project's past failures, and says what to change first."
---

# premortem: it failed. Why?

It is some months from now. The plan was carried out, and it failed. People find more reasons when they explain a failure that "happened" than
when they ask whether one might. Your job is to write that story for **this** plan, and then make it untrue.

This changes no files. Write the result to a file only if the user asks.

## 1. Know the plan

Read the plan, and the code or data it touches. Find out:

- what it must do, for whom, and how much: users, requests, rows, money;
- what it depends on: services, people, dates, other teams;
- what it changes that is **hard to undo**.

If a missing fact would change the answer, ask for it. If the user is not there to ask, write down what you assume.

Then read what already went wrong here. If `${CLAUDE_SKILL_DIR}/../ibrah/scripts/ibrah.mjs` exists, run it with `list` and with `pending`. A mistake
this project has made before is the most likely one to come back.

## 2. Write the failures

Go through each view and ask "it failed because…". Most give nothing for a given plan. Skip those silently.

| View | It failed because… |
|---|---|
| Wrong goal | it worked, and nobody needed it, or it solved a different problem |
| Data | something was empty, doubled, late, huge, or in another language or time zone |
| Load | everyone came at the same minute |
| Time | the process was down when it should have acted, a clock changed, a job overlapped itself |
| Twice or never | a retry repeated an action, or a crash lost it halfway |
| Dependency | a service was slow, not down; it changed its limits, its price or its answer |
| Attack | a stranger controlled a size, a name, an id or a link |
| Change | old and new version ran together, and going back was impossible |
| People | nobody noticed for a week, or only one person knew how it works |
| Money and rules | the bill, a contract or a privacy law stopped it |

A failure counts only if it is a **story with a cause from this plan**: "at 09:00 all 5,000 reminders are due, the provider accepts 20 a second, so
the last ones leave four minutes late". "There may be performance problems" is not one; drop it.

## 3. Choose

Keep **five to seven**. Order them by how likely they are and how much they hurt, and put first those that are **hard to notice or to undo**.
Check the numbers in each story yourself.

## 4. Answer

In the user's language:

1. **The most likely end**: the failure story in two or three sentences.
2. **A table**: what happens and why · how likely and how bad, in words · the earliest sign · what prevents it. Each prevention is one
   concrete change to the plan, not "be careful" or "test well".
3. **Change now**: at most three changes to make before the first line of code, with the reason for each.
4. **Stop when**: one or two signs, with a number, at which the plan should be stopped or rolled back.
5. **Assumed**: what you did not know and took for granted.

If the plan is sound, say so and keep the list short. Do not invent risks to fill the table.
