package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.entity.enums.RoleLevel;

import java.time.Instant;

/** @param complete true once name and company are filled in, which the agent needs before any task */
public record ProfileDto(String name, double yearsExperience, RoleLevel roleLevel, String roleGuidance, String jobTitle,
                         String company, String industry, String region, String methodology, String tools, String notes,
                         String standardsProfile, Instant standardsUpdatedAt, boolean complete) {
}
