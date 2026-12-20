package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.dto.rag.AskAnswer;
import dev.nischal.portfolio.project2.dto.rag.RagStep;

import java.util.function.Consumer;

/** Answers a question from the scripture: retrieve the most relevant chaupais, then let the LLM write from them. */
public interface AskService {

    /** @param onStep receives every step as it completes */
    AskAnswer ask(String question, Consumer<RagStep> onStep);
}
