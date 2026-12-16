# 升级迁移说明

记录各版本之间需要人工修改代码的变更。未列出的 API 与配置项无行为变化，无需处理。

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
