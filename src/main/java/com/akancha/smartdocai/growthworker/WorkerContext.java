package com.akancha.smartdocai.growthworker;

import org.springframework.stereotype.Service;
import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Service
class WorkerContext {
    record Source(String type, long id, LocalDate date, String detail) {}
    record Option(long customer, Channel channel, Product product, List<Source> sources, List<Interaction> recentNotes) {}
    record Evidence(LocalDate asOf, GoalInput goal, Metrics metrics, List<Policy> policies, List<Option> options, String stop, List<WorkerMemory.Recall> memory) {}
    private final GrowthAnalysisService analysis;
    private final WorkerRuns runs;
    private final WorkerMemory memory;
    WorkerContext(GrowthAnalysisService analysis, WorkerRuns runs, WorkerMemory memory) {
        this.analysis=analysis; this.runs=runs; this.memory=memory;
    }

    Evidence retrieve(long business) {
        var s=analysis.snapshot(business);
        var o=s.overview();
        var goal=o.goal();
        var day=o.profile().dataAsOf();
        String stop=goalStop(o);
        var options=new ArrayList<Option>();
        // Never omit part of a store policy to fit the inference budget.
        if (stop==null && s.policies().stream().anyMatch(p->p.title().strip().equalsIgnoreCase("BLOCK_FOLLOWUP")))
            stop="POLICY_BLOCK";
        if (stop==null && (s.policies().size()>10 || s.policies().stream().mapToInt(p->p.text().length()).sum()>8000))
            stop="POLICY_REVIEW_REQUIRED";
        if (stop==null) {
            for(var row:s.opportunities()) {
                long customer=row.customer().id();
                if (!row.issues().isEmpty() || row.products().isEmpty()
                        || runs.existsByBusinessIdAndActionKey(business,key(goal,customer))) continue;
                var history=s.transactions().stream().filter(p->p.customerId()==customer).toList();
                boolean eligible=history.stream().anyMatch(p->!p.purchasedOn().isBefore(goal.startsOn().minusDays(30))
                        && p.purchasedOn().isBefore(goal.startsOn()));
                boolean returned=history.stream().anyMatch(p->!p.purchasedOn().isBefore(goal.startsOn()));
                if (!eligible || returned) continue;
                var notes=s.interactions().stream().filter(n->n.details().customerId()==customer).limit(3).toList();
                for(var product:row.products()){
                    var sources=new ArrayList<Source>();
                    s.enquiries().stream().filter(e->row.enquiryIds().contains(e.id())
                            && product.id().equals(e.details().productId())).limit(1)
                            .forEach(e->sources.add(new Source("ENQUIRY",e.id(),e.details().recordedOn(),e.details().question())));
                    history.stream().filter(p->p.lines().stream().anyMatch(l->product.id().equals(l.productId()))).limit(1)
                            .forEach(p->sources.add(new Source("PURCHASE",p.id(),p.purchasedOn(),p.receipt())));
                    if (!sources.isEmpty()) options.add(new Option(customer,row.customer().details().channel(),product,sources,notes));
                }
            }
            options.sort(Comparator.comparing((Option opt)->!opt.sources().getFirst().type().equals("ENQUIRY"))
                    .thenComparing(opt->opt.sources().getFirst().date(), Comparator.reverseOrder())
                    .thenComparingLong(Option::customer).thenComparing(opt->opt.product().id()));
            if(options.isEmpty()) stop="NO_ELIGIBLE_OPPORTUNITY";
        }
        var candidates=options.stream().limit(5).toList();
        return new Evidence(day,goal,o.metrics(),stop==null ? s.policies() : List.of(),candidates,stop,
                memory.recall(business,candidates));
    }

    private String goalStop(Overview o) {
        if(o.goal()==null) return "GOAL_MISSING";
        var day=o.profile().dataAsOf();
        if(day.isBefore(o.goal().startsOn()) || day.isAfter(o.goal().endsOn())) return "OUTSIDE_GOAL_WINDOW";
        var m=o.metrics();
        if(m.measurement().eligible()==0) return "EMPTY_COHORT";
        var rate=m.measurement();
        boolean target=BigDecimal.valueOf(rate.repeated()).movePointRight(2)
                .compareTo(o.goal().targetPercent().multiply(BigDecimal.valueOf(rate.eligible())))>=0;
        var baseline=m.baseline();
        if(target && baseline.eligible()>0 && (long)rate.repeated()*baseline.eligible()>(long)baseline.repeated()*rate.eligible())
            return "GOAL_REACHED";
        return null;
    }

    static String key(GoalInput goal,long customer) {
        return goal.startsOn()+"/"+goal.endsOn()+"/"+customer;
    }

    static String draft(Option option,LocalDate asOf,String basis) {
        var item=option.product().details();
        String reason=basis.equals("ENQUIRY") ? "You asked about " : "Your earlier purchase included ";
        return "Synthetic follow-up: "+reason+item.name()+". This item was listed at INR "+item.price().toPlainString()
                +" with stock recorded on "+item.observedOn()+". Store records through "+asOf+".";
    }
}
