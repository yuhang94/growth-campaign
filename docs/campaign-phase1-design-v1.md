# 营销引擎阶段一详细设计 v1

## 一、目标

阶段一先打通最小闭环：

1. `growth-profile` 产生标准化行为事件
2. `growth-campaign` 订阅事件并筛选在线活动
3. `growth-campaign` 调 `growth-profile` 判断用户是否命中指定分群
4. 命中后按顺序执行动作
5. 记录活动执行与动作执行结果

阶段一不做：

- Journey 多节点编排
- 分群成员变更触发
- 动作异步回执链路
- 失败重试中心
- 持久化补偿任务
- 控制台配置页

---

## 二、当前代码落地状态

当前仓内已经落地的是 phase-1 skeleton：

- 已有活动 API
- 已有标准化事件消费者
- 已有分群命中 Feign Client
- 已有消息/发券/激励三类动作执行器占位实现
- 已有执行记录模型
- 已有单测闭环

当前仍为占位实现的部分：

- 活动、执行记录目前存于内存 `InMemoryCampaignStore`
- 动作执行器目前是 no-op executor，只记录日志与成功结果
- 还未接入 `growth-frequency`
- 还未拆分 `campaign-action-execute` / `campaign-action-result` 异步 topic

这意味着阶段一已经能验证模块边界、接口契约和主链路，但还不是可生产投放的版本。

---

## 三、模块边界

| 模块 | 阶段一职责 |
|------|------------|
| `growth-profile` | 事件定义、事件接入、标准化行为事件广播、分群命中接口 |
| `growth-campaign` | 活动配置、触发规则匹配、幂等去重、调用分群、动作编排、执行记录 |
| `growth-message` | 消息动作执行器，阶段一先占位 |
| `growth-coupon` | 发券动作执行器，阶段一先占位 |
| `growth-incentive` | 激励动作执行器，阶段一先占位 |

边界原则：

- `eventName` 由 `growth-profile` 定义，`growth-campaign` 只引用
- `segmentId` 由 `growth-profile` 定义，`growth-campaign` 只引用
- `growth-campaign` 不直接查画像底表

---

## 四、Topic 设计

### 4.1 已落地 Topic

| Topic | 生产者 | 消费者 | 状态 |
|------|--------|--------|------|
| `profile-behavior-event-normalized` | `growth-profile` | `growth-campaign` | 已接入 |

对应常量：

- `CampaignMQConfig.TOPIC_PROFILE_BEHAVIOR_EVENT_NORMALIZED`
- `CampaignMQConfig.CONSUMER_GROUP_PROFILE_BEHAVIOR_EVENT_NORMALIZED`

消费者：

- `NormalizedBehaviorEventConsumer`

### 4.2 阶段一暂不落地但已保留的后续 Topic

| Topic | 说明 |
|------|------|
| `campaign-triggered` | 命中活动后的审计广播 |
| `campaign-action-execute` | 动作执行命令下发 |
| `campaign-action-result` | 动作执行结果回传 |
| `campaign-dead-letter` | 失败消息归档 |

---

## 五、接口设计

### 5.1 `growth-profile` 对 `growth-campaign` 暴露接口

#### 分群命中

`POST /api/v1/profile/segments/match`

请求：

```json
{
  "segmentId": 1001,
  "userId": "u10001"
}
```

响应：

```json
{
  "code": "00000",
  "message": "success",
  "data": {
    "segmentId": 1001,
    "userId": "u10001",
    "matched": true,
    "version": 0,
    "reason": "matched"
  }
}
```

本仓调用入口：

- `ProfileSegmentClient.match`

### 5.2 `growth-campaign` 对控制台/调用方暴露接口

#### 创建活动

`POST /api/v1/campaigns`

请求结构：

```json
{
  "campaignCode": "pay_success_coupon_001",
  "campaignName": "支付成功发券",
  "description": "支付成功后发券",
  "triggerType": "EVENT",
  "priority": 10,
  "startTime": "2026-03-24T00:00:00",
  "endTime": "2026-03-31T23:59:59",
  "triggerRule": {
    "eventName": "order_paid",
    "segmentId": 1001,
    "dedupWindowSec": 86400
  },
  "actions": [
    {
      "stepNo": 1,
      "actionType": "ISSUE_COUPON",
      "actionProvider": "growth-coupon",
      "actionConfig": {
        "couponTemplateId": 20001
      }
    }
  ]
}
```

#### 查询活动

- `GET /api/v1/campaigns/{id}`
- `GET /api/v1/campaigns`

#### 活动上下线

`PUT /api/v1/campaigns/{id}/status`

#### 查询执行记录

`GET /api/v1/campaigns/executions/{id}`

---

## 六、事件流转

### 6.1 主链路

```text
1. 业务事件写入 growth-profile
2. growth-profile 校验并落库 gp_profile_behavior_event
3. growth-profile 发布 profile-behavior-event-normalized
4. growth-campaign 消费 NormalizedBehaviorEvent
5. 根据 eventName 查找在线活动
6. 校验活动时间窗
7. 用 campaignId + eventId + userId 做幂等去重
8. 调 growth-profile /segments/match
9. 若 matched=false，则跳过
10. 若 matched=true，则创建 CampaignExecution
11. 按 stepNo 顺序执行 CampaignAction
12. 记录 CampaignActionExecution
13. 汇总 CampaignExecution 最终状态
```

### 6.2 幂等键

阶段一幂等键：

`campaignId + triggerEventId + userId`

当前保存在：

- `InMemoryCampaignStore.executionKeyIndex`

后续应迁移到持久化表唯一索引。

---

## 七、领域对象与未来表映射

当前代码中的领域对象：

- `CampaignDefinition`
- `CampaignTriggerRule`
- `CampaignAction`
- `CampaignExecution`
- `CampaignActionExecution`

建议的持久化表如下。

### 7.1 活动主表

表名：`gp_campaign_definition`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_code` | varchar(64) | 活动编码，唯一 |
| `campaign_name` | varchar(128) | 活动名称 |
| `description` | varchar(512) | 活动描述 |
| `trigger_type` | varchar(32) | 当前固定 `EVENT` |
| `priority` | int | 优先级，越大越优先 |
| `status` | varchar(32) | `DRAFT` / `ONLINE` / `OFFLINE` |
| `start_time` | datetime | 生效开始时间 |
| `end_time` | datetime | 生效结束时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引建议：

- 唯一索引 `uk_campaign_code(campaign_code)`
- 查询索引 `idx_status_time(status, start_time, end_time)`

### 7.2 触发规则表

表名：`gp_campaign_trigger_rule`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `event_name` | varchar(128) | 触发事件名 |
| `segment_id` | bigint | 目标分群 ID |
| `dedup_window_sec` | int | 去重窗口秒数 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引建议：

- `idx_event_name(event_name)`
- `idx_campaign_id(campaign_id)`

### 7.3 动作定义表

表名：`gp_campaign_action`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `step_no` | int | 执行顺序 |
| `action_type` | varchar(32) | `SEND_MESSAGE` / `ISSUE_COUPON` / `GRANT_INCENTIVE` |
| `action_provider` | varchar(64) | 下游服务名 |
| `action_config_json` | json | 动作配置 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引建议：

- `idx_campaign_step(campaign_id, step_no)`

### 7.4 活动执行表

表名：`gp_campaign_execution`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `trace_id` | varchar(64) | 链路追踪 ID |
| `trigger_event_id` | varchar(64) | 触发事件 ID |
| `user_id` | varchar(64) | 用户 ID |
| `segment_id` | bigint | 命中的分群 ID |
| `status` | varchar(32) | `PENDING` / `SUCCESS` / `PARTIAL_SUCCESS` / `FAIL` |
| `message` | varchar(512) | 汇总说明 |
| `trigger_time` | datetime | 触发时间 |
| `finished_time` | datetime | 结束时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引建议：

- 唯一索引 `uk_campaign_event_user(campaign_id, trigger_event_id, user_id)`
- 查询索引 `idx_user_time(user_id, trigger_time)`

### 7.5 动作执行表

表名：`gp_campaign_action_execution`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `execution_id` | bigint | 活动执行 ID |
| `campaign_id` | bigint | 活动 ID |
| `action_type` | varchar(32) | 动作类型 |
| `action_provider` | varchar(64) | 执行服务 |
| `status` | varchar(32) | `SUCCESS` / `FAIL` |
| `message` | varchar(512) | 执行结果 |
| `executed_time` | datetime | 执行时间 |
| `created_time` | datetime | 创建时间 |

索引建议：

- `idx_execution_id(execution_id)`

---

## 八、阶段一实现策略

### 8.1 当前实现

当前先用 `InMemoryCampaignStore` 承载：

- 活动主数据
- 活动编码索引
- 在线活动检索
- 执行记录
- 幂等键索引

这样做的目的：

- 先验证 `growth-profile -> growth-campaign` 主链路
- 先稳定 DTO、topic、接口边界
- 避免在第一轮设计未稳定时过早绑定 MyBatis 持久化细节

### 8.2 下一步落地顺序

建议按以下顺序推进：

1. 用 MySQL 表替换 `InMemoryCampaignStore`
2. 为 `campaignId + triggerEventId + userId` 增加唯一索引
3. 动作执行器从 no-op 替换为真实下游 client
4. 增加 `growth-frequency` 校验
5. 为动作执行改造成异步 topic

---

## 九、代码结构建议

### 9.1 `growth-campaign-api`

- `api/dto`
  - `CampaignCreateRequest`
  - `CampaignDTO`
  - `CampaignTriggerRuleDTO`
  - `CampaignActionDTO`
  - `CampaignExecutionDTO`
  - `CampaignActionExecutionDTO`
  - `NormalizedBehaviorEvent`
  - `ProfileSegmentMatchRequest`
  - `ProfileSegmentMatchResult`
- `api/enums`
  - `CampaignStatus`
  - `TriggerType`
  - `CampaignActionType`
  - `ExecutionStatus`
  - `ActionExecutionStatus`

### 9.2 `growth-campaign-service`

- `controller/CampaignController`
- `service/CampaignService`
- `client/ProfileSegmentClient`
- `infrastructure/mq/NormalizedBehaviorEventConsumer`
- `infrastructure/store/InMemoryCampaignStore`
- `service/action/*CampaignActionExecutor`
- `domain/model/*`

---

## 十、已知限制

当前阶段一 skeleton 有这些限制：

- `dedupWindowSec` 已入参，但当前实现实际仍按事件唯一键去重
- 分群命中完全依赖同步接口，暂无本地缓存
- 动作执行没有异步回执与重试
- 活动配置尚未持久化，重启后数据丢失
- 本仓暂时复制了少量 `growth-profile` 外部契约 DTO，而不是直接依赖其 API 包

---

## 十一、验收标准

阶段一以以下结果为准：

1. 可以创建一个事件触发活动
2. `growth-profile` 发出 `profile-behavior-event-normalized`
3. `growth-campaign` 正常消费事件
4. `growth-campaign` 能调用 `segments/match`
5. 命中分群时生成执行记录
6. 至少一类动作执行成功
7. 重复消费同一事件不会重复执行

