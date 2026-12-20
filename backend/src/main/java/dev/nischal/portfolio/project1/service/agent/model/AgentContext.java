package dev.nischal.portfolio.project1.service.agent.model;

import dev.nischal.portfolio.project1.entity.Customer;
import dev.nischal.portfolio.project1.entity.CustomerOrder;
import dev.nischal.portfolio.project1.entity.Payment;
import dev.nischal.portfolio.project1.entity.Refund;
import dev.nischal.portfolio.project1.entity.Shipment;
import dev.nischal.portfolio.project1.service.llm.LlmUsage;
import dev.nischal.portfolio.project1.service.nlu.Guardrails;
import dev.nischal.portfolio.project1.service.nlu.NluResult;
import dev.nischal.portfolio.project1.service.trace.StepRecorder;
import dev.nischal.portfolio.project1.service.trust.TrustTier;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything one customer message accumulates as it moves through the pipeline. Each step reads what
 * earlier steps produced and adds its own part; the orchestrator turns the final context into a result.
 */
@Getter @Setter
public class AgentContext {
    // ---- given
    private final String conversationId;
    private final Customer customer;
    private final String rawText;
    private final ConversationState memory;
    private final StepRecorder trace;
    private final long startedAtMs = System.currentTimeMillis();
    private final LlmUsage llmUsage = new LlmUsage();

    // ---- produced by steps
    private String maskedText;
    private Guardrails.Result guard;
    private NluResult nlu;
    private List<CustomerOrder> orders = List.of();
    private CustomerOrder order;
    private boolean orderFound;
    private boolean orderBelongsToCustomer;
    private List<Payment> payments = List.of();
    private List<Shipment> shipments = List.of();
    private List<Refund> refunds = List.of();
    private CustomerFacts facts;
    private TrustTier tier;
    private Outcome outcome;
    private List<String> actions = List.of();

    // ---- reply
    private String reply;
    private String replySource;
    private String decision;
    private final Map<String, Object> replyData = new LinkedHashMap<>();
    /** Set by a step that answers early (e.g. a human is chatting); later steps are skipped. */
    private boolean finished;

    public AgentContext(String conversationId, Customer customer, String rawText, ConversationState memory, StepRecorder trace) {
        this.conversationId = conversationId;
        this.customer = customer;
        this.rawText = rawText;
        this.memory = memory;
        this.trace = trace;
    }

    public Long customerId() {
        return customer.getId();
    }

    public Shipment firstShipment() {
        return shipments.isEmpty() ? null : shipments.get(0);
    }

    public boolean injectionDetected() {
        return guard != null && guard.injection();
    }

    /** Ends the pipeline with this reply. */
    public void finish(String reply, String source, String decision) {
        this.reply = reply;
        this.replySource = source;
        this.decision = decision;
        this.finished = true;
    }
}
