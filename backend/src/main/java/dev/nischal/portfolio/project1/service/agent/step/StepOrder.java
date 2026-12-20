package dev.nischal.portfolio.project1.service.agent.step;

/** Position of each step in the pipeline (gaps leave room for new steps). */
final class StepOrder {
    private StepOrder() { }

    static final int INPUT = 10;
    static final int LIVE_CHAT = 20;
    static final int GUARDRAILS = 30;
    static final int INTENT = 40;
    static final int TOOLS = 50;
    static final int POLICY = 60;
    static final int TRUST = 70;
    static final int ASSESSMENT = 80;
    static final int ROUTING = 90;
    static final int ACTIONS = 100;
    static final int REPLY = 110;
}
