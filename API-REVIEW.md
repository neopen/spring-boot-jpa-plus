# 公开 API 盘点与 1.0 冻结基线

面向 1.0 的 API 冻结盘点。盘点范围覆盖 `core`、`autoconfigure`、`convert`、`extension` 四个库模块的 `public` 类型，共 124 个、37 个包；`starter` 仅做依赖聚合，`examples` 不参与 API 承诺。

**冻结范围约定**：1.0 兼容承诺只覆盖 `core`、`autoconfigure`、`convert` 三个模块的稳定类型与扩展点；`extension` 模块按 [FEATURE_SCOPE.md](FEATURE_SCOPE.md) 第五节作为可选模块冻结维护（仅修缺陷与安全问题，不再新增能力），不纳入 1.0 冻结基线，也不承诺跨版本兼容。

## 稳定性分级

| 级别 | 含义 | 1.0 承诺 |
| --- | --- | --- |
| 稳定（Stable） | 业务代码直接依赖的注解、门面、执行器、配置项 | 次版本内不破坏，移除需经过弃用周期 |
| 扩展点（SPI） | 允许用户实现或覆盖的接口与基类 | 方法签名稳定，可新增默认方法 |
| 内部（Internal） | `public` 仅为跨包或框架装配需要 | 不承诺兼容，升级可能变更 |

## 稳定 API

### core

| 包 | 类型 |
| --- | --- |
| `persistence.logicdelete` | `LogicDelete`、`LogicDeleteCascade`、`LogicDeletes` |
| `persistence.tenant` | `TenantId`、`TenantProvider`、`Tenants`、`IgnoreTenant` |
| `persistence.datascope` | `DataPermissionProvider`、`DataRule`、`DataScopes`、`IgnoreDataScope` |
| `persistence.audit` | `CreatedBy`、`CreatedAt`、`UpdatedBy`、`UpdatedAt`、`AuditorProvider`、`Audits` |
| `persistence.audit.trail` | `Audited`、`AuditEntry`、`AuditChange`、`AuditAction`、`AuditLogPublisher`、`AuditTrails`、`AsyncAuditLogPublisher` |
| `persistence.encrypt` | `EncryptedField`、`EncryptedFields` |
| `persistence.batch` | `BatchOperation` |
| `persistence.spec` | `JpaPlusSpecExecutor`、`SpecWrapper`、`SpecOperator`、`StandardSpecOperator`、`FetchJoinPaging` |
| `persistence.hql` | `HqlWrapper`、`HqlQuery`、`HqlOperator`、`StandardHqlOperator` |
| `persistence.sql` | `SqlWrapper`、`SqlQuery`、`SqlOperator`、`StandardSqlOperator` |
| `persistence.manager` | `JpaPlusHqlExecutor`、`JpaPlusSqlExecutor` |
| `persistence.query` | `JpaPlusQueryBuilder`、`QueryWrapper`、`QueryOperator`、`QueryCriterion` |
| `persistence.condition` | `QueryCondition`、`QueryConditionEntry`、`QueryConditionMapper`、`ConditionApplier`、`ConditionOperator` |
| `persistence.dao` | `JpaPlusDao` |
| `persistence.datasource` | `DataSource`、`DataSourceContext` |
| `persistence.sort` / `page` / `mapping` | `Sorts`、`PageParams`、`KeysetPageParams`、`KeysetCursor`、`KeysetPage`、`ResultMapper` |
| `persistence.convert` | `EnumValue`、`EnumValueConverter`、`EnumValues` |
| `scope` / `util` / `id` | `JpaPlusScope`、`TreeUtils`、`SnowflakeIdGenerator` |
| `context` | `JpaPlusContext`、`JpaPlusContextTaskDecorator` |
| `exception` | `JpaPlusException` |

### autoconfigure

| 类型 | 说明 |
| --- | --- |
| `JpaPlusProperties` | 全部 `neopen.jpa.*` 配置项的绑定契约 |
| `JpaPlusRoutingDataSource` | 自定义路由时的扩展点 |

### convert

| 包 | 类型 |
| --- | --- |
| `annotation` | `DateStrFormat`、`DateStrValid` |
| `converter` | `BaseVoService`、`BasePredicateService`、`BaseServiceFactory`、`AbstractBaseService`、`VoConverter`、`ThrowingConsumer` |
| `mapping` | `ParamField`、`ParamIgnore`、`ParamMapper` |

## extension 模块（可选，不纳入 1.0 冻结基线）

`extension` 是独立发布、需单独引入的可选模块（`starter` 不聚合），当前类型如下，名称以 1.0.0-SNAPSHOT 为准：

| 包 | 类型 |
| --- | --- |
| `annotation` | `Desensitize`、`Idempotent`、`RateLimit`、`RetryOnOptimisticLock`、`SlowLog`、`SysControllerLog`、`SysServiceLog` |
| `desensitize` | `Desensitizes`、`DesensitizeType`、`DesensitizeModule` |
| `response` | `ApiResult`、`ApiPageConverter`、`ApiPageResponseFactory`、`DefaultApiPageResponseFactory` |
| `exception` | `RateLimitException` |
| `cache` | `LRUCache` |

维护规则：

1. 冻结状态：只修缺陷与安全问题，不再扩展 Web 或通用中间件能力。
2. 兼容承诺：模块整体不承诺跨版本兼容，升级时以该模块的 Javadoc 与 CHANGELOG 为准。
3. 准入检查：不因其可选而复刻 `core` 能力；涉及持久化数据的扩展须满足 [FEATURE_SCOPE.md](FEATURE_SCOPE.md) 的准入三问。

## 扩展点与内部类型

| 类型 | 级别 | 原因 |
| --- | --- | --- |
| `TenantListener`、`AuditListener`、`AuditTrailListener`、`EncryptedFieldConverter`、`DeterministicEncryptedFieldConverter` | 扩展点 | 需在实体上通过 `@EntityListeners` / `@Convert` 引用，不能改为非 public |
| `JpaPlusAutoConfiguration`、`JpaPlusDataSourceAutoConfiguration`、`ExtensionAutoConfiguration`、`JpaPlusMetricsAutoConfiguration` | 内部 | 仅由自动配置导入文件加载 |
| `DataSourceAspect`、`IgnoreFilterAspect` | 内部 | AOP 装配细节 |
| `SlowSqlHibernateCustomizer`、`JdbcBatchHibernateCustomizer`、`JpaPlusRuntimeConfigurer` | 内部 | Hibernate/运行时装配细节 |
| `JpaPlusMetrics`、`JpaPlusMetricsBeanPostProcessor`、`SlowSqlMetricsDataSource` | 内部 | 指标实现细节，用户只需开启配置 |
| `DateStrAspect`、`IdempotentAspect`、`RateLimitAspect`、`OptimisticLockRetryAspect`、`SlowLogAspect`、`SysLogAspect` | 内部 | 切面实现，用户通过注解使用 |
| `DesensitizeJsonSerializer`、`DesensitizeValueFilter` | 内部 | Jackson 序列化细节 |
| `IdempotentUtil`、`NetworkUtil`、`RateLimiterUtil` | 内部 | 工具类，已改为私有构造器 |

## 发现的问题

| 编号 | 问题 | 影响 | 处理建议 |
| --- | --- | --- | --- |
| API-1 | ~~`BaseVoCommom` 拼写错误~~（已解决：0.9 直接重命名为 `VoConverter`，方法改为 `convert`，不保留旧名） | 公开类型名带入 1.0 后难以修正 | 已完成 |
| API-2 | ~~`condition.QueryCondition` 与 `query.QueryCondition` 同名~~（已解决：0.9 将 `query` 包的值类重命名为 `QueryCriterion`） | 通配导入时产生歧义 | 已完成 |
| API-3 | ~~`MyLruCache` 与 `LRUCache` 并存~~（已解决：0.9 移除未使用的 `MyLruCache`，统一保留 `LRUCache`） | 职责重叠、命名不一致 | 已完成 |
| API-4 | ~~`JpaPlusException` 语义未声明~~（已解决：Javadoc 已固定为「实体元数据非法、类型转换失败或反射调用异常」，并声明参数错误用 `IllegalArgumentException`、状态错误用 `IllegalStateException`） | 难以判断捕获边界 | 已完成 |
| API-5 | ~~`Json` 名称过于通用~~（已解决：1.0.0-SNAPSHOT 重命名为 `ApiResult`，静态工厂统一为 `ok` / `okList` / `fail` / `of`，迁移方式见 [MIGRATION.md](MIGRATION.md)） | 通配导入易冲突、`getSucc` 缩写不直观 | 已完成 |
| API-6 | ~~autoconfigure 包内 public 实现类较多~~（已解决：autoconfigure 的 11 个内部类型已补充 `@since` 与「内部实现，不承诺兼容」javadoc 标注） | 用户可能误用为 API | 已完成 |
| API-7 | 0.9.0 新增公开注解 `LogicDeleteCascade` 用于声明逻辑删除级联（见 `persistence.logicdelete` 稳定 API） | 满足 1.0 前不新增公开类型的约束例外，已登记评审清单 | 已登记 |
| API-8 | ~~`extension` 模块定位与 1.0 冻结范围冲突~~（已解决：定为可选模块，移出 1.0 冻结基线，仅修缺陷与安全） | 可选模块若纳入冻结会增加 1.0 兼容面 | 已完成 |
| API-9 | ~~`JsonPage*` 前缀与 `ApiResult` 不一致，单参 `convert(List)` 返回 `count = 0`~~（已解决：1.0.0-SNAPSHOT 更名为 `ApiPageConverter` / `ApiPageResponseFactory` / `DefaultApiPageResponseFactory`，移除单参 `convert(List)`，列表响应用 `ApiResult.okList` 使 `count` 为 `null`，`total < 0` 校验统一到转换器） | 列表响应 `count = 0` 易被误读为总数为 0；命名前缀不统一 | 已完成 |

## 0.9 / 1.0 前 API 清理

| 变更 | 位置 | 说明 |
| --- | --- | --- |
| `Json` → `ApiResult` | `extension.response` | 名称过于通用，易与 JSON 相关类型通配导入冲突 |
| `getSucc` / `getSuccs` / `getError` / `getJson` → `ok` / `okList` / `fail` / `of` | `extension.response` | 静态工厂统一为 `ok` / `fail` 风格，去掉不规范缩写 |
| `JsonPageConverter` / `JsonPageResponseFactory` / `DefaultJsonPageResponseFactory` → `ApiPage*` | `extension.response` | 与 `ApiResult` 统一命名前缀 |
| 移除 `ApiPageConverter#convert(List<T>)`，普通列表改用 `ApiResult.okList` | `extension.response` | 消除 `count = 0` 与“总数为 0”的语义歧义 |

以上变更位于 `extension` 可选模块，仍按「不兼容变更」记录在 CHANGELOG 与 MIGRATION 中。

## 0.8 已完成的一致性修正

**异常语义统一**

| 场景 | 异常类型 |
| --- | --- |
| 参数、配置非法 | `IllegalArgumentException` |
| 运行状态不满足（重复提交、令牌过期、无 Web 请求上下文、未处于忽略状态时恢复） | `IllegalStateException` |
| 触发限流 | `RateLimitException` |
| 实体元数据或类型转换失败 | `JpaPlusException` |

- `DateStrAspect` 的参数校验由 `InvalidPropertiesFormatException`（受检）改为 `IllegalArgumentException`
- `IdempotentAspect` 的重复提交/令牌过期/无请求上下文改为 `IllegalStateException`，幂等键为空改为 `IllegalArgumentException`，不再声明受检异常
- `SysLogAspect` 的限流由 `InvalidObjectException` 改为 `RateLimitException`；仅保留 `IOException`（解析客户端地址）

**配置校验**

- 新增 `neopen.jpa.audit.zone` 绑定期校验：非空且必须是合法时区编号
- 已有校验：`batch-size`、`slow-sql.threshold-ms`、`jdbc-batch.batch-size`、`metrics.slow-threshold-ms` 必须大于 0

**javadoc 严格模式**

- `core`、`autoconfigure`、`convert`、`extension` 在 `doclint=all` + `failOnWarnings=true` 下通过
- 补齐隐式默认构造器的注释；静态工具类改为私有构造器，避免误实例化
- 0.9.0 起 4 个库模块的 139 个主源码类型全部标注 `@since`（按首次发布版本填写，重命名后的 `VoConverter`、`QueryCriterion` 记为 0.9.0）

## 1.0 冻结规则

1. 稳定与扩展点类型只做新增，不做删除或签名修改；必须变更时先标记 `@Deprecated(forRemoval = true)` 并保留至少一个次版本。
2. 所有公开 API 标注 `@since`，内部类型在 Javadoc 中显式写明「内部实现，不承诺兼容」。
3. 1.0.0-SNAPSHOT 是最后一个允许破坏性调整的窗口；冻结后破坏性变更仅允许出现在主版本，并在 CHANGELOG 的「不兼容变更」段落列明迁移方式。
4. 冻结基线：以本文档列出的 `core`、`autoconfigure`（`JpaPlusProperties`、`JpaPlusRoutingDataSource`）与 `convert` 稳定 / 扩展点类型为准，名称以 1.0.0-SNAPSHOT 为准（含 `ApiResult` 更名）；`extension` 模块与 `autoconfigure` 内部类型不纳入兼容承诺。
5. 校验方式：1.0.0 发布前执行一次全量公开 API 与 0.9.0 的差异核对，确认除 [MIGRATION.md](MIGRATION.md) 已登记的 `Json` → `ApiResult` 与 `JsonPage*` → `ApiPage*` 外无其他签名变化；后续在 CI 中引入二进制兼容检查（如 japicmp 对比 1.0.0 基线制品），作为 1.x 的常规门禁。

### 0.9.0 → 1.0.0-SNAPSHOT 公开 API 差异核对（2026-12-31）

核对方式：从 Maven Central 取 0.9.0 制品（`starter` 不聚合 `extension`，`extension` 单独从 Central 获取），与本仓库构建产出的 1.0.0-SNAPSHOT 制品逐一使用 `javap -protected -s` 输出 public / protected 类、方法、字段与泛型签名，按类规范化后逐行对比。

| 模块 | 结果 |
| --- | --- |
| `core` | 无差异 |
| `convert` | 无差异 |
| `autoconfigure` | 无差异 |
| `starter` | 无类文件（`pom` 打包），不涉及 API |
| `extension` | 差异 96 行，全部属于已登记变更：`Json` → `ApiResult`（`getSucc` / `getSuccs` / `getError` / `getJson` → `ok` / `okList` / `fail` / `of`，移除 `sayClass`）、`JsonPageConverter` / `JsonPageResponseFactory` / `DefaultJsonPageResponseFactory` → `ApiPage*`（移除单参 `convert(List)`）、自动配置 Bean 方法更名为 `apiPageConverter` / `apiPageResponseFactory` |

结论：冻结基线模块 `core`、`autoconfigure`、`convert` 与 0.9.0 的公开 API 完全一致；除 `extension` 可选模块的已登记变更外无其他签名差异，F4 核对完成。

## 弃用与移除政策

适用于 1.0 起的稳定与扩展点类型；内部类型不在此列。

| 规则 | 要求 |
| --- | --- |
| 标注方式 | 使用 `@Deprecated(forRemoval = true)`，同时在 Javadoc 的 `@deprecated` 中写明替代方案与计划移除版本 |
| 保留周期 | 弃用项至少保留一个次版本；仅安全原因可在安全公告中提前移除并同步说明 |
| 记录 | 在 CHANGELOG 对应版本的「弃用」小节列出弃用项、替代方案与移除版本；移除时在「不兼容变更」给出迁移前后代码 |
| 自身约束 | 库自身源码不得引用已弃用 API；示例工程同步改为替代写法 |
| 移除时机 | 只在主版本移除（如 1.0 弃用、2.0 移除）；次版本仅允许新增弃用标注 |
