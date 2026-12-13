package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GrowthPilotTests {
    private static final String ROOT = "/api/growthworker/businesses";
    private static final LocalDate DATE = LocalDate.of(2026, 6, 30);
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ObjectMapper json;
    private RequestPostProcessor owner;
    private RequestPostProcessor other;

    @BeforeEach
    void accounts() {
        owner = account("one");
        other = account("two");
    }

    private RequestPostProcessor account(String alias) {
        var user = users.save(new User(null, alias, alias + "@grocery.test", null, "USER"));
        return authentication(UsernamePasswordAuthenticationToken.authenticated(user.getId(), null, List.of()));
    }

    private ResultActions write(String method, String path, Object body) throws Exception {
        return mvc.perform(request(org.springframework.http.HttpMethod.valueOf(method), path)
                .with(owner).with(csrf()).contentType("application/json").content(json.writeValueAsBytes(body)));
    }

    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("data");
    }

    private JsonNode read(String path) throws Exception {
        return data(mvc.perform(get(path).with(owner)));
    }

    private String sample() throws Exception {
        return ROOT + "/" + data(write("POST", ROOT + "/sample", Map.of())).get("id").asLong();
    }

    private String emptyShop() throws Exception {
        return ROOT + "/" + data(write("POST", ROOT, new ProfileInput("Second shop", "Ranchi", DATE))).get("id").asLong();
    }

    @Test
    void reportsMatchReceiptsRespectDatesAndProtectExports() throws Exception {
        String shop=sample();
        String query="?from=2026-06-01&to=2026-06-30&kind=MONTHLY&group=DAILY";
        JsonNode snapshot=read(shop+"/snapshot");
        BigDecimal total=BigDecimal.ZERO;
        for(JsonNode p:snapshot.get("transactions"))if(p.get("purchasedOn").asText().startsWith("2026-06"))
            total=total.add(p.get("total").decimalValue());
        JsonNode report=read(shop+"/reports"+query);
        BigDecimal chartTotal=BigDecimal.ZERO;
        for(JsonNode point:report.at("/charts/0/points"))chartTotal=chartTotal.add(point.get("value").decimalValue());
        assertThat(chartTotal).isEqualByComparingTo(total);
        assertThat(report.at("/charts/0/points").size()).isEqualTo(30);
        assertThat(report.toString()).doesNotContain("Bhavna","customerAlias","question");
        var retention=read(shop+"/reports?from=2026-06-01&to=2026-06-30&kind=RETENTION&group=MONTHLY");
        assertThat(retention.at("/charts/1/points/0/value").decimalValue()).isEqualByComparingTo("50");
        var empty=read(shop+"/reports?from=2026-01-01&to=2026-01-02&kind=SALES&group=DAILY");
        assertThat(empty.at("/charts/0/points/0/value").decimalValue()).isEqualByComparingTo("0");
        byte[] pdf=mvc.perform(get(shop+"/reports/pdf"+query).with(owner)).andExpect(status().isOk())
            .andExpect(content().contentType("application/pdf")).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf,0,4,java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        String csv=mvc.perform(get(shop+"/reports/csv"+query).with(owner)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).contains("Recorded sales","Synthetic store records").doesNotContain("Bhavna");
        for(String suffix:List.of("", "/csv", "/pdf")){
            mvc.perform(get(shop+"/reports"+suffix+query)).andExpect(status().isUnauthorized());
            mvc.perform(get(shop+"/reports"+suffix+query).with(other)).andExpect(status().isNotFound());
        }
        mvc.perform(get(shop+"/reports?from=2026-06-30&to=2026-06-01").with(owner)).andExpect(status().isBadRequest());
    }
    @Test
    void sampleIsRepeatableAndCountsReturningCustomersOnce() throws Exception {
        String shop = sample();
        assertThat(sample()).isEqualTo(shop);
        JsonNode snapshot = read(shop + "/snapshot");
        assertThat(snapshot.get("transactions").size()).isEqualTo(18);
        assertThat(snapshot.get("products").size()).isEqualTo(6);
        assertThat(snapshot.get("customers").size()).isEqualTo(12);
        assertThat(snapshot.at("/overview/inactiveCustomers").asInt()).isEqualTo(7);
        var metrics = snapshot.at("/overview/metrics");
        assertThat(metrics.at("/baseline/percent").asDouble()).isEqualTo(40);
        assertThat(metrics.at("/measurement/eligible").asInt()).isEqualTo(8);
        assertThat(metrics.at("/measurement/repeated").asInt()).isEqualTo(4);
        assertThat(metrics.at("/measurement/percent").asDouble()).isEqualTo(50);
        assertThat(metrics.get("status").asText()).isEqualTo("TARGET_NOT_MET");
        data(write("PUT", shop + "/goal", new GoalInput(31, DATE.withDayOfMonth(1), DATE, BigDecimal.valueOf(50))));
        var overview = read(shop + "/overview");
        assertThat(overview.get("inactiveCustomers").asInt()).isEqualTo(6);
        assertThat(overview.at("/metrics/status").asText()).isEqualTo("TARGET_MET");
    }

    @Test
    void contextUsesEvidenceAndExcludesUnreliableOrUnconsentedMatches() throws Exception {
        String shop = sample();
        var customers = read(shop + "/customers");
        var bhavna = customers.get(1).get("id");
        String path = shop + "/customers/" + bhavna + "/context";
        var context = read(path);
        assertThat(context).isEqualTo(read(path));
        assertThat(context.at("/summary/daysSincePurchase").asInt()).isEqualTo(30);
        assertThat(context.at("/summary/products/0/details/sku").asText()).isEqualTo("ATTA5");
        assertThat(context.get("interactions").size()).isEqualTo(1);
        assertThat(context.get("policies").size()).isEqualTo(2);
        var opportunities = read(shop + "/opportunities");
        assertThat(opportunities.size()).isEqualTo(7);
        for (var row : opportunities) {
            String alias = row.at("/customer/details/alias").asText();
            String reason = switch (alias) {
                case "Chirag" -> "CONSENT_WITHOUT_CHANNEL";
                case "Deepa" -> "STALE_STOCK";
                case "Ira" -> "OUT_OF_STOCK";
                case "Eshan", "Kunal" -> "CONTACT_NOT_AUTHORIZED";
                default -> null;
            };
            if (reason != null) {
                assertThat(row.get("products").size()).isZero();
                assertThat(row.get("issues").toString()).contains(reason);
            }
        }
        var missing = read(shop + "/customers/" + customers.get(11).get("id") + "/context");
        assertThat(missing.at("/summary/issues").toString()).contains("NO_PURCHASE_HISTORY", "ENQUIRY_WITHOUT_PRODUCT");
        data(write("PUT", shop + "/enquiries/" + context.at("/enquiries/0/id") + "/resolve", Map.of()));
        assertThat(read(path).get("enquiries").size()).isZero();
    }

    @Test
    void createsBusinessDataAndRetainsHistoricalPrices() throws Exception {
        String shop = emptyShop();
        long customer = data(write("POST", shop + "/customers",
                new CustomerInput("Shopper", Channel.PHONE, Consent.GRANTED))).get("id").asLong();
        long product = data(write("POST", shop + "/products",
                new ProductInput("R1", "Rice", new BigDecimal("60.25"), 4, DATE))).get("id").asLong();
        var receipt = new PurchaseInput(customer, "B-01", DATE.minusDays(45),
                List.of(new LineInput(product, 2, new BigDecimal("51.75"))));
        data(write("POST", shop + "/transactions", receipt));
        data(write("PUT", shop + "/products/" + product, new ProductInput("R1", "Rice", BigDecimal.TEN, 0, DATE)));
        assertThat(read(shop + "/transactions").at("/0/total").asDouble()).isEqualTo(103.50);
        assertThat(read(shop + "/opportunities").at("/0/products").size()).isZero();
        data(write("POST", shop + "/interactions", new InteractionInput(customer, DATE, Channel.IN_STORE, "Sample visit")));
        data(write("POST", shop + "/enquiries", new EnquiryInput(customer, product, DATE, "Restock?", EnquiryStatus.OPEN)));
        assertThat(read(shop + "/interactions").at("/0/details/note").asText()).isEqualTo("Sample visit");
        assertThat(read(shop + "/enquiries").at("/0/details/question").asText()).isEqualTo("Restock?");
    }

    @Test
    void refusesOtherShopsAccountsAndAnonymousRequests() throws Exception {
        mvc.perform(get(ROOT)).andExpect(status().isUnauthorized());
        mvc.perform(post(ROOT + "/sample").with(owner)).andExpect(status().isForbidden());
        String shop = sample();
        String second = emptyShop();
        var id = read(shop + "/customers").get(0).get("id").asLong();
        for (String suffix : List.of("", "/snapshot", "/customers", "/products", "/transactions", "/policies",
                "/goal", "/enquiries", "/interactions", "/opportunities", "/customers/" + id + "/context")) {
            mvc.perform(get(shop + suffix).with(other)).andExpect(status().isNotFound());
        }
        mvc.perform(get(second + "/customers/" + id + "/context").with(owner)).andExpect(status().isNotFound());
        write("POST", second + "/interactions", new InteractionInput(id, DATE, Channel.PHONE, "Test"))
                .andExpect(status().isNotFound());
        long local = data(write("POST", second + "/customers", new CustomerInput("Own", Channel.NONE, Consent.UNKNOWN)))
                .get("id").asLong();
        var product = read(shop + "/products").get(0).get("id").asLong();
        write("POST", second + "/transactions", new PurchaseInput(local, "X", DATE,
                List.of(new LineInput(product, 1, BigDecimal.ONE)))).andExpect(status().isNotFound());
        assertThat(read(second + "/transactions").size()).isZero();
        mvc.perform(put(shop + "/goal").with(other).with(csrf()).contentType("application/json")
                .content(json.writeValueAsBytes(new GoalInput(7, DATE, DATE, BigDecimal.TEN))))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsMissingPricesInvalidDatesAndEmptyCohorts() throws Exception {
        String shop = emptyShop();
        write("POST", shop + "/products", new ProductInput("T", "Tea", null, 5, DATE)).andExpect(status().isBadRequest());
        write("POST", shop + "/products", new ProductInput("T", "Tea", BigDecimal.ONE, 5, DATE.plusDays(1)))
                .andExpect(status().isBadRequest());
        write("PUT", shop + "/goal", new GoalInput(30, DATE, DATE.minusDays(1), BigDecimal.TEN))
                .andExpect(status().isBadRequest());
        data(write("PUT", shop + "/goal", new GoalInput(30, DATE, DATE, BigDecimal.TEN)));
        var metrics = read(shop + "/overview").get("metrics");
        assertThat(metrics.at("/measurement/percent").isNull()).isTrue();
        assertThat(metrics.get("status").asText()).isEqualTo("INSUFFICIENT_DATA");
    }

    @Test
    void copiesOnlyExplicitOwnedDocumentsIntoOnePolicyCollection() throws Exception {
        String shop = emptyShop();
        var projectId = data(write("POST", "/projects", Map.of("projectName", "Grocery terms", "status", "Planned")))
                .get("id").asLong();
        data(write("POST", "/generate/" + projectId, Map.of()));
        assertThat(read(shop + "/policies").size()).isZero();
        var copy = new PolicyInput("Terms", null, projectId);
        assertThat(data(write("POST", shop + "/policies", copy)).get("text").asText()).contains("Grocery terms");
        assertThat(read(sample() + "/policies").toString()).doesNotContain("Grocery terms");
        owner = other;
        write("POST", emptyShop() + "/policies", copy).andExpect(status().isNotFound());
    }
}
