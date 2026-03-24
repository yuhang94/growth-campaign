# 营销引擎持久化演进技术方案 v1

## 一、背景

当前 `growth-campaign` 已完成阶段一 skeleton：

- 能创建活动
- 能消费 `profile-behavior-event-normalized`
- 能同步调用 `growth-profile` 的 `segments/match`
- 能串行执行动作
- 能形成执行结果 DTO

但核心数据仍保存在 `InMemoryCampaignStore`，存在明显限制：

- 服务重启后活动与执行记录丢失
- 无法支撑多实例部署
- 幂等键只在单进程内生效
- 无法按活动、用户、时间维度检索执行历史

因此下一步目标不是改模块边界，而是把现有 skeleton 平移到稳定的持久化实现。

---

## 二、设计目标

### 2.1 目标

1. 保持 `growth-profile` / `growth-campaign` 的职责边界不变
2. 保持当前阶段一主链路语义基本不变
3. 将内存存储替换为 MySQL 持久化
4. 将事件幂等从进程内索引升级为数据库唯一约束
5. 为后续频控、异步动作、补偿重试预留扩展点

### 2.2 非目标

- 暂不引入复杂工作流引擎
- 暂不引入 outbox / inbox 补偿表
- 暂不将动作执行改为异步回执模式
- 暂不支持分群成员变更触发

---

## 三、总体分层设计

建议沿用 `growth-profile` 现有风格：

### 3.1 分层

- `controller`
  - 仅处理 HTTP 入参与出参
- `service`
  - 应用服务，编排活动创建、状态变更、事件处理
- `domain/model`
  - 活动、触发规则、动作、执行记录领域对象
- `domain/repository`
  - 仓储接口，屏蔽持久化细节
- `infrastructure/persistence/dataobject`
  - MyBatis-Plus DO
- `infrastructure/persistence/mapper`
  - MyBatis Mapper
- `infrastructure/persistence/converter`
  - Domain 与 DO 转换
- `infrastructure/persistence/repository`
  - 仓储实现
- `infrastructure/mq`
  - MQ consumer，后续可补 producer
- `client`
  - `growth-profile`、`growth-frequency`、动作下游 client

### 3.2 推荐目录

```text
growth-campaign-service
  └── src/main/java/io/growth/platform/campaign
      ├── controller
      ├── service
      ├── domain
      │   ├── model
      │   └── repository
      ├── infrastructure
      │   ├── mq
      │   └── persistence
      │       ├── dataobject
      │       ├── mapper
      │       ├── converter
      │       └── repository
      └── client
```

---

## 四、核心仓储边界

### 4.1 `CampaignDefinitionRepository`

负责：

- 插入活动主数据
- 更新活动主数据
- 按 `id` / `campaignCode` 查询
- 查询在线活动列表

建议接口：

```java
public interface CampaignDefinitionRepository {
    void insert(CampaignDefinition campaign);
    void update(CampaignDefinition campaign);
    Optional<CampaignDefinition> findById(Long id);
    Optional<CampaignDefinition> findByCode(String campaignCode);
    List<CampaignDefinition> findOnlineByEventName(String eventName);
    List<CampaignDefinition> findAll();
}
```

### 4.2 `CampaignExecutionRepository`

负责：

- 插入活动执行记录
- 按唯一键查询执行记录
- 更新执行结果
- 查询执行详情

建议接口：

```java
public interface CampaignExecutionRepository {
    void insert(CampaignExecution execution);
    void update(CampaignExecution execution);
    Optional<CampaignExecution> findById(Long id);
    Optional<CampaignExecution> findByDedupKey(Long campaignId, String triggerEventId, String userId);
}
```

### 4.3 `CampaignActionExecutionRepository`

负责：

- 插入动作执行记录
- 按执行 ID 查询动作明细

建议接口：

```java
public interface CampaignActionExecutionRepository {
    void batchInsert(Long executionId, Long campaignId, List<CampaignActionExecution> actionExecutions);
    List<CampaignActionExecution> findByExecutionId(Long executionId);
}
```

说明：

- `CampaignTriggerRule` 和 `CampaignAction` 可以先由 `CampaignDefinitionRepository` 聚合读写
- 阶段一不必先拆成独立 repository，避免过度设计

### 4.4 `CampaignIdempotencyRepository`

可选引入，用于封装“执行记录唯一键占坑”这类幂等操作：

```java
public interface CampaignIdempotencyRepository {
    boolean acquireExecution(Long campaignId, String triggerEventId, String userId);
}
```

阶段一也可以不单独建表，而是直接复用 `gp_campaign_execution`
上的唯一索引完成幂等抢占；如果这样做，就让
`CampaignExecutionRepository.insert(...)` 负责唯一键冲突语义。

---

## 五、表结构与索引

### 5.1 活动主表

表名：`gp_campaign_definition`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_code` | varchar(64) | 活动编码 |
| `campaign_name` | varchar(128) | 活动名称 |
| `description` | varchar(512) | 描述 |
| `trigger_type` | varchar(32) | 当前固定 `EVENT` |
| `priority` | int | 优先级 |
| `status` | varchar(32) | `DRAFT` / `ONLINE` / `OFFLINE` |
| `start_time` | datetime | 开始时间 |
| `end_time` | datetime | 结束时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引：

- `uk_campaign_code(campaign_code)`
- `idx_status_time(status, start_time, end_time)`

### 5.2 触发规则表

表名：`gp_campaign_trigger_rule`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `event_name` | varchar(128) | 事件名 |
| `segment_id` | bigint | 分群 ID |
| `dedup_window_sec` | int | 去重窗口 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引：

- `idx_campaign_id(campaign_id)`
- `idx_event_name(event_name)`
- `idx_event_campaign(event_name, campaign_id)`

### 5.3 动作定义表

表名：`gp_campaign_action`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `step_no` | int | 动作顺序 |
| `action_type` | varchar(32) | 动作类型 |
| `action_provider` | varchar(64) | 执行提供方 |
| `action_config_json` | json | 动作配置 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引：

- `idx_campaign_step(campaign_id, step_no)`

### 5.4 活动执行表

表名：`gp_campaign_execution`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `trace_id` | varchar(64) | 链路 ID |
| `trigger_event_id` | varchar(64) | 触发事件 ID |
| `user_id` | varchar(64) | 用户 ID |
| `segment_id` | bigint | 分群 ID |
| `status` | varchar(32) | `INIT` / `RUNNING` / `SUCCESS` / `PARTIAL_FAIL` / `FAIL` / `SKIPPED` |
| `message` | varchar(512) | 状态说明 |
| `trigger_time` | datetime | 触发时间 |
| `finished_time` | datetime | 完成时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引：

- 唯一索引 `uk_campaign_event_user(campaign_id, trigger_event_id, user_id)`
- `idx_user_time(user_id, trigger_time)`
- `idx_campaign_time(campaign_id, trigger_time)`

### 5.5 动作执行表

表名：`gp_campaign_action_execution`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `execution_id` | bigint | 执行记录 ID |
| `campaign_id` | bigint | 活动 ID |
| `step_no` | int | 步骤序号 |
| `action_type` | varchar(32) | 动作类型 |
| `action_provider` | varchar(64) | 执行服务 |
| `status` | varchar(32) | `INIT` / `SUCCESS` / `FAIL` / `SKIPPED` |
| `message` | varchar(512) | 执行结果 |
| `executed_time` | datetime | 执行时间 |
| `created_time` | datetime | 创建时间 |

索引：

- `idx_execution_id(execution_id)`
- `idx_campaign_execution(campaign_id, execution_id)`

---

## 六、领域聚合建议

### 6.1 活动聚合

`CampaignDefinition` 聚合内包含：

- 主表字段
- `CampaignTriggerRule`
- `List<CampaignAction>`

原因：

- 创建活动时三张表天然同事务
- 查询活动详情时也天然需要聚合返回
- 当前阶段一单活动只有一个触发规则，不必先把规则独立成复杂聚合

### 6.2 执行聚合

`CampaignExecution` 聚合内包含：

- 执行主记录
- `List<CampaignActionExecution>`

原因：

- 对外查询执行详情时需要完整明细
- 动作执行完成后要统一汇总状态

---

## 七、事件消费与幂等方案

### 7.1 消费入口

保留当前入口：

- `NormalizedBehaviorEventConsumer`

建议后续只保留薄消费层：

```text
NormalizedBehaviorEventConsumer
    -> CampaignEventHandler
        -> CampaignDefinitionRepository.findOnlineByEventName(eventName)
        -> SegmentMatchClient.match(...)
        -> CampaignExecutionRepository.insert(...)
        -> ActionOrchestrator.execute(...)
```

`Consumer` 不承载业务判断，只做日志与转发。

### 7.2 幂等策略

当前代码是在处理前先查：

- `campaignId + eventId + userId`

下一步建议升级为：

1. 仍使用同一 dedup key
2. 在 `gp_campaign_execution` 上加唯一索引
3. 由 `insert` 抢占幂等，而不是“先查再写”

原因：

- 多实例并发时，“先查再写”会失效
- 唯一索引才能形成真正的跨实例幂等
- `dedupWindowSec` 表示业务侧去重窗口，不等于消息消费幂等

### 7.3 推荐处理顺序

建议处理顺序：

```text
1. 订阅到 event
2. 根据 eventName 查在线活动
3. 校验活动时间窗
4. 调 growth-profile 判断 segment match
5. 命中后插入 execution(status=RUNNING)
6. 若唯一索引冲突，则视为重复消费，直接跳过
7. 串行执行 action
8. 落 action_execution 明细
9. 汇总 execution 最终状态并 update
```

说明：

- 阶段一先维持“未命中分群就不落 execution”的语义
- 如果后续要审计跳过原因，再补 `campaign-triggered` 审计 topic 或独立 skip log 表

---

## 八、状态机建议

### 8.1 活动状态

`CampaignStatus`

- `DRAFT`
- `ONLINE`
- `OFFLINE`

约束：

- 仅 `ONLINE` 状态可被触发
- `OFFLINE` 后不再接收新事件

### 8.2 执行状态

`ExecutionStatus`

- `INIT`
- `RUNNING`
- `SUCCESS`
- `PARTIAL_FAIL`
- `FAIL`
- `SKIPPED`

阶段一推荐实际落库流转：

```text
RUNNING -> SUCCESS
RUNNING -> PARTIAL_FAIL
RUNNING -> FAIL
```

`INIT` 和 `SKIPPED` 先保留给后续异步化场景：

- `INIT`：异步动作尚未真正执行
- `SKIPPED`：已落审计记录但被频控/分群/时间窗过滤

### 8.3 动作状态

`ActionExecutionStatus`

- `INIT`
- `SUCCESS`
- `FAIL`
- `SKIPPED`

阶段一同步执行场景实际使用：

- `SUCCESS`
- `FAIL`

---

## 九、Service 拆分建议

当前 `CampaignService` 同时承担：

- 活动 CRUD
- 事件匹配
- 分群调用
- 动作编排
- DTO 组装

下一步建议拆成以下服务，但保持 API 不变：

### 9.1 `CampaignCommandService`

负责：

- `create`
- `updateStatus`

### 9.2 `CampaignQueryService`

负责：

- `getById`
- `list`
- `getExecution`

### 9.3 `CampaignTriggerService`

负责：

- `handleNormalizedEvent`
- 事件级业务编排

### 9.4 `CampaignExecutionService`

负责：

- 创建执行主记录
- 幂等占坑
- 汇总执行状态
- 查询执行明细

### 9.5 `ActionOrchestrator`

负责：

- 根据 `stepNo` 排序
- 分派到不同 `CampaignActionExecutor`
- 汇总动作执行结果

### 9.6 `CampaignAssembler`

负责：

- `CampaignDefinition` <-> `CampaignDTO`
- `CampaignExecution` <-> `CampaignExecutionDTO`

好处：

- 控制器调用链更清晰
- MQ 事件处理与后台管理接口分离
- 后续加频控、异步动作时改动集中
- MQ consumer 可以保持为薄层，只做反序列化和调用 `CampaignTriggerService`

---

## 十、MyBatis 落地建议

建议完全对齐 `growth-profile` 的落地方式。

### 10.1 新增接口

建议新增：

- `domain/repository/CampaignDefinitionRepository.java`
- `domain/repository/CampaignExecutionRepository.java`
- `domain/repository/CampaignActionExecutionRepository.java`

### 10.2 新增持久化目录

建议新增：

- `infrastructure/persistence/dataobject/CampaignDefinitionDO.java`
- `infrastructure/persistence/dataobject/CampaignTriggerRuleDO.java`
- `infrastructure/persistence/dataobject/CampaignActionDO.java`
- `infrastructure/persistence/dataobject/CampaignExecutionDO.java`
- `infrastructure/persistence/dataobject/CampaignActionExecutionDO.java`
- `infrastructure/persistence/mapper/*Mapper.java`
- `infrastructure/persistence/converter/*Converter.java`
- `infrastructure/persistence/repository/*RepositoryImpl.java`

### 10.3 JSON 字段处理

`action_config_json` 建议：

- DO 中保留为 `String`
- 领域对象仍保留 `Map<String, Object>`
- Converter 负责 JSON 序列化与反序列化

原因：

- 避免把 JSON 处理散落在 service 层
- 与 `growth-profile` 的 converter 风格一致

---

## 十一、事务边界建议

### 11.1 创建活动事务

单事务写入：

- `gp_campaign_definition`
- `gp_campaign_trigger_rule`
- `gp_campaign_action`

### 11.2 事件执行事务

建议拆成两个阶段：

#### 阶段 A：抢占执行主记录

事务内：

- 插入 `gp_campaign_execution(status=RUNNING)`

#### 阶段 B：执行动作并回写

事务内：

- 插入 `gp_campaign_action_execution`
- 更新 `gp_campaign_execution`

原因：

- 下游动作执行可能耗时，不宜把外部调用放进长事务
- 即便动作中途失败，也能保留主记录

---

## 十二、实施顺序

### 第一批

1. 新增 DDL 文档或初始化脚本
2. 新增 domain repository 接口
3. 新增 DO / Mapper / Converter / RepositoryImpl
4. 用 repository 替换 `InMemoryCampaignStore`
5. 保持现有测试语义不变

### 第二批

1. 拆分 `CampaignService`
2. 增加唯一索引冲突处理
3. 补执行记录查询测试
4. 增加 repository 集成测试

### 第三批

1. 接入 `growth-frequency`
2. 动作执行器替换 no-op 为真实下游 client
3. 评估是否引入 `campaign-action-execute` / `campaign-action-result`

---

## 十三、风险与取舍

### 13.1 分群同步调用风险

风险：

- 消费线程受 `growth-profile` RT 影响

阶段一取舍：

- 先接受同步调用，换取链路简单

后续演进：

- 增加线程池隔离、超时、降级与重试策略

### 13.2 执行记录是否保存“未命中”

风险：

- 全量保存 skip 记录会带来大量写放大

当前建议：

- 阶段一只保存真正执行的记录
- skip 先依赖日志和指标

### 13.3 动作执行是否异步

风险：

- 同步执行简单，但吞吐有限

当前建议：

- 先保留同步串行语义
- 等持久化和幂等稳定后再改异步

---

## 十四、验收标准

完成本方案后，应满足：

1. 活动配置可持久化存储
2. 多实例下重复消费同一事件不会重复执行
3. 能按执行 ID 查询完整执行明细
4. 服务重启后活动与执行记录不丢失
5. 现有 `CampaignServiceTest`、`CampaignControllerTest` 能继续通过
