package dsa.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * A walk that uses every edge exactly once (Euler, 1736), found with Hierholzer's method (1873) in O(V + E).
 *
 * <p>It exists when all edges are in one piece and the degrees fit: undirected, 0 or 2 vertices of odd degree; directed,
 * as many edges into each vertex as out of it, except one extra out at the start and one extra in at the end. Compare
 * "use every <i>vertex</i> once", which looks alike and is NP-hard ({@link TravellingSalesman}).
 */
public final class EulerPath {

    private EulerPath() { }

    /** The vertices in walking order, E + 1 of them, or empty if there is no such walk. Without edges: an empty list. */
    public static Optional<List<Integer>> find(Graph g) {
        if (g.edgeCount() == 0) {
            return Optional.of(List.of());
        }
        int start = start(g);
        if (start == -1) {
            return Optional.empty();
        }
        // Edges by number, because an undirected edge is listed at both ends but may be used only once.
        List<List<Integer>> incident = new ArrayList<>();
        for (int v = 0; v < g.vertexCount(); v++) {
            incident.add(new ArrayList<>());
        }
        for (int i = 0; i < g.edgeCount(); i++) {
            Graph.Edge e = g.edges().get(i);
            incident.get(e.from()).add(i);
            if (!g.isDirected() && e.from() != e.to()) {
                incident.get(e.to()).add(i);
            }
        }
        boolean[] used = new boolean[g.edgeCount()];
        int[] position = new int[g.vertexCount()];
        Deque<Integer> walk = new ArrayDeque<>();
        List<Integer> result = new ArrayList<>(g.edgeCount() + 1);
        walk.push(start);
        while (!walk.isEmpty()) {
            int v = walk.peek();
            if (position[v] == incident.get(v).size()) {
                result.add(walk.pop()); // stuck here, so this vertex comes after every detour still to be found
                continue;
            }
            int edge = incident.get(v).get(position[v]++);
            if (!used[edge]) {
                used[edge] = true;
                walk.push(g.edges().get(edge).other(v));
            }
        }
        if (result.size() != g.edgeCount() + 1) {
            return Optional.empty(); // some edges are in another piece of the graph
        }
        Collections.reverse(result);
        return Optional.of(result);
    }

    /** Where the walk must begin, or -1 if the degrees rule it out. */
    private static int start(Graph g) {
        int[] balance = new int[g.vertexCount()]; // directed: out − in; undirected: degree
        for (Graph.Edge e : g.edges()) {
            balance[e.from()]++;
            balance[e.to()] += g.isDirected() ? -1 : 1;
        }
        int start = -1;
        int special = 0;
        for (int v = 0; v < balance.length; v++) {
            if (g.isDirected() ? balance[v] != 0 : balance[v] % 2 != 0) {
                special++;
                if (Math.abs(balance[v]) > 1 && g.isDirected()) {
                    return -1;
                }
                if (balance[v] > 0) {
                    start = v;
                }
            }
        }
        if (special > 2) {
            return -1;
        }
        return special == 0 ? g.edges().get(0).from() : start;
    }
}
