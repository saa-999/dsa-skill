package dsa.ideas;

import dsa.ideas.CheckoutAfter.Coupon;
import dsa.ideas.CheckoutAfter.Customer;
import dsa.ideas.CheckoutAfter.Line;
import dsa.ideas.CheckoutAfter.Order;
import dsa.ideas.CheckoutAfter.Shipping;
import dsa.tests.Check;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/** The examples behind the chapters on structure, engineering and clean code. */
public final class IdeasTests {

    private IdeasTests() { }

    public static void run() {
        whenToPay();
        smallestFailure();
        checkout();
    }

    private static void whenToPay() {
        Random random = new Random(61);
        for (int size = 1; size <= 40; size++) {
            long[] values = new long[size];
            List<WhenToPay> all = List.of(WhenToPay.plain(size), WhenToPay.prefixSums(size), WhenToPay.fenwick(size));
            for (int i = 0; i < 100; i++) {
                int index = random.nextInt(size);
                values[index] = random.nextInt(2001) - 1000;
                int start = random.nextInt(size + 1);
                int end = start + random.nextInt(size - start + 1);
                long expected = java.util.Arrays.stream(values, start, end).sum();
                for (WhenToPay structure : all) {
                    structure.set(index, values[index]);
                    Check.assertEquals(expected, structure.sum(start, end), "the same answer from each representation");
                }
            }
        }
        // the worst case for 1024 values, as printed in the chapter
        long[][] expected = {{1, 1024}, {1024, 2}, {21, 10}};
        int i = 0;
        for (WhenToPay structure : List.of(WhenToPay.plain(1024), WhenToPay.prefixSums(1024), WhenToPay.fenwick(1024))) {
            long set = 0;
            long sum = 0;
            for (int at = 0; at < 1024; at++) {
                long before = structure.touched();
                structure.set(at, 1);
                set = Math.max(set, structure.touched() - before);
                before = structure.touched();
                structure.sum(0, at + 1);
                sum = Math.max(sum, structure.touched() - before);
            }
            Check.assertEquals(expected[i][0], set, "cells for a change, structure " + i);
            Check.assertEquals(expected[i][1], sum, "cells for a sum from the start, structure " + i);
            i++;
        }
        Check.assertThrows(IndexOutOfBoundsException.class, () -> WhenToPay.fenwick(4).sum(2, 5), "outside");
        Check.assertThrows(IllegalArgumentException.class, () -> WhenToPay.plain(0), "empty");
    }

    private static void smallestFailure() {
        List<Integer> large = IntStream.range(0, 10_000).boxed().toList();
        int[] tries = {0};
        Check.assertEquals(List.of(1234, 8765), SmallestFailure.of(large, part -> {
            tries[0]++;
            return part.contains(1234) && part.contains(8765);
        }), "two lines out of ten thousand");
        Check.assertTrue(tries[0] < 100, "with few tries: " + tries[0]);
        Check.assertEquals(List.of(), SmallestFailure.of(large, part -> true), "it fails without any input");
        Check.assertThrows(IllegalArgumentException.class, () -> SmallestFailure.of(large, part -> false), "it does not fail");
        Random random = new Random(62);
        for (int round = 0; round < 2000; round++) {
            List<Integer> input = random.ints(1 + random.nextInt(12), 0, 5).boxed().toList();
            long seed = random.nextLong();
            int limit = 1 + random.nextInt(input.stream().mapToInt(x -> x).sum() + 1);
            java.util.function.Predicate<List<Integer>> fails =
                    part -> part.stream().mapToInt(x -> x).sum() >= limit;
            if (round % 2 == 0) { // failures without any pattern: cutting one place can make an earlier cut possible
                fails = part -> part.equals(input) || new Random(seed ^ part.hashCode() * 0x9E3779B97F4A7C15L).nextInt(3) == 0;
            }
            if (!fails.test(input)) {
                continue;
            }
            List<Integer> found = SmallestFailure.of(input, fails);
            Check.assertTrue(fails.test(found), "the result fails");
            int at = 0;
            for (Integer x : input) {
                at += at < found.size() && found.get(at).equals(x) ? 1 : 0;
            }
            Check.assertEquals(found.size(), at, "it is a part of the input, in order");
            for (int i = 0; i < found.size(); i++) {
                List<Integer> less = new ArrayList<>(found);
                less.remove(i);
                Check.assertFalse(fails.test(less), "and nothing can be left out");
            }
        }
    }

    /** Characterization: whatever the old code answers for a valid order, the new code has to answer too. */
    private static void checkout() {
        long[] prices = {0, 1, 99, 499, 2499, 2500, 4999, 5000, 5263, 9999, 10_000, 10_526, 10_527, 11_111, 11_695, 11_696, 12_499, 12_500, 33_333};
        String[] codes = {null, "TEN", "SHIP"};
        for (long first : prices) {
            for (long second : prices) {
                for (int quantity = 1; quantity <= 3; quantity++) {
                    for (Customer customer : Customer.values()) {
                        for (Coupon coupon : Coupon.values()) {
                            for (Shipping shipping : Shipping.values()) {
                                Order order = new Order(List.of(new Line(first, quantity), new Line(second, 1)), customer, shipping, coupon);
                                Check.assertEquals(CheckoutBefore.calc(new long[] {first, second}, new int[] {quantity, 1},
                                        customer.ordinal(), shipping == Shipping.EXPRESS, codes[coupon.ordinal()]),
                                        CheckoutAfter.total(order), "same total for " + order);
                            }
                        }
                    }
                }
            }
        }
        // the rules, one by one, with numbers worked out by hand
        Check.assertEquals(25_00L, total(20_00, Customer.REGULAR, Shipping.STANDARD, Coupon.NONE), "20.00 and 5.00 shipping");
        Check.assertEquals(100_00L, total(100_00, Customer.REGULAR, Shipping.STANDARD, Coupon.NONE), "free shipping from 100.00");
        Check.assertEquals(100_00L, total(100_00, Customer.MEMBER, Shipping.STANDARD, Coupon.NONE), "95.00 after the discount, so 5.00 shipping");
        Check.assertEquals(47_75L, total(50_00, Customer.MEMBER, Shipping.STANDARD, Coupon.TEN_PERCENT), "50.00 to 47.50 to 42.75, and 5.00");
        Check.assertEquals(45_00L, total(50_00, Customer.EMPLOYEE, Shipping.STANDARD, Coupon.TEN_PERCENT), "no coupon for employees");
        Check.assertEquals(115_00L, total(100_00, Customer.REGULAR, Shipping.EXPRESS, Coupon.FREE_SHIPPING), "express is never free");

        Check.assertEquals(-1L, CheckoutBefore.calc(new long[] {100}, new int[] {0}, 0, false, null), "an error that looks like a price");
        Check.assertEquals(1499L, CheckoutBefore.dayTotal(List.of(new long[] {1000}, new long[] {100}),
                List.of(new int[] {1}, new int[] {0})), "and a caller that added it up: 15.00 became 14.99");
        Check.assertThrows(IllegalArgumentException.class, () -> new Line(100, 0), "now the wrong line cannot exist");
        Check.assertThrows(IllegalArgumentException.class, () -> new Line(-1, 1), "nor a negative price");
        Check.assertThrows(IllegalArgumentException.class,
                () -> new Order(List.of(), Customer.REGULAR, Shipping.STANDARD, Coupon.NONE), "nor an empty order");
        Check.assertThrows(ArithmeticException.class,
                () -> total(Long.MAX_VALUE, Customer.EMPLOYEE, Shipping.STANDARD, Coupon.NONE), "nor a total that overflowed");
    }

    private static long total(long price, Customer customer, Shipping shipping, Coupon coupon) {
        return CheckoutAfter.total(new Order(List.of(new Line(price, 1)), customer, shipping, coupon));
    }
}
