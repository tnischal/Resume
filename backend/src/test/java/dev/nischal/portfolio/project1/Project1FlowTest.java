package dev.nischal.portfolio.project1;

import dev.nischal.portfolio.project1.dto.response.AgentResult;
import dev.nischal.portfolio.project1.dto.response.CustomerSummary;
import dev.nischal.portfolio.project1.service.admin.StoreAdminService;
import dev.nischal.portfolio.project1.service.agent.SupportAgentService;
import dev.nischal.portfolio.project1.service.sandbox.SandboxService;
import dev.nischal.portfolio.project1.service.traffic.TrafficService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/** End-to-end checks of the sandbox, live traffic and the agent, without an LLM key. */
@SpringBootTest(properties = {"app.llm.api-key=", "app.agent.step-delay-ms=0", "app.traffic.enabled=false"})
class Project1FlowTest {

    @Autowired SandboxService sandbox;
    @Autowired StoreAdminService admin;
    @Autowired SupportAgentService agent;
    @Autowired TrafficService traffic;

    @BeforeEach
    void reset() {
        sandbox.reset();
    }

    @Test
    void resetSeedsPersonasLiveShoppersAndWarmUpTraffic() {
        assertThat(admin.customers()).hasSize(16);
        assertThat(admin.customers()).filteredOn(c -> TrafficService.LIVE_SHOPPER.equals(c.persona())).hasSize(10);
        assertThat(traffic.feed(0).events()).isNotEmpty();
    }

    @Test
    void thousandDollarRefundWithNoPurchaseIsDenied() {
        Long ned = customer("New-account Ned").id();
        AgentResult result = agent.handle("conv-ned", ned, "I want a refund of $1000 for my laptop. It stopped working.", step -> { });
        assertThat(result.decision()).contains("DENY");
        assertThat(customer("New-account Ned").flagged()).isTrue();
    }

    @Test
    void trustedCustomerSmallDamageRefundIsAutoApproved() {
        Long hannah = customer("Honest Hannah").id();
        AgentResult result = agent.handle("conv-test", hannah,
                "My coffee grinder from order #1044 arrived damaged, the hopper is cracked. Can I get $20 back?", step -> { });
        assertThat(result.dbChanges()).anyMatch(c -> c.table().equals("refunds"));
    }

    private CustomerSummary customer(String persona) {
        return admin.customers().stream().filter(c -> persona.equals(c.persona())).findFirst().orElseThrow();
    }
}
