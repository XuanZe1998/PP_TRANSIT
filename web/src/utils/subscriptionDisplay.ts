export type TierKey = 'plus' | 'pro-10x' | 'pro-20x' | 'pro-500'

export interface SubscriptionTierTheme {
  key: TierKey
  label: string
  accent: string
  accentSoft: string
  accentBorder: string
  glow: string
  ledCount: number
  icon: 'spark' | 'bolt' | 'orbit' | 'prism'
  recommendedBadge?: string
}

/**
 * 可配置的档位主题色与推荐角标映射表
 */
export const SUBSCRIPTION_TIER_THEMES: Record<TierKey, SubscriptionTierTheme> = {
  plus: {
    key: 'plus',
    label: 'Plus',
    accent: '#10B981',
    accentSoft: 'rgba(16, 185, 129, 0.12)',
    accentBorder: 'rgba(16, 185, 129, 0.34)',
    glow: 'rgba(16, 185, 129, 0.24)',
    ledCount: 2,
    icon: 'spark',
    recommendedBadge: '热门',
  },
  'pro-10x': {
    key: 'pro-10x',
    label: 'Pro 10x',
    accent: '#F59E0B',
    accentSoft: 'rgba(245, 158, 11, 0.12)',
    accentBorder: 'rgba(245, 158, 11, 0.34)',
    glow: 'rgba(245, 158, 11, 0.22)',
    ledCount: 3,
    icon: 'bolt',
  },
  'pro-20x': {
    key: 'pro-20x',
    label: 'Pro 20x',
    accent: '#3B82F6',
    accentSoft: 'rgba(59, 130, 246, 0.13)',
    accentBorder: 'rgba(59, 130, 246, 0.36)',
    glow: 'rgba(59, 130, 246, 0.26)',
    ledCount: 4,
    icon: 'orbit',
    recommendedBadge: '推荐',
  },
  'pro-500': {
    key: 'pro-500',
    label: 'Pro 500',
    accent: '#8B5CF6',
    accentSoft: 'rgba(139, 92, 246, 0.13)',
    accentBorder: 'rgba(139, 92, 246, 0.36)',
    glow: 'rgba(139, 92, 246, 0.26)',
    ledCount: 5,
    icon: 'prism',
  },
}

const ORDERED_TIER_KEYS: TierKey[] = ['plus', 'pro-10x', 'pro-20x', 'pro-500']

export function resolveSubscriptionTier(name?: string, index = 0): SubscriptionTierTheme {
  const lower = String(name || '').toLowerCase()
  if (/500|max|ultra|enterprise|旗舰/.test(lower)) return SUBSCRIPTION_TIER_THEMES['pro-500']
  if (/20x|200|team|进阶/.test(lower)) return SUBSCRIPTION_TIER_THEMES['pro-20x']
  if (/10x|100|pro\b/.test(lower)) return SUBSCRIPTION_TIER_THEMES['pro-10x']
  if (/plus|20\b|标准|入门/.test(lower)) return SUBSCRIPTION_TIER_THEMES.plus
  return SUBSCRIPTION_TIER_THEMES[ORDERED_TIER_KEYS[index % ORDERED_TIER_KEYS.length]]
}

/**
 * 格式化主价格：去掉多余的 .00 和 CNY 后缀，保留紧凑视觉张力
 */
export function formatCompactPrice(cents?: number, currency = 'CNY'): string {
  if (cents === null || cents === undefined || !Number.isFinite(cents)) return '—'
  const code = String(currency || 'CNY').toUpperCase()
  const symbol = code === 'USD' ? '$' : code === 'EUR' ? '€' : '¥'
  const raw = (cents / 100).toFixed(2)
  const clean = raw.endsWith('.00') ? raw.slice(0, -3) : raw
  return `${symbol}${clean}`
}

/**
 * 提取官方美元档位胶囊（如 "官方 $20"）
 */
export function extractOfficialUsdTag(name?: string, description?: string): string {
  const combined = `${name || ''} ${description || ''}`
  const match = combined.match(/\$\s*(\d+(?:\.\d{1,2})?)|(\d+(?:\.\d{1,2})?)\s*(?:美元|美金|刀|USD)/i)
  const amount = match?.[1] || match?.[2]
  return amount ? `官方 $${amount}` : ''
}

const BOILERPLATE_RE = /^(官方直充|卡密自动发货|质保订阅|24h\s*客服|自动发货|人工处理|现货秒发)$/i

/**
 * 将过长副标题拆解为最多 3 个简短要点标签
 */
export function extractFeatureTags(description?: string, maxTags = 3): string[] {
  const raw = String(description || '').trim()
  if (!raw) return []
  const parts = raw
    .split(/[，,、；;。\n|/·•]+/)
    .map(item => item.trim())
    .filter(item => item.length >= 2 && item.length <= 22 && !BOILERPLATE_RE.test(item))
  return Array.from(new Set(parts)).slice(0, maxTags)
}

export interface StockDisplay {
  tone: 'ok' | 'low' | 'out'
  text: string
}

export function resolveStockDisplay(availableStock?: number | null): StockDisplay {
  if (availableStock === 0) return { tone: 'out', text: '已售罄' }
  if (availableStock !== null && availableStock !== undefined) {
    if (availableStock <= 2) return { tone: 'low', text: `仅剩 ${availableStock} 席` }
    return { tone: 'ok', text: `现货秒发 · 余 ${availableStock}` }
  }
  return { tone: 'ok', text: '现货秒发' }
}
