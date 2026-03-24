package io.growth.platform.campaign.service.action;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ActionExecutionResult {

    private ActionExecutionStatus status;
    private String message;
}
