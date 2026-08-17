package com.example.savings.controller;

import com.example.savings.fraud.FraudAssessment;
import com.example.savings.fraud.FraudDetectionService;
import com.example.savings.fraud.TransactionRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Direct access to the ML model — NO LLM involved anywhere in this path.
 * This is deliberate: a well-defined, structured classification problem
 * like fraud scoring doesn't need natural-language reasoning to solve, and
 * this endpoint proves the model works completely independently of the
 * agent built around it. /savings/ask (see SavingsController) is what
 * exposes the SAME model as a tool an LLM-driven agent can choose to call.
 *
 * curl -X POST http://localhost:8080/fraud/check \
 *   -H "Content-Type: application/json" \
 *   -d '{"amount": 1200.00, "hourOfDay": 2, "distanceFromHomeKm": 45.0, "transactionsLastHour": 3, "isNewMerchant": true}'
 */
@RestController
@RequestMapping("/fraud")
public class FraudController {

    private final FraudDetectionService fraudDetectionService;

    public FraudController(FraudDetectionService fraudDetectionService) {
        this.fraudDetectionService = fraudDetectionService;
    }

    @PostMapping("/check")
    public FraudAssessment check(@RequestBody TransactionRequest transaction) {
        return fraudDetectionService.assess(transaction);
    }
}
