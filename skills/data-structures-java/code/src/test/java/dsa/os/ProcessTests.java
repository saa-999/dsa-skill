package dsa.os;

import dsa.os.CpuScheduler.Job;
import dsa.os.CpuScheduler.Schedule;
import dsa.os.Interleavings.Report;
import dsa.os.Interleavings.Step;
import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/** Scheduling, deadlock and interleavings: textbook examples, then random cases against slow and obvious versions. */
public final class ProcessTests {

    private ProcessTests() { }

    public static void run() {
        schedulingExamples();
        schedulingRandom();
        deadlockExamples();
        deadlockRandom();
        races();
        mutualExclusion();
        philosophers();
        boundedBuffer();
        interleavingsRandom();
    }

    private static Job job(int arrival, int length) { return new Job(arrival, length, 0); }

    private static void schedulingExamples() {
        // Silberschatz, Galvin and Gagne, chapter on CPU scheduling
        List<Job> convoy = List.of(job(0, 24), job(0, 3), job(0, 3));
        Check.assertNear(17, CpuScheduler.firstCome(convoy).averageWaiting(), 1e-9, "FCFS: short jobs behind a long one");
        Check.assertNear(3, CpuScheduler.shortestJob(convoy).averageWaiting(), 1e-9, "SJF on the same jobs");
        Check.assertNear(17 / 3.0, CpuScheduler.roundRobin(convoy, 4).averageWaiting(), 1e-9, "RR with quantum 4");
        List<Job> late = List.of(job(0, 8), job(1, 4), job(2, 9), job(3, 5));
        Check.assertNear(6.5, CpuScheduler.shortestRemaining(late).averageWaiting(), 1e-9, "shortest remaining time first");
        Check.assertNear(7.75, CpuScheduler.shortestJob(late).averageWaiting(), 1e-9, "without interrupting");
        List<Job> urgent = List.of(new Job(0, 10, 3), new Job(0, 1, 1), new Job(0, 2, 4), new Job(0, 1, 5), new Job(0, 5, 2));
        Check.assertNear(8.2, CpuScheduler.priority(urgent).averageWaiting(), 1e-9, "priority scheduling");
        // Arpaci-Dusseau, Operating Systems: Three Easy Pieces, chapter 7
        List<Job> equal = List.of(job(0, 5), job(0, 5), job(0, 5));
        Check.assertNear(1, CpuScheduler.roundRobin(equal, 1).averageResponse(), 1e-9, "RR answers quickly");
        Check.assertNear(14, CpuScheduler.roundRobin(equal, 1).averageTurnaround(), 1e-9, "and finishes everybody late");
        Check.assertNear(5, CpuScheduler.shortestJob(equal).averageResponse(), 1e-9, "SJF is the opposite");
        Check.assertNear(10, CpuScheduler.shortestJob(equal).averageTurnaround(), 1e-9, "SJF is the opposite");

        // A short job that comes late overtakes a long one, although nobody announced its length.
        Schedule feedback = CpuScheduler.multilevelFeedback(List.of(job(0, 100), job(50, 5)), new int[] {5, 10, 20}, 0);
        Check.assertEquals(0, feedback.response(1), "the new job runs at once");
        Check.assertEquals(5, feedback.turnaround(1), "and is finished within its first quantum");
        // Short jobs keep coming. Without a boost the long one starves until they stop.
        List<Job> stream = new ArrayList<>(List.of(job(0, 20)));
        for (int t = 4; t < 200; t += 4) {
            stream.add(job(t, 4));
        }
        Check.assertEquals(216, CpuScheduler.multilevelFeedback(stream, new int[] {4, 8}, 0).turnaround(0), "starvation");
        Check.assertTrue(CpuScheduler.multilevelFeedback(stream, new int[] {4, 8}, 20).turnaround(0) < 120, "the boost ends it");
        Check.assertEquals(0, CpuScheduler.firstCome(List.of()).slices().size(), "no jobs");
        Check.assertThrows(IllegalArgumentException.class, () -> job(0, 0), "a job has a length");
        Check.assertThrows(IllegalArgumentException.class, () -> CpuScheduler.roundRobin(equal, 0), "a quantum is positive");
        Check.assertThrows(ArithmeticException.class,
                () -> CpuScheduler.firstCome(List.of(job(Integer.MAX_VALUE, 1))), "time does not overflow");
    }

    private static void schedulingRandom() {
        Random random = new Random(31);
        for (int round = 0; round < 1500; round++) {
            List<Job> jobs = new ArrayList<>();
            for (int i = 1 + random.nextInt(6); i > 0; i--) {
                jobs.add(new Job(random.nextInt(25), 1 + random.nextInt(7), random.nextInt(4)));
            }
            int quantum = 1 + random.nextInt(4);
            check(jobs, CpuScheduler.firstCome(jobs), tickByTick(jobs, (i, left) -> 0, false), "first come");
            check(jobs, CpuScheduler.shortestJob(jobs), tickByTick(jobs, (i, left) -> left, false), "shortest job");
            check(jobs, CpuScheduler.shortestRemaining(jobs), tickByTick(jobs, (i, left) -> left, true), "shortest remaining");
            check(jobs, CpuScheduler.priority(jobs), tickByTick(jobs, (i, left) -> jobs.get(i).priority(), true), "priority");
            check(jobs, CpuScheduler.roundRobin(jobs, quantum), turns(jobs, quantum), "round robin");
            int[] quanta = {quantum, 2 * quantum, 4 * quantum};
            int boost = random.nextInt(12);
            Schedule feedback = CpuScheduler.multilevelFeedback(jobs, quanta, boost);
            check(jobs, feedback, feedback(jobs, quanta, boost), "multilevel feedback");
        }
        for (int round = 0; round < 300; round++) { // small enough to try every possible schedule
            List<Job> jobs = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                jobs.add(job(random.nextInt(4), 1 + random.nextInt(3)));
            }
            int[] left = jobs.stream().mapToInt(Job::length).toArray();
            Check.assertEquals(leastTotalEnd(jobs, left, 0),
                    (int) Math.round(3 * CpuScheduler.shortestRemaining(jobs).averageTurnaround())
                            + jobs.stream().mapToInt(Job::arrival).sum(), "shortest remaining is optimal");
        }
    }

    /** Compares the processor tick by tick, and the three measures with their definitions. -1 means idle. */
    private static void check(List<Job> jobs, Schedule schedule, List<Integer> expected, String policy) {
        List<Integer> ticks = new ArrayList<>();
        schedule.slices().forEach(s -> {
            while (ticks.size() < s.start()) {
                ticks.add(-1);
            }
            for (int t = s.start(); t < s.end(); t++) {
                ticks.add(s.job());
            }
        });
        Check.assertEquals(expected, ticks, policy);
        for (int i = 0; i < jobs.size(); i++) {
            int end = expected.lastIndexOf(i) + 1;
            Check.assertEquals(end - jobs.get(i).arrival(), schedule.turnaround(i), policy + ": turnaround");
            Check.assertEquals(expected.indexOf(i) - jobs.get(i).arrival(), schedule.response(i), policy + ": response");
            Check.assertEquals(end - jobs.get(i).arrival() - jobs.get(i).length(), schedule.waiting(i), policy + ": waiting");
        }
    }

    private interface Rank {
        int of(int job, int left);
    }

    private static List<Integer> tickByTick(List<Job> jobs, Rank rank, boolean interrupts) {
        int[] left = jobs.stream().mapToInt(Job::length).toArray();
        List<Integer> ticks = new ArrayList<>();
        int running = -1;
        while (Arrays.stream(left).sum() > 0) {
            if (interrupts || running == -1 || left[running] == 0) {
                running = -1;
                for (int i = 0; i < left.length; i++) {
                    if (left[i] > 0 && jobs.get(i).arrival() <= ticks.size() && (running == -1
                            || rank.of(i, left[i]) < rank.of(running, left[running])
                            || rank.of(i, left[i]) == rank.of(running, left[running])
                            && jobs.get(i).arrival() < jobs.get(running).arrival())) {
                        running = i;
                    }
                }
            }
            ticks.add(running);
            if (running != -1) {
                left[running]--;
            }
        }
        return ticks;
    }

    private static List<Integer> turns(List<Job> jobs, int quantum) {
        int[] left = jobs.stream().mapToInt(Job::length).toArray();
        List<Integer> ticks = new ArrayList<>();
        List<Integer> queue = new ArrayList<>();
        arrivals(jobs, 0, queue);
        while (Arrays.stream(left).sum() > 0) {
            if (queue.isEmpty()) {
                ticks.add(-1);
                arrivals(jobs, ticks.size(), queue);
                continue;
            }
            int job = queue.remove(0);
            for (int i = 0; i < quantum && left[job] > 0; i++) {
                left[job]--;
                ticks.add(job);
                arrivals(jobs, ticks.size(), queue);
            }
            if (left[job] > 0) {
                queue.add(job);
            }
        }
        return ticks;
    }

    private static void arrivals(List<Job> jobs, int time, List<Integer> queue) {
        for (int i = 0; i < jobs.size(); i++) {
            if (jobs.get(i).arrival() == time) {
                queue.add(i);
            }
        }
    }

    /** One list, sorted by (level, moment of joining the level), instead of one queue for each level. */
    private static List<Integer> feedback(List<Job> jobs, int[] quanta, int boost) {
        int n = jobs.size();
        int[] left = jobs.stream().mapToInt(Job::length).toArray();
        int[] level = new int[n];
        int[] used = new int[n];
        long[] joined = new long[n];
        long clock = 0;
        List<Integer> ticks = new ArrayList<>();
        int expired = -1;
        while (Arrays.stream(left).sum() > 0) {
            int now = ticks.size();
            for (int i = 0; i < n; i++) {
                if (jobs.get(i).arrival() == now) {
                    joined[i] = clock++;
                }
            }
            if (expired != -1) {
                joined[expired] = clock++;
                expired = -1;
            }
            if (boost > 0 && now % boost == 0) {
                for (int from = 0; from < quanta.length; from++) {
                    int current = from;
                    List<Integer> members = new ArrayList<>();
                    for (int i = 0; i < n; i++) {
                        if (left[i] > 0 && jobs.get(i).arrival() <= now && level[i] == current) {
                            members.add(i);
                        }
                    }
                    members.sort((a, b) -> Long.compare(joined[a], joined[b]));
                    for (int i : members) {
                        used[i] = 0;
                        joined[i] = clock++;
                        level[i] = -1; // marked, so that no job is moved twice
                    }
                }
                for (int i = 0; i < n; i++) {
                    level[i] = Math.max(level[i], 0);
                }
            }
            int best = -1;
            for (int i = 0; i < n; i++) {
                if (left[i] > 0 && jobs.get(i).arrival() <= now && (best == -1 || level[i] < level[best]
                        || level[i] == level[best] && joined[i] < joined[best])) {
                    best = i;
                }
            }
            ticks.add(best);
            if (best != -1) {
                left[best]--;
                if (++used[best] == quanta[level[best]] && left[best] > 0) {
                    used[best] = 0;
                    level[best] = Math.min(level[best] + 1, quanta.length - 1);
                    expired = best;
                }
            }
        }
        return ticks;
    }

    private static int leastTotalEnd(List<Job> jobs, int[] left, int time) {
        if (Arrays.stream(left).sum() == 0) {
            return 0;
        }
        int best = Integer.MAX_VALUE;
        boolean anyReady = false;
        for (int i = 0; i < left.length; i++) {
            if (left[i] > 0 && jobs.get(i).arrival() <= time) {
                anyReady = true;
                left[i]--;
                best = Math.min(best, (left[i] == 0 ? time + 1 : 0) + leastTotalEnd(jobs, left, time + 1));
                left[i]++;
            }
        }
        return anyReady ? best : leastTotalEnd(jobs, left, time + 1);
    }

    private static void deadlockExamples() {
        // Silberschatz, Galvin and Gagne, chapter on deadlocks
        int[][] held = {{0, 1, 0}, {2, 0, 0}, {3, 0, 2}, {2, 1, 1}, {0, 0, 2}};
        int[][] maximum = {{7, 5, 3}, {3, 2, 2}, {9, 0, 2}, {2, 2, 2}, {4, 3, 3}};
        int[] free = {3, 3, 2};
        Check.assertEquals(List.of(1, 3, 4, 0, 2), Deadlock.safeOrder(free, held, maximum).orElseThrow(), "a safe order");
        Check.assertTrue(Deadlock.mayGrant(free, held, maximum, 1, new int[] {1, 0, 2}), "P1 may have (1,0,2)");
        int[][] after = {{0, 1, 0}, {3, 0, 2}, {3, 0, 2}, {2, 1, 1}, {0, 0, 2}};
        int[] freeAfter = {2, 3, 0};
        Check.assertFalse(Deadlock.mayGrant(freeAfter, after, maximum, 4, new int[] {3, 3, 0}), "P4: not enough is free");
        Check.assertFalse(Deadlock.mayGrant(freeAfter, after, maximum, 0, new int[] {0, 2, 0}), "P0: enough, but unsafe");
        Check.assertThrows(IllegalArgumentException.class,
                () -> Deadlock.mayGrant(free, held, maximum, 3, new int[] {1, 0, 0}), "more than promised");

        int[][] holding = {{0, 1, 0}, {2, 0, 0}, {3, 0, 3}, {2, 1, 1}, {0, 0, 2}};
        int[][] asking = {{0, 0, 0}, {2, 0, 2}, {0, 0, 0}, {1, 0, 0}, {0, 0, 2}};
        Check.assertEquals(List.of(), Deadlock.stuck(new int[3], holding, asking), "no deadlock");
        asking[2][2] = 1;
        Check.assertEquals(List.of(1, 2, 3, 4), Deadlock.stuck(new int[3], holding, asking), "one more request: deadlock");
    }

    private static void deadlockRandom() {
        Random random = new Random(32);
        int stuckRounds = 0;
        for (int round = 0; round < 4000; round++) {
            int n = 1 + random.nextInt(5);
            int[] free = random.ints(2, 0, 4).toArray();
            int[][] held = new int[n][];
            int[][] need = new int[n][];
            int[][] maximum = new int[n][2];
            for (int p = 0; p < n; p++) {
                held[p] = random.ints(2, 0, 4).toArray();
                need[p] = random.ints(2, 0, 7).toArray();
                maximum[p] = new int[] {held[p][0] + need[p][0], held[p][1] + need[p][1]};
            }
            int reachable = finishable(free, held, need, 0, new HashSet<>());
            List<Integer> expected = new ArrayList<>();
            for (int p = 0; p < n; p++) {
                if ((reachable >> p & 1) == 0) {
                    expected.add(p);
                }
            }
            stuckRounds += expected.isEmpty() ? 0 : 1;
            Check.assertEquals(expected, Deadlock.stuck(free, held, need), "who is stuck");
            Optional<List<Integer>> order = Deadlock.safeOrder(free, held, maximum);
            Check.assertEquals(expected.isEmpty(), order.isPresent(), "safe exactly when everybody can finish");
            int[] work = free.clone();
            for (int p : order.orElse(List.of())) {
                Check.assertTrue(need[p][0] <= work[0] && need[p][1] <= work[1], "each one in the order can really finish");
                work[0] += held[p][0];
                work[1] += held[p][1];
            }
            int[] request = {random.nextInt(need[0][0] + 1), random.nextInt(need[0][1] + 1)};
            boolean grant = false;
            if (request[0] <= free[0] && request[1] <= free[1]) {
                int[][] heldAfter = held.clone();
                heldAfter[0] = new int[] {held[0][0] + request[0], held[0][1] + request[1]};
                grant = Deadlock.safeOrder(new int[] {free[0] - request[0], free[1] - request[1]}, heldAfter, maximum).isPresent();
            }
            Check.assertEquals(grant, Deadlock.mayGrant(free, held, maximum, 0, request), "grant only into a safe state");
        }
        Check.assertTrue(stuckRounds > 500 && stuckRounds < 3500, "both answers were tried: " + stuckRounds);
    }

    /** Everybody who finishes in at least one order, by trying all orders. */
    private static int finishable(int[] free, int[][] held, int[][] need, int done, Set<Integer> seen) {
        int result = done;
        if (seen.add(done)) {
            for (int p = 0; p < held.length; p++) {
                if ((done >> p & 1) == 0 && need[p][0] <= free[0] && need[p][1] <= free[1]) {
                    result |= finishable(new int[] {free[0] + held[p][0], free[1] + held[p][1]}, held, need, done | 1 << p, seen);
                }
            }
        }
        return result;
    }

    private record Counter(int value, int a, int b) { }

    private static void races() {
        // count++ is a read into a register and a write back
        Report<Counter> race = Interleavings.explore(new Counter(0, 0, 0), List.of(
                List.of(Interleavings.step("read", s -> new Counter(s.value(), s.value(), s.b())),
                        Interleavings.step("write", s -> new Counter(s.a() + 1, s.a(), s.b()))),
                List.of(Interleavings.step("read", s -> new Counter(s.value(), s.a(), s.value())),
                        Interleavings.step("write", s -> new Counter(s.b() + 1, s.a(), s.b())))), s -> true, 1000);
        Set<Integer> values = new HashSet<>();
        race.finals().forEach(s -> values.add(s.value()));
        Check.assertEquals(Set.of(1, 2), values, "two increments can end at 1");
        Step<Integer> atomic = Interleavings.step("increment", v -> v + 1);
        Check.assertEquals(Set.of(3), Interleavings.explore(0, List.of(List.of(atomic), List.of(atomic), List.of(atomic)),
                v -> true, 1000).finals(), "an atomic increment cannot be lost");
        Check.assertThrows(IllegalStateException.class, () -> Interleavings.explore(0,
                List.of(List.of(atomic), List.of(atomic)), v -> true, 2), "an unfinished search is not an answer");
    }

    /** Shared state of two threads that want to enter; {@code inside} counts who is in the critical section. */
    private record Door(boolean want0, boolean want1, int turn, int inside) {
        Door want(int thread, boolean value) {
            return thread == 0 ? new Door(value, want1, turn, inside) : new Door(want0, value, turn, inside);
        }

        boolean wants(int thread) { return thread == 0 ? want0 : want1; }

        Door turn(int thread) { return new Door(want0, want1, thread, inside); }

        Door enter(int change) { return new Door(want0, want1, turn, inside + change); }
    }

    private static void mutualExclusion() {
        Door start = new Door(false, false, 0, 0);
        List<List<Step<Door>>> checkFirst = new ArrayList<>();
        List<List<Step<Door>>> flagFirst = new ArrayList<>();
        List<List<Step<Door>>> peterson = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            int me = i;
            int other = 1 - i;
            Step<Door> want = Interleavings.step("want", s -> s.want(me, true));
            Step<Door> otherIsAway = Interleavings.waitUntil("wait", s -> !s.wants(other), s -> s);
            Step<Door> enter = Interleavings.step("enter", s -> s.enter(1));
            Step<Door> leave = Interleavings.step("leave", s -> s.enter(-1));
            Step<Door> done = Interleavings.step("done", s -> s.want(me, false));
            checkFirst.add(List.of(otherIsAway, want, enter, leave, done));
            flagFirst.add(List.of(want, otherIsAway, enter, leave, done));
            peterson.add(List.of(want, Interleavings.step("after you", s -> s.turn(other)),
                    Interleavings.waitUntil("wait", s -> !s.wants(other) || s.turn() == me, s -> s), enter, leave, done));
        }
        Report<Door> broken = Interleavings.explore(start, checkFirst, s -> s.inside() <= 1, 1000);
        Check.assertEquals(6, broken.violation().orElseThrow().size(), "check, then act: the shortest way to be inside together");
        Check.assertTrue(broken.deadlock().isEmpty(), "it never blocks");
        Report<Door> polite = Interleavings.explore(start, flagFirst, s -> s.inside() <= 1, 1000);
        Check.assertTrue(polite.violation().isEmpty(), "raising the flag first is exclusive");
        Check.assertEquals(List.of("T0: want", "T1: want"), polite.deadlock().orElseThrow(), "but both can wait forever");
        Report<Door> right = Interleavings.explore(start, peterson, s -> s.inside() <= 1, 1000);
        Check.assertTrue(right.violation().isEmpty() && right.deadlock().isEmpty(), "Peterson's algorithm has neither problem");
    }

    private static void philosophers() {
        int n = 3;
        for (boolean ordered : new boolean[] {false, true}) {
            List<List<Step<List<Boolean>>>> table = new ArrayList<>(); // forks: true when somebody holds it
            for (int i = 0; i < n; i++) {
                int left = i;
                int right = (i + 1) % n;
                int first = ordered ? Math.min(left, right) : left;
                int second = ordered ? Math.max(left, right) : right;
                table.add(List.of(take(first), take(second), put(first), put(second)));
            }
            Report<List<Boolean>> report = Interleavings.explore(List.of(false, false, false), table, s -> true, 10_000);
            Check.assertEquals(!ordered, report.deadlock().isPresent(), "a fixed order of the forks prevents the deadlock");
            Check.assertEquals(ordered ? 0 : n, report.deadlock().map(List::size).orElse(0), "each one took a single fork");
            Check.assertEquals(Set.of(List.of(false, false, false)), report.finals(), "all forks are back on the table");
        }
    }

    private static Step<List<Boolean>> take(int fork) {
        return Interleavings.waitUntil("take " + fork, s -> !s.get(fork), s -> with(s, fork, true));
    }

    private static Step<List<Boolean>> put(int fork) { return Interleavings.step("put " + fork, s -> with(s, fork, false)); }

    private static List<Boolean> with(List<Boolean> list, int index, boolean value) {
        List<Boolean> copy = new ArrayList<>(list);
        copy.set(index, value);
        return List.copyOf(copy);
    }

    private record Buffer(int spaces, int items, int lock) { }

    private static void boundedBuffer() {
        Step<Buffer> space = Interleavings.waitUntil("P(spaces)", s -> s.spaces() > 0, s -> new Buffer(s.spaces() - 1, s.items(), s.lock()));
        Step<Buffer> item = Interleavings.waitUntil("P(items)", s -> s.items() > 0, s -> new Buffer(s.spaces(), s.items() - 1, s.lock()));
        Step<Buffer> lock = Interleavings.waitUntil("P(lock)", s -> s.lock() > 0, s -> new Buffer(s.spaces(), s.items(), 0));
        Step<Buffer> unlock = Interleavings.step("V(lock)", s -> new Buffer(s.spaces(), s.items(), 1));
        Step<Buffer> addItem = Interleavings.step("V(items)", s -> new Buffer(s.spaces(), s.items() + 1, s.lock()));
        Step<Buffer> addSpace = Interleavings.step("V(spaces)", s -> new Buffer(s.spaces() + 1, s.items(), s.lock()));
        Buffer empty = new Buffer(1, 0, 1);
        Report<Buffer> right = Interleavings.explore(empty, List.of(
                List.of(space, lock, unlock, addItem, space, lock, unlock, addItem),
                List.of(item, lock, unlock, addSpace, item, lock, unlock, addSpace)), s -> s.items() + s.spaces() <= 1, 1000);
        Check.assertTrue(right.deadlock().isEmpty() && right.violation().isEmpty(), "wait for the item, then lock");
        Report<Buffer> wrong = Interleavings.explore(empty, List.of(List.of(space, lock, unlock, addItem),
                List.of(lock, item, unlock, addSpace)), s -> true, 1000);
        Check.assertEquals(List.of("T1: P(lock)", "T0: P(spaces)"), sorted(wrong.deadlock().orElseThrow()),
                "lock, then wait for the item: the producer can never bring it");
    }

    private static List<String> sorted(List<String> steps) { return steps.stream().sorted(java.util.Comparator.reverseOrder()).toList(); }

    /** Random programs, against running every order separately without remembering states. */
    private static void interleavingsRandom() {
        Random random = new Random(33);
        int deadlocks = 0;
        for (int round = 0; round < 1500; round++) {
            List<List<Step<Integer>>> threads = new ArrayList<>();
            for (int t = 0; t < 3; t++) {
                List<Step<Integer>> steps = new ArrayList<>();
                for (int i = random.nextInt(4); i > 0; i--) {
                    int value = random.nextInt(5);
                    steps.add(switch (random.nextInt(4)) {
                        case 0 -> Interleavings.step("add", s -> (s + value) % 7);
                        case 1 -> Interleavings.step("set", s -> value);
                        case 2 -> Interleavings.step("multiply", s -> s * value % 7);
                        default -> Interleavings.waitUntil("wait", s -> s >= value, s -> s - value);
                    });
                }
                threads.add(steps);
            }
            Set<Integer> finals = new HashSet<>();
            int[] shortest = {Integer.MAX_VALUE, Integer.MAX_VALUE};
            everyOrder(1, threads, new int[3], 0, finals, shortest);
            Report<Integer> report = Interleavings.explore(1, threads, s -> s != 6, 100_000);
            Check.assertEquals(finals, report.finals(), "every possible result, and no other");
            Check.assertEquals(shortest[0], report.deadlock().map(List::size).orElse(Integer.MAX_VALUE), "shortest deadlock");
            Check.assertEquals(shortest[1], report.violation().map(List::size).orElse(Integer.MAX_VALUE), "shortest violation");
            deadlocks += report.deadlock().isPresent() ? 1 : 0;
        }
        Check.assertTrue(deadlocks > 100 && deadlocks < 1400, "both kinds were tried: " + deadlocks);
    }

    private static void everyOrder(int state, List<List<Step<Integer>>> threads, int[] at, int steps, Set<Integer> finals,
                                   int[] shortest) {
        if (state == 6) {
            shortest[1] = Math.min(shortest[1], steps);
        }
        boolean finished = true;
        boolean moved = false;
        for (int t = 0; t < at.length; t++) {
            if (at[t] < threads.get(t).size()) {
                finished = false;
                Step<Integer> step = threads.get(t).get(at[t]);
                if (step.ready().test(state)) {
                    moved = true;
                    at[t]++;
                    everyOrder(step.effect().apply(state), threads, at, steps + 1, finals, shortest);
                    at[t]--;
                }
            }
        }
        if (finished) {
            finals.add(state);
        } else if (!moved) {
            shortest[0] = Math.min(shortest[0], steps);
        }
    }
}
