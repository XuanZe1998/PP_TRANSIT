# Linknux 界面重构验收

本地开发分支为 master，前端使用 Vue 3、TypeScript、Element Plus。此次界面改动相对 2a9c8343 统计，共涉及 60 个文件。公开页面使用本地服务数据，受保护页面使用隔离的 Playwright 接口夹具。线上支付、真实用户调账及上游发布未执行。

## 页面盘点

目录内共 29 个视图。部分路由共享同一个视图，有些视图作为标签页嵌入。下表列出实际入口；所有页面均使用全局主题，具体文件改动可用文末 Git 命令查看。

| 区域 | 页面与入口 |
|---|---|
| 公开目录与接入 | 首页 /、模型广场 /market、模型详情 /market/:model、价格 /pricing、开发文档 /docs、AI 订阅 /services、创作工作台 /studio |
| 认证与跳转 | /login、/register 打开首页认证弹窗，/signup 重定向注册；找回密码是登录弹窗中的操作。/oauth/callback/:provider 使用 FlowScreen；/services/:id/redeem 使用 CardRedemptionRedirect |
| 法律与支持 | /terms、/privacy、/refund、/ai-data、/subprocessors、/cookies、/rights、/support、/security 共用 LegalPage |
| 用户工作台 | /console 总览及其 keys、playground、logs、wallet、profile、docs、model-probe 页面；organization 企业账户、agent 代理中心、referrals 邀请页分别使用独立视图 |
| 用户交易 | /console/orders 跳转 /services；/payment/result 支付结果，/billing/:type/:id 账单下载；/item 受商品开关控制，/item/68 为兼容入口 |
| 管理工作台 | /admin/login 登录；/admin 总览及其 users、tokens、audit-logs、finance、security、settings 页面；reports、oauth、integrations 重定向至 settings |
| 管理业务 | /admin/model-gateway 包含站点、分组、模型、定价和运行记录，channels、models、mappings 为兼容入口；另有 creative-config、agents、referrals、model-probe、other-services、contact-methods、vmcard-test |
| 嵌入管理模块 | AdminServiceOrders 订单、AdminProductCommerce 库存及优惠券、AdminPaymentIntents 支付记录嵌入 AdminOtherServices；finished-products 重定向至该管理页 |

## 修改与效果

- 全局样式、PublicLayout、UserConsole 与 AdminLayout 共用语义色、字号、数字排版和焦点规则。表格、弹窗、抽屉、输入框、菜单、标签、提示层及图表随主题切换。桌面用户和管理员可折叠侧栏，手机通过抽屉导航。
- 首页移除模拟运行图，首屏可切换并复制 cURL、Python、Node.js 示例。模型目录区分请求中、失败、无上架和无匹配。模型详情读取失败可重试，价格页直接链接已发布价格和钱包。
- Key 表格长名称可查看完整内容。创建 Key 增加重复提交保护。用量明细提供请求日志抽屉，展示 Trace ID、时间、模型、Token 与错误。账单图表适配主题，企业表单弹窗限制移动端宽度。
- 管理筛选工具栏减少包裹与留白，五项总览指标在宽屏同排。未返回金额显示破折号。停用网关分组、停用优惠券需确认，调账增加重复提交保护。风险队列使用 PagedList。分页清单已同步。
- 修改的公共组件涵盖认证、账户和语言菜单、联系入口、开发文档、调用与价格弹窗、模型探测、支付操作、图表和管理工具栏。设计规范见 [MASTER.md](../design-system/MASTER.md)。

## 实测

| 检查 | 结果 |
|---|---|
| npm run i18n:check | 4,337 条提取文案全部覆盖，已重新生成英文资源 |
| npm run test | 29 个文件，153 项通过，含分页、双主题、SEO、模型目录及取消停用回归 |
| npm run build | vue-tsc、Vite 生产构建、静态页面及 sitemap 生成通过 |
| Playwright WebKit | 完整仓库浏览器回归 108 项通过。配置排除依赖 Nginx 的 public-seo.spec.ts；publicSeo.test.ts 已在单测执行 |
| Chromium 真实公开页 | 19 个入口 × 7 组视口与主题，共 133 次。水平溢出 0px，126 次无控制台错误。7 次错误均来自订阅页同一张商品图片 404 |
| Chromium 受保护页 | 28 个入口共 130 次；隔离夹具，水平溢出 0px，页面异常和控制台错误均为 0。实际点击验证日志抽屉和宽屏导航折叠 |
| 找回密码与已上架模型详情 | 各 4 组双端双主题检查。找回密码只打开表单；模型详情使用隔离模型样本。8 次均无报错或水平溢出 |
| 首页文字对比度 | 实际 CSS 前景与不透明背景抽测。浅色标题 13.29∶1、主按钮 6.00∶1、代码 13.00∶1；深色对应 17.19∶1、5.85∶1、15.64∶1 |

两端均覆盖 1440×900 和 390×844 的浅色与深色。公开页面及核心工作台额外检查 1920×1080、1280×800 和 768×1024。内置浏览器实测首页切换至 Python。PNG 截图、逐页测量和验收脚本在本机 .temp/ui-ux-qa/ 目录，包含 results.json、guarded-results.json、extended-results.json、auth-results.json。

本机截图：[首页桌面浅色](../.temp/ui-ux-qa/home-1440-light.png) · [模型广场手机深色](../.temp/ui-ux-qa/market-390-dark.png) · [请求日志手机深色](../.temp/ui-ux-qa/console-logs-390-dark.png) · [管理总览桌面深色](../.temp/ui-ux-qa/admin-1440-dark.png) · [模型网关桌面浅色](../.temp/ui-ux-qa/admin-model-gateway-1440-light.png)。

## 未通过与验证边界

- /services 的本地商品记录引用 9761055c-54e4-4633-bf06-301cec241e05.webp，文件不在本地上传目录。页面显示缺图占位，浏览器保留真实 404。需从原始上传文件恢复，或由商品管理员更新图片。公开页“零控制台错误”尚未满足。
- 本地模型目录没有已发布模型。真实环境覆盖目录空态和未找到状态。有数据详情、登录后的账户与运营界面使用测试数据。需要实际账号、真实订单、第三方 OAuth 或外部兑换目标的端到端交付未在本次本地验收中验证。
- 路由烟测验证渲染、主题、溢出与异常。截图检查与关键文字对比度抽测不等同于逐控件无障碍认证。

## 本地提交

| 哈希 | 模块 |
|---|---|
| 9fc8696d | 设计系统与分页反馈 |
| 9f1fe3a7 | 公开站点与 SDK 示例 |
| 6af2e6b9 | 用户工作台、日志抽屉与图表 |
| a579d586 | 管理后台、分组停用确认 |
| 3923b47b | 英文资源生成 |
| 33f9766e | 仪表盘空值、风险队列与优惠券确认 |
| cec5a98e | 桌面侧栏、移动弹窗与账户组件 |
| b31ff505 | 目录状态、价格入口与最终文案 |
| 48ad0612 | 管理总览指标布局与缺值展示 |

完整改动文件列表可在仓库根目录运行 git diff --name-only 2a9c8343..48ad0612 查看。提交仅保存在本地 master。
