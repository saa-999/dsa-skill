package dsa.graph;

import java.util.BitSet;

/**
 * Adjacency matrix with one bit per pair of vertices. Weights and parallel edges are not kept.
 *
 * <p>V² bits: 10,000 vertices need 12.5 MB, 1,000,000 need 125 GB. Worth it when the graph is dense and small, when
 * "is there an edge?" must be O(1), or when whole rows are combined 64 pairs at a time, as in {@link #triangles()}.
 */
public final class AdjacencyMatrix {

    private final BitSet[] rows;
    private final boolean directed;

    public AdjacencyMatrix(Graph g) {
        directed = g.isDirected();
        rows = new BitSet[g.vertexCount()];
        for (int v = 0; v < rows.length; v++) {
            rows[v] = new BitSet(rows.length);
            for (Graph.Edge e : g.neighbors(v)) {
                rows[v].set(e.to());
            }
        }
    }

    public boolean hasEdge(int from, int to) {
        if (to < 0 || to >= rows.length) {
            throw new IndexOutOfBoundsException("vertex " + to); // BitSet would answer false for a vertex that does not exist
        }
        return rows[from].get(to);
    }

    /**
     * Number of triangles in an undirected graph, O(E · V / 64). For each edge u–v with u &lt; v, the common neighbours
     * above v are counted, so every triangle is seen once, from its two smallest vertices.
     */
    public long triangles() {
        if (directed) {
            throw new IllegalArgumentException("triangles are counted in undirected graphs");
        }
        long count = 0;
        for (int u = 0; u < rows.length; u++) {
            for (int v = rows[u].nextSetBit(u + 1); v >= 0; v = rows[u].nextSetBit(v + 1)) {
                BitSet common = (BitSet) rows[u].clone();
                common.and(rows[v]);
                common.clear(0, v + 1);
                count += common.cardinality();
            }
        }
        return count;
    }
}
