package dsa.os;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How an address in a program becomes a place in memory: 32-bit addresses, pages of 4 KB, a page table with two levels, and
 * a TLB, the small cache that makes it bearable.
 *
 * <pre>
 * address:   | 10 bits: directory | 10 bits: table | 12 bits: offset inside the page |
 * </pre>
 *
 * A flat table would need 2²⁰ entries of 4 bytes, 4 MB for every process. Here a table exists only for the 4 MB areas that are
 * used. The price is two memory accesses for each translation, and the TLB avoids them when a page is used again.
 */
public final class VirtualMemory {

    public static final int PAGE_BITS = 12;
    private static final int TABLE_BITS = 10;
    private static final int PRESENT = 1;
    private static final int WRITABLE = 2;

    /** The hardware found no usable entry and calls the operating system. */
    public static final class PageFault extends RuntimeException {
        private static final long serialVersionUID = 1L;

        PageFault(String reason, int address) {
            super(reason + " at 0x" + Integer.toHexString(address), null, false, false);
        }
    }

    private final int[][] directory = new int[1 << TABLE_BITS][]; // an entry is frame << 2 | flags
    private final Map<Integer, Integer> tlb;                      // page number -> entry, least recently used first
    private int tables;
    private long hits;
    private long misses;

    public VirtualMemory(int tlbEntries) {
        if (tlbEntries < 0) {
            throw new IllegalArgumentException("the TLB cannot have a negative size");
        }
        tlb = new LinkedHashMap<>(16, 0.75f, true) {
            private static final long serialVersionUID = 1L;

            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) { return size() > tlbEntries; }
        };
    }

    /** Lets a page point to a frame, or changes where it points and whether it may be written. */
    public void map(int page, int frame, boolean writable) {
        checkPage(page);
        checkPage(frame);
        int[] table = directory[page >> TABLE_BITS];
        if (table == null) {
            table = directory[page >> TABLE_BITS] = new int[1 << TABLE_BITS];
            tables++;
        }
        table[page & (1 << TABLE_BITS) - 1] = frame << 2 | (writable ? WRITABLE : 0) | PRESENT;
        tlb.remove(page); // forget the old translation, or the program keeps writing to a frame it no longer owns
    }

    public void unmap(int page) {
        checkPage(page);
        int[] table = directory[page >> TABLE_BITS];
        if (table != null) {
            table[page & (1 << TABLE_BITS) - 1] = 0;
        }
        tlb.remove(page);
    }

    /**
     * @param address all 32 bits count, so an address above 2³¹ is a negative int
     * @return the physical address
     * @throws PageFault if the page is not mapped, or is written to and read-only
     */
    public long translate(int address, boolean write) {
        int page = address >>> PAGE_BITS;
        Integer entry = tlb.get(page);
        if (entry != null) {
            hits++;
        } else {
            misses++;
            int[] table = directory[page >> TABLE_BITS];
            entry = table == null ? 0 : table[page & (1 << TABLE_BITS) - 1];
            if ((entry & PRESENT) == 0) {
                throw new PageFault("not mapped", address);
            }
            tlb.put(page, entry);
        }
        if (write && (entry & WRITABLE) == 0) {
            throw new PageFault("read-only", address); // also how copy-on-write notices the first write
        }
        return (long) (entry >>> 2) << PAGE_BITS | address & (1 << PAGE_BITS) - 1;
    }

    public long tlbHits() { return hits; }

    public long tlbMisses() { return misses; }

    /** Size of the directory and of all second-level tables, with 4 bytes for each entry. */
    public int tableBytes() { return (1 + tables) * (4 << TABLE_BITS); }

    /** Average time of one access. With 1 ns for the TLB and 100 ns for memory: 111 ns at 95 % hits, 201 ns at 50 %. */
    public static double averageAccessTime(double hitRate, double tlbTime, double memoryTime) {
        return tlbTime + memoryTime + (1 - hitRate) * 2 * memoryTime;
    }

    private static void checkPage(int number) {
        if (number < 0 || number >= 1 << 32 - PAGE_BITS) {
            throw new IllegalArgumentException("page and frame numbers have 20 bits: " + number);
        }
    }
}
