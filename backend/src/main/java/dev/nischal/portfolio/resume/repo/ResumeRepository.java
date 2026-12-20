package dev.nischal.portfolio.resume.repo;

import dev.nischal.portfolio.resume.dto.ResumeDto;

/** Where the resume content is stored. Today a JSON file on the classpath; could be a DB table or S3 object. */
public interface ResumeRepository {

    ResumeDto load();
}
