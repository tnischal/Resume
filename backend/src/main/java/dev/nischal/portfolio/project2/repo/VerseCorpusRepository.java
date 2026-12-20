package dev.nischal.portfolio.project2.repo;

import dev.nischal.portfolio.project2.entity.Chaupai;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** The verses as a searchable corpus: what retrieval (RAG) needs, kept apart from the reader's queries. */
public interface VerseCorpusRepository {

    /** Streams every real verse (no heading rows) with its meanings and explanations. */
    void forEachVerse(Consumer<Chaupai> action);

    /** How many real verses there are. */
    long countVerses();

    /** The verses with these ids, in no particular order. */
    List<Chaupai> findByIds(Collection<String> ids);
}
