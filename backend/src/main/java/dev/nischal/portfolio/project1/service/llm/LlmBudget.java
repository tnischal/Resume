package dev.nischal.portfolio.project1.service.llm;

import dev.nischal.portfolio.project1.config.LlmProperties;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

/** Daily call budget for the LLM. Resets at midnight (server time). */
@Component
public class LlmBudget {

    private final int dailyCap;
    private final AtomicInteger callsToday = new AtomicInteger();
    private volatile LocalDate day = LocalDate.now();

    public LlmBudget(LlmProperties props) {
        this.dailyCap = props.dailyCallCap();
    }

    public boolean hasRoom() {
        rollOver();
        return callsToday.get() < dailyCap;
    }

    /** Reserves one call; false when today's budget is spent. */
    public boolean tryConsume() {
        rollOver();
        return callsToday.incrementAndGet() <= dailyCap;
    }

    private void rollOver() {
        LocalDate today = LocalDate.now();
        if (!today.equals(day)) {
            day = today;
            callsToday.set(0);
        }
    }
}
