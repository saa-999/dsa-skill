package dsa.ideas;

/**
 * Code to clean up, kept on purpose. It gives the right total for every valid order, and still nobody wants to change it.
 * {@link CheckoutAfter} has the same rules; {@code references/design/clean-code.md} walks from one to the other.
 */
public final class CheckoutBefore {

    private CheckoutBefore() { }

    /** Calculates. t: 0, 1, 2. Returns -1 on error. */
    public static long calc(long[] p, int[] q, int t, boolean x, String c) {
        long r = 0;
        if (p != null && q != null && p.length == q.length && p.length > 0) {
            for (int i = 0; i < p.length; i++) {
                if (p[i] >= 0 && q[i] > 0) {
                    r += p[i] * q[i];
                } else {
                    return -1;
                }
            }
            long s = r;
            if (t == 1) {
                r = r - r * 5 / 100;
            } else {
                if (t == 2) {
                    r = r - r * 20 / 100;
                }
            }
            if (c != null) {
                if (c.equals("TEN")) {
                    if (s >= 5000) {
                        if (t != 2) {
                            r = r - r * 10 / 100;
                        }
                    }
                }
            }
            if (x) {
                r += 1500;
            } else {
                if (r < 10000) {
                    if (c == null || !c.equals("SHIP")) {
                        r += 500;
                    }
                }
            }
            return r;
        } else {
            return -1;
        }
    }

    /** The bug that the -1 was waiting for: a broken order silently makes the day one cent poorer. */
    public static long dayTotal(java.util.List<long[]> prices, java.util.List<int[]> quantities) {
        long total = 0;
        for (int i = 0; i < prices.size(); i++) {
            total += calc(prices.get(i), quantities.get(i), 0, false, null);
        }
        return total;
    }
}
