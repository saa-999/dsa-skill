package dsa.os;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In which order should a hard disk serve waiting requests? Moving the arm costs milliseconds, so the distance it travels is
 * what counts. All requests are known at the start; ties go to the lower track.
 *
 * <p>This matters for spinning disks. An SSD has no arm, and there other things count: parallel requests, and writes that
 * wear it out. The idea stays useful wherever moving is expensive, as in a lift, a warehouse or a tape.
 */
public final class DiskScheduler {

    /**
     * FCFS: in order of arrival. SSTF: the nearest next; far requests may starve. SCAN: the lift, up to the last track and
     * back. LOOK: the same, but it turns at the last request. C_SCAN and C_LOOK serve only on the way up and then return to
     * the beginning, so that the middle tracks are not favoured.
     */
    public enum Policy { FCFS, SSTF, SCAN, LOOK, C_SCAN, C_LOOK }

    private DiskScheduler() { }

    /** @param order the requests in the order served @param distance tracks travelled, turns at the edge included */
    public record Plan(List<Integer> order, long distance) {
        public Plan {
            order = List.copyOf(order);
        }
    }

    /** The arm starts at {@code head} and moves towards higher tracks first. Tracks are 0..tracks-1. */
    public static Plan plan(List<Integer> requests, int head, int tracks, Policy policy) {
        java.util.Objects.checkIndex(head, tracks);
        requests.forEach(r -> java.util.Objects.checkIndex(r, tracks));
        List<Integer> above = new ArrayList<>(requests.stream().filter(r -> r >= head).sorted().toList());
        List<Integer> below = new ArrayList<>(requests.stream().filter(r -> r < head).sorted().toList());
        List<Integer> order = new ArrayList<>();
        List<Integer> stops = new ArrayList<>(); // order, plus the places where the arm turns without serving
        switch (policy) {
            case FCFS -> order.addAll(requests);
            case SSTF -> order.addAll(nearestFirst(above, below, head));
            case SCAN, LOOK -> {
                Collections.reverse(below);
                order.addAll(above);
                order.addAll(below);
            }
            case C_SCAN, C_LOOK -> {
                order.addAll(above);
                order.addAll(below);
            }
        }
        stops.addAll(order);
        if (!below.isEmpty() && policy == Policy.SCAN) {
            stops.add(above.size(), tracks - 1);
        } else if (!below.isEmpty() && policy == Policy.C_SCAN) {
            stops.addAll(above.size(), List.of(tracks - 1, 0));
        }
        long distance = 0;
        int at = head;
        for (int stop : stops) {
            distance += Math.abs((long) stop - at);
            at = stop;
        }
        return new Plan(order, distance);
    }

    private static List<Integer> nearestFirst(List<Integer> above, List<Integer> below, int head) {
        List<Integer> order = new ArrayList<>();
        int up = 0;
        int down = below.size() - 1;
        int at = head;
        while (up < above.size() || down >= 0) { // served tracks form a range, so the nearest is at one of its two ends
            boolean goDown = up == above.size() || down >= 0 && at - below.get(down) <= above.get(up) - at;
            at = goDown ? below.get(down--) : above.get(up++);
            order.add(at);
        }
        return order;
    }
}
