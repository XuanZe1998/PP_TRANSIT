import { chromium, webkit } from 'playwright'
import { mkdirSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'

const phase = process.argv[2] || 'before'
const baseUrl = process.env.UI_AUDIT_URL || 'http://127.0.0.1:5173'
const outDir = resolve(process.cwd(), '..', 'docs', 'ui-refactor-screenshots', phase)
mkdirSync(outDir, { recursive: true })

async function mockAuthApis(page, role) {
  if (role === 'user') {
    await page.addInitScript(() => {
      localStorage.setItem('user_access_token', 'audit-user-token')
      localStorage.setItem('user_info', JSON.stringify({ id: 1, username: 'demo_user', email: 'demo@linknux.com', role: 'USER', accountType: 'PERSONAL' }))
      localStorage.setItem('user_last_active_at', String(Date.now()))
    })
  } else if (role === 'admin') {
    await page.addInitScript(() => {
      sessionStorage.setItem('admin_access_token', 'audit-admin-token')
      sessionStorage.setItem('admin_info', JSON.stringify({ id: 1, username: 'admin', role: 'ADMIN' }))
      sessionStorage.setItem('admin_last_active_at', String(Date.now()))
    })
  }
}

async function setTheme(page, theme) {
  await page.evaluate((t) => {
    document.documentElement.setAttribute('data-theme', t)
    localStorage.setItem('linknux.theme', t)
  }, theme)
  await page.waitForTimeout(200)
}

async function launchBrowser() {
  for (const fn of [
    () => chromium.launch({ channel: 'msedge', headless: true }),
    () => chromium.launch({ channel: 'chrome', headless: true }),
    () => webkit.launch({ headless: true }),
  ]) {
    try { return await fn() } catch { /* try next */ }
  }
  throw new Error('No Playwright browser available')
}

async function run() {
  const browser = await launchBrowser()
  const report = { phase, baseUrl, capturedAt: new Date().toISOString(), servicesTokens: {}, pages: [] }

  // 1. Inspect AI Subscription (/services) computed styles & screenshot (light + dark)
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 } })
  const page = await ctx.newPage()

  const capturePage = async (name, path, opts = {}) => {
    const errors = []
    const onErr = (e) => errors.push(String(e))
    page.on('pageerror', onErr)
    try {
      await page.goto(`${baseUrl}${path}`, { waitUntil: 'networkidle', timeout: 15000 }).catch(() => {})
      await page.waitForTimeout(400)
      if (opts.theme) await setTheme(page, opts.theme)
      const metrics = await page.evaluate(() => ({
        scrollWidth: document.documentElement.scrollWidth,
        innerWidth: window.innerWidth,
        overflowX: document.documentElement.scrollWidth > window.innerWidth,
        title: document.title,
        h1: document.querySelector('h1')?.textContent?.trim() || '',
      }))
      const file = resolve(outDir, `${name}.png`)
      await page.screenshot({ path: file, fullPage: false })
      report.pages.push({ name, path, theme: opts.theme || 'light', ...metrics, errors })
    } finally {
      page.off('pageerror', onErr)
    }
  }

  // Services benchmark
  await capturePage('01-services-benchmark-light', '/services', { theme: 'light' })
  report.servicesTokens.light = await page.evaluate(() => {
    const shell = document.querySelector('.other-services-page.spatial-lab-shell')
    const h1 = document.querySelector('.other-services-page h1')
    const card = document.querySelector('.other-services-page .hud-card')
    const summary = document.querySelector('.other-services-page .spatial-summary')
    const trust = document.querySelector('.other-services-page .trust-action-bar')
    const btn = document.querySelector('.other-services-page .service-buy-button')
    const cs = (el) => el ? {
      bg: getComputedStyle(el).backgroundColor,
      bgImg: getComputedStyle(el).backgroundImage.slice(0, 120),
      color: getComputedStyle(el).color,
      border: getComputedStyle(el).border,
      radius: getComputedStyle(el).borderRadius,
      shadow: getComputedStyle(el).boxShadow,
      backdrop: getComputedStyle(el).backdropFilter,
      fontSize: getComputedStyle(el).fontSize,
      fontWeight: getComputedStyle(el).fontWeight,
      padding: getComputedStyle(el).padding,
    } : null
    return { shell: cs(shell), h1: cs(h1), card: cs(card), summary: cs(summary), trust: cs(trust), btn: cs(btn) }
  })
  await capturePage('01-services-benchmark-dark', '/services', { theme: 'dark' })
  await setTheme(page, 'light')

  // Protected Model Market baseline
  await capturePage('02-market-protected-light', '/market', { theme: 'light' })
  await capturePage('02-market-protected-dark', '/market', { theme: 'dark' })
  await setTheme(page, 'light')

  // Public pages
  await capturePage('03-home-light', '/', { theme: 'light' })
  await capturePage('03-home-dark', '/', { theme: 'dark' })
  await setTheme(page, 'light')
  await capturePage('04-pricing-light', '/pricing', { theme: 'light' })
  await capturePage('05-docs-light', '/docs', { theme: 'light' })
  await capturePage('06-studio-light', '/studio', { theme: 'light' })
  await capturePage('07-legal-terms-light', '/terms', { theme: 'light' })
  await capturePage('08-admin-login-light', '/admin/login', { theme: 'light' })

  await ctx.close()

  // User Console pages (with lightweight API fallback if backend rejects mock token)
  const uCtx = await browser.newContext({ viewport: { width: 1440, height: 900 } })
  const uPage = await uCtx.newPage()
  await mockAuthApis(uPage, 'user')
  await uPage.route(/\/api\//, async (route) => {
    const url = new URL(route.request().url())
    if (url.pathname.endsWith('/user/dashboard')) {
      return route.fulfill({ json: { stats: { balance: 128800, tokenCount: 3, totalTokens: 1420500, monthlyAmount: 4250 }, tokens: [{ id: 1, name: 'Production Key', keyPrefix: 'sk-lnx-prod', enabled: true, allowAllModels: true, usedTokens: 980200 }], recentLogs: [{ id: 1, model: 'gpt-4o', totalTokens: 1240, costUsd: 0.0082, status: 'SUCCESS', createdAt: '2026-12-03 21:15:00' }], models: ['gpt-4o', 'claude-3-7-sonnet'], modelCatalog: [{ publicName: 'gpt-4o', available: true }] } })
    }
    if (url.pathname.endsWith('/user/profile')) return route.fulfill({ json: { username: 'demo_user', email: 'demo@linknux.com', agreementRequired: false } })
    if (url.pathname.endsWith('/user/usage/analytics')) return route.fulfill({ json: { daily: [{ date: '2026-12-01', inputTokens: 12000, outputTokens: 8000, cacheTokens: 2000 }], totals: { totalTokens: 22000, totalCostUsd: 0.42 }, tokenComposition: [] } })
    if (url.pathname.endsWith('/public/site-config')) return route.fulfill({ json: {} })
    return route.fulfill({ json: { items: [], total: 0, page: 1, size: 10, plans: [], records: [], orders: [] } })
  })
  const captureUser = async (name, path, theme = 'light') => {
    await uPage.goto(`${baseUrl}${path}`, { waitUntil: 'networkidle', timeout: 15000 }).catch(() => {})
    await uPage.waitForTimeout(350)
    await setTheme(uPage, theme)
    const m = await uPage.evaluate(() => ({ scrollWidth: document.documentElement.scrollWidth, innerWidth: window.innerWidth, overflowX: document.documentElement.scrollWidth > window.innerWidth }))
    await uPage.screenshot({ path: resolve(outDir, `${name}.png`), fullPage: false })
    report.pages.push({ name, path, theme, ...m })
  }
  await captureUser('10-console-overview-light', '/console', 'light')
  await captureUser('10-console-overview-dark', '/console', 'dark')
  await captureUser('11-console-keys-light', '/console/keys', 'light')
  await captureUser('12-console-playground-light', '/console/playground', 'light')
  await captureUser('13-console-logs-light', '/console/logs', 'light')
  await captureUser('14-console-wallet-light', '/console/wallet', 'light')
  await captureUser('15-console-profile-light', '/console/profile', 'light')
  await captureUser('16-console-agent-light', '/console/agent', 'light')
  await captureUser('17-console-referrals-light', '/console/referrals', 'light')
  await captureUser('18-console-org-light', '/console/organization', 'light')
  await uCtx.close()

  // Admin Console pages
  const aCtx = await browser.newContext({ viewport: { width: 1440, height: 900 } })
  const aPage = await aCtx.newPage()
  await mockAuthApis(aPage, 'admin')
  await aPage.route(/\/api\//, async (route) => {
    const url = new URL(route.request().url())
    if (url.pathname.endsWith('/account-verification-status')) return route.fulfill({ json: { registrationReady: true, emailConfigured: true } })
    if (url.pathname.endsWith('/admin/api/dashboard')) {
      return route.fulfill({ json: { metrics: { totalUsers: 1280, activeUsers: 412, totalTokens: 92840000, totalRevenueCents: 1842000 }, channelHealth: [], riskQueue: [], finance: {} } })
    }
    if (url.pathname.endsWith('/usage/analytics')) return route.fulfill({ json: { daily: [], dailyByModel: [], totals: {} } })
    return route.fulfill({ json: { items: [], total: 0, page: 1, size: 10, users: [], tokens: [], channels: [], groups: [], models: [], products: [], orders: [] } })
  })
  const captureAdmin = async (name, path, theme = 'light') => {
    await aPage.goto(`${baseUrl}${path}`, { waitUntil: 'networkidle', timeout: 15000 }).catch(() => {})
    await aPage.waitForTimeout(350)
    await setTheme(aPage, theme)
    const m = await aPage.evaluate(() => ({ scrollWidth: document.documentElement.scrollWidth, innerWidth: window.innerWidth, overflowX: document.documentElement.scrollWidth > window.innerWidth }))
    await aPage.screenshot({ path: resolve(outDir, `${name}.png`), fullPage: false })
    report.pages.push({ name, path, theme, ...m })
  }
  await captureAdmin('20-admin-dashboard-light', '/admin', 'light')
  await captureAdmin('20-admin-dashboard-dark', '/admin', 'dark')
  await captureAdmin('21-admin-users-light', '/admin/users', 'light')
  await captureAdmin('22-admin-gateway-light', '/admin/model-gateway', 'light')
  await captureAdmin('23-admin-finance-light', '/admin/finance', 'light')
  await captureAdmin('24-admin-other-services-light', '/admin/other-services', 'light')
  await captureAdmin('25-admin-settings-light', '/admin/settings', 'light')
  await aCtx.close()

  // Responsive checks across 7 viewports for key pages
  const viewports = [
    [1920, 1080], [1440, 900], [1366, 768], [1280, 800],
    [1024, 768], [768, 1024], [390, 844]
  ]
  report.responsive = []
  for (const [width, height] of viewports) {
    const rCtx = await browser.newContext({ viewport: { width, height } })
    const rPage = await rCtx.newPage()
    for (const p of ['/', '/services', '/pricing', '/docs']) {
      await rPage.goto(`${baseUrl}${p}`, { waitUntil: 'networkidle', timeout: 10000 }).catch(() => {})
      await rPage.waitForTimeout(200)
      const overflow = await rPage.evaluate(() => ({
        scrollWidth: document.documentElement.scrollWidth,
        innerWidth: window.innerWidth,
        overflowX: document.documentElement.scrollWidth > window.innerWidth
      }))
      report.responsive.push({ viewport: `${width}x${height}`, path: p, ...overflow })
      if (width === 390 && (p === '/' || p === '/services' || p === '/pricing')) {
        await rPage.screenshot({ path: resolve(outDir, `mobile-390-${p.replace(/\//g, '') || 'home'}.png`), fullPage: false })
      }
    }
    await rCtx.close()
  }

  writeFileSync(resolve(outDir, 'audit-report.json'), JSON.stringify(report, null, 2))
  console.log(`Captured ${report.pages.length} pages and ${report.responsive.length} viewport checks to ${outDir}`)
  await browser.close()
}

run().catch((err) => { console.error(err); process.exit(1) })
