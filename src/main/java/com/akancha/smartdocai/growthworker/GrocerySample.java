package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.service.WorkspaceAccess;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Service
class GrocerySample {
    private static final LocalDate AS_OF = LocalDate.of(2026, 6, 30);
    private final WorkspaceAccess access;
    private final EntityManager entityManager;
    private final BusinessRepository businesses;
    private final GrowthDataService data;

    GrocerySample(WorkspaceAccess access, EntityManager entityManager, BusinessRepository businesses,
                  GrowthDataService data) {
        this.access = access;
        this.entityManager = entityManager;
        this.businesses = businesses;
        this.data = data;
    }

    @Transactional
    public Profile load() {
        Long owner = access.userId();
        entityManager.find(User.class, owner, LockModeType.PESSIMISTIC_WRITE);
        var existing = businesses.findByOwnerIdAndSampleOwner(owner, owner);
        if (existing.isPresent()) return data.profile(existing.get().id);

        var shop = new Business(owner, "Gulmohar Kirana · Sample", "Patna", AS_OF);
        shop.sampleOwner = owner;
        Long id = businesses.save(shop).id;
        var rice = item(id, "RICE5", "Sona masoori rice · 5 kg", 335, 14, 1);
        var dal = item(id, "DAL1", "Toor dal · 1 kg", 148, 18, 2);
        var flour = item(id, "ATTA5", "Wheat flour · 5 kg", 225, 9, 0);
        var tea = item(id, "TEA250", "Assam tea · 250 g", 125, 0, 2);
        var oil = item(id, "OIL1", "Mustard oil · 1 L", 165, 6, 12);
        var soap = item(id, "SOAP4", "Bath soap · pack of 4", 112, 20, 3);

        var a = customer(id, "Asha", Channel.WHATSAPP, Consent.GRANTED);
        var b = customer(id, "Bhavna", Channel.PHONE, Consent.GRANTED);
        var c = customer(id, "Chirag", Channel.NONE, Consent.GRANTED);
        var d = customer(id, "Deepa", Channel.WHATSAPP, Consent.GRANTED);
        var e = customer(id, "Eshan", Channel.PHONE, Consent.DECLINED);
        var f = customer(id, "Farah", Channel.IN_STORE, Consent.GRANTED);
        var g = customer(id, "Gopal", Channel.PHONE, Consent.GRANTED);
        var h = customer(id, "Hema", Channel.NONE, Consent.UNKNOWN);
        var i = customer(id, "Ira", Channel.WHATSAPP, Consent.GRANTED);
        var j = customer(id, "Jyoti", Channel.PHONE, Consent.GRANTED);
        var k = customer(id, "Kunal", Channel.WHATSAPP, Consent.UNKNOWN);
        var l = customer(id, "Leela", Channel.IN_STORE, Consent.GRANTED);

        receipt(id, a, "A01", 88, rice);
        receipt(id, b, "A02", 84, dal, rice);
        receipt(id, c, "A03", 78, soap);
        receipt(id, d, "A04", 70, oil);
        receipt(id, e, "A05", 61, flour);
        receipt(id, a, "M01", 59, flour);
        receipt(id, f, "M02", 56, rice);
        receipt(id, g, "M03", 54, dal);
        receipt(id, h, "M04", 50, soap);
        receipt(id, i, "M05", 48, tea);
        receipt(id, j, "M06", 42, rice, dal);
        receipt(id, k, "M07", 35, flour);
        receipt(id, b, "M08", 30, dal);
        receipt(id, a, "J01", 29, dal);
        receipt(id, f, "J02", 23, rice);
        receipt(id, g, "J03", 15, flour);
        receipt(id, h, "J04", 7, soap);
        receipt(id, f, "J05", 0, dal, flour);

        data.createEnquiry(id, new EnquiryInput(b.id(), flour.id(), AS_OF.minusDays(3),
                "Do you have a five kilo bag of atta?", EnquiryStatus.OPEN));
        data.createEnquiry(id, new EnquiryInput(i.id(), tea.id(), AS_OF.minusDays(2),
                "When will the tea be back?", EnquiryStatus.OPEN));
        data.createEnquiry(id, new EnquiryInput(l.id(), null, AS_OF.minusDays(1),
                "Is there a smaller pack?", EnquiryStatus.OPEN));
        data.createInteraction(id, new InteractionInput(b.id(), AS_OF.minusDays(3), Channel.IN_STORE,
                "Asked about flour while collecting an order for a neighbour."));
        data.createInteraction(id, new InteractionInput(e.id(), AS_OF.minusDays(22), Channel.IN_STORE,
                "Requested no promotional calls."));
        data.createPolicy(id, new PolicyInput("Product availability",
                "Confirm current shelf stock before discussing a product. Do not promise a restock date.", null));
        data.createPolicy(id, new PolicyInput("Customer preferences",
                "Respect opt-outs. Confirm the preferred channel before any follow-up.", null));
        data.saveGoal(id, new GoalInput(30, AS_OF.withDayOfMonth(1), AS_OF, BigDecimal.valueOf(60)));
        return data.profile(id);
    }

    private Product item(Long id, String sku, String name, int price, int stock, int age) {
        return data.createProduct(id, new ProductInput(sku, name, BigDecimal.valueOf(price), stock, AS_OF.minusDays(age)));
    }

    private Customer customer(Long id, String alias, Channel channel, Consent consent) {
        return data.createCustomer(id, new CustomerInput(alias, channel, consent));
    }

    private void receipt(Long id, Customer customer, String receipt, int age, Product... products) {
        var lines = List.of(products).stream().map(p -> new LineInput(p.id(), 1, p.details().price())).toList();
        data.createPurchase(id, new PurchaseInput(customer.id(), receipt, AS_OF.minusDays(age), lines));
    }
}
