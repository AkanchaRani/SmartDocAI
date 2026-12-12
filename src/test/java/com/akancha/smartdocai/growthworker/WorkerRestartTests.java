package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.SmartDocAiApplication;
import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.core.context.SecurityContextHolder;
import java.nio.file.Path;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class WorkerRestartTests {
    @TempDir Path directory;

    private ConfigurableApplicationContext open() {
        return new SpringApplicationBuilder(SmartDocAiApplication.class).profiles("test").run(
                "--server.address=127.0.0.1","--server.port=0","--GROWTH_MODEL_BACKEND=reference",
                "--growth.worker.scheduler=false","--spring.devtools.restart.enabled=false",
                "--spring.datasource.username=sa","--spring.datasource.password=",
                "--spring.datasource.url=jdbc:h2:file:"+directory.resolve("synthetic").toAbsolutePath()+";MODE=MySQL",
                "--spring.datasource.driver-class-name=org.h2.Driver","--spring.jpa.hibernate.ddl-auto=update");
    }

    @Test void queuedApprovalSurvivesClosingAndReopeningApplication() {
        long owner,business,id;
        try {
            try(var app=open()){
                owner=app.getBean(UserRepository.class).save(new User(null,"Restart fixture","restart@example.test",null,"USER")).getId();
                WorkerWorkflowTests.login(owner);
                business=app.getBean(GrocerySample.class).load().id();
                var worker=app.getBean(WorkerWorkflow.class);
                id=worker.start(business,UUID.randomUUID());
                var runner=app.getBean(WorkerRunner.class);
                runner.tick();runner.tick();runner.tick();
                assertThat(worker.detail(business,id).run().stage()).isEqualTo("AWAITING_APPROVAL");
            }
            SecurityContextHolder.clearContext();
            try(var restarted=open()){
                WorkerWorkflowTests.login(owner);
                var worker=restarted.getBean(WorkerWorkflow.class);
                var before=worker.detail(business,id);
                assertThat(before.draft()).isNotBlank();
                assertThat(before.run().interactionId()).isNull();
                worker.command(business,id,"approve",true);
                var runner=restarted.getBean(WorkerRunner.class);
                runner.tick();runner.tick();
                var completed=worker.detail(business,id);
                assertThat(completed.run().interactionId()).isNotNull();
                assertThat(completed.timeline().stream().filter(e->e.tool().equals("SIMULATE_FOLLOWUP")).count()).isOne();
            }
        } finally {SecurityContextHolder.clearContext();}
    }
}
