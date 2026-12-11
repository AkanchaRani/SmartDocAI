package com.akancha.smartdocai.growthworker;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "growth_purchase", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "receipt"}))
class PurchaseRecord extends BusinessRecord {
    @Column(nullable = false) Long customerId;
    @Column(nullable = false, length = 60) String receipt;
    @Column(nullable = false) LocalDate purchasedOn;
    @ElementCollection
    @CollectionTable(name = "growth_purchase_line", joinColumns = @JoinColumn(name = "purchase_id"))
    @OrderColumn(name = "line_number")
    List<PurchaseLine> lines = new ArrayList<>();

    protected PurchaseRecord() {}

    PurchaseRecord(Long businessId, GrowthDtos.PurchaseInput input, List<PurchaseLine> lines) {
        super(businessId);
        this.customerId = input.customerId();
        this.receipt = input.receipt();
        this.purchasedOn = input.purchasedOn();
        this.lines.addAll(lines);
    }
}

@Embeddable
class PurchaseLine {
    @Column(nullable = false) Long productId;
    @Column(nullable = false, length = 120) String productName;
    @Column(nullable = false) int quantity;
    @Column(nullable = false, precision = 11, scale = 2) BigDecimal unitPrice;

    protected PurchaseLine() {}

    PurchaseLine(ProductRecord product, GrowthDtos.LineInput input) {
        this.productId = product.id;
        this.productName = product.name;
        this.quantity = input.quantity();
        this.unitPrice = input.unitPrice();
    }

    GrowthDtos.Line view() {
        return new GrowthDtos.Line(productId, productName, quantity, unitPrice);
    }
}
