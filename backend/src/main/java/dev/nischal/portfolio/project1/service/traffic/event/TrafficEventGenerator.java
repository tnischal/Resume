package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;

import java.util.random.RandomGenerator;

/**
 * One kind of thing that can happen in the shop (a purchase, a delivery, a return...).
 * The simulator picks an applicable generator at random by weight; adding a new kind of
 * traffic is adding a class.
 */
public interface TrafficEventGenerator {

    /** Relative likelihood compared with other applicable generators. */
    int weight();

    /** Whether the shop currently has something this generator can act on. */
    boolean applicable(StoreSnapshot store, int maxOrders);

    /** Makes the change through the DAOs/services and publishes the event(s) to the feed. */
    void generate(StoreSnapshot store, RandomGenerator random);

    static <T> T pick(java.util.List<T> list, RandomGenerator random) {
        return list.get(random.nextInt(list.size()));
    }
}
