package dsa.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Shortest paths beyond BFS and Dijkstra. The weights decide which one is right.
 *
 * <pre>
 * algorithm         time        weights           use it for
 * 0-1 BFS           O(V + E)    only 0 and 1      "how many walls must I break?"
 * DAG paths         O(V + E)    any               no cycles: schedules, longest path by negating the weights
 * Bellman–Ford      O(V · E)    any               negative weights, finding a negative cycle
 * at most k edges   O(k · E)    any               "cheapest flight with at most k − 1 stops"
 * Floyd–Warshall    O(V³)       any               all pairs, up to about a thousand vertices
 * </pre>
 *
 * <p>Costs are {@code double}. Whole numbers are exact up to 2⁵³. With fractions such as 0.1, a cycle of weight zero can
 * come out slightly negative, so scale to whole numbers (cents, not riyals) before looking for negative cycles.
 */
public final class ShortestPathAlgorithms {

    private static final double INF = Double.POSITIVE_INFINITY;

    private ShortestPathAlgorithms() { }

    /**
     * BFS with a deque: a 0-edge stays in the current layer and goes to the front, a 1-edge goes to the back. The deque
     * therefore holds at most two distances at a time, in order, and does the work of Dijkstra's heap in O(1).
     */
    public static GraphAlgorithms.ShortestPaths zeroOneBfs(Graph g, int source) {
        g.validate(source);
        for (Graph.Edge e : g.edges()) {
            if (e.weight() != 0 && e.weight() != 1) {
                throw new IllegalArgumentException("weights must be 0 or 1: " + e);
            }
        }
        double[] dist = distancesFrom(g, source);
        int[] parent = noParents(g);
        boolean[] done = new boolean[g.vertexCount()];
        Deque<Integer> deque = new ArrayDeque<>();
        deque.add(source);
        while (!deque.isEmpty()) {
            int v = deque.pollFirst();
            if (done[v]) {
                continue; // entered twice: the shorter entry was in front
            }
            done[v] = true;
            for (Graph.Edge e : g.neighbors(v)) {
                if (dist[v] + e.weight() < dist[e.to()]) {
                    dist[e.to()] = dist[v] + e.weight();
                    parent[e.to()] = v;
                    if (e.weight() == 0) {
                        deque.addFirst(e.to());
                    } else {
                        deque.addLast(e.to());
                    }
                }
            }
        }
        return new GraphAlgorithms.ShortestPaths(dist, parent);
    }

    /**
     * Relaxes each edge once, in topological order: when a vertex is reached, all paths into it are already known.
     * For the longest path (the critical path of a schedule), negate the weights and the result.
     *
     * @throws IllegalArgumentException if the graph is undirected or has a cycle
     */
    public static GraphAlgorithms.ShortestPaths dagPaths(Graph g, int source) {
        g.validate(source);
        double[] dist = distancesFrom(g, source);
        int[] parent = noParents(g);
        for (int v : GraphAlgorithms.topologicalOrder(g)) {
            relaxAll(g, v, dist, parent);
        }
        return new GraphAlgorithms.ShortestPaths(dist, parent);
    }

    /**
     * Bellman–Ford. After round i, every shortest path of at most i edges is found, and a shortest path without a
     * negative cycle has at most V − 1 edges. What still improves in round V is fed by a negative cycle: those vertices,
     * and everything they reach, have no shortest path and get distance −∞ (and an empty {@code pathTo}).
     * In an undirected graph one negative edge is already such a cycle: walk it back and forth.
     */
    public static GraphAlgorithms.ShortestPaths bellmanFord(Graph g, int source) {
        g.validate(source);
        double[] dist = distancesFrom(g, source);
        int[] parent = noParents(g);
        boolean changed = true;
        for (int round = 1; round < g.vertexCount() && changed; round++) {
            changed = false;
            for (int v = 0; v < g.vertexCount(); v++) {
                changed |= relaxAll(g, v, dist, parent) != -1;
            }
        }
        Deque<Integer> endless = new ArrayDeque<>();
        for (int v = 0; v < g.vertexCount(); v++) {
            for (Graph.Edge e : g.neighbors(v)) {
                if (dist[v] + e.weight() < dist[e.to()]) {
                    endless.add(e.to());
                }
            }
        }
        while (!endless.isEmpty()) {
            int v = endless.poll();
            if (dist[v] != Double.NEGATIVE_INFINITY) {
                dist[v] = Double.NEGATIVE_INFINITY;
                parent[v] = -1;
                for (Graph.Edge e : g.neighbors(v)) {
                    endless.add(e.to());
                }
            }
        }
        return new GraphAlgorithms.ShortestPaths(dist, parent);
    }

    /**
     * Cheapest cost with at most {@code maxEdges} edges. Each round reads a copy of the round before; reading the array
     * that is being written would let one round use several edges, which is the classic bug in this problem.
     */
    public static double[] cheapestWithin(Graph g, int source, int maxEdges) {
        g.validate(source);
        if (maxEdges < 0) {
            throw new IllegalArgumentException("maxEdges must not be negative");
        }
        double[] dist = distancesFrom(g, source);
        for (int round = 0; round < maxEdges; round++) {
            double[] previous = dist.clone();
            for (int v = 0; v < g.vertexCount(); v++) {
                for (Graph.Edge e : g.neighbors(v)) {
                    dist[e.to()] = Math.min(dist[e.to()], previous[v] + e.weight());
                }
            }
            if (Arrays.equals(previous, dist)) {
                break; // nothing changed, so no later round changes anything
            }
        }
        return dist;
    }

    /**
     * Some cycle whose weights add up to less than zero, as vertices with the first one repeated at the end. With
     * weights −log(rate) on currency pairs, this is an arbitrage. Every vertex starts at 0, so no part is missed.
     */
    public static Optional<List<Integer>> negativeCycle(Graph g) {
        double[] dist = new double[g.vertexCount()];
        int[] parent = noParents(g);
        int last = -1;
        for (int round = 0; round < g.vertexCount(); round++) {
            last = -1;
            for (int v = 0; v < g.vertexCount(); v++) {
                last = Math.max(last, relaxAll(g, v, dist, parent));
            }
            if (last == -1) {
                return Optional.empty();
            }
        }
        if (last == -1) {
            return Optional.empty(); // a graph without vertices
        }
        int onCycle = last;
        for (int i = 0; i < g.vertexCount(); i++) {
            onCycle = parent[onCycle]; // the changed vertex may only hang off the cycle: V steps back lead into it
        }
        List<Integer> cycle = new ArrayList<>(List.of(onCycle));
        for (int v = parent[onCycle]; v != onCycle; v = parent[v]) {
            cycle.add(v);
        }
        cycle.add(onCycle);
        Collections.reverse(cycle);
        return Optional.of(cycle);
    }

    /** All shortest distances, and the first step of each path. Built only by {@link #floydWarshall}. */
    public static final class AllPairs {
        private final double[][] dist;
        private final int[][] next;

        private AllPairs(double[][] dist, int[][] next) {
            this.dist = dist;
            this.next = next;
        }

        /** Positive infinity if there is no path. */
        public double distance(int from, int to) { return dist[from][to]; }

        /** The vertices of a shortest path, or an empty list if there is none. */
        public List<Integer> path(int from, int to) {
            List<Integer> path = new ArrayList<>();
            if (dist[from][to] == INF) {
                return path;
            }
            path.add(from);
            for (int v = from; v != to; ) {
                v = next[v][to];
                path.add(v);
            }
            return path;
        }
    }

    /**
     * Floyd–Warshall. After step k, {@code dist[i][j]} is the shortest path that uses only 0..k in between, so k must be
     * the outer loop. Memory is 12 V² bytes: 1,000 vertices take 12 MB, 10,000 take 1.2 GB.
     *
     * @throws IllegalArgumentException if there is a negative cycle
     */
    public static AllPairs floydWarshall(Graph g) {
        int n = g.vertexCount();
        double[][] dist = new double[n][n];
        int[][] next = new int[n][n];
        for (int v = 0; v < n; v++) {
            Arrays.fill(dist[v], INF);
            dist[v][v] = 0;
            for (Graph.Edge e : g.neighbors(v)) {
                if (e.weight() < dist[v][e.to()]) { // keep the cheapest of parallel edges
                    dist[v][e.to()] = e.weight();
                    next[v][e.to()] = e.to();
                }
            }
        }
        for (int k = 0; k < n; k++) {
            if (dist[k][k] < 0) {
                throw new IllegalArgumentException("negative cycle through vertex " + k);
            }
            for (int i = 0; i < n; i++) {
                if (dist[i][k] == INF) {
                    continue;
                }
                for (int j = 0; j < n; j++) {
                    if (dist[i][k] + dist[k][j] < dist[i][j]) {
                        dist[i][j] = dist[i][k] + dist[k][j];
                        next[i][j] = next[i][k];
                    }
                }
            }
        }
        for (int v = 0; v < n; v++) {
            if (dist[v][v] < 0) {
                throw new IllegalArgumentException("negative cycle through vertex " + v);
            }
        }
        return new AllPairs(dist, next);
    }

    private static double[] distancesFrom(Graph g, int source) {
        double[] dist = new double[g.vertexCount()];
        Arrays.fill(dist, INF);
        dist[source] = 0;
        return dist;
    }

    private static int[] noParents(Graph g) {
        int[] parent = new int[g.vertexCount()];
        Arrays.fill(parent, -1);
        return parent;
    }

    /** Relaxes the edges that leave v. Returns a vertex that got closer, or -1. */
    private static int relaxAll(Graph g, int v, double[] dist, int[] parent) {
        int improved = -1;
        for (Graph.Edge e : g.neighbors(v)) {
            if (dist[v] + e.weight() < dist[e.to()]) { // ∞ + weight is not less than ∞, so unreached vertices do nothing
                dist[e.to()] = dist[v] + e.weight();
                parent[e.to()] = v;
                improved = e.to();
            }
        }
        return improved;
    }
}
