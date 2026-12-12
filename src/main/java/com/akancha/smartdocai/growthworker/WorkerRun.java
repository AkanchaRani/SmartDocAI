package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
@Table(name="growth_worker_run", uniqueConstraints={
        @UniqueConstraint(columnNames={"business_id","request_key"}),
        @UniqueConstraint(columnNames={"business_id","action_key"})})
class WorkerRun extends BusinessRecord {
    enum Stage { PENDING, ANALYZING, PLANNING, AWAITING_APPROVAL, EXECUTING, COMPLETED, FAILED, REJECTED }
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) Stage stage = Stage.PENDING;
    @Column(name="request_key",nullable=false,length=36) String requestKey;
    @Column(nullable=false) Long ownerId;
    @Column(nullable=false) Instant createdAt = Instant.now();
    boolean paused;
    int attempts;
    Instant nextAttempt;
    @Column(length=150) String planner;
    @Column(columnDefinition="MEDIUMTEXT") String evidence;
    int selected;
    @Column(length=500) String draft;
    @Column(name="action_key",length=100) String actionKey;
    Long interactionId;
    Long outcomeReceiptId;
    java.time.LocalDate evaluatedThrough;
    Long customerId;
    @Column(length=60) String result;
    @Column(length=1000) String measured;
    protected WorkerRun() {}
    WorkerRun(Business shop, UUID key) {
        super(shop.id);
        ownerId=shop.ownerId;
        requestKey=key.toString();
    }
    boolean terminal() { return stage==Stage.COMPLETED || stage==Stage.FAILED || stage==Stage.REJECTED; }
}

interface WorkerRuns extends JpaRepository<WorkerRun,Long> {
    @org.springframework.data.jpa.repository.Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from WorkerRun r where r.id=:id")
    Optional<WorkerRun> lockForFailure(long id);
    Optional<WorkerRun> findByBusinessIdAndRequestKey(Long business,String key);
    Optional<WorkerRun> findByBusinessIdAndId(Long business,Long id);
    List<WorkerRun> findTop20ByBusinessIdOrderByIdDesc(Long business);
    boolean existsByBusinessIdAndStageNotIn(Long business,Collection<WorkerRun.Stage> stages);
    boolean existsByBusinessIdAndActionKey(Long business,String key);
    @org.springframework.data.jpa.repository.Query("""
        select r.id from WorkerRun r where r.paused=false and r.stage in :stages
        and (r.nextAttempt is null or r.nextAttempt<=:now) order by r.id
        """)
    List<Long> due(Collection<WorkerRun.Stage> stages, Instant now, org.springframework.data.domain.Pageable page);
}
