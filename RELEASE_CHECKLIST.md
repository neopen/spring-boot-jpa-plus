# 0.9.0 发布前检查清单

发布方式：在 `main` 的发布定稿提交上打 `v0.9.0` 标签，由 `.github/workflows/publish-maven.yml` 完成版本替换、测试、Central 与 GitHub Packages 发布。

## 一、版本与坐标

- [x] 根 `pom.xml`、6 个发布子模块与 benchmarks / demo 版本均为 `0.9.0`
- [x] 标签为 `v0.9.0`（已核验标签存在；CI 会执行 `versions:set`，无需手改发布版本）
- [x] `CHANGELOG.md` 的 0.9.0 段落注明发布日期（2026-12-17），依赖坐标更新为 `0.9.0`
- [x] `MIGRATION.md` 覆盖 0.8.x → 0.9.0 的 3 处类型变更（`VoConverter`、`QueryCriterion`、移除 `MyLruCache`）
- [x] 官网版本页（jpa-website 仓库 `version.md` / `en/version.md`）更新为 `0.9.0`，与 README、ROADMAP 描述一致（2026-12-31 同步并补充 1.0.0-SNAPSHOT 说明）
- [x] 无遗留的 `0.8.1` / `0.9.0-SNAPSHOT` 引用（CHANGELOG 历史段落除外）

## 二、构建与测试

- [x] `mvn clean verify -Dgpg.skip=true` 全绿（含 SpotBugs 高优先级、JaCoCo 行覆盖率 core ≥ 70% / autoconfigure ≥ 72%、Javadoc 严格模式）
- [x] 测试数量与基线一致：主工程 446 个（core 340 / autoconfigure 55 / convert 24 / extension 27；无 Docker 时跳过 MySQL / PostgreSQL 10 个），示例工程 50 个
- [x] 示例工程可本地启动，0.9 新增能力（逻辑删除级联）可演示：`/feature/cascade` 与 `LogicDeleteCascadeIntegrationTest`
- [ ] `mvn -B -ntp verify -Pcentral -Dgpg.skip=true` 能生成 sources / javadoc 制品

## 三、制品与 POM 元数据

- [x] 发布模块均产出 `-sources.jar`，含代码模块同时产出 `-javadoc.jar`（starter 仅聚合依赖，无 javadoc）
- [x] 根 POM 含 `name`、`description`、`url`、`licenses`、`developers`、`scm`
- [x] `scm.developerConnection` 为合法格式：`scm:git:ssh://git@github.com/neopen/spring-boot-jpa-plus.git`
- [x] 无 SNAPSHOT 依赖（本项目与三方依赖均为正式版本）
- [x] `micrometer-core` 保持 `optional`，未引入时自动配置不加载
- [x] `examples/spring-boot-jpa-plus-demo` 与 `spring-boot-jpa-plus-benchmarks` 不参与发布：`maven.deploy.skip` + `skipPublishing` 已配置
- [x] 新增公开类型 `@LogicDeleteCascade` 已登记到 `API-REVIEW.md`（API-7）

## 四、签名与凭证

- [ ] GitHub Secrets 存在：`GPG_PRIVATE_KEY`、`GPG_PASSPHRASE`
- [ ] GitHub Secrets 存在：`CENTRAL_USERNAME`、`CENTRAL_PASSWORD`
- [ ] 私钥未过期，公钥已上传至公钥服务器
- [ ] 发布签名以 CI 为准（本机 gpg pinentry 不可用，不作为发布环境）
- [ ] `autoPublish=true`、`waitUntil=published` 的发布策略已确认

## 五、文档与迁移

- [x] `MIGRATION.md` 已覆盖 0.8.x → 0.9.0 迁移步骤
- [x] `API-REVIEW.md` 已写入 1.0 弃用与移除政策，全部主源码类型补齐 `@since`
- [x] README（中英文）版本说明已更新为 `0.9.0`
- [ ] 官网文档（jpa-website 仓库）同步 0.9.0：版本页、逻辑删除级联说明、API 索引、性能基线页
- [ ] 官网仓库 `npm run build` 通过，无死链

## 六、兼容性验证

- [x] JDK 17 / 21 × Spring Boot 3.2–3.5 矩阵 CI 通过（`Compatibility` 工作流）
- [x] H2 覆盖主流程，MySQL / PostgreSQL 方言用例在 CI 容器中真实执行通过
- [x] OSV-Scanner 依赖漏洞扫描通过（无未豁免高危）
- [x] `FilterChainBenchmark` 基准回归门槛通过

### 验证记录（2026-12-17）

| 检查 | 结果 |
| --- | --- |
| `mvn clean verify -Dgpg.skip=true`（JDK 21 本地） | 全绿，主工程 446 个测试（446 通过 / 10 跳过） |
| 示例工程全量 `mvn test` | 全绿，50 个测试 |
| `Compatibility`（JDK 17/21 × Spring Boot 3.2/3.3/3.4/3.5） | 通过 |
| `CodeQL` | 通过 |

## 七、发布后验证

- [x] Central 可解析 `io.github.neopen:spring-boot-jpa-plus-starter:0.9.0`（2026-12-31 核验：POM、5 个模块的 sources 与 javadoc 均返回 200；starter 无 javadoc 属预期）
- [x] 新建空 Spring Boot 项目引入 starter，启动无报错、自动配置生效（2026-12-31 核验：Spring Boot 3.5.16 + H2 + `starter:0.9.0`，依赖解析自 Maven Central；应用启动成功，自动注册 `JpaPlusProperties`、`JpaPlusRuntimeConfigurer`、`JpaPlusHqlExecutor`、`JpaPlusSqlExecutor`、`DateStrAspect` 与 `JpaPlusContextTaskDecorator`，`@SpringBootTest` 与可执行 jar 启动均通过）
- [ ] GitHub Packages 同步可拉取（需认证 token 核验，以发布流水线日志为准）
- [x] GitHub Release 已生成并附带发布说明（`v0.9.0`，2026-12-17）
- [x] 发布后决定 `main` 下一版本：已定为 `1.0.0-SNAPSHOT`，进入 1.0 冻结准备（见 ROADMAP 1.0 范围）

## 八、回滚预案

- [ ] Central 已发布版本不可删除，缺陷通过 `0.9.1` 补丁版本修复
- [ ] 发布前保留 `v0.9.0` 标签与本地构建产物
- [ ] 若发布中断，先在 Sonatype 后台检查 staging 状态再重试，避免重复部署
