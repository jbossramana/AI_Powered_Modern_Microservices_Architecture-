package com.example.savings.loan;

/**
 * A Drools FACT — plain JavaBean style (getters/setters), which is the
 * conventional shape Drools rules match against and read from. Represents
 * everything the rules engine needs to know about one loan request.
 */
public class LoanApplication {

    private String accountId;
    private double requestedAmount;
    private double accountBalance;
    private int accountAgeMonths;
    private String accountType;      // "Regular" or "Premium"
    private boolean hasFraudFlag;
    private int missedPaymentsLast12Months;
    private String purposeNote;      // free text, e.g. "home renovation" -- read by the LLM, ignored by Drools

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }

    public double getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(double requestedAmount) { this.requestedAmount = requestedAmount; }

    public double getAccountBalance() { return accountBalance; }
    public void setAccountBalance(double accountBalance) { this.accountBalance = accountBalance; }

    public int getAccountAgeMonths() { return accountAgeMonths; }
    public void setAccountAgeMonths(int accountAgeMonths) { this.accountAgeMonths = accountAgeMonths; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public boolean isHasFraudFlag() { return hasFraudFlag; }
    public void setHasFraudFlag(boolean hasFraudFlag) { this.hasFraudFlag = hasFraudFlag; }

    public int getMissedPaymentsLast12Months() { return missedPaymentsLast12Months; }
    public void setMissedPaymentsLast12Months(int missedPaymentsLast12Months) { this.missedPaymentsLast12Months = missedPaymentsLast12Months; }

    public String getPurposeNote() { return purposeNote; }
    public void setPurposeNote(String purposeNote) { this.purposeNote = purposeNote; }
}
