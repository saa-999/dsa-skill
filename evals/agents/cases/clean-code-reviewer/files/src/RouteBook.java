package delivery;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class RouteBook {
    public enum Shift { DAY, NIGHT }

    private final Map<RouteKey, String> drivers = new HashMap<>();
    private Shift shift = Shift.DAY;

    public void assign(String depot, String district, String driver) {
        drivers.put(new RouteKey(depot, district), driver);
    }

    public Optional<String> driverFor(String depot, String district) {
        return Optional.ofNullable(drivers.get(new RouteKey(depot, district)));
    }

    public void changeShift(Shift next) {
        if (next == shift) {
            return;
        }
        shift = next;
        drivers.clear();
    }
}
