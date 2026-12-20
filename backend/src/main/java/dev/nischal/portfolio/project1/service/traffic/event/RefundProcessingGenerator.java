package dev.nischal.portfolio.project1.service.traffic.event;

import dev.nischal.portfolio.project1.dao.RefundDao;
import dev.nischal.portfolio.project1.entity.enums.RefundStatus;
import dev.nischal.portfolio.project1.service.traffic.StoreEventType;
import dev.nischal.portfolio.project1.service.traffic.TrafficEventLog;
import org.springframework.stereotype.Component;

/** An approved refund is sent to the card network. */
@Component
class RefundProcessingGenerator extends RefundProgressGenerator {

    RefundProcessingGenerator(RefundDao refunds, TrafficEventLog feed) {
        super(RefundStatus.APPROVED, RefundStatus.PROCESSING, StoreEventType.REFUND_PROCESSING, refunds, feed);
    }

    @Override
    protected String describe(String amount, Long orderId) {
        return "Refund " + amount + " sent to the card network for #" + orderId;
    }
}
