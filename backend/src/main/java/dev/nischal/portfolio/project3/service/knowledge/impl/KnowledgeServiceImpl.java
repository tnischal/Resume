package dev.nischal.portfolio.project3.service.knowledge.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.KnowledgeDao;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.dto.request.DocRequest;
import dev.nischal.portfolio.project3.dto.response.KnowledgeDocDto;
import dev.nischal.portfolio.project3.entity.KnowledgeDoc;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeService;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeDao dao;
    private final ProfileDao profiles;
    private final KnowledgeIndex index;
    private final Project3Mapper mapper;
    private final BaCopilotProperties props;

    public KnowledgeServiceImpl(KnowledgeDao dao, ProfileDao profiles, KnowledgeIndex index, Project3Mapper mapper,
                                BaCopilotProperties props) {
        this.dao = dao;
        this.profiles = profiles;
        this.index = index;
        this.mapper = mapper;
        this.props = props;
    }

    @Override
    public List<KnowledgeDocDto> list(WorkspaceId ws) {
        return dao.docs(ws).stream().map(mapper::doc).toList();
    }

    @Override
    public KnowledgeDocDto add(WorkspaceId ws, DocRequest r) {
        if (r.content().length() > props.maxDocChars()) {
            throw new IllegalArgumentException("Document is too large (max " + props.maxDocChars() + " characters).");
        }
        if (dao.countDocs(ws) >= props.maxDocsPerWorkspace()) {
            throw new BusinessRuleException("This workspace already has " + props.maxDocsPerWorkspace() + " documents. Delete one first.");
        }
        profiles.touch(ws);
        KnowledgeDoc doc = new KnowledgeDoc();
        doc.setWorkspaceId(ws.value());
        doc.setTitle(r.title().strip());
        doc.setKind(r.kind());
        doc.setContent(r.content().strip());
        doc = dao.saveDoc(doc);
        doc.setChunkCount(index.index(ws, null, ChunkSource.DOCUMENT, doc.getId(), doc.getTitle(), doc.getContent()));
        return mapper.doc(dao.saveDoc(doc));
    }

    @Override
    public String content(WorkspaceId ws, Long id) {
        return dao.requireDoc(ws, id).getContent();
    }

    @Override
    public void delete(WorkspaceId ws, Long id) {
        dao.deleteDoc(dao.requireDoc(ws, id));
    }
}
