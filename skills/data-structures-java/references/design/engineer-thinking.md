# Thinking like an engineer

A programmer asks "how do I build this?". An engineer first asks "what has to be true afterwards, what may it cost, and how does it break?". None of
this is talent. It is a set of habits, and each one below comes with an example.

The formal design steps are in `design-before-code.md`. This file is the way of thinking around them.

| Moment | Habit |
|---|---|
| Before | 1 find the problem, 2 do the arithmetic, 3 name what you give up, 4 look at the door |
| While building | 5 imagine it failed, 6 decide how it fails, 7 stay simple, 8 go in small steps |
| When it breaks | 9 change your mind with evidence, 10 measure, 11 fix the cause behind the cause |
| With others | 12 ask why the fence is there, 13 say what you do not know, 14 write down the reason |

## Before

**1. Find the problem behind the request.** People ask for solutions. *"We need a cache."* Why? The page is slow. Why? It runs 300 queries. Then the answer
is one query, and no cache with its own bugs. Ask what the person will do with the result, and stop when the answer is a goal and no longer a
technique.

**2. Do the arithmetic first.** Five minutes with round numbers remove most bad designs.
- *Notifications:* 10 million users × 3 a day = 30 million a day. A day has 86,400 seconds, so about 350 per second, and at a peak of ten
  times that, 3,500. With 200 bytes each, kept for 30 days: 180 GB. So it fits on one disk, and the peak is the hard part, not the storage.
- *Little's law* (1961): **inside = arrival rate × time inside.** 200 requests per second that take 0.25 s mean 50 at the same time. A pool of 20
  connections, each held for 0.1 s, can never do more than 200 per second.
- *Amdahl's law* (1967): if 10 % of the work cannot be split, 8 cores make it 4.7 times faster, and a million cores less than 10 times.
- *Rare things add up* (Dean & Barroso, 2013): 1 in 100 calls is slow, and a page makes 100 calls. Then 63 % of the pages are slow.

**3. Name what you give up.** "Fast, cheap and flexible" is a wish. A decision has a price: *"We accept numbers that are up to a minute old, and get a page
that survives losing the database."* If you cannot name the price, you have not found it yet.

**4. Look at the door.** Can you walk back through it? A name inside a function: decide in a second. A public API, a file format, deleted data, a
password scheme: sleep on it and ask somebody. Spend care in proportion to the cost of being wrong. Often you can **make the door two-way**: a
switch to turn the feature off, a copy before the migration, a release to 1 % of the users.

## While building

**5. Imagine that it already failed** (Klein, 2007). *"It is three months later and this was a disaster. What happened?"* That sentence brings out worries that "any
risks?" does not. Write down five reasons, and for each one a sign you would see early.

**6. Decide how it fails.** Everything that can fail will, and usually together with something else (Cook, 1998). For each call to the outside:

| Question | Example of a good answer |
|---|---|
| How long do I wait? | 2 seconds, then give up |
| May I repeat it? | yes: the payment carries a key, and the same key is charged only once |
| What does the user see? | the page without recommendations, not an error page |
| Who else falls with me? | nobody: this part has its own pool |

Repeating without a pause turns a small problem into a large one: wait longer each time, add chance, and stop after a few. And check **at the end**: a
file that every step reported as "sent" may still be broken, and only comparing it at the destination shows that (Saltzer, Reed & Clark, 1984).

**7. Stay simple, which is not the same as easy** (Hickey, 2011). *Easy* is what you know. *Simple* is what is not tangled with other things. A
framework can be easy and very tangled. Count what one has to know to change one line safely. Brooks (1987) separates two kinds of difficulty: the one
the problem brings, and the one we add. Only the second can be removed, so find out which one you have.

**8. Go in small steps that each work.** First a thin line through the whole system: one button, one request, one row. It shows early that the parts fit
together (Hunt & Thomas, 2019). People underestimate their own tasks even when they remember being late the last time (Buehler et al., 1994). So estimate from
**what similar work really took**, not from the plan.

## When it breaks

**9. Debug like a scientist.** You have a guess, not knowledge, until an experiment could have proved it wrong.
1. Make it fail **on purpose**, every time. Without that you cannot tell that you fixed it.
2. Write down one guess that explains *everything* you saw, also what still works.
3. Choose the experiment that halves what is left: the middle of the pipeline, the middle of the history (`git bisect`), half of the input.
4. Change one thing at a time. If a change did not help, take it back.
5. When it works again, say why. "It went away" means it will be back.

Halving can be automatic (Zeller, 1999): `dsa/ideas/SmallestFailure.java` finds the two guilty lines among ten thousand with fewer than 100 attempts.

**10. Measure before you make it faster.** Knuth (1974) warned against small optimizations made too early, and in the same passage told readers not to miss the few
critical places. Both halves matter. Find the slow place with a profiler, write the number down, change one thing, measure again. If it is not
better, undo it. Look at the slowest 1 %, not at the average: the average hides exactly the users who complain.

**11. Fix the cause behind the cause.** *A wrong price was shown.* The value was null. Why? The import skipped a row. Why did nobody see it? It logs and goes
on. There are three repairs: the row, the import, and **the silence**. The third prevents the next ten. Ask "what made this mistake easy?", never "who was it?":
a person who fears blame hides the next one. `ibrah` in this plugin keeps such lessons, so that they are read before the next project.

## With others

**12. Ask why the fence is there.** You find a strange `sleep(200)`. Before you remove it, find out why it was put there (Chesterton, 1929): `git blame`, the ticket, the
author. If you know the reason and it no longer holds, remove it. If you do not know it, you are not ready to.

**13. Say what you do not know.** Three different sentences: "I measured it", "I think so, because …", "I am guessing". Mixing them costs trust, and trust is
what lets others build on your work. The same holds for results: "all tests pass; I did not try it on Linux" is worth more than "done".

**14. Write down the reason.** The code says what it does. Nothing in it says why the other way was rejected. Naur (1985) goes further: the program lives in the
understanding of the people who work on it, and when they leave without passing it on, it slowly dies. A paragraph for each large decision is enough
(Nygard, 2011; template in `design-before-code.md`).

## One example from start to end

*"The export takes four minutes. Please rewrite it in a faster language."* (An invented case, but a common kind.)

1. **Problem:** who waits? The accountants, every Monday, and the browser gives up after 60 seconds. The goal is "the file is there on Monday", not "faster".
2. **Arithmetic:** 50,000 rows in 240 s is almost 5 ms for each row. That is far too slow for calculating and just right for one database query per row.
3. **Measure:** the profiler agrees: 95 % is waiting for the database. By Amdahl, a language that is infinitely fast saves 12 seconds.
4. **Two ways:** (a) one query with a join, half a day, easy to undo. (b) prepare the file on Sunday night, two days, needs a new job and somebody to
   watch it.
5. **Decision:** (a). We give up nothing. (b) stays in the note, with a condition: "if it takes over 30 seconds again".
6. **Failure:** what if the join returns a row twice? Compare the number of rows and the sum of both versions on last month's data, before release.
7. **Result:** *measured*, not assumed, and written into the ticket with both numbers.

The rewrite would have taken weeks and saved 5 %. What helped was not knowledge of databases but asking in the right order.

## Ten questions to carry with you

1. What will the person do with this?
2. What are the numbers, roughly?
3. What do I give up?
4. Can I undo it?
5. It failed. Why?
6. What happens when this call never comes back?
7. What could I leave out?
8. Which observation would prove me wrong?
9. Did I measure this or guess it?
10. Will the next person know why?

Sources: named in the text; full details in `../sources.md` (116, 144, 146, 209–217, 221, 224, 225).
