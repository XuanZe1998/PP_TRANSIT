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
        <div class="home-code-tabs">
          <div class="home-code-tab-list" role="tablist">
            <button v-for="tab in sdkTabs" :key="tab.id" type="button" role="tab" :aria-selected="activeSdk === tab.id" :class="{ active: activeSdk === tab.id }" @click="activeSdk = tab.id">{{ tab.label }}</button>
          </div>
          <button type="button" class="home-copy-btn" @click="copySnippet">{{ copied ? '已复制' : '复制代码' }}</button>
        </div>
        <pre class="home-code-pre"><code>{{ activeSnippet }}</code></pre>
      </div>
      <div class="routing-stats">
        <p><strong>{{ loading ? '—' : total }}</strong><small>当前模型</small></p>
        <p><strong>{{ loading ? '—' : publisherCount }}</strong><small>模型厂商</small></p>
        <p><strong>API</strong><small>统一协议接入</small></p>
      </div>
    </div>

  </section>

  <section class="home-commercial-band" aria-label="热门模型与透明计费">
    <div class="home-band-head">
      <div>
        <h2>真实可用模型与透明价格</h2>
        <p>所有在售模型均实时同步上游可用状态与定价快照，按实际 Token 或调用量计费。</p>
      </div>
      <el-button @click="router.push('/market')">浏览全部模型 →</el-button>
    </div>
    <el-skeleton v-if="modelsLoading" :rows="2" animated />
    <el-alert v-else-if="modelError" type="error" :closable="false" title="读取列表失败">
      <el-button text @click="loadModels">重试</el-button>
    </el-alert>
    <div v-else-if="featuredModels.length" class="home-model-grid">
      <RouterLink v-for="item in featuredModels" :key="JSON.stringify([item.publicName, item.pricingUnit])" class="home-section-card home-model-card" :to="`/market/${encodeURIComponent(item.publicName)}`">
        <div class="home-model-top">
          <strong>{{ item.publicName }}</strong>
          <span class="home-model-badge">{{ item.publisherName || 'Model' }}</span>
        </div>
        <p class="home-model-meta">{{ item.capability || 'TEXT' }} · {{ item.pricingUnit || 'TOKEN' }}</p>
        <div class="home-model-price">
          <span>{{ priceLabel(item) }}</span>
          <small>查看详情 →</small>
        </div>
      </RouterLink>
    </div>
    <div v-else class="home-section-card home-empty-strip">
      <span>前往模型广场查看当前已上架的完整模型目录与实时定价。</span>
      <el-button type="primary" plain @click="router.push('/market')">进入模型广场</el-button>
    </div>
    <ListPagination v-if="modelTotal" v-model:page="modelPage" v-model:size="modelSize" :total="modelTotal"
      :allow-all="false" list-id="HomePage-1" @change="loadModels" />
  </section>

  <section class="home-commercial-band" aria-label="三步快速接入">
    <div class="home-band-head">
      <div>
        <h2>30 秒完成 OpenAI 协议接入</h2>
        <p>无需改造现有业务代码，只需替换 Base URL 与 API Key 即可调用多供应商模型。</p>
      </div>
      <div class="home-band-actions">
        <el-button @click="router.push('/docs')">阅读完整文档</el-button>
        <el-button type="primary" @click="openAuth('register')">创建 API Key</el-button>
      </div>
    </div>
    <div class="home-quickstart-grid">
      <ol class="home-steps">
        <li class="home-section-card">
          <b>01</b>
          <div>
            <strong>注册并获取密钥</strong>
            <p>在用户工作台创建支持模型白名单、IP 白名单和额度上限的专属 API Key。</p>
          </div>
        </li>
        <li class="home-section-card">
          <b>02</b>
          <div>
            <strong>替换接口端点</strong>
            <p>将官方 SDK 的 Base URL 指向 https://api.linknux.com/v1，兼容流式输出与工具调用。</p>
          </div>
        </li>
        <li class="home-section-card">
          <b>03</b>
          <div>
            <strong>实时监控用量与账单</strong>
            <p>逐请求记录输入/输出/缓存 Token 与人民币结算明细，支持企业团队额度分配。</p>
          </div>
        </li>
      </ol>

    </div>
  </section>

  <section class="home-commercial-band home-faq-band" aria-label="常见问题">
    <div class="home-band-head">
      <div>
        <h2>常见问题</h2>
        <p>关于协议兼容、计费透明度、并发路由与企业账户的核心说明。</p>
      </div>
    </div>
    <div class="home-faq-grid">
      <article v-for="faq in faqs" :key="faq.q" class="home-section-card home-faq-card">
        <h3>{{ faq.q }}</h3>
        <p>{{ faq.a }}</p>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ListPagination from '@/components/ListPagination.vue'
import { normalizePublicModel, type PublicModelOffer } from '@/utils/modelMarket'
import { formatCurrencyValue } from '@/utils/money'
import http from '@/utils/http'
import { isEnglish } from '@/i18n/locale'

type ModelSummary = { total: number; publisherCount: number }
type FeaturedModel = ReturnType<typeof normalizePublicModel>

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const total = ref<number | string>('—')
const publisherCount = ref<number | string>('—')
const featuredModels = ref<FeaturedModel[]>([])
const activeSdk = ref<'curl' | 'python' | 'node'>('curl')
const copied = ref(false)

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

const faqs = [
  {
    q: '支持哪些模型协议与多模态能力？',
    a: '统一兼容 OpenAI Chat Completions、Responses、Anthropic Messages 与 Gemini 协议，覆盖文本对话、深度推理、视觉理解、图像生成、语音与向量模型。'
  },
  {
    q: '计费如何保证透明与资金安全？',
    a: '每次请求在调用前预占额度，完成后按上游实际返回 Token 与定价快照原子结算，多退少补；支持输入、输出、缓存读取与缓存写入分项计费。'
  },
  {
    q: '高并发场景下如何保障可用性？',
    a: '网关支持多渠道优先级与加权路由、熔断冷却与首包前故障转移；流式输出一旦向客户端发出首包即锁定当前渠道，杜绝内容混乱与重复扣费。'
  },
  {
    q: '是否支持团队与企业级权限管理？',
    a: '支持 API Key 级模型白名单、IP 白名单、独立配额上限及企业组织金库与成员额度分配，所有消费与账单均可导出核对。'
  }
]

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

const modelPage = ref(1)
const modelSize = ref(10)
const modelTotal = ref(0)
const modelsLoading = ref(true)
const modelError = ref(false)
let requestVersion = 0

function priceLabel(item: FeaturedModel) {
  const input = item.minInputPricePerMillion
  const output = item.minOutputPricePerMillion
  if (item.pricingUnit === 'TOKEN' && input != null && output != null)
    return `${formatCurrencyValue(input)} / ${formatCurrencyValue(output)} · 1M`
  return item.saleUnitPrice == null ? '查看实时定价' : `${formatCurrencyValue(item.saleUnitPrice)} / ${item.pricingUnit}`
}

async function loadModels() {
  const version = ++requestVersion
  modelsLoading.value = true
  modelError.value = false
  try {
    const { data } = await http.get<{ items: PublicModelOffer[]; total: number }>('/api/public/models', {
      params: { page: modelPage.value, size: modelSize.value }, timeout: 5000
    })
    if (version !== requestVersion) return
    featuredModels.value = data.items.map(normalizePublicModel).filter(item => item.publicName)
    modelTotal.value = data.total
  } catch {
    if (version === requestVersion) modelError.value = true
  } finally {
    if (version === requestVersion) modelsLoading.value = false
  }
}

onMounted(async () => {
  void loadModels()
  loading.value = true
  try {
    const { data } = await http.get<ModelSummary>('/api/public/models/summary', { timeout: 5000 })
    total.value = data.total
    publisherCount.value = data.publisherCount
  } catch {
    total.value = publisherCount.value = '—'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.home-commercial-band {
  max-width: var(--lnx-content-width, 1248px);
  margin: 0 auto;
  padding: 40px 32px;
}

.home-band-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.home-band-head h2 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
  color: var(--lnx-text);
  letter-spacing: -0.02em;
}

.home-band-head p {
  margin: 0;
  font-size: 14px;
  color: var(--lnx-text-muted);
}

.home-band-actions {
  display: flex;
  gap: 10px;
}

.home-section-card {
  background: var(--lnx-surface);
  border: 1px solid var(--lnx-line);
  border-radius: 12px;
  padding: 18px 20px;
}

.home-model-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.home-model-card {
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.home-model-card { text-decoration: none; color: inherit; min-width: 0; }
.home-model-card:hover {
  border-color: var(--lnx-brand-500);
}

.home-model-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.home-model-top strong {
  font-size: 15px;
  color: var(--lnx-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.home-model-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
  flex-shrink: 0;
}

.home-model-meta {
  margin: 0;
  font-size: 12px;
  color: var(--lnx-text-muted);
}

.home-model-price {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
  padding-top: 10px;
  border-top: 1px solid var(--lnx-line);
  font-size: 13px;
  font-weight: 600;
  color: var(--lnx-text);
}

.home-model-price small {
  font-weight: 500;
  color: var(--lnx-brand-600);
}

.home-empty-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  color: var(--lnx-text-regular);
}

.home-quickstart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr);
  gap: 18px;
  align-items: stretch;
}

.home-steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.home-steps li {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.home-steps b {
  font-size: 12px;
  font-weight: 700;
  color: var(--lnx-brand-600);
  background: var(--lnx-brand-50);
  padding: 4px 8px;
  border-radius: 8px;
  flex-shrink: 0;
}

.home-steps strong {
  display: block;
  font-size: 15px;
  color: var(--lnx-text);
  margin-bottom: 4px;
}

.home-steps p {
  margin: 0;
  font-size: 13px;
  line-height: 1.55;
  color: var(--lnx-text-muted);
}

.home-code-panel {
  background: var(--lnx-code-bg, var(--lnx-code-bg));
  color: var(--lnx-code-text, var(--lnx-text));
  border-radius: 12px;
  border: 1px solid var(--lnx-line);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.home-code-tabs {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border-bottom: 1px solid color-mix(in srgb, var(--lnx-line) 8%, transparent);
}

.home-code-tab-list {
  display: flex;
  gap: 6px;
}

.home-code-tab-list button,
.home-copy-btn {
  border: 1px solid color-mix(in srgb, var(--lnx-line) 14%, transparent);
  background: transparent;
  color: var(--lnx-text-muted);
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 7px;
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

.home-faq-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.home-faq-card h3 {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--lnx-text);
}

.home-faq-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--lnx-text-muted);
}

@media (max-width: 960px) {
  .home-model-grid,
  .home-quickstart-grid,
  .home-faq-grid {
    grid-template-columns: 1fr;
  }
  .home-commercial-band {
    padding: 28px 16px;
  }
}

#app .site-hero { min-height: auto !important; height: auto; padding-block: clamp(32px, 6vw, 80px); gap: clamp(20px, 4vw, 56px); }
#app .hero-product { align-self: center; padding: 0; overflow: hidden; border: 1px solid var(--lnx-line); border-radius: var(--lnx-radius-card); box-shadow: none; }
#app .hero-product .home-code-panel { border: 0; border-radius: 0; min-width: 0; }
#app .hero-product .home-code-pre { min-height: 14rem; max-height: 16rem; overflow: auto; color: var(--lnx-code-text); background: var(--lnx-code-bg); }
#app .routing-stats { margin: 0; min-height: 64px; grid-template-columns: repeat(3,minmax(0,1fr)); border: 0; border-top: 1px solid var(--lnx-line); border-radius: 0; }
#app .home-quickstart-grid { display: block; }
#app .home-steps { grid-template-columns: repeat(3,minmax(0,1fr)); }
@media (max-width: 760px) { #app .home-steps { grid-template-columns: 1fr; } }

#app .hero-copy h1 { font-size: clamp(32px, 3.9vw, 58px); line-height: 1.14; white-space: normal; }
#app .hero-copy .hero-feature-grid article { box-shadow: none !important; border-radius: 0; border-width: 0 0 1px; background: transparent !important; }
#app .hero-product .home-code-pre, #app .hero-product .home-code-pre code { color: var(--lnx-code-text) !important; background: var(--lnx-code-bg) !important; }
#app .home-code-tabs { background: var(--lnx-code-bg); }
#app .home-code-tabs button { color: var(--lnx-code-text); }
#app .home-code-tabs button.active { background: var(--lnx-action); color: var(--lnx-on-action); }
</style>
