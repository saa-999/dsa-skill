package dsa.os;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * A disk that is honest about what real ones do: a write goes into a cache, and only {@link #flush} makes it safe. When the
 * power fails, <b>any part</b> of the writes since the last flush survives, in any order. A single block is written completely
 * or not at all.
 */
public final class CrashingDisk {

    /** The power failed. Everything in memory is gone. */
    public static final class PowerFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;

        PowerFailure() { super("power failure", null, false, false); }
    }

    private final int blockSize;
    private final byte[][] safe;
    private final Map<Integer, byte[]> cache = new LinkedHashMap<>();
    private long operationsLeft = Long.MAX_VALUE;
    private long operations;

    public CrashingDisk(int blocks, int blockSize) {
        this.blockSize = blockSize;
        this.safe = new byte[blocks][blockSize];
    }

    public int blocks() { return safe.length; }

    public int blockSize() { return blockSize; }

    /** Writes and flushes so far. */
    public long operations() { return operations; }

    public byte[] read(int block) {
        byte[] cached = cache.get(block);
        return (cached != null ? cached : safe[block]).clone();
    }

    public void write(int block, byte[] data) {
        if (data.length != blockSize) {
            throw new IllegalArgumentException("a write is exactly one block");
        }
        java.util.Objects.checkIndex(block, safe.length);
        spend();
        cache.put(block, data.clone());
    }

    public void flush() {
        spend();
        cache.forEach((block, data) -> safe[block] = data);
        cache.clear();
    }

    /** Lets the power fail instead of performing the write or flush after this many more. */
    public void failAfter(long moreOperations) { operationsLeft = moreOperations; }

    /** Power is back: each write that was only cached has survived or not, by the toss of a coin. */
    public void restart(Random coin) {
        cache.forEach((block, data) -> {
            if (coin.nextBoolean()) {
                safe[block] = data;
            }
        });
        cache.clear();
        operationsLeft = Long.MAX_VALUE;
    }

    private void spend() {
        if (operationsLeft == 0) {
            throw new PowerFailure();
        }
        operationsLeft--;
        operations++;
    }
}
