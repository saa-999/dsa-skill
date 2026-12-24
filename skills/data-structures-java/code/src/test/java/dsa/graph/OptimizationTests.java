package dsa.graph;

import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Flow, matching, colouring, round trips and PageRank, against every possible answer on random graphs. */
public final class OptimizationTests {

    private static final double INF = Double.POSITIVE_INFINITY;

    private OptimizationTests() { }

    public static void run() {
        flow();
        flowAtScale();
        matching();
        coloring();
        roundTrips();
        pageRank();
    }

    private static void flow() {
        Random random = new Random(21);
        for (int round = 0; round < 3000; round++) {
            int n = 2 + random.nextInt(6);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(4 * n), true, 0, 9);
            FlowNetwork network = new FlowNetwork(n);
            g.edges().forEach(e -> network.addEdge(e.from(), e.to(), (long) e.weight()));
            long smallestCut = Long.MAX_VALUE;
            for (int set = 0; set < 1 << n; set++) { // every way to put the source on one side and the sink on the other
                if ((set & 1) == 1 && (set >> n - 1 & 1) == 0) {
                    int side = set;
                    smallestCut = Math.min(smallestCut, g.edges().stream()
                            .filter(e -> (side >> e.from() & 1) == 1 && (side >> e.to() & 1) == 0)
                            .mapToLong(e -> (long) e.weight()).sum());
                }
            }
            FlowNetwork.Flow flow = network.maxFlow(0, n - 1);
            Check.assertEquals(smallestCut, flow.value(), "the largest flow equals the smallest cut");
            long[] surplus = new long[n];
            for (int i = 0; i < g.edgeCount(); i++) {
                Graph.Edge e = g.edges().get(i);
                Check.assertTrue(flow.on(i) >= 0 && flow.on(i) <= e.weight(), "flow respects the capacity");
                surplus[e.from()] -= flow.on(i);
                surplus[e.to()] += flow.on(i);
            }
            long[] expected = new long[n];
            expected[0] = -smallestCut;
            expected[n - 1] = smallestCut;
            Check.assertEquals(Arrays.toString(expected), Arrays.toString(surplus), "nothing is lost on the way");
            Check.assertEquals(smallestCut, flow.minCut().stream().mapToLong(i -> (long) g.edges().get(i).weight()).sum(),
                    "the cut edges add up to the flow");
            Check.assertTrue(flow.minCut().stream().allMatch(i -> g.edges().get(i).weight() > 0), "no useless edge in the cut");
            Graph rest = new Graph(n, true);
            for (int i = 0; i < g.edgeCount(); i++) {
                Graph.Edge e = g.edges().get(i);
                if (e.weight() > 0 && !flow.minCut().contains(i)) {
                    rest.addEdge(e.from(), e.to());
                }
            }
            Check.assertFalse(Oracle.reach(rest)[0][n - 1], "removing the cut separates source and sink");
            Check.assertTrue(flow.onSourceSide(0) && !flow.onSourceSide(n - 1), "sides of the cut");
        }
        FlowNetwork one = new FlowNetwork(2);
        Check.assertThrows(IllegalArgumentException.class, () -> one.addEdge(0, 1, -1), "negative capacity refused");
        Check.assertThrows(IllegalArgumentException.class, () -> one.maxFlow(0, 0), "source is not the sink");
        Check.assertThrows(IndexOutOfBoundsException.class, () -> one.maxFlow(0, 2), "sink range checked");
        one.addEdge(0, 1, Long.MAX_VALUE);
        Check.assertEquals(Long.MAX_VALUE, one.maxFlow(0, 1).value(), "the largest capacity");
        one.addEdge(0, 1, 1);
        Check.assertThrows(ArithmeticException.class, () -> one.maxFlow(0, 1), "overflow is reported, not wrapped");
    }

    private static void flowAtScale() {
        int n = 100_000;
        FlowNetwork path = new FlowNetwork(n);
        for (int v = 1; v < n; v++) {
            path.addEdge(v - 1, v, v == n / 2 ? 3 : 5);
        }
        FlowNetwork.Flow flow = path.maxFlow(0, n - 1);
        Check.assertEquals(3L, flow.value(), "flow along a long path");
        Check.assertEquals(List.of(n / 2 - 1), flow.minCut(), "the narrow edge is the cut");
    }

    private static void matching() {
        Random random = new Random(22);
        for (int round = 0; round < 4000; round++) {
            boolean small = round < 3000;
            int left = random.nextInt(small ? 7 : 60);
            int right = 1 + random.nextInt(small ? 6 : 60);
            List<List<Integer>> options = new ArrayList<>();
            FlowNetwork network = new FlowNetwork(left + right + 2); // the same problem as a flow, for the larger rounds
            for (int a = 0; a < left; a++) {
                options.add(new ArrayList<>());
                network.addEdge(left + right, a, 1);
                for (int i = random.nextInt(4); i > 0; i--) {
                    options.get(a).add(random.nextInt(right)); // the same option twice is allowed
                    network.addEdge(a, left + options.get(a).get(options.get(a).size() - 1), 1);
                }
            }
            for (int b = 0; b < right; b++) {
                network.addEdge(left + b, left + right + 1, 1);
            }
            int[] partner = BipartiteMatching.maximum(options, right);
            int pairs = 0;
            boolean[] taken = new boolean[right];
            for (int a = 0; a < left; a++) {
                if (partner[a] != -1) {
                    pairs++;
                    Check.assertTrue(options.get(a).contains(partner[a]) && !taken[partner[a]], "a legal pair, used once");
                    taken[partner[a]] = true;
                }
            }
            Check.assertEquals((int) network.maxFlow(left + right, left + right + 1).value(), pairs, "matching equals flow");
            if (small) {
                Check.assertEquals(mostPairs(options, 0, 0), pairs, "matching is maximum");
            }
        }
        // A chain in which the last person forces everybody before to move by one: one path through all of them.
        int n = 50_000;
        List<List<Integer>> chain = new ArrayList<>();
        for (int a = 0; a < n; a++) {
            chain.add(a == n - 1 ? List.of(0) : List.of(a, a + 1));
        }
        Check.assertEquals(n, (int) Arrays.stream(BipartiteMatching.maximum(chain, n)).filter(b -> b != -1).count(),
                "one augmenting path through 50,000 people");
        Check.assertThrows(IndexOutOfBoundsException.class, () -> BipartiteMatching.maximum(List.of(List.of(1)), 1), "range");
    }

    private static int mostPairs(List<List<Integer>> options, int a, int taken) {
        if (a == options.size()) {
            return 0;
        }
        int best = mostPairs(options, a + 1, taken);
        for (int b : options.get(a)) {
            if ((taken >> b & 1) == 0) {
                best = Math.max(best, 1 + mostPairs(options, a + 1, taken | 1 << b));
            }
        }
        return best;
    }

    private static void coloring() {
        Random random = new Random(23);
        for (int round = 0; round < 1500; round++) {
            int n = 1 + random.nextInt(6);
            Graph g = new Graph(n, false);
            for (int i = random.nextInt(3 * n); i > 0 && n > 1; i--) {
                int from = random.nextInt(n);
                g.addEdge(from, (from + 1 + random.nextInt(n - 1)) % n);
            }
            int fewest = 1;
            while (!colorable(g, new int[n], 0, fewest)) {
                fewest++;
            }
            for (int colors = 0; colors <= n; colors++) {
                Optional<int[]> exact = GraphColoring.exact(g, colors);
                Check.assertEquals(colors >= fewest, exact.isPresent(), colors + " colours are enough");
                if (exact.isPresent()) {
                    Check.assertTrue(legal(g, exact.get()) && count(exact.get()) <= colors, "a legal colouring");
                }
            }
            int[] quick = GraphColoring.quick(g);
            int highestDegree = 0;
            for (int v = 0; v < n; v++) {
                highestDegree = Math.max(highestDegree, g.neighbors(v).size());
            }
            Check.assertTrue(legal(g, quick) && count(quick) <= highestDegree + 1, "DSATUR is legal and bounded");
            if (Connectivity.twoSides(g).isPresent()) {
                Check.assertTrue(count(quick) <= 2, "DSATUR is optimal on bipartite graphs");
            }
        }
        for (int round = 0; round < 300; round++) { // large enough that colouring by degree alone would need a third colour
            Graph g = new Graph(30, false);
            for (int i = 20 + random.nextInt(40); i > 0; i--) {
                g.addEdge(random.nextInt(15), 15 + random.nextInt(15));
            }
            int[] quick = GraphColoring.quick(g);
            Check.assertTrue(legal(g, quick) && count(quick) == 2, "DSATUR needs two colours on a bipartite graph");
        }
        Graph loop = new Graph(1, false);
        loop.addEdge(0, 0);
        Check.assertThrows(IllegalArgumentException.class, () -> GraphColoring.quick(loop), "a loop has no colouring");
        Check.assertThrows(IllegalArgumentException.class, () -> GraphColoring.exact(new Graph(41, false), 3), "size limit");
    }

    private static boolean colorable(Graph g, int[] color, int v, int colors) {
        if (v == color.length) {
            return legal(g, color);
        }
        for (color[v] = 0; color[v] < colors; color[v]++) {
            if (colorable(g, color, v + 1, colors)) {
                return true;
            }
        }
        return false;
    }

    private static boolean legal(Graph g, int[] color) {
        return Arrays.stream(color).allMatch(c -> c >= 0)
                && g.edges().stream().allMatch(e -> color[e.from()] != color[e.to()]);
    }

    private static int count(int[] color) { return (int) Arrays.stream(color).distinct().count(); }

    private static void roundTrips() {
        Random random = new Random(24);
        for (int round = 0; round < 800; round++) {
            int n = 1 + random.nextInt(6);
            boolean symmetric = random.nextBoolean();
            double[][] cost = new double[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    cost[i][j] = symmetric && j < i ? cost[j][i]
                            : !symmetric && random.nextInt(4) == 0 ? INF : random.nextInt(20);
                }
            }
            List<Integer> others = new ArrayList<>();
            for (int v = 1; v < n; v++) {
                others.add(v);
            }
            double cheapest = Oracle.permutations(others).stream().mapToDouble(rest -> {
                List<Integer> order = new ArrayList<>(List.of(0));
                order.addAll(rest);
                return length(cost, order);
            }).min().orElseThrow();
            Optional<TravellingSalesman.Tour> tour = TravellingSalesman.exact(cost);
            Check.assertEquals(cheapest, tour.map(TravellingSalesman.Tour::cost).orElse(INF), "cheapest round trip");
            tour.ifPresent(t -> checkTour(cost, t));
            if (symmetric) {
                TravellingSalesman.Tour quick = TravellingSalesman.quick(cost);
                checkTour(cost, quick);
                Check.assertTrue(quick.cost() >= cheapest, "the quick tour cannot beat the best one");
            }
        }
        double exact = 0;
        double quick = 0;
        for (int round = 0; round < 10; round++) { // points on a map, where the quick tour should come close
            double[][] cost = distances(random, 12);
            exact += TravellingSalesman.exact(cost).orElseThrow().cost();
            quick += TravellingSalesman.quick(cost).cost();
        }
        Check.assertTrue(quick < 1.15 * exact, "nearest neighbour with 2-opt stays close: " + quick / exact);
        Check.assertThrows(IllegalArgumentException.class, () -> TravellingSalesman.exact(new double[21][21]), "size limit");
        Check.assertThrows(IllegalArgumentException.class, () -> TravellingSalesman.exact(new double[0][0]), "no vertices");
        Check.assertThrows(IllegalArgumentException.class,
                () -> TravellingSalesman.quick(new double[][] {{0, 1}, {2, 0}}), "2-opt needs symmetric costs");
        Check.assertThrows(IllegalArgumentException.class,
                () -> TravellingSalesman.exact(new double[][] {{0, Double.NaN}, {2, 0}}), "NaN refused");
    }

    private static double[][] distances(Random random, int n) {
        double[][] cost = new double[n][n];
        double[] x = random.doubles(n).toArray();
        double[] y = random.doubles(n).toArray();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                cost[i][j] = Math.hypot(x[i] - x[j], y[i] - y[j]);
            }
        }
        return cost;
    }

    private static double length(double[][] cost, List<Integer> order) {
        double total = 0;
        for (int i = 0; i < order.size() && order.size() > 1; i++) {
            total += cost[order.get(i)][order.get((i + 1) % order.size())];
        }
        return total;
    }

    private static void checkTour(double[][] cost, TravellingSalesman.Tour tour) {
        Check.assertTrue(tour.order().get(0) == 0 && tour.order().size() == cost.length
                && tour.order().stream().distinct().count() == cost.length, "each vertex once, starting at 0");
        Check.assertNear(length(cost, tour.order()), tour.cost(), 1e-9, "the tour has the promised cost");
    }

    /** The ranks solve rank = damping · M · rank + (1 − damping) / n, so elimination gives them without any rounds. */
    private static void pageRank() {
        Random random = new Random(25);
        for (int round = 0; round < 500; round++) {
            int n = 1 + random.nextInt(8);
            Graph g = Oracle.randomGraph(random, n, random.nextInt(3 * n), true, 1, 1);
            double damping = random.nextInt(10) / 10.0;
            double[][] system = new double[n][n + 1];
            for (int v = 0; v < n; v++) {
                system[v][v] += 1;
                system[v][n] = (1 - damping) / n;
                int degree = g.neighbors(v).size();
                for (int w = 0; w < n && degree == 0; w++) {
                    system[w][v] -= damping / n;
                }
                for (Graph.Edge e : g.neighbors(v)) {
                    system[e.to()][v] -= damping / degree;
                }
            }
            double[] expected = solve(system);
            double[] actual = PageRank.ranks(g, damping, 1e-12, 1000);
            for (int v = 0; v < n; v++) {
                Check.assertNear(expected[v], actual[v], 1e-9, "rank of " + v);
            }
            Check.assertNear(1, Arrays.stream(actual).sum(), 1e-9, "ranks add up to 1");
        }
        Check.assertEquals(0, PageRank.ranks(new Graph(0, true), 0.85, 1e-9, 10).length, "no vertices");
        Graph chain = new Graph(3, true);
        chain.addEdge(0, 1);
        chain.addEdge(1, 2);
        Check.assertThrows(IllegalStateException.class, () -> PageRank.ranks(chain, 0.85, 1e-12, 2), "too few rounds");
        Check.assertThrows(IllegalArgumentException.class, () -> PageRank.ranks(chain, 1, 1e-9, 10), "damping below 1");
    }

    private static double[] solve(double[][] a) {
        int n = a.length;
        for (int column = 0; column < n; column++) {
            int pivot = column;
            for (int row = column + 1; row < n; row++) {
                pivot = Math.abs(a[row][column]) > Math.abs(a[pivot][column]) ? row : pivot;
            }
            double[] swap = a[column];
            a[column] = a[pivot];
            a[pivot] = swap;
            for (int row = 0; row < n; row++) {
                double factor = row == column ? 0 : a[row][column] / a[column][column];
                for (int i = column; i <= n; i++) {
                    a[row][i] -= factor * a[column][i];
                }
            }
        }
        double[] result = new double[n];
        for (int i = 0; i < n; i++) {
            result[i] = a[i][n] / a[i][i];
        }
        return result;
    }
}
