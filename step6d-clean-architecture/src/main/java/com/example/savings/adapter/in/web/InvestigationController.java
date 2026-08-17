package com.example.savings.adapter.in.web;

import com.example.savings.framework.orchestration.InvestigationDriver;
import com.example.savings.framework.orchestration.LangGraph4jDriver;
import com.example.savings.framework.orchestration.PlainLoopDriver;
import com.example.savings.usecase.InvestigateAccountUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * INTERFACE ADAPTER (a "primary" or "driving" adapter, in Clean
 * Architecture terms) — translates HTTP requests into calls on a driver,
 * and a driver's Result back into an HTTP response. Notice this class
 * doesn't loop, doesn't build prompts, doesn't know the iteration cap —
 * it just picks which driver to delegate to per endpoint. That's the
 * entire job of an adapter: translate at the boundary, contain no business
 * logic of its own.
 */
@RestController
@RequestMapping("/savings")
public class InvestigationController {

    private final InvestigateAccountUseCase useCase;
    private final LangGraph4jDriver langGraph4jDriver;
    private final PlainLoopDriver plainLoopDriver;

    public InvestigationController(InvestigateAccountUseCase useCase,
                                    LangGraph4jDriver langGraph4jDriver,
                                    PlainLoopDriver plainLoopDriver) {
        this.useCase = useCase;
        this.langGraph4jDriver = langGraph4jDriver;
        this.plainLoopDriver = plainLoopDriver;
    }

    /**
     * Driven by LangGraph4j.
     *
     * curl "http://localhost:8080/savings/investigate?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"
     */
    @GetMapping("/investigate")
    public InvestigationResponse investigate(@RequestParam String accountId, @RequestParam String question) {
        return runWith(langGraph4jDriver, question, accountId);
    }

    /**
     * Driven by a plain Java while loop — same use case, zero LangGraph4j
     * involvement. Compare this endpoint's results against /investigate
     * directly: they should be behaviorally equivalent, because the
     * business logic they're both driving is identical.
     *
     * curl "http://localhost:8080/savings/investigate-plain?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"
     */
    @GetMapping("/investigate-plain")
    public InvestigationResponse investigatePlain(@RequestParam String accountId, @RequestParam String question) {
        return runWith(plainLoopDriver, question, accountId);
    }

    private InvestigationResponse runWith(InvestigationDriver driver, String question, String accountId) {
        if (!useCase.accountExists(accountId)) {
            return new InvestigationResponse(question, accountId, "No account found with ID " + accountId, 0, java.util.List.of());
        }
        InvestigationDriver.Result result = driver.run(question, accountId);
        return new InvestigationResponse(question, accountId, result.finalAnswer(), result.stepsTaken(), result.actionsTaken());
    }

    public record InvestigationResponse(String question, String accountId, String finalAnswer,
                                          int stepsTaken, java.util.List<String> actionsTaken) {}
}
