package io.growth.platform.campaign.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.growth.platform.campaign.api.dto.CampaignActionDTO;
import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignStatusUpdateRequest;
import io.growth.platform.campaign.api.dto.CampaignTriggerRuleDTO;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.api.enums.TriggerType;
import io.growth.platform.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CampaignController.class)
class CampaignControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CampaignService campaignService;

    @Test
    void create_success() throws Exception {
        CampaignDTO dto = new CampaignDTO();
        dto.setId(1L);
        dto.setCampaignCode("pay_success_coupon_001");
        dto.setCampaignName("支付成功发券");
        dto.setStatus(CampaignStatus.DRAFT);
        when(campaignService.create(any())).thenReturn(dto);

        mockMvc.perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newCreateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.campaignCode").value("pay_success_coupon_001"));
    }

    @Test
    void list_success() throws Exception {
        CampaignDTO dto = new CampaignDTO();
        dto.setId(1L);
        dto.setCampaignCode("pay_success_coupon_001");
        when(campaignService.list()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void updateStatus_success() throws Exception {
        CampaignDTO dto = new CampaignDTO();
        dto.setId(1L);
        dto.setStatus(CampaignStatus.ONLINE);
        when(campaignService.updateStatus(any(), any())).thenReturn(dto);

        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);

        mockMvc.perform(put("/api/v1/campaigns/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ONLINE"));
    }

    @Test
    void getExecution_success() throws Exception {
        CampaignExecutionDTO dto = new CampaignExecutionDTO();
        dto.setId(100L);
        when(campaignService.getExecution(100L)).thenReturn(Optional.of(dto));

        mockMvc.perform(get("/api/v1/campaigns/executions/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(100));
    }

    private CampaignCreateRequest newCreateRequest() {
        CampaignCreateRequest request = new CampaignCreateRequest();
        request.setCampaignCode("pay_success_coupon_001");
        request.setCampaignName("支付成功发券");
        request.setTriggerType(TriggerType.EVENT);

        CampaignTriggerRuleDTO triggerRule = new CampaignTriggerRuleDTO();
        triggerRule.setEventName("order_paid");
        triggerRule.setSegmentId(1001L);
        triggerRule.setDedupWindowSec(86400);
        request.setTriggerRule(triggerRule);

        CampaignActionDTO action = new CampaignActionDTO();
        action.setStepNo(1);
        action.setActionType(CampaignActionType.ISSUE_COUPON);
        action.setActionProvider("growth-coupon");
        action.setActionConfig(Map.of("couponTemplateId", 20001));
        request.setActions(List.of(action));
        return request;
    }
}
