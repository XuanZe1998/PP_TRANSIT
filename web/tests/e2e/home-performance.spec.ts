import { expect, test } from '@playwright/test'

test('home renders the model network without chart renderer and keeps login available', async ({ page }) => {
  const scripts: string[] = []
  page.on('request', request => {
    if (request.resourceType() === 'script') scripts.push(request.url())
  })
  await page.route('**/public/models/summary', route => route.fulfill({
    json: { total: 207, publisherCount: 2 }
  }))
  await page.route('**/public/site-config', route => route.fulfill({ json: {} }))
  await page.goto('/')
  await expect(page.locator('.home-page > *')).toHaveCount(1)
  await expect(page.locator('.home-page > section.site-hero')).toBeVisible()
  await expect(page.locator('.gateway-network')).toBeVisible()
  await expect(page.locator('.gateway-network')).toHaveAttribute('alt', /DeepSeek/)
  await page.emulateMedia({ reducedMotion: 'no-preference' })
  await expect(page.locator('.gateway-signals path').first()).toHaveCSS('animation-name', 'gateway-signal')
  await expect(page.locator('.gateway-signals path').last()).toHaveCSS('animation-delay', '2.9s')
  expect(scripts.some(url => url.includes('installCanvasRenderer'))).toBe(false)
  expect(scripts.some(url => url.includes('/translateEnglish-'))).toBe(false)
  await expect(page.locator('.particle-canvas')).toHaveCount(0)
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await expect(page).toHaveURL(/auth=login/)
  await expect(page.locator('.el-dialog')).toBeVisible()
})

test('mobile summary failure leaves page usable and does not claim zero models', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.route('**/public/models/summary', route => route.fulfill({ status: 503, body: '' }))
  await page.route('**/public/site-config', route => route.fulfill({ json: {} }))
  await page.goto('/')
  await expect(page.locator('h1')).toBeVisible()
  await expect(page.locator('.gateway-signals')).toBeHidden()
  await page.getByRole('button', { name: '查看模型广场' }).click()
  await expect(page).toHaveURL(/market/)
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true)
})

test('language switch presents the approved English campaign and persists the choice', async ({ page }) => {
  await page.route('**/public/models/summary', route => route.fulfill({ json: { total: 207, publisherCount: 8 } }))
  await page.route('**/public/site-config', route => route.fulfill({ json: { usdCnyRate: 7 } }))
  await page.goto('/')
  await page.getByRole('button', { name: 'Switch to English' }).click()
  await expect(page.getByRole('heading', { name: 'One API. Every AI Model.' })).toBeVisible()
  await expect(page.locator('.hero-copy')).toContainText('One API key. One endpoint. One bill.')
  await expect(page.getByRole('button', { name: 'Log in', exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('heading', { name: 'One API. Every AI Model.' })).toBeVisible()
})

for (const chunk of ['index', 'HomePage']) {
  test(`registration click survives a delayed ${chunk} without a reload`, async ({ page }) => {
    let resume!: () => void
    const gate = new Promise<void>(resolve => { resume = resolve })
    let documents = 0
    page.on('request', request => { if (request.resourceType() === 'document') documents++ })
    await page.route(new RegExp('/assets/' + chunk + '-[^/]+\\.js$'), async route => {
      await gate
      await route.continue()
    })
    try {
      await page.goto('/?utm_source=startup-test', { waitUntil: 'commit' })
      if (chunk === 'HomePage') await page.waitForSelector('html[data-theme]')
      await page.getByRole('link', { name: /立即获取 API Key/ }).click()
      await expect(page.locator('#start-register')).toBeVisible()
    } finally {
      resume()
    }
    await expect(page.locator('.auth-dialog input').first()).toBeVisible()
    expect(new URL(page.url()).searchParams.get('auth')).toBe('register')
    expect(new URL(page.url()).searchParams.get('utm_source')).toBe('startup-test')
    expect(documents).toBe(1)
  })
}
