package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Which meaning languages (and which explanation languages) actually have text in the database. A language appears
 * in the reader as soon as its data is loaded (for example {@code gujaratiMeaning} or {@code nepaliExplanation}):
 * no code change or release is needed. The answers are remembered for a few minutes, so new data shows up without a
 * restart.
 */
@Service
public class MeaningAvailability {

    private static final long TTL_MILLIS = 5 * 60 * 1000L;

    private final ChaupaiReadRepository repository;
    private final Snapshot meanings = new Snapshot(Language::getMeaningField);
    private final Snapshot explanations = new Snapshot(Language::getExplanationField);

    public MeaningAvailability(ChaupaiReadRepository repository) {
        this.repository = repository;
    }

    /** Language codes with meanings, in display order, e.g. {@code ["EN","NE","HI"]}. */
    public List<String> available() {
        return meanings.get();
    }

    /** Language codes with explanations, in display order, e.g. {@code ["NE","HI"]}. */
    public List<String> explained() {
        return explanations.get();
    }

    /** One cached list of language codes whose field (meaning or explanation) has text. */
    private final class Snapshot {
        private final Function<Language, String> field;
        private volatile List<String> cached = List.of();
        private volatile long expiresAt = 0L;

        Snapshot(Function<Language, String> field) {
            this.field = field;
        }

        List<String> get() {
            long now = System.currentTimeMillis();
            if (now >= expiresAt) {
                List<String> codes = new ArrayList<>();
                for (Language language : Language.values()) {
                    if (repository.hasText(field.apply(language))) {
                        codes.add(language.name());
                    }
                }
                cached = List.copyOf(codes);
                expiresAt = now + TTL_MILLIS;
            }
            return cached;
        }
    }
}
