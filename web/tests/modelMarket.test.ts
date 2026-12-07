import { normalizePublicModel } from '../src/utils/modelMarket'
import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { clampPage, classifyModel, pageItems } from '../src/utils/modelMarket'

const source = (path: string) => readFileSync(resolve(import.meta.dirname, '..', path), 'utf8')

describe('model marketplace helpers', () => {
  it('classifies model types with deterministic priority', () => {
    expect(classifyModel({ capability: 'reasoning' })).toBe('language')
    expect(classifyModel({ capability: 'vision', inputModalities: 'text,image' })).toBe('multimodal')
    expect(classifyModel({ capability: 'text', outputModalities: 'image' })).toBe('image')
    expect(classifyModel({ capability: 'vision', outputModalities: 'video' })).toBe('video')
    expect(classifyModel({ capability: 'transcription', inputModalities: 'audio' })).toBe('audio')
    expect(classifyModel({ capability: 'embedding', outputModalities: 'vector' })).toBe('vector')
  })

  it('clamps pages after filters or page-size changes', () => {
    expect(clampPage(5, 21, 10)).toBe(3)
    expect(clampPage(0, 0, 20)).toBe(1)
    expect(pageItems([1, 2, 3, 4, 5], 2, 2)).toEqual([3, 4])
    expect(pageItems([1, 2, 3], 9, 2)).toEqual([3])
  })

  it('resets pagination when filters or page size change', () => {
    const market = source('src/views/ModelMarket.vue')
    expect(market).toContain('const pageSize = ref(DEFAULT_PAGE_SIZE)')
    expect(market).toContain('pageSize.value !== DEFAULT_PAGE_SIZE')
    expect(market).not.toContain(':page-sizes="[10, 20, 50, 100, 200]"')
    expect(market).toContain('<ListPagination v-model:page=')
    expect(market).toContain('watch(filters, () => { if (hydrating) return; page.value = 1')
    expect(market).toContain('const safePage = clampPage(page.value, total.value, pageSize.value)')
  })

  it('shows pricing with expandable card metadata and synchronizes column heights', () => {
    const market = source('src/views/ModelMarket.vue')
    const css = source('src/style.css')
    expect(market).toContain('已上架 · 未实测')
    expect(market).toContain('有历史实测记录')
    expect(market).not.toContain('<span class="market-badge available">已验证可调用</span>')
    expect(market).toContain('<details class="market-card-details">')
    expect(market).toContain('<dl class="market-meta">')
    expect(market).toContain('<ModelSalePricing')
    expect(market).toContain('new ResizeObserver')
    expect(market).toContain('height: marketResultsHeight')
    expect(css).toMatch(/\.market-catalog-shell\s*\{[\s\S]*?align-items:\s*stretch/)
    expect(css).toContain('.market-card-details[open] .market-details-open')
  })

  it('exposes unified facets, public-only pricing without channel labels', () => {
    const market = source('src/views/ModelMarket.vue')
    const pricing = source('src/components/ModelSalePricing.vue')
    const comparison = source('src/components/ModelPriceComparisonDialog.vue')
    const consoleView = source('src/features/playground/PlaygroundPanel.vue')

    expect(market).not.toContain("title: '渠道 / 路由'")
    expect(market).toContain("title: '模型发布方'")
    expect(market).toContain("'/api/public/models/facets'")
    expect(market).not.toContain('ModelPriceComparisonDialog')
    expect(market).toContain('<el-drawer v-model="filtersOpen"')
    expect(market).toContain('public-only')
    expect(pricing).toContain('官方参考价')
    expect(pricing).toContain('折后采购价')
    expect(pricing).toContain('本站售价')
    expect(pricing).toContain('v-if="!publicOnly"')
    expect(pricing).toContain('图片分辨率价格')
    expect(comparison).toContain('采购成本不会在模型广场展示')
    expect(comparison).not.toContain('sourcePrice')
    expect(consoleView).not.toContain("model.providerGroup?.channel")
  })

  it('renders the homepage hero without requesting the catalog list and lazy-loads public pages', () => {
    const home = source('src/views/HomePage.vue')
    const router = source('src/router/index.ts')
    expect(home).toContain('class="site-hero"')
    expect(home).not.toContain('home-commercial-band')
    expect(home).not.toContain("'/api/public/models/summary'")
    expect(home).not.toContain("'/api/public/models'")
    expect(home).not.toContain('28 ms')
    expect(router).toContain("const ModelMarket=()=>import('@/views/ModelMarket.vue')")
    expect(router).toContain("const OtherServices=()=>import('@/views/OtherServices.vue')")
    expect(router).toContain("const DocsPage=()=>import('@/views/DocsPage.vue')")
  })
})

it('normalizes public catalog fields without losing a zero price', () => {
  const model = normalizePublicModel({ publicName: 'vendor/chat', publisherName: 'Vendor', vendor: 'legacy',
    minInputPricePerMillion: 0, minOutputPricePerMillion: 4, minCacheReadPricePerMillion: 0.5,
    pricing: { saleUnitPrice: 2 } })
  expect(model).toMatchObject({ publicName: 'vendor/chat', publisherName: 'Vendor', minInputPricePerMillion: 0,
    minOutputPricePerMillion: 4, minCachedPricePerMillion: 0.5, saleUnitPrice: 2 })
})
