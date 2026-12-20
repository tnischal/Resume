package dev.nischal.portfolio.project3.entity;

import dev.nischal.portfolio.project3.entity.enums.RoleLevel;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** The BA this workspace belongs to, and the company standards the agent works by. One per workspace. */
@Entity
@Table(name = "p3_profiles", uniqueConstraints = @UniqueConstraint(columnNames = "workspaceId"))
@Getter @Setter @NoArgsConstructor
public class BaProfile extends Project3Entity {
    private String name;
    private double yearsExperience;
    @Enumerated(EnumType.STRING)
    private RoleLevel roleLevel = RoleLevel.JUNIOR;
    private String jobTitle;
    private String company;
    private String industry;
    private String region;
    /** Agile (Scrum/Kanban), Waterfall, SAFe, Hybrid. */
    private String methodology;
    /** Comma-separated: Jira, Confluence, Visio... */
    @Column(length = 500)
    private String tools;
    @Column(length = 2000)
    private String notes;
    /** Company standards the BA works by: researched on the web, then reviewed and edited by the BA. Markdown. */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String standardsProfile;
    private Instant standardsUpdatedAt;
    /** Last activity in the workspace, for the retention clean-up. */
    private Instant lastActiveAt;
}
