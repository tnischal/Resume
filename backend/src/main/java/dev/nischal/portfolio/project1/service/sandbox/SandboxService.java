package dev.nischal.portfolio.project1.service.sandbox;

import dev.nischal.portfolio.project1.dto.response.ResetResult;
import dev.nischal.portfolio.project1.dto.response.Scenario;

import java.util.List;

/** The playground sandbox: demo data that any visitor can change and reset. */
public interface SandboxService {

    /** Wipes every table and seeds the demo personas, live shoppers and some warm-up traffic. */
    ResetResult reset();

    /** One-click demo conversations shown as chips in the playground. */
    List<Scenario> scenarios();
}
