package dsa.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What holds a graph together: mutual reachability, single points of failure, and splitting in two. All O(V + E).
 *
 * <p>The first two are one depth-first search with a <b>low-link</b> (Tarjan, 1972): {@code low[v]} is the earliest
 * discovered vertex that v's subtree can reach. The search keeps its own stack, so a path of a million vertices does not
 * overflow the call stack.
 */
public final class Connectivity {

    private Connectivity() { }

    /**
     * Strongly connected components of a directed graph: u and v share a number when each reaches the other. An edge
     * between two components always goes from the higher number to the lower one, so counting down is a topological order.
     */
    public static int[] strongComponents(Graph g) {
        if (!g.isDirected()) {
            throw new IllegalArgumentException("use countComponents for undirected graphs");
        }
        int n = g.vertexCount();
        int[] component = new int[n];
        int[] found = new int[n];     // discovery time, 0 while undiscovered
        int[] low = new int[n];
        int[] position = new int[n];  // next edge to look at, for each vertex on the search path
        Arrays.fill(component, -1);
        Deque<Integer> path = new ArrayDeque<>();
        Deque<Integer> open = new ArrayDeque<>(); // discovered, component not known yet
        int time = 0;
        int components = 0;
        for (int root = 0; root < n; root++) {
            if (found[root] != 0) {
                continue;
            }
            found[root] = low[root] = ++time;
            path.push(root);
            open.push(root);
            while (!path.isEmpty()) {
                int v = path.peek();
                if (position[v] < g.neighbors(v).size()) {
                    int w = g.neighbors(v).get(position[v]++).to();
                    if (found[w] == 0) {
                        found[w] = low[w] = ++time;
                        path.push(w);
                        open.push(w);
                    } else if (component[w] == -1) { // a finished component cannot lead back here
                        low[v] = Math.min(low[v], found[w]);
                    }
                    continue;
                }
                path.pop();
                if (!path.isEmpty()) {
                    low[path.peek()] = Math.min(low[path.peek()], low[v]);
                }
                if (low[v] == found[v]) { // nothing below v reaches above v: v closes a component
                    int member;
                    do {
                        member = open.pop();
                        component[member] = components;
                    } while (member != v);
                    components++;
                }
            }
        }
        return component;
    }

    /** One vertex per strong component and one edge per connected pair of them. The result never has a cycle. */
    public static Graph condensation(Graph g) {
        int[] component = strongComponents(g);
        Graph dag = new Graph(Arrays.stream(component).max().orElse(-1) + 1, true);
        Set<Long> added = new HashSet<>();
        for (Graph.Edge e : g.edges()) {
            int from = component[e.from()];
            int to = component[e.to()];
            if (from != to && added.add((long) from << 32 | to)) {
                dag.addEdge(from, to);
            }
        }
        return dag;
    }

    /** Edges (bridges) and vertices (articulation points) whose loss splits a component. */
    public record WeakPoints(List<Graph.Edge> bridges, List<Integer> articulationPoints) {
        public WeakPoints {
            bridges = List.copyOf(bridges);
            articulationPoints = List.copyOf(articulationPoints);
        }
    }

    /**
     * Finds the single points of failure of an undirected graph. For a tree edge v–w, look at the subtree of w:
     * if it cannot reach v or above without that edge, the edge is a bridge; if it cannot reach above v, then v is an
     * articulation point. The root is one when it has two or more subtrees.
     */
    public static WeakPoints weakPoints(Graph g) {
        if (g.isDirected()) {
            throw new IllegalArgumentException("bridges are defined for undirected graphs");
        }
        int n = g.vertexCount();
        int[] found = new int[n];
        int[] low = new int[n];
        int[] position = new int[n];
        Graph.Edge[] arrival = new Graph.Edge[n]; // the edge that discovered the vertex
        boolean[] arrivalSkipped = new boolean[n];
        boolean[] cuts = new boolean[n];
        List<Graph.Edge> bridges = new ArrayList<>();
        Deque<Integer> path = new ArrayDeque<>();
        int time = 0;
        for (int root = 0; root < n; root++) {
            if (found[root] != 0) {
                continue;
            }
            int subtrees = 0;
            found[root] = low[root] = ++time;
            path.push(root);
            while (!path.isEmpty()) {
                int v = path.peek();
                if (position[v] < g.neighbors(v).size()) {
                    Graph.Edge e = g.neighbors(v).get(position[v]++);
                    int w = e.to();
                    if (arrival[v] != null && w == arrival[v].from() && !arrivalSkipped[v]) {
                        arrivalSkipped[v] = true; // skip the arrival edge once; a second, parallel edge is a real way back
                    } else if (found[w] == 0) {
                        found[w] = low[w] = ++time;
                        arrival[w] = e;
                        path.push(w);
                    } else {
                        low[v] = Math.min(low[v], found[w]);
                    }
                    continue;
                }
                path.pop();
                if (arrival[v] == null) {
                    continue; // the root has no edge above it
                }
                int above = arrival[v].from();
                low[above] = Math.min(low[above], low[v]);
                if (low[v] > found[above]) {
                    bridges.add(arrival[v]);
                }
                if (above == root) {
                    subtrees++;
                } else if (low[v] >= found[above]) {
                    cuts[above] = true;
                }
            }
            cuts[root] = subtrees > 1;
        }
        List<Integer> points = new ArrayList<>();
        for (int v = 0; v < n; v++) {
            if (cuts[v]) {
                points.add(v);
            }
        }
        return new WeakPoints(bridges, points);
    }

    /**
     * Splits the vertices of an undirected graph into sides 0 and 1 so that every edge joins the two sides, or returns
     * empty if that is impossible. It is impossible exactly when there is a cycle of odd length.
     */
    public static Optional<int[]> twoSides(Graph g) {
        if (g.isDirected()) {
            throw new IllegalArgumentException("sides are defined for undirected graphs");
        }
        int[] side = new int[g.vertexCount()];
        Arrays.fill(side, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < side.length; start++) {
            if (side[start] != -1) {
                continue; // every component needs its own start
            }
            side[start] = 0;
            queue.add(start);
            while (!queue.isEmpty()) {
                int v = queue.poll();
                for (Graph.Edge e : g.neighbors(v)) {
                    if (side[e.to()] == -1) {
                        side[e.to()] = 1 - side[v];
                        queue.add(e.to());
                    } else if (side[e.to()] == side[v]) {
                        return Optional.empty();
                    }
                }
            }
        }
        return Optional.of(side);
    }
}
