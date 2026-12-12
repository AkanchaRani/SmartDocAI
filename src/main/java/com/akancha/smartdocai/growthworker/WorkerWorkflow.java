package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.exception.ResourceNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import static com.akancha.smartdocai.growthworker.WorkerRun.Stage.*;
import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Service
@Transactional
class WorkerWorkflow {
    private static final int MAX_ATTEMPTS=3;
    private final GrowthDataService data;
    private final WorkerContext context;
    private final WorkerRuns runs;
    private final WorkerEvents events;
    private final ObjectMapper json;
    private final WorkerPlanner planner;

    WorkerWorkflow(GrowthDataService data, WorkerContext context, WorkerRuns runs, WorkerEvents events,
                   ObjectMapper json, WorkerPlanner planner) {
        this.data=data; this.context=context; this.runs=runs; this.events=events; this.json=json; this.planner=planner;
    }
    record Ticket(long business,long run,int attempt,String evidence,int options) {}
    record Item(long id,String stage,boolean paused,String planner,String result,Long customerId,Long interactionId,
                Instant createdAt,int attempts,Instant retryAt) {}
    record Event(Instant at,String stage,String tool) {}
    record Detail(Item run,WorkerContext.Evidence evidence,int selected,String draft,Metrics measured,
                  Long outcomeReceiptId,java.time.LocalDate evaluatedThrough,List<Event> timeline) {}

    public long start(long business,UUID key) {
        var shop=data.lockOwned(business);
        var prior=runs.findByBusinessIdAndRequestKey(business,key.toString());
        if(prior.isPresent()) return prior.get().id;
        if(runs.existsByBusinessIdAndStageNotIn(business,List.of(COMPLETED,FAILED,REJECTED)))
            throw conflict("Finish the current run first.");
        var r=runs.save(new WorkerRun(shop,key));
        r.planner=planner.name();
        log(r,"START");
        return r.id;
    }

    public void command(long business,long id,String command,boolean reviewed) {
        var r=locked(business,id);
        switch(command) {
            case "reassess" -> {
                if(r.interactionId==null) throw conflict("A completed follow-up is required.");
                evaluate(r);
            }
            case "pause" -> {
                if(r.terminal()) throw conflict("Run has ended.");
                if(!r.paused){ r.paused=true; log(r,"PAUSE"); }
            }
            case "resume" -> {
                if(r.terminal()) throw conflict("Start a new run after reviewing the result.");
                if(r.paused){ r.paused=false; log(r,"RESUME"); }
            }
            case "approve" -> {
                if(r.stage==EXECUTING || r.interactionId!=null) return;
                if(r.paused || r.stage!=AWAITING_APPROVAL || !reviewed) throw conflict("Review the plan and store policies first.");
                if(!current(r)) {finish(r,FAILED,"EVIDENCE_CHANGED"); return;}
                r.stage=EXECUTING;
                log(r,"OWNER_APPROVED");
            }
            case "reject" -> {
                if(r.stage==REJECTED) return;
                if(r.stage!=AWAITING_APPROVAL) throw conflict("No plan is awaiting approval.");
                var e=evidence(r);
                r.actionKey=WorkerContext.key(e.goal(),r.customerId);
                finish(r,REJECTED,"OWNER_REJECTED");
            }
            default -> throw conflict("Unknown worker command.");
        }
    }

    /** Claim one checkpoint. Inference runs after this transaction commits. */
    public Ticket advance(long business,long id) {
        var r=locked(business,id);
        if(r.paused || r.terminal() || r.nextAttempt!=null && r.nextAttempt.isAfter(Instant.now())) return null;
        switch(r.stage) {
            case PENDING -> { r.stage=ANALYZING; log(r,"READ_GOAL"); }
            case ANALYZING -> {
                for(var previous:runs.findTop20ByBusinessIdOrderByIdDesc(business)) {
                    if(previous.interactionId!=null) evaluate(previous);
                }
                var e=context.retrieve(business);
                r.evidence=encode(e);
                log(r,"RETRIEVE_CONTEXT"); log(r,"CHECK_CATALOGUE"); log(r,"CHECK_PERMISSION"); log(r,"CHECK_POLICIES");
                if(e.stop()!=null) finish(r,COMPLETED,e.stop());
                else { r.stage=PLANNING; log(r,"PRIORITIZE_COHORT"); }
            }
            case PLANNING -> {
                if(!r.planner.equals(planner.name())) {finish(r,FAILED,"PLANNER_CHANGED"); break;}
                if(r.attempts>=MAX_ATTEMPTS) {finish(r,FAILED,"RETRY_LIMIT"); break;}
                r.attempts++;
                r.nextAttempt=Instant.now().plusSeconds(105);
                log(r,"PLAN_ATTEMPT");
                return new Ticket(business,id,r.attempts,r.evidence,evidence(r).options().size());
            }
            case EXECUTING -> execute(r);
            default -> { }
        }
        return null;
    }

    public void accept(Ticket ticket,WorkerPlanner.Choice choice,WorkerPlanner.Failure failure) {
        var r=locked(ticket.business(),ticket.run());
        if(r.stage!=PLANNING || r.attempts!=ticket.attempt()) return;
        r.nextAttempt=null;
        if(r.paused){log(r,"DISCARDED_WHILE_PAUSED");return;}
        if(failure!=null){
            if(failure.retryable && r.attempts<MAX_ATTEMPTS){
                r.nextAttempt=Instant.now().plusSeconds(5L*r.attempts);
                log(r,failure.getMessage());
            } else finish(r,FAILED,failure.getMessage());
            return;
        }
        if(choice!=null && "STOP".equals(choice.tool()) && choice.option()==0 && "NONE".equals(choice.basis())){finish(r,COMPLETED,"PLANNER_STOPPED");return;}
        var e=evidence(r);
        if(choice==null || !"PREPARE_FOLLOWUP".equals(choice.tool()) || choice.option()<1 || choice.option()>e.options().size()){
            finish(r,FAILED,"INVALID_MODEL_RESPONSE");return;
        }
        r.selected=choice.option();
        var option=e.options().get(r.selected-1);
        if(option.sources().stream().noneMatch(s->s.type().equals(choice.basis()))) {
            finish(r,FAILED,"UNSUPPORTED_EVIDENCE");return;
        }
        r.customerId=option.customer();
        r.draft=WorkerContext.draft(option,e.asOf(),choice.basis());
        log(r,"BASIS_"+choice.basis());
        if(!current(r)){finish(r,FAILED,"EVIDENCE_CHANGED");return;}
        log(r,"PREPARE_FOLLOWUP");
        r.stage=AWAITING_APPROVAL;
        log(r,"REQUEST_APPROVAL");
    }

    /** Only the internal dispatcher can close a stale job when its delegation is revoked. */
    public void abort(long id,WorkerRun.Stage expected,int attempt,String reason) {
        runs.lockForFailure(id).filter(r->!r.terminal() && r.stage==expected && r.attempts==attempt)
                .ifPresent(r->finish(r,FAILED,reason));
    }

    private void execute(WorkerRun r) {
        if(!current(r)){finish(r,FAILED,"EVIDENCE_CHANGED");return;}
        var e=evidence(r);
        var option=e.options().get(r.selected-1);
        // The unique action key, interaction, evaluation and completion commit together.
        r.actionKey=WorkerContext.key(e.goal(),option.customer());
        var note=data.createInteraction(r.businessId,new InteractionInput(option.customer(),e.asOf(),option.channel(),r.draft));
        r.interactionId=note.id();
        log(r,"SIMULATE_FOLLOWUP");
        log(r,"RECORD_SIMULATED_INTERACTION");
        r.stage=COMPLETED;
        evaluate(r);
    }

    private void evaluate(WorkerRun r) {
        var original=evidence(r);
        var through=data.profile(r.businessId).dataAsOf();
        var receipts=data.purchases(r.businessId);
        var rate=GrowthAnalysisService.metrics(original.goal(),receipts,through);
        var observed=receipts.stream().filter(p->p.customerId().equals(r.customerId)
                && p.purchasedOn().isAfter(original.asOf()))
                .min(Comparator.comparing(Purchase::purchasedOn).thenComparing(Purchase::id));
        Long receipt=observed.map(Purchase::id).orElse(null);
        String measured=encode(rate);
        if(through.equals(r.evaluatedThrough) && measured.equals(r.measured) && Objects.equals(receipt,r.outcomeReceiptId)) return;
        r.evaluatedThrough=through; r.outcomeReceiptId=receipt; r.measured=measured;
        r.result=receipt!=null ? "RETURN_OBSERVED" : through.isAfter(original.goal().endsOn()) ? "REVIEW_NEXT_GOAL" : "AWAIT_NEW_RECEIPTS";
        log(r,"MEASURE_GOAL"); log(r,r.result);
    }

    private boolean current(WorkerRun r) {
        var prior=evidence(r);
        var now=context.retrieve(r.businessId);
        var opt=prior.options().get(r.selected-1);
        return now.stop()==null && prior.asOf().equals(now.asOf()) && prior.goal().equals(now.goal())
                && prior.metrics().equals(now.metrics()) && prior.policies().equals(now.policies()) && now.options().contains(opt);
    }

    @Transactional(readOnly=true)
    public List<Item> history(long business) {
        data.owned(business);
        return runs.findTop20ByBusinessIdOrderByIdDesc(business).stream().map(this::item).toList();
    }

    @Transactional(readOnly=true)
    public Detail detail(long business,long id) {
        data.owned(business);
        var r=find(business,id);
        return new Detail(item(r),r.evidence==null?null:evidence(r),r.selected,r.draft,
                r.measured==null?null:decode(r.measured,Metrics.class),r.outcomeReceiptId,r.evaluatedThrough,events.findByRunIdOrderByIdAsc(id).stream()
                .map(e->new Event(e.recordedAt,e.stage,e.activity)).toList());
    }

    private Item item(WorkerRun r) {
        return new Item(r.id,r.stage.name(),r.paused,r.planner,r.result,r.customerId,r.interactionId,r.createdAt,r.attempts,r.nextAttempt);
    }
    private WorkerRun find(long business,long id) {
        return runs.findByBusinessIdAndId(business,id).orElseThrow(()->new ResourceNotFoundException("Run not found"));
    }
    private WorkerRun locked(long business,long id) { data.lockOwned(business); return find(business,id); }
    private WorkerContext.Evidence evidence(WorkerRun r) {return decode(r.evidence,WorkerContext.Evidence.class);}
    private void finish(WorkerRun r,WorkerRun.Stage stage,String result) {
        r.stage=stage;r.result=result;r.nextAttempt=null;r.paused=false;log(r,result);
    }
    private void log(WorkerRun r,String tool){events.save(new WorkerEvent(r,tool));}
    private String encode(Object obj) {
        try{return json.writeValueAsString(obj);}catch(JsonProcessingException e){throw new IllegalStateException("Cannot save checkpoint");}
    }
    private <T>T decode(String value,Class<T> type) {
        try{return json.readValue(value,type);}catch(JsonProcessingException e){throw new IllegalStateException("Cannot read checkpoint");}
    }
    private ResponseStatusException conflict(String message){return new ResponseStatusException(HttpStatus.CONFLICT,message);}
}
