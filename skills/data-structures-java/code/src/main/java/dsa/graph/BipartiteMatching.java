package dsa.graph;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Maximum matching between two groups with Hopcroft–Karp (1973), O(E · √V): the most pairs so that nobody is used twice.
 *
 * <p>An <b>augmenting path</b> starts and ends at unmatched vertices and alternates between unused and used pairs.
 * Swapping them along the path gives one pair more, and when no such path exists the matching is maximum (Berge, 1957).
 * Each round finds many shortest paths at once, and that keeps the number of rounds at O(√V).
 */
public final class BipartiteMatching {

    private BipartiteMatching() { }

    /**
     * @param options {@code options.get(a)} lists the members of the right group (0..rightCount-1) that a may get
     * @return for each a, its partner on the right, or -1
     */
    public static int[] maximum(List<List<Integer>> options, int rightCount) {
        for (List<Integer> choices : options) {
            for (int right : choices) {
                Objects.checkIndex(right, rightCount);
            }
        }
        int[] partner = new int[options.size()];
        int[] owner = new int[rightCount]; // the same pairs, seen from the right
        Arrays.fill(partner, -1);
        Arrays.fill(owner, -1);
        int[] layer = new int[partner.length];
        for (int last = findLayers(options, partner, owner, layer); last != -1;
                last = findLayers(options, partner, owner, layer)) {
            int[] position = new int[partner.length];
            for (int a = 0; a < partner.length; a++) {
                if (partner[a] == -1) {
                    augment(a, options, partner, owner, layer, last, position);
                }
            }
        }
        return partner;
    }

    /** BFS from all unmatched on the left. Returns the layer in which the shortest augmenting paths end, or -1. */
    private static int findLayers(List<List<Integer>> options, int[] partner, int[] owner, int[] layer) {
        int[] queue = new int[partner.length];
        int tail = 0;
        for (int a = 0; a < partner.length; a++) {
            layer[a] = partner[a] == -1 ? 0 : -1;
            if (partner[a] == -1) {
                queue[tail++] = a;
            }
        }
        int last = -1;
        for (int head = 0; head < tail && (last == -1 || layer[queue[head]] <= last); head++) {
            int a = queue[head];
            for (int right : options.get(a)) {
                int next = owner[right];
                if (next == -1) {
                    last = layer[a];
                } else if (layer[next] == -1) {
                    layer[next] = layer[a] + 1;
                    queue[tail++] = next;
                }
            }
        }
        return last;
    }

    /** DFS along the layers from an unmatched vertex; swaps the pairs of the path it finds. */
    private static void augment(int start, List<List<Integer>> options, int[] partner, int[] owner, int[] layer,
                                int last, int[] position) {
        int[] path = new int[partner.length];
        int length = 0;
        path[length++] = start;
        while (length > 0) {
            int a = path[length - 1];
            if (position[a] == options.get(a).size()) {
                length--;
                continue;
            }
            int right = options.get(a).get(position[a]++);
            int next = owner[right];
            if (next == -1) {
                while (length > 0) { // each one on the path takes the new right side and frees its old one
                    int left = path[--length];
                    int freed = partner[left];
                    partner[left] = right;
                    owner[right] = left;
                    right = freed;
                }
                return;
            }
            if (layer[next] == layer[a] + 1 && layer[next] <= last) {
                path[length++] = next;
            }
        }
    }
}
