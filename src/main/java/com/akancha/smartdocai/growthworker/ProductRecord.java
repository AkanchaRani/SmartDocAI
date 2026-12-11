package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Entity
@Table(name = "growth_product", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "sku"}))
class ProductRecord extends BusinessRecord {
    @Column(nullable = false, length = 45) String sku;
    @Column(nullable = false, length = 120) String name;
    @Column(nullable = false, precision = 11, scale = 2) BigDecimal price;
    @Column(nullable = false) int unitsInStock;
    @Column(nullable = false) LocalDate observedOn;

    protected ProductRecord() {}

    ProductRecord(Long businessId, ProductInput input) {
        super(businessId);
        this.sku = input.sku();
        this.name = input.name();
        this.price = input.price();
        this.unitsInStock = input.unitsInStock();
        this.observedOn = input.observedOn();
    }

    ProductInput details() {
        return new ProductInput(sku, name, price, unitsInStock, observedOn);
    }
}
