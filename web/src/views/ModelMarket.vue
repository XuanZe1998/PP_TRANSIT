<template>
  <section class="site-section market-page">
    <div class="market-hero">
      <div class="market-hero-copy">
        <h1>模型广场</h1>
        <p>按发布方、模型能力和公开定价查找模型。</p>
      </div>
      <img src="/art/catalog-chip.webp" alt="" class="catalog-art" />
    </div>

    <div v-if="error" class="market-fallback-note" role="alert">{{ error }}</div>
    <div ref="resultsElement" class="market-catalog">
      <div class="market-toolbar">
          <el-input v-model="filters.query" clearable placeholder="搜索模型名称或发布方" class="market-search" :prefix-icon="Search" />
          <el-select v-model="filters.sort" class="market-select" aria-label="排序方式">
            <el-option label="优先级（高到低）" value="priority" />
            <el-option label="价格（低到高）" value="price_asc" />
            <el-option label="价格（高到低）" value="price_desc" />
            <el-option label="名称升序" value="name_asc" />
            <el-option label="名称降序" value="name_desc" />
            <el-option label="最近核价" value="recent" />
          </el-select>
          <div class="market-view-toggle" role="group" aria-label="视图切换">
            <button type="button" :aria-pressed="viewMode === 'cards'" :class="{ active: viewMode === 'cards' }" @click="viewMode = 'cards'">卡片</button>
            <button type="button" :aria-pressed="viewMode === 'table'" :class="{ active: viewMode === 'table' }" @click="viewMode = 'table'">表格</button>
          </div>
          <el-button class="market-mobile-filter" :disabled="!hasFacetOptions" @click="filtersOpen = true">筛选</el-button>
          <el-button class="market-refresh" aria-label="刷新" title="刷新" :icon="Refresh" :loading="loading" @click="fetchCatalog" />
      </div>

      <div v-if="activeFilters.length" class="market-active-filters">
        <span>已选条件</span><button v-for="item in activeFilters" :key="`${item.key}-${item.value}`" type="button" @click="toggleFacet(item.key, item.value)">{{ item.label }} ×</button>
      </div>

      <div class="market-catalog-shell" :class="{ 'catalog-without-filters': !hasFacetOptions }">
        <aside v-if="hasFacetOptions" class="market-filter-panel" :style="{ height: marketResultsHeight ? `${marketResultsHeight}px` : undefined }">
          <header><div><span class="market-filter-icon">≡</span><h2>筛选</h2></div><button type="button" :disabled="!hasFilters" @click="clearFilters">重置</button></header>
          <div v-for="group in facetGroups" v-show="group.options.length" :key="group.key" class="market-filter-group">
            <h3>{{ group.title }}</h3>
            <div class="market-filter-options text-only">
              <button v-for="option in group.options" :key="option.value" type="button"
                :class="{ active: group.selected.includes(option.value) }" :aria-pressed="group.selected.includes(option.value)"
                @click="toggleFacet(group.key, option.value)">
                <span><em>{{ option.label }}</em></span><b>{{ option.count }}</b>
              </button>
            </div>
          </div>
        </aside>

        <el-drawer v-model="filtersOpen" title="筛选模型" direction="ltr" size="min(360px, 88vw)" class="market-filter-drawer">
          <div v-for="group in facetGroups" v-show="group.options.length" :key="group.key" class="market-filter-group">
            <h3>{{ group.title }}</h3>
            <div class="market-filter-options text-only">
              <button v-for="option in group.options" :key="option.value" type="button"
                :class="{ active: group.selected.includes(option.value) }" :aria-pressed="group.selected.includes(option.value)"
                @click="toggleFacet(group.key, option.value)">
                <span><em>{{ option.label }}</em></span><b>{{ option.count }}</b>
              </button>
            </div>
          </div>
          <template #footer><el-button :disabled="!hasFilters" @click="clearFilters">清空筛选</el-button><el-button type="primary" @click="filtersOpen = false">查看 {{ total }} 个模型</el-button></template>
        </el-drawer>

        <div ref="marketResultsElement" class="market-results">

        <div v-if="loading && !models.length" class="market-grid">
          <article v-for="index in 6" :key="index" class="market-card"><el-skeleton :rows="6" animated /></article>
        </div>
        <div v-else-if="models.length && viewMode === 'table'" class="market-table-wrap">
          <PagedTable :data="models" style="width: 100%" list-id="ModelMarket-table" pagination="external">
            <el-table-column label="模型" min-width="220">
              <template #default="{ row }">
                <div class="market-table-model">
                  <span class="market-publisher-icon"><img v-if="publisherIcon(row.publisherCode)" :src="publisherIcon(row.publisherCode)" :alt="`${row.publisherName} 图标`" /><span v-else class="market-publisher-fallback">{{ (row.publisherName || '未').slice(0, 1) }}</span></span>
                  <div>
                    <RouterLink :to="'/market/' + encodeURIComponent(row.publicName)" class="market-table-link">{{ row.displayName || row.upstreamModelName || row.publicName }}</RouterLink>
                    <span>{{ row.publisherName || '未声明' }}</span>
                    <small>{{ row.publicName }}</small>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型 / 能力" min-width="150">
              <template #default="{ row }">{{ categoryLabel(row.category) }} · {{ capabilityLabel(row.capability) }}</template>
            </el-table-column>
            <el-table-column label="公开定价" min-width="200">
              <template #default="{ row }"><ModelSalePricing :model="row" :rebate-bps="customerRebateBps" compact public-only /></template>
            </el-table-column>
            <el-table-column label="操作" width="198" fixed="right">
              <template #default="{ row }">
                <RouterLink :to="'/market/' + encodeURIComponent(row.publicName)" class="market-table-link">查看详情</RouterLink>
                <el-button link size="small" @click="copyModel(row.publicName)">复制</el-button>
                <el-button link type="primary" size="small" @click="callModel(row)">立即调用</el-button>
              </template>
            </el-table-column>
          </PagedTable>
        </div>
        <div v-else-if="models.length" class="market-grid">
          <article v-for="model in models" :key="JSON.stringify([model.publicName,model.pricingUnit])" class="market-card connected">
            <div class="market-card-main">
              <header>
                <div class="market-publisher">
                  <span class="market-publisher-icon"><img v-if="publisherIcon(model.publisherCode)" :src="publisherIcon(model.publisherCode)" :alt="`${model.publisherName} 图标`" /><span v-else class="market-publisher-fallback">{{ (model.publisherName || '未').slice(0, 1) }}</span></span>
                  <span><strong>{{ model.publisherName || '未声明' }}</strong></span>
                </div>
                <div class="market-card-badges"><span class="market-badge">{{ model.verificationStatus === 'AVAILABLE' && model.verifiedAt ? '有历史实测记录' : '已上架 · 未实测' }}</span></div>
              </header>
              <h3><RouterLink :to="'/market/' + encodeURIComponent(model.publicName)">{{ model.displayName || model.upstreamModelName || model.publicName }}</RouterLink></h3>
              <div class="market-tags"><span>{{ categoryLabel(model.category) }}</span><span>{{ capabilityLabel(model.capability) }}</span><span>{{ model.inputModalities || '未声明' }} → {{ model.outputModalities || '未声明' }}</span><span>{{ model.protocols || '未声明' }}</span></div>
            </div>
            <footer>
                <ModelSalePricing :model="model" :rebate-bps="customerRebateBps" compact public-only class="market-sale-pricing" />
              <details class="market-card-details">
                <summary>
                  <span class="market-details-closed">展开模型参数</span>
                  <span class="market-details-open">收起模型参数</span>
                  <span class="market-details-chevron" aria-hidden="true">⌄</span>
                </summary>
                <dl class="market-meta">
                  <div><dt>类型 / 能力</dt><dd>{{ categoryLabel(model.category) }} · {{ capabilityLabel(model.capability) }}</dd></div>
                  <div><dt>输入 / 输出模态</dt><dd>{{ model.inputModalities || '未声明' }} → {{ model.outputModalities || '未声明' }}</dd></div>
                  <div><dt>协议 / 计费单位</dt><dd>{{ model.protocols || '未声明' }} · {{ unitLabel(model.pricingUnit) }}</dd></div>
                  <div><dt>价格状态 / 核价时间</dt><dd>{{ priceStatusLabel(model) }} · {{ dateLabel(model.pricingVerifiedAt) }}</dd></div>
                </dl>
              </details>
              <div class="market-card-actions">
                <el-button @click="copyModel(model.publicName)">复制模型名</el-button>
                <el-button type="primary" @click="callModel(model)">立即调用 →</el-button>
              </div>
            </footer>
          </article>
        </div>
        <div v-else class="market-empty">
          <el-empty :description="emptyDescription">
            <el-button v-if="error" @click="fetchCatalog">重试</el-button>
            <el-button v-else-if="hasFilters" @click="clearFilters">清空筛选</el-button>
            <el-button v-else @click="router.push('/docs')">查看接入文档</el-button>
          </el-empty>
        </div>

        <div v-if="total" class="market-pagination">
          <ListPagination v-model:page="page" v-model:size="pageSize" :total="total"
            :allow-all="false" @change="scrollToResults" list-id="ModelMarket-1"/>
        </div>
      </div>
    </div>
    </div>

    <section class="market-guide"><div><p class="eyebrow">快速接入</p><h2>选择模型 ID，通过统一 Base URL 调用。</h2><p>模型广场只公开用户销售价格；采购成本仅管理员可见。</p><div class="hero-actions"><el-button type="primary" @click="router.push('/docs')">查看接入文档</el-button><el-button @click="router.push('/console/playground')">在线调试</el-button></div></div><pre>{{ sdkExample }}</pre></section>

    <ModelCallDialog v-model="callVisible" :model-id="callTarget?.publicName || ''" :capability="callTarget?.capability || 'TEXT'" />
  </section>
</template>

<script setup lang="ts">
import { Refresh, Search } from '@element-plus/icons-vue'
import ListPagination from '@/components/ListPagination.vue'
import PagedTable from '@/components/PagedTable.vue'
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import http from '@/utils/http'
import ModelSalePricing from '@/components/ModelSalePricing.vue'
import ModelCallDialog from '@/components/ModelCallDialog.vue'
import { getToken } from '@/utils/auth'
import { clampPage, type ModelFacets, type PublicModelOffer } from '@/utils/modelMarket'
import { DEFAULT_PAGE_SIZE } from '@/utils/listPage'

type PageResponse<T> = { total: number; page: number; size: number; items: T[] }
type FilterKey = 'publishers' | 'categories' | 'capabilities' | 'inputModalities' | 'outputModalities' | 'protocols' | 'pricingUnits' | 'priceStatuses'
type FilterState = Record<FilterKey, string[]> & { query: string; sort: string }
const filterDefinitions: Array<{ key: FilterKey; title: string }> = [
  { key: 'publishers', title: '模型发布方' }, { key: 'categories', title: '模型类型' },
  { key: 'capabilities', title: '模型能力' }, { key: 'inputModalities', title: '输入模态' }, { key: 'outputModalities', title: '输出模态' },
  { key: 'protocols', title: 'API 协议' }, { key: 'pricingUnits', title: '计费单位' },
  { key: 'priceStatuses', title: '价格状态' }
]

const router = useRouter(); const route = useRoute()
const loading = ref(false); const error = ref(''); const models = ref<PublicModelOffer[]>([]); const facets = ref<ModelFacets>({})
const viewMode = ref<'cards' | 'table'>(window.matchMedia('(max-width: 900px)').matches ? 'cards' : 'table')
const total = ref(0); const page = ref(1); const pageSize = ref(DEFAULT_PAGE_SIZE); const filtersOpen = ref(false); const resultsElement = ref<HTMLElement | null>(null)
const marketResultsElement = ref<HTMLElement | null>(null); const marketResultsHeight = ref(0); let marketResultsObserver: ResizeObserver | undefined
const callVisible = ref(false); const callTarget = ref<PublicModelOffer | null>(null)
const customerRebateBps = ref(0); let timer: ReturnType<typeof setTimeout> | undefined; let requestVersion = 0; let hydrating = true
const filters = reactive<FilterState>({ query: '', sort: 'priority', publishers: [], categories: [], capabilities: [], inputModalities: [], outputModalities: [], protocols: [], pricingUnits: [], priceStatuses: [] })

const facetGroups = computed(() => filterDefinitions.map(group => ({ ...group, options: facets.value[group.key] || [], selected: filters[group.key] })))
const hasFacetOptions = computed(() => facetGroups.value.some(group => group.options.length > 0))
const activeFilters = computed(() => filterDefinitions.flatMap(group => filters[group.key].map(value => ({ key: group.key, value, label: facets.value[group.key]?.find(item => item.value === value)?.label || value }))))
const hasFilters = computed(() => Boolean(filters.query || filters.sort !== 'priority' || activeFilters.value.length))
const emptyDescription = computed(() => error.value ? '读取列表失败' : hasFilters.value ? '没有找到匹配模型' : '暂无已上架模型')
const configuredBase = String(import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
const sdkExample = `import OpenAI from "openai";\n\nconst client = new OpenAI({\n  apiKey: "YOUR_API_KEY",\n  baseURL: "${configuredBase || window.location.origin}/v1"\n});`

function requestParams(includePage = true) {
  const params: Record<string, string | number> = { sort: filters.sort }
  if (includePage) { params.page = page.value; params.size = pageSize.value }
  if (filters.query.trim()) params.query = filters.query.trim()
  for (const group of filterDefinitions) if (filters[group.key].length) params[group.key] = filters[group.key].join(',')
  return params
}
async function fetchCatalog() {
  const version = ++requestVersion; loading.value = true; error.value = ''
  try {
    const [catalog, facetResponse] = await Promise.all([
      http.get<PageResponse<PublicModelOffer>>('/api/public/models', { params: requestParams(true) }),
      http.get<ModelFacets>('/api/public/models/facets', { params: requestParams(false) })
    ])
    if (version !== requestVersion) return
    models.value = catalog.data.items || []; total.value = Number(catalog.data.total || 0); facets.value = facetResponse.data || {}
    const safePage = clampPage(page.value, total.value, pageSize.value)
    if (safePage !== page.value) page.value = safePage
  } catch { if (version === requestVersion) { models.value = []; total.value = 0; error.value = '后端模型目录暂时不可用。为避免误导，不展示未验证的模型、状态或价格。' } }
  finally { if (version === requestVersion) loading.value = false }
}
function scheduleFetch() { clearTimeout(timer); timer = setTimeout(() => { void fetchCatalog() }, 220) }
function toggleFacet(key: FilterKey, value: string) { const selected = filters[key]; const index = selected.indexOf(value); if (index >= 0) selected.splice(index, 1); else selected.push(value) }
function clearFilters() { filters.query = ''; filters.sort = 'priority'; for (const group of filterDefinitions) filters[group.key].splice(0); page.value = 1 }
function scrollToResults() { const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches; resultsElement.value?.scrollIntoView({ behavior: reducedMotion ? 'auto' : 'smooth', block: 'start' }) }
async function copyModel(name: string) { try { await navigator.clipboard.writeText(name); ElMessage.success('模型名已复制') } catch { ElMessage.error('复制失败，请手动复制模型名') } }
function callModel(model: PublicModelOffer) { callTarget.value = model; callVisible.value = true }
async function fetchRebate() { if (!getToken()) return; try { customerRebateBps.value = Number((await http.get('/api/user/agent')).data?.customerBinding?.customer_rebate_bps || 0) } catch { customerRebateBps.value = 0 } }

function syncUrl() { const query: Record<string, string> = {}; if (filters.query) query.query = filters.query; if (filters.sort !== 'priority') query.sort = filters.sort; for (const group of filterDefinitions) if (filters[group.key].length) query[group.key] = filters[group.key].join(','); if (page.value > 1) query.page = String(page.value); if (pageSize.value !== DEFAULT_PAGE_SIZE) query.size = String(pageSize.value); void router.replace({ query }) }
function hydrateFromUrl() { filters.query = String(route.query.query || ''); filters.sort = String(route.query.sort || 'priority'); page.value = Math.max(1, Number(route.query.page || 1)); pageSize.value = [10, 20, 50, 100].includes(Number(route.query.size)) ? Number(route.query.size) : DEFAULT_PAGE_SIZE; for (const group of filterDefinitions) filters[group.key] = String(route.query[group.key] || '').split(',').filter(Boolean); hydrating = false }

const icons: Record<string, string> = { nvidia: '/model-icons/nvidia.svg', meta: '/model-icons/meta.svg', google: '/model-icons/google.svg', mistral: '/model-icons/mistral.svg', alibaba: '/model-icons/qwen.svg', deepseek: '/model-icons/deepseek.svg', openai: '/openai-icon.svg', anthropic: '/model-icons/anthropic.svg', xai: '/model-icons/xai.svg', minimax: '/model-icons/minimax.jpg', stepfun: '/model-icons/stepfun.jpg', zai: '/model-icons/z-ai.jpg' }
function publisherIcon(code?: string | null) { return icons[String(code || '').toLowerCase()] || '' }
function categoryLabel(value?: string | null) { return ({ language: '大语言模型', multimodal: '多模态模型', image: '图像模型', video: '视频模型', audio: '音频模型', vector: '向量模型' } as Record<string, string>)[String(value || '')] || '大语言模型' }
function capabilityLabel(value?: string | null) { return ({ text: '文本', reasoning: '推理', vision: '视觉', image: '图像生成', video: '视频生成', speech: '语音合成', transcription: '语音识别', music: '音乐', embedding: '向量嵌入', rerank: '重排' } as Record<string, string>)[String(value || '').toLowerCase()] || value || '未声明' }
function unitLabel(value?: string | null) { return ({ TOKEN: 'USD / 1M Token', IMAGE: 'USD / 张', SECOND: 'USD / 秒', MINUTE: 'USD / 分钟', CHARACTER: 'USD / 千字符', TASK: 'USD / 次' } as Record<string, string>)[String(value || 'TOKEN').toUpperCase()] || value || '未声明' }
function priceStatusLabel(model: PublicModelOffer) { return model.billingMode === 'FREE_PREVIEW' ? '免费预览' : model.billingConfigured ? '价格已核验' : '价格待配置' }
function dateLabel(value?: string | null) { if (!value) return '未记录'; const date = new Date(value); return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('zh-CN') }

watch(filters, () => { if (hydrating) return; page.value = 1; syncUrl(); scheduleFetch() }, { deep: true })
watch([page, pageSize], () => { if (hydrating) return; syncUrl(); scheduleFetch() })
onMounted(() => {
  hydrateFromUrl()
  if (typeof ResizeObserver !== 'undefined' && marketResultsElement.value) {
    marketResultsObserver = new ResizeObserver(([entry]) => { marketResultsHeight.value = Math.ceil(entry?.borderBoxSize?.[0]?.blockSize || entry?.contentRect.height || 0) })
    marketResultsObserver.observe(marketResultsElement.value)
  }
  void Promise.all([fetchCatalog(), fetchRebate()])
})
onBeforeUnmount(() => marketResultsObserver?.disconnect())
</script>

<style scoped>
.market-hero .market-stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }

.market-view-toggle {
  display: inline-flex;
  padding: 2px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: var(--lnx-surface-soft);
}

.market-view-toggle button {
  min-height: 34px;
  padding: 0 12px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: var(--lnx-text-muted);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.market-view-toggle button.active {
  background: var(--lnx-surface);
  color: var(--lnx-text);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.08);
}

.market-table-wrap {
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  overflow: hidden;
  background: var(--lnx-surface);
}

.market-table-model {
  display: flex;
  align-items: center;
  gap: 10px;
}

.market-table-model > div {
  display: grid;
  gap: 2px;
  min-width: 0;
}

.market-table-link {
  color: var(--lnx-text);
  font-weight: 600;
  text-decoration: none;
}

.market-table-link:hover {
  color: var(--lnx-text-link);
  text-decoration: underline;
}

.market-table-model small {
  color: var(--lnx-text-muted);
  font-size: 12px;
  font-family: var(--lnx-font-mono);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.market-guide pre {
  background: var(--lnx-code-bg);
  color: var(--lnx-code-text);
  border: 1px solid var(--lnx-code-line);
  border-radius: var(--lnx-radius-card);
  padding: 18px 20px;
  font-family: var(--lnx-font-mono);
  font-size: 13px;
  line-height: 1.65;
  overflow-x: auto;
}

.market-filter-panel {
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface);
  box-shadow: var(--lnx-shadow-card);
}

.market-filter-panel header {
  padding-bottom: 12px;
  border-bottom: 1px solid var(--lnx-line);
}

.market-filter-panel header h2 {
  font-size: 14px;
  font-weight: 700;
  color: var(--lnx-text);
}

.market-filter-group {
  padding-top: 12px;
  border-top: 1px solid var(--lnx-line);
}

.market-filter-group:first-of-type {
  border-top: 0;
}

.market-filter-group h3 {
  margin: 0 0 8px;
  color: var(--lnx-text-muted);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.market-filter-options button {
  border: 1px solid transparent;
  border-radius: var(--lnx-radius-control);
  color: var(--lnx-text-regular);
  font-size: 13px;
}

.market-filter-options button:hover {
  background: var(--lnx-surface-soft);
  color: var(--lnx-text);
}

.market-filter-options button.active {
  border-color: var(--lnx-brand-100);
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
  font-weight: 600;
}

.market-filter-options button b {
  padding: 1px 6px;
  border-radius: var(--lnx-radius-pill);
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-muted);
  font-size: 11px;
  font-variant-numeric: tabular-nums;
}

.market-filter-options button.active b {
  background: var(--lnx-surface);
  color: var(--lnx-brand-700);
}

.market-publisher-icon {
  display: inline-grid;
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  place-items: center;
  overflow: hidden;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-control);
  background: #ffffff;
  padding: 3px;
}

.market-publisher-icon img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.market-publisher-fallback {
  color: var(--lnx-brand-700);
  font-size: 12px;
  font-weight: 700;
}

.market-active-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.market-active-filters button {
  padding: 4px 10px;
  border: 1px solid var(--lnx-brand-100);
  border-radius: var(--lnx-radius-pill);
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
</style>
