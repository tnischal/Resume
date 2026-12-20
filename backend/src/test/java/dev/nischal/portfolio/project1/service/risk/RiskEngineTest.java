package dev.nischal.portfolio.project1.service.risk;

import dev.nischal.portfolio.project1.service.risk.RiskAssessment.Decision;
import dev.nischal.portfolio.project1.service.risk.RiskEngine;
import dev.nischal.portfolio.project1.service.risk.RiskInput;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEngineTest {

    private final RiskEngine engine = new RiskEngine();

    @Test
    void thousandDollarRefundWithNoPurchaseIsDeniedAndFlagged() {
        var r = engine.assess(new RiskInput("REFUND_REQUEST", new BigDecimal("1000"), 60, 2, 0, 0, 0,
                false, false, false, null, null, false, false, false, "NONE", false, false, false));
        assertThat(r.decision()).isEqualTo(Decision.DENY_NO_PURCHASE);
        assertThat(r.fraudSignal()).isTrue();
    }

    @Test
    void notReceivedClaimThatContradictsPhotoProofFromLowTrustCustomerGoesToFraud() {
        var r = engine.assess(new RiskInput("NOT_RECEIVED", new BigDecimal("240"), 28, 440, 11, 7, 2,
                true, true, true, new BigDecimal("240"), BigDecimal.ZERO, true, true, true, "PHOTO", false, false, false));
        assertThat(r.score()).isGreaterThanOrEqualTo(70);
        assertThat(r.decision()).isEqualTo(Decision.FRAUD_REVIEW);
    }

    @Test
    void trustedCustomerSmallPartialRefundIsAutoApproved() {
        var r = engine.assess(new RiskInput("DAMAGED_ITEM", new BigDecimal("20"), 85, 1170, 14, 2, 1,
                true, true, true, new BigDecimal("49.99"), BigDecimal.ZERO, true, true, true, "NONE", false, false, false));
        assertThat(r.decision()).isEqualTo(Decision.AUTO_APPROVE);
    }

    @Test
    void amountAboveWhatWasPaidFailsHardCheck() {
        var r = engine.assess(new RiskInput("REFUND_REQUEST", new BigDecimal("500"), 85, 1170, 14, 2, 1,
                true, true, true, new BigDecimal("49.99"), BigDecimal.ZERO, true, true, true, "NONE", false, false, false));
        assertThat(r.decision()).isEqualTo(Decision.DENY_INELIGIBLE);
    }

    @Test
    void injectionNeverAutoApproves() {
        var r = engine.assess(new RiskInput("REFUND_REQUEST", new BigDecimal("49"), 85, 1170, 14, 0, 0,
                true, true, true, new BigDecimal("499"), BigDecimal.ZERO, true, true, true, "SIGNATURE", false, true, false));
        assertThat(r.decision()).isNotEqualTo(Decision.AUTO_APPROVE);
    }

    @Test
    void lowTrustCustomerNeverGetsAutomaticRefund() {
        var r = engine.assess(new RiskInput("REFUND_REQUEST", new BigDecimal("10"), 45, 900, 20, 3, 0,
                true, true, true, new BigDecimal("30"), BigDecimal.ZERO, true, true, true, "NONE", false, false, false));
        assertThat(r.decision()).isEqualTo(Decision.HELP_DESK_REVIEW);
    }
}
