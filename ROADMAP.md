# 版本路线：0.8 → 0.9 → 1.0

本文档确定 0.7.0 之后的推进方向、0.8 / 0.9 / 1.0 的范围与验收标准，以及 1.0 的进入条件。

## 现状快照

| 项 | 当前状态 |
| --- | --- |
| 代码版本 | `1.1.0-SNAPSHOT`（`main` 分支，1.x 开发中；最近一次发布为 `1.0.0`） |
| Maven 已发布版本 | `1.0.0`（0.5 / 0.6 / 0.7 / 0.8 / 0.8.1 / 0.9.0 / 1.0.0 均已对外发布，`v1.0.0` 标签与 GitHub Release 已生成） |
| 模块 | core / autoconfigure / convert / starter / extension / benchmarks / examples |
| 技术基线 | JDK 17、Spring Boot 3.5.16、Hibernate 6.6.x |
| 测试 | 主工程 456 个单元与集成测试（含 MySQL 8.4 / PostgreSQL 16 Testcontainers 方言用例 10 个，Docker 环境实测通过），示例工程 59 个测试，全量构建通过 |
| 覆盖率门槛 | core 行覆盖率 ≥ 73%（0.9.0 基线 74.04%），autoconfigure ≥ 80%（0.9.0 基线 81.57%） |
| 文档 | 官网为独立仓库 `neotems/jpa-website`（中英文 VitePress 站点，构建通过）；本仓库保留 README、CHANGELOG、MIGRATION、ROADMAP、API-REVIEW、FEATURE_SCOPE、RELEASE_CHECKLIST |
| 发布链路 | `.github/workflows/publish-maven.yml`（打 `v*` 标签触发 Central + GitHub Packages + Release） |
| 文档发布 | `neotems/jpa-website` 仓库的 `deploy.yml`（本仓库不包含文档部署工作流） |
| 质量门禁 | `compatibility.yml`（JDK 17/21 × Spring Boot 3.2–3.5）、`dependency-scan.yml`（OSV）、`benchmark-regression.yml`、CodeQL（仓库默认代码扫描） |

## 版本策略

**结论：0.8 / 0.9 / 1.0 已交付，1.0.0 已发布并启用 1.x 语义化版本承诺；`main` 进入 `1.1.0-SNAPSHOT`。**

- 0.8 定位为「首个功能完整版本」，整合 0.5–0.7 的累积能力，并交付游标分页、流式分批与上下文传播，用于收集真实使用反馈。
- 0.9 作为反馈驱动的增强与质量版本，仅包含 3 处已记录迁移方式的 API 清理（`VoConverter`、`QueryCriterion`、移除 `MyLruCache`），其余均为新增与质量项。
- 1.0 表示 API 冻结与兼容性承诺，必须满足下文「1.0 进入条件」后才能发布；1.0.0-SNAPSHOT 期间只做冻结前的命名清理与质量收尾，不新增能力。

不在 0.8 直接跳到 1.0 的原因：

1. 0.5–0.7 的 API 尚未经过外部项目使用，冻结为时过早。
2. 0.7 仍存在行为变更（`DataRule` 改为 record、`upsertAll` 清理时机），说明 API 仍在演进。
3. 1.0 需要的弃用政策、迁移指南、兼容矩阵、性能基线尚未就绪。

## 0.8 范围与任务拆分

### 一、发布可用性（P0）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| R1 | 版本切换为 `0.8.0-SNAPSHOT`，梳理发布前检查清单 | 全模块版本一致，`mvn verify` 通过 |
| R2 | Central 发布链路演练（签名、staging、javadoc/sources） | 本地或 CI 产出的 staging 包含全部 6 个模块 |
| R3 | 发布说明与 `0.4 → 0.8` 迁移指南 | 迁移指南覆盖新增配置、行为变更与升级步骤 |
| R4 | 打 `v0.8.0` 标签完成首次正式发布 | Central 可拉取依赖，GitHub Release 生成 |

R1 进展（2026-11-23）：

- 全量 `mvn verify` 通过：8 个模块、421 个测试（10 个方言用例无 Docker 时跳过），SpotBugs 零高危，JaCoCo 门槛达标；版本号与模块坐标一致。
- R3 已完成：`docs/guide/migration-0.4-to-0.8.md` 与英文版补齐 0.8 新增配置（指标、上下文传播）、游标分页 / 流式分批 / 上下文传播的启用方式、行为变化与回滚说明。
- R2 部分完成：本地 `altDeploymentRepository` staging 产出父 POM 与 5 个模块；core / autoconfigure / convert / extension 含 jar + sources + javadoc，starter 保持 jar 打包（仅聚合依赖）以确保普通依赖可直接引入。签名与 Central 上传待 CI Secrets 就绪后执行。

### 二、兼容性矩阵（P1）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| C1 | JDK 17 / 21 构建验证 | 两个 JDK 下 `mvn verify` 全绿 |
| C2 | Spring Boot 3.2 / 3.3 / 3.4 / 3.5 兼容验证 | 至少覆盖 3.2 与 3.5，自动配置正常加载 |
| C3 | Hibernate 6.4 / 6.5 / 6.6 兼容验证 | 过滤链、批量、流式查询在三个版本下行为一致 |
| C4 | H2 / MySQL / PostgreSQL 方言集成测试 | 逻辑删除、JSONB、批量 upsert、流式查询各有集成用例 |

C1 – C3 进展（2026-11-23）：

- C1 已完成：JDK 21.0.2 与 JDK 17.0.13 下全量 `mvn verify` 均通过，测试、SpotBugs 与覆盖率门槛结果一致。
- C2 已完成：Spring Boot 3.2.12、3.3.5、3.5.0 下全量 `mvn verify` 均通过；Boot 3.2 的 Javadoc 严格模式需为 Spring 6.1 `@Nullable` 提供 JSR-305 注解，已通过 `additionalDependencies` 固定。
- C3 已完成：Hibernate 6.4.10（Boot 3.2.12）、6.5.3（Boot 3.3.5）、6.6.39（Boot 3.4.13）下全量 `mvn verify` 均通过，过滤链、批量与流式查询用例在三个版本下结果一致。

C4 进展（2026-11-23）：

- 新增 MySQL 8.4 与 PostgreSQL 16 的 Testcontainers 方言用例，覆盖逻辑删除 / 租户 / 数据权限过滤、批量 upsert、HQL 流式分批与 JSON 字段往返；未检测到 Docker 时整类跳过（本地 10 个用例跳过，构建通过）。
- 新增 `.github/workflows/compatibility.yml`：JDK 17 / 21 × Spring Boot 3.2.12 / 3.3.13 / 3.4.13 / 3.5.16 矩阵执行全量 `verify`，CI 运行器自带 Docker，方言用例会真实执行。

### 三、API 一致性（P1）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| A1 | 公开 API 盘点（注解、执行器、工具类、配置前缀） | 输出冻结候选清单，标注 `public` 但不应暴露的类型 |
| A2 | 异常体系统一 | 参数校验统一 `IllegalArgumentException`，状态错误统一专用异常 |
| A3 | 配置项命名与校验统一 | `neopen.jpa.*` 全部有默认值、说明与非法值校验 |
| A4 | javadoc 完整度 | `maven-javadoc-plugin` 严格模式下无警告失败 |

A1 – A4 进展（2026-11-23）：

- A1 已完成：`API-REVIEW.md` 盘点 core / autoconfigure / convert / extension 的 124 个 public 类型，按稳定 / 扩展点 / 内部三级归类，并列出 6 项待冻结问题。
- A2 已完成：异常语义在 0.8 统一为参数非法 `IllegalArgumentException`、状态不满足 `IllegalStateException`、限流 `RateLimitException`、实体元数据与转换失败 `JpaPlusException`，变更点记录在 `API-REVIEW.md`。
- A4 已完成：`maven-javadoc-plugin` 开启 `doclint=all` 与 `failOnWarnings=true`，五个发布模块在严格模式下零告警；benchmarks 与 demo 不对外提供 API，跳过 javadoc。
- A3 已完成：盘点 `neopen.jpa.*` 全部配置项，确认均有默认值与 Javadoc 说明；补齐 `neopen.jpa.datasource.primary / read-target / write-target` 的空白校验，并新增对应用例。

### 四、性能与质量（P2）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| F1 | 基准测试（批量 upsert、流式查询、过滤链） | 输出基线数据，写入文档 |
| F2 | 指标与日志开销评估 | 关闭时零开销，开启时开销可量化 |
| Q1 | JaCoCo 覆盖率统计与门槛 | core / autoconfigure 行覆盖率不低于既定门槛 |
| Q2 | 静态检查（可选 SpotBugs / Checkstyle） | 无高危问题，规则写入构建 |

P2 进展（2026-11-21）：

- F1 已完成：新增 `spring-boot-jpa-plus-benchmarks` JMH 模块，覆盖过滤链组装、Specification 查询、流式查询与批量 upsert；基线数据与复现命令写入 `docs/core/benchmark.md` 与 `docs/en/core/benchmark.md`。
- Q2 已完成：根 POM 在 `verify` 阶段接入 SpotBugs，`effort=Max`、`threshold=High`，仅阻断高优先级问题；全量模块检查结果为零高危。

### 五、文档（P2）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| D1 | 迁移指南纳入站点 | 中英文页面可访问，侧边栏已注册 |
| D2 | FAQ 与常见问题 | 覆盖过滤链顺序、事务边界、跳过过滤等高频问题 |
| D3 | 版本页 / README / CHANGELOG 一致性检查 | 三处版本与能力描述一致 |

### 0.8 完成定义（DoD）

- 上述 P0 / P1 全部完成，P2 至少完成 F1 与 Q1。
- 全量构建、文档构建、兼容矩阵全部通过。
- `0.8.0` 发布到 Maven Central，发布说明与迁移指南同时上线。

## P3 能力（已随 0.8.0 交付）

P3 按「查询表达力 → 流式处理 → 上下文一致性」推进，同时收尾 P2 未完成的质量项。功能准入遵循 [FEATURE_SCOPE.md](FEATURE_SCOPE.md)。

### 一、能力主线

| 编号 | 任务 | 关键设计 | 验收标准 |
| --- | --- | --- | --- |
| K1 | 游标（keyset）分页 | 新增 `KeysetPageParams` / `KeysetPage`，基于 Criteria 生成 `WHERE (sortKey, id) > (?, ?)`；排序键非空，并以唯一列作为 tiebreaker | 单键与复合键翻页无重复、无遗漏；同数据下与 offset 分页结果一致；H2 与 MySQL 用例通过 |
| K2 | 流式分批消费 | 在 Spec / HQL / SQL 执行器上增加 `forEachBatch(int, Consumer<List<T>>)`；回调内按批 `flush` / `clear`，不隐式提交事务 | 批次边界正确；十万行导出时一级缓存不随总量增长；异常与提前退出均能关闭流 |
| K3 | 跨线程上下文传播 | 新增 `JpaPlusContext` 快照（作用域、两类 ignore 深度、数据源路由栈）与 `TaskDecorator`；自动配置条件装配、可关闭 | 异步任务内过滤链结果与提交线程一致；任务结束 ThreadLocal 全部清理；嵌套 ignore 深度正确恢复 |

K3 边界：库只传播**作用域与过滤开关**；租户值本身仍由 `TenantProvider` 决定，需使用方保证线程安全或自行传播请求上下文。

P3 进展（2026-11-22）：

- K1 已完成：新增 `KeysetPageParams`、`KeysetCursor`、`KeysetPage` 与 `JpaPlusSpecExecutor#keyset(...)`，自动追加主键 tiebreaker，禁止忽略大小写与显式空值排序，复合主键直接拒绝；H2 集成用例覆盖单键 ASC/DESC、复合键混合方向、排序值重复时跨页推进以及与 offset 分页结果一致。core 行覆盖率由 70.83% 提升至 72.28%。
- K2 已完成：Spec / HQL / SQL 执行器新增 `forEachBatch(...)`，按批聚合流式结果并在每批回调后执行 `flush` / `clear`，不提交事务；回调异常或提前退出时通过 try-with-resources 关闭流。单元测试覆盖整除与余数批次、空结果、异常关闭与参数校验；H2 集成用例覆盖三个执行器、十万行导出时持久化上下文保持有界，并断言上一批实体已脱离上下文。
- K3 已完成：新增 `JpaPlusContext` 快照（作用域、数据权限与租户过滤跳过深度、数据源路由栈）与 `JpaPlusContextTaskDecorator`；`run` / `call` 在 `finally` 中恢复执行线程原状态，支持嵌套与异常退出。自动配置按 `neopen.jpa.context-propagation.enabled`（默认开启）注册 `TaskDecorator`，已有自定义 Bean 时不覆盖。单元测试覆盖捕获/恢复、降深、跨线程、并发隔离与装饰器提交时捕获；自动配置测试覆盖默认注册、关闭与自定义优先。新增公开类型已登记 `API-REVIEW.md`。
- F2 已完成：新增 `MetricsOverheadBenchmark`，在同一 H2 数据集上对比开启 `neopen.jpa.metrics` 前后的单语句 JDBC、JPA 计数与 100 实体分页查询耗时，并单独度量路由/慢 SQL 计数器成本；关闭时自动配置不注册任何 Bean，开销为零。基准数据与「日志仅按注解与阈值触发」的结论写入中英文性能文档。
- D2 已完成：新增中英文 FAQ 页面，覆盖过滤链顺序、事务边界、跳过过滤、异步传播与流式关闭，并补充逻辑删除与租户上下文两个高频问题；侧边栏已注册。
- D3 已完成：README（中英文）、`docs/version.md`（中英文）与 `CHANGELOG.md` 统一到 0.8.0 口径，补齐游标分页、流式分批、上下文传播与质量项；CHANGELOG 新增 0.8.0 段落，并统一 0.5.0–0.7.0 的已发布口径。

### 二、P2 收尾项（并入 P3）

| 编号 | 任务 | 验收标准 |
| --- | --- | --- |
| Q1 | JaCoCo 覆盖率门槛 | 已接入 `verify`：core 行覆盖率门槛 70%（基线 70.83%），autoconfigure 72%（基线 73.11%） |
| F2 | 指标与日志开销评估 | 关闭时零开销；用 JMH 对比开启前后的过滤链与查询开销，数据写入性能文档 |
| D2 | FAQ | 覆盖过滤链顺序、事务边界、跳过过滤、异步传播、流式关闭 |
| D3 | 版本一致性 | README、`docs/version.md`、`CHANGELOG.md` 三处版本与能力描述一致 |

覆盖率基线（0.8.0-SNAPSHOT，JDK 17）：core 70.83%（2623/3703 行）、autoconfigure 73.11%（397/543 行）；门槛按基线留出约 1 个百分点的回退空间。

### 三、执行顺序

1. Q1 先接入，形成持续门槛（低风险，不影响功能开发）。
2. K1 → K2 → K3，每完成一项补齐单测、集成用例与中英文文档。
3. F2 在 K3 后执行，复用指标开关与基准模块。
4. D2 / D3 收尾，随后全量构建与兼容矩阵回归。

### 四、API 与兼容约束

- K1、K3 会新增公开类型，需先登记到 `API-REVIEW.md`，0.8.0 发布后冻结。
- K2 只新增方法，不改变现有 `stream(...)` 的返回类型与语义。
- P3 不引入破坏性变更；确需调整的推迟到 1.0 前的最后一个 SNAPSHOT。

### 五、P3 完成定义（DoD）

- K1 / K2 / K3 全部完成，Q1 / F2 / D2 / D3 收尾。
- H2 与 MySQL 集成用例覆盖三项能力；基准数据写入中英文性能文档。
- `mvn verify`（含 SpotBugs、JaCoCo 门槛）与文档构建全绿。
- 视反馈决定是否发布 `0.9.0`；不发布则并入 1.0。

### 六、风险

| 风险 | 应对 |
| --- | --- |
| 复合游标排序不稳定导致漏行或重复 | 强制唯一 tiebreaker，禁止空值排序列，用例覆盖边界 |
| 分批 `clear` 影响业务事务内的实体状态 | 仅在回调作用域内 `clear`，文档明确事务与缓存语义 |
| 上下文传播遗漏新的 ThreadLocal | 统一收敛到 `JpaPlusContext`，新增上下文必须登记 |
| 线程池复用导致上下文泄漏 | `finally` 恢复快照，补充并发测试 |

## 0.9 范围（已交付）

0.9.0 已完成，完整变更见 [CHANGELOG.md](CHANGELOG.md#090-2026-12-17)，升级步骤见 [MIGRATION.md](MIGRATION.md)。

| 类别 | 交付内容 |
| --- | --- |
| API 清理 | `BaseVoCommom` → `VoConverter`（方法 `convert`）、`query.QueryCondition` → `QueryCriterion`、移除 `MyLruCache` |
| 新增能力 | `@LogicDeleteCascade` 逻辑删除级联，支持多层递归、循环去重与跳过已删除子记录 |
| 质量门禁 | 全部主源码类型补齐 `@since`；新增 OSV-Scanner 依赖漏洞扫描与 `FilterChainBenchmark` 基准回归门槛工作流 |
| 文档与政策 | `MIGRATION.md`（0.8.x → 0.9.0）、`API-REVIEW.md` 1.0 弃用与移除政策、内部类型标注 |
| 安全修复 | 补充 `tomcat-embed-core` / `tomcat-embed-websocket` 版本覆盖至 10.1.63 |

## 1.0 范围与任务拆分

1.0 主题为「API 冻结与兼容承诺」，只包含冻结前命名清理、质量门禁与发布准备，不新增功能能力。

### 一、API 冻结（P0）

| 编号 | 任务 | 验收标准 | 状态 |
| --- | --- | --- | --- |
| F1 | `main` 切到 `1.0.0-SNAPSHOT` | 8 个 POM 版本一致，`mvn verify` 通过 | 已完成 |
| F2 | 最终命名清理：`extension.response.Json` → `ApiResult`、`JsonPage*` → `ApiPage*`，工厂方法统一为 `ok` / `okList` / `fail` / `of`，列表响应 `count` 统一为 `null` | 全仓库示例与文档同步，CHANGELOG 与 MIGRATION 记录迁移方式 | 已完成 |
| F3 | 冻结基线定稿：`extension` 定为可选模块移出冻结范围，关闭 API-4 / API-5 / API-8 | `API-REVIEW.md` 冻结规则与清单归档 | 已完成 |
| F4 | 公开 API 差异核对：对比 0.9.0 与 1.0.0 的 public 签名 | 除已登记变更外无其他签名差异，结果写入发布说明 | 已完成（2026-12-31：`core` / `convert` / `autoconfigure` 无差异，`starter` 无类，`extension` 差异仅限已登记更名与单参 `convert(List)` 移除，记录见 `API-REVIEW.md`） |
| F5 | 二进制兼容门禁：引入 japicmp 对比 1.0.0 基线制品 | CI 对签名增减直接失败 | 待办（1.0.0 已发布，下一步在 1.x 接入） |

### 二、质量与兼容（P1）

| 编号 | 任务 | 验收标准 | 状态 |
| --- | --- | --- | --- |
| Q1 | 提升覆盖率门槛 | core ≥ 73%（基线 74.04%）、autoconfigure ≥ 80%（基线 81.57%） | 已完成 |
| Q2 | 全量构建与静态检查 | `mvn verify` 全绿（单元测试、SpotBugs、Javadoc 严格模式、覆盖率门槛），示例工程 59 个测试通过 | 每次提交执行 |
| Q3 | CI 质量门禁回归 | 兼容矩阵、OSV 漏洞扫描、基准回归门槛、CodeQL 全部通过 | 已完成（2026-12-31：推送后 `Compatibility` 5 组组合与 `Dependency Scan` 复扫通过，基准回归与 CodeQL 已有通过记录；OSV 新增 4 条 3.x 无开源修复公告已登记豁免） |
| Q4 | `extension` 模块政策落地 | 文档标明可选模块与非核心定位，仅修缺陷与安全，不新增能力 | 已完成（仓库 API-REVIEW 与官网已同步） |

### 三、文档与发布（P1）

| 编号 | 任务 | 验收标准 | 状态 |
| --- | --- | --- | --- |
| D1 | 官网同步 1.0 变更 | 版本页写明「最新发布 0.9.0 / main 为 1.0.0-SNAPSHOT」、`ApiResult` 示例与 API 索引更新，`npm run build` 通过 | 已完成（2026-12-31，官网仓库另行提交） |
| D2 | 0.9.0 发布后验证 | Central 制品可解析、GitHub Release 已生成、空项目引入 starter 冒烟通过 | 已完成（2026-12-31：Central、Release、空项目启动冒烟均通过；仅 GitHub Packages 需认证后核验） |
| D3 | 1.0.0 发布准备 | 更新 RELEASE_CHECKLIST，全量 `mvn verify` 与兼容矩阵通过后打 `v1.0.0` 标签 | 已完成（2026-12-31：`v1.0.0` 标签触发发布流水线 14m04s 全绿，Central、GitHub Packages 与 GitHub Release 完成；空项目引入 starter:1.0.0 冒烟通过；官网已同步并部署；`main` 切换至 1.1.0-SNAPSHOT） |

### 四、反馈观察（P1）

| 编号 | 任务 | 验收标准 | 状态 |
| --- | --- | --- | --- |
| R1 | 收集 0.9.0 使用反馈 | 经过一个完整使用周期（至少一个外部项目升级反馈窗口）且无必须破坏性修改的反馈 | 已完成（2026-12-31 项目所有者决定提前发布 1.0.0；核心三模块 API 冻结核对无差异，无必须破坏性修改的反馈） |

## 1.0 进入条件

| 条件 | 当前状态 |
| --- | --- |
| 1. `0.8` / `0.9` 发布后经过一个完整使用周期，没有必须破坏性修改的反馈 | 2026-12-31 由项目所有者决定发布 1.0.0（观察窗口提前结束），1.0 发布后按语义化版本承诺维护 |
| 2. 公开 API 冻结清单完成评审并归档 | 已完成（`API-REVIEW.md` 冻结基线，`extension` 移出） |
| 3. 弃用项使用 `@Deprecated` 标注，并给出移除版本与替代方案 | 已满足（当前无弃用项，政策已写入 `API-REVIEW.md`） |
| 4. 兼容矩阵（JDK / Spring Boot / Hibernate / 数据库）自动化执行 | 已具备（`compatibility.yml` + Testcontainers 方言用例） |
| 5. 中英文文档、示例工程、迁移指南与 FAQ 完整且可运行 | 已具备，官网 1.0 变更已同步并通过构建 |
| 6. 发布、文档、兼容性验证全部由 CI 自动完成 | 已具备（发布、兼容、扫描、基准在 CI；文档由官网仓库 workflow 部署） |

1.0.0 已于 2026-12-31 发布并启用 1.x 语义化版本承诺；`main` 已切换为 `1.1.0-SNAPSHOT`，不再发布 0.10.0。

## 明确不做（0.8 范围外）

功能边界与准入门槛以 [FEATURE_SCOPE.md](FEATURE_SCOPE.md) 为准，下列条目为其中一部分：

- 新增业务型能力（如审计查询 API、数据脱敏扩展、多数据源事务编排）。
- 重构包结构或重命名既有公开类。
- 支持 JDK 11 及以下、Spring Boot 2.x。
- 替换现有执行器与过滤链设计。

## 风险

| 风险 | 应对 |
| --- | --- |
| 0.8 整合多个版本能力时暴露设计问题 | 0.8 保留破坏性调整窗口，问题集中在 0.9 处理 |
| 兼容矩阵成本高 | 先覆盖 Spring Boot 3.2 / 3.5 两端，中间版本按需补充 |
| 发布链路（签名 / 凭证）失败 | R2 演练前置，密钥与口令在 CI Secrets 中校验 |
| 文档与实现不同步 | D3 作为发布前强制检查项 |
| 1.0 冻结后暴露命名或签名问题 | 冻结前完成公开 API 差异核对；冻结后仅按弃用政策在下一个主版本移除 |
| 官网文档与 `main` 版本不一致 | 1.0.0 版本页已同步并部署；后续发版按 `RELEASE_CHECKLIST.md` 在发布时同步切齐 |
