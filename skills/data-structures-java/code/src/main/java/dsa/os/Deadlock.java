package dsa.os;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Deadlock: everyone waits for something that another waiter holds. It needs all four of these (Coffman et al., 1971), so
 * breaking one prevents it: exclusive use, holding while waiting, no taking away, and a circle of waiters.
 *
 * <p>In the tables, a row is a process and a column a kind of resource. Both methods play the same game: find someone who
 * can finish with what is free, let them finish and hand everything back, repeat. It costs O(processes² · resources), and
 * the order of picking does not matter, because finishing only ever adds free resources.
 */
public final class Deadlock {

    private Deadlock() { }

    /**
     * <b>Avoidance</b>, the banker's algorithm (Dijkstra, 1965). Safe means: even if everybody now asks for their declared
     * maximum, some order lets all of them finish.
     *
     * @return such an order, or empty if the state is unsafe. Unsafe is not a deadlock yet; it can become one.
     */
    public static Optional<List<Integer>> safeOrder(int[] free, int[][] held, int[][] maximum) {
        int[][] need = new int[held.length][];
        for (int p = 0; p < held.length; p++) {
            need[p] = new int[free.length];
            for (int r = 0; r < free.length; r++) {
                need[p][r] = maximum[p][r] - held[p][r];
                if (need[p][r] < 0) {
                    throw new IllegalArgumentException("process " + p + " holds more than its maximum");
                }
            }
        }
        List<Integer> order = finishAll(free, held, need);
        return order.size() == held.length ? Optional.of(order) : Optional.empty();
    }

    /** Would the state still be safe after giving this to the process? If not, the process has to wait. */
    public static boolean mayGrant(int[] free, int[][] held, int[][] maximum, int process, int[] request) {
        int[] freeAfter = free.clone();
        int[][] heldAfter = held.clone();
        heldAfter[process] = held[process].clone();
        for (int r = 0; r < free.length; r++) {
            if (request[r] < 0 || request[r] > maximum[process][r] - held[process][r]) {
                throw new IllegalArgumentException("the request breaks the promised maximum");
            }
            if (request[r] > free[r]) {
                return false;
            }
            freeAfter[r] -= request[r];
            heldAfter[process][r] += request[r];
        }
        return safeOrder(freeAfter, heldAfter, maximum).isPresent();
    }

    /**
     * <b>Detection</b>: who can never go on, given what each one waits for right now? That is everybody in a deadlock and
     * everybody who waits for them. Empty means no deadlock.
     */
    public static List<Integer> stuck(int[] free, int[][] held, int[][] waitingFor) {
        List<Integer> stuck = new ArrayList<>();
        List<Integer> finished = finishAll(free, held, waitingFor);
        for (int p = 0; p < held.length; p++) {
            if (!finished.contains(p)) {
                stuck.add(p);
            }
        }
        return stuck;
    }

    private static List<Integer> finishAll(int[] free, int[][] held, int[][] need) {
        int[] work = free.clone();
        boolean[] done = new boolean[held.length];
        List<Integer> order = new ArrayList<>();
        boolean progress = true;
        while (progress) {
            progress = false;
            for (int p = 0; p < held.length; p++) {
                if (!done[p] && fits(need[p], work)) {
                    for (int r = 0; r < work.length; r++) {
                        work[r] = Math.addExact(work[r], held[p][r]);
                    }
                    done[p] = true;
                    order.add(p);
                    progress = true;
                }
            }
        }
        return order;
    }

    private static boolean fits(int[] need, int[] free) {
        for (int r = 0; r < free.length; r++) {
            if (need[r] > free[r]) {
                return false;
            }
        }
        return true;
    }
}
