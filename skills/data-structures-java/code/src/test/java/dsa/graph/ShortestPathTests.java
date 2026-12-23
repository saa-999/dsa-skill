package dsa.graph;

import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Shortest paths and the representations they run on, against exhaustive search on random graphs. */
public final class ShortestPathTests {

    private static final double INF = Double.POSITIVE_INFINITY;

    private ShortestPathTests() { }

    public static void run() {
        representations();
        zeroOne();
        dag();
        negativeWeights();
        limitedEdges();
        allPairs();
        aStarOnGrids();
        aStarOnStates();
        limits();
    }

    private static void representations() {
        Random random = new Random(1);
        for (int round = 0; round < 500; round++) {
            int n = 1 + random.nextInt(9);
            boolean directed = random.nextBoolean();
            Graph g = Oracle.randomGraph(random, n, random.nextInt(3 * n), directed, 0, 9);
            CompressedGraph packed = new CompressedGraph(g);
            AdjacencyMatrix matrix = new AdjacencyMatrix(g);
            boolean[][] edge = new boolean[n][n];
            for (int v = 0; v < n; v++) {
                List<Graph.Edge> unpacked = new ArrayList<>();
                for (int i = packed.begin(v); i < packed.end(v); i++) {
                    unpacked.add(new Graph.Edge(v, packed.target(i), packed.weight(i)));
                }
                Check.assertEquals(g.neighbors(v), unpacked, "CSR keeps the neighbours and their order");
                Check.assertEquals(Arrays.toString(GraphAlgorithms.bfsDistances(g, v)),
                        Arrays.toString(packed.bfsDistances(v)), "BFS on CSR");
                g.neighbors(v).forEach(e -> edge[e.from()][e.to()] = true);
                for (int w = 0; w < n; w++) {
                    Check.assertEquals(edge[v][w], matrix.hasEdge(v, w), "matrix edge test");
                }
            }
            if (!directed) {
                long triangles = 0;
                for (int a = 0; a < n; a++) {
                    for (int b = a + 1; b < n; b++) {
                        for (int c = b + 1; c < n; c++) {
                            triangles += edge[a][b] && edge[b][c] && edge[a][c] ? 1 : 0;
                        }
                    }
                }
                Check.assertEquals(triangles, matrix.triangles(), "triangles");
            }
        }
        Check.assertThrows(IndexOutOfBoundsException.class,
                () -> new AdjacencyMatrix(new Graph(2, true)).hasEdge(0, 2), "matrix checks the range");
    }

    private static void zeroOne() {
        Random random = new Random(2);
        for (int round = 0; round < 1500; round++) {
            int n = 1 + random.nextInt(12);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(4 * n), random.nextBoolean(), 0, 1);
            comparePaths(g, 0, GraphAlgorithms.dijkstra(g, 0).dist(), ShortestPathAlgorithms.zeroOneBfs(g, 0), "0-1 BFS");
        }
        Graph two = new Graph(2, true);
        two.addEdge(0, 1, 2);
        Check.assertThrows(IllegalArgumentException.class, () -> ShortestPathAlgorithms.zeroOneBfs(two, 0),
                "0-1 BFS refuses other weights");
    }

    private static void dag() {
        Random random = new Random(3);
        for (int round = 0; round < 1500; round++) {
            int n = 1 + random.nextInt(7);
            List<Integer> name = new ArrayList<>(); // edges go up in a shuffled order, so the numbers give nothing away
            for (int v = 0; v < n; v++) {
                name.add(v);
            }
            java.util.Collections.shuffle(name, random);
            Graph g = new Graph(n, true);
            for (int i = random.nextInt(3 * n); i > 0 && n > 1; i--) {
                int from = random.nextInt(n - 1);
                g.addEdge(name.get(from), name.get(from + 1 + random.nextInt(n - 1 - from)), random.nextInt(19) - 9);
            }
            comparePaths(g, 0, Oracle.cheapestSimplePaths(g, 0), ShortestPathAlgorithms.dagPaths(g, 0), "DAG paths");
        }
        Graph loop = new Graph(1, true);
        loop.addEdge(0, 0);
        Check.assertThrows(IllegalArgumentException.class, () -> ShortestPathAlgorithms.dagPaths(loop, 0), "cycle refused");
    }

    private static void negativeWeights() {
        Random random = new Random(4);
        int cycles = 0;
        for (int round = 0; round < 6000; round++) {
            int n = 1 + random.nextInt(6);
            boolean directed = random.nextInt(4) > 0;
            Graph g = Oracle.randomGraph(random, n, random.nextInt(2 * n + 1), directed, directed ? -3 : 0, 9);
            boolean[] negative = Oracle.onNegativeCycle(g);
            boolean[][] reach = Oracle.reach(g);
            double[] expected = Oracle.cheapestSimplePaths(g, 0);
            boolean any = false;
            for (int c = 0; c < n; c++) {
                any |= negative[c];
                for (int v = 0; v < n; v++) {
                    if (negative[c] && reach[0][c] && reach[c][v]) {
                        expected[v] = Double.NEGATIVE_INFINITY;
                    }
                }
            }
            comparePaths(g, 0, expected, ShortestPathAlgorithms.bellmanFord(g, 0), "Bellman-Ford");
            Optional<List<Integer>> cycle = ShortestPathAlgorithms.negativeCycle(g);
            Check.assertEquals(any, cycle.isPresent(), "negative cycle is found when there is one");
            if (cycle.isPresent()) {
                cycles++;
                List<Integer> c = cycle.get();
                Check.assertTrue(c.size() > 1 && c.get(0).equals(c.get(c.size() - 1)) && Oracle.cost(g, c) < 0,
                        "the cycle is closed and negative: " + c);
            }
        }
        Check.assertTrue(cycles > 500 && cycles < 5500, "both kinds of graph were tried: " + cycles);
        Graph back = new Graph(2, false);
        back.addEdge(0, 1, -1);
        Check.assertEquals(Double.NEGATIVE_INFINITY, ShortestPathAlgorithms.bellmanFord(back, 0).distanceTo(1),
                "one negative undirected edge is a negative cycle");
        Check.assertTrue(ShortestPathAlgorithms.negativeCycle(new Graph(0, true)).isEmpty(), "empty graph");
    }

    private static void limitedEdges() {
        Random random = new Random(5);
        for (int round = 0; round < 1500; round++) {
            int n = 1 + random.nextInt(6);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(2 * n + 1), true, -2, 9);
            int limit = random.nextInt(6);
            double[] expected = new double[n];
            Arrays.fill(expected, INF);
            Oracle.tryWalks(g, 0, 0, limit, expected);
            Check.assertEquals(Arrays.toString(expected),
                    Arrays.toString(ShortestPathAlgorithms.cheapestWithin(g, 0, limit)), "at most " + limit + " edges");
        }
    }

    private static void allPairs() {
        Random random = new Random(6);
        for (int round = 0; round < 1500; round++) {
            int n = random.nextInt(8);
            Graph g = Oracle.randomGraph(random, Math.max(n, 1), random.nextInt(3 * n + 1), true, -1, 9);
            if (ShortestPathAlgorithms.negativeCycle(g).isPresent()) {
                Check.assertThrows(IllegalArgumentException.class, () -> ShortestPathAlgorithms.floydWarshall(g),
                        "negative cycle refused");
                continue;
            }
            ShortestPathAlgorithms.AllPairs all = ShortestPathAlgorithms.floydWarshall(g);
            for (int a = 0; a < g.vertexCount(); a++) {
                double[] expected = ShortestPathAlgorithms.bellmanFord(g, a).dist();
                for (int b = 0; b < g.vertexCount(); b++) {
                    Check.assertEquals(expected[b], all.distance(a, b), "all pairs " + a + "-" + b);
                    List<Integer> path = all.path(a, b);
                    Check.assertEquals(expected[b] == INF, path.isEmpty(), "a path exactly when there is a distance");
                    if (!path.isEmpty()) {
                        Check.assertTrue(path.get(0) == a && path.get(path.size() - 1) == b, "the path has the right ends");
                        Check.assertEquals(expected[b], Oracle.cost(g, path), "the path has the promised cost");
                    }
                }
            }
        }
    }

    private record Cell(int row, int column) { }

    /** Grids are never stored: the neighbours are computed. BFS on an explicit copy of the grid is the reference. */
    private static void aStarOnGrids() {
        Random random = new Random(7);
        long informed = 0;
        long blind = 0;
        for (int round = 0; round < 400; round++) {
            int size = 2 + random.nextInt(14);
            boolean[][] wall = new boolean[size][size];
            for (boolean[] row : wall) {
                for (int c = 0; c < size; c++) {
                    row[c] = random.nextInt(10) < 3;
                }
            }
            wall[0][0] = false;
            Graph stored = new Graph(size * size, true);
            ImplicitGraph<Cell> grid = cell -> {
                List<ImplicitGraph.Move<Cell>> moves = new ArrayList<>();
                for (int[] step : new int[][] {{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) {
                    Cell to = new Cell(cell.row() + step[0], cell.column() + step[1]);
                    if (to.row() >= 0 && to.column() >= 0 && to.row() < size && to.column() < size
                            && !wall[to.row()][to.column()]) {
                        moves.add(new ImplicitGraph.Move<>(to, 1));
                    }
                }
                return moves;
            };
            for (int i = 0; i < size * size; i++) {
                for (ImplicitGraph.Move<Cell> move : grid.movesFrom(new Cell(i / size, i % size))) {
                    stored.addEdge(i, move.to().row() * size + move.to().column());
                }
            }
            Cell goal = new Cell(random.nextInt(size), random.nextInt(size));
            int expected = GraphAlgorithms.bfsDistances(stored, 0)[goal.row() * size + goal.column()];
            Optional<AStar.Route<Cell>> route = AStar.search(grid, new Cell(0, 0), goal::equals,
                    c -> Math.abs(c.row() - goal.row()) + Math.abs(c.column() - goal.column()), 1000);
            Check.assertEquals(expected, route.map(r -> (int) r.cost()).orElse(-1), "A* finds the shortest way");
            if (route.isPresent()) {
                Check.assertEquals(expected + 1, route.get().states().size(), "the route has one state more than moves");
                informed += route.get().expanded();
                blind += AStar.search(grid, new Cell(0, 0), goal::equals, c -> 0, 1000).orElseThrow().expanded();
            }
        }
        Check.assertTrue(informed < blind, "the estimate saves work: " + informed + " against " + blind);
    }

    private record Stop(int place, int flightsLeft) { }

    /** "At most k flights": the place alone is not enough, what is left belongs into the state. */
    private static void aStarOnStates() {
        Random random = new Random(8);
        for (int round = 0; round < 1500; round++) {
            int n = 2 + random.nextInt(6);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(4 * n), true, 0, 9);
            int flights = random.nextInt(5);
            int goal = n - 1;
            ImplicitGraph<Stop> states = s -> s.flightsLeft() == 0 ? List.of() : g.neighbors(s.place()).stream()
                    .map(e -> new ImplicitGraph.Move<>(new Stop(e.to(), s.flightsLeft() - 1), e.weight())).toList();
            // Any share of the true remaining cost never overestimates. A random share is not consistent,
            // so states are reached first by a dearer way and must be opened again.
            double[] share = random.doubles(n).toArray();
            Graph reversed = new Graph(n, true);
            g.edges().forEach(e -> reversed.addEdge(e.to(), e.from(), e.weight()));
            double[] remaining = GraphAlgorithms.dijkstra(reversed, goal).dist();
            double cost = AStar.search(states, new Stop(0, flights), s -> s.place() == goal,
                            s -> remaining[s.place()] == INF ? INF : share[s.place()] * remaining[s.place()], 1000)
                    .map(AStar.Route::cost).orElse(INF);
            Check.assertEquals(ShortestPathAlgorithms.cheapestWithin(g, 0, flights)[goal], cost, "A* with a limit on flights");
            ImplicitGraph<Integer> places = v -> g.neighbors(v).stream()
                    .map(e -> new ImplicitGraph.Move<>(e.to(), e.weight())).toList();
            double free = AStar.search(places, 0, v -> v == goal,
                            v -> remaining[v] == INF ? INF : share[v] * remaining[v], 1000)
                    .map(AStar.Route::cost).orElse(INF);
            Check.assertEquals(remaining[0], free, "A* with an estimate that is not consistent");
            int expanded = AStar.search(places, 0, v -> v == goal, v -> 0, 1000).map(AStar.Route::expanded).orElse(0);
            Check.assertTrue(expanded <= n, "a consistent estimate expands no state twice");
        }
    }

    private static void limits() {
        ImplicitGraph<Integer> endless = i -> List.of(new ImplicitGraph.Move<>(i + 1, 1));
        Check.assertThrows(IllegalStateException.class, () -> AStar.search(endless, 0, i -> i < 0, i -> 0, 1000),
                "an endless graph ends at the limit");
        Check.assertThrows(IllegalArgumentException.class, () -> new ImplicitGraph.Move<>(1, -1), "negative cost refused");
        Check.assertThrows(IllegalArgumentException.class, () -> new ImplicitGraph.Move<>(1, Double.NaN), "NaN cost refused");
        Check.assertThrows(IllegalArgumentException.class,
                () -> AStar.search(endless, 0, i -> i == 5, i -> Double.NaN, 1000), "NaN estimate refused");
        Check.assertThrows(IndexOutOfBoundsException.class,
                () -> ShortestPathAlgorithms.bellmanFord(new Graph(2, true), 2), "source range checked");
    }

    private static void comparePaths(Graph g, int source, double[] expected, GraphAlgorithms.ShortestPaths actual, String what) {
        Check.assertEquals(Arrays.toString(expected), Arrays.toString(actual.dist()), what + " distances");
        for (int v = 0; v < expected.length; v++) {
            List<Integer> path = actual.pathTo(v);
            Check.assertEquals(Double.isInfinite(expected[v]), path.isEmpty(), what + " path to " + v);
            if (!path.isEmpty()) {
                Check.assertTrue(path.get(0) == source && path.get(path.size() - 1) == v, what + " path ends");
                Check.assertEquals(expected[v], Oracle.cost(g, path), what + " path cost");
            }
        }
    }
}
