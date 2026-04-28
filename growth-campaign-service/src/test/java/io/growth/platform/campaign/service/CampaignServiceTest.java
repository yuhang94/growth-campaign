package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionDTO;
import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignStatusUpdateRequest;
import io.growth.platform.campaign.api.dto.CampaignTriggerRuleDTO;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireResult;
import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.dto.ProfileSegmentMatchResult;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.api.enums.ExecutionStatus;
import io.growth.platform.campaign.api.enums.TriggerType;
import io.growth.platform.campaign.client.FrequencyControlClient;
import io.growth.platform.campaign.client.ProfileSegmentClient;
import io.growth.platform.campaign.domain.model.ActionRetryOutbox;
import io.growth.platform.campaign.domain.model.CampaignEventConsumeLog;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignEventConsumeLogRepository;
import io.growth.platform.campaign.domain.repository.ActionRetryOutboxRepository;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import io.growth.platform.campaign.domain.repository.CampaignTriggerAuditRepository;
import io.growth.platform.campaign.service.action.CampaignActionExecutor;
import io.growth.platform.campaign.service.action.CouponCampaignActionExecutor;
import io.growth.platform.campaign.service.action.IncentiveCampaignActionExecutor;
import io.growth.platform.campaign.service.action.MessageCampaignActionExecutor;
import io.growth.platform.campaign.service.resolver.AttributeResolver;
import io.growth.platform.common.core.result.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CampaignServiceTest {

    @Mock
    private CampaignDefinitionRepository campaignDefinitionRepository;

    @Mock
    private CampaignExecutionRepository campaignExecutionRepository;

    @Mock
    private CampaignActionExecutionRepository campaignActionExecutionRepository;

    @Mock
    private ActionRetryOutboxRepository actionRetryOutboxRepository;

    @Mock
    private CampaignEventConsumeLogRepository campaignEventConsumeLogRepository;

    @Mock
    private CampaignTriggerAuditRepository campaignTriggerAuditRepository;

    @Mock
    private ProfileSegmentClient segmentClient;

    @Mock
    private FrequencyControlClient frequencyControlClient;

    private CampaignService campaignService;
    private CampaignCommandService campaignCommandService;
    private CampaignQueryService campaignQueryService;
    private ActionOrchestrator actionOrchestrator;
    private CampaignExecutionService campaignExecutionService;
    private CampaignTriggerService campaignTriggerService;
    private FrequencyControlService frequencyControlService;
    private CampaignMetricsRecorder metricsRecorder;
    private final AtomicLong campaignIdGenerator = new AtomicLong(1);
    private final AtomicLong executionIdGenerator = new AtomicLong(1);
    private final AtomicLong actionExecutionIdGenerator = new AtomicLong(1);
    private final Map<Long, CampaignDefinition> campaigns = new HashMap<>();
    private final Map<String, Long> campaignCodeIndex = new HashMap<>();
    private final Map<Long, CampaignExecution> executions = new HashMap<>();
    private final Map<String, Long> executionKeyIndex = new HashMap<>();
    private final Map<Long, CampaignActionExecution> actionExecutions = new HashMap<>();
    private final Map<String, CampaignEventConsumeLog> consumeLogs = new HashMap<>();

    @BeforeEach
    void setUp() {
        List<CampaignActionExecutor> executors = List.of(
                new MessageCampaignActionExecutor(),
                new CouponCampaignActionExecutor(),
                new IncentiveCampaignActionExecutor()
        );
        stubRepositories();
        CampaignAssembler campaignAssembler = new CampaignAssembler();
        metricsRecorder = new CampaignMetricsRecorder();
        actionOrchestrator = new ActionOrchestrator(executors);
        frequencyControlService = new FrequencyControlService(frequencyControlClient, metricsRecorder);
        campaignCommandService = new CampaignCommandService(campaignDefinitionRepository, campaignAssembler);
        campaignQueryService = new CampaignQueryService(campaignDefinitionRepository, campaignExecutionRepository, campaignAssembler);
        campaignExecutionService = new CampaignExecutionService(
                campaignExecutionRepository,
                campaignActionExecutionRepository,
                campaignDefinitionRepository,
                actionRetryOutboxRepository,
                actionOrchestrator,
                metricsRecorder
        );
        campaignTriggerService = new CampaignTriggerService(
                campaignDefinitionRepository,
                segmentClient,
                frequencyControlService,
                campaignExecutionService,
                campaignAssembler,
                new CampaignEventConsumeService(campaignEventConsumeLogRepository, metricsRecorder),
                new CampaignAuditService(campaignTriggerAuditRepository),
                metricsRecorder,
                new TriggerConditionEvaluator(List.<AttributeResolver>of())
        );
        campaignService = new CampaignService(
                campaignCommandService,
                campaignQueryService,
                campaignTriggerService
        );
    }

    @Test
    void create_success() {
        CampaignDTO campaign = campaignService.create(newCreateRequest());
        assertNotNull(campaign.getId());
        assertEquals("pay_success_coupon_001", campaign.getCampaignCode());
        assertEquals(CampaignStatus.DRAFT, campaign.getStatus());
    }

    @Test
    void updateStatus_success() {
        CampaignDTO created = campaignService.create(newCreateRequest());
        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);

        CampaignDTO updated = campaignService.updateStatus(created.getId(), request);

        assertEquals(CampaignStatus.ONLINE, updated.getStatus());
    }

    @Test
    void handleNormalizedEvent_matched_executesCampaign() {
        CampaignDTO created = campaignService.create(newCreateRequest());
        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);
        campaignService.updateStatus(created.getId(), request);

        ProfileSegmentMatchResult matchResult = new ProfileSegmentMatchResult();
        matchResult.setSegmentId(1001L);
        matchResult.setUserId("u10001");
        matchResult.setMatched(true);
        matchResult.setVersion(0L);
        matchResult.setReason("matched");
        when(segmentClient.match(any())).thenReturn(Result.success(matchResult));

        NormalizedBehaviorEvent event = new NormalizedBehaviorEvent(
                "trace001",
                "evt001",
                "default",
                "u10001",
                "order_paid",
                "ORDER",
                LocalDateTime.now(),
                "SDK",
                "order-service",
                Map.of("amount", "188")
        );

        List<CampaignExecutionDTO> executions = campaignService.handleNormalizedEvent(event);

        assertEquals(1, executions.size());
        assertEquals("u10001", executions.get(0).getUserId());
        assertFalse(executions.get(0).getActionExecutions().isEmpty());
    }

    @Test
    void handleNormalizedEvent_notMatched_skipsCampaign() {
        CampaignDTO created = campaignService.create(newCreateRequest());
        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);
        campaignService.updateStatus(created.getId(), request);

        ProfileSegmentMatchResult matchResult = new ProfileSegmentMatchResult();
        matchResult.setSegmentId(1001L);
        matchResult.setUserId("u10001");
        matchResult.setMatched(false);
        matchResult.setVersion(0L);
        matchResult.setReason("not matched");
        when(segmentClient.match(any())).thenReturn(Result.success(matchResult));

        NormalizedBehaviorEvent event = new NormalizedBehaviorEvent(
                "trace001",
                "evt001",
                "default",
                "u10001",
                "order_paid",
                "ORDER",
                LocalDateTime.now(),
                "SDK",
                "order-service",
                Map.of()
        );

        List<CampaignExecutionDTO> executions = campaignService.handleNormalizedEvent(event);

        assertTrue(executions.isEmpty());
    }

    @Test
    void handleNormalizedEvent_duplicateEvent_skipsSecondExecution() {
        CampaignDTO created = campaignService.create(newCreateRequest());
        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);
        campaignService.updateStatus(created.getId(), request);

        ProfileSegmentMatchResult matchResult = new ProfileSegmentMatchResult();
        matchResult.setSegmentId(1001L);
        matchResult.setUserId("u10001");
        matchResult.setMatched(true);
        matchResult.setVersion(0L);
        matchResult.setReason("matched");
        when(segmentClient.match(any())).thenReturn(Result.success(matchResult));

        NormalizedBehaviorEvent event = new NormalizedBehaviorEvent(
                "trace001",
                "evt001",
                "default",
                "u10001",
                "order_paid",
                "ORDER",
                LocalDateTime.now(),
                "SDK",
                "order-service",
                Map.of()
        );

        assertEquals(1, campaignService.handleNormalizedEvent(event).size());
        assertTrue(campaignService.handleNormalizedEvent(event).isEmpty());
    }

    @Test
    void handleNormalizedEvent_frequencyLimited_marksExecutionSkipped() {
        CampaignDTO created = campaignService.create(newCreateRequest());
        CampaignStatusUpdateRequest request = new CampaignStatusUpdateRequest();
        request.setStatus(CampaignStatus.ONLINE);
        campaignService.updateStatus(created.getId(), request);

        ProfileSegmentMatchResult matchResult = new ProfileSegmentMatchResult();
        matchResult.setSegmentId(1001L);
        matchResult.setUserId("u10001");
        matchResult.setMatched(true);
        matchResult.setVersion(0L);
        matchResult.setReason("matched");
        when(segmentClient.match(any())).thenReturn(Result.success(matchResult));

        FrequencyCheckAcquireResult frequencyResult = new FrequencyCheckAcquireResult();
        frequencyResult.setAllowed(false);
        frequencyResult.setReason("frequency limited");
        when(frequencyControlClient.checkAndAcquire(any())).thenReturn(Result.success(frequencyResult));

        NormalizedBehaviorEvent event = new NormalizedBehaviorEvent(
                "trace001",
                "evt001-limit",
                "default",
                "u10001",
                "order_paid",
                "ORDER",
                LocalDateTime.now(),
                "SDK",
                "order-service",
                Map.of()
        );

        List<CampaignExecutionDTO> executions = campaignService.handleNormalizedEvent(event);

        assertEquals(1, executions.size());
        assertEquals(io.growth.platform.campaign.api.enums.ExecutionStatus.SKIPPED, executions.get(0).getStatus());
        assertEquals("frequency limited", executions.get(0).getMessage());
        assertTrue(executions.get(0).getActionExecutions().isEmpty());
    }

    @Test
    void handleNormalizedEvent_asyncAction_waitsForCallback() {
        CampaignCreateRequest request = newCreateRequest();
        request.setDefaultExecutionMode(ActionExecutionMode.ASYNC);
        request.getActions().get(0).setExecutionMode(ActionExecutionMode.ASYNC);

        CampaignDTO created = campaignService.create(request);
        CampaignStatusUpdateRequest statusRequest = new CampaignStatusUpdateRequest();
        statusRequest.setStatus(CampaignStatus.ONLINE);
        campaignService.updateStatus(created.getId(), statusRequest);

        ProfileSegmentMatchResult matchResult = new ProfileSegmentMatchResult();
        matchResult.setSegmentId(1001L);
        matchResult.setUserId("u10001");
        matchResult.setMatched(true);
        when(segmentClient.match(any())).thenReturn(Result.success(matchResult));

        NormalizedBehaviorEvent event = new NormalizedBehaviorEvent(
                "trace002",
                "evt002",
                "default",
                "u10001",
                "order_paid",
                "ORDER",
                LocalDateTime.now(),
                "SDK",
                "order-service",
                Map.of()
        );

        List<CampaignExecutionDTO> matchedExecutions = campaignService.handleNormalizedEvent(event);

        assertEquals(1, matchedExecutions.size());
        assertEquals(ExecutionStatus.WAITING_ACTION, matchedExecutions.get(0).getStatus());
        assertEquals(io.growth.platform.campaign.api.enums.ActionExecutionStatus.PENDING_DISPATCH,
                matchedExecutions.get(0).getActionExecutions().get(0).getStatus());
        verify(actionRetryOutboxRepository).insert(any(ActionRetryOutbox.class));
    }

    private CampaignCreateRequest newCreateRequest() {
        CampaignCreateRequest request = new CampaignCreateRequest();
        request.setCampaignCode("pay_success_coupon_001");
        request.setCampaignName("支付成功发券");
        request.setDescription("支付成功后发券");
        request.setTriggerType(TriggerType.EVENT);
        request.setPriority(10);
        request.setStartTime(LocalDateTime.now().minusDays(1));
        request.setEndTime(LocalDateTime.now().plusDays(7));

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

    private void stubRepositories() {
        FrequencyCheckAcquireResult allowResult = new FrequencyCheckAcquireResult();
        allowResult.setAllowed(true);
        allowResult.setReason("allowed");
        when(frequencyControlClient.checkAndAcquire(any())).thenReturn(Result.success(allowResult));

        when(campaignDefinitionRepository.findByCode(anyString()))
                .thenAnswer(invocation -> {
                    String campaignCode = invocation.getArgument(0);
                    Long id = campaignCodeIndex.get(campaignCode);
                    return id == null ? Optional.empty() : Optional.of(campaigns.get(id));
                });
        when(campaignDefinitionRepository.findById(anyLong()))
                .thenAnswer(invocation -> Optional.ofNullable(campaigns.get(invocation.getArgument(0))));
        when(campaignDefinitionRepository.findAll())
                .thenAnswer(invocation -> new ArrayList<>(campaigns.values()));
        when(campaignDefinitionRepository.findOnlineByEventName(anyString()))
                .thenAnswer(invocation -> {
                    String eventName = invocation.getArgument(0);
                    return campaigns.values().stream()
                            .filter(campaign -> campaign.getStatus() == CampaignStatus.ONLINE)
                            .filter(campaign -> campaign.getTriggerRule() != null)
                            .filter(campaign -> eventName.equals(campaign.getTriggerRule().getEventName()))
                            .toList();
                });
        doAnswer(invocation -> {
            CampaignDefinition campaign = invocation.getArgument(0);
            campaign.setId(campaignIdGenerator.getAndIncrement());
            campaigns.put(campaign.getId(), campaign);
            campaignCodeIndex.put(campaign.getCampaignCode(), campaign.getId());
            return null;
        }).when(campaignDefinitionRepository).insert(any(CampaignDefinition.class));
        doAnswer(invocation -> {
            CampaignDefinition campaign = invocation.getArgument(0);
            campaigns.put(campaign.getId(), campaign);
            campaignCodeIndex.put(campaign.getCampaignCode(), campaign.getId());
            return null;
        }).when(campaignDefinitionRepository).update(any(CampaignDefinition.class));

        when(campaignExecutionRepository.findById(anyLong()))
                .thenAnswer(invocation -> Optional.ofNullable(executions.get(invocation.getArgument(0))));
        when(campaignExecutionRepository.findByDedupKey(anyLong(), anyString(), anyString()))
                .thenAnswer(invocation -> {
                    String key = executionKey(invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2));
                    Long id = executionKeyIndex.get(key);
                    return id == null ? Optional.empty() : Optional.of(executions.get(id));
                });
        doAnswer(invocation -> {
            CampaignExecution execution = invocation.getArgument(0);
            execution.setId(executionIdGenerator.getAndIncrement());
            executions.put(execution.getId(), execution);
            executionKeyIndex.put(executionKey(execution.getCampaignId(), execution.getTriggerEventId(), execution.getUserId()), execution.getId());
            return null;
        }).when(campaignExecutionRepository).insert(any(CampaignExecution.class));
        when(campaignExecutionRepository.reserve(any(CampaignExecution.class)))
                .thenAnswer(invocation -> {
                    CampaignExecution execution = invocation.getArgument(0);
                    String key = executionKey(execution.getCampaignId(), execution.getTriggerEventId(), execution.getUserId());
                    if (executionKeyIndex.containsKey(key)) {
                        return false;
                    }
                    execution.setId(executionIdGenerator.getAndIncrement());
                    executions.put(execution.getId(), execution);
                    executionKeyIndex.put(key, execution.getId());
                    return true;
                });
        doAnswer(invocation -> {
            CampaignExecution execution = invocation.getArgument(0);
            executions.put(execution.getId(), execution);
            executionKeyIndex.put(executionKey(execution.getCampaignId(), execution.getTriggerEventId(), execution.getUserId()), execution.getId());
            return null;
        }).when(campaignExecutionRepository).update(any(CampaignExecution.class));
        when(campaignEventConsumeLogRepository.findBySourceTopicAndEventId(anyString(), anyString()))
                .thenAnswer(invocation -> Optional.ofNullable(consumeLogs.get(invocation.getArgument(0) + ":" + invocation.getArgument(1))));
        doAnswer(invocation -> {
            CampaignEventConsumeLog consumeLog = invocation.getArgument(0);
            consumeLogs.put(consumeLog.getSourceTopic() + ":" + consumeLog.getEventId(), consumeLog);
            return null;
        }).when(campaignEventConsumeLogRepository).insert(any(CampaignEventConsumeLog.class));
        doAnswer(invocation -> {
            CampaignEventConsumeLog consumeLog = invocation.getArgument(0);
            consumeLogs.put(consumeLog.getSourceTopic() + ":" + consumeLog.getEventId(), consumeLog);
            return null;
        }).when(campaignEventConsumeLogRepository).update(any(CampaignEventConsumeLog.class));
        doAnswer(invocation -> {
            List<CampaignActionExecution> items = invocation.getArgument(2);
            for (CampaignActionExecution item : items) {
                if (item.getId() == null) {
                    item.setId(actionExecutionIdGenerator.getAndIncrement());
                }
                actionExecutions.put(item.getId(), item);
            }
            return null;
        }).when(campaignActionExecutionRepository)
                .batchInsert(anyLong(), anyLong(), any());
        doAnswer(invocation -> {
            CampaignActionExecution actionExecution = invocation.getArgument(0);
            actionExecutions.put(actionExecution.getId(), actionExecution);
            return null;
        }).when(campaignActionExecutionRepository).update(any(CampaignActionExecution.class));
    }

    private String executionKey(Long campaignId, String triggerEventId, String userId) {
        return campaignId + ":" + triggerEventId + ":" + userId;
    }
}
