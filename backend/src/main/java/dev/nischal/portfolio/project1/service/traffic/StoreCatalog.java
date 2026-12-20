package dev.nischal.portfolio.project1.service.traffic;

import java.util.List;

/** What live shoppers buy, where parcels travel, and why things come back. */
public final class StoreCatalog {
    private StoreCatalog() { }

    public record Product(String name, String price) { }

    public static final List<Product> PRODUCTS = List.of(
            new Product("Wireless earbuds", "59.99"), new Product("Yoga mat", "29.50"),
            new Product("Mechanical keyboard", "119.00"), new Product("Air fryer", "89.99"),
            new Product("Hiking backpack", "74.00"), new Product("Desk lamp", "34.99"),
            new Product("Cast iron skillet", "42.00"), new Product("Bluetooth speaker", "65.00"),
            new Product("Running jacket", "98.00"), new Product("Smart plug (2-pack)", "24.99"),
            new Product("Office chair", "219.00"), new Product("Water bottle", "18.00"),
            new Product("Gaming mouse", "49.99"), new Product("Kids' sneakers", "39.99"),
            new Product("Robot vacuum", "249.00"), new Product("Electric kettle", "36.00"));

    public static final List<String> HUBS = List.of("Dallas, TX hub", "Memphis, TN hub", "Louisville, KY hub",
            "Ontario, CA hub", "Chicago, IL hub", "Atlanta, GA hub");

    public static final List<String> CARRIERS = List.of("UPS", "FedEx", "USPS");

    public static final List<String> RETURN_REASONS = List.of("Didn't fit", "Changed my mind", "Not as described",
            "Arrived late", "Defective (carrier-confirmed)", "Ordered by mistake");

    public static final String RETURNS_WAREHOUSE = "Returns warehouse, Fort Worth TX";
}
