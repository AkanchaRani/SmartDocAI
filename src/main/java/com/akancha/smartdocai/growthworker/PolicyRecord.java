package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "growth_policy")
class PolicyRecord extends BusinessRecord {
    @Column(nullable = false, length = 120) String title;
    @Lob @Column(nullable = false) String content;
    @Enumerated(EnumType.STRING) @Column(nullable = false) GrowthDtos.PolicySource source;
    Long sourceDocumentId;
    @Column(nullable = false) LocalDate recordedOn;

    protected PolicyRecord() {}

    PolicyRecord(Long businessId, String title, String content, GrowthDtos.PolicySource source,
                 Long sourceDocumentId, LocalDate recordedOn) {
        super(businessId);
        this.title = title;
        this.content = content;
        this.source = source;
        this.sourceDocumentId = sourceDocumentId;
        this.recordedOn = recordedOn;
    }

    GrowthDtos.Policy view() {
        return new GrowthDtos.Policy(id, title, content, source, sourceDocumentId, recordedOn);
    }
}
