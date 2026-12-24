package dsa.graph;

import java.util.Arrays;

/**
 * Compressed sparse rows (CSR): a graph that no longer changes, packed into three arrays.
 *
 * <h2>Representation</h2>
 * The edges leaving vertex v are the slots {@code offsets[v] .. offsets[v + 1] - 1} of {@code targets} and
 * {@code weights}. For 0→1, 0→2, 2→1 the arrays are {@code offsets = [0, 2, 2, 3]} and {@code targets = [1, 2, 1]}.
 *
 * <h2>Why</h2>
 * 4(V + 1) + 12E bytes and no object per edge. The neighbours of a vertex sit side by side, so a scan reads memory in
 * order instead of following a reference for each edge. The price: adding one edge means rebuilding, O(V + E).
 *
 * <p>Invariants: {@code offsets[0] == 0}, offsets never decrease, {@code offsets[V] == targets.length}.
 */
public final class CompressedGraph {

    private final int[] offsets;
    private final int[] targets;
    private final double[] weights;

    /** Packs g in O(V + E). An undirected edge takes two slots, one for each direction. */
    public CompressedGraph(Graph g) {
        int n = g.vertexCount();
        offsets = new int[n + 1];
        for (int v = 0; v < n; v++) {
            offsets[v + 1] = Math.addExact(offsets[v], g.neighbors(v).size()); // refuse more slots than an array can hold
        }
        targets = new int[offsets[n]];
        weights = new double[offsets[n]];
        for (int v = 0; v < n; v++) {
            int slot = offsets[v];
            for (Graph.Edge e : g.neighbors(v)) {
                targets[slot] = e.to();
                weights[slot++] = e.weight();
            }
        }
    }

    public int vertexCount() { return offsets.length - 1; }

    /** First slot of v. Loop with {@code for (int i = g.begin(v); i < g.end(v); i++)}. */
    public int begin(int v) { return offsets[v]; }

    /** One past the last slot of v. */
    public int end(int v) { return offsets[v + 1]; }

    public int target(int slot) { return targets[slot]; }

    public double weight(int slot) { return weights[slot]; }

    /** Edge counts from source, -1 for unreachable: the same answer as {@link GraphAlgorithms#bfsDistances}, no boxing. */
    public int[] bfsDistances(int source) {
        int[] dist = new int[vertexCount()];
        Arrays.fill(dist, -1);
        int[] queue = new int[vertexCount()]; // each vertex enters once, so V places are enough
        int head = 0;
        int tail = 0;
        dist[source] = 0;
        queue[tail++] = source;
        while (head < tail) {
            int v = queue[head++];
            for (int i = begin(v); i < end(v); i++) {
                int w = targets[i];
                if (dist[w] == -1) {
                    dist[w] = dist[v] + 1;
                    queue[tail++] = w;
                }
            }
        }
        return dist;
    }
}
