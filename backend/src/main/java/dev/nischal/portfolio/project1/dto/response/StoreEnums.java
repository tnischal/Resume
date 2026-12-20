package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.entity.enums.*;

/** Allowed status values, for the add-row forms. */
public record StoreEnums(OrderStatus[] orderStatus, PaymentStatus[] paymentStatus, ShipmentStatus[] shipmentStatus,
                         ProofOfDelivery[] proofOfDelivery, RefundStatus[] refundStatus) {

    public static StoreEnums all() {
        return new StoreEnums(OrderStatus.values(), PaymentStatus.values(), ShipmentStatus.values(),
                ProofOfDelivery.values(), RefundStatus.values());
    }
}
