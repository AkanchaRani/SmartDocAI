package com.akancha.smartdocai.growthworker;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** A reproducible comparator. The context service orders candidates before this step. */
@Component
@ConditionalOnProperty(name="GROWTH_MODEL_BACKEND",havingValue="reference",matchIfMissing=true)
class ReferencePlanner implements WorkerPlanner {
    private final com.fasterxml.jackson.databind.ObjectMapper json;
    ReferencePlanner(com.fasterxml.jackson.databind.ObjectMapper json) {this.json=json;}
    public String name() { return "reference/deterministic"; }
    public Choice plan(String evidence,int count) {
        if(count==0) return new Choice("STOP",0,"NONE");
        try {
            var source=json.readTree(evidence).at("/options/0/sources/0/type").asText();
            return new Choice("PREPARE_FOLLOWUP",1,source);
        } catch(com.fasterxml.jackson.core.JsonProcessingException ex){throw new Failure("INVALID_EVIDENCE",false);}
    }
}
