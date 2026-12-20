package dev.nischal.portfolio.project3.service.sample.impl;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.KnowledgeDao;
import dev.nischal.portfolio.project3.dto.request.DocRequest;
import dev.nischal.portfolio.project3.dto.request.InitiativeRequest;
import dev.nischal.portfolio.project3.dto.request.ProfileRequest;
import dev.nischal.portfolio.project3.dto.response.InitiativeDto;
import dev.nischal.portfolio.project3.entity.enums.DocKind;
import dev.nischal.portfolio.project3.entity.enums.InputKind;
import dev.nischal.portfolio.project3.service.initiative.InitiativeService;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeService;
import dev.nischal.portfolio.project3.service.profile.ProfileService;
import dev.nischal.portfolio.project3.service.sample.SampleWorkspaceService;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

/** Everything here is fictional: the company, the people and the policies. */
@Service
public class SampleWorkspaceServiceImpl implements SampleWorkspaceService {

    static final String COMPANY = "Maple Ridge Community Bank (fictional)";

    private final ProfileService profiles;
    private final KnowledgeService knowledge;
    private final KnowledgeDao docs;
    private final InitiativeService initiatives;

    public SampleWorkspaceServiceImpl(ProfileService profiles, KnowledgeService knowledge, KnowledgeDao docs,
                                      InitiativeService initiatives) {
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.docs = docs;
        this.initiatives = initiatives;
    }

    @Override
    public InitiativeDto load(WorkspaceId ws) {
        profiles.save(ws, new ProfileRequest("Alex Morgan", 8, "Senior Business Analyst", COMPANY, "Retail banking and lending",
                "United States", "Agile (Scrum), 2-week sprints", "Jira, Confluence, Visio, SQL, Power BI",
                "I work on the digital lending squad. Our sponsor is the Head of Consumer Lending."));
        profiles.saveStandards(ws, STANDARDS);
        Set<String> existing = docs.docs(ws).stream().map(d -> d.getTitle()).collect(Collectors.toSet());
        add(ws, existing, "BA guardrails", DocKind.GUARDRAIL, GUARDRAILS);
        add(ws, existing, "Consumer lending policy (excerpt)", DocKind.POLICY, LENDING_POLICY);
        add(ws, existing, "Requirements documentation standard", DocKind.TEMPLATE, DOC_STANDARD);
        add(ws, existing, "Lending glossary", DocKind.GLOSSARY, GLOSSARY);

        InitiativeDto initiative = initiatives.create(ws, new InitiativeRequest("Digital personal loan onboarding",
                "Let existing customers apply for a personal loan in the mobile app and get a decision in minutes instead of visiting a branch."));
        initiatives.addInput(ws, initiative.id(), InputKind.TEXT, "Kick-off meeting transcript (excerpt)", KICKOFF, null);
        return initiative;
    }

    private void add(WorkspaceId ws, Set<String> existing, String title, DocKind kind, String content) {
        if (!existing.contains(title)) knowledge.add(ws, new DocRequest(title, kind, content));
    }

    private static final String STANDARDS = """
            ## Company Snapshot
            - Community bank, about 40 branches, retail deposits and consumer lending. (Inferred)

            ## Regulations and Compliance
            - Equal Credit Opportunity Act (Regulation B): adverse action notices with specific reasons. (Source: internal policy)
            - Truth in Lending Act (Regulation Z): APR and cost disclosures before acceptance. (Source: internal policy)
            - Bank Secrecy Act / AML and Customer Identification Program. (Inferred)
            - GLBA privacy and safeguards for customer financial data. (Inferred)

            ## Industry Standards and Frameworks
            - IIBA BABOK v3; BPMN 2.0 for process maps; WCAG 2.2 AA for customer-facing screens. (Source: internal standard)

            ## Delivery Methodology and Artefacts
            - Scrum, 2-week sprints. BRD signed off by the sponsor; FRD by the IT lead; stories in Jira with Given/When/Then.

            ## Documentation Conventions
            - IDs: BR-, FR-, NFR-, US-, TC-. Every FR traces to a BR, every story to an FR, every test to a story.
            - MoSCoW priority on every requirement.

            ## Guardrails for AI-Generated Documents
            - See the "BA guardrails" document.

            ## Things to Confirm with Your Team
            - Which credit bureau and decision engine are in scope.
            """;

    private static final String GUARDRAILS = """
            1. Never put real customer data, account numbers, card numbers or SSNs in any document. Use masked samples.
            2. Credit decisions must be explainable: every automated decline needs specific adverse action reasons (Reg B).
            3. Do not describe or imply decisions based on age, race, religion, sex, marital status or national origin.
            4. Interest rates, fees and limits come only from the Pricing team's rate sheet. Never invent a rate or fee.
            5. Anything legal or regulatory is guidance for review by Compliance, not a final interpretation.
            6. Mark every assumption explicitly and list unknowns as open questions.
            """;

    private static final String LENDING_POLICY = """
            Section 2. Eligibility. Applicants must be existing customers for at least 6 months, aged 18 or over, and US residents.
            Personal loans range from $2,000 to $35,000 with terms of 12 to 60 months.

            Section 3. Identity. Applicants must pass Customer Identification Program checks. Digital applicants already
            verified at account opening do not need to repeat document upload unless their ID has expired.

            Section 4. Credit decision. Automated approval is allowed when the credit score is 680 or higher, debt-to-income
            is 40% or lower and there are no delinquencies in 12 months. Scores 620 to 679 go to manual underwriting.
            Below 620 is declined with adverse action reasons sent within 30 days.

            Section 5. Disclosures. The APR, total cost and payment schedule must be shown and accepted before signing.
            E-signature is permitted under the E-SIGN Act with the customer's consent.

            Section 6. Funding. Approved loans are funded to the customer's deposit account at this bank, same day if
            signed before 5 PM Eastern.
            """;

    private static final String DOC_STANDARD = """
            BRD: sections must include objectives, scope, stakeholders, business requirements (table with ID, requirement,
            rationale, MoSCoW priority, source), assumptions, constraints, dependencies, risks and success metrics.
            FRD: "The system shall..." statements, each traced to a BR ID, with user roles and integrations.
            User stories: As a / I want / so that, Given/When/Then acceptance criteria, story points, traced to FR IDs.
            Process maps: BPMN-style swimlanes; show the as-is and to-be.
            UAT: test case ID, traced story, steps, data, expected result. Exit criteria: no open Severity 1 or 2 defects.
            """;

    private static final String GLOSSARY = """
            DTI: debt-to-income ratio. CIP: Customer Identification Program. Adverse action notice: letter explaining why
            credit was declined. Decision engine: the rules service that returns approve, refer or decline. LOS: loan
            origination system. APR: annual percentage rate.
            """;

    private static final String KICKOFF = """
            Priya (Head of Consumer Lending, sponsor): Branch visits for personal loans take 5 to 7 days end to end. We lose
            customers to fintech lenders who decide in minutes. I want existing customers to apply in the mobile app.
            Alex (BA): What does success look like?
            Priya: At least 40% of personal loan applications digital within a year, and a decision in under 10 minutes
            for most applicants.
            Marcus (IT lead): We have the mobile app, the core banking system and the loan origination system. The decision
            engine is a vendor product; we can call its API. Credit bureau pulls go through the decision engine.
            Dana (Compliance): Adverse action notices must still go out with the specific reasons. And the disclosures have
            to be accepted before e-signature.
            Priya: Manual underwriting stays for the grey zone. Underwriters need a work queue.
            Marcus: Funding to their deposit account should be automatic once signed.
            Alex: Out of scope for phase 1?
            Priya: New-to-bank customers, auto loans and co-applicants. Phase 2 maybe.
            Action: Marcus to confirm the decision engine API limits. Dana to share the disclosure templates.
            """;
}
