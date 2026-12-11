package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@RestController
@RequestMapping("/api/growthworker/businesses")
class BusinessController {
    private final GrowthDataService data;
    private final GrowthAnalysisService analysis;
    private final GrocerySample sample;

    BusinessController(GrowthDataService data, GrowthAnalysisService analysis, GrocerySample sample) {
        this.data = data;
        this.analysis = analysis;
        this.sample = sample;
    }

    @PostMapping("/sample")
    ApiResponse<Profile> sample() {
        return ok(sample.load());
    }

    @GetMapping("/{id}/snapshot")
    ApiResponse<GrowthAnalysisService.Snapshot> snapshot(@PathVariable Long id) {
        return ok(analysis.snapshot(id));
    }

    @GetMapping("/{id}/overview")
    ApiResponse<Overview> overview(@PathVariable Long id) {
        return ok(analysis.snapshot(id).overview());
    }

    @GetMapping("/{id}/opportunities")
    ApiResponse<List<Opportunity>> opportunities(@PathVariable Long id) {
        return ok(analysis.snapshot(id).opportunities());
    }

    @GetMapping("/{id}/customers/{customerId}/context")
    ApiResponse<GrowthAnalysisService.CustomerContext> context(@PathVariable Long id, @PathVariable Long customerId) {
        return ok(analysis.context(id, customerId));
    }

    @PutMapping("/{id}/enquiries/{enquiryId}/resolve")
    ApiResponse<Enquiry> resolve(@PathVariable Long id, @PathVariable Long enquiryId) {
        return ok(data.resolveEnquiry(id, enquiryId));
    }

    @GetMapping
    ApiResponse<List<Profile>> profiles() {
        return ok(data.profiles());
    }

    @GetMapping("/{id}")
    ApiResponse<Profile> profile(@PathVariable Long id) {
        return ok(data.profile(id));
    }

    @GetMapping("/{id}/products")
    ApiResponse<List<Product>> products(@PathVariable Long id) {
        return ok(data.products(id));
    }

    @GetMapping("/{id}/customers")
    ApiResponse<List<Customer>> customers(@PathVariable Long id) {
        return ok(data.customers(id));
    }

    @GetMapping("/{id}/transactions")
    ApiResponse<List<Purchase>> purchases(@PathVariable Long id) {
        return ok(data.purchases(id));
    }

    @GetMapping("/{id}/enquiries")
    ApiResponse<List<Enquiry>> enquiries(@PathVariable Long id) {
        return ok(data.enquiries(id));
    }

    @GetMapping("/{id}/interactions")
    ApiResponse<List<Interaction>> interactions(@PathVariable Long id) {
        return ok(data.interactions(id));
    }

    @GetMapping("/{id}/goal")
    ApiResponse<GoalInput> goal(@PathVariable Long id) {
        return ok(data.goal(id));
    }

    @GetMapping("/{id}/policies")
    ApiResponse<List<Policy>> policies(@PathVariable Long id) {
        return ok(data.policies(id));
    }

    @PostMapping
    ApiResponse<Profile> createProfile(@Valid @RequestBody ProfileInput input) {
        return ok(data.createProfile(input));
    }

    @PutMapping("/{id}")
    ApiResponse<Profile> updateProfile(@PathVariable Long id, @Valid @RequestBody ProfileInput input) {
        return ok(data.updateProfile(id, input));
    }

    @PostMapping("/{id}/products")
    ApiResponse<Product> createProduct(@PathVariable Long id, @Valid @RequestBody ProductInput input) {
        return ok(data.createProduct(id, input));
    }

    @PutMapping("/{id}/products/{productId}")
    ApiResponse<Product> updateProduct(@PathVariable Long id,
                                        @PathVariable Long productId,
                                        @Valid @RequestBody ProductInput input) {
        return ok(data.updateProduct(id, productId, input));
    }

    @PostMapping("/{id}/customers")
    ApiResponse<Customer> createCustomer(@PathVariable Long id, @Valid @RequestBody CustomerInput input) {
        return ok(data.createCustomer(id, input));
    }

    @PutMapping("/{id}/customers/{customerId}")
    ApiResponse<Customer> updateCustomer(@PathVariable Long id,
                                        @PathVariable Long customerId,
                                        @Valid @RequestBody CustomerInput input) {
        return ok(data.updateCustomer(id, customerId, input));
    }

    @PostMapping("/{id}/transactions")
    ApiResponse<Purchase> createPurchase(@PathVariable Long id, @Valid @RequestBody PurchaseInput input) {
        return ok(data.createPurchase(id, input));
    }

    @PostMapping("/{id}/enquiries")
    ApiResponse<Enquiry> createEnquiry(@PathVariable Long id, @Valid @RequestBody EnquiryInput input) {
        return ok(data.createEnquiry(id, input));
    }

    @PostMapping("/{id}/interactions")
    ApiResponse<Interaction> createInteraction(@PathVariable Long id, @Valid @RequestBody InteractionInput input) {
        return ok(data.createInteraction(id, input));
    }

    @PutMapping("/{id}/goal")
    ApiResponse<GoalInput> saveGoal(@PathVariable Long id, @Valid @RequestBody GoalInput input) {
        return ok(data.saveGoal(id, input));
    }

    @PostMapping("/{id}/policies")
    ApiResponse<Policy> createPolicy(@PathVariable Long id, @Valid @RequestBody PolicyInput input) {
        return ok(data.createPolicy(id, input));
    }

    private <T> ApiResponse<T> ok(T value) {
        return new ApiResponse<>(true, "OK", value);
    }
}
