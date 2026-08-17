package com.example.savings.domain;

/**
 * DOMAIN ENTITY. Pure Java enum -- no Spring, no Spring AI, no LangGraph4j,
 * not even a javax/jakarta import. This is the strict test of "clean" for
 * this whole layer: if you deleted every other file in this project except
 * domain/, this file would still compile on its own.
 */
public enum ActionType {
    GET_BALANCE,
    GET_HISTORY,
    CHECK_RISK,
    FINISH
}
