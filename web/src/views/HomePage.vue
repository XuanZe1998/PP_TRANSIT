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

@media (max-width: 600px) {
  .home-endpoint-bar {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 4px 8px;
  }

  .home-window-dots { display: none; }
  .home-endpoint-bar code { grid-column: 1; }
  .home-endpoint-bar .home-copy-btn { grid-area: 1 / 2 / 3 / 3; white-space: nowrap; }
}

</style>
