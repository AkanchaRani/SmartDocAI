package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "growth_business", uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "name"}))
class Business {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "owner_id", nullable = false)
    Long ownerId;
    // Only the reproducible example has a seed key. Renaming it must not duplicate it.
    @Column(unique = true)
    Long sampleOwner;
    @Column(nullable = false, length = 100)
    String name;
    @Column(nullable = false, length = 100)
    String locality;
    @Column(nullable = false)
    LocalDate dataAsOf;

    protected Business() {}

    Business(Long ownerId, String name, String locality, LocalDate dataAsOf) {
        this.ownerId = ownerId;
        this.name = name;
        this.locality = locality;
        this.dataAsOf = dataAsOf;
    }
}
