# 更新日志 (CHANGELOG)

本项目的所有重要变更都将记录在此文件中。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/) 规范，
版本号遵循 [语义化版本 2.0.0](https://semver.org/lang/zh-CN/)。

------

## 1.0.0 (2026-12-31)

1.0.0 是以「API 冻结与兼容承诺」为主题的稳定版本：`core`、`autoconfigure`、`convert` 的公开 API 与 0.9.0 保持兼容，`extension` 可选模块的响应类型统一更名为 `ApiResult` / `ApiPage*` 并移除单参 `convert(List)`，同时完成质量门禁与发布流程收尾。包含 `extension` 模块不兼容变更，升级前请阅读 [MIGRATION.md](MIGRATION.md)。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 不兼容变更

#### `extension.response` 响应类型更名并统一 `count` 语义

`io.github.neopen.extension.response.Json` 名称过于通用，与 JSON 相关类型通配导入时容易冲突，1.0.0 起更名为 `ApiResult`，不保留兼容别名；静态工厂方法同步统一为 `ok` / `fail` 风格。分页响应系列同步去掉 `JsonPage` 前缀，与 `ApiResult` 命名保持一致。

| 项 | 0.9.0 | 1.0.0 |
| --- | --- | --- |
| 响应类型 | `io.github.neopen.extension.response.Json<V>` | `io.github.neopen.extension.response.ApiResult<V>` |
| 空成功响应 | `Json.getSucc()` | `ApiResult.ok()` |
| 成功并携带数据 | `Json.getSucc(T data)` | `ApiResult.ok(T data)` |
| 成功并携带数据与消息 | `Json.getSucc(T data, String msg)` | `ApiResult.ok(T data, String message)` |
| 成功并携带数据与总数 | `Json.getSucc(T data, Long count)` | `ApiResult.ok(T data, long count)` |
| 完整参数成功响应 | `Json.getSucc(String msg, Integer code, T data, Long count)` | `ApiResult.ok(String message, Integer code, T data, Long count)` |
| 列表成功响应（空值转空列表） | `Json.getSuccs(T data)` | `ApiResult.okList(T data)` |
| 失败响应 | `Json.getError()` / `getError(String msg)` / `getError(String msg, Integer code)` | `ApiResult.fail()` / `fail(String message)` / `fail(String message, Integer code)` |
| 按布尔结果创建响应 | `Json.getJson(boolean)` | `ApiResult.of(boolean)` |
| 分页转换器 | `JsonPageConverter` | `ApiPageConverter` |
| 分页响应工厂 | `JsonPageResponseFactory` | `ApiPageResponseFactory` |
| 默认分页响应工厂 | `DefaultJsonPageResponseFactory` | `DefaultApiPageResponseFactory` |
| 普通列表响应（无总数） | `JsonPageConverter#convert(List<T>)`，`count` 固定为 `0` | `ApiResult.okList(List<T>)`，`count` 为 `null` |

`ApiPageConverter` 移除单参数 `convert(List<T>)` 重载：该重载把 `count` 固定为 0，普通列表接口会返回容易被误读为“总数为 0”的响应。1.0.0 起普通列表使用 `ApiResult.okList(...)`（`count` 为 `null`），仅分页场景使用 `ApiPageConverter`（`count` 为总记录数）；`total < 0` 的校验统一放在 `ApiPageConverter`，默认工厂不再重复校验。自动配置注册的 Bean 名随之变为 `apiPageConverter` / `apiPageResponseFactory`。

该变更位于独立的 `extension` 可选模块，`starter` 不聚合，不影响仅使用 `core` / `convert` 的项目。迁移步骤见 [MIGRATION.md](MIGRATION.md)。

### 质量

- `core` 行覆盖率门槛由 70% 提升至 73%，`autoconfigure` 由 72% 提升至 80%（0.9.0 基线为 74.04% / 81.57%）。
- `extension` 模块明确为可选模块，不纳入 1.0 冻结基线，仅修缺陷与安全问题。
- README 中幂等重复提交的异常描述修正为 `IllegalStateException`（与 0.8 起的实现一致）。
- 示例工程 `PageParam` 保持 Web 绑定职责，分页转换改为委托 core `PageParams`，统一每页上限 500 与排序字段校验；清理 `myStart()` 遗留方法与 `DEFAULT_SORT_FEILD` 拼写并补充单元测试。
- `ApiResult` 移除无业务调用的 `sayClass` 工具方法，并将泛型转换相关的 `@SuppressWarnings` 收窄到具体工厂方法。
- 示例工程商品与订单参数复制改用 `ParamMapper`（`ProductParam.active` 通过 `@ParamField` 映射 `isActive`，`OrderParam.orderProducts` 使用 `@ParamIgnore`）；SQL 属性到列名的排序转换抽取为 `SqlSortSupport`；租户与部门请求头解析集中到 `DemoContextInterceptor`，`DemoContext` 简化为独立 `ThreadLocal`，并新增 `DocumentFeatureApiTest` 验证上下文隔离与清理。
- 完成 0.9.0 → 1.0.0 公开 API 差异核对：`core` / `convert` / `autoconfigure` 无差异，`extension` 差异仅限已登记更名与单参 `convert(List)` 移除，记录见 `API-REVIEW.md`。
- 更新 `osv-scanner.toml`，将 Spring Boot 3.5.16 / Spring Framework 6.2.19 尚无 3.x 开源修复版本的 4 个公告（`GHSA-qrf8-rpgm-gx6r`、`GHSA-96vf-qc2m-7q49`、`GHSA-53cv-4frm-9p27`、`GHSA-cqhh-73qg-8434`）登记为豁免并写明原因与复查日期；`Dependency Scan` 工作流在 `osv-scanner.toml` 变更时触发。
- `RELEASE_CHECKLIST.md` 更新为 1.0.0 发布前检查清单，记录 1.0 冻结核对、全量构建与方言用例、sources / javadoc 制品与许可证检查、推送后的兼容矩阵 / OSV / CodeQL 回归结果，并列出发布前仍需完成的 README / 官网版本切换与打标签步骤。

### 修复

- 恢复根 POM 的 SpotBugs 静态检查门禁（`effort=Max`、`threshold=High`，`verify` 阶段执行），修复分支合并后该配置丢失导致的构建警告与静态检查缺失，并统一在 `pluginManagement` 中管理插件版本。
- `DateStrAspect` 日期格式缓存改用 `computeIfAbsent`，消除 SpotBugs 高危告警 `RV_RETURN_VALUE_OF_PUTIFABSENT_IGNORED`，避免并发下重复创建 `DateTimeFormatter`。
- 示例工程 `/feature/cascade` 文件接口响应忽略 `ArchiveFile.folder`，修复与 `ArchiveFolder.files` 双向关联导致的 JSON 循环引用，并新增接口测试覆盖序列化与级联逻辑删除。
- 示例工程新增 `GlobalExceptionHandler`，将参数非法、分页超限、排序字段非法与资源不存在等 `IllegalArgumentException` 统一转换为 400 与失败响应（`ApiResult.fail`），避免示例接口直接返回 500，并补充接口测试覆盖。

## 0.9.0 (2026-12-17)

0.9.0 是 1.0 之前的最后一个功能与质量版本：完成 3 处类型重命名/移除，新增逻辑删除级联，补齐 `@since` 标注、迁移说明、弃用政策与基准回归门槛，并修复 Tomcat 制品版本覆盖。包含不兼容变更，升级前请阅读 [MIGRATION.md](MIGRATION.md)。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.9.0</version>
</dependency>
```

### 不兼容变更

#### `BaseVoCommom` 重命名为 `VoConverter`

`BaseVoCommom` 存在拼写错误（`Commom` 应为 `Common`），且方法名 `setCommonVo` 不符合转换器语义。该类型在 1.0 冻结后难以修正，因此在 0.9.0 直接移除旧名，替换为标准命名的 `VoConverter<T, V>`，不保留兼容别名。

| 项 | 0.8.x | 0.9.0 |
| --- | --- | --- |
| 接口 | `io.github.neopen.convert.converter.BaseVoCommom<T, V>` | `io.github.neopen.convert.converter.VoConverter<T, V>` |
| 方法 | `V setCommonVo(T entity)` | `V convert(T entity)` |
| `BaseVoService#baseVo` 返回类型 | `BaseVoCommom<T, S>` | `VoConverter<T, S>` |

只调用 `BaseVoService#parseVo(...)` 的代码无需改动；直接影响的是直接引用该接口，或重写 `baseVo(...)` 的代码：

```java
// 0.8.x
import io.github.neopen.convert.converter.BaseVoCommom;

public <S extends OrderVo> BaseVoCommom<Order, S> baseVo(Order entity) {
    return (t) -> {
        // 组装 OrderVo
    };
}
```

改为：

```java
// 0.9.0
import io.github.neopen.convert.converter.VoConverter;

public <S extends OrderVo> VoConverter<Order, S> baseVo(Order entity) {
    return (t) -> {
        // 组装 OrderVo
    };
}
```

若代码直接调用了转换函数，将 `.setCommonVo(entity)` 改为 `.convert(entity)`。

#### `query.QueryCondition` 重命名为 `QueryCriterion`

`io.github.neopen.core.persistence.query.QueryCondition` 与注解 `io.github.neopen.core.persistence.condition.QueryCondition` 同名，通配导入时产生歧义。0.9.0 将 `query` 包中的值类重命名为 `QueryCriterion`，注解名保持不变。

| 项 | 0.8.x | 0.9.0 |
| --- | --- | --- |
| 值类 | `io.github.neopen.core.persistence.query.QueryCondition` | `io.github.neopen.core.persistence.query.QueryCriterion` |
| `QueryWrapper#getConditions()` 返回 | `List<QueryCondition>` | `List<QueryCriterion>` |

只通过 `QueryWrapper` 的 `eq / like / between` 等链式方法构造条件、或只使用 `@QueryCondition` 注解的代码无需改动；直接引用该值类的代码替换导入与类型名即可。

#### 移除 `MyLruCache`

`io.github.neopen.extension.cache.MyLruCache` 与 `LRUCache` 功能重复且无内部使用，已直接移除，统一使用 `LRUCache`。两者此前均标注为内部实现，不承诺跨版本兼容。

### 新增

#### 逻辑删除级联

新增 `@LogicDeleteCascade` 注解，标注在父实体的 `@OneToMany(mappedBy = ...)` 或 `@OneToOne(mappedBy = ...)` 关联字段上，声明该关联指向的子实体应在父实体逻辑删除时同步标记删除。该注解已登记到 [API-REVIEW.md](API-REVIEW.md) 稳定 API 清单。

- 通过 `LogicDeletes.deleteById`、`deleteAllById`、`deleteAll` 与 `JpaPlusSpecExecutor` 的删除方法触发，按 `mappedBy` 定位子实体关联字段并逐层递归
- 循环引用与重复主键通过已访问集合去重，级联查询只选取未删除的子记录，已删除子记录不会重复更新或重复向下级联
- 首次扫描即校验级联声明：子实体必须标注 `@LogicDelete`，缺少关联注解、`mappedBy`、关联字段或无法解析子实体类型时抛出 `IllegalArgumentException`
- 级联使用 JPQL 更新，不触发实体生命周期回调，不追加租户与数据权限条件；返回的受影响行数只统计当前实体
- 恢复操作不会自动恢复被级联删除的子记录，需要时对子实体单独调用 `restoreById` / `restoreAllById`；物理删除不受影响
- 示例工程新增 `/feature/cascade` 接口演示目录与文件的级联逻辑删除，并补充 H2 集成测试

### 修复

#### 补充 Tomcat 核心与 WebSocket 制品的版本覆盖

0.8.1 仅覆盖了 `tomcat-embed-el`，由于 `spring-boot-dependencies` 以 import 方式引入，其内部 `tomcat.version` 占位符不会读取本 POM 的属性，导致 Web 应用实际解析到受漏洞影响的 `tomcat-embed-core` / `tomcat-embed-websocket` 10.1.55。现已显式声明这两个制品的 `dependencyManagement` 覆盖，统一解析到 10.1.63。

#### 新增 OSV-Scanner 依赖漏洞扫描工作流

新增 `.github/workflows/dependency-scan.yml`，在 `pom.xml` 变更、PR 及每周定时任务中扫描全部依赖传递链；Spring Framework 6.2.x 无开源修复版本的 3 个公告记录在 `osv-scanner.toml` 中，标注原因与复查日期。

### 文档

- 全部主源码公开类型补充 `@since` 标注，按该类型首次发布的版本填写；`VoConverter`、`QueryCriterion` 由于 0.9.0 才启用新名称，记为 `0.9.0`
- 新增 [MIGRATION.md](MIGRATION.md)，汇总 0.8.x → 0.9.0 迁移步骤；补充 1.0 弃用与移除政策
- 新增基准回归门槛工作流，`FilterChainBenchmark` 超出阈值时 CI 失败

## 0.8.1 (2026-12-11)

0.8.1 是安全补丁版本：只升级依赖版本，不新增能力，也不改变任何公开 API、模块结构与 Maven 坐标。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.8.1</version>
</dependency>
```

### 安全修复

| 组件 | 0.8.0 | 0.8.1 | 修复内容 |
| --- | --- | --- | --- |
| Spring Boot | 3.4.13 | 3.5.16 | 修复 Actuator 认证绕过、临时目录接管、计时侧信道等安全公告 |
| Spring Framework | 6.2.15 | 6.2.19 | 修复 SpEL 任意方法调用与无界缓存 DoS、`UriComponentsBuilder` SSRF、`AntPathMatcher` DoS |
| Spring Data Commons | 3.4.13 | 3.5.13 | 修复 `Sort` 解析栈溢出、投影绑定内存耗尽、属性路径缓存无界增长 |
| Jackson | 2.18.5 | 2.21.9 | 修复 `PolymorphicTypeValidator` 绕过、`InetAddress` 反序列化 DNS 解析（SSRF）、数字解析 ReDoS 与 DoS |
| Logback | 1.5.22 | 1.5.34 | 修复反序列化对象注入 |
| Log4j API | 2.24.3 | 2.26.1 | 修复 `MapMessage` JSON 序列化对非有限浮点数编码不当 |
| Tomcat Embed EL | 10.1.50 | 10.1.63 | 覆盖影响 10.1.61 及以下版本的 Tomcat 安全公告 |
| Micrometer | 1.14.14 | 1.15.12 | 修复 HTTP 服务端指标 DoS |
| AssertJ | 3.26.3 | 3.27.7 | 修复 `isXmlEqualTo` 的 XXE |
| PostgreSQL JDBC | 42.7.8 | 42.7.15 | 修复 SCRAM 迭代次数导致的 CPU 耗尽与通道绑定静默降级 |
| Guava | 33.4.8-jre | 33.8.0-jre | 修复 `CompactHashMap` 等反序列化不可控内存分配 |
| commons-compress | 1.24.0 | 1.28.0 | 修复损坏归档解压 OOM 与无限循环 |
| commons-lang3 | 3.17.0 | 3.19.0 | 修复长输入下的不受控递归 |
| commons-codec | 1.18.0 | 1.23.0 | 修正 Blake3 密钥派生示例，避免连续 `doFinalize` 产生相同密钥 |

升级后基于依赖树的漏洞扫描结果由 40 项降至 1 项。

### 说明

- 仅升级依赖，模块结构、公开 API、配置项与默认行为不变，可直接替换 0.8.0；Java 17 基线不变。
- 仍无开源修复版本的公告：spring-web CVE-2026-59281（6.2.x 修复仅面向企业支持客户）、Spring Boot CVE-2026-59378（需 Jersey + Actuator + Spring Security 组合）、PostgreSQL JDBC CVE-2026-134841~134848（仅 test 作用域）；本项目均不满足触发条件。
- 下游应用最终解析到的 Spring / Jackson / Logback 版本由应用自身的 Spring Boot BOM 决定，建议同步升级到 3.5.15 及以上。

## 0.8.0 (2026-12-07)

0.8.0 是首个功能完整版本，整合 0.5–0.7 的能力，并补齐游标分页、流式分批与跨线程上下文传播，同时完成发布前的质量收尾。模块结构与 Maven 坐标保持不变。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.8.0</version>
</dependency>
```

### 版本亮点

- **翻页更稳定**：新增游标（keyset）分页，深分页不再随 offset 增大而变慢。
- **导出更省内存**：执行器新增 `forEachBatch`，按批消费流式结果并及时清理一级缓存。
- **异步上下文一致**：`JpaPlusContextTaskDecorator` 把作用域与过滤开关传播到异步任务。
- **发布就绪**：兼容性矩阵、API 审查、覆盖率门槛、性能基线与 FAQ 全部落地。

### 新增能力

#### 1. 游标分页

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 游标参数 | `KeysetPageParams`、`KeysetCursor` | 单键或复合键定位，必须提供非空排序键 |
| 游标结果 | `KeysetPage` | 返回当前页数据与下一页游标 |
| 查询入口 | `JpaPlusSpecExecutor#keyset` | 自动追加主键 tiebreaker，禁止忽略大小写与空值排序列 |

#### 2. 流式分批

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 分批消费 | `JpaPlusSpecExecutor#forEachBatch`、`JpaPlusHqlExecutor#forEachBatch`、`JpaPlusSqlExecutor#forEachBatch` | 每批回调后 `flush` / `clear`，不隐式提交事务；异常或提前退出时关闭流 |

#### 3. 跨线程上下文传播

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 上下文快照 | `JpaPlusContext` | 作用域、数据权限与租户过滤跳过深度、数据源路由栈 |
| 任务装饰器 | `JpaPlusContextTaskDecorator` | 提交时捕获、结束时恢复，支持嵌套与异常退出 |
| 配置开关 | `neopen.jpa.context-propagation.enabled` | 默认开启；容器已有自定义 `TaskDecorator` 时不覆盖 |

### 质量与文档

- 覆盖率门槛接入 `verify`：core 行覆盖率不低于 70%，autoconfigure 不低于 72%。
- 兼容性验证：JDK 17 / 21 与 Spring Boot 3.2 / 3.3 / 3.4 / 3.5（Hibernate 6.4 / 6.5 / 6.6）下全量 `mvn verify` 通过，并由 `compatibility.yml` 在 CI 中按矩阵执行。
- 新增 MySQL 8.4 / PostgreSQL 16 方言集成用例（Testcontainers），覆盖过滤链、批量 upsert、流式分批与 JSON 字段。
- `spring-boot-jpa-plus-starter` 保持 `jar` 打包，模块本身不含代码、仅聚合依赖，确保可直接作为普通依赖引入。
- Javadoc 开启严格模式（`doclint=all`、告警即失败），五个发布模块零告警。
- `neopen.jpa.datasource.*` 逻辑名称补齐空白校验。
- 新增 `MetricsOverheadBenchmark`，中英文性能文档补充指标与日志开销数据。
- 新增中英文 FAQ，覆盖过滤链顺序、事务边界、跳过过滤、异步传播与流式关闭。
- 新增公开类型已登记 `API-REVIEW.md`。

### 兼容性

- 不引入破坏性变更；`stream(...)` 的返回类型与语义保持不变。
- 指标、上下文传播均可通过配置关闭，关闭时不注册任何 Bean。
- 0.5.0–0.7.0 已发布的能力保持不变，0.8.0 在此基础上新增游标分页、流式分批与上下文传播。

------

## 0.7.0 (2026-12-07)

0.7.0 在 0.6.0 的数据隔离与可观测能力上继续补齐**过滤控制、查询效率与运维可观测性**，模块结构与 Maven 坐标保持不变。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.7.0</version>
</dependency>
```

### 版本亮点

- **过滤可控**：`@IgnoreTenant` / `@IgnoreDataScope` 与代码级跳过，支持嵌套恢复与异常安全。
- **规则更灵活**：`DataRule` 支持 `OR` 组合与 `dept.parentId` 形式的关联路径。
- **大数据量更省内存**：Specification、HQL、原生 SQL 执行器新增流式查询。
- **写入更快**：`upsertAll` 一次性查询全部业务键，并可自动开启 Hibernate JDBC 批量。
- **可观测性**：Micrometer 统计数据源路由次数与慢 SQL 次数。
- **审计不阻塞**：`AsyncAuditLogPublisher` 有界队列 + 丢弃策略。

### 新增能力

#### 1. 过滤跳过

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 方法级跳过 | `@IgnoreTenant`、`@IgnoreDataScope` | 方法或类级别生效，嵌套调用按层恢复 |
| 代码跳过 | `Tenants#ignore` / `restore` / `runIgnored` / `callIgnored`、`DataScopes` 同名方法 | 无注解场景在线程内临时跳过 |

#### 2. 数据权限增强

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| `OR` 组合 | `DataRule.or(...)`、`DataRule.Logic` | 规则按声明顺序从左到右组合，默认 `AND` |
| 关联路径 | `DataRule.of("dept.parentId", ...)` | 字段名支持 `a.b` 逐级关联 |

#### 3. 查询与批量

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 流式查询 | `JpaPlusSpecExecutor#stream`、`JpaPlusHqlExecutor#stream`、`JpaPlusSqlExecutor#stream` | 基于 `getResultStream`，事务内消费 |
| upsert 优化 | `BatchOperation#upsertAll` | 一次查询全部业务键，每批 `flush`，结束后统一 `clear` |
| JDBC 批量 | `JdbcBatchHibernateCustomizer`、`neopen.jpa.jdbc-batch.*` | 写入 `hibernate.jdbc.batch_size`、`order_inserts`、`order_updates` |

#### 4. 可观测性与审计

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 指标监控 | `JpaPlusMetrics`、`neopen.jpa.metrics.*` | 数据源路由次数与慢 SQL 次数（Micrometer `Counter`） |
| 异步审计 | `AsyncAuditLogPublisher` | 有界队列、满时丢弃并告警、关闭时排空 |

### 新增配置项

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `neopen.jpa.jdbc-batch.enabled` | `false` | 是否写入 Hibernate JDBC 批量参数 |
| `neopen.jpa.jdbc-batch.batch-size` | `50` | 对应 `hibernate.jdbc.batch_size` |
| `neopen.jpa.jdbc-batch.order-inserts` | `true` | 对应 `hibernate.order_inserts` |
| `neopen.jpa.jdbc-batch.order-updates` | `true` | 对应 `hibernate.order_updates` |
| `neopen.jpa.metrics.enabled` | `false` | 是否注册指标采集 |
| `neopen.jpa.metrics.slow-threshold-ms` | `1000` | 慢 SQL 判定阈值 |

指标仅在引入 `micrometer-core` 且开启后生效，未引入时自动配置不加载。

### 兼容性

- 过滤跳过默认不生效，未使用注解或跳过方法的项目行为不变。
- `DataRule` 改为 `record(field, values, logic)`，原有两参构造器与 `DataRule.of(...)` 保持兼容，默认 `AND`。
- `upsertAll` 不再在每个批次后 `clear()`，传入实体在方法返回后均为游离状态。
- 版本号调整为 `0.7.0`，模块结构与 Maven 坐标保持不变。

### 已知限制

- 租户与数据权限跳过只影响 Specification / Criteria 过滤链，HQL、原生 SQL 仍需显式处理条件。
- `DataRule` 的 `AND` / `OR` 按规则声明顺序从左到右累积，不支持括号分组；复杂条件请使用 `Specification`。
- 关联路径必须与实体映射一致，执行器不会自动 `fetch` 关联实体。
- 流式查询必须在事务内消费并关闭流；`upsertAll` 会一次性查询全部业务键，超大批量建议自行分片调用。
- 异步审计队列满时丢弃新记录，不提供持久化重试；指标仅包含路由与慢 SQL 计数，不提供耗时分布。

### 文档与验证

- 新增过滤跳过、流式查询、JDBC 批量、指标监控、异步审计文档及中英文配置/API 索引。
- 新增通用 PostgreSQL JSONB 映射示例，不包含专用 JSON 类型或查询 API。
- 主工程 360 个测试全部通过，示例工程 47 个测试全部通过。
- MySQL 8.4、PostgreSQL 16、H2 各方言 4 个场景全部通过。
- 已验证 JDK 17/21，以及 Spring Boot 3.2.12、3.3.5、3.4.13、3.5.0。

------

## 0.6.0 (2026-12-06)

0.6.0 聚焦**数据隔离、变更可追溯与多库部署**，在保持模块结构与 Maven 坐标不变的前提下新增多项企业级能力。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.6.0</version>
</dependency>
```

### 版本亮点

- **数据隔离开箱可用**：`@TenantId` 写入自动填充、查询自动过滤，支持作用域固定租户。
- **行级数据权限**：`DataPermissionProvider` + `DataRule` 统一转换为 `字段 IN (...)` 条件。
- **变更可追溯**：`@Audited` + `AuditLogPublisher` 输出字段级前后快照。
- **多库部署**：`@DataSource` 注解与 `DataSourceContext` 支持读写分离与按业务选库。
- **逻辑删除可恢复**：新增主键批量恢复。
- **自然键批量 upsert**：无需主键即可按业务键新增或更新。

### 新增能力

#### 1. 多租户

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 租户字段 | `@TenantId` | 支持 `String`、`Long`、`Integer`、`UUID` |
| 写入填充 | `TenantListener` | `@PrePersist` / `@PreUpdate` 自动写入当前租户 |
| 查询过滤 | `Tenants#filter`、`JpaPlusSpecExecutor` | 在逻辑删除之后自动追加租户条件 |
| 租户来源 | `TenantProvider`、`neopen.jpa.scopes.<name>.tenant` | 全局提供者与作用域固定租户 |

#### 2. 行级数据权限

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 权限规则 | `DataRule`、`DataPermissionProvider` | 规则转换为 `字段 IN (...)` |
| 查询过滤 | `DataScopes#filter`、`JpaPlusSpecExecutor` | 在租户条件之后追加，三层条件按 `AND` 合并 |
| 作用域隔离 | `DataScopes#setProvider`、`DataScopes#setEnabled` | 按线程作用域启用或替换规则 |

#### 3. 变更历史

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 记录开关 | `@Audited`、`AuditTrailListener` | 生命周期回调采集快照 |
| 变更模型 | `AuditEntry`、`AuditChange`、`AuditAction` | `CREATE`、`UPDATE`、`DELETE` 三类记录 |
| 发布 | `AuditLogPublisher`、`AuditTrails` | 全局与作用域发布者，异常仅记录日志 |
| 操作人 | `Audits#currentAuditor` | 与审计字段共用 `AuditorProvider` |

#### 4. 动态数据源

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 路由数据源 | `JpaPlusRoutingDataSource`、`neopen.jpa.datasource.*` | 按逻辑名称解析数据源 Bean，接管默认数据源 |
| 注解切换 | `@DataSource` | 方法或类级别选择目标，支持 `readOnly` 读写分离 |
| 手动切换 | `DataSourceContext` | 线程上下文栈，支持嵌套恢复 |

#### 5. 逻辑删除与批量增强

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 逻辑删除恢复 | `LogicDeletes#restoreById`、`restoreAllById`、`restoreAll` | 主键批量恢复或清除托管实体标记 |
| 批量 upsert | `BatchOperation#upsertAll`、`UpsertResult` | 按业务键分批查询，存在更新、不存在新增 |

### 新增配置项

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `neopen.jpa.tenant.enabled` | `true` | 多租户过滤总开关 |
| `neopen.jpa.data-scope.enabled` | `true` | 行级数据权限总开关 |
| `neopen.jpa.audit.trail-enabled` | `true` | 变更历史总开关 |
| `neopen.jpa.datasource.enabled` | `false` | 动态数据源开关 |
| `neopen.jpa.datasource.primary` | `primary` | 默认数据源逻辑名称 |
| `neopen.jpa.datasource.read-target` | `read` | 只读目标名称 |
| `neopen.jpa.datasource.write-target` | `write` | 写入目标名称 |
| `neopen.jpa.datasource.targets` | 空 | 逻辑名称到 Bean 名称的映射 |
| `neopen.jpa.scopes.<name>.tenant-enabled` | 空 | 作用域租户开关 |
| `neopen.jpa.scopes.<name>.tenant` | 空 | 作用域固定租户 |
| `neopen.jpa.scopes.<name>.trail-enabled` | 空 | 作用域变更历史开关 |

### 兼容性

- 未使用新注解与提供者的项目行为不变。
- 动态数据源仅在 `enabled=true` 且容器中没有 `DataSource` 时生效。
- 版本号调整为 `0.6.0`，模块结构与 Maven 坐标保持不变。

### 已知限制

- 多租户与行级数据权限只覆盖 JPA Criteria 查询，`HqlWrapper`、`SqlWrapper` 与原生 SQL 需要显式追加条件。
- 数据权限规则只支持「字段 IN 集合」，不支持嵌套关联路径与子查询。
- 变更历史依赖实体生命周期回调，批量 JPQL 更新/删除不产生记录，`merge` 的游离实体没有修改前快照。
- 动态数据源只负责选择连接，不自动配置事务管理器；启用后 `spring.datasource.*` 不再生效。
- 逻辑删除恢复不校验数据是否已处于删除状态，重复调用返回受影响行数。
- 批量 upsert 依赖业务唯一键查询，键字段需要数据库唯一约束兜底并发写入。

### 文档与示例

- 新增多租户、行级数据权限、变更历史、动态数据源四篇文档，中英文同步。
- 示例工程新增 `/feature/documents` 接口，覆盖租户隔离、部门权限、变更历史、逻辑删除恢复与批量 upsert。

### 验证情况

- 主工程 6 个模块在 JDK 17 与 JDK 21 下 `mvn verify` 均通过，核心、转换、自动配置与扩展模块共 306 个单元测试全部通过，源码包与 Javadoc 包正常生成。
- 示例工程 41 个用例通过，覆盖 JPA / HQL / 原生 SQL 三套实现与 0.6 新能力示例。
- 文档站中英文构建通过。

------

## 0.5.0 (2026-12-05)

0.5.0 是一次较大的能力扩充，围绕**数据安全、查询表达力、多数据源治理与可观测性**补齐了多项长期需求，同时保持模块结构与 Maven 坐标不变。

### 依赖坐标

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-starter</artifactId>
    <version>0.5.0</version>
</dependency>
```

扩展组件按需单独引入：

```xml
<dependency>
    <groupId>io.github.neopen</groupId>
    <artifactId>spring-boot-jpa-plus-extension</artifactId>
    <version>0.5.0</version>
</dependency>
```

### 版本亮点

- **字段加密可上线**：支持多密钥轮换、确定性加密（可等值查询）与按数据源隔离密钥。
- **查询构建器补全**：HQL / SQL 支持 `select`、`group by`、`having`、参数化 `exists` 与 `union`。
- **多数据源开关隔离**：逻辑删除、审计、加密与批量大小可按线程作用域独立配置。
- **数据脱敏双栈支持**：fastjson2 之外新增 Jackson 序列化脱敏。
- **可观测性**：新增慢 SQL 日志与 `AuditorProvider` 操作人 SPI。

### 新增能力

#### 1. 数据安全

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 字段加密 | `@EncryptedField`、`EncryptedFieldConverter` | AES/GCM/NoPadding，随机 12 字节 IV，密文 `Base64(IV + 密文 + 认证标签)` |
| 密钥轮换 | `EncryptedFields#setKeys`、`neopen.jpa.encryption.keys` | 新数据带密钥编号前缀，历史密文自动回退解密 |
| 确定性加密 | `DeterministicEncryptedFieldConverter`、`EncryptedFields#encryptDeterministic` | 相同明文密文一致，可按密文等值查询 |
| 数据脱敏 | `@Desensitize`、`Desensitizes`、`DesensitizeValueFilter`、`DesensitizeModule` | 姓名、手机号、身份证、银行卡、邮箱、地址、密码；支持 fastjson2 与 Jackson |
| 枚举持久化值 | `@EnumValue`、`EnumValues`、`EnumValueConverter` | 枚举以显式业务值入库，支持常量注解与无参方法两种声明 |

配置示例：

```yaml
neopen:
  jpa:
    encryption:
      enabled: true
      keys:
        v1: old-secret
        v2: new-secret
      active-key-id: v2
```

> 注意：JPQL / Criteria 查询会再次应用字段转换器，传入密文会被二次加密。Spring Data 派生查询请直接传明文，或改用原生 SQL 比较密文列。

#### 2. 审计与数据治理

- **审计字段**：`@CreatedAt` / `@UpdatedAt` / `@CreatedBy` / `@UpdatedBy` 由实体监听器自动维护。
- **操作人 SPI**：新增 `AuditorProvider`，容器注册该 Bean 后优先级高于 `neopen.jpa.audit.auditor`。
- **逻辑删除写侧**：`LogicDeletes.deleteById` / `deleteAllById` / `deleteAll` 补齐更新与删除能力。
- **多数据源作用域**：新增 `JpaPlusScope`，按线程绑定作用域，隔离逻辑删除、审计、加密与批量大小开关。

```java
JpaPlusScope.run("archive-view", () -> {
    // 该作用域关闭了逻辑删除过滤，其它线程不受影响
    archiveRepository.findAll(spec);
});
```

```yaml
neopen:
  jpa:
    scopes:
      archive-view:
        logic-delete-enabled: false
        audit-enabled: false
        encryption-key: secondary-secret
```

#### 3. 查询能力

| 能力 | 入口 | 说明 |
| --- | --- | --- |
| 分组查询 | `HqlWrapper#select/groupBy/having`、`SqlWrapper#having` | 聚合列、分组与分组过滤；SQL 统计按子查询包装 |
| union 合并 | `SqlWrapper#union/unionAll` | 合并结构一致的多段查询，参数统一重编号 |
| 参数化子查询 | `HqlWrapper#exists(subQuery, params)`、`SqlWrapper#exists(subQuery, params)` | 子查询命名参数自动重命名并绑定 |
| 原生片段与映射 | `raw`、`exists`、`notExists`、`alias` | 静态片段与查询参数名映射 |
| 请求分页 | `PageParams` | 校验页码、每页上限（默认 500）与排序字段后转 `Pageable` |
| 存在性判断 | `JpaPlusSpecExecutor#exists` | 基于计数判断，不加载实体 |
| DTO 投影 | `ResultMapper`、`queryForDtoList/Page/Object` | 按别名匹配 DTO 字段，忽略大小写与下划线 |
| 参数转实体 | `ParamMapper`、`@ParamField`、`@ParamIgnore` | 仅覆盖非空字段，支持新增与局部更新 |

#### 4. 性能与可靠性

- **乐观锁重试**：`@RetryOnOptimisticLock`，最高优先级执行，每次重试开启新事务。
- **慢方法日志**：`@SlowLog`，超过阈值输出 WARN。
- **慢 SQL 日志**：`neopen.jpa.slow-sql.enabled` / `threshold-ms`，基于 Hibernate 内置阈值，无额外计时开销。
- **批量增强**：`BatchOperation` 支持批量保存、更新、删除与分段回调。

#### 5. 基础组件

- **树构建**：`TreeUtils`，检测重复 ID、自引用与环。
- **雪花 ID**：`SnowflakeIdGenerator`，41 + 5 + 5 + 12 位结构，时钟回拨快速失败。

### 兼容性

| 项 | 0.4.0 | 0.5.0 |
| --- | --- | --- |
| JDK | 17+ | 17+ |
| Spring Boot | 3.x | 3.x（构建验证 3.4.13） |
| Hibernate | 6.x | 6.x |
| 持久化 API | `jakarta.persistence` | `jakarta.persistence` |
| Maven | 3.x | 3.x |
| 模块结构 | core / convert / autoconfigure / starter / extension | 不变 |
| Maven 坐标 | `io.github.neopen:*` | 不变 |

### 升级指南

1. **升级依赖版本**：将 starter 与 extension 版本改为 `0.5.0`。
2. **移除 `BaseVo` 继承**：0.5.0 移除了视图对象的基类约束，原先继承 `BaseVo` 的 VO 需去掉该父类。
3. **配置加密密钥**：使用 `@EncryptedField` 时必须配置 `neopen.jpa.encryption.key`（或 `keys`），否则读写会抛 `JpaPlusException`，避免明文入库。
4. **按需开启慢 SQL**：`neopen.jpa.slow-sql.enabled` 默认关闭，开启后把 `org.hibernate.SQL_SLOW` 日志级别设为 `WARN`。
5. **多数据源按需配置**：`neopen.jpa.scopes.<name>` 未配置时沿用全局设置，升级本身不会改变现有行为。
6. **Jackson 脱敏可选**：扩展模块把 `jackson-databind` 作为可选依赖，未引入 Jackson 时不会注册 `DesensitizeModule`。

### 破坏性变更

- 移除 `BaseVo` 基类约束，视图对象可以是任意 POJO。
- 未配置加密密钥时，加密字段读写会抛出异常（此前无此约束）。
- `SqlWrapper` 的统计语句统一按子查询包装，包含 `group by`、`having` 或聚合列时都能正确计数。

### 已知限制

- 字段加密只适用于字符串字段，数值与日期需先转为字符串。
- 确定性加密会泄露明文相等关系与出现频率，只建议用于必须等值检索的字段。
- `union` 不支持嵌套，子查询自身不能包含 `order by`，排序需写在外层。
- `JpaPlusScope` 为线程绑定，不自动跟随数据源路由，需要在路由切面或任务入口显式绑定。
- 慢 SQL 日志只输出 SQL 原文，不包含绑定参数。
- `@RateLimit` 基于本地 Guava `RateLimiter`，多实例部署需改用分布式限流。

### 文档与示例

- 文档站：<https://jpa.helpenx.com>
- 版本发布页：<https://jpa.helpenx.com/version>
- 示例工程：`examples/spring-boot-jpa-plus-demo`
  - `/feature/page`：`PageParams` 分页
  - `/feature/union`：union 合并查询
  - `/feature/scope`：数据源作用域
  - `/feature/secret`：加密字段写入与确定性查询
  - `AuditConfiguration`：`AuditorProvider` 接入请求上下文

示例模块测试按 `@Tag` 分为三条路线：

```bash
cd examples/spring-boot-jpa-plus-demo

mvn test                       # 全部
mvn test -Punit-test           # 纯单元测试
mvn test -Pintegration-test    # Spring + H2 集成测试
mvn test -Papi-test            # MockMvc 接口测试
```

### 验证情况

- 核心模块、自动配置与扩展模块单元测试全部通过。
- 示例工程 36 个用例通过，覆盖 JPA / HQL / 原生 SQL 三套实现与新能力示例。
- 文档站中英文构建通过。

### 反馈

- 问题反馈：<https://github.com/neopen/spring-boot-jpa-plus/issues>
- 功能建议与 PR 欢迎提交。
