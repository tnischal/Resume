package dev.nischal.portfolio.resume.dto;

import java.util.List;

public record Job(String role, String company, String location, String period, List<String> bullets, String environment) {
}
