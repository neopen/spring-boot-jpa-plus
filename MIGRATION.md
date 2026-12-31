# 升级迁移说明

记录各版本之间需要人工修改代码的变更。未列出的 API 与配置项无行为变化，无需处理。

## 0.9.0 → 1.0.0

适用于 `main` 分支的 `1.0.0-SNAPSHOT` 与后续 `1.0.0` 正式版；`0.9.0` 仍为当前稳定版。完整变更见 [CHANGELOG.md](CHANGELOG.md)。

### `extension.response` 响应类型替换为 `ApiResult` / `ApiPage*`

`Json` 名称过于通用，1.0.0 起更名为 `ApiResult`，不保留兼容别名；静态工厂方法同步统一为 `ok` / `fail` 风格。分页响应系列同步去掉 `JsonPage` 前缀。仅直接使用 `extension` 模块统一响应对象的代码需要修改。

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

```java
// 0.9.0
import io.github.neopen.extension.response.Json;
import io.github.neopen.extension.response.JsonPageConverter;

public Json<List<OrderVo>> page(OrderQueryParam param) {
    return jsonPageConverter.convert(orderService.page(param));
}

public Json<List<OrderVo>> list(OrderQueryParam param) {
    return jsonPageConverter.convert(orderService.list(param)); // count 固定为 0
}

// 1.0.0
import io.github.neopen.extension.response.ApiResult;
import io.github.neopen.extension.response.ApiPageConverter;

public ApiResult<List<OrderVo>> page(OrderQueryParam param) {
    return apiPageConverter.convert(orderService.page(param));
}

public ApiResult<List<OrderVo>> list(OrderQueryParam param) {
    return ApiResult.okList(orderService.list(param)); // count 为 null
}
```

未引入 `spring-boot-jpa-plus-extension` 的项目无需修改。

### 升级步骤

1. 正式版发布后将依赖版本改为 `1.0.0`；`1.0.0-SNAPSHOT` 期间使用快照仓库或本地安装。
2. 全局替换 `io.github.neopen.extension.response.Json` 导入与类型引用为 `ApiResult`。
3. 将 `Json.getSuccs(...)` 改为 `ApiResult.okList(...)`，`getSucc(...)` 改为 `ApiResult.ok(...)`，`getError(...)` 改为 `ApiResult.fail(...)`，`getJson(boolean)` 改为 `ApiResult.of(boolean)`。
4. 将 `JsonPageConverter`、`JsonPageResponseFactory`、`DefaultJsonPageResponseFactory` 分别替换为 `ApiPageConverter`、`ApiPageResponseFactory`、`DefaultApiPageResponseFactory`。
5. 普通列表接口原本调用单参数 `convert(List)` 的，改为 `ApiResult.okList(list)`；分页接口继续使用 `ApiPageConverter#convert(Page)` 或 `convert(list, total)`。
6. 如有按名称注入 `jsonPageConverter` / `jsonPageResponseFactory` Bean，改为 `apiPageConverter` / `apiPageResponseFactory`。
7. 执行 `mvn test` 确认通过。

## 0.8.x → 0.9.0

0.9.0 仅有 3 处类型变更，均需修改代码；其余内容见 [CHANGELOG.md](CHANGELOG.md)。

### 1. `BaseVoCommom` 替换为 `VoConverter`

`BaseVoCommom` 拼写错误且方法名不贴语义，0.9.0 直接移除旧名，不保留兼容别名。

| 项 | 0.8.x | 0.9.0 |
| --- | --- | --- |
| 接口 | `io.github.neopen.convert.converter.BaseVoCommom<T, V>` | `io.github.neopen.convert.converter.VoConverter<T, V>` |
| 转换方法 | `setCommonVo(T entity)` | `convert(T entity)` |
| `BaseVoService#baseVo` 返回类型 | `BaseVoCommom<T, S>` | `VoConverter<T, S>` |

只调用 `BaseVoService#parseVo(...)` 的代码无需改动；直接引用接口或重写 `baseVo(...)` 的代码需要把导入、返回类型与转换方法名一并替换（内部 lambda 写法不变）。

```java
// 0.8.x
public <S extends OrderVo> BaseVoCommom<Order, S> baseVo(Order entity) { ... }
// 0.9.0
public <S extends OrderVo> VoConverter<Order, S> baseVo(Order entity) { ... }
```

### 2. `query.QueryCondition` 替换为 `QueryCriterion`

`io.github.neopen.core.persistence.query.QueryCondition` 与注解 `io.github.neopen.core.persistence.condition.QueryCondition` 同名冲突，值类重命名为 `QueryCriterion`，注解名不变。

| 项 | 0.8.x | 0.9.0 |
| --- | --- | --- |
| 值类 | `io.github.neopen.core.persistence.query.QueryCondition` | `io.github.neopen.core.persistence.query.QueryCriterion` |
| `QueryWrapper#getConditions()` 返回 | `List<QueryCondition>` | `List<QueryCriterion>` |

只使用 `QueryWrapper` 链式方法或 `@QueryCondition` 注解的代码无需改动；直接引用该值类的代码替换导入与类型名即可，方法签名保持不变。

### 3. 移除 `MyLruCache`

`io.github.neopen.extension.cache.MyLruCache` 与 `LRUCache` 功能重复且无内部使用，已移除。若直接使用了该类，替换为同包的 `LRUCache`。

### 4. 依赖版本覆盖

`tomcat-embed-core`、`tomcat-embed-el`、`tomcat-embed-websocket` 统一覆盖为 10.1.63，由本库 POM 的 `dependencyManagement` 生效；若下游应用自行覆盖了 Tomcat 版本，请确认不低于 10.1.63。无需修改代码。

### 升级步骤

1. 将依赖版本改为 `0.9.0`（下游应用的 Spring Boot 版本需为 3.2 及以上）。
2. 按上述 3 项替换对应类型与方法名，或以编译器报错提示为准逐个修正。
3. 执行 `mvn test`（或项目对应测试命令）确认通过。

## 通用规则

- 次版本只允许弃用、不允许移除；移除只发生在主版本。
- 弃用项会标注 `@Deprecated(forRemoval = true)`，并在 Javadoc 中给出替代方案，可先按提示替换后再升级。
- 每个版本的完整变更以 [CHANGELOG.md](CHANGELOG.md) 为准。
