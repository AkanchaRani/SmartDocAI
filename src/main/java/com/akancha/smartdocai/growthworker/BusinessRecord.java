package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;

@MappedSuperclass
abstract class BusinessRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "business_id", nullable = false)
    Long businessId;

    protected BusinessRecord() {}

    protected BusinessRecord(Long businessId) {
        this.businessId = businessId;
    }
}
