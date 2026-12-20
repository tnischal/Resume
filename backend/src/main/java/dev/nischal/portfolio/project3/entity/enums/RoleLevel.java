package dev.nischal.portfolio.project3.entity.enums;

/** Seniority derived from years of BA experience; it changes the depth and tone of every output. */
public enum RoleLevel {
    JUNIOR(0, "Explain the why behind each section briefly, add short coaching notes, and keep the structure simple."),
    MID(3, "Write complete, practical documents. Point out risks and dependencies a mid-level BA should raise."),
    SENIOR(7, "Be concise and decision-oriented. Emphasise trade-offs, risks, stakeholder impact and measurable outcomes."),
    LEAD(12, "Write at portfolio level: strategic alignment, governance, cross-team dependencies and executive-ready summaries.");

    private final int minYears;
    private final String guidance;

    RoleLevel(int minYears, String guidance) {
        this.minYears = minYears;
        this.guidance = guidance;
    }

    public String guidance() {
        return guidance;
    }

    public static RoleLevel fromYears(double years) {
        RoleLevel level = JUNIOR;
        for (RoleLevel l : values()) if (years >= l.minYears) level = l;
        return level;
    }
}
