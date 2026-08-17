package com.example.savings.framework;

import com.example.savings.adapter.out.ai.SpringAiReasoningAdapter;
import com.example.savings.adapter.out.persistence.SimulatedAccountDataAdapter;
import com.example.savings.adapter.out.risk.SimpleRiskCheckAdapter;
import com.example.savings.usecase.InvestigateAccountUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * THE dependency-injection wiring point, and the ONLY place in this whole
 * project that both (a) knows InvestigateAccountUseCase is a concrete class
 * and (b) knows which concrete adapters satisfy its port dependencies. The
 * use case itself carries no @Component/@Service annotation — deliberately
 * — so its source file has zero Spring imports at all (see its Javadoc).
 * This @Configuration class is where "wire the pure use case into the
 * Spring context" happens instead, keeping that concern in the framework
 * layer where Clean Architecture says it belongs.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public InvestigateAccountUseCase investigateAccountUseCase(
            SpringAiReasoningAdapter reasoningAdapter,
            SimulatedAccountDataAdapter accountDataAdapter,
            SimpleRiskCheckAdapter riskCheckAdapter,
            @Value("${agent.max-iterations}") int maxIterations) {

        return new InvestigateAccountUseCase(reasoningAdapter, accountDataAdapter, riskCheckAdapter, maxIterations);
    }
}
