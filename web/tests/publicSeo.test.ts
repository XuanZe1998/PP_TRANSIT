import { describe, expect, it } from 'vitest'
import { mkdtemp, mkdir, readFile, writeFile, rm } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { buildPublicPages, renderPage } from '../scripts/build-public-pages.mjs'
import { publicPages, renderHead, escapeHtml } from '../src/seo/pages.mjs'

const template = '<html><head><title>Linknux</title><link rel="stylesheet" href="/seo-shell.css"><link rel="stylesheet" crossorigin href="/assets/app.css"><meta name="description" content="old"></head><body><div id="app"></div><script type="module" src="/assets/app.js"></script></body></html>'

describe('public SEO build', () => {
  it('emits distinct readable pages and preserves the application assets', async () => {
    const directory = await mkdtemp(join(tmpdir(), 'linknux-seo-'))
    try {
      await writeFile(join(directory, 'index.html'), template)
      await mkdir(join(directory, '.vite'))
      const manifest = {
        'src/layouts/PublicLayout.vue': { file: 'assets/layout-a.js', imports: ['shared'] },
        'src/views/HomePage.vue': { file: 'assets/home-b.js', css: ['assets/home-c.css'], imports: ['shared'], dynamicImports: ['dialog'] },
        shared: { file: 'assets/app.js' },
        dialog: { file: 'assets/dialog-d.js' }
      }
      await writeFile(join(directory, '.vite/manifest.json'), JSON.stringify(manifest))
      await buildPublicPages(directory)
      const titles = new Set()
      for (const page of publicPages) {
        const html = await readFile(join(directory, page.path === '/' ? 'index.html' : page.path.slice(1) + '/index.html'), 'utf8')
        expect(html).toContain(`<h1>${page.zh.heading}</h1>`)
        expect(html).toContain(page.zh.summary)
        expect(html).toContain(`href="https://linknux.com${page.path}"`)
        expect(html.match(/rel="canonical"/g)).toHaveLength(1)
        expect(html.match(/name="description"/g)).toHaveLength(1)
        expect(html).toContain('/assets/app.js')
        const home = page.path === '/'
        expect(html.includes('/seo-shell.css')).toBe(!home)
        if (home) {
          expect(html).toContain('href="#start-register"')
          expect(html).toContain('href="/market">查看模型广场</a>')
          expect(html).toContain('<img class="gateway-art"')
          expect(html.indexOf('as="image"')).toBeLessThan(html.indexOf('data-app-style'))
        }
        expect(html.includes('data-app-style')).toBe(home)
        for (const asset of ['gateway.webp', 'layout-a.js', 'home-b.js', 'home-c.css']) {
          expect(html.includes(asset)).toBe(home)
        }
        expect(html).not.toContain('dialog-d.js')
        expect(html.match(/(?:src|href)="\/assets\/app\.js"/g)).toHaveLength(1)
        titles.add(html.match(/<title>(.*?)<\/title>/)?.[1])
      }
      expect(titles.size).toBe(3)
      const shell = await readFile(join(directory, 'app.html'), 'utf8')
      expect(shell).not.toContain('gateway.webp')
      expect(shell).not.toContain('home-b.js')
      expect(shell).not.toContain('<h1>')
      expect(shell).not.toContain('rel="canonical"')
      const sitemap = await readFile(join(directory, 'sitemap.xml'), 'utf8')
      expect(sitemap.match(/<loc>/g)).toHaveLength(3)
      expect(sitemap).not.toMatch(/lastmod|console|admin/)
    } finally {
      await rm(directory, { recursive: true, force: true })
    }
  })

  it('fails rather than silently emitting an empty body when Vite changes its template', () => {
    expect(() => renderPage('<html><div id="different"></div></html>', publicPages[0])).toThrow()
  })

  it('escapes copy before embedding it in HTML and has explicit English metadata', () => {
    expect(escapeHtml('<script>"&')).toBe('&lt;script&gt;&quot;&amp;')
    expect(renderHead(publicPages[1], true)).toContain(publicPages[1].en.title)
    expect(renderHead(publicPages[1], true)).toContain('https://linknux.com/docs')
    expect(renderHead(publicPages[0], false)).toContain('application/ld+json')
    expect(renderHead(publicPages[0], false)).toContain('"@type":"Organization"')
    expect(renderHead(publicPages[0], false)).toContain('"@type":"SoftwareApplication"')
  })
})
