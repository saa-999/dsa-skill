package dsa.os;

import dsa.os.PageReplacement.Policy;
import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;

/** Page replacement, address translation and allocation. */
public final class MemoryTests {

    private MemoryTests() { }

    public static void run() {
        replacementExamples();
        replacementRandom();
        translation();
        freeList();
        buddy();
    }

    private static int faults(int[] accesses, int frames, Policy policy) {
        return PageReplacement.simulate(accesses, frames, policy).faults();
    }

    private static void replacementExamples() {
        int[] textbook = {7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 1, 2, 0, 1, 7, 0, 1}; // Silberschatz, Galvin and Gagne
        Check.assertEquals(15, faults(textbook, 3, Policy.FIFO), "FIFO on the textbook string");
        Check.assertEquals(12, faults(textbook, 3, Policy.LRU), "LRU on the textbook string");
        Check.assertEquals(9, faults(textbook, 3, Policy.OPTIMAL), "OPT on the textbook string");
        int[] belady = {1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5};
        Check.assertEquals(9, faults(belady, 3, Policy.FIFO), "FIFO with 3 frames");
        Check.assertEquals(10, faults(belady, 4, Policy.FIFO), "Belady: more memory, more faults");
        int[] loop = new int[100];
        Arrays.setAll(loop, i -> i % 5);
        Check.assertEquals(100, faults(loop, 4, Policy.LRU), "a loop one page too large: LRU always misses");
        Check.assertEquals(5, faults(loop, 5, Policy.LRU), "one more frame, and it always hits");
        Check.assertEquals(List.of(1), PageReplacement.simulate(new int[] {1, 2, 3, 2, 4, 2}, 3, Policy.CLOCK).evicted(),
                "all bits set: the clock takes the first");
        Check.assertEquals(List.of(1, 3), PageReplacement.simulate(new int[] {1, 2, 3, 4, 2, 5}, 3, Policy.CLOCK).evicted(),
                "2 was used since the hand came by, so 3 has to go");
        Check.assertThrows(IllegalArgumentException.class, () -> faults(loop, 0, Policy.LRU), "no frames");
        Check.assertEquals(0, faults(new int[0], 3, Policy.CLOCK), "no accesses");
    }

    private static void replacementRandom() {
        Random random = new Random(41);
        for (int round = 0; round < 3000; round++) {
            int[] accesses = random.ints(random.nextInt(14), 0, 5).toArray();
            int frames = 1 + random.nextInt(4);
            Check.assertEquals(byDefinition(accesses, frames, false), evicted(accesses, frames, Policy.FIFO), "FIFO");
            Check.assertEquals(byDefinition(accesses, frames, true), evicted(accesses, frames, Policy.LRU), "LRU");
            Check.assertEquals(clock(accesses, frames), evicted(accesses, frames, Policy.CLOCK), "CLOCK");
            int fewest = fewestFaults(accesses, 0, frames, new ArrayList<>());
            Check.assertEquals(fewest, faults(accesses, frames, Policy.OPTIMAL), "no choice of victims has fewer faults");
            for (Policy policy : Policy.values()) {
                PageReplacement.Result result = PageReplacement.simulate(accesses, frames, policy);
                Check.assertEquals(Math.max(0, result.faults() - frames), result.evicted().size(), "evictions start when full");
            }
            Check.assertTrue(faults(accesses, frames + 1, Policy.LRU) <= faults(accesses, frames, Policy.LRU),
                    "LRU never gets worse with more memory");
        }
    }

    private static List<Integer> evicted(int[] accesses, int frames, Policy policy) {
        return PageReplacement.simulate(accesses, frames, policy).evicted();
    }

    private static List<Integer> byDefinition(int[] accesses, int frames, boolean lru) {
        List<Integer> memory = new ArrayList<>(); // next victim first
        List<Integer> evicted = new ArrayList<>();
        for (Integer page : accesses) {
            if (!memory.contains(page)) {
                if (memory.size() == frames) {
                    evicted.add(memory.remove(0));
                }
                memory.add(page);
            } else if (lru) {
                memory.remove(page);
                memory.add(page);
            }
        }
        return evicted;
    }

    /** "Second chance": a queue in which a page whose bit is set goes to the back instead of leaving. */
    private static List<Integer> clock(int[] accesses, int frames) {
        List<Integer> queue = new ArrayList<>();
        Map<Integer, Boolean> bit = new HashMap<>();
        List<Integer> evicted = new ArrayList<>();
        for (int page : accesses) {
            if (!queue.contains(page)) {
                if (queue.size() == frames) {
                    while (bit.get(queue.get(0))) {
                        bit.put(queue.get(0), false);
                        queue.add(queue.remove(0));
                    }
                    evicted.add(queue.remove(0));
                }
                queue.add(page);
            }
            bit.put(page, true);
        }
        return evicted;
    }

    private static int fewestFaults(int[] accesses, int time, int frames, List<Integer> memory) {
        if (time == accesses.length) {
            return 0;
        }
        if (memory.contains(accesses[time])) {
            return fewestFaults(accesses, time + 1, frames, memory);
        }
        if (memory.size() < frames) {
            List<Integer> next = new ArrayList<>(memory);
            next.add(accesses[time]);
            return 1 + fewestFaults(accesses, time + 1, frames, next);
        }
        int best = Integer.MAX_VALUE;
        for (int i = 0; i < memory.size(); i++) {
            List<Integer> next = new ArrayList<>(memory);
            next.set(i, accesses[time]);
            best = Math.min(best, 1 + fewestFaults(accesses, time + 1, frames, next));
        }
        return best;
    }

    private static void translation() {
        VirtualMemory memory = new VirtualMemory(2);
        memory.map(0x00403, 0x12345, true);
        Check.assertEquals(0x12345678L, memory.translate(0x00403678, true), "the page changes, the offset stays");
        Check.assertEquals(8192, memory.tableBytes(), "one directory and one table");
        memory.map(0xFFFFF, 0xFFFFF, false);
        Check.assertEquals(0xFFFFFFFFL, memory.translate(-1, false), "the highest address");
        Check.assertEquals(12288, memory.tableBytes(), "a second table for the other end, and none in between");
        Check.assertThrows(VirtualMemory.PageFault.class, () -> memory.translate(-1, true), "read-only");
        Check.assertThrows(VirtualMemory.PageFault.class, () -> memory.translate(0, false), "address 0 is not mapped");
        Check.assertNear(111, VirtualMemory.averageAccessTime(0.95, 1, 100), 1e-9, "95 % hits");
        Check.assertNear(201, VirtualMemory.averageAccessTime(0.5, 1, 100), 1e-9, "50 % hits");

        Random random = new Random(42);
        for (int round = 0; round < 60; round++) {
            int entries = random.nextInt(5);
            VirtualMemory virtual = new VirtualMemory(entries);
            int[] pages = random.ints(8, 0, 1 << 20).toArray();
            Map<Integer, Integer> frames = new HashMap<>();
            Map<Integer, Boolean> writable = new HashMap<>();
            List<Integer> recent = new ArrayList<>(); // what a TLB with LRU must hold, oldest first
            long hits = 0;
            for (int i = 0; i < 400; i++) {
                Integer page = pages[random.nextInt(pages.length)];
                int action = random.nextInt(10);
                if (action == 0) {
                    virtual.unmap(page);
                    frames.remove(page);
                    recent.remove(page);
                } else if (action < 3) {
                    frames.put(page, random.nextInt(1 << 20));
                    writable.put(page, random.nextBoolean());
                    virtual.map(page, frames.get(page), writable.get(page));
                    recent.remove(page);
                } else {
                    int offset = random.nextInt(4096);
                    boolean write = random.nextBoolean();
                    int address = page << 12 | offset;
                    if (frames.containsKey(page)) {
                        hits += recent.remove(page) ? 1 : 0;
                        recent.add(page);
                        if (recent.size() > entries) {
                            recent.remove(0);
                        }
                    }
                    if (!frames.containsKey(page) || write && !writable.get(page)) {
                        Check.assertThrows(VirtualMemory.PageFault.class, () -> virtual.translate(address, write), "page fault");
                    } else {
                        Check.assertEquals((long) frames.get(page) << 12 | offset, virtual.translate(address, write), "translation");
                    }
                }
                Check.assertEquals(hits, virtual.tlbHits(), "hits of a TLB with " + entries + " entries");
            }
        }
    }

    private static void freeList() {
        // Free pieces of 100, 500, 200, 300 and 600: each strategy picks another one for 212.
        for (FreeListAllocator.Fit fit : FreeListAllocator.Fit.values()) {
            FreeListAllocator memory = new FreeListAllocator(1705, fit);
            int[] sizes = {100, 500, 200, 300, 600};
            int[] at = new int[5];
            for (int i = 0; i < 5; i++) {
                at[i] = memory.allocate(sizes[i]).orElseThrow();
                memory.allocate(1).orElseThrow(); // a wall between the pieces
            }
            for (int address : at) {
                memory.free(address);
            }
            int expected = at[switch (fit) {
                case FIRST -> 1;
                case BEST -> 3;
                case WORST -> 4;
            }];
            Check.assertEquals(OptionalInt.of(expected), memory.allocate(212), fit + " fit for 212");
        }
        FreeListAllocator dust = new FreeListAllocator(100, FreeListAllocator.Fit.FIRST);
        for (int i = 0; i < 10; i++) {
            dust.allocate(10);
        }
        for (int i = 0; i < 10; i += 2) {
            dust.free(10 * i);
        }
        Check.assertEquals(50, dust.freeBytes(), "half is free");
        Check.assertTrue(dust.allocate(11).isEmpty(), "but 11 bytes in one piece are not");
        Check.assertNear(0.8, dust.fragmentation(), 1e-9, "fragmentation");
        Check.assertThrows(IllegalArgumentException.class, () -> dust.free(0), "double free");
        Check.assertThrows(IllegalArgumentException.class, () -> dust.free(15), "a pointer into the middle");

        Random random = new Random(43);
        for (int round = 0; round < 300; round++) {
            FreeListAllocator.Fit fit = FreeListAllocator.Fit.values()[round % 3];
            FreeListAllocator memory = new FreeListAllocator(64, fit);
            int[] owner = new int[64]; // the same memory, byte by byte; 0 is free
            Map<Integer, Integer> live = new HashMap<>();
            for (int i = 1; i <= 80; i++) {
                if (random.nextInt(5) < 3) {
                    int length = 1 + random.nextInt(16);
                    int expected = choose(owner, length, fit);
                    OptionalInt address = memory.allocate(length);
                    Check.assertEquals(expected, address.orElse(-1), fit + " fit");
                    if (address.isPresent()) {
                        Arrays.fill(owner, expected, expected + length, i);
                        live.put(expected, length);
                    }
                } else if (!live.isEmpty()) {
                    int address = new ArrayList<>(live.keySet()).get(random.nextInt(live.size()));
                    memory.free(address);
                    Arrays.fill(owner, address, address + live.remove(address), 0);
                }
                memory.checkInvariants();
                Check.assertEquals((int) Arrays.stream(owner).filter(o -> o == 0).count(), memory.freeBytes(), "free bytes");
            }
        }
    }

    private static int choose(int[] owner, int length, FreeListAllocator.Fit fit) {
        int best = -1;
        int bestSize = 0;
        for (int start = 0; start < owner.length; start++) {
            if (owner[start] != 0 || start > 0 && owner[start - 1] == 0) {
                continue;
            }
            int end = start;
            while (end < owner.length && owner[end] == 0) {
                end++;
            }
            int size = end - start;
            boolean better = best == -1 || fit == FreeListAllocator.Fit.BEST && size < bestSize
                    || fit == FreeListAllocator.Fit.WORST && size > bestSize;
            if (size >= length && better) {
                best = start;
                bestSize = size;
            }
        }
        return best;
    }

    private static void buddy() {
        BuddyAllocator small = new BuddyAllocator(6);
        Check.assertEquals(OptionalInt.of(0), small.allocate(33), "33 bytes");
        Check.assertEquals(64, small.sizeAt(0), "take 64: internal fragmentation");
        Check.assertTrue(small.allocate(1).isEmpty(), "nothing is left");
        small.free(0);
        Check.assertThrows(IllegalArgumentException.class, () -> small.free(0), "double free");
        Check.assertTrue(small.allocate(65).isEmpty(), "larger than everything");

        Random random = new Random(44);
        for (int round = 0; round < 300; round++) {
            BuddyAllocator memory = new BuddyAllocator(6);
            boolean[] taken = new boolean[64];
            Map<Integer, Integer> live = new HashMap<>();
            for (int i = 0; i < 80; i++) {
                if (random.nextInt(5) < 3) {
                    int length = 1 + random.nextInt(20);
                    int size = 1;
                    while (size < length) {
                        size *= 2;
                    }
                    boolean possible = false; // is there a free piece of this size at a multiple of its size?
                    for (int start = 0; start < 64; start += size) {
                        possible |= isFree(taken, start, size);
                    }
                    OptionalInt address = memory.allocate(length);
                    Check.assertEquals(possible, address.isPresent(), "room for " + length);
                    if (address.isPresent()) {
                        int at = address.getAsInt();
                        Check.assertTrue(at % size == 0 && isFree(taken, at, size) && memory.sizeAt(at) == size, "a legal piece");
                        Arrays.fill(taken, at, at + size, true);
                        live.put(at, size);
                    }
                } else if (!live.isEmpty()) {
                    int at = new ArrayList<>(live.keySet()).get(random.nextInt(live.size()));
                    memory.free(at);
                    Arrays.fill(taken, at, at + live.remove(at), false);
                }
                int free = 0;
                for (boolean b : taken) {
                    free += b ? 0 : 1;
                }
                Check.assertEquals(free, memory.freeBytes(), "free bytes");
            }
            new ArrayList<>(live.keySet()).forEach(memory::free);
            Check.assertEquals(64, memory.largestFree(), "all buddies joined again");
        }
    }

    private static boolean isFree(boolean[] taken, int start, int size) {
        for (int i = start; i < start + size; i++) {
            if (taken[i]) {
                return false;
            }
        }
        return true;
    }
}
