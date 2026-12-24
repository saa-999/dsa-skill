package planner;

/** A half-open range of time: start is included, end is not. */
public record Slot(int start, int end) {
    public Slot {
        if (start > end) {
            throw new IllegalArgumentException("start " + start + " is after end " + end);
        }
    }
}
