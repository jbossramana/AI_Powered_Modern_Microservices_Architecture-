package com.example.savings.loan;

import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.stereotype.Service;

/**
 * Runs the Drools rules engine — and ONLY the rules engine — to reach an
 * eligibility verdict. This class deliberately contains zero eligibility
 * LOGIC of its own; it just inserts facts, fires rules, and reads back
 * whatever the rules decided. If you're looking for the actual approve/
 * reject criteria, they're not here — see loan-eligibility.drl.
 */
@Service
public class LoanEligibilityService {

    private final KieContainer kieContainer;

    public LoanEligibilityService(KieContainer kieContainer) {
        this.kieContainer = kieContainer;
    }

    public LoanDecision evaluate(LoanApplication application) {
        // A fresh session per evaluation -- see DroolsConfig's Javadoc for why.
        KieSession kieSession = kieContainer.newKieSession();
        try {
            LoanDecision decision = new LoanDecision();
            kieSession.insert(application);
            kieSession.insert(decision);
            kieSession.fireAllRules();
            return decision;
        } finally {
            kieSession.dispose();
        }
    }
}
