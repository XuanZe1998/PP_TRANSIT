# Linknux 全站重构、系统优化及商业化升级任务清单与执行记录

> 更新时间：2026-12-02  
> 执行分支：`master`（遵循仓库 `AGENTS.md` 单主分支细粒度提交约定）  
> 技术栈基线：Spring Boot 3.5.14 / Java 17 / MyBatis-Plus 3.5.10.1 / Flyway V2–V44 / MySQL / Redis / Vue 3.5.43 / Vite 8.1.4 / Element Plus 2.6.0 / Playwright

## 状态图例
- **已完成并验证**：代码已提交/修改并通过自动化测试或编译验证
- **已完成但尚未验证**：代码已完成，待真实上游密钥或线上环境验证
- **部分完成**：核心部分已落地，仍有后续子项待继续迭代
- **尚未完成**：已纳入规划，尚未开始实施
- **存在外部阻塞**：依赖真实上游密钥、第三方支付凭证或生产授权

---

## P0 级任务（资金安全、权限与核心安全边界）

| 编号 | 模块 | 问题与目标 | 状态 | 验证证据 / 备注 |
| --- | --- | --- | --- | --- |
| P0-1 | 计费结算 (`TransitService`, `UniversalModelService`) | 修复上游调用成功后若 `settle()` 抛 402/429（实际用量超预占+余额/配额）导致 `.onErrorResume` 误触发 `release()` 全额退款的资金漏洞，改为 `markUnknown` 留待对账，同时保留空响应校验失败时正常退款 | 已完成并验证 | 新增 `TransitServiceTests.settlementFailureAfterUpstreamSuccessMarksUnknownInsteadOfRefundingReservation` 并全量通过 |
| P0-2 | 预占过期清理 (`GatewaySettlementService`) | 移除 `releaseExpiredReservations()` 外层 `@Transactional`，改用 `TransactionTemplate` 逐条独立事务释放，防止单条异常回滚整批过期预占 | 已完成并验证 | 通过 `GatewaySettlementServiceIntegrationTests` |
| P0-3 | SSRF 安全防护 (`ChannelUrlPolicy`, `WebClientConfig`) | 补齐 CGNAT (`100.64.0.0/10`)、IPv6 ULA (`fc00::/7`)、IPv4-mapped IPv6 (`::ffff:127.0.0.1`)、`0.0.0.0/8`、`192.0.0.0/24`、`198.18.0.0/15`、`240.0.0.0/4` 拦截，并在 Reactor Netty `HttpClient` 显式关闭 `.followRedirect(false)` 防止 302 跳转 SSRF | 已完成并验证 | 新增 `ChannelUrlPolicyTests` 多网段用例通过 |
| P0-4 | 凭据防泄露 (`ChannelHealthService`) | 持久化 `channels.last_error` 前自动脱敏 `Bearer`、`sk-*`、`AIza*` 及 URL 查询串中的 `key/api_key/token/secret` | 已完成并验证 | 新增 `ChannelHealthServiceTests.redactsSecretsBeforePersistingLastError` 通过 |
| P0-5 | `UniversalModelService` 币种与代理成本核对 | 统一 `UniversalModelService` 全部 5 条计费链路（`invoke`、`streamResponses`、`multipartInvoke`、`streamChat`、`streamProtocol`）的 USD → CNY 折算与 `logs` 币种/汇率快照，并向 `GatewaySettlementService.settle` 传入真实 CNY 成本供代理毛利分润 | 已完成并验证 | 新增 `UniversalModelServiceResponsesTests.paidResponsesConvertsUsdToCnyAndPassesCostToSettlement` 及 `TransitServiceTests` 成本断言通过 |

---

## P1 级任务（上游生态扩展、定价风控、商业转化与设计系统）

| 编号 | 模块 | 问题与目标 | 状态 | 验证证据 / 备注 |
| --- | --- | --- | --- | --- |
| P1-1 | 上游供应商协议扩展 (`OpenAiCompatibleGateway`, `ProviderPresetCatalog`, `UpstreamOnboardingController`) | 扩展国际/国内/私有部署共 26 家官方供应商预设目录与协议支持，修复 `/api/v3`、`/api/paas/v4`、`/v2`、`/v1/openai` 等带版本后缀端点重复拼接 `/v1` 的 404 缺陷 | 已完成并验证 | 新增 `OpenAiCompatibleGatewayTests.resolvesVersionedDomesticAndInternationalEndpointsWithoutDuplicateV1` 通过；真实上游调用需管理员配置授权密钥后标记已接通 |
| P1-2 | 上游可视化接入向导 (`UpstreamConnect.vue`) | 接入 `/presets` 接口，支持按国际/国内/私有部署分组一键选择供应商预设、自动填充官方地址并展示认证方式与官方文档链接 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-3 | 定价风控与毛利试算 (`GatewayPricingEditor.vue`) | 价格预览弹窗新增实时毛利率试算与成本倒挂（售价低于采购成本）红色告警条 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-4 | 首页商业真实性修复 (`HomePage.vue`) | 移除首页 `sourceNodes` 中硬编码的虚假延迟数字（`28 ms`–`53 ms`），替换为真实协议与能力说明 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-5 | 真实上游流式穿透 (`ProviderGateway`, `OpenAiCompatibleGateway`, `TransitService.chatCompletionsStream`) | 升级为真上游 SSE 流式透传（自动开启 `stream_options.include_usage`），首包前支持可重试错误自动故障转移，首包发出后严格锁定渠道并在中断/异常时标记 `UNKNOWN` 杜绝误退款 | 已完成并验证 | 新增 `TransitServiceTests` 首包前切换与首包后锁定两条流式单测通过，28/28 后端测试通过 |
| P1-6 | 浅色/深色主题系统 (`theme.ts`, `ThemeToggle.vue`, `tokens.css`, `PublicLayout.vue`, `AdminLayout.vue`) | 保留默认浅色基线并新增 `:root[data-theme="dark"]` 高对比度深色语义变量与持久化切换开关，更新 `staticLightTheme.test.ts` 双主题守卫 | 已完成并验证 | 通过 Vitest 151/151、i18n 4,301/4,301、Vite 生产构建及 Playwright 桌面/移动双主题截图验收 |

---

## P2 / P3 级任务（全站体验、SEO/GEO、运维与压测）

| 编号 | 模块 | 问题与目标 | 状态 | 验证证据 / 备注 |
| --- | --- | --- | --- | --- |
| P2-1 | 首页内容转化模块 (`HomePage.vue`) | 补充实时热门模型与透明价格直览（拉取 `/api/public/models`）、3 步可复制 SDK 快速接入代码（cURL/Python/Node.js）与 4 项商业 FAQ，无虚假指标 | 已完成并验证 | 通过 Vitest、i18n、构建及 Playwright 1440×900 / 390×844 截图核查 |
| P2-2 | SEO / GEO 扩展 (`web/src/seo/pages.mjs`, `metadata.ts`, `ModelDetail.vue`, `router/index.ts`) | 为静态预渲染页与动态 SPA 路由注入 Schema.org JSON-LD（`Organization`、`WebSite`、`SoftwareApplication`、`TechArticle`、`WebPage`），新增独立公开模型详情页 `/market/:model`（含动态 canonical、元数据与可复制 cURL） | 已完成并验证 | 通过 `publicSeo.test.ts`、`npm run test`、`npm run i18n:check` 与 `npm run build` |
| P2-3 | 管理后台运营指标增强 (`AdminDashboardService.java`, `AdminConsole.vue`, `LIST_PAGINATION_INVENTORY.md`) | 严格区分充值收入、实际消费收入、上游采购成本与平台毛利，新增 Top 10 模型/渠道/用户排行（`PagedTable` 分页）及在售模型成本倒挂实时巡检告警 | 已完成并验证 | 新增 `AdminDashboardServiceTests` 通过；前端分页守卫、单测与生产构建全部通过 |
| P2-4 | 全量回归、覆盖率门禁与生产外联核验 | 执行全量 120 个后端测试类回归、JaCoCo 覆盖率门禁、前端测试/构建与 Playwright 截图巡检；剩余生产外联项（真实上游密钥、生产 MySQL 与 k6 线上压测）待授权 | 已完成并验证（代码与测试门禁）/ 存在外部阻塞（生产外联） | `.\mvnw.cmd verify` `BUILD SUCCESS`（120 类 / 530 用例 / 0 失败 / 0 错误 / 9 跳过均为需外部 MySQL 或 VMCard 沙箱凭据用例）；JaCoCo 386 类全门禁通过（LINE 56.86% ≥ 40%、BRANCH 39.81% ≥ 20%、INSTRUCTION 53.72%、METHOD 54.84%）；前端 Vitest 29 文件 151/151、i18n 4,337/4,337、`vite build` 与 Playwright 桌面/移动双主题巡检全通过 |

首页与模型详情已对齐公开目录的 `publicName`、发布方、Token 最低价与单位价格。首页和广场均可进入详情；首页使用服务端分页。运营总览沿用日志 USD 与钱包 CNY 的金额口径，分别调用对应币种的显示函数。
