package dsa.os;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeSet;

/**
 * Buddy allocator (Knowlton, 1965), used by the Linux kernel for whole pages. All pieces have a power of two as size. A piece
 * is split into two halves, "buddies", and they join again when both are free.
 *
 * <p>The buddy of a piece is found without searching: its address differs in exactly one bit, {@code address ^ size}. That
 * makes both operations O(log size) steps. The price is <b>internal fragmentation</b>: 33 bytes take a piece of 64.
 */
public final class BuddyAllocator {

    private final List<TreeSet<Integer>> free = new ArrayList<>(); // free.get(k): addresses of free pieces of size 2^k
    private final Map<Integer, Integer> used = new HashMap<>();    // address -> k

    /** @param levels the block has 2^levels bytes */
    public BuddyAllocator(int levels) {
        if (levels < 0 || levels > 30) {
            throw new IllegalArgumentException("levels must be in 0..30");
        }
        for (int k = 0; k <= levels; k++) {
            free.add(new TreeSet<>());
        }
        free.get(levels).add(0);
    }

    public OptionalInt allocate(int length) {
        if (length < 1) {
            throw new IllegalArgumentException("length must be positive");
        }
        int wanted = 32 - Integer.numberOfLeadingZeros(length - 1); // smallest k with 2^k >= length
        int k = wanted;
        while (k < free.size() && free.get(k).isEmpty()) {
            k++;
        }
        if (k >= free.size()) {
            return OptionalInt.empty();
        }
        int address = free.get(k).pollFirst();
        while (k > wanted) {
            k--;
            free.get(k).add(address + (1 << k)); // keep the lower half, give back the upper one
        }
        used.put(address, wanted);
        return OptionalInt.of(address);
    }

    public void free(int address) {
        Integer k = used.remove(address);
        if (k == null) {
            throw new IllegalArgumentException("nothing is allocated at " + address);
        }
        while (k < free.size() - 1 && free.get(k).remove(address ^ 1 << k)) {
            address &= ~(1 << k); // joined: the pair starts at the lower address
            k++;
        }
        free.get(k).add(address);
    }

    /** How many bytes the piece at this address really occupies. */
    public int sizeAt(int address) { return 1 << used.get(address); }

    public int freeBytes() {
        int sum = 0;
        for (int k = 0; k < free.size(); k++) {
            sum += free.get(k).size() << k;
        }
        return sum;
    }

    public int largestFree() {
        for (int k = free.size() - 1; k >= 0; k--) {
            if (!free.get(k).isEmpty()) {
                return 1 << k;
            }
        }
        return 0;
    }
}
