package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionDTO;
import io.growth.platform.campaign.api.dto.CampaignActionExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignTriggerRuleDTO;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class CampaignAssembler {

    public CampaignDefinition toCampaignDefinition(CampaignCreateRequest request) {
        CampaignDefinition campaign = new CampaignDefinition();
        campaign.setCampaignCode(request.getCampaignCode());
        campaign.setCampaignName(request.getCampaignName());
        campaign.setDescription(request.getDescription());
        campaign.setTriggerType(request.getTriggerType());
        campaign.setPriority(request.getPriority() != null ? request.getPriority() : 0);
        campaign.setStartTime(request.getStartTime());
        campaign.setEndTime(request.getEndTime());
        campaign.setTriggerRule(toTriggerRule(request.getTriggerRule()));
        campaign.setActions(toActions(request.getActions()));
        campaign.setCreatedTime(LocalDateTime.now());
        campaign.setUpdatedTime(campaign.getCreatedTime());
        return campaign;
    }

    public CampaignTriggerRule toTriggerRule(CampaignTriggerRuleDTO dto) {
        CampaignTriggerRule rule = new CampaignTriggerRule();
        rule.setEventName(dto.getEventName());
        rule.setSegmentId(dto.getSegmentId());
        rule.setDedupWindowSec(dto.getDedupWindowSec() != null ? dto.getDedupWindowSec() : 0);
        return rule;
    }

    public List<CampaignAction> toActions(List<CampaignActionDTO> dtos) {
        List<CampaignAction> actions = new ArrayList<>();
        for (CampaignActionDTO dto : dtos) {
            CampaignAction action = new CampaignAction();
            action.setStepNo(dto.getStepNo());
            action.setActionType(dto.getActionType());
            action.setActionProvider(dto.getActionProvider());
            action.setActionConfig(dto.getActionConfig());
            actions.add(action);
        }
        return actions;
    }

    public CampaignDTO toDTO(CampaignDefinition campaign) {
        CampaignDTO dto = new CampaignDTO();
        dto.setId(campaign.getId());
        dto.setCampaignCode(campaign.getCampaignCode());
        dto.setCampaignName(campaign.getCampaignName());
        dto.setDescription(campaign.getDescription());
        dto.setTriggerType(campaign.getTriggerType());
        dto.setPriority(campaign.getPriority());
        dto.setStatus(campaign.getStatus());
        dto.setStartTime(campaign.getStartTime());
        dto.setEndTime(campaign.getEndTime());
        dto.setCreatedTime(campaign.getCreatedTime());
        dto.setUpdatedTime(campaign.getUpdatedTime());

        CampaignTriggerRuleDTO triggerRule = new CampaignTriggerRuleDTO();
        triggerRule.setEventName(campaign.getTriggerRule().getEventName());
        triggerRule.setSegmentId(campaign.getTriggerRule().getSegmentId());
        triggerRule.setDedupWindowSec(campaign.getTriggerRule().getDedupWindowSec());
        dto.setTriggerRule(triggerRule);

        List<CampaignActionDTO> actions = new ArrayList<>();
        for (CampaignAction action : campaign.getActions()) {
            CampaignActionDTO actionDTO = new CampaignActionDTO();
            actionDTO.setStepNo(action.getStepNo());
            actionDTO.setActionType(action.getActionType());
            actionDTO.setActionProvider(action.getActionProvider());
            actionDTO.setActionConfig(action.getActionConfig());
            actions.add(actionDTO);
        }
        dto.setActions(actions);
        return dto;
    }

    public CampaignExecutionDTO toExecutionDTO(CampaignExecution execution) {
        CampaignExecutionDTO dto = new CampaignExecutionDTO();
        dto.setId(execution.getId());
        dto.setCampaignId(execution.getCampaignId());
        dto.setTraceId(execution.getTraceId());
        dto.setTriggerEventId(execution.getTriggerEventId());
        dto.setUserId(execution.getUserId());
        dto.setSegmentId(execution.getSegmentId());
        dto.setStatus(execution.getStatus());
        dto.setMessage(execution.getMessage());
        dto.setTriggerTime(execution.getTriggerTime());
        dto.setFinishedTime(execution.getFinishedTime());

        List<CampaignActionExecutionDTO> actionExecutions = new ArrayList<>();
        for (CampaignActionExecution actionExecution : execution.getActionExecutions()) {
            CampaignActionExecutionDTO actionExecutionDTO = new CampaignActionExecutionDTO();
            actionExecutionDTO.setId(actionExecution.getId());
            actionExecutionDTO.setActionType(actionExecution.getActionType());
            actionExecutionDTO.setActionProvider(actionExecution.getActionProvider());
            actionExecutionDTO.setStatus(actionExecution.getStatus());
            actionExecutionDTO.setMessage(actionExecution.getMessage());
            actionExecutionDTO.setExecutedTime(actionExecution.getExecutedTime());
            actionExecutions.add(actionExecutionDTO);
        }
        dto.setActionExecutions(actionExecutions);
        return dto;
    }
}
