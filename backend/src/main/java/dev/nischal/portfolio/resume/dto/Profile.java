package dev.nischal.portfolio.resume.dto;

/** Header of the resume. The phone number is deliberately not part of the public site. */
public record Profile(String name, String title, String location, String email, String linkedin, String tagline, String summary) {
}
