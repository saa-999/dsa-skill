package dsa.graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Maximum flow and minimum cut with Dinic's algorithm (Dinitz, 1970).
 *
 * <h2>Representation</h2>
 * Every edge is stored as two arcs, 2i and 2i + 1: the edge itself, and a reverse arc with room 0. Sending x along an arc
 * takes x from its room and gives x to its partner, {@code arc ^ 1}. Using the reverse arc later means "send it another
 * way", and that possibility of changing one's mind is what makes the answer optimal.
 *
 * <h2>Algorithm</h2>
 * Repeat: BFS puts vertices into layers by distance from the source; then flow is pushed only from layer to layer until
 * nothing more fits. The distance to the sink grows each time, so there are fewer than V rounds, O(V² · E) in the worst
 * case and far less in practice. Capacities are {@code long}, so there is no rounding and it always ends.
 */
public final class FlowNetwork {

    private final int[] firstArc;          // last added arc that leaves the vertex, -1 for none
    private int[] nextArc = new int[16];   // the next arc that leaves the same vertex
    private int[] target = new int[16];
    private long[] capacity = new long[16];
    private int arcs;

    public FlowNetwork(int vertexCount) {
        if (vertexCount < 0) {
            throw new IllegalArgumentException("vertex count must be non-negative");
        }
        firstArc = new int[vertexCount];
        Arrays.fill(firstArc, -1);
    }

    /** Adds a directed edge. @return its number, to ask {@link Flow#on} later */
    public int addEdge(int from, int to, long edgeCapacity) {
        validate(from);
        validate(to);
        if (edgeCapacity < 0) {
            throw new IllegalArgumentException("capacity must not be negative");
        }
        if (arcs + 2 > target.length) {
            int size = Math.multiplyExact(target.length, 2);
            nextArc = Arrays.copyOf(nextArc, size);
            target = Arrays.copyOf(target, size);
            capacity = Arrays.copyOf(capacity, size);
        }
        addArc(from, to, edgeCapacity);
        addArc(to, from, 0);
        return arcs / 2 - 1;
    }

    private void addArc(int from, int to, long room) {
        target[arcs] = to;
        capacity[arcs] = room;
        nextArc[arcs] = firstArc[from];
        firstArc[from] = arcs++;
    }

    /** An optimal flow, and the cut that proves it. */
    public static final class Flow {
        private final long value;
        private final long[] onEdge;
        private final boolean[] sourceSide;
        private final List<Integer> cut;

        private Flow(long value, long[] onEdge, boolean[] sourceSide, List<Integer> cut) {
            this.value = value;
            this.onEdge = onEdge;
            this.sourceSide = sourceSide;
            this.cut = List.copyOf(cut);
        }

        public long value() { return value; }

        /** How much passes through the edge with this number. */
        public long on(int edge) { return onEdge[edge]; }

        /** Is the vertex on the source's side of the cut? */
        public boolean onSourceSide(int vertex) { return sourceSide[vertex]; }

        /**
         * A cheapest set of edges whose removal separates source from sink. Their capacities add up to {@link #value()}
         * (max-flow min-cut theorem; Ford and Fulkerson, 1956). To widen a bottleneck, start here.
         */
        public List<Integer> minCut() { return cut; }
    }

    /** The network is not changed, so it can be asked again with another source or sink. */
    public Flow maxFlow(int source, int sink) {
        validate(source);
        validate(sink);
        if (source == sink) {
            throw new IllegalArgumentException("source and sink must differ");
        }
        long[] room = Arrays.copyOf(capacity, arcs);
        long value = 0;
        int[] layer = layers(source, room);
        while (layer[sink] != -1) {
            value = Math.addExact(value, fill(source, sink, layer, room));
            layer = layers(source, room);
        }
        // The last BFS could not reach the sink. What it did reach is the source's side of a minimum cut.
        boolean[] sourceSide = new boolean[firstArc.length];
        for (int v = 0; v < sourceSide.length; v++) {
            sourceSide[v] = layer[v] != -1;
        }
        long[] onEdge = new long[arcs / 2];
        List<Integer> cut = new ArrayList<>();
        for (int edge = 0; edge < onEdge.length; edge++) {
            onEdge[edge] = room[2 * edge + 1]; // the reverse arc started at 0 and holds exactly what was sent
            if (sourceSide[target[2 * edge + 1]] && !sourceSide[target[2 * edge]] && capacity[2 * edge] > 0) {
                cut.add(edge);
            }
        }
        return new Flow(value, onEdge, sourceSide, cut);
    }

    private int[] layers(int source, long[] room) {
        int[] layer = new int[firstArc.length];
        Arrays.fill(layer, -1);
        int[] queue = new int[layer.length];
        int tail = 0;
        layer[source] = 0;
        queue[tail++] = source;
        for (int head = 0; head < tail; head++) {
            int v = queue[head];
            for (int arc = firstArc[v]; arc != -1; arc = nextArc[arc]) {
                if (room[arc] > 0 && layer[target[arc]] == -1) {
                    layer[target[arc]] = layer[v] + 1;
                    queue[tail++] = target[arc];
                }
            }
        }
        return layer;
    }

    /** Pushes along layered paths until every one is blocked. {@code current[v]} skips arcs that already failed. */
    private long fill(int source, int sink, int[] layer, long[] room) {
        int[] current = firstArc.clone();
        int[] path = new int[layer.length];
        int length = 0;
        long total = 0;
        int v = source;
        while (true) {
            if (v == sink) {
                long amount = Long.MAX_VALUE;
                for (int i = 0; i < length; i++) {
                    amount = Math.min(amount, room[path[i]]);
                }
                int full = length;
                for (int i = length - 1; i >= 0; i--) {
                    room[path[i]] -= amount;
                    room[path[i] ^ 1] += amount;
                    if (room[path[i]] == 0) {
                        full = i;
                    }
                }
                total = Math.addExact(total, amount);
                length = full; // go back to the start of the first full arc; everything before it still has room
                v = target[path[full] ^ 1];
                continue;
            }
            while (current[v] != -1 && (room[current[v]] == 0 || layer[target[current[v]]] != layer[v] + 1)) {
                current[v] = nextArc[current[v]];
            }
            if (current[v] != -1) {
                path[length++] = current[v];
                v = target[current[v]];
            } else if (v == source) {
                return total;
            } else {
                v = target[path[--length] ^ 1]; // dead end: step back and never try that arc again in this round
                current[v] = nextArc[current[v]];
            }
        }
    }

    private void validate(int v) {
        if (v < 0 || v >= firstArc.length) {
            throw new IndexOutOfBoundsException("vertex " + v + " not in [0, " + firstArc.length + ")");
        }
    }
}
