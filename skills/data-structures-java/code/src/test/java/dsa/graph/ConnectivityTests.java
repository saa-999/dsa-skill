package dsa.graph;

import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Components, weak points, sides, Euler walks and ancestors, against direct definitions on random graphs. */
public final class ConnectivityTests {

    private ConnectivityTests() { }

    public static void run() {
        strongComponents();
        weakPoints();
        twoSides();
        eulerPath();
        ancestors();
        longPaths();
    }

    private static void strongComponents() {
        Random random = new Random(11);
        for (int round = 0; round < 2000; round++) {
            int n = 1 + random.nextInt(8);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(3 * n), true, 1, 1);
            boolean[][] reach = Oracle.reach(g);
            int[] component = Connectivity.strongComponents(g);
            for (int a = 0; a < n; a++) {
                for (int b = 0; b < n; b++) {
                    Check.assertEquals(reach[a][b] && reach[b][a], component[a] == component[b], "same strong component");
                }
            }
            for (Graph.Edge e : g.edges()) {
                Check.assertTrue(component[e.from()] >= component[e.to()], "component numbers fall along edges");
            }
            Graph dag = Connectivity.condensation(g);
            Check.assertEquals((int) Arrays.stream(component).distinct().count(), dag.vertexCount(), "numbers have no gaps");
            Check.assertFalse(GraphAlgorithms.hasDirectedCycle(dag), "the condensation has no cycle");
            Check.assertEquals(dag.edgeCount(), (int) dag.edges().stream().distinct().count(), "no parallel edges");
            boolean[][] between = Oracle.reach(dag);
            for (int a = 0; a < n; a++) {
                for (int b = 0; b < n; b++) {
                    Check.assertEquals(reach[a][b], between[component[a]][component[b]], "it keeps who reaches whom");
                }
            }
        }
        Check.assertThrows(IllegalArgumentException.class, () -> Connectivity.strongComponents(new Graph(1, false)),
                "undirected refused");
    }

    private static void weakPoints() {
        Random random = new Random(12);
        for (int round = 0; round < 3000; round++) {
            int n = 1 + random.nextInt(9);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(2 * n), false, 1, 1);
            int components = GraphAlgorithms.countComponents(g);
            List<String> bridges = new ArrayList<>();
            for (int i = 0; i < g.edgeCount(); i++) {
                if (GraphAlgorithms.countComponents(Oracle.without(g, i, -1)) > components) {
                    bridges.add(ends(g.edges().get(i)));
                }
            }
            List<Integer> points = new ArrayList<>();
            for (int v = 0; v < n; v++) {
                if (GraphAlgorithms.countComponents(Oracle.without(g, -1, v)) - 1 > components) { // v itself is left alone
                    points.add(v);
                }
            }
            Connectivity.WeakPoints weak = Connectivity.weakPoints(g);
            Check.assertEquals(bridges.stream().sorted().toList(),
                    weak.bridges().stream().map(ConnectivityTests::ends).sorted().toList(), "bridges");
            Check.assertEquals(points, weak.articulationPoints(), "articulation points");
        }
    }

    private static String ends(Graph.Edge e) {
        return Math.min(e.from(), e.to()) + "-" + Math.max(e.from(), e.to());
    }

    private static void twoSides() {
        Random random = new Random(13);
        int possible = 0;
        for (int round = 0; round < 2000; round++) {
            int n = 1 + random.nextInt(7);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(2 * n), false, 1, 1);
            boolean exists = false;
            for (int sides = 0; sides < 1 << n; sides++) {
                int s = sides;
                exists |= g.edges().stream().allMatch(e -> (s >> e.from() & 1) != (s >> e.to() & 1));
            }
            Optional<int[]> side = Connectivity.twoSides(g);
            Check.assertEquals(exists, side.isPresent(), "two sides exist");
            if (side.isPresent()) {
                possible++;
                Check.assertTrue(g.edges().stream().allMatch(e -> side.get()[e.from()] != side.get()[e.to()]),
                        "every edge joins the two sides");
            }
        }
        Check.assertTrue(possible > 200 && possible < 1800, "both answers were tried: " + possible);
    }

    private static void eulerPath() {
        Random random = new Random(14);
        int possible = 0;
        for (int round = 0; round < 4000; round++) {
            int n = 1 + random.nextInt(4);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(7), random.nextBoolean(), 1, 1);
            boolean exists = g.edgeCount() == 0;
            for (int v = 0; v < n; v++) {
                exists |= walkExists(g, v, new boolean[g.edgeCount()], g.edgeCount());
            }
            Optional<List<Integer>> walk = EulerPath.find(g);
            Check.assertEquals(exists, walk.isPresent(), "an Euler walk exists");
            if (walk.isPresent() && g.edgeCount() > 0) {
                possible++;
                Map<String, Integer> steps = new HashMap<>();
                for (int i = 0; i + 1 < walk.get().size(); i++) {
                    steps.merge(step(g, walk.get().get(i), walk.get().get(i + 1)), 1, Integer::sum);
                }
                g.edges().forEach(e -> steps.merge(step(g, e.from(), e.to()), -1, Integer::sum));
                Check.assertTrue(steps.values().stream().allMatch(count -> count == 0), "every edge is used exactly once");
            }
        }
        Check.assertTrue(possible > 500 && possible < 3500, "both answers were tried: " + possible);
    }

    private static String step(Graph g, int from, int to) {
        return g.isDirected() ? from + ">" + to : Math.min(from, to) + "-" + Math.max(from, to);
    }

    private static boolean walkExists(Graph g, int v, boolean[] used, int left) {
        if (left == 0) {
            return true;
        }
        for (int i = 0; i < used.length; i++) {
            Graph.Edge e = g.edges().get(i);
            if (!used[i] && (e.from() == v || !g.isDirected() && e.to() == v)) {
                used[i] = true;
                boolean found = walkExists(g, e.other(v), used, left - 1);
                used[i] = false;
                if (found) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void ancestors() {
        Random random = new Random(15);
        for (int round = 0; round < 300; round++) {
            int n = 1 + random.nextInt(20);
            List<Integer> name = new ArrayList<>();
            for (int v = 0; v < n; v++) {
                name.add(v);
            }
            java.util.Collections.shuffle(name, random);
            int[] parent = new int[n];
            parent[name.get(0)] = -1;
            for (int i = 1; i < n; i++) {
                parent[name.get(i)] = name.get(Math.max(0, i - 1 - random.nextInt(random.nextBoolean() ? 2 : n)));
            }
            LowestCommonAncestor lca = new LowestCommonAncestor(parent);
            for (int a = 0; a < n; a++) {
                List<Integer> above = lineage(parent, a);
                for (int i = 0; i < above.size(); i++) {
                    Check.assertEquals(above.get(i), lca.ancestor(a, i), "ancestor " + i + " steps up");
                }
                int tooFar = above.size();
                int vertex = a;
                Check.assertThrows(IllegalArgumentException.class, () -> lca.ancestor(vertex, tooFar), "above the root");
                for (int b = 0; b < n; b++) {
                    List<Integer> other = lineage(parent, b);
                    int common = above.stream().filter(other::contains).findFirst().orElseThrow();
                    Check.assertEquals(common, lca.of(a, b), "lowest common ancestor");
                    Check.assertEquals(above.indexOf(common) + other.indexOf(common), lca.distance(a, b), "tree distance");
                }
            }
        }
        for (int[] bad : new int[][] {{}, {-1, -1}, {1, 0}, {-1, 2, 1}, {-1, 1}}) {
            Check.assertThrows(IllegalArgumentException.class, () -> new LowestCommonAncestor(bad), "not one tree");
        }
        Check.assertThrows(IndexOutOfBoundsException.class, () -> new LowestCommonAncestor(new int[] {-1, 7}), "parent range");
    }

    private static List<Integer> lineage(int[] parent, int v) {
        List<Integer> result = new ArrayList<>();
        for (int at = v; at != -1; at = parent[at]) {
            result.add(at);
        }
        return result;
    }

    /** A path this long overflows the call stack of any recursive version. */
    private static void longPaths() {
        int n = 200_000;
        Graph oneWay = new Graph(n, true);
        Graph twoWay = new Graph(n, false);
        int[] parent = new int[n];
        parent[0] = -1;
        for (int v = 1; v < n; v++) {
            oneWay.addEdge(v - 1, v);
            twoWay.addEdge(v - 1, v);
            parent[v] = v - 1;
        }
        Check.assertEquals(n - 1, Connectivity.strongComponents(oneWay)[0], "strong components of a long path");
        Check.assertEquals(n - 1, Connectivity.weakPoints(twoWay).bridges().size(), "every edge of a path is a bridge");
        Check.assertEquals(n - 2, Connectivity.weakPoints(twoWay).articulationPoints().size(), "every inner vertex cuts it");
        Check.assertEquals(n, EulerPath.find(twoWay).orElseThrow().size(), "Euler walk along a long path");
        Check.assertEquals(n - 1, new LowestCommonAncestor(parent).distance(0, n - 1), "a tree that is one long path");
    }
}
