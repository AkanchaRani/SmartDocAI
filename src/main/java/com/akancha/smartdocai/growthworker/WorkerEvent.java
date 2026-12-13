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
    @org.springframework.data.jpa.repository.Query("select e.activity, count(e) from WorkerEvent e, WorkerRun r where e.runId=r.id and r.businessId=:business and e.recordedAt>=:start and e.recordedAt<:end and e.activity in ('OWNER_APPROVED','OWNER_REJECTED','SIMULATE_FOLLOWUP') group by e.activity")
    List<Object[]> reportEvents(@org.springframework.data.repository.query.Param("business") long business,
            @org.springframework.data.repository.query.Param("start") Instant start,
            @org.springframework.data.repository.query.Param("end") Instant end);
}
