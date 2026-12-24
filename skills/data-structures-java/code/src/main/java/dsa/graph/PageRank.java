package dsa.graph;

import java.util.Arrays;

/**
 * PageRank (Brin and Page, 1998): a vertex is important when important vertices point to it.
 *
 * <p>Picture someone who follows a random edge with probability {@code damping} and otherwise jumps to a random vertex.
 * The rank of a vertex is the share of time spent there. Each round costs O(V + E) and shrinks the error at least by the
 * factor {@code damping}, so 0.85 needs about 100 rounds for seven digits. Weights are ignored; a parallel edge counts again.
 */
public final class PageRank {

    private PageRank() { }

    /**
     * @param damping   from 0 up to but not including 1; 0.85 is usual
     * @param tolerance stop when the ranks change by less than this in total
     * @return ranks that add up to 1
     * @throws IllegalStateException if the ranks still move after maxRounds
     */
    public static double[] ranks(Graph g, double damping, double tolerance, int maxRounds) {
        if (!g.isDirected()) {
            throw new IllegalArgumentException("PageRank needs directed edges");
        }
        if (!(damping >= 0 && damping < 1) || !(tolerance > 0)) {
            throw new IllegalArgumentException("damping must be in [0, 1) and tolerance positive");
        }
        int n = g.vertexCount();
        double[] rank = new double[n];
        Arrays.fill(rank, 1.0 / n);
        for (int round = 0; round < maxRounds && n > 0; round++) {
            double stuck = 0; // rank on vertices without outgoing edges; without this step it would leak away
            double[] next = new double[n];
            for (int v = 0; v < n; v++) {
                int degree = g.neighbors(v).size();
                if (degree == 0) {
                    stuck += rank[v];
                }
                for (Graph.Edge e : g.neighbors(v)) {
                    next[e.to()] += damping * rank[v] / degree;
                }
            }
            double change = 0;
            for (int v = 0; v < n; v++) {
                next[v] += (1 - damping + damping * stuck) / n;
                change += Math.abs(next[v] - rank[v]);
            }
            rank = next;
            if (change < tolerance) {
                return rank;
            }
        }
        if (n > 0) {
            throw new IllegalStateException("no stable ranks after " + maxRounds + " rounds");
        }
        return rank;
    }
}
