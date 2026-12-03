<template>
  <div class="home-page">
    <section class="site-hero">
      <div class="hero-copy">
        <div class="hero-kicker">
          <span class="hero-kicker-dot" aria-hidden="true"></span>
          <span>{{ isEnglish ? 'Unified AI Model Gateway · OpenAI Compatible' : '统一 AI 模型网关 · OpenAI 协议兼容' }}</span>
        </div>
        <h1>{{ hero.title }}</h1>
        <p class="hero-desc">{{ hero.description }}</p>
        <p class="hero-promise">{{ hero.promise }}</p>
        <div class="hero-actions">
          <el-button class="hero-primary" type="primary" size="large" @click="openAuth('register')">
            {{ hero.primary }} <span aria-hidden="true">→</span>
          </el-button>
          <el-button class="hero-secondary" size="large" @click="router.push('/market')">
            <span class="grid-icon" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
            {{ hero.secondary }}
          </el-button>
        </div>
        <div class="hero-feature-grid">
          <article v-for="feature in heroFeatures" :key="feature.key">
            <span class="hero-feature-svg" aria-hidden="true">
              <svg v-if="feature.key === 'models'" viewBox="0 0 20 20" fill="none"><path d="M10 2.5L17 6.5V13.5L10 17.5L3 13.5V6.5L10 2.5Z" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/><path d="M10 10L17 6.5M10 10V17.5M10 10L3 6.5" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"/></svg>
              <svg v-else-if="feature.key === 'routing'" viewBox="0 0 20 20" fill="none"><circle cx="4.5" cy="10" r="2" stroke="currentColor" stroke-width="1.5"/><circle cx="15.5" cy="5.5" r="2" stroke="currentColor" stroke-width="1.5"/><circle cx="15.5" cy="14.5" r="2" stroke="currentColor" stroke-width="1.5"/><path d="M6.5 9.3L13.5 6.2M6.5 10.7L13.5 13.8" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>
              <svg v-else-if="feature.key === 'billing'" viewBox="0 0 20 20" fill="none"><path d="M3.5 15.5H16.5M5.5 12.5V9.5M10 12.5V5.5M14.5 12.5V8" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>
              <svg v-else viewBox="0 0 20 20" fill="none"><rect x="3.5" y="4.5" width="13" height="11" rx="2" stroke="currentColor" stroke-width="1.5"/><path d="M7 9.5H13M7 12.5H10.5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>
            </span>
            <p><strong>{{ feature.title }}</strong><small>{{ feature.meta }}</small></p>
          </article>
        </div>
      </div>

      <div class="hero-product" aria-label="Linknux product preview">
        <div class="home-code-panel">
          <div class="home-endpoint-bar">
            <div class="home-window-dots" aria-hidden="true"><i></i><i></i><i></i></div>
            <span class="home-endpoint-label">Base URL</span>
            <code>https://api.linknux.com/v1</code>
            <button type="button" class="home-copy-btn" :class="{ copied: endpointCopied }" @click="copyEndpoint">{{ endpointCopied ? (isEnglish ? 'Copied' : '已复制') : (isEnglish ? 'Copy' : '复制') }}</button>
          </div>
          <div class="home-code-tabs">
            <div class="home-code-tab-list" role="tablist">
              <button v-for="tab in sdkTabs" :key="tab.id" type="button" role="tab" :aria-selected="activeSdk === tab.id" :class="{ active: activeSdk === tab.id }" @click="activeSdk = tab.id">{{ tab.label }}</button>
            </div>
            <button type="button" class="home-copy-btn" :class="{ copied }" @click="copySnippet">{{ copied ? (isEnglish ? 'Copied' : '已复制') : (isEnglish ? 'Copy code' : '复制代码') }}</button>
          </div>
          <pre class="home-code-pre"><code>{{ activeSnippet }}</code></pre>
        </div>
        <div class="routing-stats">
          <p><strong>{{ loading ? '—' : total }}</strong><small>{{ isEnglish ? 'Active models' : '当前模型' }}</small></p>
          <p><strong>{{ loading ? '—' : publisherCount }}</strong><small>{{ isEnglish ? 'Providers' : '模型厂商' }}</small></p>
          <p>
            <strong>API</strong>
            <small v-if="!summaryError">{{ isEnglish ? 'OpenAI-compatible' : '统一协议接入' }}</small>
            <button v-else type="button" class="routing-retry-btn" @click="loadSummary">{{ isEnglish ? 'Retry' : '重试' }}</button>
          </p>
        </div>
      </div>
    </section>

    <section class="home-ecosystem" :aria-label="isEnglish ? 'Supported model ecosystem' : '支持的模型生态'">
      <div class="home-section-inner">
        <div class="ecosystem-head">
          <span class="ecosystem-label">{{ isEnglish ? 'MODEL ECOSYSTEM' : '模型生态' }}</span>
          <p>{{ isEnglish ? 'Switch between frontier and open-weights providers by changing a single model parameter.' : '仅需修改 model 参数，即可在主流闭源与开源模型厂商间无缝切换。' }}</p>
        </div>
        <div class="ecosystem-logos">
          <button v-for="provider in providers" :key="provider.name" type="button" class="ecosystem-chip" @click="router.push('/market')">
            <img :src="provider.icon" :alt="provider.name" />
            <span>{{ provider.name }}</span>
          </button>
        </div>
      </div>
    </section>

    <section class="home-bento">
      <div class="home-section-inner">
        <div class="home-section-head">
          <span class="section-eyebrow">{{ isEnglish ? 'PLATFORM ARCHITECTURE' : '核心能力' }}</span>
          <h2>{{ isEnglish ? 'Built for production AI engineering' : '为生产级 AI 应用打造的统一基础设施' }}</h2>
          <p>{{ isEnglish ? 'Everything from unified API routing and transparent token billing to online debugging and creative workflows in one workspace.' : '从统一协议网关、实时透明计费到在线调试、模型鉴别与 AI 创作工作台，全部收口于同一套账号与账单体系。' }}</p>
        </div>

        <div class="bento-grid">
          <article class="bento-card bento-wide">
            <div class="bento-copy">
              <span class="bento-tag">{{ isEnglish ? 'GATEWAY' : '统一网关' }}</span>
              <h3>{{ isEnglish ? 'Drop-in OpenAI SDK compatibility' : '兼容 OpenAI 协议，零改造成本接入' }}</h3>
              <p>{{ isEnglish ? 'Point your existing OpenAI Python, Node.js, or cURL client to api.linknux.com/v1 and route requests across multiple upstream channels.' : '保持现有 OpenAI SDK、LangChain 或 cURL 调用方式不变，只需替换 Base URL 与 API Key，即可调用平台目录中的全部模型。' }}</p>
            </div>
            <div class="bento-topology" aria-hidden="true">
              <div class="topo-node topo-client">
                <span>CLIENT</span>
                <strong>OpenAI SDK</strong>
              </div>
              <div class="topo-arrow">→</div>
              <div class="topo-node topo-gateway">
                <span>GATEWAY</span>
                <strong>api.linknux.com/v1</strong>
              </div>
              <div class="topo-arrow">→</div>
              <div class="topo-targets">
                <span>GPT</span>
                <span>Claude</span>
                <span>Gemini</span>
                <span>DeepSeek</span>
              </div>
            </div>
          </article>

          <article class="bento-card bento-narrow">
            <div class="bento-copy">
              <span class="bento-tag">{{ isEnglish ? 'BILLING & AUDIT' : '透明账单' }}</span>
              <h3>{{ isEnglish ? 'Token-level cost visibility' : '逐笔可查的 Token 用量与成本明细' }}</h3>
              <p>{{ isEnglish ? 'Inspect prompt, completion, and cached tokens per request with published USD model rates and unified CNY wallet settlement.' : '每次请求自动记录输入、输出与缓存命中 Token 及 Trace ID，公开透明售价与钱包流水随时核对。' }}</p>
            </div>
            <div class="bento-meta-list">
              <div><span>{{ isEnglish ? 'Pricing unit' : '模型计价' }}</span><b>USD / 1M Tokens</b></div>
              <div><span>{{ isEnglish ? 'Traceability' : '审计追溯' }}</span><b>Trace ID + CSV</b></div>
              <div><span>{{ isEnglish ? 'Settlement' : '账本结算' }}</span><b>{{ isEnglish ? 'Unified Wallet' : '统一钱包账本' }}</b></div>
            </div>
          </article>

          <article class="bento-card bento-narrow">
            <div class="bento-copy">
              <span class="bento-tag">{{ isEnglish ? 'DEVELOPER TOOLS' : '研发工具' }}</span>
              <h3>{{ isEnglish ? 'Playground & Model Probe' : '在线调试与模型质量鉴别' }}</h3>
              <p>{{ isEnglish ? 'Verify prompts, inspect raw JSON responses, and run endpoint probes directly from your console before shipping to users.' : '无需编写脚本，直接在控制台选择 Key 与模型发起调试，实时查看原始 JSON 与单次费用，并支持对任意兼容端点执行探针鉴别。' }}</p>
            </div>
            <div class="bento-links">
              <button type="button" @click="router.push('/console/playground')">{{ isEnglish ? 'Open Playground →' : '打开在线调试 →' }}</button>
              <button type="button" @click="router.push('/console/model-probe')">{{ isEnglish ? 'Model Probe →' : '前往模型鉴别 →' }}</button>
            </div>
          </article>

          <article class="bento-card bento-wide">
            <div class="bento-copy">
              <span class="bento-tag">{{ isEnglish ? 'STUDIO & SUBSCRIPTIONS' : 'AI 创作与订阅' }}</span>
              <h3>{{ isEnglish ? 'Creative Studio & AI Subscriptions' : 'AI 创作工坊与自助订阅服务' }}</h3>
              <p>{{ isEnglish ? 'Generate videos from text, keyframes, or storyboards in Creative Studio, and manage AI subscription orders with downloadable invoices and receipts.' : '在灵感工坊中以一句话、首尾帧或分镜脚本生成视频；在 AI 订阅页统一查看服务、价格、库存与自动履约订单。' }}</p>
            </div>
            <div class="bento-links">
              <button type="button" @click="router.push('/studio')">{{ isEnglish ? 'Launch Creative Studio →' : '进入 AI 创作 →' }}</button>
              <button type="button" @click="router.push('/services')">{{ isEnglish ? 'Browse AI Subscriptions →' : '查看 AI 订阅 →' }}</button>
            </div>
          </article>
        </div>
      </div>
    </section>

    <section class="home-workflow">
      <div class="home-section-inner">
        <div class="home-section-head">
          <span class="section-eyebrow">{{ isEnglish ? 'QUICKSTART' : '三步接入' }}</span>
          <h2>{{ isEnglish ? 'From sign-up to first completion in minutes' : '三步完成首次 API 调用' }}</h2>
        </div>
        <div class="workflow-steps">
          <article v-for="step in workflowSteps" :key="step.num" class="workflow-step">
            <span class="step-num">{{ step.num }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.desc }}</p>
            <button type="button" class="step-link" @click="step.action()">{{ step.cta }} →</button>
          </article>
        </div>
      </div>
    </section>

    <section class="home-cta">
      <div class="home-section-inner">
        <div class="cta-card">
          <div>
            <h2>{{ isEnglish ? 'Ready to consolidate your AI model stack?' : '准备好接入统一 AI 网关了吗？' }}</h2>
            <p>{{ isEnglish ? 'Create an account to generate your API key, browse published model pricing, and start calling models immediately.' : '注册账号即可创建 API Key、查阅公开模型定价并在控制台在线调试。' }}</p>
          </div>
          <div class="cta-actions">
            <el-button type="primary" size="large" @click="openAuth('register')">{{ isEnglish ? 'Create free account' : '免费注册获取 Key' }}</el-button>
            <el-button size="large" @click="router.push('/docs')">{{ isEnglish ? 'Read documentation' : '阅读开发文档' }}</el-button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '@/utils/http'
import { isEnglish } from '@/i18n/locale'

type ModelSummary = { total: number; publisherCount: number }

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const summaryError = ref(false)
const total = ref<number | string>('—')
const publisherCount = ref<number | string>('—')
const activeSdk = ref<'curl' | 'python' | 'node'>('curl')
const copied = ref(false)
const endpointCopied = ref(false)

const sdkTabs = [
  { id: 'curl' as const, label: 'cURL' },
  { id: 'python' as const, label: 'Python' },
  { id: 'node' as const, label: 'Node.js' }
]

const providers = [
  { name: 'OpenAI', icon: '/openai-icon.svg' },
  { name: 'Anthropic', icon: '/model-icons/anthropic.svg' },
  { name: 'Google Gemini', icon: '/model-icons/gemini.svg' },
  { name: 'DeepSeek', icon: '/model-icons/deepseek.svg' },
  { name: 'Qwen', icon: '/model-icons/qwen.svg' },
  { name: 'Meta', icon: '/model-icons/meta.svg' },
  { name: 'Mistral', icon: '/model-icons/mistral.svg' },
  { name: 'xAI', icon: '/model-icons/xai.svg' },
  { name: 'NVIDIA', icon: '/model-icons/nvidia.svg' },
]

const snippets: Record<'curl' | 'python' | 'node', string> = {
  curl: `curl https://api.linknux.com/v1/chat/completions \\
  -H "Authorization: Bearer $LINKNUX_API_KEY" \\
  -H "Content-Type: application/json" \\
  -d '{
    "model": "gpt-4o",
    "stream": true,
    "messages": [{"role": "user", "content": "Hello Linknux"}]
  }'`,
  python: `from openai import OpenAI

client = OpenAI(
    api_key="sk-your-linknux-key",
    base_url="https://api.linknux.com/v1",
)
resp = client.chat.completions.create(
    model="gpt-4o",
    messages=[{"role": "user", "content": "Hello Linknux"}],
)
print(resp.choices[0].message.content)`,
  node: `import OpenAI from 'openai'

const client = new OpenAI({
  apiKey: process.env.LINKNUX_API_KEY,
  baseURL: 'https://api.linknux.com/v1',
})
const resp = await client.chat.completions.create({
  model: 'gpt-4o',
  messages: [{ role: 'user', content: 'Hello Linknux' }],
})
console.log(resp.choices[0].message.content)`
}

const activeSnippet = computed(() => snippets[activeSdk.value])

async function copyEndpoint() {
  try {
    await navigator.clipboard.writeText('https://api.linknux.com/v1')
    endpointCopied.value = true
    window.setTimeout(() => { endpointCopied.value = false }, 1800)
  } catch {
    endpointCopied.value = false
    ElMessage.error(isEnglish.value ? 'Copy failed' : '复制失败')
  }
}

async function copySnippet() {
  try {
    await navigator.clipboard.writeText(activeSnippet.value)
    copied.value = true
    window.setTimeout(() => { copied.value = false }, 1800)
  } catch {
    copied.value = false
    ElMessage.error(isEnglish.value ? 'Copy failed' : '复制失败')
  }
}

const hero = computed(() => isEnglish.value ? {
  title: 'One API. Every AI Model.',
  description: 'Access GPT, Claude, Gemini, DeepSeek, Qwen, GLM, Kimi and more through one OpenAI-compatible API.',
  promise: 'One API key. One endpoint. One bill.',
  primary: 'Get your API key',
  secondary: 'Explore models',
} : {
  title: '一个接口，万般智能。',
  description: '从 GPT、Claude、Gemini 到 DeepSeek、通义千问、智谱 GLM、Kimi，以 OpenAI 兼容协议接入不断生长的全球模型生态。',
  promise: '一把密钥，一个端点，一张清晰账单。',
  primary: '立即获取 API Key',
  secondary: '查看模型广场',
})

const heroFeatures = computed(() => isEnglish.value ? [
  { key: 'models', title: 'Multi-Model Access', meta: 'One schema across providers' },
  { key: 'routing', title: 'Unified Routing', meta: 'Managed upstream channels' },
  { key: 'billing', title: 'Usage Governance', meta: 'Per-request token & cost logs' },
  { key: 'team', title: 'Team Workspaces', meta: 'Personal & enterprise ready' },
] : [
  { key: 'models', title: '多模型接入', meta: '一次接入，全面覆盖' },
  { key: 'routing', title: '智能路由', meta: '自动选择最优渠道' },
  { key: 'billing', title: '用量治理', meta: '可视化成本与审计' },
  { key: 'team', title: '企业协作', meta: '支持个人与团队管理' },
])

const openAuth = (mode: 'login' | 'register') => router.replace({
  path: route.path,
  query: { ...route.query, auth: mode }
})

const workflowSteps = computed(() => isEnglish.value ? [
  { num: '01', title: 'Generate an API Key', desc: 'Create scoped keys in the user console with optional quotas and model permissions.', cta: 'Manage API Keys', action: () => openAuth('register') },
  { num: '02', title: 'Point Base URL to Linknux', desc: 'Set base_url to https://api.linknux.com/v1 in your existing OpenAI SDK or HTTP client.', cta: 'View SDK Docs', action: () => router.push('/docs') },
  { num: '03', title: 'Monitor Usage & Billing', desc: 'Track daily token consumption, trace IDs, wallet balance, and downloadable billing records.', cta: 'Explore Pricing', action: () => router.push('/pricing') },
] : [
  { num: '01', title: '创建专属 API Key', desc: '在控制台为不同环境或项目签发密钥，支持独立额度控制与随时禁用。', cta: '注册并创建 Key', action: () => openAuth('register') },
  { num: '02', title: '替换 Base URL 即可调用', desc: '在现有 OpenAI SDK 或客户端中填入 https://api.linknux.com/v1 与密钥即可发起请求。', cta: '查看接入文档', action: () => router.push('/docs') },
  { num: '03', title: '追踪用量与清晰账单', desc: '按日期、模型与 Key 实时查看输入/输出/缓存 Token 消耗与钱包扣费流水。', cta: '查看价格说明', action: () => router.push('/pricing') },
])

async function loadSummary() {
  loading.value = true
  summaryError.value = false
  try {
    const { data } = await http.get<ModelSummary>('/api/public/models/summary', { timeout: 5000 })
    total.value = data.total
    publisherCount.value = data.publisherCount
  } catch {
    total.value = publisherCount.value = '—'
    summaryError.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadSummary)
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
}

.home-section-inner {
  width: min(var(--lnx-content-width), calc(100% - 48px));
  margin-inline: auto;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  width: fit-content;
  margin-bottom: 18px;
  padding: 5px 12px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-pill, 999px);
  background: var(--lnx-surface);
  color: var(--lnx-text-regular);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.01em;
}

.hero-kicker-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lnx-success);
}

.hero-desc {
  margin: 0;
  color: var(--lnx-text-regular);
  font-size: 16px;
  line-height: 1.7;
  max-width: 54ch;
}

.hero-feature-svg {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface);
  color: var(--lnx-brand-600);
}

.hero-feature-svg svg {
  width: 17px;
  height: 17px;
}

.home-code-panel {
  background: var(--lnx-code-bg);
  color: var(--lnx-code-text);
  display: flex;
  flex-direction: column;
}

.home-endpoint-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  background: var(--lnx-code-surface, rgba(255, 255, 255, .03));
  border-bottom: 1px solid var(--lnx-code-line, rgba(255, 255, 255, .08));
  font-size: 12px;
}

.home-window-dots {
  display: inline-flex;
  gap: 5px;
  margin-right: 4px;
}

.home-window-dots i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: rgba(148, 163, 184, 0.32);
}

.home-endpoint-label {
  color: rgba(226, 234, 245, .64);
  font-weight: 600;
  white-space: nowrap;
}

.home-endpoint-bar code {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--lnx-code-text);
  font-family: var(--lnx-font-mono);
}

.home-code-tabs {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border-bottom: 1px solid var(--lnx-code-line, rgba(255, 255, 255, .08));
}

.home-code-tab-list {
  display: flex;
  gap: 6px;
}

.home-code-tab-list button,
.home-copy-btn {
  border: 1px solid rgba(226, 234, 245, .16);
  background: transparent;
  color: var(--lnx-code-text);
  font-size: 12px;
  font-weight: 600;
  padding: 5px 10px;
  border-radius: var(--lnx-radius-control);
  cursor: pointer;
}

.home-code-tab-list button:hover,
.home-copy-btn:hover {
  background: rgba(255, 255, 255, .09);
  border-color: rgba(226, 234, 245, .32);
}

.home-copy-btn.copied {
  border-color: var(--lnx-success);
  color: #6ee7b7;
}

.routing-retry-btn {
  margin-top: 2px;
  padding: 2px 8px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-link);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.home-code-tab-list button.active {
  background: var(--lnx-action);
  border-color: var(--lnx-action);
  color: var(--lnx-on-action);
}

.home-code-pre {
  margin: 0;
  padding: 16px 18px;
  overflow-x: auto;
  font-size: 13px;
  line-height: 1.65;
  font-family: var(--lnx-font-mono);
}

/* Ecosystem Strip */
.home-ecosystem {
  padding: 36px 0;
  border-top: 1px solid var(--lnx-line);
  border-bottom: 1px solid var(--lnx-line);
  background: var(--lnx-surface);
}

.ecosystem-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.ecosystem-label,
.section-eyebrow {
  display: inline-block;
  color: var(--lnx-brand-600);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.ecosystem-head p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 14px;
}

.ecosystem-logos {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.ecosystem-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 14px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.ecosystem-chip:hover {
  border-color: var(--lnx-line-strong);
  background: var(--lnx-surface);
}

.ecosystem-chip img {
  width: 18px;
  height: 18px;
  object-fit: contain;
  border-radius: 3px;
}

/* Bento Architecture Section */
.home-bento,
.home-workflow {
  padding: clamp(48px, 6vw, 80px) 0;
}

.home-workflow {
  border-top: 1px solid var(--lnx-line);
  background: var(--lnx-surface);
}

.home-section-head {
  max-width: 680px;
  margin-bottom: 32px;
}

.home-section-head h2 {
  margin: 8px 0 10px;
  font-size: clamp(24px, 2.6vw, 34px);
  line-height: 1.2;
  letter-spacing: -0.025em;
  color: var(--lnx-text);
}

.home-section-head p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 15px;
  line-height: 1.7;
}

.bento-grid {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  gap: 18px;
}

.bento-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 20px;
  padding: 26px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-lg, 12px);
  background: var(--lnx-surface);
  box-shadow: var(--lnx-shadow-card);
}

.bento-wide { grid-column: span 7; }
.bento-narrow { grid-column: span 5; }

.bento-tag {
  display: inline-block;
  margin-bottom: 10px;
  padding: 3px 9px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-pill, 999px);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-muted);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.bento-copy h3 {
  margin: 0 0 8px;
  font-size: 20px;
  line-height: 1.3;
  color: var(--lnx-text);
}

.bento-copy p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.65;
}

.bento-topology {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding: 16px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface-soft);
}

.topo-node {
  display: grid;
  gap: 2px;
  padding: 10px 14px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface);
}

.topo-node span {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--lnx-text-muted);
}

.topo-node strong {
  font-size: 13px;
  font-family: var(--lnx-font-mono);
  color: var(--lnx-text);
}

.topo-gateway {
  border-color: var(--lnx-brand-600);
  background: var(--lnx-brand-50);
}

.topo-gateway strong {
  color: var(--lnx-brand-700);
}

.topo-arrow {
  color: var(--lnx-text-muted);
  font-weight: 700;
}

.topo-targets {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.topo-targets span {
  padding: 5px 10px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface);
  color: var(--lnx-text-regular);
  font-size: 12px;
  font-weight: 600;
}

.bento-meta-list {
  display: grid;
  gap: 8px;
  padding-top: 14px;
  border-top: 1px solid var(--lnx-line);
}

.bento-meta-list > div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
}

.bento-meta-list span {
  color: var(--lnx-text-muted);
}

.bento-meta-list b {
  color: var(--lnx-text);
  font-family: var(--lnx-font-mono);
  font-size: 12px;
}

.bento-links {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--lnx-line);
}

.bento-links button,
.step-link {
  border: 0;
  padding: 0;
  background: transparent;
  color: var(--lnx-text-link);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.bento-links button:hover,
.step-link:hover {
  text-decoration: underline;
}

/* Workflow Steps */
.workflow-steps {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.workflow-step {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 24px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-lg, 12px);
  background: var(--lnx-bg);
}

.step-num {
  display: inline-grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface);
  color: var(--lnx-brand-600);
  font-family: var(--lnx-font-mono);
  font-size: 12px;
  font-weight: 700;
}

.workflow-step h3 {
  margin: 4px 0 0;
  font-size: 17px;
  color: var(--lnx-text);
}

.workflow-step p {
  margin: 0;
  flex: 1;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.65;
}

.workflow-step .step-link {
  align-self: flex-start;
  margin-top: 6px;
}

/* Bottom CTA Band */
.home-cta {
  padding: clamp(44px, 5vw, 72px) 0;
}

.cta-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  flex-wrap: wrap;
  padding: clamp(24px, 4vw, 40px);
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-lg, 12px);
  background: var(--lnx-surface);
  box-shadow: var(--lnx-shadow-card);
}

.cta-card h2 {
  margin: 0 0 8px;
  font-size: clamp(22px, 2.2vw, 28px);
  color: var(--lnx-text);
}

.cta-card p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 15px;
  max-width: 58ch;
}

.cta-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

#app .site-hero { min-height: auto !important; height: auto; padding-block: clamp(36px, 5.5vw, 76px); gap: clamp(24px, 4vw, 56px); }
#app .hero-product { align-self: center; padding: 0; overflow: hidden; border: 1px solid var(--lnx-line); border-radius: var(--lnx-radius-lg, 12px); box-shadow: var(--lnx-shadow-card); }
#app .hero-product .home-code-panel { border: 0; border-radius: 0; min-width: 0; }
#app .hero-product .home-code-pre { min-height: 14.5rem; max-height: 16.5rem; overflow: auto; color: var(--lnx-code-text); background: var(--lnx-code-bg); }
#app .routing-stats { margin: 0; min-height: 68px; grid-template-columns: repeat(3,minmax(0,1fr)); border: 0; border-top: 1px solid var(--lnx-line); border-radius: 0; background: var(--lnx-surface); }
#app .hero-copy h1 { font-size: clamp(34px, 4.1vw, 56px); line-height: 1.12; letter-spacing: -0.03em; white-space: normal; }
#app .hero-copy .hero-feature-grid article { box-shadow: none !important; border-radius: 0; border-width: 0 0 1px; background: transparent !important; }
#app .hero-product .home-code-pre, #app .hero-product .home-code-pre code { color: var(--lnx-code-text) !important; background: var(--lnx-code-bg) !important; }
#app .home-code-tabs { background: var(--lnx-code-bg); }
#app .home-code-tabs button { color: var(--lnx-code-text); }
#app .home-code-tabs button.active { background: var(--lnx-action); color: var(--lnx-on-action); }

@media (max-width: 960px) {
  .bento-wide,
  .bento-narrow {
    grid-column: span 12;
  }
  .workflow-steps {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 680px) {
  .home-section-inner {
    width: calc(100% - 32px);
  }
  .bento-card,
  .workflow-step {
    padding: 20px;
  }
}
</style>
