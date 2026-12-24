package dsa.tests;

/**
 * Runs every test group and exits with status 1 if anything failed, so CI scripts can rely on it.
 * Usage (from the code/ folder):
 * <pre>
 * javac -d out --release 17 $(find src -name "*.java")
 * java -cp out dsa.tests.AllTests
 * </pre>
 */
public final class AllTests {

    private AllTests() { }

    @FunctionalInterface
    private interface Group {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        run("math formulas", MathFormulaTests::run);
        run("linear", dsa.linear.LinearTests::run);
        run("hash", dsa.hash.HashTests::run);
        run("tree", dsa.tree.TreeTests::run);
        run("heap", dsa.heap.HeapTests::run);
        run("graph", dsa.graph.GraphTests::run);
        run("graph paths", dsa.graph.ShortestPathTests::run);
        run("connectivity", dsa.graph.ConnectivityTests::run);
        run("optimization", dsa.graph.OptimizationTests::run);
        run("processes", dsa.os.ProcessTests::run);
        run("memory", dsa.os.MemoryTests::run);
        run("storage", dsa.os.StorageTests::run);
        run("ideas", dsa.ideas.IdeasTests::run);
        run("algorithms", dsa.algo.AlgoTests::run);
        run("patterns", dsa.patterns.PatternTests::run);
        run("case studies", dsa.casestudies.CaseStudyTests::run);
        run("security", dsa.security.SecurityTests::run);

        System.out.println();
        System.out.println("passed: " + Check.passed() + ", failed: " + Check.failed());
        if (Check.failed() > 0) {
            System.exit(1);
        }
    }

    private static void run(String name, Group group) {
        long start = System.nanoTime();
        int failedBefore = Check.failed();
        try {
            group.run();
        } catch (Throwable t) {
            // A crash in one group must not hide the results of the others; count it as a failure.
            System.out.println("  CRASH in " + name + ": " + t);
            Check.assertTrue(false, name + " crashed");
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        String status = Check.failed() == failedBefore ? "ok" : "FAILED";
        System.out.printf("%-14s %-7s %6d ms%n", name, status, ms);
    }
}
