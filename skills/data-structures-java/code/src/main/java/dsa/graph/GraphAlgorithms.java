package dsa.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The core graph algorithms. Every traversal is iterative so that long paths (V up to millions) cannot overflow
 * the call stack.
 *
 * <pre>
 * algorithm            time              needs
 * BFS                  O(V + E)          shortest paths in number of edges (unweighted)
 * DFS                  O(V + E)          reachability, ordering, cycle detection
 * topological sort     O(V + E)          DAG (directed acyclic graph)
 * Dijkstra             O((V + E) log V)  non-negative weights
 * Kruskal              O(E log E)        undirected, uses Union-Find
 * Prim (lazy)          O(E log E)        undirected
 * </pre>
 */
public final class GraphAlgorithms {

    private GraphAlgorithms() { }

    /** Edge counts from source; -1 for unreachable. The FIFO queue processes vertices in distance order. */
    public static int[] bfsDistances(Graph g, int source) {
        g.validate(source);
        int[] dist = new int[g.vertexCount()];
        Arrays.fill(dist, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        dist[source] = 0;
        queue.offer(source);
        while (!queue.isEmpty()) {
            int v = queue.poll();
            for (Graph.Edge e : g.neighbors(v)) {
                if (dist[e.to()] == -1) {      // mark when enqueued, not when dequeued: avoids duplicates
                    dist[e.to()] = dist[v] + 1;
                    queue.offer(e.to());
                }
            }
        }
        return dist;
    }

    /** Vertices in DFS preorder from source, with an explicit stack. */
    public static List<Integer> dfsOrder(Graph g, int source) {
        g.validate(source);
        boolean[] seen = new boolean[g.vertexCount()];
        List<Integer> order = new ArrayList<>();
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(source);
        while (!stack.isEmpty()) {
            int v = stack.pop();
            if (seen[v]) {
                continue; // a vertex can be pushed several times; process it once
            }
            seen[v] = true;
            order.add(v);
            List<Graph.Edge> nbrs = g.neighbors(v);
            for (int i = nbrs.size() - 1; i >= 0; i--) { // reverse so the first neighbour is visited first
                int w = nbrs.get(i).to();
                if (!seen[w]) {
                    stack.push(w);
                }
            }
        }
        return order;
    }

    /**
     * Kahn's algorithm: repeatedly output a vertex with no incoming edges.
     * If some vertices are never output, they lie on a cycle — so this also detects cycles.
     *
     * @throws IllegalArgumentException if the graph is undirected or has a cycle
     */
    public static List<Integer> topologicalOrder(Graph g) {
        List<Integer> order = kahn(g);
        if (order.size() != g.vertexCount()) {
            throw new IllegalArgumentException("graph has a cycle");
        }
        return order;
    }

    /** True if the directed graph has a cycle. Uses the same pass; no exceptions as control flow. */
    public static boolean hasDirectedCycle(Graph g) {
        return kahn(g).size() != g.vertexCount();
    }

    /** Returns the vertices Kahn's algorithm can order; fewer than V means a cycle blocked the rest. */
    private static List<Integer> kahn(Graph g) {
        if (!g.isDirected()) {
            throw new IllegalArgumentException("topological order needs a directed graph");
        }
        int[] indegree = new int[g.vertexCount()];
        for (Graph.Edge e : g.edges()) {
            indegree[e.to()]++;
        }
        Deque<Integer> ready = new ArrayDeque<>();
        for (int v = 0; v < indegree.length; v++) {
            if (indegree[v] == 0) {
                ready.offer(v);
            }
        }
        List<Integer> order = new ArrayList<>(g.vertexCount());
        while (!ready.isEmpty()) {
            int v = ready.poll();
            order.add(v);
            for (Graph.Edge e : g.neighbors(v)) {
                if (--indegree[e.to()] == 0) {
                    ready.offer(e.to());
                }
            }
        }
        return order;
    }

    /**
     * Result of a single-source shortest path computation. A record makes the fields final, not the array contents,
     * so the arrays are copied on the way in and on the way out (no representation exposure, CWE-495).
     * {@link #dist()} and {@link #parent()} therefore cost O(V) per call; inside a loop use {@link #distanceTo}.
     */
    public record ShortestPaths(double[] dist, int[] parent) {
        public ShortestPaths {
            dist = dist.clone();
            parent = parent.clone();
        }

        @Override
        public double[] dist() { return dist.clone(); }

        @Override
        public int[] parent() { return parent.clone(); }

        /** Distance from the source to target in O(1); positive infinity if unreachable. */
        public double distanceTo(int target) { return dist[target]; }

        /** Path from the source to target, or an empty list if unreachable. */
        public List<Integer> pathTo(int target) {
            List<Integer> path = new ArrayList<>();
            if (Double.isInfinite(dist[target])) {
                return path;
            }
            for (int v = target; v != -1; v = parent[v]) {
                path.add(v);
            }
            java.util.Collections.reverse(path);
            return path;
        }
    }

    /**
     * Dijkstra with a binary heap and lazy deletion (stale queue entries are skipped).
     * Correctness relies on non-negative weights: once a vertex is popped with the smallest tentative distance,
     * no later path can be shorter. One negative edge breaks that argument — so we reject them (use Bellman–Ford).
     */
    public static ShortestPaths dijkstra(Graph g, int source) {
        g.validate(source);
        for (Graph.Edge e : g.edges()) {
            if (e.weight() < 0) {
                throw new IllegalArgumentException("Dijkstra requires non-negative weights: " + e);
            }
        }
        int n = g.vertexCount();
        double[] dist = new double[n];
        int[] parent = new int[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(parent, -1);
        dist[source] = 0;
        record Entry(int vertex, double dist) { }
        PriorityQueue<Entry> pq = new PriorityQueue<>(Comparator.comparingDouble(Entry::dist));
        pq.add(new Entry(source, 0));
        while (!pq.isEmpty()) {
            Entry cur = pq.poll();
            if (cur.dist() > dist[cur.vertex()]) {
                continue; // stale entry: a shorter path to this vertex was already settled
            }
            for (Graph.Edge e : g.neighbors(cur.vertex())) {
                double candidate = dist[cur.vertex()] + e.weight();
                if (candidate < dist[e.to()]) { // relaxation
                    dist[e.to()] = candidate;
                    parent[e.to()] = cur.vertex();
                    pq.add(new Entry(e.to(), candidate));
                }
            }
        }
        return new ShortestPaths(dist, parent);
    }

    /**
     * Kruskal: take edges from lightest to heaviest, keep an edge unless it joins two vertices already connected.
     * Correct by the cut property: the lightest edge crossing any cut belongs to some minimum spanning tree.
     * Returns a minimum spanning forest if the graph is disconnected.
     */
    public static List<Graph.Edge> kruskalMST(Graph g) {
        if (g.isDirected()) {
            throw new IllegalArgumentException("MST is defined for undirected graphs");
        }
        List<Graph.Edge> sorted = new ArrayList<>(g.edges());
        sorted.sort(Comparator.comparingDouble(Graph.Edge::weight));
        DisjointSet uf = new DisjointSet(g.vertexCount());
        List<Graph.Edge> tree = new ArrayList<>();
        for (Graph.Edge e : sorted) {
            if (uf.union(e.from(), e.to())) {
                tree.add(e);
                if (tree.size() == g.vertexCount() - 1) {
                    break; // a spanning tree has exactly V-1 edges
                }
            }
        }
        return tree;
    }

    /**
     * Prim (lazy): grow a tree from a start vertex, always adding the lightest edge leaving it. When the tree stops
     * growing, start again from the next vertex not reached yet, so a disconnected graph gives a minimum spanning
     * forest, the same contract as {@link #kruskalMST}.
     */
    public static List<Graph.Edge> primMST(Graph g) {
        if (g.isDirected()) {
            throw new IllegalArgumentException("MST is defined for undirected graphs");
        }
        List<Graph.Edge> forest = new ArrayList<>();
        boolean[] inTree = new boolean[g.vertexCount()];
        for (int start = 0; start < g.vertexCount(); start++) {
            if (!inTree[start]) {
                growTree(g, start, inTree, forest);
            }
        }
        return forest;
    }

    /** Adds the minimum spanning tree of start's component to forest and marks its vertices in inTree. */
    private static void growTree(Graph g, int start, boolean[] inTree, List<Graph.Edge> forest) {
        PriorityQueue<Graph.Edge> pq = new PriorityQueue<>(Comparator.comparingDouble(Graph.Edge::weight));
        inTree[start] = true;
        pq.addAll(g.neighbors(start));
        while (!pq.isEmpty()) {
            Graph.Edge e = pq.poll();
            if (inTree[e.to()]) {
                continue; // both ends already in the tree: this edge would form a cycle
            }
            inTree[e.to()] = true;
            forest.add(e);
            for (Graph.Edge next : g.neighbors(e.to())) {
                if (!inTree[next.to()]) {
                    pq.add(next);
                }
            }
        }
    }

    /** Number of connected components of an undirected graph, using Union-Find. */
    public static int countComponents(Graph g) {
        DisjointSet uf = new DisjointSet(g.vertexCount());
        for (Graph.Edge e : g.edges()) {
            uf.union(e.from(), e.to());
        }
        return uf.count();
    }
}
