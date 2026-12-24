# Clean code

**Clean means: the next person can change it without fear.** Not short, not clever, not full of patterns. Everything below serves that sentence, and where a rule
works against it, drop the rule.

Tested code: `dsa/ideas/CheckoutBefore.java` and `CheckoutAfter.java`. Designing a class is in `class-design.md`, principles are in `oop-and-solid.md`, and how to
write a review is in `../critique/critique-style.md`.

## 1. Names

A name is the shortest documentation there is. In an experiment, people understood code better with full words than with single letters, while good
abbreviations often did nearly as well (Lawrie et al., 2006).

| Instead of | Write | Because |
|---|---|---|
| `int d; // days` | `int daysSinceLogin` | the comment is needed only once |
| `timeout = 30` | `timeoutSeconds = 30` | a unit in the name prevents a real class of bugs |
| `process(data)` | `importOrders(file)` | "process" says nothing |
| `flag`, `isNotDisabled` | `isActive` | say it positively |
| `getUser()` that creates one | `findOrCreateUser()` | a name must not hide an effect |
| `userList` that is a set | `users` | a wrong type in the name is worse than none |

- The larger the area in which a name is visible, the more it has to say. `i` is fine in a loop of three lines.
- **One word for one idea** in the whole project, and the word that the users of the program use.
- If you cannot find a name, the thing probably does two jobs.

## 2. Functions

- **One level of detail.** `total = goods + shipping` and the bit trick for rounding do not belong side by side.
- **Say the exceptions first and leave.** Then the main path has no indentation.
- **Decide or do, not both.** Calculate in a function without effects; write to the database in another one.
- **No switches as parameters.** Nobody can read `calc(p, q, 1, true, null)`.

*How long?* The books disagree. Martin (2008) wants a few lines. Ousterhout (2021) warns that many tiny functions make you jump, and that each new name
is one more thing to learn. A test that works: **can a reader understand the call without opening the function?** Then splitting helped. If you always
have to open both, put them back together.

## 3. Comments

Code says *what*. A comment says what code cannot: **why**, the unit, the limit, the source, the trap.

```python
# Bad: repeats the code
count += 1  # increase count by one

# Good: a reader could not know this, and would "clean it up"
time.sleep(0.2)  # The printer drops the next job if it comes within 150 ms (firmware 2.1)
```

A wrong comment is worse than none, so keep it next to the line it is about. Delete commented-out code; the history has it.

## 4. Errors

- **An error must not look like a result.** `-1` for a price, an empty list for "the server is down", `null` for "I don't know".
- Check at the border, once, and turn the input into a type that cannot be wrong. Inside, trust it.
- Catch only what you can handle. An empty `catch` is a decision to not know.
- A message says what was expected, what came, and what to do: *"start 9 is after end 5; swap them?"*
- After an error, either nothing has changed or everything has. Prepare first, and change last.

## 5. Repetition and abstraction

DRY is about **knowledge**, not about text (Hunt & Thomas, 2019).
- *Two equal lines, two reasons:* "at most 10 items in the cart" and "at most 10 login attempts". Merge them, and the first change breaks one of them.
- *Two different lines, one reason:* the tax rate in the shop and in the invoice. This is the dangerous repetition, and no tool finds it.

A wrong abstraction costs more than a copy (Metz, 2016). You recognize it by a new parameter for each new caller. Way back: copy the code into each caller,
delete what that caller does not need, then look for what is really common. Before you build something general, have two or three real uses.

## 6. Structure

- **What changes together lives together** (Parnas, 1972). A folder for each feature usually beats a folder for each kind of file.
- **Dependencies point towards the rules.** The discount calculation knows nothing about the database or the web.
- **Hide decisions, not only data.** Good module: small surface, much behind it (`design-approaches.md` §9).
- Make the right way the easy one. If two calls must always come in pairs, offer one that does both.

## 7. From before to after

This works, and nobody wants to touch it (shortened; the file has all of it):

```java
public static long calc(long[] p, int[] q, int t, boolean x, String c) {   // returns -1 on error
    ...
    if (t == 1) { r = r - r * 5 / 100; } else { if (t == 2) { r = r - r * 20 / 100; } }
    if (c != null) { if (c.equals("TEN")) { if (s >= 5000) { if (t != 2) { r = r - r * 10 / 100; } } } }
```

What makes it hard is not its length. You have to know that `t == 2` is an employee, that `s` is the total before the discount, and that a price may be an error.

**The order of the steps matters more than the steps** (Fowler, 2018; Feathers, 2004):

1. **Hold it still.** Write tests that record what it does today, right or wrong. Here, all combinations of 19 prices, 3 quantities, 3 kinds of customer, 3 coupons and 2 kinds of
   shipping are compared between old and new.
2. **Rename.** `t` → `customer`, `s` → `subtotal`. The tool does it, and the risk is nearly zero.
3. **Give the numbers names.** `5000` → `TEN_PERCENT_COUPON_MINIMUM`.
4. **Replace codes by types.** `0, 1, 2` → `REGULAR, MEMBER, EMPLOYEE`, and the discount moves to where it belongs.
5. **Pull the parts apart:** price of the goods, then price of the shipping. Now each reads like the rule in the shop.
6. **Run the tests after every step.** If they fail, go back one step and do not search.

```java
public static long total(Order order) {
    long goods = priceOfGoods(order);
    return goods + priceOfShipping(order, goods);
}
```

**Then, separately, repair the behaviour.** The old code returned −1 for a wrong order, and a caller added it to the total of the day: 15.00 became 14.99, with no error anywhere. In the
new code a wrong order cannot be created. That is a *change*, so it gets its own commit. Never mix cleaning and changing: when something breaks, you must know which of the two
it was.

**And when should you not clean?** Code that works and that nobody has to change; code that will be deleted soon; the evening before a release. Clean what you are about to
change, and leave the place a little better than you found it.

## 8. Where rules turn into harm

| Rule | Too much of it |
|---|---|
| Small functions | twenty names for one thought |
| No repetition | one function with nine switches |
| Open for extension | an interface with one implementation |
| Everything tested | tests that repeat the code and break with every change |
| No comments | the reason is lost |
| Clean it up | a pull request in which nobody finds the actual change |

Taste is not a finding. Leave formatting to a tool, and talk about what slows the next change down. People do agree to a fair degree on what is readable, and long lines full of names are part of
what they dislike (Buse & Weimer, 2010).

## 9. Check yourself

1. Can somebody new say in one minute what this function is for?
2. If this rule changes, how many places change?
3. What does it do with nothing, with one, with wrong input?
4. Which name lies a little?
5. Can I test the decision without a database?
6. What could I delete?
7. Did I clean and change in the same commit?

Sources: named in the text; full details in `../sources.md` (110, 112, 114, 116, 120, 131, 218, 219, 223).
