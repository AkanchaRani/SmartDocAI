package com.akancha.smartdocai.growthworker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

/** A bounded projection of persisted execution documents and business relationships. */
@Service
class WorkerMemory {
    record Recall(long runId, long customerId, long productId, String result,
                  Long observedReceiptId, LocalDate evaluatedThrough, String relationship) {}
    private final WorkerRuns runs;
    private final ObjectMapper json;

    WorkerMemory(WorkerRuns runs,ObjectMapper json) {
        this.runs=runs;
        this.json=json;
    }

    List<Recall> recall(long business,List<WorkerContext.Option> candidates) {
        if(candidates.isEmpty()) return List.of();
        var result=new ArrayList<Recall>();
        for(var prior:runs.findTop20ByBusinessIdOrderByIdDesc(business)) {
            if(prior.interactionId==null || prior.evidence==null || prior.selected<1) continue;
            WorkerContext.Evidence evidence;
            try {evidence=json.readValue(prior.evidence,WorkerContext.Evidence.class);}
            catch(com.fasterxml.jackson.core.JsonProcessingException ex){continue;}
            if(prior.selected>evidence.options().size()) continue;
            var option=evidence.options().get(prior.selected-1);
            String relation=null;
            for(var candidate:candidates) {
                if(candidate.customer()==option.customer()) {relation="SAME_CUSTOMER"; break;}
                if(candidate.product().id().equals(option.product().id())) relation="SAME_PRODUCT";
                else if(relation==null && similarity(candidate.product().details().name(),
                        option.product().details().name())>=0.5) relation="RELATED_PRODUCT_TERMS";
            }
            if(relation!=null) result.add(new Recall(prior.id,option.customer(),option.product().id(),
                    prior.result,prior.outcomeReceiptId,prior.evaluatedThrough,relation));
            if(result.size()==3) break;
        }
        return List.copyOf(result);
    }

    /** Cosine similarity of binary token vectors; lexical, without a trained embedding model. */
    static double similarity(String a,String b) {
        var left=terms(a);var right=terms(b);
        if(left.isEmpty() || right.isEmpty()) return 0;
        long overlap=left.stream().filter(right::contains).count();
        return overlap/Math.sqrt((double)left.size()*right.size());
    }

    private static Set<String> terms(String text) {
        var terms=new HashSet<>(Arrays.asList(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));
        terms.remove("");
        return terms;
    }
}
