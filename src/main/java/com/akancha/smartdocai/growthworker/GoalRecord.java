package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Entity
@Table(name = "growth_goal", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id"}))
class GoalRecord extends BusinessRecord {
    @Column(nullable = false) int inactivityDays;
    @Column(nullable = false) LocalDate startsOn;
    @Column(nullable = false) LocalDate endsOn;
    @Column(nullable = false, precision = 5, scale = 2) BigDecimal targetPercent;

    protected GoalRecord() {}

    GoalRecord(Long businessId, GoalInput input) {
        super(businessId);
        this.inactivityDays = input.inactivityDays();
        this.startsOn = input.startsOn();
        this.endsOn = input.endsOn();
        this.targetPercent = input.targetPercent();
    }

    GoalInput details() {
        return new GoalInput(inactivityDays, startsOn, endsOn, targetPercent);
    }
}
