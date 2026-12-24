package dsa.graph;

import java.util.Arrays;
import java.util.Objects;

/**
 * Lowest common ancestor in a rooted tree by binary lifting: O(V log V) to build, O(log V) for each question.
 *
 * <p>{@code up[j][v]} is the ancestor 2ʲ steps above v, because 2ʲ steps are 2ʲ⁻¹ steps twice. Any distance is a sum of
 * powers of two, so any ancestor is at most log₂ V jumps away. Uses: the common manager of two people, the folder that
 * holds two files, the distance between two vertices of a tree.
 */
public final class LowestCommonAncestor {

    private final int[][] up;
    private final int[] depth;

    /**
     * @param parent the parent of each vertex, and -1 for the one root
     * @throws IllegalArgumentException if this is not one tree: no root, several roots, or a cycle
     */
    public LowestCommonAncestor(int[] parent) {
        int n = parent.length;
        int root = -1;
        for (int v = 0; v < n; v++) {
            if (parent[v] == -1) {
                if (root != -1) {
                    throw new IllegalArgumentException("two roots: " + root + " and " + v);
                }
                root = v;
            } else {
                Objects.checkIndex(parent[v], n);
            }
        }
        if (root == -1) {
            throw new IllegalArgumentException("no root");
        }
        depth = depths(parent, root);
        int levels = 32 - Integer.numberOfLeadingZeros(n); // 2^levels > n - 1, the largest possible depth
        up = new int[levels][];
        up[0] = parent.clone();
        up[0][root] = root; // the root is its own ancestor, so jumping too far stays at the root
        for (int j = 1; j < levels; j++) {
            up[j] = new int[n];
            for (int v = 0; v < n; v++) {
                up[j][v] = up[j - 1][up[j - 1][v]];
            }
        }
    }

    /** Walks up from each vertex to the first known depth, then fills it in on the way back. O(V) in total. */
    private static int[] depths(int[] parent, int root) {
        int[] depth = new int[parent.length];
        Arrays.fill(depth, -1);
        depth[root] = 0;
        int[] path = new int[parent.length];
        for (int start = 0; start < parent.length; start++) {
            int length = 0;
            int v = start;
            while (depth[v] == -1) {
                if (length == path.length) {
                    throw new IllegalArgumentException("cycle through vertex " + v);
                }
                path[length++] = v;
                v = parent[v];
            }
            int known = depth[v];
            while (length > 0) {
                depth[path[--length]] = ++known;
            }
        }
        return depth;
    }

    /** The deepest vertex that is above both, where a vertex counts as above itself. */
    public int of(int a, int b) {
        int deep = depth[a] >= depth[b] ? a : b;
        int other = deep == a ? b : a;
        deep = ancestor(deep, depth[deep] - depth[other]);
        if (deep == other) {
            return deep;
        }
        for (int j = up.length - 1; j >= 0; j--) { // jump only while the two stay different: ends just below the answer
            if (up[j][deep] != up[j][other]) {
                deep = up[j][deep];
                other = up[j][other];
            }
        }
        return up[0][deep];
    }

    /** The vertex this many steps above v. @throws IllegalArgumentException if that is above the root */
    public int ancestor(int v, int steps) {
        if (steps < 0 || steps > depth[v]) {
            throw new IllegalArgumentException(steps + " steps above a vertex of depth " + depth[v]);
        }
        for (int j = 0; steps >> j != 0; j++) {
            if ((steps >> j & 1) == 1) {
                v = up[j][v];
            }
        }
        return v;
    }

    /** Number of edges between a and b. */
    public int distance(int a, int b) { return depth[a] + depth[b] - 2 * depth[of(a, b)]; }
}
