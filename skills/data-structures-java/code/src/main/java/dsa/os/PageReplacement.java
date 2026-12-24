package dsa.os;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Memory is full and a page is needed: which one leaves? Every cache has the same question.
 *
 * <ul>
 *   <li>{@link Policy#FIFO}: the oldest. Simple, and can get <b>worse</b> with more memory (Belady's anomaly).</li>
 *   <li>{@link Policy#LRU}: the one not used for the longest time. Good when the recent past predicts the future; bad on a
 *       loop that is one page larger than memory, where every access misses.</li>
 *   <li>{@link Policy#CLOCK}: nearly LRU with one bit per page. A hit sets the bit; a hand goes round, clears bits, and
 *       takes the first page whose bit is already clear. Real systems do something like this, because updating a list
 *       on every memory access is far too expensive.</li>
 *   <li>{@link Policy#OPTIMAL}: the one that is needed last (Belady, 1966). Needs the future, so it is only a yardstick:
 *       if LRU is close to it, a smarter policy cannot help and only more memory will.</li>
 * </ul>
 */
public final class PageReplacement {

    public enum Policy { FIFO, LRU, CLOCK, OPTIMAL }

    private PageReplacement() { }

    /** @param evicted the pages that had to leave, in order */
    public record Result(int faults, List<Integer> evicted) {
        public Result {
            evicted = List.copyOf(evicted);
        }
    }

    /** Replays the accesses with this many page frames, all empty at first. O(accesses · frames). */
    public static Result simulate(int[] accesses, int frames, Policy policy) {
        if (frames < 1) {
            throw new IllegalArgumentException("at least one frame is needed");
        }
        int[] nextUse = policy == Policy.OPTIMAL ? nextUses(accesses) : new int[accesses.length];
        int[] page = new int[Math.min(frames, accesses.length)];
        int[] mark = new int[page.length]; // FIFO: time loaded. LRU: time used. OPTIMAL: time of next use. CLOCK: the bit
        int loaded = 0;
        int hand = 0;
        int faults = 0;
        List<Integer> evicted = new ArrayList<>();
        for (int time = 0; time < accesses.length; time++) {
            int frame = 0;
            while (frame < loaded && page[frame] != accesses[time]) {
                frame++;
            }
            boolean hit = frame < loaded;
            if (!hit) {
                faults++;
                if (loaded < page.length) {
                    loaded++;
                } else {
                    if (policy == Policy.CLOCK) {
                        while (mark[hand] == 1) {
                            mark[hand] = 0; // used since the hand last came by: a second chance
                            hand = (hand + 1) % page.length;
                        }
                        frame = hand;
                        hand = (hand + 1) % page.length;
                    } else {
                        frame = victim(mark, policy == Policy.OPTIMAL);
                    }
                    evicted.add(page[frame]);
                }
                page[frame] = accesses[time];
            }
            if (!(hit && policy == Policy.FIFO)) {
                mark[frame] = switch (policy) {
                    case FIFO, LRU -> time;
                    case CLOCK -> 1;
                    case OPTIMAL -> nextUse[time];
                };
            }
        }
        return new Result(faults, evicted);
    }

    private static int victim(int[] mark, boolean largest) {
        int best = 0;
        for (int i = 1; i < mark.length; i++) {
            if (largest ? mark[i] > mark[best] : mark[i] < mark[best]) {
                best = i;
            }
        }
        return best;
    }

    /** For each access, when the same page is needed again; "never" is later than everything. */
    private static int[] nextUses(int[] accesses) {
        int[] next = new int[accesses.length];
        Arrays.fill(next, Integer.MAX_VALUE);
        Map<Integer, Integer> seen = new HashMap<>();
        for (int time = accesses.length - 1; time >= 0; time--) {
            Integer later = seen.put(accesses[time], time);
            if (later != null) {
                next[time] = later;
            }
        }
        return next;
    }
}
