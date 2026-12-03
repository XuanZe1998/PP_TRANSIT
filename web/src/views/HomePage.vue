<template>
  <section class="site-hero">

    <div class="hero-copy">
      <h1>{{ hero.title }}</h1>
      <p>{{ hero.description }}</p>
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
        <article v-for="feature in heroFeatures" :key="feature.title">
          <b>{{ feature.icon }}</b>
          <p><strong>{{ feature.title }}</strong><small>{{ feature.meta }}</small></p>
        </article>
      </div>
    </div>

    <div class="hero-product" aria-label="Linknux product preview">
      <div class="home-code-panel">
        <div class="home-endpoint-bar">
          <span>Base URL</span>
          <code>https://api.linknux.com/v1</code>
          <button type="button" class="home-copy-btn" :class="{ copied: endpointCopied }" @click="copyEndpoint">{{ endpointCopied ? '已复制' : '复制' }}</button>
        </div>
        <div class="home-code-tabs">
          <div class="home-code-tab-list" role="tablist">
            <button v-for="tab in sdkTabs" :key="tab.id" type="button" role="tab" :aria-selected="activeSdk === tab.id" :class="{ active: activeSdk === tab.id }" @click="activeSdk = tab.id">{{ tab.label }}</button>
          </div>
          <button type="button" class="home-copy-btn" :class="{ copied }" @click="copySnippet">{{ copied ? '已复制' : '复制代码' }}</button>
        </div>
        <pre class="home-code-pre"><code>{{ activeSnippet }}</code></pre>
      </div>
      <div class="routing-stats">
        <p><strong>{{ loading ? '—' : total }}</strong><small>当前模型</small></p>
        <p><strong>{{ loading ? '—' : publisherCount }}</strong><small>模型厂商</small></p>
        <p>
          <strong>API</strong>
          <small v-if="!summaryError">统一协议接入</small>
          <button v-else type="button" class="routing-retry-btn" @click="loadSummary">重试</button>
        </p>
      </div>
    </div>

  </section>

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
    ElMessage.error('复制失败')
  }
}

async function copySnippet() {
  try {
    await navigator.clipboard.writeText(activeSnippet.value)
    copied.value = true
    window.setTimeout(() => { copied.value = false }, 1800)
  } catch {
    copied.value = false
    ElMessage.error('复制失败')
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

const heroFeatures = [
  { icon: 'ϟ', title: '多模型接入', meta: '一次接入，全面覆盖' },
  { icon: '◎', title: '智能路由', meta: '自动选择最优模型' },
  { icon: '▥', title: '用量治理', meta: '可视化成本与分析' },
  { icon: '♧', title: '企业协作', meta: '让团队高效共创' }
]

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
.home-code-panel {
  background: var(--lnx-code-bg);
  color: var(--lnx-code-text);
  border-radius: 12px;
  border: 1px solid var(--lnx-line);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.home-endpoint-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 14px;
  background: rgba(255, 255, 255, .04);
  border-bottom: 1px solid rgba(255, 255, 255, .08);
  font-size: 12px;
}

.home-endpoint-bar span {
  color: rgba(226, 234, 245, .68);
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
  border-bottom: 1px solid rgba(255, 255, 255, .08);
}

.home-code-tab-list {
  display: flex;
  gap: 6px;
}

.home-code-tab-list button,
.home-copy-btn {
  border: 1px solid rgba(226, 234, 245, .18);
  background: transparent;
  color: var(--lnx-code-text);
  font-size: 12px;
  font-weight: 600;
  padding: 5px 10px;
  border-radius: var(--lnx-radius-control);
  cursor: pointer;
  transition: background-color .16s ease, border-color .16s ease, color .16s ease;
}

.home-code-tab-list button:hover,
.home-copy-btn:hover {
  background: rgba(255, 255, 255, .1);
  border-color: rgba(226, 234, 245, .36);
}

.home-code-tab-list button:focus-visible,
.home-copy-btn:focus-visible,
.routing-retry-btn:focus-visible {
  outline: 2px solid var(--lnx-brand-500);
  outline-offset: 2px;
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
  border-color: var(--lnx-line-strong);
  color: var(--lnx-on-action);
}

.home-code-pre {
  margin: 0;
  padding: 16px 18px;
  overflow-x: auto;
  font-size: 13px;
  line-height: 1.6;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

#app .site-hero { min-height: auto !important; height: auto; padding-block: clamp(32px, 6vw, 80px); gap: clamp(20px, 4vw, 56px); }
#app .hero-product { align-self: center; padding: 0; overflow: hidden; border: 1px solid var(--lnx-line); border-radius: var(--lnx-radius-card); box-shadow: none; }
#app .hero-product .home-code-panel { border: 0; border-radius: 0; min-width: 0; }
#app .hero-product .home-code-pre { min-height: 14rem; max-height: 16rem; overflow: auto; color: var(--lnx-code-text); background: var(--lnx-code-bg); }
#app .routing-stats { margin: 0; min-height: 64px; grid-template-columns: repeat(3,minmax(0,1fr)); border: 0; border-top: 1px solid var(--lnx-line); border-radius: 0; }
#app .hero-copy h1 { font-size: clamp(32px, 3.9vw, 58px); line-height: 1.14; white-space: normal; }
#app .hero-copy .hero-feature-grid article { box-shadow: none !important; border-radius: 0; border-width: 0 0 1px; background: transparent !important; }
#app .hero-product .home-code-pre, #app .hero-product .home-code-pre code { color: var(--lnx-code-text) !important; background: var(--lnx-code-bg) !important; }
#app .home-code-tabs { background: var(--lnx-code-bg); }
#app .home-code-tabs button { color: var(--lnx-code-text); }
#app .home-code-tabs button.active { background: var(--lnx-action); color: var(--lnx-on-action); }
</style>
