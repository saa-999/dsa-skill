package dsa.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * A* (Hart, Nilsson and Raphael, 1968): Dijkstra that looks first where the goal seems to be.
 *
 * <p>The queue is ordered by cost so far + estimate of the cost still to come. The answer is optimal when the estimate
 * is <b>admissible</b>: never more than the true remaining cost. An estimate of 0 turns A* into Dijkstra. An estimate
 * that is too high makes it faster and sometimes wrong, without any warning.
 */
public final class AStar {

    private AStar() { }

    /** A cheapest route, both ends included. {@code expanded} is how many states were taken from the queue. */
    public record Route<S>(List<S> states, double cost, int expanded) {
        public Route {
            states = List.copyOf(states);
        }
    }

    /**
     * @param estimate  admissible lower bound of the cost from a state to the nearest goal
     * @param maxStates how many different states may be discovered; the graph may be endless, so there is no default
     * @return empty if no goal can be reached
     * @throws IllegalStateException if the limit is reached first: "not found" would be a lie
     */
    public static <S> Optional<Route<S>> search(ImplicitGraph<S> graph, S start, Predicate<S> isGoal,
                                                ToDoubleFunction<S> estimate, int maxStates) {
        record Entry<S>(S state, double cost, double priority) { }
        Map<S, Double> best = new HashMap<>();
        Map<S, S> parent = new HashMap<>();
        PriorityQueue<Entry<S>> open = new PriorityQueue<>(Comparator.comparingDouble(Entry::priority));
        best.put(start, 0.0);
        open.add(new Entry<>(start, 0, checked(estimate.applyAsDouble(start))));
        int expanded = 0;
        while (!open.isEmpty()) {
            Entry<S> current = open.poll();
            if (current.cost() > best.get(current.state())) {
                continue; // stale entry: a cheaper way to this state was found later
            }
            expanded++;
            if (isGoal.test(current.state())) { // tested when polled, not when found: only now is the cost final
                return Optional.of(new Route<>(path(parent, current.state()), current.cost(), expanded));
            }
            for (ImplicitGraph.Move<S> move : graph.movesFrom(current.state())) {
                double cost = current.cost() + move.cost();
                Double known = best.get(move.to());
                if (known != null && known <= cost) {
                    continue;
                }
                if (known == null && best.size() >= maxStates) {
                    throw new IllegalStateException("gave up after " + maxStates + " states");
                }
                best.put(move.to(), cost); // may reopen a state, so an admissible estimate need not be consistent
                parent.put(move.to(), current.state());
                open.add(new Entry<>(move.to(), cost, cost + checked(estimate.applyAsDouble(move.to()))));
            }
        }
        return Optional.empty();
    }

    private static double checked(double estimate) {
        if (Double.isNaN(estimate)) {
            throw new IllegalArgumentException("the estimate is not a number"); // NaN would scramble the queue
        }
        return estimate;
    }

    private static <S> List<S> path(Map<S, S> parent, S goal) {
        List<S> states = new ArrayList<>();
        for (S s = goal; s != null; s = parent.get(s)) {
            states.add(s);
        }
        Collections.reverse(states);
        return states;
    }
}
