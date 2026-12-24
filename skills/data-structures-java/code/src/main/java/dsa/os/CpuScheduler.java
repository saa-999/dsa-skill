package dsa.os;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.TreeSet;

/**
 * Who gets the processor next? One processor, jobs that only compute, switching is free.
 *
 * <pre>
 * policy                 interrupts?       good at                         bad at
 * first come             no                simple                          short jobs wait behind a long one
 * shortest job           no                lowest average wait*            must know the length; long jobs may starve
 * shortest remaining     on arrival        lowest average turnaround       the same
 * priority               on arrival        urgent work first               low priority may starve
 * round robin            after a quantum   quick first response            average turnaround
 * multilevel feedback    quantum, arrival  quick response, unknown length  many knobs
 *                                          * when all jobs are there from the start
 * </pre>
 */
public final class CpuScheduler {

    private CpuScheduler() { }

    /** A lower priority number is more urgent. */
    public record Job(int arrival, int length, int priority) {
        public Job {
            if (arrival < 0 || length < 1) {
                throw new IllegalArgumentException("arrival must be 0 or later and length at least 1");
            }
        }
    }

    /** The job with this index ran from start up to, not including, end. */
    public record Slice(int job, int start, int end) { }

    /** Who ran when, and what that meant for each job. */
    public static final class Schedule {
        private final List<Job> jobs;
        private final List<Slice> slices;

        private Schedule(List<Job> jobs, List<Slice> slices) {
            this.jobs = List.copyOf(jobs);
            this.slices = List.copyOf(slices);
        }

        public List<Slice> slices() { return slices; }

        /** From arrival to the end: what a batch job cares about. */
        public int turnaround(int job) {
            int end = 0;
            for (Slice s : slices) {
                end = s.job() == job ? s.end() : end;
            }
            return end - jobs.get(job).arrival();
        }

        /** Time spent ready but not running. */
        public int waiting(int job) { return turnaround(job) - jobs.get(job).length(); }

        /** From arrival to the first moment on the processor: what a person at a keyboard cares about. */
        public int response(int job) {
            return slices.stream().filter(s -> s.job() == job).findFirst().orElseThrow().start() - jobs.get(job).arrival();
        }

        public double averageTurnaround() { return average(this::turnaround); }

        public double averageWaiting() { return average(this::waiting); }

        public double averageResponse() { return average(this::response); }

        private double average(java.util.function.IntUnaryOperator measure) {
            return java.util.stream.IntStream.range(0, jobs.size()).map(measure).average().orElse(0);
        }
    }

    public static Schedule firstCome(List<Job> jobs) {
        return byRank(jobs, (job, left) -> 0, false);
    }

    public static Schedule shortestJob(List<Job> jobs) {
        return byRank(jobs, (job, left) -> left, false);
    }

    /** Shortest job first that may interrupt. No other policy has a lower average turnaround. */
    public static Schedule shortestRemaining(List<Job> jobs) {
        return byRank(jobs, (job, left) -> left, true);
    }

    public static Schedule priority(List<Job> jobs) {
        return byRank(jobs, (job, left) -> job.priority(), true);
    }

    @FunctionalInterface
    private interface Rank {
        int of(Job job, int left);
    }

    /** Runs the ready job with the lowest rank; ties go to the earlier arrival, then to the lower index. */
    private static Schedule byRank(List<Job> jobs, Rank rank, boolean interrupts) {
        int[] left = lengths(jobs);
        List<Integer> arriving = byArrival(jobs);
        // A job's rank changes only while it runs, and then it is not in the set, so the order stays valid.
        TreeSet<Integer> ready = new TreeSet<>(Comparator.<Integer>comparingInt(i -> rank.of(jobs.get(i), left[i]))
                .thenComparingInt(i -> jobs.get(i).arrival()).thenComparingInt(i -> i));
        List<Slice> slices = new ArrayList<>();
        int time = 0;
        int next = 0;
        while (next < arriving.size() || !ready.isEmpty()) {
            if (ready.isEmpty()) {
                time = Math.max(time, jobs.get(arriving.get(next)).arrival()); // idle until somebody comes
            }
            while (next < arriving.size() && jobs.get(arriving.get(next)).arrival() <= time) {
                ready.add(arriving.get(next++));
            }
            int job = ready.pollFirst();
            int run = left[job];
            if (interrupts && next < arriving.size()) {
                run = Math.min(run, jobs.get(arriving.get(next)).arrival() - time); // decide again at the next arrival
            }
            run(slices, job, time, run);
            time += run;
            left[job] -= run;
            if (left[job] > 0) {
                ready.add(job);
            }
        }
        return new Schedule(jobs, slices);
    }

    /** Everybody gets a turn of at most {@code quantum}. A job that arrives during a turn queues before the one it ends. */
    public static Schedule roundRobin(List<Job> jobs, int quantum) {
        return multilevelFeedback(jobs, new int[] {quantum}, 0);
    }

    /**
     * Learns the length of a job by watching it. New jobs start on the top level; a job that uses up its quantum moves one
     * level down; the highest level that is not empty runs. Short jobs therefore finish near the top without anybody
     * announcing their length. Every {@code boost} time units all jobs return to the top, so that long ones do not starve.
     *
     * <p>Moves in steps of one time unit, so the cost grows with the total length of the jobs.
     *
     * @param quanta one quantum for each level, top first
     * @param boost  0 for never
     */
    public static Schedule multilevelFeedback(List<Job> jobs, int[] quanta, int boost) {
        if (quanta.length == 0 || java.util.Arrays.stream(quanta).anyMatch(q -> q < 1) || boost < 0) {
            throw new IllegalArgumentException("each quantum must be at least 1 and boost not negative");
        }
        int[] left = lengths(jobs);
        int[] used = new int[jobs.size()]; // of the current quantum; kept when somebody interrupts, or a job could cheat
        List<Integer> arriving = byArrival(jobs);
        List<Deque<Integer>> levels = new ArrayList<>();
        for (int i = 0; i < quanta.length; i++) {
            levels.add(new ArrayDeque<>());
        }
        List<Slice> slices = new ArrayList<>();
        int next = 0;
        int finished = 0;
        int expired = -1;      // a job whose quantum just ended, and the level it goes to
        int expiredLevel = 0;
        for (int time = 0; finished < jobs.size(); time++) {
            while (next < arriving.size() && jobs.get(arriving.get(next)).arrival() <= time) {
                levels.get(0).addLast(arriving.get(next++));
            }
            if (expired != -1) {
                levels.get(expiredLevel).addLast(expired);
                expired = -1;
            }
            if (boost > 0 && time > 0 && time % boost == 0) {
                for (int i = 0; i < levels.size(); i++) {
                    levels.get(i).forEach(job -> used[job] = 0);
                    if (i > 0) {
                        levels.get(0).addAll(levels.get(i));
                        levels.get(i).clear();
                    }
                }
            }
            int level = 0;
            while (level < levels.size() && levels.get(level).isEmpty()) {
                level++;
            }
            if (level == levels.size()) {
                time = jobs.get(arriving.get(next)).arrival() - 1; // idle: jump to the next arrival
                continue;
            }
            int job = levels.get(level).peekFirst(); // stays in front, so after an interruption it continues first
            run(slices, job, time, 1);
            used[job]++;
            if (--left[job] == 0) {
                levels.get(level).removeFirst();
                finished++;
            } else if (used[job] == quanta[level]) {
                levels.get(level).removeFirst();
                used[job] = 0;
                expired = job;
                expiredLevel = Math.min(level + 1, quanta.length - 1);
            }
        }
        return new Schedule(jobs, slices);
    }

    private static void run(List<Slice> slices, int job, int start, int length) {
        int last = slices.size() - 1;
        if (last >= 0 && slices.get(last).job() == job && slices.get(last).end() == start) {
            slices.set(last, new Slice(job, slices.get(last).start(), start + length)); // it simply kept running
        } else {
            slices.add(new Slice(job, start, start + length));
        }
    }

    private static int[] lengths(List<Job> jobs) {
        long latestEnd = jobs.stream().mapToLong(Job::arrival).max().orElse(0) + jobs.stream().mapToLong(Job::length).sum();
        Math.toIntExact(latestEnd); // no schedule ends later, so this one check rules out overflow everywhere
        return jobs.stream().mapToInt(Job::length).toArray();
    }

    private static List<Integer> byArrival(List<Job> jobs) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < jobs.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt(i -> jobs.get(i).arrival())); // stable: equal arrivals keep their order
        return order;
    }
}
