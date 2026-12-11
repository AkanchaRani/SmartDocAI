package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Service
@Transactional(readOnly = true)
class GrowthAnalysisService {
    private static final int COHORT_DAYS = 30;
    private static final int DEFAULT_INACTIVITY_DAYS = 30;
    private static final int RECENT_LIMIT = 10;
    private final GrowthDataService data;

    GrowthAnalysisService(GrowthDataService data) {
        this.data = data;
    }

    record Snapshot(Overview overview, List<Product> products, List<Opportunity> customers,
                    List<Purchase> transactions, List<Enquiry> enquiries,
                    List<Interaction> interactions, List<Policy> policies) {
        List<Opportunity> opportunities() {
            return customers.stream().filter(row -> row.activity().equals("INACTIVE"))
                    .sorted(Comparator.comparing(Opportunity::daysSincePurchase).reversed()
                            .thenComparing(row -> row.customer().id())).toList();
        }
    }

    record CustomerContext(Opportunity summary, List<Purchase> purchases, List<Enquiry> enquiries,
                           List<Interaction> interactions, List<Policy> policies) {}

    public CustomerContext context(Long businessId, Long customerId) {
        var snapshot = snapshot(businessId);
        var summary = snapshot.customers().stream().filter(row -> row.customer().id().equals(customerId))
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        return new CustomerContext(summary,
                snapshot.transactions().stream().filter(p -> summary.purchaseIds().contains(p.id())).toList(),
                snapshot.enquiries().stream().filter(e -> summary.enquiryIds().contains(e.id())).toList(),
                snapshot.interactions().stream().filter(i -> summary.interactionIds().contains(i.id())).toList(),
                snapshot.policies());
    }

    public Snapshot snapshot(Long businessId) {
        Profile profile = data.profile(businessId);
        GoalInput goal = data.goal(businessId);
        var products = data.products(businessId);
        var byId = products.stream().collect(Collectors.toMap(Product::id, Function.identity()));
        var purchases = data.purchases(businessId).stream()
                .sorted(Comparator.comparing(Purchase::purchasedOn).thenComparing(Purchase::id).reversed()).toList();
        var enquiries = data.enquiries(businessId).stream()
                .sorted(Comparator.comparing((Enquiry e) -> e.details().recordedOn()).thenComparing(Enquiry::id).reversed())
                .toList();
        var interactions = data.interactions(businessId).stream()
                .sorted(Comparator.comparing((Interaction i) -> i.details().recordedOn())
                        .thenComparing(Interaction::id).reversed()).toList();
        var receipts = purchases.stream().collect(Collectors.groupingBy(Purchase::customerId));
        var questions = enquiries.stream().collect(Collectors.groupingBy(e -> e.details().customerId()));
        var notes = interactions.stream().collect(Collectors.groupingBy(i -> i.details().customerId()));
        int threshold = goal == null ? DEFAULT_INACTIVITY_DAYS : goal.inactivityDays();
        var customers = data.customers(businessId).stream().map(customer -> summarize(customer, profile.dataAsOf(),
                threshold, byId, receipts.getOrDefault(customer.id(), List.of()),
                questions.getOrDefault(customer.id(), List.of()), notes.getOrDefault(customer.id(), List.of()))).toList();
        int inactive = (int) customers.stream().filter(row -> row.activity().equals("INACTIVE")).count();
        var overview = new Overview(profile, products.size(), customers.size(), purchases.size(), inactive, goal,
                goal == null ? null : metrics(goal, purchases, profile.dataAsOf()));
        return new Snapshot(overview, products, customers, purchases, enquiries, interactions, data.policies(businessId));
    }

    private Opportunity summarize(Customer customer, LocalDate asOf, int threshold, Map<Long, Product> products,
                                  List<Purchase> purchases, List<Enquiry> enquiries, List<Interaction> interactions) {
        var issues = new LinkedHashSet<String>();
        LocalDate last = purchases.isEmpty() ? null : purchases.getFirst().purchasedOn();
        Long days = last == null ? null : ChronoUnit.DAYS.between(last, asOf);
        String activity = "ACTIVE";
        if (days == null) {
            activity = "NO_PURCHASE_HISTORY";
            issues.add(activity);
        } else if (days >= threshold) {
            activity = "INACTIVE";
        }

        var preferences = customer.details();
        if (preferences.consent() != Consent.GRANTED) issues.add("CONTACT_NOT_AUTHORIZED");
        if (preferences.channel() == Channel.NONE) {
            issues.add(preferences.consent() == Consent.GRANTED ? "CONSENT_WITHOUT_CHANNEL" : "NO_CONTACT_CHANNEL");
        }
        if (preferences.channel() == Channel.IN_STORE) issues.add("IN_STORE_ONLY");
        boolean eligible = issues.isEmpty() && activity.equals("INACTIVE");

        // Explicit open questions take precedence over past purchases. Retain stable order on ties.
        var relevant = new LinkedHashSet<Long>();
        var recentQuestions = enquiries.stream().filter(e -> e.details().status() == EnquiryStatus.OPEN)
                .limit(RECENT_LIMIT).toList();
        for (var row : recentQuestions) {
            var question = row.details();
            if (question.productId() == null) issues.add("ENQUIRY_WITHOUT_PRODUCT");
            else if (question.recordedOn().isBefore(asOf.minusDays(30))) issues.add("STALE_ENQUIRY");
            else relevant.add(question.productId());
        }
        purchases.stream().limit(RECENT_LIMIT).flatMap(row -> row.lines().stream())
                .forEach(line -> relevant.add(line.productId()));
        var matches = new ArrayList<Product>();
        for (Long id : relevant) {
            Product product = products.get(id);
            String issue = catalogueIssue(product, asOf);
            if (issue != null) issues.add(issue);
            else if (eligible) matches.add(product);
        }
        return new Opportunity(customer, last, days, activity,
                purchases.stream().limit(RECENT_LIMIT).map(Purchase::id).toList(),
                recentQuestions.stream().map(Enquiry::id).toList(),
                interactions.stream().limit(RECENT_LIMIT).map(Interaction::id).toList(),
                matches, List.copyOf(issues));
    }

    static String catalogueIssue(Product product, LocalDate asOf) {
        if (product == null) return "PRODUCT_MISSING";
        var item = product.details();
        if (item.price() == null || item.unitsInStock() == null || item.observedOn() == null) return "MISSING_DETAILS";
        if (item.price().signum() <= 0 || item.unitsInStock() < 0 || item.observedOn().isAfter(asOf)) {
            return "CONTRADICTORY_DETAILS";
        }
        if (item.unitsInStock() == 0) return "OUT_OF_STOCK";
        if (item.observedOn().isBefore(asOf.minusDays(7))) return "STALE_STOCK";
        return null;
    }

    static Metrics metrics(GoalInput goal, List<Purchase> purchases, LocalDate asOf) {
        LocalDate start = goal.startsOn();
        LocalDate end = goal.endsOn();
        long duration = ChronoUnit.DAYS.between(start, end) + 1;
        Rate baseline = rate(start.minusDays(duration), start.minusDays(1), asOf, purchases);
        Rate measurement = rate(start, end, asOf, purchases);
        String status;
        if (asOf.isBefore(start)) status = "NOT_STARTED";
        else if (asOf.isBefore(end)) status = "IN_PROGRESS";
        else if (measurement.eligible() == 0 || baseline.eligible() == 0) status = "INSUFFICIENT_DATA";
        else {
            // Compare exact counts so rounded display values cannot change the result.
            boolean reached = BigDecimal.valueOf(measurement.repeated()).movePointRight(2)
                    .compareTo(goal.targetPercent().multiply(BigDecimal.valueOf(measurement.eligible()))) >= 0;
            boolean improved = (long) measurement.repeated() * baseline.eligible()
                    > (long) baseline.repeated() * measurement.eligible();
            status = reached && improved ? "TARGET_MET" : "TARGET_NOT_MET";
        }
        return new Metrics(baseline, measurement, status);
    }

    private static Rate rate(LocalDate start, LocalDate end, LocalDate asOf, List<Purchase> purchases) {
        if (asOf.isBefore(start)) return new Rate(start, null, 0, 0, null);
        LocalDate through = end.isAfter(asOf) ? asOf : end;
        var eligible = new HashSet<Long>();
        var returned = new HashSet<Long>();
        LocalDate lookback = start.minusDays(COHORT_DAYS);
        for (var purchase : purchases) {
            var date = purchase.purchasedOn();
            if (date.isBefore(lookback) || date.isAfter(through)) continue;
            if (date.isBefore(start)) eligible.add(purchase.customerId());
            else returned.add(purchase.customerId());
        }
        returned.retainAll(eligible);
        BigDecimal percent = eligible.isEmpty() ? null : BigDecimal.valueOf(returned.size()).movePointRight(2)
                .divide(BigDecimal.valueOf(eligible.size()), 2, RoundingMode.HALF_UP);
        return new Rate(start, through, eligible.size(), returned.size(), percent);
    }
}
