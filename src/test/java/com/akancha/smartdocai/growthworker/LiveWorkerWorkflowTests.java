package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

/** Runs the actual model, persisted workflow and approval boundary on synthetic data. */
@EnabledIfEnvironmentVariable(named="GROWTH_LIVE_EVAL", matches="true")
@SpringBootTest(properties="growth.worker.scheduler=false")
@ActiveProfiles("test")
class LiveWorkerWorkflowTests {
    @Autowired WorkerWorkflow workflow;
    @Autowired WorkerRunner runner;
    @Autowired UserRepository users;
    @Autowired GrocerySample sample;
    @Autowired GrowthDataService data;
    @Autowired WorkerPlanner planner;

    @Test
    void actualModelProposalCanBeApprovedAndExecutedOnce() {
        assertThat(planner).isInstanceOf(LocalModelPlanner.class);
        long owner=users.save(new User(null,"Synthetic live evaluation",
                UUID.randomUUID()+"@example.test",null,"USER")).getId();
        WorkerWorkflowTests.login(owner);
        try {
            long shop=sample.load().id();
            UUID key=UUID.randomUUID();
            long id=workflow.start(shop,key);
            assertThat(workflow.start(shop,key)).isEqualTo(id);
            runner.step(id);
            runner.step(id);
            long start=System.nanoTime();
            runner.step(id);
            var plan=workflow.detail(shop,id);
            System.out.printf("LIVE workflow provider=%s stage=%s result=%s selected=%d elapsed=%d ms%n",
                    plan.run().planner(),plan.run().stage(),plan.run().result(),plan.selected(),
                    (System.nanoTime()-start)/1_000_000);
            assertThat(plan.run().stage()).isEqualTo("AWAITING_APPROVAL");
            int before=data.interactions(shop).size();
            workflow.command(shop,id,"approve",true);
            workflow.command(shop,id,"approve",true);
            runner.step(id);
            runner.step(id);
            var completed=workflow.detail(shop,id);
            assertThat(completed.run().stage()).isEqualTo("COMPLETED");
            assertThat(data.interactions(shop)).hasSize(before+1);
            assertThat(completed.measured().measurement().repeated()).isEqualTo(4);
            System.out.printf("LIVE workflow completed once, interaction delta=1, repeat buyers=%d%n",
                    completed.measured().measurement().repeated());
        } finally {SecurityContextHolder.clearContext();}
    }
}
