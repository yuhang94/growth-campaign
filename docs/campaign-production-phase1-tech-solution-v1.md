# 营销策略引擎生产化一期技术方案 v1

## 一、背景

当前 `growth-campaign` 已具备基础营销活动主链路：

1. 订阅 `growth-profile` 广播的标准化行为事件
2. 按 `eventName` 查询在线活动
3. 调 `growth-profile` 判断分群命中
4. 调 `growth-frequency` 做频控校验
5. 创建活动执行记录并顺序执行动作
6. 记录活动执行和动作执行结果

当前代码已经完成：

- 活动定义持久化
- 事件触发主链路
- 执行记录持久化
- 基于数据库唯一索引的活动执行抢占
- 消息、发券、激励三类动作执行器扩展点

当前距离生产可用仍有明显差距：

- 动作执行仍为进程内同步串行，无法隔离下游抖动
- MQ 消费完成即视为链路完成，缺少异步回执与补偿
- 幂等、去重、频控语义边界仍不够清晰
- 降级、告警、追踪、审计能力不足
- 活动发布仍只有草稿/上线/下线，缺少审核、灰度、回滚机制

因此本方案定义“生产化一期”的技术落地范围，在不引入复杂工作流引擎的前提下，将当前活动引擎提升到可稳定支撑生产投放的版本。

---

## 二、目标与非目标

### 2.1 一期目标

1. 支持业务按活动或动作配置同步/异步执行模式，并具备可恢复能力
2. 明确并落地事件消费幂等、活动执行幂等、动作投递幂等
3. 将频控从“最佳努力调用”升级为“有策略的生产能力”
4. 建立基础可观测性、审计和异常处理闭环
5. 建立活动发布治理能力，避免误投放和不可回滚配置

### 2.2 非目标

- 不引入完整 Journey / DAG 编排引擎
- 不做跨活动全局仲裁中心
- 不做智能优化、实验平台、自动调优
- 不做分群成员变更触发
- 不在一期内建设控制台完整前端页面

---

## 三、总体思路

一期采用“主链路快速判定 + 同步/异步双模动作执行 + 状态回传聚合”的设计。

### 3.1 核心原则

- 事件触发主链路只负责筛选、判定和启动执行，不承载不可控的长耗时动作
- 动作执行模式由业务配置决定，支持活动级默认配置和动作级覆盖配置
- 所有关键节点都要具备幂等键和状态记录
- 所有下游调用都要有失败策略、超时策略、降级策略
- 所有投放都必须可审计、可追踪、可回放、可观测
- 活动配置必须先校验、再发布、后生效

### 3.2 目标链路

```text
1. growth-profile 广播标准化行为事件
2. growth-campaign 消费事件并做消费幂等
3. 查询命中的在线活动并做时间窗校验
4. 调 growth-profile 进行分群判断
5. 调 growth-frequency 获取活动级频控令牌
6. 抢占活动执行记录
7. 按动作配置选择同步执行或异步投递
8. 同步动作直接执行并回写结果，异步动作生成 outbox 并发布 campaign-action-execute
9. 异步动作执行器消费并调用对应下游
10. 异步动作发布 campaign-action-result 消息
11. growth-campaign 聚合同步结果与异步回执，推进后续步骤并更新 execution 最终状态
12. 超时任务与重试任务处理未完成或失败的异步动作
```

---

## 四、范围拆分

一期拆成四个子域并行设计、分阶段实施：

1. 双模动作执行链路
2. 幂等与频控语义重构
3. 可观测性与审计
4. 发布治理

---

## 五、双模动作执行链路设计

### 5.1 现状问题

当前 `CampaignTriggerService -> CampaignExecutionService -> ActionOrchestrator` 直接在事件消费线程里同步串行执行动作，问题如下：

- 单个下游超时会阻塞整个事件消费
- 无法实现动作级重试和回执聚合
- 无法区分“活动命中成功”和“动作下发成功”
- 无法隔离不同动作提供方的故障域
- 无法把“强一致实时动作”和“最终一致异步动作”同时交给业务选择

### 5.2 一期方案

一期改为“统一编排器 + 动作级执行模式”设计。

执行模式配置优先级：

1. 动作级 `executionMode`
2. 活动级默认 `defaultExecutionMode`
3. 系统默认值 `SYNC`

执行模式取值：

- `SYNC`
- `ASYNC`

建议在动作定义上新增如下字段：

- `executionMode`
- `timeoutSec`
- `maxRetryCount`

语义：

- `SYNC`: 在当前执行编排线程内直接调用 provider，适合强实时、低延迟、下游稳定的动作
- `ASYNC`: 通过 MQ + outbox 投递，适合耗时长、依赖外部系统、需要回执与重试的动作

编排原则：

- 动作仍按 `stepNo` 升序执行，避免一期内引入 DAG 复杂度
- 当某一步是 `SYNC` 动作时，执行完成后立即进入下一步
- 当某一步是 `ASYNC` 动作时，当前 execution 进入 `WAITING_ACTION`，待异步回执成功后再推进下一步
- 因此，一个活动内可以混合同步动作和异步动作，选择权交给业务，但执行顺序仍由引擎保证

为支撑异步动作，继续引入三类 topic：

| Topic | 生产者 | 消费者 | 作用 |
|------|--------|--------|------|
| `campaign-triggered` | `growth-campaign` | 审计/数据侧 | 活动命中审计 |
| `campaign-action-execute` | `growth-campaign` | 动作执行器 | 动作执行命令 |
| `campaign-action-result` | 动作执行器 | `growth-campaign` | 动作执行结果回传 |
| `campaign-dead-letter` | `growth-campaign` / 动作执行器 | 运维/补偿任务 | 失败归档 |

### 5.3 关键对象

新增或扩展以下对象：

- `CampaignActionDispatchCommand`
  - `dispatchId`
  - `campaignId`
  - `executionId`
  - `actionExecutionId`
  - `traceId`
  - `userId`
  - `triggerEventId`
  - `stepNo`
  - `executionMode`
  - `actionType`
  - `actionProvider`
  - `actionConfig`
  - `occurredAt`

- `CampaignActionResultEvent`
  - `dispatchId`
  - `campaignId`
  - `executionId`
  - `actionExecutionId`
  - `traceId`
  - `status`
  - `providerStatus`
  - `providerRequestId`
  - `message`
  - `finishedAt`

- `CampaignActionRuntimeContext`
  - `campaignId`
  - `executionId`
  - `currentStepNo`
  - `nextStepNo`
  - `executionMode`
  - `resumeRequired`

### 5.4 状态机

活动执行状态扩展：

- `INIT`
- `RUNNING`
- `WAITING_ACTION`
- `SUCCESS`
- `PARTIAL_FAIL`
- `FAIL`
- `SKIPPED`
- `TIMEOUT`

动作执行状态扩展：

- `INIT`
- `PENDING_DISPATCH`
- `DISPATCHED`
- `RUNNING`
- `SUCCESS`
- `FAIL`
- `RETRYING`
- `DEAD_LETTER`
- `SKIPPED`
- `TIMEOUT`

说明：

- `WAITING_ACTION` 表示当前 execution 已暂停，等待异步动作回执后继续推进
- `PENDING_DISPATCH` 与 `DISPATCHED` 解决“库里有记录但消息未发”与“消息已发但下游未回”的区分问题

### 5.5 处理流程

#### 5.5.1 事件命中后

1. 创建 `gp_campaign_execution`
2. 按活动动作列表初始化 `gp_campaign_action_execution`
3. 从最小 `stepNo` 开始执行
4. 若当前动作是 `SYNC`，则直接调用 provider 并写回结果
5. 若当前动作是 `ASYNC`，则生成 `gp_campaign_action_outbox`
6. 本地事务提交
7. outbox dispatcher 扫描待投递记录并发布 `campaign-action-execute`
8. 发布成功后更新 `action_execution.status=DISPATCHED`

#### 5.5.2 同步动作侧

1. 编排器按 `stepNo` 取出当前动作
2. 调用对应 `CampaignActionExecutor`
3. 写回 `gp_campaign_action_execution`
4. 若成功则推进下一步
5. 若失败则按动作配置决定是否终止 execution

#### 5.5.3 异步动作执行器侧

1. 消费 `campaign-action-execute`
2. 按 `dispatchId` 做执行侧幂等
3. 调用对应下游服务
4. 形成统一结果事件
5. 发布 `campaign-action-result`

#### 5.5.4 回执聚合侧

1. 消费 `campaign-action-result`
2. 按 `dispatchId` / `actionExecutionId` 幂等更新动作状态
3. 若该异步动作成功，则恢复 execution 并继续执行下一 `stepNo`
4. 若该异步动作失败，则按动作配置决定是否终止 execution
5. 当所有动作都已结束时，聚合更新 `gp_campaign_execution`
6. 若超过 SLA 未完成，由超时扫描任务更新为 `TIMEOUT`

### 5.6 表设计

新增动作 outbox 表：

表名：`gp_campaign_action_outbox`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `dispatch_id` | varchar(64) | 投递幂等键 |
| `campaign_id` | bigint | 活动 ID |
| `execution_id` | bigint | 执行 ID |
| `action_execution_id` | bigint | 动作执行 ID |
| `trace_id` | varchar(64) | 链路 ID |
| `user_id` | varchar(64) | 用户 ID |
| `trigger_event_id` | varchar(64) | 事件 ID |
| `step_no` | int | 步骤序号 |
| `execution_mode` | varchar(16) | `SYNC` / `ASYNC` |
| `action_type` | varchar(32) | 动作类型 |
| `action_provider` | varchar(64) | 动作提供方 |
| `payload_json` | json | 投递内容 |
| `status` | varchar(32) | `PENDING` / `DISPATCHED` / `SUCCESS` / `FAIL` / `DEAD_LETTER` |
| `retry_count` | int | 重试次数 |
| `next_retry_time` | datetime | 下次重试时间 |
| `last_error_message` | varchar(512) | 最近错误 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

索引建议：

- `uk_dispatch_id(dispatch_id)`
- `idx_status_retry(status, next_retry_time)`
- `idx_execution(execution_id)`

### 5.7 失败与重试策略

- MQ 发布失败：保留 `PENDING` 状态，由 dispatcher 重试
- 下游 5xx / 超时：动作结果记为 `RETRYING`，进入 outbox 重试队列
- 下游明确业务失败：直接 `FAIL`，不盲目重试
- 超过最大重试次数：进入 `DEAD_LETTER`
- 死信消息必须附带 `campaignId`、`executionId`、`actionExecutionId`、失败原因、最近请求快照

### 5.8 编排约束

- 一期仍按 `stepNo` 串行推进，不支持任意 DAG
- `SYNC` 和 `ASYNC` 可以在同一个活动里混用
- 异步动作完成前，不推进后续步骤，避免状态不一致
- 若业务需要“仅投递不等待”，应显式配置为活动的最后一步异步动作

### 5.9 与当前代码的映射关系

- `CampaignTriggerService` 负责命中判定和启动 execution
- `CampaignExecutionService` 负责 execution 生命周期推进
- `ActionOrchestrator` 从“同步执行器”升级为“统一编排器”，负责根据 `executionMode` 选择同步执行或异步投递
- 新增 `ActionOutboxDispatcher`
- 新增 `CampaignActionResultConsumer`
- 各动作 executor 同时支持被编排器同步调用，或作为独立消费者异步消费 `campaign-action-execute`

---

## 六、幂等与频控语义设计

### 6.1 现状问题

当前存在以下混用情况：

- 事件重复消费和活动执行去重耦合在一起
- `dedupWindowSec` 被同时用于“事件幂等”和“频控限制”的语义
- 频控调用失败默认放行，缺少活动级策略控制

### 6.2 一期语义拆分

将幂等和频控拆为四层：

1. 事件消费幂等
2. 活动执行幂等
3. 动作投递幂等
4. 频次控制

### 6.3 事件消费幂等

目标：防止 MQ 重复投递导致同一原始事件被重复处理。

建议新增表：

表名：`gp_campaign_event_consume_log`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `source_topic` | varchar(128) | 来源 topic |
| `event_id` | varchar(64) | 标准化事件 ID |
| `event_name` | varchar(128) | 事件名 |
| `user_id` | varchar(64) | 用户 ID |
| `trace_id` | varchar(64) | 链路 ID |
| `consume_status` | varchar(32) | `PROCESSING` / `DONE` / `FAIL` |
| `expired_time` | datetime | 过期时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

唯一索引：

- `uk_source_event(source_topic, event_id)`

语义：

- 同一标准化事件只在 `growth-campaign` 内被受理一次
- 若同一事件命中多个活动，仍在一次受理中完成，不应重复受理

### 6.4 活动执行幂等

目标：防止某个活动因为相同事件重复触发。

继续保留执行表唯一索引：

- `uk_campaign_event_user(campaign_id, trigger_event_id, user_id)`

说明：

- 该层语义是“同一活动针对同一事件只执行一次”
- 不承载时间窗频控语义
- 不承载动作级去重语义

### 6.5 动作投递幂等

目标：防止 outbox 重试或 MQ 重投导致下游重复执行动作。

规则：

- 每个动作生成全局唯一 `dispatchId`
- `campaign-action-execute` 消费侧必须按 `dispatchId` 建立幂等记录
- 若下游系统支持业务幂等，则同步透传 `dispatchId`

### 6.6 频控语义

频控与幂等彻底解耦，单独表达如下：

- 活动级频控：如 1 天内同活动最多触发 1 次
- 渠道级频控：如站内信 1 小时最多发送 3 次
- 用户级疲劳度控制：如 7 天内最多触达 5 次
- 全局压制规则：如黑名单、退订、免打扰时段

当前一期只强制接入“活动级频控”，其余能力预留接口。

### 6.7 频控调用策略

每个活动新增频控策略配置：

- `frequencyEnabled`
- `frequencyWindowSec`
- `frequencyLimit`
- `frequencyFailStrategy`

其中 `frequencyFailStrategy` 取值：

- `OPEN`
- `CLOSE`

语义：

- `OPEN`: 频控系统异常时放行，但必须打审计日志和告警
- `CLOSE`: 频控系统异常时拦截，避免高价值活动超发

### 6.8 配置落点

建议在 `gp_campaign_trigger_rule` 增加以下字段：

- `frequency_enabled`
- `frequency_window_sec`
- `frequency_limit`
- `frequency_fail_strategy`

将现有 `dedup_window_sec` 逐步迁移为：

- `execution_dedup_scope`
- `frequency_window_sec`

若一期不想立即大改表结构，可先保留 `dedup_window_sec`，但代码语义必须只解释为“活动级频控窗口”，不再解释为执行幂等窗口。

---

## 七、可观测性与审计设计

### 7.1 目标

一期必须回答以下问题：

- 今天触发了多少活动
- 哪些活动命中率下降
- 哪些动作提供方失败率升高
- 哪些 execution 长时间未完成
- 频控异常时是否发生放量
- 某个用户为何被触达或未被触达

### 7.2 指标设计

建议最少落地以下 metrics：

- `campaign_trigger_event_total`
- `campaign_trigger_match_total`
- `campaign_trigger_segment_not_match_total`
- `campaign_trigger_frequency_reject_total`
- `campaign_execution_total`
- `campaign_execution_success_total`
- `campaign_execution_fail_total`
- `campaign_execution_timeout_total`
- `campaign_action_dispatch_total`
- `campaign_action_dispatch_fail_total`
- `campaign_action_result_success_total`
- `campaign_action_result_fail_total`
- `campaign_action_dead_letter_total`
- `campaign_frequency_fail_open_total`
- `campaign_frequency_fail_close_total`

维度建议：

- `campaignCode`
- `eventName`
- `actionType`
- `actionProvider`
- `status`

### 7.3 日志设计

统一结构化日志字段：

- `traceId`
- `eventId`
- `campaignId`
- `campaignCode`
- `executionId`
- `actionExecutionId`
- `dispatchId`
- `userId`
- `eventName`
- `actionType`
- `actionProvider`
- `status`
- `reason`

要求：

- 所有关键转态变更必须打印结构化日志
- 所有降级、重试、死信必须打 warn 或 error
- 频控 fail-open 必须单独打审计日志

### 7.4 审计表设计

建议新增命中审计表：

表名：`gp_campaign_trigger_audit`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `trace_id` | varchar(64) | 链路 ID |
| `event_id` | varchar(64) | 事件 ID |
| `event_name` | varchar(128) | 事件名 |
| `campaign_id` | bigint | 活动 ID |
| `user_id` | varchar(64) | 用户 ID |
| `execution_mode` | varchar(16) | 动作执行模式 |
| `segment_match_result` | varchar(32) | 分群命中结果 |
| `frequency_result` | varchar(32) | 频控结果 |
| `final_decision` | varchar(32) | `TRIGGERED` / `SKIPPED` |
| `decision_reason` | varchar(256) | 原因 |
| `created_time` | datetime | 创建时间 |

用途：

- 支撑“为什么命中/没命中”的运营查询
- 支撑线下审计和问题排查
- 支撑解释“该动作为什么走同步或异步模式”

### 7.5 告警设计

建议配置以下告警：

- `campaign-action-result` 消费积压超过阈值
- 某 provider 5 分钟失败率超过阈值
- dead-letter 数量超过阈值
- 某活动 1 小时内触发量突增
- 频控服务超时率升高
- execution 长时间卡在 `WAITING_ACTION`

---

## 八、发布治理设计

### 8.1 现状问题

当前活动状态只有 `DRAFT / ONLINE / OFFLINE`，不足以支撑生产治理：

- 配置改动无法审核
- 上线后无法知道当前生效的是哪个版本
- 出问题时无法快速回滚
- 无法先做灰度验证再全量投放

### 8.2 一期方案

新增“活动版本”和“发布单”概念，但不强依赖复杂前端。

#### 8.2.1 活动版本表

表名：`gp_campaign_release`

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | bigint | 主键 |
| `campaign_id` | bigint | 活动 ID |
| `version_no` | int | 版本号 |
| `release_status` | varchar(32) | `DRAFT` / `REVIEWING` / `APPROVED` / `REJECTED` / `PUBLISHED` / `ROLLED_BACK` |
| `config_snapshot_json` | json | 配置快照 |
| `gray_rule_json` | json | 灰度规则 |
| `default_execution_mode` | varchar(16) | 活动默认执行模式 |
| `review_comment` | varchar(512) | 审核意见 |
| `operator` | varchar(64) | 操作人 |
| `reviewer` | varchar(64) | 审核人 |
| `published_time` | datetime | 发布时间 |
| `created_time` | datetime | 创建时间 |
| `updated_time` | datetime | 更新时间 |

### 8.3 最小发布流程

1. 活动在 `DRAFT` 状态编辑
2. 提交审核，生成 release version
3. 审核通过后允许发布
4. 发布时先进入灰度
5. 灰度通过后再全量生效
6. 若指标异常，可快速回滚到上一个 `PUBLISHED` 版本

### 8.4 灰度能力

一期只支持最小灰度规则：

- 按用户 ID hash 百分比灰度
- 按租户/渠道白名单灰度
- 按固定用户白名单灰度

说明：

- 灰度规则只影响“是否允许活动继续执行”
- 不影响活动执行幂等键设计

### 8.5 发布校验

发布前必须做静态校验：

- `campaignCode` 唯一
- 时间窗合法
- `eventName` 存在
- `segmentId` 存在
- 动作列表不为空
- `stepNo` 连续且唯一
- 每个动作的 `executionMode` 合法
- `actionProvider` 可路由
- `ASYNC` 动作必须具备回执协议、超时和重试配置
- `SYNC` 动作必须满足超时阈值和下游 SLA 要求
- 频控策略配置完整
- 灰度规则格式合法

### 8.6 回滚策略

- 回滚不直接修改线上版本内容
- 回滚通过“切换当前生效 releaseId”完成
- 回滚必须保留操作审计

---

## 九、表结构变更汇总

### 9.1 新增表

- `gp_campaign_action_outbox`
- `gp_campaign_event_consume_log`
- `gp_campaign_trigger_audit`
- `gp_campaign_release`

### 9.2 调整表

`gp_campaign_execution`

- 增加 `status=WAITING_ACTION/TIMEOUT`
- 增加 `current_step_no`
- 可选增加 `current_release_id`

`gp_campaign_action_execution`

- 增加 `dispatch_id`
- 增加 `execution_mode`
- 增加 `provider_request_id`
- 增加 `retry_count`
- 增加 `last_error_message`
- 扩展状态枚举

`gp_campaign_action`

- 增加 `execution_mode`
- 增加 `timeout_sec`
- 增加 `max_retry_count`

`gp_campaign_trigger_rule`

- 增加 `frequency_enabled`
- 增加 `frequency_window_sec`
- 增加 `frequency_limit`
- 增加 `frequency_fail_strategy`

---

## 十、接口与模块调整

### 10.1 对内模块

新增服务：

- `CampaignEventConsumeService`
- `CampaignActionDispatchService`
- `ActionOutboxDispatcher`
- `CampaignActionResultService`
- `CampaignReleaseService`
- `CampaignAuditService`

### 10.2 对外接口建议

新增控制面接口：

- `POST /api/v1/campaigns/{id}/releases`
- `POST /api/v1/campaigns/{id}/releases/{releaseId}/submit`
- `POST /api/v1/campaigns/{id}/releases/{releaseId}/approve`
- `POST /api/v1/campaigns/{id}/releases/{releaseId}/publish`
- `POST /api/v1/campaigns/{id}/releases/{releaseId}/rollback`
- `GET /api/v1/campaigns/{id}/audits`

保留现有接口兼容：

- `POST /api/v1/campaigns`
- `GET /api/v1/campaigns`
- `GET /api/v1/campaigns/{id}`
- `GET /api/v1/campaigns/executions/{id}`

说明：

- `PUT /status` 可逐步收敛为发布接口内部能力
- 一期内可保留 `ONLINE/OFFLINE`，但控制面推荐走 release 流程

---

## 十一、实施计划

### 11.1 Phase 1A：双模执行骨架

交付内容：

- 新增 outbox 表和 dispatcher
- 新增 `campaign-action-execute` / `campaign-action-result`
- 为动作定义增加 `executionMode`
- 改造主链路为“按动作模式选择同步执行或投递命令”
- 动作执行器同时支持同步调用和 MQ 消费模式

验收标准：

- 业务可按动作选择 `SYNC` 或 `ASYNC`
- `SYNC` 动作仍可在主链路内完成
- `ASYNC` 动作通过 outbox + MQ 执行
- MQ 重投不会导致重复动作执行
- 动作执行失败可重试

### 11.2 Phase 1B：幂等与频控收口

交付内容：

- 事件消费幂等表
- 频控策略配置化
- fail-open / fail-close 实现
- 统一幂等键定义和日志

验收标准：

- 同一事件重复投递不重复受理
- 同一活动不会因重复消息重复执行
- 频控故障时行为与活动配置一致

### 11.3 Phase 1C：可观测性与审计

交付内容：

- 核心 metrics
- 结构化日志字段统一
- 命中审计表
- 基础告警规则

验收标准：

- 能按活动查看触发、命中、成功、失败、超时
- 能定位某个 execution 的全链路日志

### 11.4 Phase 1D：发布治理

交付内容：

- release 表
- 配置快照
- 审核、发布、回滚接口
- 灰度规则最小实现

验收标准：

- 线上投放必须有版本快照
- 异常时可回滚到上一版本
- 灰度可控且有审计

---

## 十二、风险与应对

### 12.1 MQ 与数据库双写一致性

风险：

- execution 已落库，但动作消息未发出

应对：

- 强制使用 outbox 本地事务 + dispatcher 扫描补发

### 12.2 下游 provider 不支持幂等

风险：

- 重试可能导致重复发券、重复发消息

应对：

- 一期必须要求 provider 接口支持业务幂等键
- 不支持幂等的 provider 不允许接入生产活动

### 12.3 频控服务降级策略错误

风险：

- 重要活动超发或误拦截

应对：

- fail-open / fail-close 由活动配置明确表达
- 默认策略按活动模板控制，禁止隐式默认

### 12.4 发布治理落地过慢

风险：

- 代码已支持生产触发，但配置侧仍容易误操作

应对：

- 一期先落后端 release 能力和接口
- 控制台可后补，但生产发布必须改走 release API

---

## 十三、验收口径

满足以下条件即可认为生产化一期完成：

1. 活动命中与动作执行链路解耦
2. 业务可按活动或动作配置同步/异步执行模式
3. 事件消费、活动执行、动作投递三层幂等全部落地
4. 频控策略可按活动配置，且异常时行为可控
5. execution 与 action execution 可全链路追踪
6. 异常动作可重试、可死信、可审计
7. 活动发布具备版本、审核、灰度、回滚能力

---

## 十四、与后续阶段的衔接

本方案完成后，后续二期可以在不推翻架构的前提下继续扩展：

- Journey / DAG 节点编排
- 多动作并行执行
- 渠道级疲劳度和全局压制
- 转化归因与 ROI 分析
- A/B 实验与智能优化

因此本期设计重点不是追求能力完备，而是先把“生产环境最容易出事故的链路”标准化、状态化和可恢复化。
