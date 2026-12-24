package dsa.ideas;

import java.util.List;

/**
 * The same rules as {@link CheckoutBefore}, one after the other, as the shop would say them. All amounts are whole cents.
 *
 * <p>A wrong order cannot be created, so no price has to double as an error code.
 */
public final class CheckoutAfter {

    private static final long TEN_PERCENT_COUPON_MINIMUM = 50_00;
    private static final long FREE_SHIPPING_MINIMUM = 100_00;
    private static final long STANDARD_SHIPPING = 5_00;
    private static final long EXPRESS_SHIPPING = 15_00;

    private CheckoutAfter() { }

    public enum Customer {
        REGULAR(0), MEMBER(5), EMPLOYEE(20);

        private final int discountPercent;

        Customer(int discountPercent) { this.discountPercent = discountPercent; }
    }

    public enum Coupon { NONE, TEN_PERCENT, FREE_SHIPPING }

    public enum Shipping { STANDARD, EXPRESS }

    public record Line(long unitPrice, int quantity) {
        public Line {
            if (unitPrice < 0 || quantity < 1) {
                throw new IllegalArgumentException("a line needs a price of 0 or more and a quantity of at least 1");
            }
        }

        long price() { return Math.multiplyExact(unitPrice, quantity); }
    }

    public record Order(List<Line> lines, Customer customer, Shipping shipping, Coupon coupon) {
        public Order {
            lines = List.copyOf(lines);
            if (lines.isEmpty() || customer == null || shipping == null || coupon == null) {
                throw new IllegalArgumentException("an order needs at least one line, a customer, a shipping method and a coupon");
            }
        }
    }

    public static long total(Order order) {
        long goods = priceOfGoods(order);
        return goods + priceOfShipping(order, goods);
    }

    private static long priceOfGoods(Order order) {
        long subtotal = order.lines().stream().mapToLong(Line::price).reduce(0, Math::addExact);
        long goods = minusPercent(subtotal, order.customer().discountPercent);
        boolean couponCounts = order.coupon() == Coupon.TEN_PERCENT
                && subtotal >= TEN_PERCENT_COUPON_MINIMUM
                && order.customer() != Customer.EMPLOYEE; // employees already have the larger discount
        return couponCounts ? minusPercent(goods, 10) : goods;
    }

    private static long priceOfShipping(Order order, long goods) {
        if (order.shipping() == Shipping.EXPRESS) {
            return EXPRESS_SHIPPING; // never free
        }
        boolean free = goods >= FREE_SHIPPING_MINIMUM || order.coupon() == Coupon.FREE_SHIPPING;
        return free ? 0 : STANDARD_SHIPPING;
    }

    /** The discount is rounded down to whole cents, in favour of the shop. */
    private static long minusPercent(long amount, int percent) {
        return amount - Math.multiplyExact(amount, percent) / 100;
    }
}
