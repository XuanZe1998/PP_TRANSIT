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
| P0-5 | `UniversalModelService` 币种与代理成本核对 | 审查 `UniversalModelService` 与 `TransitService` 的 USD/CNY 折算一致性及 `actualCostAmount` 传入代理分润链路 | 尚未完成 | 需先核对存量 `UniversalModelService` 订单与 H2/MySQL 集成测试契约，避免破坏线上存量口径 |

---

## P1 级任务（上游生态扩展、定价风控、商业转化与设计系统）

| 编号 | 模块 | 问题与目标 | 状态 | 验证证据 / 备注 |
| --- | --- | --- | --- | --- |
| P1-1 | 上游供应商协议扩展 (`OpenAiCompatibleGateway`, `ProviderPresetCatalog`, `UpstreamOnboardingController`) | 扩展国际/国内/私有部署共 26 家官方供应商预设目录与协议支持，修复 `/api/v3`、`/api/paas/v4`、`/v2`、`/v1/openai` 等带版本后缀端点重复拼接 `/v1` 的 404 缺陷 | 已完成并验证 | 新增 `OpenAiCompatibleGatewayTests.resolvesVersionedDomesticAndInternationalEndpointsWithoutDuplicateV1` 通过；真实上游调用需管理员配置授权密钥后标记已接通 |
| P1-2 | 上游可视化接入向导 (`UpstreamConnect.vue`) | 接入 `/presets` 接口，支持按国际/国内/私有部署分组一键选择供应商预设、自动填充官方地址并展示认证方式与官方文档链接 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-3 | 定价风控与毛利试算 (`GatewayPricingEditor.vue`) | 价格预览弹窗新增实时毛利率试算与成本倒挂（售价低于采购成本）红色告警条 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-4 | 首页商业真实性修复 (`HomePage.vue`) | 移除首页 `sourceNodes` 中硬编码的虚假延迟数字（`28 ms`–`53 ms`），替换为真实协议与能力说明 | 已完成并验证 | 通过 `npm run test`、`npm run i18n:check` 与 `npm run build` |
| P1-5 | 真实上游流式穿透 (`TransitService.chatCompletionsStream`) | 当前非 Haoee 渠道流式接口仍为先非流式等待再切块模拟 SSE，需升级为真流式透传并确保首包输出后不切换渠道且准确结算 | 尚未完成 | 下一轮核心架构重构项 |
| P1-6 | 浅色/深色主题系统 (`tokens.css`, `PublicLayout.vue`, `UserConsole.vue`, `AdminLayout.vue`) | 在保留默认浅色基线与 WCAG AA 对比度前提下增加 `[data-theme="dark"]` 语义变量与主题切换开关，同步更新 `staticLightTheme.test.ts` 守卫 | 尚未完成 | 下一轮 UI/UX 升级项 |

---

## P2 / P3 级任务（全站体验、SEO/GEO、运维与压测）

| 编号 | 模块 | 问题与目标 | 状态 | 验证证据 / 备注 |
| --- | --- | --- | --- | --- |
| P2-1 | 首页内容转化模块 (`HomePage.vue`) | 补充实时热门模型与透明价格直览、3 步可复制 SDK 快速接入代码（cURL/Python/Node）、多模态能力与 FAQ | 尚未完成 | 待 P1-6 主题系统同步落地 |
| P2-2 | SEO / GEO 扩展 (`web/src/seo/`) | 增加模型独立详情页、供应商介绍页、Schema.org JSON-LD 结构化数据与 Sitemap 自动生成 | 尚未完成 | 已有基础 canonical / OG / robots 守卫 (`publicSeo.test.ts`) |
| P2-3 | 管理后台运营指标增强 (`AdminDashboardService.java`) | 严格区分充值收入、实际消费收入、上游采购成本与平台毛利，补充模型/渠道/用户消费排行与成本倒挂巡检 | 尚未完成 | 现有仪表盘已接入真实 SQL 统计，无假数据 |
| P2-4 | 全量回归、浏览器截图巡检与压测 | 运行全量 119 个后端测试类、Playwright 多分辨率截图核查及 k6 网关并发压测 | 存在外部阻塞 | 真实上游调用与生产 MySQL/支付回调需合法授权测试密钥及授权确认 |
