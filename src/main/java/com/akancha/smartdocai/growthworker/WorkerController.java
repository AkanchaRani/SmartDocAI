package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/growthworker/businesses/{business}/runs")
class WorkerController {
    record Start(@NotNull UUID requestKey) {}
    record Decision(boolean policiesReviewed) {}
    private final WorkerWorkflow worker;
    WorkerController(WorkerWorkflow worker){this.worker=worker;}

    @GetMapping
    ApiResponse<List<WorkerWorkflow.Item>> list(@PathVariable long business){return ok(worker.history(business));}
    @PostMapping
    ApiResponse<WorkerWorkflow.Detail> start(@PathVariable long business,@Valid @RequestBody Start input){
        return ok(worker.detail(business,worker.start(business,input.requestKey())));
    }
    @GetMapping("/{id}")
    ApiResponse<WorkerWorkflow.Detail> detail(@PathVariable long business,@PathVariable long id){
        return ok(worker.detail(business,id));
    }
    @PostMapping("/{id}/{command:pause|resume|approve|reject|reassess}")
    ApiResponse<WorkerWorkflow.Detail> command(@PathVariable long business,@PathVariable long id,
                @PathVariable String command,@RequestBody(required=false) Decision decision){
        worker.command(business,id,command,decision!=null && decision.policiesReviewed());
        return ok(worker.detail(business,id));
    }
    private <T> ApiResponse<T> ok(T data){return new ApiResponse<>(true,"OK",data);}
}
