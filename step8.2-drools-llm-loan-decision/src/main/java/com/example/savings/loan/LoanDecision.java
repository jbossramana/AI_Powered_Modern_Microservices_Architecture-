package com.example.savings.loan;

import java.util.ArrayList;
import java.util.List;

/**
 * The OTHER Drools fact — starts empty, gets populated as rules fire
 * against it (a common Drools pattern: insert a mutable "result" fact
 * alongside the "input" fact, and let rules accumulate onto it).
 *
 * EVERYTHING in this class is set exclusively by DRL rules
 * (loan-eligibility.drl) — nothing in Java ever sets approved, rejected,
 * interestRate, or reviewRequired directly. This is deliberate: the
 * eligibility LOGIC lives entirely in the rules file, auditable and
 * changeable by a business analyst without touching Java code, which is
 * the whole point of using a rules engine instead of an if/switch here.
 */
public class LoanDecision {

    private boolean rejected = false;
    private boolean approved = false;
    private double interestRate = 0.0;
    private boolean reviewRequired = false;
    private final List<String> reasons = new ArrayList<>();

    public boolean isRejected() { return rejected; }
    public void setRejected(boolean rejected) { this.rejected = rejected; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }

    public double getInterestRate() { return interestRate; }
    public void setInterestRate(double interestRate) { this.interestRate = interestRate; }

    public boolean isReviewRequired() { return reviewRequired; }
    public void setReviewRequired(boolean reviewRequired) { this.reviewRequired = reviewRequired; }

    public List<String> getReasons() { return reasons; }
    public void addReason(String reason) { this.reasons.add(reason); }
}
