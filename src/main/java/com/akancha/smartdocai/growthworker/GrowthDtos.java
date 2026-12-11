package com.akancha.smartdocai.growthworker;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class GrowthDtos {
    private GrowthDtos() {}

    public enum Channel { NONE, PHONE, WHATSAPP, IN_STORE }
    public enum Consent { UNKNOWN, GRANTED, DECLINED }
    public enum EnquiryStatus { OPEN, RESOLVED }
    public enum PolicySource { ENTERED, SMARTDOCAI }

    public record ProfileInput(@NotBlank @Size(max = 100) String name,
                               @NotBlank @Size(max = 100) String locality,
                               @NotNull @PastOrPresent LocalDate dataAsOf) {}
    public record Profile(Long id, String name, String locality, LocalDate dataAsOf, String currency) {}

    public record ProductInput(@NotBlank @Size(max = 45) String sku, @NotBlank @Size(max = 120) String name,
                               @NotNull @DecimalMin("0.01") @Digits(integer = 9, fraction = 2) BigDecimal price,
                               @NotNull @Min(0) @Max(1000000) Integer unitsInStock,
                               @NotNull LocalDate observedOn) {}
    public record Product(Long id, ProductInput details) {}

    public record CustomerInput(@NotBlank @Size(max = 100) String alias,
                                @NotNull Channel channel, @NotNull Consent consent) {}
    public record Customer(Long id, CustomerInput details) {}

    public record LineInput(@NotNull @Positive Long productId, @NotNull @Min(1) @Max(1000) Integer quantity,
                            @NotNull @DecimalMin("0.01") @Digits(integer = 9, fraction = 2) BigDecimal unitPrice) {}
    public record PurchaseInput(@NotNull @Positive Long customerId, @NotBlank @Size(max = 60) String receipt,
                                @NotNull LocalDate purchasedOn,
                                @NotEmpty @Size(max = 50) List<@NotNull @Valid LineInput> lines) {}
    public record Line(Long productId, String productName, int quantity, BigDecimal unitPrice) {}
    public record Purchase(Long id, Long customerId, String customerAlias, String receipt, LocalDate purchasedOn,
                           BigDecimal total, List<Line> lines) {}

    public record EnquiryInput(@NotNull @Positive Long customerId, @Positive Long productId,
                               @NotNull LocalDate recordedOn, @NotBlank @Size(max = 500) String question,
                               @NotNull EnquiryStatus status) {}
    public record Enquiry(Long id, EnquiryInput details) {}

    public record InteractionInput(@NotNull @Positive Long customerId, @NotNull LocalDate recordedOn,
                                   @NotNull Channel channel, @NotBlank @Size(max = 500) String note) {}
    public record Interaction(Long id, InteractionInput details) {}

    public record GoalInput(@NotNull @Min(1) @Max(365) Integer inactivityDays,
                            @NotNull LocalDate startsOn, @NotNull LocalDate endsOn,
                            @NotNull @DecimalMin("0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2)
                            BigDecimal targetPercent) {}

    public record PolicyInput(@NotBlank @Size(max = 120) String title,
                              @Size(max = 12000) String text, @Positive Long smartDocProjectId) {}
    public record Policy(Long id, String title, String text, PolicySource source, Long sourceDocumentId,
                         LocalDate recordedOn) {}

    public record Rate(LocalDate startsOn, LocalDate endsOn, int eligible, int repeated, BigDecimal percent) {}
    public record Metrics(Rate baseline, Rate measurement, String status) {}
    public record Overview(Profile profile, int products, int customers, int transactions, int inactiveCustomers,
                           GoalInput goal, Metrics metrics) {}
    public record Opportunity(Customer customer, LocalDate lastPurchaseOn, Long daysSincePurchase, String activity,
                              List<Long> purchaseIds, List<Long> enquiryIds, List<Long> interactionIds,
                              List<Product> products, List<String> issues) {}
}
