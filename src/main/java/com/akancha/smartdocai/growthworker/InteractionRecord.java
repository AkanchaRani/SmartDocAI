package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.LocalDate;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Entity
@Table(name = "growth_interaction")
class InteractionRecord extends BusinessRecord {
    @Column(nullable = false) Long customerId;
    @Column(nullable = false) LocalDate recordedOn;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Channel channel;
    @Column(nullable = false, length = 500) String note;

    protected InteractionRecord() {}

    InteractionRecord(Long businessId, InteractionInput input) {
        super(businessId);
        this.customerId = input.customerId();
        this.recordedOn = input.recordedOn();
        this.channel = input.channel();
        this.note = input.note();
    }

    InteractionInput details() {
        return new InteractionInput(customerId, recordedOn, channel, note);
    }
}
