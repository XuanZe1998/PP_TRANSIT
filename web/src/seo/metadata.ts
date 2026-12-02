import { SITE_ORIGIN, buildJsonLd, getPublicPage } from './pages.mjs'

function setJsonLd(payload: Record<string, unknown> | null) {
  document.head.querySelectorAll('script[data-lnx-seo="jsonld"]').forEach(node => node.remove())
  if (!payload) return
  const script = document.createElement('script')
  script.type = 'application/ld+json'
  script.setAttribute('data-lnx-seo', 'jsonld')
  script.textContent = JSON.stringify(payload)
  document.head.appendChild(script)
}

export function setModelDetailMetadata(modelName: string, vendor: string, description: string) {
  const safeName = modelName.trim()
  const title = `${safeName} API 定价与接入文档 - Linknux`
  const canonical = `${SITE_ORIGIN}/market/${encodeURIComponent(safeName)}`
  document.title = title
  document.head.querySelectorAll('link[rel="canonical"]').forEach(node => node.remove())
  const link = document.createElement('link')
  link.rel = 'canonical'
  link.href = canonical
  document.head.appendChild(link)
  const setMeta = (attribute: 'name' | 'property', key: string, content: string) => {
    let meta = document.head.querySelector<HTMLMetaElement>(`meta[${attribute}="${key}"]`)
    if (!meta) {
      meta = document.createElement('meta')
      meta.setAttribute(attribute, key)
      document.head.appendChild(meta)
    }
    meta.content = content
  }
  setMeta('name', 'description', description)
  setMeta('name', 'robots', 'index,follow')
  setMeta('property', 'og:type', 'website')
  setMeta('property', 'og:title', title)
  setMeta('property', 'og:description', description)
  setMeta('property', 'og:url', canonical)
  setJsonLd({
    '@context': 'https://schema.org',
    '@type': 'SoftwareApplication',
    name: `${safeName} API`,
    applicationCategory: 'DeveloperApplication',
    operatingSystem: 'API',
    brand: { '@type': 'Brand', name: vendor || 'AI Model' },
    url: canonical,
    description
  })
}

export function updatePageMetadata(path: string, english: boolean, fallbackTitle: string) {
  const page = getPublicPage(path)
  const copy = page && (english ? page.en : page.zh)
  document.title = copy?.title || fallbackTitle
  const setMeta = (attribute: 'name' | 'property', key: string, content: string) => {
    let meta = document.head.querySelector<HTMLMetaElement>(`meta[${attribute}="${key}"]`)
    if (!meta) {
      meta = document.createElement('meta')
      meta.setAttribute(attribute, key)
      document.head.appendChild(meta)
    }
    meta.content = content
  }
  document.head.querySelectorAll('link[rel="canonical"]').forEach(node => node.remove())
  if (page && copy) {
    const canonical = SITE_ORIGIN + page.path
    const link = document.createElement('link')
    link.rel = 'canonical'
    link.href = canonical
    document.head.appendChild(link)
    setMeta('name', 'description', copy.description)
    setMeta('name', 'robots', 'index,follow')
    setMeta('property', 'og:type', 'website')
    setMeta('property', 'og:title', copy.title)
    setMeta('property', 'og:description', copy.description)
    setMeta('property', 'og:url', canonical)
    setMeta('name', 'twitter:card', 'summary')
    setJsonLd(buildJsonLd(page, english))
  } else {
    // Do not leave homepage canonical or discovery metadata on private/other SPA routes.
    document.head.querySelector('meta[name="description"]')?.remove()
    document.head.querySelectorAll('meta[property^="og:"], meta[name^="twitter:"]').forEach(node => node.remove())
    setJsonLd(null)
    const privatePath = /^\/(?:admin|console|oauth|payment)(?:\/|$)/.test(path) || /^\/services\/[^/]+\/redeem$/.test(path)
    setMeta('name', 'robots', privatePath ? 'noindex,follow' : 'index,follow')
  }
}
