package com.example.savings.domain;

/**
 * DOMAIN ENTITY (value object). What the reasoning step decided: one action
 * to take next, and — only if that action is FINISH — the answer to give.
 */
public record ActionDecision(ActionType action, String finalAnswer) {

    public static ActionDecision investigate(ActionType action) {
        return new ActionDecision(action, null);
    }

    public static ActionDecision finish(String finalAnswer) {
        return new ActionDecision(ActionType.FINISH, finalAnswer);
    }

    public boolean isFinished() {
        return action == ActionType.FINISH;
    }
}
