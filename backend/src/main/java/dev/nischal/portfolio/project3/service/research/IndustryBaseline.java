package dev.nischal.portfolio.project3.service.research;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A rule-based starting point for the company standards profile, used when no LLM is configured: well-known
 * regulations and frameworks by industry keyword. Always to be confirmed by the BA.
 */
@Component
public class IndustryBaseline {

    private static final Map<List<String>, List<String>> REGULATIONS = new LinkedHashMap<>();

    static {
        REGULATIONS.put(List.of("bank", "credit union", "lending", "loan", "finance", "fintech", "payment", "insurance"),
                List.of("SOX (financial reporting controls), for listed companies", "PCI DSS, wherever card data is stored, processed or sent",
                        "AML/KYC rules (for example the US Bank Secrecy Act, EU AML directives)", "Fair lending and consumer protection rules",
                        "GLBA (US) or GDPR (EU) for customer financial data", "Model risk management guidance for credit models"));
        REGULATIONS.put(List.of("health", "hospital", "clinic", "pharma", "medical"),
                List.of("HIPAA privacy and security rules (US)", "HL7 / FHIR for clinical data exchange", "FDA 21 CFR Part 11 for electronic records",
                        "GDPR special-category data rules (EU)"));
        REGULATIONS.put(List.of("retail", "e-commerce", "ecommerce", "shop"),
                List.of("PCI DSS for card payments", "Consumer protection and returns law", "GDPR / CCPA for customer data", "WCAG 2.2 AA accessibility"));
        REGULATIONS.put(List.of("government", "public sector", "federal"),
                List.of("FedRAMP / FISMA for cloud and systems", "Section 508 / WCAG accessibility", "Records retention and FOIA rules"));
        REGULATIONS.put(List.of("telecom", "telco"), List.of("CPNI rules for customer data", "Lawful intercept obligations", "GDPR / CCPA"));
    }

    public String profile(String company, String industry, String region, String methodology) {
        String key = ((industry == null ? "" : industry) + " " + (company == null ? "" : company)).toLowerCase(Locale.ROOT);
        List<String> regs = REGULATIONS.entrySet().stream().filter(e -> e.getKey().stream().anyMatch(key::contains))
                .flatMap(e -> e.getValue().stream()).distinct().toList();
        StringBuilder sb = new StringBuilder();
        sb.append("## Company Snapshot\n- ").append(company).append(industry == null || industry.isBlank() ? "" : ", " + industry)
                .append(region == null || region.isBlank() ? "" : ", " + region).append(" (from your profile)\n\n");
        sb.append("## Regulations and Compliance\n");
        if (regs.isEmpty()) sb.append("- GDPR / CCPA for any personal data (Inferred)\n");
        regs.forEach(r -> sb.append("- ").append(r).append(" (Inferred)\n"));
        sb.append("\n## Industry Standards and Frameworks\n- IIBA BABOK v3 knowledge areas and techniques (Inferred)\n")
                .append("- ISO/IEC/IEEE 29148 for requirements quality (Inferred)\n- BPMN 2.0 for process models (Inferred)\n\n");
        sb.append("## Delivery Methodology and Artefacts\n- ")
                .append(methodology == null || methodology.isBlank() ? "Agile Scrum assumed: epics, user stories, acceptance criteria" : methodology)
                .append(" (from your profile)\n\n");
        sb.append("## Documentation Conventions\n- Unique requirement IDs (BR-, FR-, NFR-, US-, TC-) with traceability (Inferred)\n")
                .append("- Version history and sign-off on BRD and FRD (Inferred)\n\n");
        sb.append("## Guardrails for AI-Generated Documents\n- No real customer data or credentials in documents\n")
                .append("- Mark unknowns as TBD; never invent facts\n- A human BA reviews and approves every deliverable\n\n");
        sb.append("## Things to Confirm with Your Team\n- Official document templates and approval workflow\n- Which regulations are in scope for this initiative\n");
        return sb.toString();
    }
}
