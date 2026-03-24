package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.CampaignStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CampaignStatusUpdateRequest {

    @NotNull
    private CampaignStatus status;
}
