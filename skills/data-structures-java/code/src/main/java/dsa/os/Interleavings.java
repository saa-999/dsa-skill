package dsa.os;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Runs small threads in <b>every</b> possible order, instead of hoping that a stress test hits the bad one.
 *
 * <p>A state is the shared data plus the position of each thread. States are the vertices of a graph and single steps its
 * edges, so a breadth-first search visits all of them and finds the <b>shortest</b> way into trouble. This is what a model
 * checker does. The number of states grows exponentially with the threads: keep examples small, two or three threads often
 * show the bug.
 *
 * <p>One step is atomic here, so what you put into a step is a claim about the hardware. {@code count++} is two steps, a
 * read and a write. Steps take effect in program order (sequential consistency); real processors and compilers promise less
 * unless you use {@code volatile}, locks or atomics.
 */
public final class Interleavings {

    private Interleavings() { }

    /**
     * One atomic step.
     *
     * @param ready  the thread waits here until this holds
     * @param effect returns the new shared state and must not change the old one
     */
    public record Step<S>(String name, Predicate<S> ready, UnaryOperator<S> effect) { }

    public static <S> Step<S> step(String name, UnaryOperator<S> effect) { return new Step<>(name, s -> true, effect); }

    /** A step that waits, such as taking a lock: checking and taking are one step, with nothing in between. */
    public static <S> Step<S> waitUntil(String name, Predicate<S> ready, UnaryOperator<S> effect) {
        return new Step<>(name, ready, effect);
    }

    /**
     * @param finals    every shared state in which all threads can end
     * @param deadlock  shortest run after which somebody is not finished and nobody can move
     * @param violation shortest run after which the invariant is false
     * @param states    how many states exist
     */
    public record Report<S>(Set<S> finals, Optional<List<String>> deadlock, Optional<List<String>> violation, int states) { }

    private record State<S>(S shared, List<Integer> positions) { }

    private record Arrival<S>(State<S> from, String step) { }

    /**
     * @param initial   shared state; it needs {@code equals} and {@code hashCode} and must not change, like a record
     * @param threads   the steps of each thread, in order
     * @param invariant must hold in every state
     * @throws IllegalStateException if there are more than maxStates states: an unfinished search proves nothing
     */
    public static <S> Report<S> explore(S initial, List<List<Step<S>>> threads, Predicate<S> invariant, int maxStates) {
        State<S> start = new State<>(initial, Collections.nCopies(threads.size(), 0));
        Map<State<S>, Arrival<S>> seen = new HashMap<>();
        Deque<State<S>> queue = new ArrayDeque<>();
        seen.put(start, new Arrival<>(null, ""));
        queue.add(start);
        Set<S> finals = new LinkedHashSet<>();
        Optional<List<String>> deadlock = Optional.empty();
        Optional<List<String>> violation = Optional.empty();
        while (!queue.isEmpty()) {
            State<S> state = queue.poll();
            if (violation.isEmpty() && !invariant.test(state.shared())) {
                violation = Optional.of(run(seen, state));
            }
            boolean finished = true;
            boolean moved = false;
            for (int t = 0; t < threads.size(); t++) {
                int position = state.positions().get(t);
                if (position == threads.get(t).size()) {
                    continue;
                }
                finished = false;
                Step<S> step = threads.get(t).get(position);
                if (!step.ready().test(state.shared())) {
                    continue;
                }
                moved = true;
                List<Integer> positions = new ArrayList<>(state.positions());
                positions.set(t, position + 1);
                State<S> next = new State<>(step.effect().apply(state.shared()), positions);
                if (!seen.containsKey(next)) {
                    if (seen.size() >= maxStates) {
                        throw new IllegalStateException("more than " + maxStates + " states");
                    }
                    seen.put(next, new Arrival<>(state, "T" + t + ": " + step.name()));
                    queue.add(next);
                }
            }
            if (finished) {
                finals.add(state.shared());
            } else if (!moved && deadlock.isEmpty()) {
                deadlock = Optional.of(run(seen, state));
            }
        }
        return new Report<>(finals, deadlock, violation, seen.size());
    }

    private static <S> List<String> run(Map<State<S>, Arrival<S>> seen, State<S> end) {
        List<String> steps = new ArrayList<>();
        for (Arrival<S> a = seen.get(end); a.from() != null; a = seen.get(a.from())) {
            steps.add(a.step());
        }
        Collections.reverse(steps);
        return steps;
    }
}
