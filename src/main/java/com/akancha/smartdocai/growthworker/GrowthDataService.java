package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.exception.ResourceNotFoundException;
import com.akancha.smartdocai.service.DocumentGeneratorService;
import com.akancha.smartdocai.service.WorkspaceAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@Transactional(readOnly = true)
class GrowthDataService {
    private final WorkspaceAccess access;
    private final BusinessRepository businesses;
    private final GrowthProductRepository products;
    private final GrowthCustomerRepository customers;
    private final GrowthPurchaseRepository purchases;
    private final GrowthEnquiryRepository enquiries;
    private final GrowthInteractionRepository interactions;
    private final GrowthGoalRepository goals;
    private final GrowthPolicyRepository policies;
    private final DocumentGeneratorService documents;

    GrowthDataService(WorkspaceAccess access, BusinessRepository businesses, GrowthProductRepository products,
                      GrowthCustomerRepository customers, GrowthPurchaseRepository purchases,
                      GrowthEnquiryRepository enquiries, GrowthInteractionRepository interactions,
                      GrowthGoalRepository goals, GrowthPolicyRepository policies, DocumentGeneratorService documents) {
        this.access = access;
        this.businesses = businesses;
        this.products = products;
        this.customers = customers;
        this.purchases = purchases;
        this.enquiries = enquiries;
        this.interactions = interactions;
        this.goals = goals;
        this.policies = policies;
        this.documents = documents;
    }

    List<Profile> profiles() {
        return businesses.findAllByOwnerIdOrderByIdAsc(access.userId()).stream().map(this::profile).toList();
    }

    @Transactional
    public Profile createProfile(ProfileInput input) {
        return profile(businesses.save(new Business(access.userId(), input.name(), input.locality(), input.dataAsOf())));
    }

    Profile profile(Long businessId) {
        return profile(owned(businessId));
    }

    @Transactional
    public Profile updateProfile(Long businessId, ProfileInput input) {
        Business business = lockOwned(businessId);
        if (input.dataAsOf().isBefore(business.dataAsOf)) {
            throw badRequest("The data date cannot move backwards.");
        }
        business.name = input.name();
        business.locality = input.locality();
        business.dataAsOf = input.dataAsOf();
        return profile(business);
    }

    List<Product> products(Long businessId) {
        owned(businessId);
        return products.findAllByBusinessIdOrderByIdAsc(businessId).stream().map(GrowthDataService::product).toList();
    }

    @Transactional
    public Product createProduct(Long businessId, ProductInput input) {
        validateDate(input.observedOn(), owned(businessId));
        return product(products.save(new ProductRecord(businessId, input)));
    }

    @Transactional
    public Product updateProduct(Long businessId, Long productId, ProductInput input) {
        validateDate(input.observedOn(), lockOwned(businessId));
        ProductRecord product = find(products, businessId, productId, "Product");
        if (input.observedOn().isBefore(product.observedOn)) {
            throw badRequest("The stock observation cannot move backwards.");
        }
        product.sku = input.sku();
        product.name = input.name();
        product.price = input.price();
        product.unitsInStock = input.unitsInStock();
        product.observedOn = input.observedOn();
        return product(product);
    }

    List<Customer> customers(Long businessId) {
        owned(businessId);
        return customers.findAllByBusinessIdOrderByIdAsc(businessId).stream().map(GrowthDataService::customer).toList();
    }

    @Transactional
    public Customer createCustomer(Long businessId, CustomerInput input) {
        owned(businessId);
        return customer(customers.save(new CustomerRecord(businessId, input)));
    }

    @Transactional
    public Customer updateCustomer(Long businessId, Long customerId, CustomerInput input) {
        lockOwned(businessId);
        CustomerRecord customer = find(customers, businessId, customerId, "Customer");
        customer.alias = input.alias();
        customer.channel = input.channel();
        customer.consent = input.consent();
        return customer(customer);
    }

    List<Purchase> purchases(Long businessId) {
        owned(businessId);
        var customersById = customers.findAllByBusinessIdOrderByIdAsc(businessId).stream()
                .collect(Collectors.toMap(customer -> customer.id, Function.identity()));
        return purchases.findAllByBusinessIdOrderByIdAsc(businessId).stream()
                .map(receipt -> purchase(receipt, customersById.get(receipt.customerId)))
                .toList();
    }

    @Transactional
    public Purchase createPurchase(Long businessId, PurchaseInput input) {
        validateDate(input.purchasedOn(), lockOwned(businessId));
        CustomerRecord customer = find(customers, businessId, input.customerId(), "Customer");
        var lines = input.lines().stream()
                .map(line -> new PurchaseLine(find(products, businessId, line.productId(), "Product"), line))
                .toList();
        var receipt = purchases.save(new PurchaseRecord(businessId, input, lines));
        return purchase(receipt, customer);
    }

    List<Enquiry> enquiries(Long businessId) {
        owned(businessId);
        return enquiries.findAllByBusinessIdOrderByIdAsc(businessId).stream()
                .map(record -> new Enquiry(record.id, record.details())).toList();
    }

    @Transactional
    public Enquiry createEnquiry(Long businessId, EnquiryInput input) {
        validateDate(input.recordedOn(), lockOwned(businessId));
        find(customers, businessId, input.customerId(), "Customer");
        if (input.productId() != null) find(products, businessId, input.productId(), "Product");
        var saved = enquiries.save(new EnquiryRecord(businessId, input));
        return new Enquiry(saved.id, saved.details());
    }

    @Transactional
    public Enquiry resolveEnquiry(Long businessId, Long enquiryId) {
        lockOwned(businessId);
        var enquiry = find(enquiries, businessId, enquiryId, "Enquiry");
        enquiry.status = EnquiryStatus.RESOLVED;
        return new Enquiry(enquiry.id, enquiry.details());
    }

    List<Interaction> interactions(Long businessId) {
        owned(businessId);
        return interactions.findAllByBusinessIdOrderByIdAsc(businessId).stream()
                .map(record -> new Interaction(record.id, record.details())).toList();
    }

    @Transactional
    public Interaction createInteraction(Long businessId, InteractionInput input) {
        validateDate(input.recordedOn(), lockOwned(businessId));
        find(customers, businessId, input.customerId(), "Customer");
        if (input.channel() == Channel.NONE) throw badRequest("Select the channel used for this interaction.");
        var saved = interactions.save(new InteractionRecord(businessId, input));
        return new Interaction(saved.id, saved.details());
    }

    GoalInput goal(Long businessId) {
        owned(businessId);
        return goals.findByBusinessId(businessId).map(GoalRecord::details).orElse(null);
    }

    @Transactional
    public GoalInput saveGoal(Long businessId, GoalInput input) {
        lockOwned(businessId);
        long elapsedDays = ChronoUnit.DAYS.between(input.startsOn(), input.endsOn());
        if (elapsedDays < 0 || elapsedDays >= 366 || input.startsOn().getYear() < 2000
                || input.endsOn().getYear() > 2100) {
            throw badRequest("Choose a measurement window of 1 to 366 days between 2000 and 2100.");
        }
        var existing = goals.findByBusinessId(businessId);
        if (existing.isEmpty()) return goals.save(new GoalRecord(businessId, input)).details();
        var goal = existing.get();
        goal.inactivityDays = input.inactivityDays();
        goal.startsOn = input.startsOn();
        goal.endsOn = input.endsOn();
        goal.targetPercent = input.targetPercent();
        return goal.details();
    }

    List<Policy> policies(Long businessId) {
        owned(businessId);
        return policies.findAllByBusinessIdOrderByIdAsc(businessId).stream().map(PolicyRecord::view).toList();
    }

    @Transactional
    public Policy createPolicy(Long businessId, PolicyInput input) {
        Business business = lockOwned(businessId);
        boolean hasText = input.text() != null && !input.text().isBlank();
        if (hasText == (input.smartDocProjectId() != null)) {
            throw badRequest("Supply policy text or choose one owned SmartDocAI project to copy.");
        }
        if (hasText) {
            return policies.save(new PolicyRecord(businessId, input.title(), input.text(), PolicySource.ENTERED,
                    null, business.dataAsOf)).view();
        }
        var document = documents.getLatestDocumentation(input.smartDocProjectId());
        if (document.getContent().length() > 12000) throw badRequest("The source document exceeds 12,000 characters.");
        return policies.save(new PolicyRecord(businessId, input.title(), document.getContent(), PolicySource.SMARTDOCAI,
                document.getId(), business.dataAsOf)).view();
    }

    Business owned(Long businessId) {
        return businesses.findByIdAndOwnerId(businessId, access.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
    }

    Business lockOwned(Long businessId) {
        return businesses.lockOwned(businessId, access.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
    }

    private Profile profile(Business business) {
        return new Profile(business.id, business.name, business.locality, business.dataAsOf, "INR");
    }

    static Product product(ProductRecord product) {
        return new Product(product.id, product.details());
    }

    static Customer customer(CustomerRecord customer) {
        return new Customer(customer.id, customer.details());
    }

    private Purchase purchase(PurchaseRecord purchase, CustomerRecord customer) {
        var lines = purchase.lines.stream().map(PurchaseLine::view).toList();
        BigDecimal total = lines.stream().map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Purchase(purchase.id, purchase.customerId, customer == null ? null : customer.alias,
                purchase.receipt, purchase.purchasedOn, total, lines);
    }

    private <T extends BusinessRecord> T find(BusinessRecords<T> repository, Long businessId, Long id, String resource) {
        return repository.findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException(resource + " not found"));
    }

    private void validateDate(LocalDate date, Business business) {
        if (date.isAfter(business.dataAsOf) || date.getYear() < 2000) {
            throw badRequest("Record dates must be between 2000 and the business data date.");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(BAD_REQUEST, message);
    }
}
