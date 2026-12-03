import { computed, readonly, ref, shallowRef } from 'vue'

export type AppLocale = 'zh-CN' | 'en-US'
export type DisplayCurrency = 'CNY' | 'USD'

const STORAGE_KEY = 'linknux.locale'
const DEFAULT_USD_CNY_RATE = 6.76693506

function initialLocale(): AppLocale {
  if (typeof window === 'undefined') return 'zh-CN'
  const saved = window.localStorage.getItem(STORAGE_KEY)
  if (saved === 'zh-CN' || saved === 'en-US') return saved
  return 'zh-CN'
}

const translateEnglish = shallowRef<(value: string) => string>()
const localeState = ref<AppLocale>(initialLocale())
const usdCnyRateState = ref(DEFAULT_USD_CNY_RATE)

export const locale = readonly(localeState)
export const isEnglish = computed(() => localeState.value === 'en-US')
export const displayCurrency = computed<DisplayCurrency>(() => isEnglish.value ? 'USD' : 'CNY')

export function getLocale() { return localeState.value }
export function getDisplayCurrency() { return displayCurrency.value }
export function getUsdCnyRate() { return usdCnyRateState.value }

export function setUsdCnyRate(value: unknown) {
  const rate = Number(value)
  if (Number.isFinite(rate) && rate >= 0.01 && rate <= 100) usdCnyRateState.value = rate
}

export async function setLocale(next: AppLocale) {
  localeState.value = next
  if (typeof window !== 'undefined') {
    window.localStorage.setItem(STORAGE_KEY, next)
    document.documentElement.lang = next
    document.documentElement.dataset.locale = next
    if (next === 'en-US' && !translateEnglish.value) {
      try {
        translateEnglish.value = (await import('./translateEnglish')).toEnglishCopy
      } catch (error) {
        console.warn('Unable to load English translations', error)
        if (isEnglish.value) await setLocale('zh-CN')
        return
      }
      if (!isEnglish.value) return
    }
    window.dispatchEvent(new CustomEvent('locale-changed', {
      detail: { locale: next, currency: getDisplayCurrency() },
    }))
  }
}

export function toggleLocale() {
  setLocale(isEnglish.value ? 'zh-CN' : 'en-US')
}

export function initLocale() { return setLocale(localeState.value) }

const messages = {
  'zh-CN': {
    languageName: '中文', switchLanguage: 'Switch to English', home: '首页', market: '模型广场',
    studio: 'AI 创作', services: 'AI订阅', docs: '开发文档', login: '登录',
    register: '免费接入', console: '进入用户工作台', openMenu: '打开导航菜单', closeMenu: '关闭导航菜单',
  },
  'en-US': {
    languageName: 'EN', switchLanguage: '切换到中文', home: 'Home', market: 'Models', studio: 'AI Studio',
    services: 'AI subscriptions', docs: 'Docs', login: 'Log in', register: 'Get started',
    console: 'Open console', openMenu: 'Open navigation', closeMenu: 'Close navigation',
  },
} as const

export type MessageKey = keyof typeof messages['zh-CN']
export function t(key: MessageKey) { return messages[localeState.value][key] }

export function localizeCopy(value: string): string {
  return isEnglish.value && translateEnglish.value ? translateEnglish.value(value) : value
}

type TranslatedText = { original: string; translated: string }
const translatedNodes = new WeakMap<Text, TranslatedText>()

function translateTextNode(node: Text) {
  if (!node.parentElement || node.parentElement.closest('script,style,[data-no-auto-i18n]')) return
  if (!isEnglish.value) {
    const record = translatedNodes.get(node)
    if (record !== undefined) {
      node.data = record.original
      translatedNodes.delete(node)
    }
    return
  }
  const raw = node.data
  const record = translatedNodes.get(node)
  if (record?.translated === raw) return
  const translated = localizeCopy(raw)
  if (translated === raw) return
  const leading = raw.match(/^\s*/u)?.[0] ?? ''
  const trailing = raw.match(/\s*$/u)?.[0] ?? ''
  const localized = `${leading}${translated}${trailing}`
  translatedNodes.set(node, { original: raw, translated: localized })
  node.data = localized
}

function translateAttributes(element: Element) {
  for (const name of ['placeholder', 'title', 'aria-label', 'alt']) {
    const raw = element.getAttribute(name)
    if (!raw) continue
    const originalKey = `data-i18n-original-${name}`
    if (isEnglish.value) {
      const previousTranslation = element.getAttribute(`data-i18n-translated-${name}`)
      if (previousTranslation === raw) continue
      const translated = localizeCopy(raw)
      if (translated !== raw) {
        element.setAttribute(originalKey, raw)
        element.setAttribute(`data-i18n-translated-${name}`, translated)
        element.setAttribute(name, translated)
      }
    } else if (element.hasAttribute(originalKey)) {
      element.setAttribute(name, element.getAttribute(originalKey) || '')
      element.removeAttribute(originalKey)
      element.removeAttribute(`data-i18n-translated-${name}`)
    }
  }
}

function localizeTree(root: Node) {
  if (root.nodeType === Node.TEXT_NODE) translateTextNode(root as Text)
  if (root.nodeType === Node.ELEMENT_NODE) translateAttributes(root as Element)
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT)
  let node: Node | null
  while ((node = walker.nextNode())) {
    if (node.nodeType === Node.TEXT_NODE) translateTextNode(node as Text)
    else translateAttributes(node as Element)
  }
}

export function installDomLocalization() {
  if (typeof document === 'undefined') return () => undefined
  let scheduled = false
  const refresh = () => {
    if (scheduled || !translateEnglish.value) return
    scheduled = true
    queueMicrotask(() => {
      scheduled = false
      localizeTree(document.body)
      if (isEnglish.value) document.title = localizeCopy(document.title)
    })
  }
  const observer = new MutationObserver(refresh)
  observer.observe(document.body, { childList: true, subtree: true, characterData: true })
  window.addEventListener('locale-changed', refresh)
  refresh()
  return () => { observer.disconnect(); window.removeEventListener('locale-changed', refresh) }
}
