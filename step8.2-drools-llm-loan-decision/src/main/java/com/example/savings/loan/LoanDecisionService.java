package com.example.savings.loan;

import org.springframework.stereotype.Service;

/**
 * Combines Drools (authoritative) and the LLM (explanatory) into one final
 * response — and the ORDER here is the entire point of this module:
 *
 *   1. Drools decides. Full stop. This step is deterministic, auditable,
 *      and complete before step 2 ever begins.
 *   2. The LLM explains what Drools already decided. It cannot see this
 *      order any other way — LoanExplanationService.explain() takes the
 *      finished LoanDecision as an input; there's no method on this class
 *      that lets an LLM response flow back into decision.approved or
 *      decision.interestRate.
 *
 * If you rewired this so the LLM ran first and Drools ran second, or so
 * the LLM's output could influence the rules' outcome, you'd have quietly
 * turned an auditable, explainable decision system into an unauditable
 * one — the model's non-determinism would now be load-bearing for actual
 * money decisions, which is precisely the failure mode this architecture
 * exists to avoid.
 */
@Service
public class LoanDecisionService {

    private final LoanApplicantProfileStore profileStore;
    private final LoanEligibilityService eligibilityService;
    private final LoanExplanationService explanationService;

    public LoanDecisionService(LoanApplicantProfileStore profileStore,
                                LoanEligibilityService eligibilityService,
                                LoanExplanationService explanationService) {
        this.profileStore = profileStore;
        this.eligibilityService = eligibilityService;
        this.explanationService = explanationService;
    }

    public record FinalLoanDecision(String accountId, double requestedAmount, boolean approved,
                                      double interestRate, boolean reviewRequired,
                                      java.util.List<String> droolsReasons, String explanation) {}

    public FinalLoanDecision decide(String accountId, double requestedAmount, String purposeNote) {
        LoanApplicantProfileStore.Profile profile = profileStore.getProfile(accountId);
        if (profile == null) {
            return new FinalLoanDecision(accountId, requestedAmount, false, 0.0, false,
                    java.util.List.of("No account found with ID " + accountId), null);
        }

        LoanApplication application = new LoanApplication();
        application.setAccountId(accountId);
        application.setRequestedAmount(requestedAmount);
        application.setAccountBalance(profile.balance());
        application.setAccountType(profile.accountType());
        application.setAccountAgeMonths(profile.accountAgeMonths());
        application.setHasFraudFlag(profile.hasFraudFlag());
        application.setMissedPaymentsLast12Months(profile.missedPaymentsLast12Months());
        application.setPurposeNote(purposeNote);

        // Step 1: Drools decides. This is final the moment this line returns.
        LoanDecision decision = eligibilityService.evaluate(application);

        // Step 2: the LLM explains what was already decided. Nothing after
        // this point can change approved, interestRate, or reviewRequired.
        String explanation = explanationService.explain(application, decision);

        return new FinalLoanDecision(accountId, requestedAmount, decision.isApproved(),
                decision.getInterestRate(), decision.isReviewRequired(),
                decision.getReasons(), explanation);
    }
}
