import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import planner.FreeSlots;
import planner.Slot;

public class Check {
    public static void main(String[] args) {
        Random random = new Random(7);
        for (int round = 0; round < 20_000; round++) {
            int from = random.nextInt(8);
            int to = from + random.nextInt(10);
            int min = 1 + random.nextInt(3);
            List<Slot> busy = new ArrayList<>();
            for (int i = random.nextInt(5); i > 0; i--) {
                int start = random.nextInt(20) - 2;
                busy.add(new Slot(start, start + random.nextInt(5)));
            }
            List<Slot> copy = List.copyOf(busy);
            same(slow(copy, from, to, min), FreeSlots.find(copy, from, to, min), copy + " " + from + ".." + to + " min " + min);
        }
        int low = Integer.MIN_VALUE;
        int high = Integer.MAX_VALUE;
        same(List.of(new Slot(low, high)), FreeSlots.find(List.of(), low, high, 1), "whole range");
        same(List.of(new Slot(low, 0)), FreeSlots.find(List.of(new Slot(0, 1)), low, high, high), "one part is a minute too short");
        fails(IllegalArgumentException.class, () -> FreeSlots.find(List.of(), 5, 4, 1));
        fails(IllegalArgumentException.class, () -> FreeSlots.find(List.of(), 0, 4, 0));
        fails(NullPointerException.class, () -> FreeSlots.find(null, 0, 4, 1));
        fails(UnsupportedOperationException.class, () -> FreeSlots.find(List.of(), 0, 4, 1).clear());
        System.out.println("contract holds");
    }

    /** Marks every minute, then collects the free runs. */
    private static List<Slot> slow(List<Slot> busy, int from, int to, int min) {
        List<Slot> free = new ArrayList<>();
        int start = from;
        for (int t = from; t <= to; t++) {
            int now = t;
            if (t == to || busy.stream().anyMatch(slot -> slot.start() <= now && now < slot.end())) {
                if (t - start >= min) {
                    free.add(new Slot(start, t));
                }
                start = t + 1;
            }
        }
        return free;
    }

    private static void same(Object expected, Object actual, String input) {
        if (!expected.equals(actual)) {
            throw new AssertionError(input + ": expected " + expected + " but got " + actual);
        }
    }

    private static void fails(Class<? extends Exception> type, Runnable call) {
        try {
            call.run();
        } catch (Exception e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName());
    }
}
