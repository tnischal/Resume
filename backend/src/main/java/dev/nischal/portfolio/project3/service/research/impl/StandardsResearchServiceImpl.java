package dev.nischal.portfolio.project3.service.research.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.llm.LlmRequest;
import dev.nischal.portfolio.common.web.SseStreamer.EventSink;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.KnowledgeDao;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.dto.response.StandardsResult;
import dev.nischal.portfolio.project3.entity.BaProfile;
import dev.nischal.portfolio.project3.entity.KnowledgeDoc;
import dev.nischal.portfolio.project3.entity.enums.DocKind;
import dev.nischal.portfolio.project3.service.generation.Prompts;
import dev.nischal.portfolio.project3.service.generation.RunTrace;
import dev.nischal.portfolio.project3.service.research.IndustryBaseline;
import dev.nischal.portfolio.project3.service.research.StandardsResearchService;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class StandardsResearchServiceImpl implements StandardsResearchService {

    private static final int MAX_TOKENS = 4000;
    private static final int MAX_DOC_EXCERPT = 1500;

    private final ProfileDao profiles;
    private final KnowledgeDao knowledge;
    private final LlmClient llm;
    private final IndustryBaseline baseline;

    public StandardsResearchServiceImpl(ProfileDao profiles, KnowledgeDao knowledge, LlmClient llm, IndustryBaseline baseline) {
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.llm = llm;
        this.baseline = baseline;
    }

    @Override
    public StandardsResult research(WorkspaceId ws, EventSink sink) {
        BaProfile p = profiles.find(ws).filter(Project3Mapper::isComplete)
                .orElseThrow(() -> new BusinessRuleException("Save your profile (name and company) first."));
        RunTrace trace = new RunTrace(sink, List.of());
        String prompt = prompt(p, ws);
        trace.step(RunTrace.SYSTEM, "Research brief", "Company, industry, region, methodology and your own standards documents.",
                Map.of("prompt", prompt));
        if (!llm.available()) {
            String md = baseline.profile(p.getCompany(), p.getIndustry(), p.getRegion(), p.getMethodology());
            trace.step(RunTrace.SYSTEM, "Industry baseline (no LLM)", "Rule-based list of well-known regulations and frameworks.", null);
            return new StandardsResult(md, "industry baseline (no LLM)", llm.model(), 0);
        }
        Optional<LlmCall> web = llm.complete(LlmRequest.text(Prompts.researchSystem(true), prompt, MAX_TOKENS).withWebSearch());
        if (web.isPresent()) {
            trace.record(web.get());
            trace.step(RunTrace.LLM, "Web research", "The model searched the web and cited its sources.", web.get().traceView());
            return new StandardsResult(web.get().response(), "web search", web.get().model(), web.get().costUsd());
        }
        trace.step(RunTrace.SYSTEM, "Web search unavailable", "Falling back to the model's general knowledge.", null);
        Optional<LlmCall> plain = llm.complete(LlmRequest.text(Prompts.researchSystem(false), prompt, MAX_TOKENS));
        if (plain.isPresent()) {
            trace.record(plain.get());
            trace.step(RunTrace.LLM, "Model knowledge", "Written from general knowledge, without live sources.", plain.get().traceView());
            return new StandardsResult(plain.get().response(), "model knowledge", plain.get().model(), plain.get().costUsd());
        }
        return new StandardsResult(baseline.profile(p.getCompany(), p.getIndustry(), p.getRegion(), p.getMethodology()),
                "industry baseline (no LLM)", llm.model(), 0);
    }

    private String prompt(BaProfile p, WorkspaceId ws) {
        StringBuilder sb = new StringBuilder("Company: ").append(p.getCompany())
                .append("\nIndustry: ").append(orUnknown(p.getIndustry()))
                .append("\nRegion: ").append(orUnknown(p.getRegion()))
                .append("\nMethodology the BA uses: ").append(orUnknown(p.getMethodology()))
                .append("\nTools: ").append(orUnknown(p.getTools()))
                .append("\nBA seniority: ").append(p.getRoleLevel());
        List<KnowledgeDoc> own = knowledge.docs(ws).stream()
                .filter(d -> d.getKind() == DocKind.STANDARD || d.getKind() == DocKind.POLICY || d.getKind() == DocKind.TEMPLATE).toList();
        if (!own.isEmpty()) {
            sb.append("\n\nThe BA's own company documents (they take priority over anything found online):");
            for (KnowledgeDoc d : own) {
                String c = d.getContent();
                sb.append("\n--- ").append(d.getKind()).append(": ").append(d.getTitle()).append(" ---\n")
                        .append(c.length() > MAX_DOC_EXCERPT ? c.substring(0, MAX_DOC_EXCERPT) + " [...]" : c);
            }
        }
        return sb.toString();
    }

    private static String orUnknown(String s) {
        return s == null || s.isBlank() ? "not given" : s;
    }
}
