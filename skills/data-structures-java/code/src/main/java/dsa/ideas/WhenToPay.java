package dsa.ideas;

/**
 * One question, three representations: "change a value" and "what is the sum of a range?". No representation makes the work
 * disappear; each decides <b>when</b> it is done. {@link #touched()} counts the cells read or written, so that you can see it.
 *
 * <pre>
 *              set          sum          when it is paid
 * plain        1            the range    at the question
 * prefix sums  up to n      2            at the change
 * Fenwick      about log n  about log n  half here, half there
 * </pre>
 */
public abstract class WhenToPay {

    protected final int size;
    private long touched;

    private WhenToPay(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("size must be positive");
        }
        this.size = size;
    }

    public final void set(int index, long value) {
        java.util.Objects.checkIndex(index, size);
        write(index, value);
    }

    /** Sum of the values from start up to, not including, end. */
    public final long sum(int start, int end) {
        java.util.Objects.checkFromToIndex(start, end, size);
        return read(start, end);
    }

    /** Cells read or written so far. */
    public final long touched() { return touched; }

    protected abstract void write(int index, long value);

    protected abstract long read(int start, int end);

    protected final void touch() { touched++; }

    /** Pays when somebody asks. */
    public static WhenToPay plain(int size) {
        return new WhenToPay(size) {
            private final long[] values = new long[size];

            @Override
            protected void write(int index, long value) {
                touch();
                values[index] = value;
            }

            @Override
            protected long read(int start, int end) {
                long sum = 0;
                for (int i = start; i < end; i++) {
                    touch();
                    sum += values[i];
                }
                return sum;
            }
        };
    }

    /** Pays when somebody changes something. Invariant: before[i] is the sum of the first i values. */
    public static WhenToPay prefixSums(int size) {
        return new WhenToPay(size) {
            private final long[] before = new long[size + 1];

            @Override
            protected void write(int index, long value) {
                long change = value - (before[index + 1] - before[index]);
                for (int i = index + 1; i <= size; i++) {
                    touch();
                    before[i] += change;
                }
            }

            @Override
            protected long read(int start, int end) {
                touch();
                touch();
                return before[end] - before[start];
            }
        };
    }

    /** Splits the bill. Invariant: tree[i] is the sum of the (i & -i) values that end at i, counted from 1. */
    public static WhenToPay fenwick(int size) {
        return new WhenToPay(size) {
            private final long[] tree = new long[size + 1];

            @Override
            protected void write(int index, long value) {
                long change = value - (first(index + 1) - first(index));
                for (int i = index + 1; i <= size; i += i & -i) {
                    touch();
                    tree[i] += change;
                }
            }

            @Override
            protected long read(int start, int end) { return first(end) - first(start); }

            private long first(int count) {
                long sum = 0;
                for (int i = count; i > 0; i -= i & -i) {
                    touch();
                    sum += tree[i];
                }
                return sum;
            }
        };
    }
}
