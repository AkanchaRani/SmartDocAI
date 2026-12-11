package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Entity
@Table(name = "growth_customer")
class CustomerRecord extends BusinessRecord {
    @Column(nullable = false, length = 100) String alias;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Channel channel;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Consent consent;

    protected CustomerRecord() {}

    CustomerRecord(Long businessId, CustomerInput input) {
        super(businessId);
        this.alias = input.alias();
        this.channel = input.channel();
        this.consent = input.consent();
    }

    CustomerInput details() {
        return new CustomerInput(alias, channel, consent);
    }
}
