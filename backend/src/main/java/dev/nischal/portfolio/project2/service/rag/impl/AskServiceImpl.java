package dev.nischal.portfolio.project2.service.rag.impl;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.EmbeddingClient;
import dev.nischal.portfolio.common.llm.EmbeddingResult;
import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.project2.config.RagProperties;
import dev.nischal.portfolio.project2.dto.rag.AskAnswer;
import dev.nischal.portfolio.project2.dto.rag.IndexStatus;
import dev.nischal.portfolio.project2.dto.rag.RagStep;
import dev.nischal.portfolio.project2.dto.rag.SourceVerse;
import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.repo.VerseCorpusRepository;
import dev.nischal.portfolio.project2.service.rag.AnswerPrompt;
import dev.nischal.portfolio.project2.service.rag.AskService;
import dev.nischal.portfolio.project2.service.rag.VectorIndex;
import dev.nischal.portfolio.project2.service.rag.VectorIndex.Hit;
import dev.nischal.portfolio.project2.service.rag.VerseChunker;
import dev.nischal.portfolio.project2.service.rag.VerseIndexer;
import dev.nischal.portfolio.project2.service.reader.ChaupaiMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AskServiceImpl implements AskService {

    private static final Pattern CITATION = Pattern.compile("\\[(\\d{1,3})]");

    private final EmbeddingClient embeddings;
    private final VectorIndex index;
    private final VerseIndexer indexer;
    private final VerseCorpusRepository corpus;
    private final ChaupaiMapper mapper;
    private final VerseChunker chunker;
    private final LlmClient llm;
    private final RagProperties settings;

    public AskServiceImpl(EmbeddingClient embeddings, VectorIndex index, VerseIndexer indexer,
                          VerseCorpusRepository corpus, ChaupaiMapper mapper, VerseChunker chunker, LlmClient llm,
                          RagProperties settings) {
        this.embeddings = embeddings;
        this.index = index;
        this.indexer = indexer;
        this.corpus = corpus;
        this.mapper = mapper;
        this.chunker = chunker;
        this.llm = llm;
        this.settings = settings;
    }

    @Override
    public AskAnswer ask(String rawQuestion, Consumer<RagStep> onStep) {
        long started = System.currentTimeMillis();
        String question = validated(rawQuestion);
        requireIndex();

        long t = System.currentTimeMillis();
        EmbeddingResult embedded = embeddings.embed(List.of(question));
        float[] vector = embedded.vectors().getFirst();
        onStep.accept(new RagStep("embed", "Question turned into a vector",
                "The embedding model maps the question to " + vector.length + " numbers that capture its meaning.",
                since(t), Map.of("model", embeddings.space(), "tokens", embedded.tokens(), "firstNumbers", preview(vector))));

        t = System.currentTimeMillis();
        List<Hit> hits = index.search(vector, settings.topK());
        onStep.accept(new RagStep("search", "Searched with " + index.description(),
                "The question vector is compared with the vectors of " + String.format("%,d", index.size())
                        + " chaupais: the verse, each meaning and each passage of an explanation on its own. A chaupai counts"
                        + " once, by its closest part, and the best " + hits.size() + " are kept.",
                since(t), Map.of("engine", index.description(),
                        "matchedOn", hits.stream().map(h -> VerseChunker.partOf(h.chunkId()).label()).toList(),
                        "scores", hits.stream().map(h -> round(h.score())).toList())));

        t = System.currentTimeMillis();
        List<String> readout = new ArrayList<>();
        List<SourceVerse> sources = load(hits, readout);
        onStep.accept(new RagStep("load", "Loaded the best " + sources.size() + " chaupais",
                "Each chaupai is read from MongoDB with its meanings and explanation, and all of it goes to the model.",
                since(t), Map.of("chaupais", readout)));

        t = System.currentTimeMillis();
        Optional<LlmCall> call = llm.complete(AnswerPrompt.SYSTEM, AnswerPrompt.user(question, sources), settings.maxAnswerTokens());
        onStep.accept(new RagStep("answer", call.isPresent() ? "Answer written from those chaupais" : "The answer could not be written",
                call.isPresent()
                        ? "The model gets only the question and these verses, and must cite them."
                        : "The AI model did not reply or today's limit is reached. The related chaupais are still shown.",
                since(t), call.map(LlmCall::traceView).orElse(Map.of())));

        String answer = call.map(LlmCall::response).orElse(null);
        return new AskAnswer(answer, cited(answer, sources.size()), sources, llm.model(),
                embedded.tokens() + call.map(c -> c.inputTokens() + c.outputTokens()).orElse(0L),
                embedded.costUsd() + call.map(LlmCall::costUsd).orElse(0.0),
                since(started));
    }

    private String validated(String raw) {
        String question = raw == null ? "" : raw.strip().replaceAll("\\s+", " ");
        if (question.length() < 3) throw new IllegalArgumentException("Please type a question.");
        if (question.length() > settings.maxQuestionLength()) {
            throw new IllegalArgumentException("Please keep the question under " + settings.maxQuestionLength() + " characters.");
        }
        return question;
    }

    private void requireIndex() {
        indexer.ensureStarted();
        if (index.size() > 0) return;
        IndexStatus status = indexer.status();
        throw new ServiceUnavailableException(status.message() != null ? status.message()
                : "The verses are still being prepared. Please try again in a minute.");
    }

    /** The database returns verses in any order; put them back in order of relevance and number them. */
    private List<SourceVerse> load(List<Hit> hits, List<String> readout) {
        Map<String, Chaupai> byId = corpus.findByIds(hits.stream().map(Hit::verseId).toList()).stream()
                .collect(Collectors.toMap(Chaupai::getId, Function.identity()));
        List<SourceVerse> sources = new ArrayList<>();
        for (Hit hit : hits) {
            Chaupai verse = byId.get(hit.verseId());
            if (verse == null) continue;
            SourceVerse source = mapper.toSource(verse, sources.size() + 1, round(hit.score()),
                    chunker.explanationExcerpt(verse, hit.chunkId()));
            sources.add(source);
            readout.add(reference(source) + " · matched its " + VerseChunker.partOf(hit.chunkId()).label() + " · model reads: "
                    + contents(source));
        }
        return sources;
    }

    private static List<Integer> cited(String answer, int sourceCount) {
        if (answer == null) return List.of();
        return CITATION.matcher(answer).results()
                .map(m -> Integer.parseInt(m.group(1)))
                .filter(n -> n >= 1 && n <= sourceCount)
                .distinct().sorted().toList();
    }

    private static String contents(SourceVerse v) {
        List<String> parts = new ArrayList<>(List.of("verse"));
        if (v.englishMeaning() != null) parts.add("meaning (" + v.englishMeaning().length() + " characters)");
        if (v.explanation() != null) parts.add("explanation (" + v.explanation().length() + " characters)");
        return String.join(", ", parts);
    }

    private static String reference(SourceVerse v) {
        return "[" + v.number() + "] " + v.bookName() + " " + v.prakaranId() + "." + v.chaupaiId() + " (" + v.score() + ")";
    }

    private static List<Double> preview(float[] vector) {
        List<Double> first = new ArrayList<>();
        for (int i = 0; i < Math.min(6, vector.length); i++) first.add(round(vector[i]));
        return first;
    }

    private static double round(double value) {
        return Math.round(value * 10_000) / 10_000.0;
    }

    private static long since(long start) {
        return System.currentTimeMillis() - start;
    }
}
