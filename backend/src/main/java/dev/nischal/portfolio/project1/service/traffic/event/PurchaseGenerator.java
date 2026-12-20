package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.common.util.Money;
import dev.nischal.portfolio.project1.dao.OrderDao;
import dev.nischal.portfolio.project1.dao.PaymentDao;
import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.enums.OrderStatus;
import dev.nischal.portfolio.project1.entity.enums.PaymentStatus;
import dev.nischal.portfolio.project1.service.store.OrderLifecycleService;
import dev.nischal.portfolio.project1.service.traffic.StoreCatalog;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.StoreSnapshot;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.random.RandomGenerator;

import static dev.nischal.portfolio.project1.service.traffic.event.TrafficEventGenerator.pick;

/** A shopper buys something; the card is captured (or, sometimes, declined and the order cancelled). */
@Component
class PurchaseGenerator implements TrafficEventGenerator {

    static final String ACTOR = "traffic-sim";
    private static final int DECLINE_PERCENT = 7;
    private static final int DOUBLE_QTY_PERCENT = 20;

    private final OrderLifecycleService store;
    private final OrderDao orders;
    private final PaymentDao payments;
    private final TrafficEventLog feed;

    PurchaseGenerator(OrderLifecycleService store, OrderDao orders, PaymentDao payments, TrafficEventLog feed) {
        this.store = store;
        this.orders = orders;
        this.payments = payments;
        this.feed = feed;
    }

    @Override
    public int weight() {
        return 6;
    }

    @Override
    public boolean applicable(StoreSnapshot s, int maxOrders) {
        return !s.shoppers().isEmpty() && s.orders().size() < maxOrders;
    }

    @Override
    public void generate(StoreSnapshot s, RandomGenerator random) {
        Customer c = pick(s.shoppers(), random);
        StoreCatalog.Product p = pick(StoreCatalog.PRODUCTS, random);
        int qty = random.nextInt(100) < DOUBLE_QTY_PERCENT ? 2 : 1;
        BigDecimal amount = new BigDecimal(p.price()).multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
        String item = qty == 1 ? p.name() : p.name() + " x2";

        CustomerOrder o = store.placeOrder(null, c.getId(), item, amount, OrderStatus.PLACED, null, null, null, 0, ACTOR);
        feed.publish(StoreEventType.ORDER_PLACED, c, o.getId(), c.firstName() + " ordered " + item + " for " + Money.usd(amount));

        if (random.nextInt(100) < DECLINE_PERCENT) {
            payments.create(o.getId(), amount, PaymentStatus.FAILED, Instant.now());
            orders.updateStatus(o, OrderStatus.CANCELLED, ACTOR);
            feed.publish(StoreEventType.PAYMENT_FAILED, c, o.getId(), "Card declined on #" + o.getId() + "; order cancelled");
        } else {
            payments.create(o.getId(), amount, PaymentStatus.CAPTURED, Instant.now());
            orders.updateStatus(o, OrderStatus.PAID, ACTOR);
            feed.publish(StoreEventType.PAYMENT_CAPTURED, c, o.getId(), Money.usd(amount) + " captured for #" + o.getId());
        }
    }
}
