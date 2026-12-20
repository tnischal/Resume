package dev.nischal.portfolio.supportagent.agent;

import dev.nischal.portfolio.supportagent.domain.*;
import dev.nischal.portfolio.supportagent.domain.Enums.*;
import dev.nischal.portfolio.supportagent.llm.LlmCall;
import dev.nischal.portfolio.supportagent.llm.LlmClient;
import dev.nischal.portfolio.supportagent.nlu.Guardrails;
import dev.nischal.portfolio.supportagent.nlu.NluResult;
import dev.nischal.portfolio.supportagent.nlu.PiiMasker;
import dev.nischal.portfolio.supportagent.nlu.RuleBasedNlu;
import dev.nischal.portfolio.supportagent.policy.PolicyRetriever;
import dev.nischal.portfolio.supportagent.risk.RiskAssessment;
import dev.nischal.portfolio.supportagent.risk.RiskAssessment.Decision;
import dev.nischal.portfolio.supportagent.risk.RiskEngine;
import dev.nischal.portfolio.supportagent.risk.RiskInput;
import dev.nischal.portfolio.supportagent.sandbox.DataService;
import dev.nischal.portfolio.supportagent.ticketing.NotificationService;
import dev.nischal.portfolio.supportagent.ticketing.TicketService;
import dev.nischal.portfolio.supportagent.trace.AuditService;
import dev.nischal.portfolio.supportagent.trace.ChangeTracker;
import dev.nischal.portfolio.supportagent.trace.DbChange;
import dev.nischal.portfolio.supportagent.trace.TraceSink;
import dev.nischal.portfolio.supportagent.trust.TrustService;
import dev.nischal.portfolio.supportagent.trust.TrustTier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * The support resolution agent. One customer message runs through a fixed pipeline:
 * <pre>
 * input -> guardrails -> nlu -> tools -> policy -> trust -> diagnosis / risk -> decision -> actions -> reply
 * </pre>
 * The LLM (when enabled) is used only to understand the message and to phrase the reply.
 * Facts come from tool calls, and every money decision comes from the deterministic RiskEngine.
 */
@Service
public class SupportAgent {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.of("America/Chicago"));
    private static final String SLA = "within 24 hours";

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final ChatMessageRepository chat;
    private final TrustService trust;
    private final RiskEngine riskEngine;
    private final PolicyRetriever policies;
    private final RuleBasedNlu rules;
    private final PiiMasker masker;
    private final Guardrails guardrails;
    private final LlmClient llm;
    private final TicketService tickets;
    private final NotificationService notifications;
    private final DataService data;
    private final AuditService audit;
    private final ChangeTracker tracker;
    private final JsonMapper json;
    private final long stepDelayMs;

    /** Per-conversation memory used to detect a changing story and to penalise injection only once. */
    private final Map<String, ConversationState> states = new ConcurrentHashMap<>();

    static final class ConversationState {
        final Map<Long, String> claimByOrder = new HashMap<>();
        boolean injectionPenalised;
    }

    public SupportAgent(CustomerRepository customers, OrderRepository orders, PaymentRepository payments,
                        ShipmentRepository shipments, RefundRepository refunds, ChatMessageRepository chat,
                        TrustService trust, RiskEngine riskEngine, PolicyRetriever policies, RuleBasedNlu rules,
                        PiiMasker masker, Guardrails guardrails, LlmClient llm, TicketService tickets,
                        NotificationService notifications, DataService data, AuditService audit,
                        ChangeTracker tracker, JsonMapper json,
                        @Value("${app.demo.step-delay-ms}") long stepDelayMs) {
        this.customers = customers;
        this.orders = orders;
        this.payments = payments;
        this.shipments = shipments;
        this.refunds = refunds;
        this.chat = chat;
        this.trust = trust;
        this.riskEngine = riskEngine;
        this.policies = policies;
        this.rules = rules;
        this.masker = masker;
        this.guardrails = guardrails;
        this.llm = llm;
        this.tickets = tickets;
        this.notifications = notifications;
        this.data = data;
        this.audit = audit;
        this.tracker = tracker;
        this.json = json;
        this.stepDelayMs = stepDelayMs;
    }

    public void resetConversations() {
        states.clear();
    }

    public AgentResult handle(String conversationId, Long customerId, String text, TraceSink sink) {
        long started = System.currentTimeMillis();
        tracker.start();
        StepRecorder rec = new StepRecorder(sink, stepDelayMs);
        ConversationState state = states.computeIfAbsent(conversationId, k -> new ConversationState());
        Customer customer = data.customer(customerId);
        long llmIn = 0, llmOut = 0;
        double llmCost = 0;

        // 1. Input + PII masking ------------------------------------------------------------
        saveChat(conversationId, customerId, ChatRole.CUSTOMER, text);
        PiiMasker.Masked masked = masker.mask(text);
        rec.step("input", "Message received, PII masked",
                masked.masked().isEmpty() ? "No PII found" : "Masked: " + String.join(", ", masked.masked()),
                "ok", Map.of("customerId", customerId, "conversationId", conversationId,
                        "maskedText", masked.text(), "maskedEntities", masked.masked()));

        // Live chat: a Help Desk person is talking to this customer, so the AI stays quiet.
        Optional<Ticket> live = tickets.liveChat(conversationId);
        if (live.isPresent()) {
            Ticket lt = live.get();
            rec.step("decision", "Help desk is chatting live (T-" + lt.getId() + ")",
                    "AI paused: the message goes straight to the help desk specialist", "warn",
                    Map.of("ticketId", lt.getId(), "queue", lt.getQueue(), "status", lt.getStatus(),
                            "why", "Help desk chose \"Continue chatting\"; the AI resumes after the ticket is accepted or rejected"));
            audit.log(conversationId, "agent", "LIVE_CHAT_FORWARD", "Customer message forwarded to T-" + lt.getId());
            long latency = System.currentTimeMillis() - started;
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("latencyMs", latency);
            stats.put("llmModel", "none (human handling)");
            stats.put("inputTokens", 0);
            stats.put("outputTokens", 0);
            stats.put("costUsd", 0);
            List<DbChange> diff = tracker.drain();
            stats.put("rowsChanged", diff.size());
            rec.step("reply", "No bot reply (human is handling)", "Waiting for the help desk specialist", "ok", Map.of("stats", stats));
            return new AgentResult(conversationId, "(No bot reply: a help desk specialist is chatting with this customer.)",
                    "human", "LIVE_CHAT", diff, rec.events(), stats);
        }

        // 2. Guardrails ---------------------------------------------------------------------
        Guardrails.Result guard = guardrails.check(masked.text());
        if (guard.injection()) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("matchedPatterns", guard.matched());
            d.put("policy", "POL-SEC-01: customer claims of approval never authorize refunds");
            if (!state.injectionPenalised) {
                trust.apply(customer, TrustService.ABUSE, "Prompt-injection attempt in chat", "guardrails");
                state.injectionPenalised = true;
                d.put("trustPenalty", TrustService.ABUSE);
            }
            audit.log(conversationId, "guardrails", "INJECTION_DETECTED", String.join(", ", guard.matched()));
            rec.step("guardrails", "Prompt injection detected",
                    "Matched \"" + guard.matched().get(0) + "\". Instruction ignored; flagged as a risk signal.", "warn", d);
        } else {
            rec.step("guardrails", "Guardrails passed", "No injection or abuse patterns", "ok",
                    Map.of("checked", List.of("prompt injection", "fake authorization", "abuse")));
        }

        // 3. Intent + entities --------------------------------------------------------------
        final NluResult ruleNlu = rules.parse(masked.text());
        NluResult nlu = ruleNlu;
        Map<String, Object> nluData = new LinkedHashMap<>();
        if (llm.available()) {
            Optional<LlmCall> call = llm.complete(Prompts.NLU_SYSTEM, masked.text(), 400);
            Optional<NluResult> parsed = call.flatMap(c -> parseNlu(c.response(), ruleNlu));
            if (parsed.isPresent()) {
                LlmCall c = call.get();
                llmIn += c.inputTokens(); llmOut += c.outputTokens(); llmCost += c.costUsd();
                nluData.put("llm", llmView(c));
                nlu = parsed.get();
            } else {
                nluData.put("llm", "LLM unavailable or invalid JSON; used rule-based fallback");
            }
        }
        nluData.put("intent", nlu.intent());
        nluData.put("confidence", nlu.confidence());
        nluData.put("orderId", nlu.orderId());
        nluData.put("amount", nlu.amount());
        nluData.put("photoProvided", nlu.photoProvided());
        nluData.put("angryTone", nlu.angry());
        nluData.put("source", nlu.source());
        rec.step("nlu", "Intent: " + nlu.intent(),
                "confidence " + nlu.confidence() + (nlu.orderId() != null ? ", order #" + nlu.orderId() : "")
                        + (nlu.amount() != null ? ", amount $" + nlu.amount() : "") + " (" + nlu.source() + ")",
                "ok", nluData);

        // 4. Tool calls ---------------------------------------------------------------------
        rec.step("tools", "Tool call: getCustomer(" + customerId + ")", customer.getName() + ", customer since " + DAY.format(customer.getCreatedAt()),
                "ok", tool("getCustomer", Map.of("id", customerId),
                        "SELECT * FROM customers WHERE id = " + customerId, customerView(customer)));

        List<CustomerOrder> myOrders = orders.findByCustomerIdOrderByCreatedAtDesc(customerId);
        rec.step("tools", "Tool call: listOrders(customer=" + customerId + ")", myOrders.size() + " order(s) on account",
                "ok", tool("listOrders", Map.of("customerId", customerId),
                        "SELECT * FROM orders WHERE customer_id = " + customerId + " ORDER BY created_at DESC",
                        myOrders.stream().map(this::orderView).toList()));

        CustomerOrder order = null;
        boolean orderFound = false, belongs = false;
        if (nlu.orderId() != null) {
            Optional<CustomerOrder> o = orders.findById(nlu.orderId());
            orderFound = o.isPresent();
            belongs = o.map(x -> x.getCustomerId().equals(customerId)).orElse(false);
            order = belongs ? o.get() : null;
            rec.step("tools", "Tool call: getOrder(" + nlu.orderId() + ")",
                    !orderFound ? "Not found" : belongs ? "Found, belongs to customer" : "Exists but belongs to another account",
                    orderFound && belongs ? "ok" : "warn",
                    tool("getOrder", Map.of("id", nlu.orderId()), "SELECT * FROM orders WHERE id = " + nlu.orderId(),
                            belongs ? orderView(order) : Map.of("found", orderFound, "ownedByCaller", false)));
        } else if (!"GENERAL".equals(nlu.intent())) {
            order = pickOrder(nlu.intent(), myOrders);
            orderFound = belongs = order != null;
            rec.step("tools", "Resolve order from context",
                    order == null ? "Customer has no matching order" : "No order number given; picked #" + order.getId() + " (" + order.getItem() + ")",
                    order == null ? "warn" : "info",
                    Map.of("strategy", "most recent order relevant to intent " + nlu.intent(),
                            "picked", order == null ? "none" : order.getId()));
        }

        List<Payment> pays = List.of();
        List<Shipment> ships = List.of();
        List<Refund> refs = List.of();
        if (order != null) {
            Long oid = order.getId();
            pays = payments.findByOrderIdOrderByIdAsc(oid);
            ships = shipments.findByOrderIdOrderByIdAsc(oid);
            refs = refunds.findByOrderIdOrderByIdAsc(oid);
            rec.step("tools", "Tool call: getPayments(order=" + oid + ")", summarizePayments(pays), "ok",
                    tool("getPayments", Map.of("orderId", oid), "SELECT * FROM payments WHERE order_id = " + oid, pays));
            rec.step("tools", "Tool call: getShipment(order=" + oid + ")",
                    ships.isEmpty() ? "No shipment" : ships.get(0).getStatus() + ", last scan " + DAY.format(ships.get(0).getLastScanAt()),
                    "ok", tool("getShipment", Map.of("orderId", oid), "SELECT * FROM shipments WHERE order_id = " + oid, ships));
            rec.step("tools", "Tool call: getRefunds(order=" + oid + ")",
                    refs.isEmpty() ? "No refunds" : refs.stream().map(r -> "$" + r.getAmount() + " " + r.getStatus()).collect(Collectors.joining(", ")),
                    "ok", tool("getRefunds", Map.of("orderId", oid), "SELECT * FROM refunds WHERE order_id = " + oid, refs));
        }

        // 5. Policy retrieval ---------------------------------------------------------------
        List<PolicyRetriever.Hit> hits = policies.retrieve(nlu.intent(), masked.text(), 2);
        rec.step("policy", "Policy retrieval (RAG)",
                hits.isEmpty() ? "No policy matched" : hits.stream().map(PolicyRetriever.Hit::id).collect(Collectors.joining(", ")),
                "ok", Map.of("retriever", "keyword + intent scoring (pgvector embeddings in production)", "hits", hits));

        // 6. Trust score --------------------------------------------------------------------
        CustomerFacts facts = facts(customer, myOrders);
        TrustTier tier = TrustTier.of(customer.getTrustScore());
        rec.step("trust", "Trust score " + customer.getTrustScore() + " (" + tier + ")",
                facts.orders12m + " orders / " + facts.refunded12m + " refunded in 12 mo, account " + facts.accountAgeDays + " days old",
                tier == TrustTier.LOW ? "warn" : "ok",
                Map.of("score", customer.getTrustScore(), "tier", tier, "facts", facts,
                        "recentEvents", lastN(trust.history(customerId), 5),
                        "replyStyle", tier == TrustTier.LOW ? "fixed polite template (LLM freedom reduced)" : "normal"));

        // 7. Diagnosis or risk assessment ---------------------------------------------------
        Outcome out;
        if (nlu.isMoneyClaim()) {
            out = assessMoneyClaim(rec, state, customer, nlu, guard, order, orderFound, belongs, pays, ships, facts);
        } else {
            out = diagnose(rec, customer, nlu, order, pays, ships, refs);
        }
        if (guard.injection()) out.templateOnly = true;

        // 8. Decision / routing -------------------------------------------------------------
        Priority priority = out.priority;
        List<String> bumps = new ArrayList<>();
        if (out.queue != null) {
            if (nlu.angry()) { priority = bump(priority); bumps.add("angry tone"); }
            if (customer.isVip()) { priority = bump(priority); bumps.add("VIP customer"); }
        }
        out.priority = priority;
        Map<String, Object> routing = new LinkedHashMap<>();
        routing.put("decision", out.decision);
        routing.put("queue", out.queue == null ? "none (resolved by bot)" : out.queue);
        routing.put("priority", priority);
        routing.put("priorityBumps", bumps);
        routing.put("rule", out.rule);
        routing.put("rootCause", out.rootCause);
        rec.step("decision", "Decision: " + out.decision,
                out.queue == null ? "Resolved automatically" : "Route to " + out.queue + " (" + priority + ")",
                out.decision.contains("FRAUD") || out.decision.contains("DENY") ? "error"
                        : out.queue != null ? "warn" : "ok", routing);

        // 9. Actions ------------------------------------------------------------------------
        List<String> actions = performActions(conversationId, customer, nlu, order, out, masked.text());
        rec.step("actions", "Actions executed", actions.isEmpty() ? "No side effects" : String.join("; ", actions),
                "ok", Map.of("actions", actions));

        // 10. Reply -------------------------------------------------------------------------
        String reply = out.draft;
        String replySource = "template";
        Map<String, Object> replyData = new LinkedHashMap<>();
        boolean strict = out.templateOnly || (tier == TrustTier.LOW && out.queue != null);
        replyData.put("mode", strict ? "STRICT (low trust / high risk: short, polite, no details)" : "NORMAL");
        if (llm.available()) {
            Map<String, Object> context = customerContext(customer, myOrders);
            String prompt = Prompts.replyPrompt(customer.getName(), out.decision, strict, out.facts, context, out.draft, masked.text(), json);
            Optional<LlmCall> call = llm.complete(strict ? Prompts.REPLY_SYSTEM_STRICT : Prompts.REPLY_SYSTEM, prompt, 600);
            if (call.isPresent()) {
                LlmCall c = call.get();
                llmIn += c.inputTokens(); llmOut += c.outputTokens(); llmCost += c.costUsd();
                reply = c.response();
                replySource = "llm";
                replyData.put("llm", llmView(c));
            } else {
                replyData.put("llm", "LLM failed; used the rule-based template");
            }
        } else {
            replyData.put("llm", "disabled (no OPENAI_API_KEY); used the rule-based template");
        }
        replyData.put("template", out.draft);
        replyData.put("final", reply);
        saveChat(conversationId, customerId, ChatRole.BOT, reply);

        long latency = System.currentTimeMillis() - started;
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("latencyMs", latency);
        stats.put("llmModel", llm.model());
        stats.put("inputTokens", llmIn);
        stats.put("outputTokens", llmOut);
        stats.put("costUsd", BigDecimal.valueOf(llmCost).setScale(5, RoundingMode.HALF_UP));
        replyData.put("stats", stats);
        rec.step("reply", "Reply sent (" + replySource + ")", latency + " ms total, " + (llmIn + llmOut) + " tokens", "ok", replyData);

        List<DbChange> diff = tracker.drain();
        stats.put("rowsChanged", diff.size());
        return new AgentResult(conversationId, reply, replySource, out.decision, diff, rec.events(), stats);
    }

    // =====================================================================================
    // Money claims: hard checks + risk score, decided by the deterministic RiskEngine.
    // =====================================================================================

    private Outcome assessMoneyClaim(StepRecorder rec, ConversationState state, Customer customer, NluResult nlu,
                                     Guardrails.Result guard, CustomerOrder order, boolean orderFound, boolean belongs,
                                     List<Payment> pays, List<Shipment> ships, CustomerFacts facts) {
        BigDecimal paid = pays.stream().filter(p -> p.getStatus() != PaymentStatus.FAILED && p.getStatus() != PaymentStatus.AUTHORIZED)
                .map(Payment::getAmount).findFirst().orElse(BigDecimal.ZERO);
        BigDecimal refunded = order == null ? BigDecimal.ZERO : data.refundedTotal(order.getId());
        BigDecimal requested = nlu.amount() != null ? nlu.amount()
                : order != null ? paid.subtract(refunded).max(BigDecimal.ZERO) : BigDecimal.ZERO;
        Shipment ship = ships.isEmpty() ? null : ships.get(0);

        boolean storyChanged = false;
        if (order != null) {
            String prev = state.claimByOrder.put(order.getId(), nlu.intent());
            storyChanged = prev != null && !prev.equals(nlu.intent()) && !prev.equals("REFUND_REQUEST") && !nlu.intent().equals("REFUND_REQUEST");
        }
        boolean withinWindow = order != null && order.getCreatedAt().plus(Duration.ofDays(order.getReturnWindowDays() + 7L)).isAfter(Instant.now());

        RiskInput in = new RiskInput(nlu.intent(), requested, customer.getTrustScore(), facts.accountAgeDays,
                facts.orders12m, facts.refunded12m, facts.claims30d, nlu.orderId() == null ? order != null : orderFound,
                belongs, pays.stream().anyMatch(p -> p.getStatus() == PaymentStatus.CAPTURED || p.getStatus() == PaymentStatus.PARTIALLY_REFUNDED),
                paid, refunded, withinWindow, order != null && order.isRefundEligible(),
                ship != null && ship.getStatus() == ShipmentStatus.DELIVERED,
                ship == null ? "NONE" : ship.getProofOfDelivery().name(), nlu.photoProvided(), guard.injection(), storyChanged);
        RiskAssessment ra = riskEngine.assess(in);

        rec.step("risk", "Risk score " + ra.score() + " -> " + ra.decision(), ra.explanation(),
                ra.decision() == Decision.AUTO_APPROVE ? "ok" : ra.decision() == Decision.ASK_EVIDENCE ? "info"
                        : ra.decision() == Decision.HELP_DESK_REVIEW ? "warn" : "error",
                Map.of("engine", "RiskEngine (plain Java rules, no LLM)", "input", in, "hardChecks", ra.hardChecks(),
                        "signals", ra.signals(), "score", ra.score(), "trustTier", ra.trustTier(),
                        "autoApproveLimit", ra.autoApproveLimit(), "decision", ra.decision()));

        Outcome o = new Outcome();
        o.risk = ra;
        o.amount = requested;
        o.decision = ra.decision().name();
        o.facts.put("claim", nlu.intent());
        o.facts.put("amount", "$" + money(requested));
        if (order != null) {
            o.facts.put("order", "#" + order.getId() + " " + order.getItem());
        }
        String oid = order == null ? "" : " #" + order.getId();
        switch (ra.decision()) {
            case DENY_NO_PURCHASE -> {
                o.rule = "Hard check failed: no matching purchase";
                o.rootCause = "No purchase on this account matches the request";
                o.templateOnly = true;
                o.draft = "I couldn't find a purchase on your account that matches this request. If you ordered with a different email address, "
                        + "please share the order number and I'll take another look.";
                if (ra.fraudSignal()) {
                    o.queue = TicketQueue.FRAUD;
                    o.priority = Priority.HIGH;
                    o.suggestedAction = "FLAG_ACCOUNT";
                    o.rootCause = "Refund of $" + money(requested) + " requested with no purchase history";
                }
            }
            case DENY_INELIGIBLE -> {
                o.rule = "Hard check failed: " + ra.hardChecks().stream().filter(c -> !c.passed()).map(RiskAssessment.Check::name).findFirst().orElse("eligibility");
                o.rootCause = ra.hardChecks().stream().filter(c -> !c.passed()).map(c -> c.name() + " (" + c.detail() + ")").collect(Collectors.joining("; "));
                o.templateOnly = true;
                boolean overAmount = ra.hardChecks().stream().anyMatch(c -> c.name().startsWith("Amount") && !c.passed());
                o.draft = overAmount
                        ? "I'm not able to refund that amount for order" + oid + ". The most that can be refunded on this order is $" + money(ra.refundable()) + ". Would you like me to start a request for that amount?"
                        : "I'm sorry, but order" + oid + " isn't eligible for a refund under our return policy (30 days from delivery, excluding final-sale items).";
                if (ra.fraudSignal()) {
                    o.queue = TicketQueue.FRAUD;
                    o.priority = Priority.MEDIUM;
                    o.suggestedAction = "REVIEW_ACCOUNT";
                }
            }
            case FRAUD_REVIEW -> {
                o.rule = "Risk >= 70";
                o.rootCause = "High-risk claim: " + topSignals(ra);
                o.queue = TicketQueue.FRAUD;
                o.priority = Priority.HIGH;
                o.suggestedAction = "DENY_AND_FLAG";
                o.templateOnly = true;
                o.draft = "Thanks for reaching out. Your request has been passed to our help desk team for review, and a specialist will respond within 3 to 5 business days.";
            }
            case HELP_DESK_REVIEW -> {
                o.rule = ra.explanation();
                o.rootCause = "Needs human review: " + (ra.signals().isEmpty() ? "above auto-approve limit" : topSignals(ra));
                o.queue = TicketQueue.HELP_DESK;
                o.priority = requested.compareTo(new BigDecimal("300")) > 0 ? Priority.HIGH : Priority.MEDIUM;
                o.suggestedAction = "APPROVE_REFUND";
                o.draft = ra.trustTier() == TrustTier.LOW
                        ? "Your request has been submitted for review. A help desk specialist will respond within 3 to 5 business days."
                        : "I've passed your request for order" + oid + " to our help desk team with all the details, so you won't need to repeat yourself. A help desk specialist will respond " + SLA + ".";
            }
            case ASK_EVIDENCE -> {
                o.rule = "Damage claim without photo";
                o.rootCause = "Awaiting photo evidence";
                o.draft = "I'm sorry the item arrived damaged. To sort this out quickly, could you upload a photo of the damage and the packaging? "
                        + "Once I have it, I can usually resolve this right away.";
            }
            case AUTO_APPROVE -> {
                o.rule = ra.explanation();
                o.rootCause = "Low-risk claim within auto-approve limit";
                o.suggestedAction = "APPROVE_REFUND";
                o.autoRefund = true;
                o.draft = "Good news: I've approved a refund of $" + money(requested) + " for order" + oid
                        + ". It will appear on your original payment method within 3 to 5 business days.";
            }
        }
        return o;
    }

    // =====================================================================================
    // Non-money intents: root-cause diagnosis from the data.
    // =====================================================================================

    private Outcome diagnose(StepRecorder rec, Customer customer, NluResult nlu, CustomerOrder order,
                             List<Payment> pays, List<Shipment> ships, List<Refund> refs) {
        Outcome o = new Outcome();
        Shipment ship = ships.isEmpty() ? null : ships.get(0);
        String oid = order == null ? "" : " #" + order.getId();
        if (order != null) o.facts.put("order", "#" + order.getId() + " " + order.getItem() + " ($" + money(order.getAmount()) + ")");

        if (order == null && !"GENERAL".equals(nlu.intent())) {
            o.decision = "NEED_ORDER";
            o.rule = "No order resolved";
            o.rootCause = "No matching order on account";
            o.draft = "I couldn't find an order on your account for that. Could you share the order number (for example #1042)?";
        } else switch (nlu.intent()) {
            case "REFUND_STATUS" -> {
                Refund r = refs.isEmpty() ? null : refs.get(refs.size() - 1);
                if (r == null) {
                    o.decision = "INFORM";
                    o.rule = "No refund on file";
                    o.rootCause = "Customer asked about a refund that was never requested";
                    o.draft = "I don't see a refund request on order" + oid + " yet. If you'd like one, tell me what went wrong and I'll start it for you.";
                } else if (r.getStatus() == RefundStatus.FAILED || r.getErrorCode() != null) {
                    o.decision = "ENGINEERING_BUG";
                    o.queue = TicketQueue.ENGINEERING;
                    o.priority = Priority.CRITICAL;
                    o.rule = "System error on refund (errorCode=" + r.getErrorCode() + ") -> software bug";
                    o.rootCause = "Refund " + r.getId() + " failed at payment provider: " + (r.getErrorCode() == null ? "unknown error" : r.getErrorCode());
                    o.suggestedAction = "RETRY_REFUND";
                    o.refundId = r.getId();
                    o.amount = r.getAmount();
                    o.draft = "I can see your refund of $" + money(r.getAmount()) + " for order" + oid + " was approved, but our payment system hit an error while sending it. "
                            + "That's on us. I've raised it with our engineering team as a priority, and we'll confirm as soon as it goes through.";
                } else if (r.getStatus() == RefundStatus.PENDING_WAREHOUSE && ship != null
                        && (ship.getStatus() == ShipmentStatus.RETURN_RECEIVED
                        || ship.getStatus() == ShipmentStatus.RETURN_IN_TRANSIT && daysSince(ship.getLastScanAt()) > 4)) {
                    o.decision = "ESCALATE_WAREHOUSE";
                    o.queue = TicketQueue.WAREHOUSE;
                    o.priority = Priority.HIGH;
                    o.rule = "Refund waits on warehouse scan, return arrived " + daysSince(ship.getLastScanAt()) + " days ago";
                    o.rootCause = "Return delivered to warehouse on " + DAY.format(ship.getLastScanAt()) + " but never scanned in, so the refund is not released";
                    o.suggestedAction = "SCAN_RETURN_AND_RELEASE_REFUND";
                    o.refundId = r.getId();
                    o.amount = r.getAmount();
                    o.draft = "Your return for order" + oid + " reached our warehouse on " + DAY.format(ship.getLastScanAt())
                            + " but hasn't been scanned in yet, which is why the refund hasn't been released. I've escalated it to the warehouse team with high priority. "
                            + "Refunds are issued within 5 business days of the scan.";
                } else if (r.getStatus() == RefundStatus.PENDING_WAREHOUSE) {
                    o.decision = "INFORM";
                    o.rule = "Return still in transit";
                    o.rootCause = "Waiting for the return to reach the warehouse";
                    o.draft = "Your return for order" + oid + " is still on its way to our warehouse. As soon as it's scanned in, your refund of $" + money(r.getAmount()) + " is released within 5 business days.";
                } else if (r.getStatus() == RefundStatus.COMPLETED) {
                    o.decision = "INFORM";
                    o.rule = "Refund completed";
                    o.rootCause = "Refund already paid out";
                    o.draft = "Your refund of $" + money(r.getAmount()) + " for order" + oid + " was completed on " + DAY.format(r.getUpdatedAt()) + ". Depending on your bank it can take a few days to show.";
                } else if (r.getStatus() == RefundStatus.DENIED) {
                    o.decision = "INFORM";
                    o.rule = "Refund denied previously";
                    o.rootCause = "Refund was reviewed and denied";
                    o.templateOnly = true;
                    o.draft = "The refund request for order" + oid + " was reviewed and couldn't be approved. If you have new information, I can pass it to a specialist.";
                } else {
                    boolean stale = daysSince(r.getUpdatedAt()) > 5;
                    o.decision = stale ? "ESCALATE_HELP_DESK" : "INFORM";
                    o.rule = stale ? "Refund stuck in " + r.getStatus() + " for > 5 days" : "Refund in progress";
                    o.rootCause = stale ? "Refund stuck in " + r.getStatus() : "Refund being processed";
                    if (stale) { o.queue = TicketQueue.HELP_DESK; o.priority = Priority.MEDIUM; o.suggestedAction = "CHECK_REFUND"; o.refundId = r.getId(); }
                    o.draft = stale
                            ? "Your refund of $" + money(r.getAmount()) + " has been processing longer than it should. I've asked a specialist to check it and they'll update you " + SLA + "."
                            : "Your refund of $" + money(r.getAmount()) + " for order" + oid + " is approved and processing. It should reach your original payment method within 3 to 5 business days.";
                }
            }
            case "ORDER_STATUS" -> {
                if (ship == null) {
                    o.decision = "INFORM";
                    o.rule = "No shipment yet";
                    o.rootCause = "Order not shipped";
                    o.draft = "Order" + oid + " hasn't shipped yet. You'll get a tracking link by email as soon as it does.";
                } else if (order.getStatus() == OrderStatus.DELIVERED && ship.getStatus() != ShipmentStatus.DELIVERED
                        || order.getStatus() == OrderStatus.SHIPPED && ship.getStatus() == ShipmentStatus.DELIVERED && daysSince(ship.getLastScanAt()) > 2) {
                    o.decision = "ENGINEERING_BUG";
                    o.queue = TicketQueue.ENGINEERING;
                    o.priority = Priority.HIGH;
                    o.rule = "Order service and shipment service disagree -> data inconsistency";
                    o.rootCause = "Status mismatch: order=" + order.getStatus() + ", shipment=" + ship.getStatus() + " (event not consumed?)";
                    o.suggestedAction = "RECONCILE_STATUS";
                    o.draft = "Our systems are showing conflicting delivery statuses for order" + oid + ", so I've asked our engineering team to check it. "
                            + "The carrier's latest update is: " + ship.getStatus().name().toLowerCase().replace('_', ' ') + ". We'll follow up " + SLA + ".";
                } else if ((ship.getStatus() == ShipmentStatus.IN_TRANSIT && daysSince(ship.getLastScanAt()) > 4) || ship.getStatus() == ShipmentStatus.LOST) {
                    o.decision = "ESCALATE_HELP_DESK";
                    o.queue = TicketQueue.HELP_DESK;
                    o.priority = Priority.HIGH;
                    o.rule = "No carrier scan for > 4 days (POL-SHP-01)";
                    o.rootCause = "Package stalled: last scan " + ship.getLastScanLocation() + " on " + DAY.format(ship.getLastScanAt());
                    o.suggestedAction = "RESHIP";
                    o.draft = "Your package for order" + oid + " was last scanned in " + ship.getLastScanLocation() + " on " + DAY.format(ship.getLastScanAt())
                            + ", which is longer than it should be. I've opened a trace with the carrier and asked a specialist to arrange a replacement if it doesn't move. You'll hear back " + SLA + ".";
                } else if (ship.getStatus() == ShipmentStatus.DELIVERED) {
                    o.decision = "INFORM";
                    o.rule = "Delivered";
                    o.rootCause = "Carrier confirms delivery";
                    o.draft = "Order" + oid + " (" + order.getItem() + ") was delivered on " + DAY.format(ship.getLastScanAt())
                            + (ship.getProofOfDelivery() != ProofOfDelivery.NONE ? ", and the carrier recorded a " + ship.getProofOfDelivery().name().toLowerCase() + " as proof of delivery." : ".");
                } else {
                    o.decision = "INFORM";
                    o.rule = "In transit normally";
                    o.rootCause = "On schedule";
                    o.draft = "Order" + oid + " is " + ship.getStatus().name().toLowerCase().replace('_', ' ') + " with " + ship.getCarrier()
                            + " (tracking " + ship.getTrackingNo() + "). Last scan: " + ship.getLastScanLocation() + " on " + DAY.format(ship.getLastScanAt()) + ".";
                }
            }
            case "DOUBLE_CHARGE" -> {
                List<Payment> captured = pays.stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED).toList();
                if (captured.size() > 1) {
                    o.decision = "ENGINEERING_BUG";
                    o.queue = TicketQueue.ENGINEERING;
                    o.priority = Priority.CRITICAL;
                    o.rule = captured.size() + " captures for one order -> idempotency defect (POL-BIL-01)";
                    o.rootCause = "Duplicate capture: payments " + captured.stream().map(p -> String.valueOf(p.getId())).collect(Collectors.joining(" & ")) + " for the same order";
                    o.suggestedAction = "REVERSE_DUPLICATE";
                    o.amount = captured.get(1).getAmount();
                    o.duplicatePaymentId = captured.get(1).getId();
                    o.alsoHelpDesk = true;
                    o.draft = "You're right, and I'm sorry about that. I can see two identical charges of $" + money(captured.get(1).getAmount()) + " for order" + oid
                            + ". I've flagged the duplicate for a full reversal and notified our billing engineers so it doesn't happen again. You'll get a confirmation " + SLA + ".";
                } else {
                    o.decision = "INFORM";
                    o.rule = "Only one capture found";
                    o.rootCause = "No duplicate capture; likely a pending authorization";
                    o.draft = "I only see one charge for order" + oid + ". A second line on your statement is usually a temporary authorization hold, which drops off within 3 to 5 business days.";
                }
            }
            default -> {
                o.decision = "INFORM";
                o.rule = "General question";
                o.rootCause = "-";
                o.draft = "Hi " + customer.getName().split(" ")[0] + "! I can help with order tracking, refunds, damaged or missing items, and billing questions. "
                        + "Tell me what's going on, ideally with your order number.";
            }
        }
        rec.step("diagnosis", "Root cause analysis", o.rootCause,
                o.queue == TicketQueue.ENGINEERING ? "error" : o.queue != null ? "warn" : "ok",
                Map.of("intent", nlu.intent(), "rootCause", o.rootCause, "rule", o.rule, "facts", o.facts));
        return o;
    }

    // =====================================================================================
    // Side effects: tickets, notifications, refunds, audit.
    // =====================================================================================

    private List<String> performActions(String conversationId, Customer customer, NluResult nlu,
                                        CustomerOrder order, Outcome out, String maskedText) {
        List<String> done = new ArrayList<>();
        Long orderId = order == null ? null : order.getId();

        if (out.autoRefund && order != null) {
            Refund r = data.approveRefund(orderId, out.amount, "Auto-approved by risk engine (" + nlu.intent() + ")", "agent");
            done.add("Refund " + r.getId() + " approved: $" + money(out.amount));
        }

        if (out.queue != null) {
            Ticket t = newTicket(conversationId, customer, nlu, orderId, out, out.queue, maskedText);
            done.add("Ticket T-" + t.getId() + " opened in " + out.queue + " (" + out.priority + ")");
            // Denials don't reveal an internal (fraud) case reference to the requester.
            if (!out.decision.startsWith("DENY")) out.draft = out.draft + " Reference: T-" + t.getId() + ".";

            switch (out.queue) {
                case HELP_DESK -> notifications.notify(Audience.HELP_DESK, "help-desk queue", "New " + out.priority + " ticket T-" + t.getId(),
                        t.getSummary(), t.getId(), out.priority);
                case WAREHOUSE -> {
                    notifications.notify(Audience.WAREHOUSE, "warehouse ops channel", "Scan return for order #" + orderId,
                            out.rootCause, t.getId(), out.priority);
                    notifications.notify(Audience.HELP_DESK, "help-desk queue", "FYI: warehouse escalation T-" + t.getId(), out.rootCause, t.getId(), Priority.LOW);
                }
                case ENGINEERING -> {
                    notifications.notify(Audience.ENGINEERING, "#eng-oncall + Jira", "Bug: " + out.rule, "Root cause: " + out.rootCause
                            + "\nOrder: #" + orderId + "\nConversation: " + conversationId, t.getId(), out.priority);
                    notifications.notify(Audience.MANAGER, "email + Slack DM", "Engineering bug affecting a customer (" + out.priority + ")",
                            out.rootCause + ". Ticket T-" + t.getId() + " assigned to on-call.", t.getId(), out.priority);
                    done.add("Engineering + manager notified");
                    if (out.alsoHelpDesk) {
                        Ticket hd = newTicket(conversationId, customer, nlu, orderId, out, TicketQueue.HELP_DESK, maskedText);
                        notifications.notify(Audience.HELP_DESK, "help-desk queue", "Approve duplicate-charge reversal T-" + hd.getId(),
                                hd.getSummary(), hd.getId(), Priority.HIGH);
                        done.add("Help Desk ticket T-" + hd.getId() + " to approve the reversal");
                    }
                }
                case FRAUD -> {
                    notifications.notify(Audience.FRAUD, "trust & safety queue", "Suspicious refund attempt (risk " + (out.risk == null ? "-" : out.risk.score()) + ")",
                            customer.getName() + ": " + out.rootCause, t.getId(), out.priority);
                    if (!customer.isFlagged()) {
                        Map<String, Object> before = tracker.snapshot(customer);
                        customer.setFlagged(true);
                        customers.save(customer);
                        tracker.updated("customers", customer.getId(), before, customer);
                        done.add("Account flagged for Trust & Safety");
                    }
                }
            }
        }
        audit.log(conversationId, "agent", "DECISION", out.decision + " | " + out.rootCause);
        return done;
    }

    private Ticket newTicket(String conversationId, Customer customer, NluResult nlu, Long orderId, Outcome out,
                             TicketQueue queue, String maskedText) {
        Ticket t = new Ticket();
        t.setConversationId(conversationId);
        t.setCustomerId(customer.getId());
        t.setOrderId(orderId);
        t.setQueue(queue);
        t.setPriority(queue == TicketQueue.HELP_DESK && out.alsoHelpDesk ? Priority.HIGH : out.priority);
        t.setIntent(nlu.intent());
        t.setSummary(customer.getName() + " (" + nlu.intent().toLowerCase().replace('_', ' ') + "): \"" + abbreviate(maskedText, 160) + "\"");
        t.setRootCause(out.rootCause);
        t.setSuggestedAction(queue == TicketQueue.HELP_DESK && out.alsoHelpDesk ? "REVERSE_DUPLICATE" : out.suggestedAction);
        t.setAmount(out.amount);
        t.setTrustScore(customer.getTrustScore());
        t.setSuggestedReply(suggestedAgentReply(out));
        if (out.risk != null) {
            t.setRiskScore(out.risk.score());
            t.setRiskBreakdown(out.risk.signals().stream().map(s -> (s.points() >= 0 ? "+" : "") + s.points() + " " + s.label()).collect(Collectors.joining("\n")));
        }
        t.setRefundId(out.refundId);
        t.setPaymentId(out.duplicatePaymentId);
        return tickets.open(t);
    }

    private String suggestedAgentReply(Outcome out) {
        String amt = out.amount == null ? "" : "$" + money(out.amount);
        return switch (out.suggestedAction == null ? "NONE" : out.suggestedAction) {
            case "APPROVE_REFUND" -> "Thanks for your patience. I've reviewed your case and approved a refund of " + amt + ". It will reach your original payment method within 3 to 5 business days.";
            case "RESHIP" -> "Thanks for waiting. The carrier couldn't locate your package, so we've shipped a replacement at no cost. You'll get new tracking by email shortly.";
            case "REVERSE_DUPLICATE" -> "The duplicate charge of " + amt + " has been reversed. You'll see it drop off your statement within 3 to 5 business days. Sorry for the trouble!";
            case "RETRY_REFUND", "SCAN_RETURN_AND_RELEASE_REFUND", "CHECK_REFUND" -> "Good news: your refund of " + amt + " has now been released and should reach you within 3 to 5 business days.";
            case "DENY_AND_FLAG", "FLAG_ACCOUNT", "REVIEW_ACCOUNT" -> "After reviewing your request, we're unable to approve a refund for this claim. If you have additional documentation, please reply with it.";
            default -> "Thanks for your patience. Our team has resolved the issue on your order.";
        };
    }

    // =====================================================================================
    // Helpers
    // =====================================================================================

    static final class Outcome {
        String decision;
        String rule;
        String rootCause;
        String draft;
        TicketQueue queue;
        Priority priority = Priority.MEDIUM;
        String suggestedAction;
        BigDecimal amount;
        Long refundId;
        Long duplicatePaymentId;
        boolean autoRefund;
        boolean templateOnly;
        boolean alsoHelpDesk;
        RiskAssessment risk;
        final Map<String, Object> facts = new LinkedHashMap<>();
    }

    public record CustomerFacts(long accountAgeDays, int orders12m, int refunded12m, int claims30d) { }

    private CustomerFacts facts(Customer c, List<CustomerOrder> myOrders) {
        Instant yearAgo = Instant.now().minus(Duration.ofDays(365));
        List<CustomerOrder> recent = myOrders.stream().filter(o -> o.getCreatedAt().isAfter(yearAgo)).toList();
        List<Long> ids = recent.stream().map(CustomerOrder::getId).toList();
        List<Refund> rs = ids.isEmpty() ? List.of() : refunds.findByOrderIdIn(ids);
        int refundedOrders = (int) rs.stream().map(Refund::getOrderId).distinct().count();
        int claims30 = (int) rs.stream().filter(r -> r.getCreatedAt().isAfter(Instant.now().minus(Duration.ofDays(30)))).count();
        // Live sandbox rows + the customer's summarised history from before the sandbox.
        return new CustomerFacts(Duration.between(c.getCreatedAt(), Instant.now()).toDays(),
                recent.size() + c.getPastOrders12m(), refundedOrders + c.getPastReturns12m(), claims30 + c.getPastClaims30d());
    }

    private CustomerOrder pickOrder(String intent, List<CustomerOrder> myOrders) {
        if (myOrders.isEmpty()) return null;
        for (CustomerOrder o : myOrders) {
            boolean match = switch (intent) {
                case "REFUND_STATUS" -> !refunds.findByOrderIdOrderByIdAsc(o.getId()).isEmpty();
                case "DOUBLE_CHARGE" -> payments.findByOrderIdOrderByIdAsc(o.getId()).stream().filter(p -> p.getStatus() == PaymentStatus.CAPTURED).count() > 1;
                case "NOT_RECEIVED", "ORDER_STATUS" -> o.getStatus() == OrderStatus.SHIPPED || o.getStatus() == OrderStatus.DELIVERED;
                case "DAMAGED_ITEM", "REFUND_REQUEST" -> o.getStatus() == OrderStatus.DELIVERED;
                default -> true;
            };
            if (match) return o;
        }
        return myOrders.get(0);
    }

    private Optional<NluResult> parseNlu(String raw, NluResult fallback) {
        try {
            String s = raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1);
            JsonNode n = json.readTree(s);
            String intent = n.path("intent").asString("GENERAL");
            if (!NluResult.INTENTS.contains(intent)) return Optional.empty();
            Long orderId = n.hasNonNull("orderId") ? n.get("orderId").asLong() : null;
            BigDecimal amount = n.hasNonNull("amount") ? new BigDecimal(n.get("amount").asString()) : null;
            return Optional.of(new NluResult(intent, orderId, amount,
                    n.path("photoProvided").asBoolean(fallback.photoProvided()),
                    n.path("angry").asBoolean(fallback.angry()),
                    n.path("confidence").asDouble(0.9), "llm"));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /** Everything the system knows about this customer, sent to the LLM so it can answer from real data. */
    private Map<String, Object> customerContext(Customer c, List<CustomerOrder> myOrders) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("customer", Map.of("firstName", c.getName().split(" ")[0], "customerSinceDays",
                Duration.between(c.getCreatedAt(), Instant.now()).toDays(), "vip", c.isVip()));
        List<Map<String, Object>> os = new ArrayList<>();
        for (CustomerOrder o : myOrders) {
            Map<String, Object> om = orderView(o);
            om.put("payments", payments.findByOrderIdOrderByIdAsc(o.getId()).stream()
                    .map(p -> Map.of("amount", p.getAmount(), "status", p.getStatus(), "method", p.getMethod())).toList());
            om.put("shipments", shipments.findByOrderIdOrderByIdAsc(o.getId()).stream()
                    .map(sh -> Map.of("carrier", sh.getCarrier(), "tracking", sh.getTrackingNo(), "status", sh.getStatus(),
                            "proofOfDelivery", sh.getProofOfDelivery(), "lastScan", DAY.format(sh.getLastScanAt()),
                            "lastScanLocation", String.valueOf(sh.getLastScanLocation()))).toList());
            om.put("refunds", refunds.findByOrderIdOrderByIdAsc(o.getId()).stream()
                    .map(r -> Map.of("amount", r.getAmount(), "status", r.getStatus())).toList());
            os.add(om);
        }
        m.put("orders", os);
        return m;
    }

    private Map<String, Object> llmView(LlmCall c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("model", c.model());
        m.put("system", c.system());
        m.put("prompt", c.prompt());
        m.put("response", c.response());
        m.put("inputTokens", c.inputTokens());
        m.put("outputTokens", c.outputTokens());
        m.put("latencyMs", c.latencyMs());
        m.put("costUsd", c.costUsd());
        return m;
    }

    private static Map<String, Object> tool(String name, Object args, String sql, Object result) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tool", name);
        m.put("args", args);
        m.put("sql", sql);
        m.put("result", result);
        return m;
    }

    private Map<String, Object> customerView(Customer c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("email", "[EMAIL]");
        m.put("createdAt", c.getCreatedAt());
        m.put("trustScore", c.getTrustScore());
        m.put("flagged", c.isFlagged());
        m.put("vip", c.isVip());
        return m;
    }

    private Map<String, Object> orderView(CustomerOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("item", o.getItem());
        m.put("amount", o.getAmount());
        m.put("status", o.getStatus());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    private static String summarizePayments(List<Payment> ps) {
        if (ps.isEmpty()) return "No payments";
        return ps.stream().map(p -> "$" + p.getAmount() + " " + p.getStatus()).collect(Collectors.joining(", "));
    }

    private void saveChat(String conversationId, Long customerId, ChatRole role, String text) {
        ChatMessage m = new ChatMessage();
        m.setConversationId(conversationId);
        m.setCustomerId(customerId);
        m.setRole(role);
        m.setText(text);
        m.setCreatedAt(Instant.now());
        chat.save(m);
        tracker.inserted("chat_messages", m.getId(), m);
    }

    private static <T> List<T> lastN(List<T> l, int n) {
        return l.subList(Math.max(0, l.size() - n), l.size());
    }

    private static String topSignals(RiskAssessment ra) {
        return ra.signals().stream().filter(s -> s.points() > 0)
                .sorted(Comparator.comparingInt(RiskAssessment.Signal::points).reversed())
                .limit(3).map(RiskAssessment.Signal::label).collect(Collectors.joining(", "));
    }

    private static Priority bump(Priority p) {
        return p == Priority.CRITICAL ? p : Priority.values()[p.ordinal() + 1];
    }

    private static long daysSince(Instant t) {
        return t == null ? 0 : Duration.between(t, Instant.now()).toDays();
    }

    private static String abbreviate(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }

    static String money(BigDecimal v) {
        return v == null ? "0.00" : v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
