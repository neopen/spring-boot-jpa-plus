# 1.0.0 发布前检查清单

发布方式：在 `main` 的发布定稿提交上打 `v1.0.0` 标签，由 `.github/workflows/publish-maven.yml` 完成版本替换（`1.0.0-SNAPSHOT` → `1.0.0`）、测试、Central 与 GitHub Packages 发布。

发布前置条件：`ROADMAP.md`「1.0 进入条件」全部满足，特别是 0.9.0 需经过一个完整使用周期且无必须破坏性修改的反馈（R1）。

## 一、版本与坐标

- [x] 发布提交中根 `pom.xml`、6 个发布子模块与 benchmarks / demo 版本统一为 `1.0.0`；发布完成后 `main` 切换为 `1.1.0-SNAPSHOT`
- [x] 标签为 `v1.0.0`（2026-12-31 创建并推送至 `origin`，触发发布流水线）
- [x] `CHANGELOG.md` 的「未发布（1.0.0-SNAPSHOT）」段落改为「1.0.0 (2026-12-31)」，依赖坐标更新为 `1.0.0`
- [x] `MIGRATION.md` 覆盖 0.9.0 → 1.0.0 的变更（`Json` → `ApiResult`、`JsonPage*` → `ApiPage*`、移除单参 `convert(List)`、列表 `count` 改为 `null`、自动配置 Bean 名变更）
- [x] README（中英文）版本说明更新为 `1.0.0`
- [x] 官网版本页（jpa-website 仓库 `version.md` / `en/version.md`）切换为「1.0.0 已发布」并同步日期，新增 0.9 → 1.0 中英文迁移指南
- [x] 无遗留的 `0.8.1` / `0.9.0-SNAPSHOT` 引用（CHANGELOG 历史段落除外）

## 二、构建与测试

- [x] 根工程 `mvn clean verify -Dgpg.skip=true` 全绿（JDK 21.0.2 本地）：含 SpotBugs 高优先级零告警、JaCoCo 行覆盖率 core 74.04%（门槛 ≥ 73%）/ autoconfigure 81.57%（门槛 ≥ 80%）、Javadoc 严格模式零告警
- [x] 测试数量与基线一致：主工程 456 个（core 340 / convert 24 / autoconfigure 55 / extension 37）；MySQL 8.4 / PostgreSQL 16 方言用例 10 个在 Docker 环境单独执行通过（受限环境下完整构建会自动跳过这 10 个方言用例），示例工程 59 个
- [x] 示例工程全量 `mvn test` 通过；1.0 相关示例（`/feature/cascade`、`/feature/documents`、`ApiResult` / `ApiPageConverter` 响应、非法分页参数 400 响应）有接口测试覆盖
- [x] `mvn -B -ntp verify -Pcentral -Dgpg.skip=true` 能生成 sources / javadoc 制品并通过许可证检查（2026-12-31 本地验证通过：core / convert / autoconfigure / extension 均产出 sources 与 javadoc，starter 产出 sources；第三方许可证聚合与源文件头检查通过）

## 三、制品与 POM 元数据

- [x] 发布模块均产出 `-sources.jar`，含代码模块同时产出 `-javadoc.jar`（starter 仅聚合依赖，无 javadoc）
- [x] 根 POM 含 `name`、`description`、`url`、`licenses`、`developers`、`scm`
- [x] `scm.developerConnection` 为合法格式：`scm:git:ssh://git@github.com/neopen/spring-boot-jpa-plus.git`
- [x] 无 SNAPSHOT 依赖（本项目与三方依赖均为正式版本）
- [x] `micrometer-core` 保持 `optional`，未引入时自动配置不加载
- [x] `examples/spring-boot-jpa-plus-demo` 与 `spring-boot-jpa-plus-benchmarks` 不参与发布：`maven.deploy.skip` + `skipPublishing` 已配置
- [x] `starter` 仅聚合 `core`、`convert`、`autoconfigure`，不传递 `extension`
- [x] 1.0 公开 API 冻结核对完成：`core` / `convert` / `autoconfigure` 与 0.9.0 无差异，`starter` 无类文件，`extension` 差异仅限已登记更名与单参 `convert(List)` 移除（记录见 `API-REVIEW.md`）
- [x] `extension.response` 新名称 `ApiResult`、`ApiPageConverter`、`ApiPageResponseFactory`、`DefaultApiPageResponseFactory` 已登记到 `API-REVIEW.md`（`extension` 为可选模块，不纳入冻结基线）

## 四、签名与凭证

- [x] GitHub Secrets 存在：`GPG_PRIVATE_KEY`、`GPG_PASSPHRASE`（2026-12-31 `gh secret list` 确认）
- [x] GitHub Secrets 存在：`CENTRAL_USERNAME`、`CENTRAL_PASSWORD`（2026-12-31 `gh secret list` 确认）
- [x] 私钥未过期，公钥已上传至公钥服务器（本地密钥 `B0A3A95F7AE1A43E` 无到期时间；0.9.0 已通过同一发布流水线签名发布）
- [ ] 发布签名以 CI 为准（本机 gpg pinentry 不可用，不作为发布环境）
- [x] `autoPublish=true`、`waitUntil=published` 的发布策略已确认（根 POM `central` profile）

## 五、文档与迁移

- [x] `MIGRATION.md` 已覆盖 0.9.0 → 1.0.0 迁移步骤
- [x] `API-REVIEW.md` 已写入 1.0 冻结基线、弃用与移除政策，以及 0.9.0 → 1.0.0-SNAPSHOT 公开 API 差异核对结论
- [x] 官网 1.0 变更（`ApiResult` / `ApiPage*`、列表 `count` 语义、版本状态）已同步并通过 `npm run build`
- [x] README（中英文）版本说明更新为 `1.0.0`
- [x] 官网文档（jpa-website 仓库）同步 1.0.0：版本页、0.9 → 1.0 迁移指南入口、API 索引与示例，并执行 `npm run build` 通过

## 六、兼容性验证

- [x] JDK 17 / 21 × Spring Boot 3.2–3.5 矩阵 CI 通过（2026-12-31 推送后 `Compatibility` 5 组组合全部通过）
- [x] H2 覆盖主流程，MySQL / PostgreSQL 方言用例在 Docker 环境真实执行通过
- [x] OSV-Scanner 依赖漏洞扫描通过（2026-12-31 更新 `osv-scanner.toml`，记录 4 个 Spring Boot 3.5.16 / Spring Framework 6.2.19 尚无 3.x 开源修复版本的公告；推送后 `Dependency Scan` 复扫通过）
- [x] `FilterChainBenchmark` 基准回归门槛通过（最近一次定时任务 2026-12-28 成功）
- [x] `CodeQL` 通过（2026-12-31 推送后扫描通过）

### 验证记录（2026-12-31）

| 检查 | 结果 |
| --- | --- |
| `mvn clean verify -Dgpg.skip=true`（JDK 21.0.2 本地） | 全绿，主工程 456 个测试（core 340 / convert 24 / autoconfigure 55 / extension 37；其中方言用例 10 个因当前受限环境未连接 Docker 自动跳过）；覆盖率 core 74.04% / autoconfigure 81.57%；SpotBugs 0 告警；Javadoc 严格模式通过 |
| MySQL 8.4 / PostgreSQL 16 方言用例（Docker 环境） | 10 个用例全部通过（`MySqlDialectIntegrationTest` 5 + `PostgreSqlDialectIntegrationTest` 5） |
| 示例工程全量 `mvn test` | 全绿，59 个测试 |
| `mvn verify -Pcentral -Dgpg.skip=true`（跳过测试） | 全绿，sources / javadoc 制品生成正常，许可证聚合与源文件头检查通过 |
| `v1.0.0` 发布流水线（`Publish Maven Packages`） | 全绿 14m04s：测试、Central、GitHub Packages、GitHub Release 全部成功 |
| Maven Central 1.0.0 制品 | 父 POM、starter POM / jar、core / convert / autoconfigure / extension 的 sources 与 javadoc 可解析 |
| `starter:1.0.0` 空项目启动冒烟 | 通过，自动配置 Bean 与 JPA / H2 初始化正常 |
| 官网部署（`Deploy Docs`） | 成功，1.0.0 版本文档与 0.9 → 1.0 迁移指南已上线 |
| 公开 API 差异核对（0.9.0 vs 1.0.0-SNAPSHOT） | `core` / `convert` / `autoconfigure` 无差异，`extension` 仅已登记变更 |
| 0.9.0 空项目引入 starter 启动冒烟 | 通过（依赖解析自 Maven Central，自动配置生效） |

## 七、发布后验证

- [x] Central 可解析 `io.github.neopen:spring-boot-jpa-plus-starter:1.0.0`（2026-12-31 核验：父 POM、starter POM / jar、core / convert / autoconfigure / extension 的 sources 与 javadoc 均返回 200）
- [x] 新建空 Spring Boot 项目引入 `starter:1.0.0`，启动无报错、自动配置生效（2026-12-31：`SmokeApplicationTests` 通过，JPA 与 H2 正常初始化，自动配置 Bean 注册正常）
- [x] GitHub Packages 同步可拉取（2026-12-31 发布流水线 `Publish to GitHub Packages` 步骤成功；认证拉取以 token 为准）
- [x] GitHub Release 已生成并附带发布说明（`v1.0.0`，2026-12-31 发布）
- [x] 官网版本页、README 与 Maven Central 版本一致；`main` 下一版本切换为 `1.1.0-SNAPSHOT`，启用 1.x 语义化版本承诺

## 八、回滚预案

- [ ] Central 已发布版本不可删除，缺陷通过 `1.0.1` 补丁版本修复
- [ ] 发布前保留 `v1.0.0` 标签与本地构建产物
- [ ] 若发布中断，先在 Sonatype 后台检查 staging 状态再重试，避免重复部署
