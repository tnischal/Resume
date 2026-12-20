package dev.nischal.portfolio.project1.service.agent.step;

import dev.nischal.portfolio.project1.service.agent.diagnosis.DiagnosisService;
import dev.nischal.portfolio.project1.service.agent.diagnosis.MoneyClaimAssessor;
import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Money claims go to the deterministic risk engine; everything else to root-cause diagnosis. */
@Component
@Order(StepOrder.ASSESSMENT)
class AssessmentStep implements PipelineStep {

    private final MoneyClaimAssessor moneyClaims;
    private final DiagnosisService diagnosis;

    AssessmentStep(MoneyClaimAssessor moneyClaims, DiagnosisService diagnosis) {
        this.moneyClaims = moneyClaims;
        this.diagnosis = diagnosis;
    }

    @Override
    public void execute(AgentContext ctx) {
        Outcome out = ctx.getNlu().isMoneyClaim() ? moneyClaims.assess(ctx) : diagnosis.diagnose(ctx);
        if (ctx.injectionDetected()) out.setTemplateOnly(true);
        ctx.setOutcome(out);
        ctx.setDecision(out.getDecision());
    }
}
