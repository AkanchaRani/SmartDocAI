package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.LocalDate;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Entity
@Table(name = "growth_enquiry")
class EnquiryRecord extends BusinessRecord {
    @Column(nullable = false) Long customerId;
    Long productId;
    @Column(nullable = false) LocalDate recordedOn;
    @Column(nullable = false, length = 500) String question;
    @Enumerated(EnumType.STRING) @Column(nullable = false) EnquiryStatus status;

    protected EnquiryRecord() {}

    EnquiryRecord(Long businessId, EnquiryInput input) {
        super(businessId);
        this.customerId = input.customerId();
        this.productId = input.productId();
        this.recordedOn = input.recordedOn();
        this.question = input.question();
        this.status = input.status();
    }

    EnquiryInput details() {
        return new EnquiryInput(customerId, productId, recordedOn, question, status);
    }
}
