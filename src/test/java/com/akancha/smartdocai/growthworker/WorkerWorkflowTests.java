package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static com.akancha.smartdocai.growthworker.GrowthDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="GROWTH_MODEL_BACKEND=reference")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class WorkerWorkflowTests {
    @Autowired WorkerWorkflow work;
    @Autowired WorkerRunner runner;
    @Autowired UserRepository users;
    @Autowired GrocerySample sample;
    @Autowired GrowthDataService data;
    @Autowired WorkerRuns runs;
    @Autowired MockMvc mvc;
    @MockitoSpyBean ReferencePlanner planner;
    long shop,owner;
    @BeforeEach void fixture() {
        owner=account();
        login(owner);
        shop=sample.load().id();
    }
    long account(){return users.save(new User(null,"Synthetic","fixture-"+UUID.randomUUID()+"@example.test",null,"USER")).getId();}
    static void login(long id){SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(id,null,List.of()));}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    long ready(){
        long id=work.start(shop,UUID.randomUUID());
        runner.step(id);runner.step(id);runner.step(id);
        assertThat(work.detail(shop,id).run().stage()).isEqualTo("AWAITING_APPROVAL");
        return id;
    }

    @Test void simulatedExecutionIsIdempotentAndLaterReceiptsAreObserved() {
        UUID key=UUID.randomUUID();
        long id=work.start(shop,key);
        assertThat(work.start(shop,key)).isEqualTo(id);
        runner.step(id);
        work.command(shop,id,"pause",false);runner.step(id);
        assertThat(work.detail(shop,id).run().stage()).isEqualTo("ANALYZING");
        work.command(shop,id,"resume",false);runner.step(id);runner.step(id);
        var plan=work.detail(shop,id);
        var opt=plan.evidence().options().get(plan.selected()-1);
        assertThat(plan.run().planner()).isEqualTo("reference/deterministic");
        assertThat(plan.draft()).contains(opt.product().details().name());
        assertThat(opt.sources()).extracting(WorkerContext.Source::type).contains("ENQUIRY");
        assertThatThrownBy(()->work.command(shop,id,"approve",false)).isInstanceOf(RuntimeException.class);
        int count=data.interactions(shop).size();
        work.command(shop,id,"approve",true);work.command(shop,id,"approve",true);
        runner.step(id);runner.step(id);
        assertThat(data.interactions(shop)).hasSize(count+1);
        assertThat(work.detail(shop,id).measured().measurement().repeated()).isEqualTo(4);
        var p=data.profile(shop);
        data.updateProfile(shop,new ProfileInput(p.name(),p.locality(),p.dataAsOf().plusDays(1)));
        data.createPurchase(shop,new PurchaseInput(opt.customer(),"NEXT-SYNTHETIC",p.dataAsOf().plusDays(1),
                List.of(new LineInput(opt.product().id(),1,opt.product().details().price()))));
        work.command(shop,id,"reassess",false);
        assertThat(work.detail(shop,id).outcomeReceiptId()).isNotNull();
        assertThat(work.detail(shop,id).run().result()).isEqualTo("RETURN_OBSERVED");
        assertThat(work.detail(shop,id).measured().measurement().repeated()).isEqualTo(4);
    }

    @Test void changedPriceStockConsentAndPoliciesBlockApprovedActions() {
        for(String change:List.of("price","stock","consent","policy")){
            if(!change.equals("price")) {owner=account();login(owner);shop=sample.load().id();}
            long id=ready();
            var o=work.detail(shop,id).evidence().options().getFirst();
            work.command(shop,id,"approve",true);
            var p=o.product().details();
            switch(change){
                case "price","stock" -> data.updateProduct(shop,o.product().id(),new ProductInput(p.sku(),p.name(),
                        change.equals("price")?p.price().add(BigDecimal.ONE):p.price(),
                        change.equals("stock")?0:p.unitsInStock(),p.observedOn()));
                case "consent" -> data.updateCustomer(shop,o.customer(),new CustomerInput("Synthetic",o.channel(),Consent.DECLINED));
                case "policy" -> data.createPolicy(shop,new PolicyInput("BLOCK_FOLLOWUP","Suspend outreach.",null));
            }
            runner.step(id);
            assertThat(work.detail(shop,id).run().result()).isEqualTo("EVIDENCE_CHANGED");
            assertThat(work.detail(shop,id).run().interactionId()).isNull();
        }
    }

    @Test void rejectedPlansAndCompletedActionsAreRememberedAcrossRuns(){
        long id=ready();
        long customer=work.detail(shop,id).run().customerId();
        work.command(shop,id,"reject",false);
        assertThatThrownBy(()->work.command(shop,id,"approve",true)).isInstanceOf(RuntimeException.class);
        long next=work.start(shop,UUID.randomUUID());runner.step(next);runner.step(next);
        assertThat(work.detail(shop,next).evidence().options()).noneMatch(o->o.customer()==customer);
        assertThat(work.detail(shop,id).run().interactionId()).isNull();
    }

    @Autowired WorkerMemory memory;

    @Test void retrievesOnlyRelevantOutcomeMemoryWithinOwnedBusiness(){
        long id=ready();
        var plan=work.detail(shop,id);
        var option=plan.evidence().options().get(plan.selected()-1);
        work.command(shop,id,"approve",true);
        runner.step(id);
        var recalled=memory.recall(shop,List.of(option));
        assertThat(recalled).hasSize(1);
        assertThat(recalled.getFirst().runId()).isEqualTo(id);
        assertThat(recalled.getFirst().relationship()).isEqualTo("SAME_CUSTOMER");
        assertThat(memory.recall(-1L,List.of(option))).isEmpty();
        assertThat(WorkerMemory.similarity("Wheat flour","wheat flour 5 kg")).isGreaterThan(0.5);
        assertThat(WorkerMemory.similarity("Rice","Tea")).isZero();
    }

    @Test void invalidToolAndUnavailableProviderFailWithoutFallback(){
        doReturn(new WorkerPlanner.Choice("EXECUTE",1,"ENQUIRY")).when(planner).plan(anyString(),anyInt());
        long id=work.start(shop,UUID.randomUUID());runner.step(id);runner.step(id);runner.step(id);
        assertThat(work.detail(shop,id).run().result()).isEqualTo("INVALID_MODEL_RESPONSE");
        doThrow(new WorkerPlanner.Failure("PROVIDER_UNAVAILABLE",true)).when(planner).plan(anyString(),anyInt());
        long second=work.start(shop,UUID.randomUUID());runner.step(second);runner.step(second);
        for(int i=1;i<=3;i++){
            runner.step(second);
            assertThat(work.detail(shop,second).run().attempts()).isEqualTo(i);
            if(i<3){runner.step(second);var r=runs.findById(second).orElseThrow();r.nextAttempt=Instant.now().minusSeconds(1);runs.save(r);}
        }
        var failed=work.detail(shop,second);
        assertThat(failed.run().stage()).isEqualTo("FAILED");
        assertThat(failed.run().result()).isEqualTo("PROVIDER_UNAVAILABLE");
        assertThat(failed.draft()).isNull();
    }

    @Test void runRoutesCheckSessionCsrfBusinessAndOwner() throws Exception {
        long id=ready();
        String root="/api/growthworker/businesses/"+shop+"/runs";
        var auth=authentication(SecurityContextHolder.getContext().getAuthentication());
        var other=authentication(UsernamePasswordAuthenticationToken.authenticated(account(),null,List.of()));
        SecurityContextHolder.clearContext();
        mvc.perform(get(root)).andExpect(status().isUnauthorized());
        mvc.perform(post(root+"/"+id+"/approve").with(auth)).andExpect(status().isForbidden());
        mvc.perform(get(root+"/"+id).with(other)).andExpect(status().isNotFound());
        mvc.perform(post(root+"/"+id+"/approve").with(other).with(csrf())).andExpect(status().isNotFound());
        login(owner);
        long second=data.createProfile(new ProfileInput("Synthetic second","Patna",LocalDate.of(2026,6,30))).id();
        assertThatThrownBy(()->work.command(second,id,"reject",false)).isInstanceOf(com.akancha.smartdocai.exception.ResourceNotFoundException.class);
    }
}
