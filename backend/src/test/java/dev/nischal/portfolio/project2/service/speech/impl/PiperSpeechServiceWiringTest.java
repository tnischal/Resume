package dev.nischal.portfolio.project2.service.speech.impl;

import tools.jackson.databind.json.JsonMapper;
import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.service.speech.SpeechService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/** Spring must be able to build the service on its own (it has two constructors, so one is marked @Autowired). */
class PiperSpeechServiceWiringTest {

    @Test
    void springCanCreateTheService() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(ReaderProperties.class);
            context.registerBean(JsonMapper.class);
            context.registerBean(PiperSpeechService.class);
            context.refresh();

            SpeechService service = context.getBean(SpeechService.class);
            assertThat(service.status().available()).isFalse();   // no TTS_URL set → device voices are used
        }
    }
}
