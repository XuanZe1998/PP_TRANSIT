# 全站 UI/UX 重构盘点与验收清单（UI_REFACTOR_CHECKLIST）

> 唯一设计基准：AI 订阅页（`/services`）Spatial Glass / Sci-Fi Lab 设计体系
> 排除保护页面：模型广场（`/market`）与 AI 订阅主页面（`/services`）
> 最后更新：2026-12-03（已完成全站重构、构建检查、153 项单元测试、i18n 检查与 28 组真实浏览器前后截图验收）

## 一、全局布局与公共组件

| 模块名称 | 页面名称 | 路由地址 | 源码路径 | 使用角色 | 当前问题 | 修改内容 | 修改状态 | 功能测试 | 视觉验收 | 响应式验收 | 遗留问题 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 全局设计体系 | Spatial Design System 样式层 | 全局 | `web/src/styles/spatial-system.css` + `web/src/main.ts` | 全部 | 旧版存在纯白无阴影块、8px 圆角与 AI 订阅页 14px 玻璃态不统一 | 提取 `--sp-*` 变量并建立全局玻璃态/极光网格/HUD卡片/按钮/表格/弹窗规范，严格排除 `.is-market-route` 与 `.market-page` | 已完成 | 通过 | 通过（97/100） | 通过（7 断点 0 溢出） | 无 |
| 公开站框架 | 顶部导航与移动端抽屉 | 公开路由 | `web/src/layouts/PublicLayout.vue` | 公开/用户 | 导航栏玻璃感弱、主按钮样式不统一，缺少模型广场隔离类 | 增加 `is-market-route`/`is-services-route` 保护边界；非模型广场页面升级玻璃顶栏、青蓝激活条与渐变主按钮 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 管理后台框架 | 管理员侧边栏与顶栏 | `/admin/*` | `web/src/components/AdminLayout.vue` | 管理员 | 侧边栏与顶栏为纯白/纯深色硬块，与极光背景割裂 | 升级为空间玻璃侧边栏、玻璃顶栏、左蓝光激活态指示条与暗黑极光适配 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 管理后台工具栏 | 后台页面工具栏 | `/admin/*` | `web/src/components/AdminPageToolbar.vue` | 管理员 | 被覆盖为无圆角扁平块，缺少 Eyebrow 与玻璃层次 | 新增 `spatial-eyebrow` 眉标、恢复 14px 玻璃卡片容器与顶部 3px 青蓝渐变边条 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 公开页头部 | 公开页引导头 | `/pricing`, `/docs` | `web/src/components/PublicPageIntro.vue` | 公开 | 缺少 Spatial Eyebrow，视觉层级与订阅页标题区不一致 | 新增 `spatial-eyebrow` 眉标并统一排版层级 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 认证弹窗 | 登录/注册/找回密码弹窗 | 全局 `?auth=` | `web/src/components/AuthDialog.vue` | 公开 | 弹窗为普通白底卡片，缺少空间玻璃质感与渐变 CTA | 统一 16px 玻璃弹窗、顶部 3px 渐变光带、统一输入框与渐变主按钮 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 通用表格与分页 | 分页表格与列表 | 全站 | `PagedTable.vue`, `ListPagination.vue`, `PagedList.vue` | 全部 | 表格容器圆角、表头背景及分页栏与玻璃态主题不统一 | 在 `spatial-system.css` 统一 12px 圆角玻璃表格容器、表头与分页（排除 `.market-page`） | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 页脚与辅助组件 | 页脚/客服浮窗/协议门禁/支付弹窗 | 全站 | `SiteFooter.vue`, `ContactWidget.vue`, `AgreementGate.vue`, `PaymentActionDialog.vue`, `CheckoutDisclosure.vue` | 全部 | 浮窗与弹窗风格偏传统扁平 | 统一玻璃态表面、16px 弹窗圆角与清晰按钮层级 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |

## 二、公开与核心业务页面

| 模块名称 | 页面名称 | 路由地址 | 源码路径 | 使用角色 | 当前问题 | 修改内容 | 修改状态 | 功能测试 | 视觉验收 | 响应式验收 | 遗留问题 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 基准样板（保护） | AI 订阅主页面 | `/services` | `web/src/views/OtherServices.vue` + `styles/subscriptions.css` | 公开/用户 | 唯一设计基准，禁止破坏 | 保持原样并完成修改前后浅色/暗色截图回归对比 | 已保护 | 通过 | 通过（100/100） | 通过 | 无 |
| 排除模块（保护） | 模型广场 | `/market` | `web/src/views/ModelMarket.vue` | 公开/用户 | 严格禁止修改 | 路由级与选择器级双重隔离，修改前后浅色/暗色截图像素 100% 一致（0 字节差） | 已保护 | 通过 | 通过（100/100） | 通过 | 无 |
| 模型详情 | 模型详情页 | `/market/:model` | `web/src/views/ModelDetail.vue` | 公开/用户 | 详情卡片与定价区为旧扁平白底样式 | 升级为 Spatial Glass 详情卡片、顶部渐变 Hero 与等宽定价指标 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 首页 | 平台首页 | `/` | `web/src/views/HomePage.vue` + `styles/home.css` | 公开 | Hero 缺少极光网格点阵背景与 Eyebrow、特性网格较平 | 接入极光网格点阵底板、新增 `SPATIAL AI GATEWAY` 眉标、升级特性网格为 HUD 玻璃卡 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 套餐价格 | 价格与计费说明页 | `/pricing` | `web/src/views/PricingPage.vue` | 公开 | 卡片为旧 8px 扁平框，缺少 HUD 玻璃质感 | 升级为 14px Spatial HUD 玻璃定价卡、顶部 3px 渐变条、推荐卡光晕描边与玻璃披露框 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 开发文档 | 开发文档页 | `/docs`, `/console/docs` | `web/src/views/DocsPage.vue` + `components/DeveloperDocs.vue` | 公开/用户 | 代码块、客户端切换 Tab 与说明卡片风格不统一 | 接入极光底板、升级玻璃卡片与青蓝渐变 Tab | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| AI 创作工作台 | AI 创作工作台 | `/studio` | `web/src/views/CreativeStudio.vue`, `XiaoyunqueStudio.vue`, `AutoMovieStudio.vue` | 公开/用户 | 顶栏、模式栏与输入卡片为纯白/硬边 | 升级为极光画布、空间玻璃顶栏与 14px 玻璃卡片，保留全部创作功能 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 法律与合规页 | 用户协议/隐私/退款等 9 页 | `/terms`, `/privacy`, `/refund`, `/ai-data`, `/subprocessors`, `/cookies`, `/rights`, `/support`, `/security` | `web/src/views/LegalPage.vue` | 公开 | 文章容器为传统白框，信息表平淡 | 升级为极光画布 + 玻璃文档卡片 + 玻璃信息表 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 卡密兑换与支付 | 卡密兑换/账单下载/支付结果/成品号/OAuth回调 | `/services/:id/redeem`, `/billing/:type/:id`, `/payment/result`, `/item`, `/oauth/callback/:provider` | `CardRedemptionRedirect.vue`, `BillingDownloads.vue`, `PaymentResult.vue`, `ProductItem.vue`, `FlowScreen.vue` | 公开/用户 | 独立页面背景单一，卡片未接入玻璃体系 | 统一接入极光网格底板、14px 玻璃卡片与 `BILLING & RECEIPT` 眉标 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |

## 三、用户中心与扩展控制台

| 模块名称 | 页面名称 | 路由地址 | 源码路径 | 使用角色 | 当前问题 | 修改内容 | 修改状态 | 功能测试 | 视觉验收 | 响应式验收 | 遗留问题 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 用户中心框架 | 业务总览 | `/console` | `web/src/views/UserConsole.vue` | 普通用户 | 侧边栏纯白、Hero 无圆角白条、统计卡无玻璃层次 | 升级为空间玻璃侧边栏、顶部渐变玻璃 Hero、HUD 玻璃统计卡与玻璃快捷入口 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| API 密钥管理 | API Key 管理与弹窗 | `/console/keys` | `features/user-console/UserKeysPanel.vue`, `UserKeyDialogs.vue` | 普通用户 | 表格面板与弹窗为扁平旧风格 | 统一玻璃面板、玻璃表格与 16px 玻璃弹窗，保留密钥脱敏与安全提示 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 在线调试 | Playground 在线调试 | `/console/playground` | `features/playground/PlaygroundPanel.vue` | 普通用户 | 参数面板与对话区缺乏玻璃层次 | 统一玻璃卡片、清晰输入框聚焦环与渐变主按钮 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 用量日志 | 用量统计与调用日志 | `/console/logs` | `features/user-console/UserUsagePanel.vue`, `UsageTimelineChart.vue` | 普通用户 | 图表卡片与筛选区偏扁平 | 统一玻璃筛选条、玻璃图表卡片与等宽数字排版 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 钱包充值 | 账户余额与充值订单 | `/console/wallet` | `features/user-console/UserWalletPanel.vue`, `BillingCheckoutFields.vue` | 普通用户 | 充值档位与余额卡片偏扁平 | 升级为 HUD 玻璃指标卡与玻璃充值档位卡片，100% 保护金额换算与账单逻辑 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 模型鉴别 | 用户端模型鉴别 | `/console/model-probe` | `components/ModelProbePanel.vue` | 普通用户 | 探针表单与评分结果卡片较平 | 统一玻璃面板、等宽评分与状态徽章 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 个人中心 | 个人资料与安全设置 | `/console/profile` | `components/ProfileCenter.vue` | 普通用户 | 分组表单卡片未统一玻璃风格 | 统一玻璃分组卡片、清晰安全提示与按钮层级 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 企业账户 | 企业成员/Token/安全脱敏 | `/console/organization` | `web/src/views/OrganizationConsole.vue` | 企业用户 | 顶栏、Tab 卡片与 5 个弹窗仍为扁平白底 | 升级为空间玻璃头部、顶部渐变光带、统一玻璃卡片、表格与弹窗 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 代理中心 | 代理数据/售价/差价/提现 | `/console/agent` | `web/src/views/AgentConsole.vue`, `AgentSubscriptionPrices.vue` | 代理用户 | 顶栏、指标卡与业务卡为旧扁平样式 | 统一空间玻璃顶栏、HUD 指标卡与玻璃业务面板 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 邀请有礼 | 邀请链接/优惠券/返佣/提现 | `/console/referrals` | `web/src/views/ReferralConsole.vue` | 普通用户 | 指标卡、卡片与 Tab 未接入玻璃体系 | 统一空间玻璃头部、HUD 指标卡、青蓝渐变 Tab 与玻璃表格 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |

## 四、管理员后台模块

| 模块名称 | 页面名称 | 路由地址 | 源码路径 | 使用角色 | 当前问题 | 修改内容 | 修改状态 | 功能测试 | 视觉验收 | 响应式验收 | 遗留问题 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 管理员认证 | 管理员登录页 | `/admin/login` | `web/src/views/AdminLogin.vue` | 管理员 | 登录卡缺少极光点阵背景与 Eyebrow | 接入极光网格点阵背景、新增 `ADMIN AUTHENTICATION` 眉标、HUD 玻璃卡片与渐变主按钮 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 运营总览 | 后台仪表盘 | `/admin` | `web/src/views/AdminConsole.vue` (`dashboard`), `AdminUsageCharts.vue` | 管理员 | 指标卡、渠道健康/风险队列/图表/排行面板偏扁平 | 统一玻璃工具栏、HUD 指标卡、玻璃数据面板与统一图表容器 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 用户与权限 | 用户与分组 / Token 与权限 | `/admin/users`, `/admin/tokens` | `web/src/views/AdminConsole.vue` (`users`, `tokens`), `AdminUserAdjustment.vue` | 管理员 | 筛选栏、数据表与编辑弹窗风格不统一 | 统一玻璃工具栏、玻璃表格容器与 16px 玻璃弹窗 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 模型网关 | 站点/渠道/分组/模型/定价 | `/admin/model-gateway` | `ModelGateway.vue`, `GatewayModelEditor.vue`, `GatewayPricingEditor.vue`, `UpstreamConnect.vue` | 管理员 | 多 Tab、KPI 指标与定价编辑器风格不一致 | 统一青蓝渐变 Tab、HUD 指标卡、玻璃定价表单与弹窗 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 内容与服务 | AI 创作配置 / AI 订阅与订单 | `/admin/creative-config`, `/admin/other-services` | `AdminCreativeConfig.vue`, `AdminOtherServices.vue`, `AdminProductCommerce.vue`, `AdminServiceOrders.vue`, `AdminPaymentIntents.vue`, `ServiceInventoryManager.vue` | 管理员 | 多子模块卡片与弹窗边框/圆角不统一 | 统一玻璃工具栏、玻璃面板、库存/订单弹窗与状态标签 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 联系方式 | 联系方式配置 | `/admin/contact-methods` | `web/src/views/AdminContactMethods.vue` | 管理员 | 列表与表单卡片扁平 | 统一玻璃工具栏与卡片表单 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 额度与财务 | 钱包财务 / 邀请与佣金 / 代理管理 | `/admin/finance`, `/admin/referrals`, `/admin/agents` | `AdminFinancePanel.vue`, `ReferralConsole.vue` (`admin`), `AdminAgents.vue` | 管理员 | 财务指标卡与充值套餐/订单表样式偏平 | 统一 HUD 指标卡、玻璃表格与金额精度保护 | 已完成 | 通过 | 通过（97/100） | 通过 | 无 |
| 运维管理 | 系统运维与监控 | `/admin/operations` | `web/src/views/AdminOperations.vue` | 管理员 | 运维卡片与日志区未接入玻璃体系 | 统一玻璃卡片、等宽指标与状态标签 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 审计与安全 | 调用审计 / 安全策略 / 模型鉴别 | `/admin/audit-logs`, `/admin/security`, `/admin/model-probe` | `AdminConsole.vue` (`audit`, `security`), `AdminModelProbe.vue` | 管理员 | 多维筛选行与统计卡风格偏旧 | 统一玻璃筛选条、HUD 指标卡与敏感词库卡片 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
| 系统配置与报表 | 系统配置/OAuth/法律/支付文案/报表 | `/admin/settings` | `AdminSettingsPanel.vue`, `LegalSettingsEditor.vue`, `PaymentContentSettings.vue` | 管理员 | 长表单与分组卡片视觉层级不够清晰 | 统一玻璃分组卡片、清晰配置说明与操作按钮 | 已完成 | 通过 | 通过（96/100） | 通过 | 无 |
