package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/growthworker")
public class GrowthWorkerController {

    @GetMapping("/workspace")
    public ApiResponse<Workspace> workspace() {
        return new ApiResponse<>(true, "Workspace available", new Workspace("Autonomous AI Worker"));
    }

    public record Workspace(String name) {}
}
