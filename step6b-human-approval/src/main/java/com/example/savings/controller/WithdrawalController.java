package com.example.savings.controller;

import com.example.savings.approval.HumanApprovalStore;
import com.example.savings.approval.PendingApprovalRegistry;
import com.example.savings.approval.WithdrawalService;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;

@RestController
@RequestMapping("/savings")
public class WithdrawalController {

    private final WithdrawalService withdrawalService;
    private final PendingApprovalRegistry pendingRegistry;

    public WithdrawalController(WithdrawalService withdrawalService, PendingApprovalRegistry pendingRegistry) {
        this.withdrawalService = withdrawalService;
        this.pendingRegistry = pendingRegistry;
    }

    /**
     * Requests a withdrawal. Amounts under the configured threshold (see
     * application.yml, default $1000) are processed immediately. Amounts
     * over it return status PENDING_APPROVAL and a threadId — the graph is
     * now paused, waiting at human_approval_gate.
     *
     * curl -X POST "http://localhost:8080/savings/withdraw?accountId=SAV-1001&amount=200"
     * curl -X POST "http://localhost:8080/savings/withdraw?accountId=SAV-1001&amount=5000"
     */
    @PostMapping("/withdraw")
    public WithdrawalService.WithdrawalOutcome withdraw(@RequestParam String accountId,
                                                           @RequestParam double amount) {
        return withdrawalService.requestWithdrawal(accountId, amount);
    }

    /**
     * The "approver dashboard" — everything currently paused, waiting for
     * a human decision.
     *
     * curl http://localhost:8080/savings/withdraw/pending
     */
    @GetMapping("/withdraw/pending")
    public Collection<PendingApprovalRegistry.PendingWithdrawal> pending() {
        return pendingRegistry.getAll().values();
    }

    /**
     * The human decision. Resumes the SAME thread from exactly where it
     * paused.
     *
     * curl -X POST "http://localhost:8080/savings/withdraw/THREAD_ID/decision?decision=APPROVE"
     * curl -X POST "http://localhost:8080/savings/withdraw/THREAD_ID/decision?decision=REJECT"
     */
    @PostMapping("/withdraw/{threadId}/decision")
    public WithdrawalService.WithdrawalOutcome decide(@PathVariable String threadId,
                                                         @RequestParam String decision) {
        HumanApprovalStore.Decision parsedDecision = decision.equalsIgnoreCase("APPROVE")
                ? HumanApprovalStore.Decision.APPROVED
                : HumanApprovalStore.Decision.REJECTED;

        return withdrawalService.recordDecisionAndResume(threadId, parsedDecision);
    }
}
