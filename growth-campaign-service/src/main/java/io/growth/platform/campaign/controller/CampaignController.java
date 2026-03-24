package io.growth.platform.campaign.controller;

import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignStatusUpdateRequest;
import io.growth.platform.campaign.service.CampaignService;
import io.growth.platform.common.core.exception.BizException;
import io.growth.platform.common.core.exception.CommonErrorCode;
import io.growth.platform.common.core.result.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/campaigns")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @PostMapping
    public Result<CampaignDTO> create(@Valid @RequestBody CampaignCreateRequest request) {
        return Result.success(campaignService.create(request));
    }

    @GetMapping("/{id}")
    public Result<CampaignDTO> getById(@PathVariable Long id) {
        return Result.success(campaignService.getById(id));
    }

    @GetMapping
    public Result<List<CampaignDTO>> list() {
        return Result.success(campaignService.list());
    }

    @PutMapping("/{id}/status")
    public Result<CampaignDTO> updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody CampaignStatusUpdateRequest request) {
        return Result.success(campaignService.updateStatus(id, request));
    }

    @GetMapping("/executions/{id}")
    public Result<CampaignExecutionDTO> getExecution(@PathVariable Long id) {
        return Result.success(campaignService.getExecution(id)
                .orElseThrow(() -> new BizException(CommonErrorCode.NOT_FOUND, "活动执行记录不存在: " + id)));
    }
}
