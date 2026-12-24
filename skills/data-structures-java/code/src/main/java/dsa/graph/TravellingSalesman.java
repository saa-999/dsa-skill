package dsa.graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The cheapest round trip through every vertex. NP-hard, so choose what to give up: size ({@link #exact}) or the promise of
 * the best answer ({@link #quick}).
 */
public final class TravellingSalesman {

    /** 2¹⁹ · 19 table entries of 8 bytes are 80 MB, and every further vertex more than doubles that. */
    static final int MAX_EXACT_VERTICES = 20;

    private TravellingSalesman() { }

    /** Vertices in visiting order, starting with 0. The cost includes the way back to 0. */
    public record Tour(List<Integer> order, double cost) {
        public Tour {
            order = List.copyOf(order);
        }
    }

    /**
     * Held–Karp (1962), dynamic programming over sets, O(2ⱽ · V²) time instead of (V − 1)! orders.
     * {@code best[set][last]} is the cheapest way to start at 0, visit exactly {@code set}, and stand at {@code last}: the
     * order of the earlier visits no longer matters. With all costs equal this finds a Hamiltonian cycle.
     *
     * @param cost {@code cost[i][j]} from i to j; need not be symmetric; positive infinity means there is no way
     * @return empty if no round trip exists
     */
    public static Optional<Tour> exact(double[][] cost) {
        requireSquare(cost);
        int n = cost.length;
        if (n > MAX_EXACT_VERTICES) {
            throw new IllegalArgumentException("exact search is limited to " + MAX_EXACT_VERTICES + " vertices");
        }
        if (n == 1) {
            return Optional.of(new Tour(List.of(0), 0));
        }
        int others = n - 1; // vertex 0 is always the start, so bit i stands for vertex i + 1
        double[][] best = new double[1 << others][others];
        for (int set = 1; set < best.length; set++) {
            for (int last = 0; last < others; last++) {
                if ((set >> last & 1) == 0) {
                    best[set][last] = Double.POSITIVE_INFINITY;
                } else if (set == 1 << last) {
                    best[set][last] = cost[0][last + 1];
                } else {
                    int before = bestLast(best[set & ~(1 << last)], cost, last + 1);
                    best[set][last] = best[set & ~(1 << last)][before] + cost[before + 1][last + 1];
                }
            }
        }
        int set = best.length - 1;
        int last = bestLast(best[set], cost, 0);
        double total = best[set][last] + cost[last + 1][0];
        if (total == Double.POSITIVE_INFINITY) {
            return Optional.empty();
        }
        List<Integer> order = new ArrayList<>();
        while (set != 0) { // walk back by asking the same question again, which saves a second table
            order.add(last + 1);
            set &= ~(1 << last);
            last = bestLast(best[set], cost, order.get(order.size() - 1));
        }
        order.add(0);
        Collections.reverse(order);
        return Optional.of(new Tour(order, total));
    }

    private static int bestLast(double[] row, double[][] cost, int next) {
        int best = 0;
        for (int i = 1; i < row.length; i++) {
            if (row[i] + cost[i + 1][next] < row[best] + cost[best + 1][next]) {
                best = i;
            }
        }
        return best;
    }

    /**
     * Nearest neighbour, then 2-opt: while two edges of the tour can be replaced by a cheaper pair, reverse the part
     * between them. Fast enough for thousands of vertices, usually close to the best tour, without a promise.
     *
     * @param cost symmetric and finite: reversing a part must not change its cost
     */
    public static Tour quick(double[][] cost) {
        requireSquare(cost);
        int n = cost.length;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j && (cost[i][j] != cost[j][i] || Double.isInfinite(cost[i][j]))) {
                    throw new IllegalArgumentException("costs must be symmetric and finite");
                }
            }
        }
        int[] tour = nearestNeighbour(cost);
        boolean improved = true;
        while (improved) {
            improved = false;
            for (int i = 0; i < n - 2; i++) {
                for (int j = i + 2; j < n; j++) {
                    int a = tour[i];
                    int b = tour[i + 1];
                    int c = tour[j];
                    int d = tour[(j + 1) % n];
                    double old = cost[a][b] + cost[c][d];
                    if (cost[a][c] + cost[b][d] < old - 1e-9 * Math.abs(old)) { // rounding must not count as progress
                        reverse(tour, i + 1, j);
                        improved = true;
                    }
                }
            }
        }
        double total = 0;
        for (int i = 0; i < n && n > 1; i++) {
            total += cost[tour[i]][tour[(i + 1) % n]];
        }
        return new Tour(Arrays.stream(tour).boxed().toList(), total);
    }

    private static int[] nearestNeighbour(double[][] cost) {
        int[] tour = new int[cost.length];
        boolean[] visited = new boolean[cost.length];
        visited[0] = true;
        for (int i = 1; i < tour.length; i++) {
            int nearest = -1;
            for (int v = 0; v < tour.length; v++) {
                if (!visited[v] && (nearest == -1 || cost[tour[i - 1]][v] < cost[tour[i - 1]][nearest])) {
                    nearest = v;
                }
            }
            tour[i] = nearest;
            visited[nearest] = true;
        }
        return tour;
    }

    private static void reverse(int[] tour, int from, int to) {
        for (; from < to; from++, to--) {
            int swap = tour[from];
            tour[from] = tour[to];
            tour[to] = swap;
        }
    }

    private static void requireSquare(double[][] cost) {
        if (cost.length == 0) {
            throw new IllegalArgumentException("there must be at least one vertex");
        }
        for (double[] row : cost) {
            if (row.length != cost.length) {
                throw new IllegalArgumentException("the cost table must be square");
            }
            for (double value : row) {
                if (!(value >= 0)) {
                    throw new IllegalArgumentException("costs must not be negative: " + value);
                }
            }
        }
    }
}
