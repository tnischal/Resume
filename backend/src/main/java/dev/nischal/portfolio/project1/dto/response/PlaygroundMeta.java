package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.service.policy.PolicyRetriever;
import dev.nischal.portfolio.project1.service.trust.TrustRules;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Static facts the UI shows: LLM status, policies, trust rules, auto-approve limits. */
public record PlaygroundMeta(boolean llmEnabled, String llmModel, List<PolicyRetriever.PolicyDoc> policies,
                             List<TrustRules.Rule> trustRules, Map<?, BigDecimal> autoApproveLimits) {
}
