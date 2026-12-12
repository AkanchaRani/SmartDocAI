package com.akancha.smartdocai.growthworker;

import java.util.List;

/** The planner can select an evidenced option or stop. Only the harness can call tools. */
interface WorkerPlanner {
    record Choice(String tool, int option) {}
    Choice plan(String evidence, int optionCount);
    String name();

    class Failure extends RuntimeException {
        final boolean retryable;
        Failure(String code, boolean retryable) {
            super(code);
            this.retryable = retryable;
        }
    }
}
