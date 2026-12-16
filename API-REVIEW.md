# 公开 API 盘点与冻结草案

面向 1.0 的 API 冻结前置盘点。范围：`core`、`autoconfigure`、`convert`、`extension` 四个库模块的 `public` 类型，共 124 个、37 个包；`starter` 仅做依赖聚合，`examples` 不参与 API 承诺。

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
| `persistence.hql` | `JpaPlusHqlExecutor`、`HqlWrapper`、`HqlQuery`、`HqlOperator`、`StandardHqlOperator` |
| `persistence.sql` | `JpaPlusSqlExecutor`、`SqlWrapper`、`SqlQuery`、`SqlOperator`、`StandardSqlOperator` |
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

### extension

| 包 | 类型 |
| --- | --- |
| `annotation` | `Desensitize`、`Idempotent`、`RateLimit`、`RetryOnOptimisticLock`、`SlowLog`、`SysControllerLog`、`SysServiceLog` |
| `desensitize` | `Desensitizes`、`DesensitizeType`、`DesensitizeModule` |
| `response` | `Json`、`JsonPageConverter`、`JsonPageResponseFactory`、`DefaultJsonPageResponseFactory` |
| `exception` | `RateLimitException` |
| `cache` | `LRUCache` |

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
| API-4 | `JpaPlusException` 语义未声明 | 难以判断捕获边界 | 在 javadoc 中固定为「实体元数据或类型转换失败」，参数错误仍用 `IllegalArgumentException` |
| API-5 | `Json` 名称过于通用 | 通配导入易冲突 | 保持现状，文档提示按需导入 |
| API-6 | ~~autoconfigure 包内 public 实现类较多~~（已解决：autoconfigure 的 11 个内部类型已补充 `@since` 与「内部实现，不承诺兼容」javadoc 标注） | 用户可能误用为 API | 已完成 |
| API-7 | 0.9.0 新增公开注解 `LogicDeleteCascade` 用于声明逻辑删除级联（见 `persistence.logicdelete` 稳定 API） | 满足 1.0 前不新增公开类型的约束例外，已登记评审清单 | 已登记 |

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

## 1.0 冻结规则草案

1. 稳定与扩展点类型只做新增，不做删除或签名修改；必须变更时先标记 `@Deprecated(forRemoval = true)` 并保留至少一个次版本。
2. 所有公开 API 标注 `@since`，内部类型在 javadoc 中显式写明「内部实现，不承诺兼容」。
3. 破坏性变更只允许出现在次版本（0.x → 0.y）中，并在 CHANGELOG 的「不兼容变更」段落列明迁移方式。
4. 1.0 发布时以本文档的稳定清单作为冻结基线，`autoconfigure` 内部类型不纳入兼容承诺。

## 弃用与移除政策

适用于 1.0 起的稳定与扩展点类型；内部类型不在此列。

| 规则 | 要求 |
| --- | --- |
| 标注方式 | 使用 `@Deprecated(forRemoval = true)`，同时在 Javadoc 的 `@deprecated` 中写明替代方案与计划移除版本 |
| 保留周期 | 弃用项至少保留一个次版本；仅安全原因可在安全公告中提前移除并同步说明 |
| 记录 | 在 CHANGELOG 对应版本的「弃用」小节列出弃用项、替代方案与移除版本；移除时在「不兼容变更」给出迁移前后代码 |
| 自身约束 | 库自身源码不得引用已弃用 API；示例工程同步改为替代写法 |
| 移除时机 | 只在主版本移除（如 1.0 弃用、2.0 移除）；次版本仅允许新增弃用标注 |
