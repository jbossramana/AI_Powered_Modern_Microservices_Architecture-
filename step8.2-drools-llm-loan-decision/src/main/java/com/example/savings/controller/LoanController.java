package com.example.savings.controller;

import com.example.savings.loan.LoanDecisionService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/savings")
public class LoanController {

    private final LoanDecisionService loanDecisionService;

    public LoanController(LoanDecisionService loanDecisionService) {
        this.loanDecisionService = loanDecisionService;
    }

    /**
     * curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1001&requestedAmount=3000&purposeNote=Home+renovation"
     * curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1002&requestedAmount=20000&purposeNote=Business+expansion"
     * curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1003&requestedAmount=1000&purposeNote=Car+repair"
     * curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1004&requestedAmount=2000&purposeNote=Medical+bills"
     */
    @PostMapping("/loan-application")
    public LoanDecisionService.FinalLoanDecision apply(@RequestParam String accountId,
                                                          @RequestParam double requestedAmount,
                                                          @RequestParam(required = false) String purposeNote) {
        return loanDecisionService.decide(accountId, requestedAmount, purposeNote);
    }
}
