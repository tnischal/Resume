package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

/** The money is back on the shopper's card. */
@Component
class RefundCompletedGenerator extends RefundProgressGenerator {

    RefundCompletedGenerator(RefundDao refunds, TrafficEventLog feed) {
        super(RefundStatus.PROCESSING, RefundStatus.COMPLETED, StoreEventType.REFUND_COMPLETED, refunds, feed);
    }

    @Override
    protected String describe(String amount, Long orderId) {
        return amount + " back on the card for #" + orderId;
    }
}
