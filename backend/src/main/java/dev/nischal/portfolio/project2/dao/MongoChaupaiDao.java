package dev.nischal.portfolio.project2.dao;

import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import dev.nischal.portfolio.project2.repo.VerseCorpusRepository;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.util.RegexEscaper;
import org.springframework.data.domain.Sort;
import org.bson.Document;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.TypedAggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * MongoDB implementation of {@link ChaupaiReadRepository} and {@link VerseCorpusRepository}.
 * <p>
 * Every query uses an explicit field projection, so {@code orgMeaning} is never read from the database.
 */
@Repository
public class MongoChaupaiDao implements ChaupaiReadRepository, VerseCorpusRepository {

    private static final String F_SEARCH_ID = "searchId";
    private static final String F_BOOK_ID = "bookId";
    private static final String F_PRAKARAN_ID = "prakaranId";
    private static final String F_CHAUPAI_ID = "chaupaiId";
    private static final String F_DEVANAGARI = "chaupai";
    private static final String F_ENGLISH = "chaupaiInEnglish";
    private static final String F_GUJARATI = "chaupaiInGujarati";

    private final MongoGateway mongo;

    public MongoChaupaiDao(MongoGateway mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<Chaupai> findCatalogRows() {
        // Only real verses (chaupaiId >= 1) count, so a chapter made only of heading rows is not listed.
        Query query = new Query(Criteria.where(F_CHAUPAI_ID).gte(1));
        query.fields().include(F_SEARCH_ID, F_BOOK_ID, "bookName", F_PRAKARAN_ID, "prakaranName");
        query.with(Sort.by(Sort.Direction.ASC, F_SEARCH_ID));
        return mongo.template().find(query, Chaupai.class);
    }

    @Override
    public List<Chaupai> findChapterVerses(int bookId, int prakaranId, Language explanation) {
        Query query = new Query(Criteria.where(F_BOOK_ID).is(bookId).and(F_PRAKARAN_ID).is(prakaranId)
                .and(F_CHAUPAI_ID).gte(1));
        query.fields().include(F_SEARCH_ID, F_DEVANAGARI, F_ENGLISH, F_GUJARATI, F_BOOK_ID, F_PRAKARAN_ID, "chaupaiId",
                "englishMeaning", "nepaliMeaning", "hindiMeaning", "gujaratiMeaning");
        if (explanation != null) {
            query.fields().include(explanation.getExplanationField());
        }
        query.with(Sort.by(Sort.Direction.ASC, F_SEARCH_ID));
        return mongo.template().find(query, Chaupai.class);
    }

    @Override
    public List<Chaupai> searchVerses(String keyword, Integer bookId, int offset, int limit) {
        Query query = new Query(keywordCriteria(keyword, bookId));
        query.fields().include(F_SEARCH_ID, F_DEVANAGARI, F_ENGLISH, F_GUJARATI, F_BOOK_ID, "bookName", F_PRAKARAN_ID,
                "chaupaiId");
        query.with(Sort.by(Sort.Direction.ASC, F_SEARCH_ID));
        query.skip(offset);
        query.limit(limit);
        return mongo.template().find(query, Chaupai.class);
    }

    @Override
    public long countSearchMatches(String keyword, Integer bookId) {
        return mongo.template().count(new Query(keywordCriteria(keyword, bookId)), Chaupai.class);
    }

    @Override
    public Map<Integer, Long> countMatchesByBook(String keyword) {
        TypedAggregation<Chaupai> aggregation = Aggregation.newAggregation(Chaupai.class,
                Aggregation.match(keywordCriteria(keyword, null)),
                Aggregation.group(F_BOOK_ID).count().as("count"),
                Aggregation.sort(Sort.Direction.ASC, "_id"));
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (Document row : mongo.template().aggregate(aggregation, Document.class).getMappedResults()) {
            Object id = row.get("_id");
            Object count = row.get("count");
            if (id instanceof Number bookId && count instanceof Number n) {
                counts.put(bookId.intValue(), n.longValue());
            }
        }
        return counts;
    }

    @Override
    public boolean hasText(String field) {
        Query query = new Query(Criteria.where(field).exists(true).nin("", "None"));
        return mongo.template().exists(query, Chaupai.class);
    }

    @Override
    public void forEachVerse(Consumer<Chaupai> action) {
        Query query = versesWithMeaning(new Criteria());
        query.cursorBatchSize(1_000);
        try (Stream<Chaupai> verses = mongo.template().stream(query, Chaupai.class)) {
            verses.forEach(action);
        }
    }

    @Override
    public long countVerses() {
        return mongo.template().count(versesWithMeaning(new Criteria()), Chaupai.class);
    }

    @Override
    public List<Chaupai> findByIds(Collection<String> ids) {
        return mongo.template().find(versesWithMeaning(Criteria.where("_id").in(ids)), Chaupai.class);
    }

    private static Query versesWithMeaning(Criteria criteria) {
        Query query = new Query(criteria.and(F_PRAKARAN_ID).gte(1).and(F_CHAUPAI_ID).gte(1));
        query.fields().include(F_DEVANAGARI, F_ENGLISH, F_BOOK_ID, "bookName", F_PRAKARAN_ID, "prakaranName",
                F_CHAUPAI_ID, "englishMeaning", "hindiMeaning", "nepaliMeaning",
                "englishExplanation", "hindiExplanation");
        return query;
    }

    /** The word may be typed in Devanagari, English (Roman letters) or Gujarati: all three texts are searched. */
    private Criteria keywordCriteria(String keyword, Integer bookId) {
        // Escape user input so it is matched literally (no regex injection), case-insensitive for English.
        Pattern pattern = Pattern.compile(RegexEscaper.escape(keyword),
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        List<Criteria> all = new ArrayList<>();
        all.add(new Criteria().orOperator(
                Criteria.where(F_DEVANAGARI).regex(pattern),
                Criteria.where(F_ENGLISH).regex(pattern),
                Criteria.where(F_GUJARATI).regex(pattern)));
        all.add(Criteria.where(F_PRAKARAN_ID).gte(1));
        all.add(Criteria.where(F_CHAUPAI_ID).gte(1));
        if (bookId != null) {
            all.add(Criteria.where(F_BOOK_ID).is(bookId));
        }
        return new Criteria().andOperator(all.toArray(new Criteria[0]));
    }
}
