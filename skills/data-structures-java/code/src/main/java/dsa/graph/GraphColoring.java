package dsa.graph;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Optional;

/**
 * Vertex colouring: neighbours never share a colour. Colours are time slots, registers or radio channels; an edge means
 * "these two cannot have the same one".
 *
 * <p>Finding the fewest colours is NP-hard (Karp, 1972). Two colours are easy ({@link Connectivity#twoSides}). For the rest:
 * {@link #quick} for any size without a promise, {@link #exact} for small graphs.
 */
public final class GraphColoring {

    /** Above this, the exponential search may not end in a lifetime. */
    static final int MAX_EXACT_VERTICES = 40;

    private GraphColoring() { }

    /**
     * DSATUR (Brélaz, 1979): always colour the vertex whose neighbours already use the most colours, because it has the
     * least choice left. O(V² + E) here. Never more than (highest degree + 1) colours, and optimal on bipartite graphs.
     */
    public static int[] quick(Graph g) {
        requireColorable(g);
        int n = g.vertexCount();
        int[] color = new int[n];
        Arrays.fill(color, -1);
        BitSet[] taken = new BitSet[n]; // colours used by the neighbours
        for (int v = 0; v < n; v++) {
            taken[v] = new BitSet();
        }
        for (int step = 0; step < n; step++) {
            int v = mostConstrained(g, color, taken);
            color[v] = taken[v].nextClearBit(0);
            for (Graph.Edge e : g.neighbors(v)) {
                taken[e.to()].set(color[v]);
            }
        }
        return color;
    }

    /** A colouring with at most this many colours, or empty if none exists. Exponential time, so V is limited. */
    public static Optional<int[]> exact(Graph g, int colors) {
        requireColorable(g);
        if (g.vertexCount() > MAX_EXACT_VERTICES) {
            throw new IllegalArgumentException("exact search is limited to " + MAX_EXACT_VERTICES + " vertices");
        }
        int[] color = new int[g.vertexCount()];
        Arrays.fill(color, -1);
        return extend(g, color, 0, 0, colors) ? Optional.of(color) : Optional.empty();
    }

    /** Colours one more vertex and recurses, at most {@link #MAX_EXACT_VERTICES} deep. */
    private static boolean extend(Graph g, int[] color, int done, int used, int colors) {
        if (done == color.length) {
            return true;
        }
        BitSet[] taken = new BitSet[color.length];
        for (int v = 0; v < color.length; v++) {
            taken[v] = new BitSet();
            for (Graph.Edge e : g.neighbors(v)) {
                if (color[e.to()] != -1) {
                    taken[v].set(color[e.to()]);
                }
            }
        }
        int v = mostConstrained(g, color, taken);
        // Colours not used yet are all alike, so trying one of them is enough.
        for (int c = 0; c < Math.min(used + 1, colors); c++) {
            if (!taken[v].get(c)) {
                color[v] = c;
                if (extend(g, color, done + 1, Math.max(used, c + 1), colors)) {
                    return true;
                }
            }
        }
        color[v] = -1;
        return false;
    }

    private static int mostConstrained(Graph g, int[] color, BitSet[] taken) {
        int best = -1;
        int bestTaken = -1;
        for (int v = 0; v < color.length; v++) {
            if (color[v] != -1) {
                continue;
            }
            int count = taken[v].cardinality();
            if (count > bestTaken || count == bestTaken && g.neighbors(v).size() > g.neighbors(best).size()) {
                best = v;
                bestTaken = count;
            }
        }
        return best;
    }

    private static void requireColorable(Graph g) {
        if (g.isDirected()) {
            throw new IllegalArgumentException("colouring is defined for undirected graphs");
        }
        for (Graph.Edge e : g.edges()) {
            if (e.from() == e.to()) {
                throw new IllegalArgumentException("a loop makes colouring impossible: " + e);
            }
        }
    }
}
