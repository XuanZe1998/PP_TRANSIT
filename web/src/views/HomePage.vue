<template>
  <div class="home-page">
    <section class="site-hero">
      <div class="hero-copy">
        <p class="spatial-eyebrow">SPATIAL AI GATEWAY</p>
        <h1 :aria-label="hero.title"><span v-for="line in heroLines" :key="line">{{ line }}</span></h1>
        <p class="hero-desc">{{ hero.description }}</p>
        <p class="hero-promise">{{ hero.promise }}</p>
        <div class="hero-actions">
          <el-button class="hero-primary" type="primary" size="large" @click="openAuth('register')">
            {{ hero.primary }} <span aria-hidden="true">→</span>
          </el-button>
          <el-button class="hero-secondary" size="large" @click="router.push('/market')">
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
            <p><strong>{{ feature.title }}</strong></p>
          </article>
        </div>
      </div>

      <div class="gateway-preview" aria-label="Linknux product preview">
        <img class="gateway-art" src="/brand/art/gateway.webp" width="1050" height="440" alt="" fetchpriority="high" />
        <div class="home-code-panel">
          <div class="home-endpoint-bar">
            <span class="home-endpoint-label">Base URL</span>
            <code>https://api.linknux.com/v1</code>
            <button type="button" class="home-copy-btn" :class="{ copied: endpointCopied }" @click="copyEndpoint">{{ endpointCopied ? (isEnglish ? 'Copied' : '已复制') : (isEnglish ? 'Copy' : '复制') }}</button>
            <div class="routing-stats">
              <span>{{ isEnglish ? 'Models' : '模型数' }} <strong>{{ loading ? '—' : total }}</strong></span>
              <span>{{ isEnglish ? 'Providers' : '提供方' }} <strong>{{ loading ? '—' : publisherCount }}</strong></span>
              <button v-if="summaryError" type="button" @click="loadSummary">{{ isEnglish ? 'Retry' : '重试' }}</button>
            </div>
          </div>
          <div class="home-code-tabs">
            <div class="home-code-tab-list" role="tablist">
              <button v-for="tab in sdkTabs" :key="tab.id" type="button" role="tab" :aria-selected="activeSdk === tab.id" :class="{ active: activeSdk === tab.id }" @click="activeSdk = tab.id">{{ tab.label }}</button>
            </div>
            <button type="button" class="home-copy-btn" :class="{ copied }" @click="copySnippet">{{ copied ? (isEnglish ? 'Copied' : '已复制') : (isEnglish ? 'Copy code' : '复制代码') }}</button>
          </div>
          <pre class="home-code-pre"><code><span v-for="(line, index) in snippetLines" :key="index" class="home-code-line"><span aria-hidden="true" class="home-line-number">{{ index + 1 }}</span><span v-for="(part, partIndex) in line" :key="partIndex" :class="{ 'home-code-literal': partIndex % 2 === 1 }">{{ part }}</span></span></code></pre>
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

const snippetLines = computed(() => activeSnippet.value.split('\n').map(line =>
  line.split(/("[^"]*"|'[^']*'|\b(?:const|from|import|await|new|true)\b)/g)
))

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
  description: '通过一个 OpenAI 兼容接口，接入 GPT、Claude、Gemini 和 DeepSeek。',
  promise: '一把密钥，一个端点，一张清晰账单。',
  primary: '立即获取 API Key',
  secondary: '查看模型广场',
})

const heroLines = computed(() => isEnglish.value ? ['One API.', 'Every AI Model.'] : ['一个接口，', '万般智能。'])

const heroFeatures = computed(() => isEnglish.value ? [
  { key: 'models', title: 'Multi-Model Access' },
  { key: 'routing', title: 'Unified Routing' },
  { key: 'billing', title: 'Usage Governance' },
  { key: 'team', title: 'Team Workspaces' },
] : [
  { key: 'models', title: '多模型接入' },
  { key: 'routing', title: '智能路由' },
  { key: 'billing', title: '用量治理' },
  { key: 'team', title: '企业协作' },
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

<style src="../styles/home.css"></style>
