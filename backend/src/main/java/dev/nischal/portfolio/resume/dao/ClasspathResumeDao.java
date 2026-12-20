package dev.nischal.portfolio.resume.dao;

import dev.nischal.portfolio.resume.dto.ResumeDto;
import dev.nischal.portfolio.resume.repo.ResumeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** Reads {@code resume/resume.json} from the classpath. Edit that file to update the homepage. */
@Repository
public class ClasspathResumeDao implements ResumeRepository {

    private final Resource source;
    private final JsonMapper mapper;

    public ClasspathResumeDao(@Value("classpath:resume/resume.json") Resource source, JsonMapper mapper) {
        this.source = source;
        this.mapper = mapper;
    }

    @Override
    public ResumeDto load() {
        try (InputStream in = source.getInputStream()) {
            return mapper.readValue(in, ResumeDto.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read resume.json", e);
        }
    }
}
