package dsa.ideas;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Finds the small reason inside a large failing input. Ten thousand lines crash the parser; which two are to blame?
 *
 * <p>A simple form of delta debugging (Zeller, 1999): cut out half, then quarters, and so on, and keep every cut after which the
 * input still fails. It treats debugging as a search, with "does it still fail?" as the only question.
 */
public final class SmallestFailure {

    private SmallestFailure() { }

    /**
     * @param fails must answer the same each time for the same input. If a crash counts as failing, check that it is the
     *              <b>same</b> crash, or the search may walk over to a different bug.
     * @return a part of the input, in order, that fails, and no longer does if any single element is removed. A smaller one
     *         may exist elsewhere in the input.
     */
    public static <T> List<T> of(List<T> input, Predicate<List<T>> fails) {
        if (!fails.test(List.copyOf(input))) {
            throw new IllegalArgumentException("the full input does not fail, so there is nothing to look for");
        }
        List<T> current = new ArrayList<>(input);
        int chunk = Math.max(1, current.size() / 2);
        while (true) {
            boolean removed = false;
            for (int start = 0; start < current.size();) {
                List<T> rest = new ArrayList<>(current.subList(0, start));
                rest.addAll(current.subList(Math.min(current.size(), start + chunk), current.size()));
                if (fails.test(List.copyOf(rest))) {
                    current = rest; // what follows has moved to start, so stay here
                    removed = true;
                } else {
                    start += chunk;
                }
            }
            if (chunk > 1) {
                chunk /= 2;
            } else if (!removed) {
                return List.copyOf(current);
            }
        }
    }
}
