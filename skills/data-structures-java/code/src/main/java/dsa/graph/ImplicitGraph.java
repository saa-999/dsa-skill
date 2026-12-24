package dsa.graph;

/**
 * A graph that is computed instead of stored: give a state, get the moves that leave it. Boards, puzzles, grids and
 * "place plus what is left" problems have far more states than fit in memory, and a search visits only some of them.
 *
 * @param <S> the vertex: everything the next move depends on. It needs correct {@code equals} and {@code hashCode}
 *            and must not change; a record does both.
 */
@FunctionalInterface
public interface ImplicitGraph<S> {

    /** One edge. The cost must not be negative. */
    record Move<S>(S to, double cost) {
        public Move {
            if (!(cost >= 0) || Double.isInfinite(cost)) { // written this way, NaN is refused too
                throw new IllegalArgumentException("cost must be finite and not negative: " + cost);
            }
        }
    }

    Iterable<Move<S>> movesFrom(S state);
}
