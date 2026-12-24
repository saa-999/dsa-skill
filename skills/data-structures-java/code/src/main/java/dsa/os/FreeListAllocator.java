package dsa.os;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;

/**
 * What {@code malloc} does: hands out pieces of one block of memory and takes them back in any order.
 *
 * <p>The danger is <b>external fragmentation</b>: enough bytes are free, but not in one piece. Two defences: give back
 * leftovers when a piece is split, and join a freed piece with free neighbours at once.
 *
 * <p>Invariant: free pieces never touch each other, and free + used covers the block exactly.
 */
public final class FreeListAllocator {

    /** FIRST: the lowest address that fits. BEST: the smallest that fits. WORST: the largest. */
    public enum Fit { FIRST, BEST, WORST }

    private final Fit fit;
    private final int size;
    private final TreeMap<Integer, Integer> free = new TreeMap<>(); // address -> length
    private final Map<Integer, Integer> used = new HashMap<>();

    public FreeListAllocator(int size, Fit fit) {
        if (size < 1) {
            throw new IllegalArgumentException("size must be positive");
        }
        this.size = size;
        this.fit = fit;
        free.put(0, size);
    }

    /** @return the address, or empty if no free piece is long enough. O(number of free pieces) */
    public OptionalInt allocate(int length) {
        if (length < 1) {
            throw new IllegalArgumentException("length must be positive");
        }
        int address = -1;
        int available = 0;
        for (Map.Entry<Integer, Integer> piece : free.entrySet()) {
            int candidate = piece.getValue();
            if (candidate >= length && (address == -1 || fit == Fit.BEST && candidate < available
                    || fit == Fit.WORST && candidate > available)) {
                address = piece.getKey();
                available = candidate;
                if (fit == Fit.FIRST) {
                    break;
                }
            }
        }
        if (address == -1) {
            return OptionalInt.empty();
        }
        free.remove(address);
        if (available > length) {
            free.put(address + length, available - length);
        }
        used.put(address, length);
        return OptionalInt.of(address);
    }

    /** @throws IllegalArgumentException if nothing starts here: a double free, or a pointer into the middle (CWE-415, CWE-761) */
    public void free(int address) {
        Integer length = used.remove(address);
        if (length == null) {
            throw new IllegalArgumentException("nothing is allocated at " + address);
        }
        int start = address;
        int end = address + length;
        Integer after = free.remove(end);
        if (after != null) {
            end += after;
        }
        Map.Entry<Integer, Integer> before = free.lowerEntry(address);
        if (before != null && before.getKey() + before.getValue() == address) {
            start = before.getKey();
        }
        free.put(start, end - start);
    }

    public int freeBytes() { return free.values().stream().mapToInt(Integer::intValue).sum(); }

    public int largestFree() { return free.values().stream().mapToInt(Integer::intValue).max().orElse(0); }

    /** 0 when all free memory is one piece, close to 1 when it is dust. */
    public double fragmentation() { return freeBytes() == 0 ? 0 : 1 - (double) largestFree() / freeBytes(); }

    void checkInvariants() {
        int previousEnd = -1;
        for (Map.Entry<Integer, Integer> piece : free.entrySet()) {
            if (piece.getKey() <= previousEnd || piece.getValue() < 1) {
                throw new IllegalStateException("free pieces touch or overlap at " + piece.getKey());
            }
            previousEnd = piece.getKey() + piece.getValue();
        }
        if (freeBytes() + used.values().stream().mapToInt(Integer::intValue).sum() != size) {
            throw new IllegalStateException("bytes were lost or invented");
        }
    }
}
