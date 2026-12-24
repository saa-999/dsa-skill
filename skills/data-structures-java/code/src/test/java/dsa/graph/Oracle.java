package dsa.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Random small graphs, and slow answers that are simple enough to be trusted. */
final class Oracle {

    static final double INF = Double.POSITIVE_INFINITY;

    private Oracle() { }

    /** Loops and parallel edges are allowed on purpose: real input has them. Weights are whole numbers. */
    static Graph randomGraph(Random random, int vertices, int edges, boolean directed, int minWeight, int maxWeight) {
        Graph g = new Graph(vertices, directed);
        for (int i = 0; i < edges; i++) {
            g.addEdge(random.nextInt(vertices), random.nextInt(vertices),
                    minWeight + random.nextInt(maxWeight - minWeight + 1));
        }
        return g;
    }

    /** {@code reach[a][b]}: is there a path, possibly of length 0? One search per vertex. */
    static boolean[][] reach(Graph g) {
        boolean[][] reach = new boolean[g.vertexCount()][];
        for (int v = 0; v < reach.length; v++) {
            reach[v] = new boolean[reach.length];
            for (int w : GraphAlgorithms.dfsOrder(g, v)) {
                reach[v][w] = true;
            }
        }
        return reach;
    }

    /** {@code onNegativeCycle[v]}, by trying every simple cycle. */
    static boolean[] onNegativeCycle(Graph g) {
        boolean[] result = new boolean[g.vertexCount()];
        for (int v = 0; v < result.length; v++) {
            result[v] = negativeReturn(g, v, v, 0, new boolean[result.length]);
        }
        return result;
    }

    private static boolean negativeReturn(Graph g, int start, int v, double cost, boolean[] seen) {
        for (Graph.Edge e : g.neighbors(v)) {
            if (e.to() == start) {
                if (cost + e.weight() < 0) {
                    return true;
                }
            } else if (!seen[e.to()]) {
                seen[e.to()] = true;
                boolean found = negativeReturn(g, start, e.to(), cost + e.weight(), seen);
                seen[e.to()] = false;
                if (found) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Cheapest simple path from source to every vertex, by trying all of them. */
    static double[] cheapestSimplePaths(Graph g, int source) {
        double[] best = new double[g.vertexCount()];
        java.util.Arrays.fill(best, INF);
        boolean[] seen = new boolean[best.length];
        seen[source] = true;
        tryPaths(g, source, 0, seen, best);
        return best;
    }

    private static void tryPaths(Graph g, int v, double cost, boolean[] seen, double[] best) {
        best[v] = Math.min(best[v], cost);
        for (Graph.Edge e : g.neighbors(v)) {
            if (!seen[e.to()]) {
                seen[e.to()] = true;
                tryPaths(g, e.to(), cost + e.weight(), seen, best);
                seen[e.to()] = false;
            }
        }
    }

    /** Lowers best[w] for every walk of at most {@code edgesLeft} edges. */
    static void tryWalks(Graph g, int v, double cost, int edgesLeft, double[] best) {
        best[v] = Math.min(best[v], cost);
        if (edgesLeft > 0) {
            for (Graph.Edge e : g.neighbors(v)) {
                tryWalks(g, e.to(), cost + e.weight(), edgesLeft - 1, best);
            }
        }
    }

    /** Cost of a list of vertices, taking the cheapest edge for each step; infinite if a step is not an edge. */
    static double cost(Graph g, List<Integer> path) {
        double total = 0;
        for (int i = 0; i + 1 < path.size(); i++) {
            int to = path.get(i + 1);
            total += g.neighbors(path.get(i)).stream().filter(e -> e.to() == to)
                    .mapToDouble(Graph.Edge::weight).min().orElse(INF);
        }
        return total;
    }

    /** The same graph without edge number {@code skip} and without the edges of vertex {@code without} (-1 for none). */
    static Graph without(Graph g, int skip, int without) {
        Graph rest = new Graph(g.vertexCount(), g.isDirected());
        for (int i = 0; i < g.edgeCount(); i++) {
            Graph.Edge e = g.edges().get(i);
            if (i != skip && e.from() != without && e.to() != without) {
                rest.addEdge(e.from(), e.to(), e.weight());
            }
        }
        return rest;
    }

    static List<List<Integer>> permutations(List<Integer> items) {
        if (items.isEmpty()) {
            return List.of(List.of());
        }
        List<List<Integer>> result = new ArrayList<>();
        for (Integer first : items) {
            List<Integer> rest = new ArrayList<>(items);
            rest.remove(first);
            for (List<Integer> tail : permutations(rest)) {
                List<Integer> one = new ArrayList<>(List.of(first));
                one.addAll(tail);
                result.add(one);
            }
        }
        return result;
    }
}
