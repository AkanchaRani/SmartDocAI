package com.akancha.smartdocai.growthworker;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** A reproducible comparator. The context service orders candidates before this step. */
@Component
@ConditionalOnProperty(name="GROWTH_MODEL_BACKEND",havingValue="reference",matchIfMissing=true)
class ReferencePlanner implements WorkerPlanner {
    public String name() { return "reference/deterministic"; }
    public Choice plan(String evidence,int count) {
        return count==0 ? new Choice("STOP",0) : new Choice("PREPARE_FOLLOWUP",1);
    }
}
