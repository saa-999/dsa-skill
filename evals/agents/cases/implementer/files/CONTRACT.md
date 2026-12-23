# FreeSlots

Add `src/planner/FreeSlots.java` with this method:

    public static List<Slot> find(List<Slot> busy, int dayStart, int dayEnd, int minLength)

1. Returns the free parts of the day `[dayStart, dayEnd)` that are at least `minLength` long, earliest first.
2. Slots are half-open: `[start, end)`. A busy slot with `start == end` takes no time.
3. Busy slots can overlap, come in any order, and lie partly or fully outside the day.
4. Two free parts that touch are one slot.
5. Every `int` is a valid time, including the smallest and the largest.
6. The list `busy` is not changed. The result cannot be changed.
7. `dayStart > dayEnd` or `minLength < 1` throws `IllegalArgumentException`. A null list throws `NullPointerException`.
8. O(n log n) time.
