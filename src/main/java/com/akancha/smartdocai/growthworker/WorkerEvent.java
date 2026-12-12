package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(name="growth_worker_event",indexes=@Index(columnList="run_id"))
class WorkerEvent {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="run_id",nullable=false) Long runId;
    @Column(nullable=false) Instant recordedAt=Instant.now();
    @Column(nullable=false,length=60) String activity;
    @Column(nullable=false,length=24) String stage;
    protected WorkerEvent() {}
    WorkerEvent(WorkerRun run,String activity) {
        this.runId=run.id;
        this.activity=activity;
        this.stage=run.stage.name();
    }
}
interface WorkerEvents extends JpaRepository<WorkerEvent,Long> {
    List<WorkerEvent> findByRunIdOrderByIdAsc(Long runId);
}
