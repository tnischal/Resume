package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MeaningAvailabilityTest {

    private final ChaupaiReadRepository repository = mock(ChaupaiReadRepository.class);
    private final MeaningAvailability availability = new MeaningAvailability(repository);

    @Test
    void offersOnlyLanguagesThatHaveText() {
        when(repository.hasText("englishMeaning")).thenReturn(true);
        when(repository.hasText("nepaliMeaning")).thenReturn(true);
        when(repository.hasText("hindiMeaning")).thenReturn(true);
        when(repository.hasText("gujaratiMeaning")).thenReturn(false);

        assertEquals(List.of("EN", "NE", "HI"), availability.available());
    }

    @Test
    void picksUpGujaratiAsSoonAsItHasData() {
        when(repository.hasText("englishMeaning")).thenReturn(true);
        when(repository.hasText("nepaliMeaning")).thenReturn(true);
        when(repository.hasText("hindiMeaning")).thenReturn(true);
        when(repository.hasText("gujaratiMeaning")).thenReturn(true);

        assertEquals(List.of("EN", "NE", "HI", "GU"), availability.available());
    }

    @Test
    void listsExplanationLanguagesSeparatelyFromMeanings() {
        when(repository.hasText("englishMeaning")).thenReturn(true);
        when(repository.hasText("nepaliExplanation")).thenReturn(true);
        when(repository.hasText("hindiExplanation")).thenReturn(true);

        assertEquals(List.of("EN"), availability.available());
        assertEquals(List.of("NE", "HI"), availability.explained());
    }
}
