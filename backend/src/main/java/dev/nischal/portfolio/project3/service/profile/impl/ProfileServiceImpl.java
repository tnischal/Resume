package dev.nischal.portfolio.project3.service.profile.impl;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.dto.request.ProfileRequest;
import dev.nischal.portfolio.project3.dto.response.ProfileDto;
import dev.nischal.portfolio.project3.entity.enums.RoleLevel;
import dev.nischal.portfolio.project3.service.profile.ProfileService;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class ProfileServiceImpl implements ProfileService {

    private final ProfileDao dao;
    private final Project3Mapper mapper;

    public ProfileServiceImpl(ProfileDao dao, Project3Mapper mapper) {
        this.dao = dao;
        this.mapper = mapper;
    }

    @Override
    public Optional<ProfileDto> get(WorkspaceId ws) {
        return dao.find(ws).map(mapper::profile);
    }

    @Override
    public ProfileDto save(WorkspaceId ws, ProfileRequest r) {
        return mapper.profile(dao.upsert(ws, p -> {
            p.setName(r.name().strip());
            p.setYearsExperience(r.yearsExperience());
            p.setRoleLevel(RoleLevel.fromYears(r.yearsExperience()));
            p.setJobTitle(r.jobTitle());
            p.setCompany(r.company().strip());
            p.setIndustry(r.industry());
            p.setRegion(r.region());
            p.setMethodology(r.methodology());
            p.setTools(r.tools());
            p.setNotes(r.notes());
        }));
    }

    @Override
    public ProfileDto saveStandards(WorkspaceId ws, String markdown) {
        return mapper.profile(dao.upsert(ws, p -> {
            p.setStandardsProfile(markdown.strip());
            p.setStandardsUpdatedAt(Instant.now());
        }));
    }
}
