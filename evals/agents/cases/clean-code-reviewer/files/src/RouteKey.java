package delivery;

public final class RouteKey {
    private final String depot;
    private final String district;

    public RouteKey(String depot, String district) {
        this.depot = depot;
        this.district = district;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RouteKey key
                && depot.equals(key.depot)
                && district.equals(key.district);
    }

    @Override
    public String toString() {
        return depot + "/" + district;
    }
}
