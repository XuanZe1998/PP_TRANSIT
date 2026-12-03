<template>
  <section class="model-detail-page">
    <nav class="detail-breadcrumb" aria-label="Breadcrumb">
      <button type="button" @click="router.push('/market')">← 返回模型广场</button>
      <span>/</span>
      <strong>{{ modelId }}</strong>
    </nav>

    <div v-if="loading" class="detail-card"><el-skeleton :rows="5" animated /></div>
    <div v-else-if="loadFailed" class="detail-card" role="alert">
      <p>读取列表失败</p>
      <el-button @click="retryVersion++">重试</el-button>
    </div>
    <div v-else-if="!model" class="detail-card detail-empty">
      <h1>未找到该模型</h1>
      <p>模型 {{ modelId }} 当前未上架或已更名，请前往模型广场查看最新在售目录。</p>
      <el-button type="primary" @click="router.push('/market')">浏览模型广场</el-button>
    </div>
    <template v-else>
      <header class="detail-card detail-hero">
        <div class="detail-hero-main">
          <div class="detail-badges">
            <span class="detail-badge primary">{{ model.publisherName || 'AI Model' }}</span>
            <span class="detail-badge">{{ model.capability || 'TEXT' }}</span>
            <span class="detail-badge">{{ model.pricingUnit || 'TOKEN' }}</span>
          </div>
          <h1>{{ model.publicName }}</h1>
          <p class="detail-summary">通过 Linknux 统一 OpenAI 兼容端点调用 {{ model.publicName }}，实时按实际用量与定价快照结算。</p>
        </div>
        <div class="detail-hero-actions">
          <el-button type="primary" @click="openPlayground">在线调试该模型</el-button>
          <el-button @click="router.push('/docs')">查看接入文档</el-button>
        </div>
      </header>

      <div class="detail-grid">
        <article class="detail-card">
          <h2>公开计费标准</h2>
          <dl class="detail-spec-list">
            <div><dt>计费单位</dt><dd>{{ model.pricingUnit || 'TOKEN' }}</dd></div>
            <div v-if="model.minInputPricePerMillion != null"><dt>输入价格（每百万 Token）</dt><dd>{{ formatCurrencyValue(model.minInputPricePerMillion) }}</dd></div>
            <div v-if="model.minOutputPricePerMillion != null"><dt>输出价格（每百万 Token）</dt><dd>{{ formatCurrencyValue(model.minOutputPricePerMillion) }}</dd></div>
            <div v-if="model.minCachedPricePerMillion != null"><dt>缓存读取（每百万 Token）</dt><dd>{{ formatCurrencyValue(model.minCachedPricePerMillion) }}</dd></div>
            <div v-if="model.saleUnitPrice != null"><dt>按单位单价</dt><dd>{{ formatCurrencyValue(model.saleUnitPrice) }} / {{ model.pricingUnit }}</dd></div>
            <div><dt>支持协议</dt><dd>{{ protocolLabel }}</dd></div>
          </dl>
        </article>

        <article class="detail-card detail-code-card">
          <div class="detail-code-head">
            <h2>快速调用示例</h2>
            <button type="button" class="detail-copy-btn" @click="copyCode">{{ copied ? '已复制' : '复制 cURL' }}</button>
          </div>
          <pre class="detail-pre"><code>{{ curlSnippet }}</code></pre>
        </article>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { normalizePublicModel, type PublicModelOffer } from '@/utils/modelMarket'
import { formatCurrencyValue } from '@/utils/money'
import http from '@/utils/http'
import { setModelDetailMetadata } from '@/seo/metadata'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const retryVersion = ref(0)
const loadFailed = ref(false)
const copied = ref(false)
const model = ref<ReturnType<typeof normalizePublicModel> | null>(null)

const modelId = computed(() => {
  const raw = route.params.model
  return Array.isArray(raw) ? raw.join('/') : String(raw || '')
})

const protocolLabel = computed(() => {
  const list = model.value?.protocols
  return typeof list === 'string' && list.trim() ? list : 'OpenAI Chat Completions'
})

const curlSnippet = computed(() => `curl https://api.linknux.com/v1/chat/completions \\
  -H "Authorization: Bearer $LINKNUX_API_KEY" \\
  -H "Content-Type: application/json" \\
  -d '{
    "model": "${modelId.value}",
    "stream": true,
    "messages": [{"role": "user", "content": "Hello"}]
  }'`)

async function copyCode() {
  try {
    await navigator.clipboard.writeText(curlSnippet.value)
    copied.value = true
    window.setTimeout(() => { copied.value = false }, 1800)
  } catch {
    copied.value = false
    ElMessage.error('复制失败')
  }
}

function openPlayground() {
  router.push({ path: '/console/playground', query: { model: modelId.value } })
}

async function loadModel(id: string, current: () => boolean) {
  loading.value = true
  loadFailed.value = false
  try {
    const size = 50
    for (let page = 1; current(); page++) {
      const { data } = await http.get<{ total: number; items: PublicModelOffer[] }>('/api/public/models', {
        params: { query: id, page, size }, timeout: 8000
      })
      if (!current()) return
      const matched = data.items.map(normalizePublicModel).find(item => item.publicName.toLowerCase() === id.toLowerCase())
      if (matched) {
        model.value = matched
        setModelDetailMetadata(matched.publicName, matched.publisherName || 'AI Model',
          `在 Linknux 调用 ${matched.publicName} API：查看实时透明定价、支持协议与 OpenAI 兼容调用示例。`)
        return
      }
      if (!data.items.length || page * size >= data.total) break
    }
    if (current()) model.value = null
  } catch {
    if (current()) loadFailed.value = true
  } finally {
    if (current()) loading.value = false
  }
}

watch([modelId, retryVersion], ([id], _, onCleanup) => {
  let current = true
  onCleanup(() => { current = false })
  void loadModel(id, () => current)
}, { immediate: true })
</script>

<style scoped>
.model-detail-page {
  max-width: var(--lnx-content-width, 1248px);
  margin: 0 auto;
  padding: 28px 32px 56px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.detail-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--lnx-text-muted);
}

.detail-breadcrumb button {
  border: 0;
  background: transparent;
  color: var(--lnx-brand-600);
  cursor: pointer;
  padding: 0;
  font-size: 13px;
}

.detail-card {
  background: var(--lnx-surface);
  border: 1px solid var(--lnx-line);
  border-radius: 12px;
  padding: 22px 24px;
}

.detail-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.detail-badges {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.detail-badge {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--lnx-surface-muted);
  color: var(--lnx-text-regular);
}

.detail-badge.primary {
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
}

.detail-hero h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--lnx-text);
}

.detail-summary {
  margin: 0;
  font-size: 14px;
  color: var(--lnx-text-muted);
}

.detail-hero-actions {
  display: flex;
  gap: 10px;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr);
  gap: 18px;
}

.detail-card h2 {
  margin: 0 0 14px;
  font-size: 16px;
  color: var(--lnx-text);
}

.detail-spec-list {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.detail-spec-list > div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--lnx-line);
  font-size: 14px;
}

.detail-spec-list dt {
  color: var(--lnx-text-muted);
}

.detail-spec-list dd {
  margin: 0;
  font-weight: 600;
  color: var(--lnx-text);
}

.detail-code-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.detail-code-head h2 {
  margin: 0;
}

.detail-copy-btn {
  border: 1px solid var(--lnx-line);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-regular);
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 7px;
  cursor: pointer;
}

.detail-pre {
  margin: 0;
  padding: 16px;
  border-radius: 10px;
  background: var(--lnx-code-bg, var(--lnx-code-bg));
  color: var(--lnx-code-text, var(--lnx-text));
  overflow-x: auto;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 900px) {
  .model-detail-page {
    padding: 20px 16px 40px;
  }
  .detail-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
