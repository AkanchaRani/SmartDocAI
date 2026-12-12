package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.repository.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;

@Component
class WorkerRunner {
    private final WorkerRuns runs;
    private final WorkerWorkflow workflow;
    private final WorkerPlanner planner;
    private final UserRepository users;
    WorkerRunner(WorkerRuns runs,WorkerWorkflow workflow,WorkerPlanner planner,UserRepository users) {
        this.runs=runs;this.workflow=workflow;this.planner=planner;this.users=users;
    }

    void tick() {
        var due=runs.due(List.of(WorkerRun.Stage.PENDING,WorkerRun.Stage.ANALYZING,WorkerRun.Stage.PLANNING,
                WorkerRun.Stage.EXECUTING),Instant.now(),PageRequest.of(0,10));
        for(long id:due) {
            try {step(id);}
            catch(org.springframework.dao.DataAccessException ex) {
                // Recovery is possible once the database can commit a checkpoint again.
                org.slf4j.LoggerFactory.getLogger(WorkerRunner.class).warn("Database unavailable for worker run {}",id);
            }
        }
    }

    void step(long id) {
        var run=runs.findById(id).orElseThrow();
        if(!users.existsById(run.ownerId)) {
            workflow.abort(id,run.stage,run.attempts,"OWNER_UNAVAILABLE");
            return;
        }
        // The persisted owner comes from the authorized start transaction, never the planner.
        // Each stage checks current ownership again before reading or writing business data.
        var original=SecurityContextHolder.getContext();
        var delegated=SecurityContextHolder.createEmptyContext();
        delegated.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(run.ownerId,null,List.of()));
        SecurityContextHolder.setContext(delegated);
        try {
            var ticket=workflow.advance(run.businessId,id);
            if(ticket!=null) {
                WorkerPlanner.Choice choice;
                try {choice=planner.plan(ticket.evidence(),ticket.options());}
                catch(WorkerPlanner.Failure failure){workflow.accept(ticket,null,failure);return;}
                catch(RuntimeException failure){workflow.accept(ticket,null,new WorkerPlanner.Failure("PLANNER_ERROR",false));return;}
                workflow.accept(ticket,choice,null);
            }
        } catch(RuntimeException ex) {
            workflow.abort(id,run.stage,run.attempts,"WORKFLOW_ERROR");
        } finally {SecurityContextHolder.setContext(original);}
    }
}

@Configuration(proxyBeanMethods=false)
@EnableScheduling
@ConditionalOnProperty(name="growth.worker.scheduler",havingValue="true",matchIfMissing=true)
class WorkerSchedule {
    private final WorkerRunner runner;
    WorkerSchedule(WorkerRunner runner){this.runner=runner;}
    @Scheduled(fixedDelayString="${growth.worker.tick-ms:1500}")
    void dispatch(){runner.tick();}
}
