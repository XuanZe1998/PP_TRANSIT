# Linknux 全站设计规范（DESIGN SYSTEM）

> **唯一设计基准**：AI 订阅主页面（`web/src/views/OtherServices.vue` + `web/src/styles/subscriptions.css` + `web/src/components/SpatialParticleCanvas.vue`）
> **视觉语言名称**：Spatial Glass / Sci-Fi Lab（浅色科技玻璃态 + 暗黑极光流光态双主题）
> **严格保护范围**：模型广场（`/market`、`ModelMarket.vue`）与 AI 订阅主页面（`/services`、`OtherServices.vue`）均受作用域隔离保护，不因全局重构被破坏。

---

## 1. 基础视觉规范（Design Tokens）

### 1.1 颜色体系（Color Tokens）

| Token | 浅色科技模式（Light） | 暗黑流光模式（Dark） | 用途 |
|---|---|---|---|
| `--sp-bg` | `#f4f7fb` | `#070c17` | 全局页面画布底色 |
| `--sp-glass` | `rgba(255, 255, 255, 0.78)` | `rgba(15, 23, 42, 0.74)` | 标准玻璃卡片、工具栏、侧边栏背景 |
| `--sp-glass-strong` | `rgba(255, 255, 255, 0.90)` | `rgba(15, 23, 42, 0.88)` | 选中态卡片、吸顶摘要面板、弹窗/抽屉背景 |
| `--sp-glass-soft` | `rgba(241, 246, 253, 0.78)` | `rgba(22, 32, 51, 0.78)` | 内嵌标签、信任徽章、次级面板、表头背景 |
| `--sp-border` | `rgba(148, 163, 184, 0.28)` | `rgba(148, 163, 184, 0.20)` | 默认玻璃描边与分割线 |
| `--sp-specular` | `rgba(255, 255, 255, 0.85)` | `rgba(255, 255, 255, 0.08)` | 顶部 1px 高光反射内阴影 |
| `--sp-grid-line` | `rgba(37, 99, 235, 0.05)` | `rgba(56, 189, 248, 0.06)` | 48×48px 科技网格线 |
| `--sp-dot` | `rgba(15, 23, 42, 0.09)` | `rgba(148, 163, 184, 0.14)` | 24×24px 微点阵纹理 |
| `--sp-aurora-1` | `rgba(56, 189, 248, 0.20)` | `rgba(56, 189, 248, 0.18)` | 左上极光光晕（青蓝） |
| `--sp-aurora-2` | `rgba(139, 92, 246, 0.14)` | `rgba(139, 92, 246, 0.18)` | 右上极光光晕（紫罗兰） |
| `--sp-aurora-3` | `rgba(16, 185, 129, 0.14)` | `rgba(16, 185, 129, 0.12)` | 底部极光光晕（翡翠绿） |
| `--sp-hud-tick` | `rgba(100, 116, 139, 0.42)` | `rgba(148, 163, 184, 0.48)` | HUD 四角准星刻度线 |
| `--lnx-brand-600` | `#2563eb` | `#3b82f6` | 主品牌蓝、Eyebrow、焦点强调 |
| `--lnx-brand-700` | `#1d4ed8` | `#60a5fa` | 链接、激活态文字 |
| `--lnx-cyan-600` | `#0891b2` | `#06b6d4` | 渐变起点青色 |
| `--sp-accent-gradient` | `linear-gradient(90deg, #06b6d4, #2563eb)` | `linear-gradient(90deg, #06b6d4, #3b82f6)` | Tab 激活底条、顶部状态条 |
| `--sp-cta-gradient` | `linear-gradient(135deg, #06b6d4, #2563eb)` | `linear-gradient(135deg, #06b6d4, #3b82f6)` | 主操作按钮渐变 |
| `--lnx-text` | `#0f172a` | `#f1f5f9` | 主文字 |
| `--lnx-text-regular` | `#334155` | `#cbd5e1` | 正文与表格内容 |
| `--lnx-text-muted` | `#64748b` | `#94a3b8` | 次级描述、表单提示、表头 |
| `--lnx-text-placeholder` | `#94a3b8` | `#64748b` | 占位符与禁用文字 |
| `--lnx-success` / surface | `#047857` / `#ecfdf5` | `#34d399` / `rgba(16,185,129,0.14)` | 成功/在线/可用/免服务费 |
| `--lnx-warning` / surface | `#92400e` / `#fffbeb` | `#fbbf24` / `rgba(245,158,11,0.14)` | 警告/待审核/冻结 |
| `--lnx-danger` / surface | `#9f2636` / `#fff1f2` | `#fb7185` / `rgba(244,63,94,0.14)` | 失败/售罄/危险操作 |
| `--lnx-info` / surface | `#1d4ed8` / `#eff6ff` | `#60a5fa` / `rgba(59,130,246,0.16)` | 信息提示 |

### 1.2 字体与层级规范（Typography Tokens）

- **主字体栈**：`Inter, "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif`
- **等宽数字/代码字体栈（`--lnx-font-mono`）**：`"JetBrains Mono", ui-monospace, SFMono-Regular, Consolas, "Liberation Mono", monospace`
- **数字对齐**：所有金额、余额、Token 数、百分比、订单号、统计指标强制 `font-variant-numeric: tabular-nums;`
- **字号层级**：
  - **Eyebrow 眉标**：`11px`，`font-family: var(--lnx-font-mono)`，`font-weight: 700`，`letter-spacing: 0.14em`，`text-transform: uppercase`，颜色 `var(--lnx-brand-600)`
  - **公开页主标题 H1**：`clamp(30px, 3vw, 42px)`，`font-weight: 800`，`letter-spacing: -0.03em`，`line-height: 1.18`
  - **工作台/后台主标题 H1**：`clamp(24px, 2.2vw, 30px)`，`font-weight: 800`，`letter-spacing: -0.028em`，`line-height: 1.22`
  - **模块标题 H2**：`18px–20px`，`font-weight: 750`，`line-height: 1.3`
  - **卡片标题 H3**：`15px–16px`，`font-weight: 700`，`line-height: 1.35`
  - **正文**：`14px`，`line-height: 1.6`
  - **辅助说明 / 表格标签 / 徽章**：`12px`（微标签 `11px`）

### 1.3 圆角、阴影与模糊层级（Radius, Shadow & Glass）

- **控件圆角（按钮/输入框/标签）**：`10px`（次级控件 `8px`，胶囊徽章 `999px`）
- **卡片与面板圆角**：`14px`（与 `.hud-card` 一致）
- **主摘要卡/弹窗圆角**：`16px`（与 `.spatial-summary` 一致）
- **玻璃模糊**：标准卡片 `backdrop-filter: blur(16px)`；吸顶栏/摘要面板/弹窗 `backdrop-filter: blur(18px)`
- **阴影层级**：
  - `--sp-shadow`（浅色）：`0 8px 28px rgba(15, 23, 42, 0.06), inset 0 1px 0 rgba(255, 255, 255, 0.85)`
  - `--sp-shadow`（暗色）：`0 14px 40px rgba(0, 0, 0, 0.42), inset 0 1px 0 rgba(255, 255, 255, 0.08)`
  - `--sp-shadow-hover`（浅色）：`0 12px 32px rgba(37, 99, 235, 0.12), inset 0 1px 0 rgba(255, 255, 255, 0.92)`
  - `--sp-shadow-hover`（暗色）：`0 16px 44px rgba(6, 182, 212, 0.18), inset 0 1px 0 rgba(56, 189, 248, 0.22)`

### 1.4 间距、尺寸与断点（Spacing, Size & Breakpoints）

- **内容区最大宽度**：公开页 `min(1400px, calc(100% - 48px))`（移动端 `calc(100% - 28px)`）；工作台内边距 `24px clamp(20px, 3vw, 36px) 48px`
- **模块间距**：`20px`（卡片网格间距 `16px`，紧凑表单/工具栏 `10px–12px`）
- **控件高度**：标准按钮/输入框 `40px`；主 CTA 按钮 `44px–46px`；紧凑按钮 `32px`；胶囊切换按钮 `36px`
- **响应式断点**：`1440px`（大屏）、`1280px`（标准桌面）、`1024px`（小桌面）、`980px`（侧边栏折叠为抽屉）、`768px`（平板单/双列）、`640px / 390px`（手机单列全宽）

---

## 2. 页面布局与交互规范

1. **统一画布背景**：除 `/market` 模型广场外，所有公开页、用户工作台、管理后台、登录页与独立功能页共享统一的 `.spatial-backdrop` 极光网格点阵画布。
2. **页面头部结构**：
   - 顶部 Eyebrow 等宽大写标识 + H1 标题 + 单行/双行精炼说明 + 右侧主操作区。
   - 消除旧版无圆角纯白条块（`border-radius: 0`），统一为通透玻璃头部或带 3px 顶部渐变色带的玻璃工具条。
3. **标签页（Tabs）**：统一采用底部 1px 玻璃分割线 + `2.5px` 青蓝渐变（`#06b6d4 → #2563eb`）圆角激活指示条。
4. **统计指标卡（Stat / Metric Card）**：统一 14px 玻璃态卡片 + 顶部 3px 品牌渐变色带 + 1px 顶部高光 + 等宽 `tabular-nums` 核心数字 + 右上角语义图标芯片。
5. **数据表格（DataTable）**：玻璃容器包裹（`14px` 圆角、`--sp-border` 描边），表头采用 `--sp-glass-soft`，统一 `PagedTable` / `ListPagination` 分页（默认 10 条）。
6. **弹窗与抽屉（Modal / Drawer）**：采用 `--sp-glass-strong` + `blur(18px)`、`16px` 圆角（弹窗）、统一头部底部分割线与底部操作栏右对齐（次按钮左、主按钮右）。
7. **模型广场严格隔离**：所有新规范均通过 `.spatial-surface` / `:not(.market-page)` 精准作用域控制，确保 `/market` 模型广场页面布局、颜色、卡片、工具栏与筛选抽屉 100% 保持原样。
