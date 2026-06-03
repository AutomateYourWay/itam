package com.itam.itam.agent;

import com.itam.itam.agent.dto.OfflineAgentResponse;
import com.itam.itam.common.response.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for stale endpoint classifications. */
@RestController
@RequestMapping("/v1/agents/offline")
public class OfflineAgentController {

    private final OfflineAgentService offlineAgentService;

    public OfflineAgentController(OfflineAgentService offlineAgentService) {
        this.offlineAgentService = offlineAgentService;
    }

    @GetMapping
    public ApiResponse<List<OfflineAgentResponse>> list() {
        return ApiResponse.success(offlineAgentService.list());
    }
}
