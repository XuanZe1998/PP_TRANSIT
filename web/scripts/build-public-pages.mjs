import { readFile, writeFile, mkdir } from 'node:fs/promises'
import { resolve } from 'node:path'
import { publicPages, renderHead, renderStaticBody, SITE_ORIGIN } from '../src/seo/pages.mjs'

function homepageResourceHints(manifest, template) {
  const hints = []
  const visited = new Set()
  const linked = new Set(Array.from(template.matchAll(/(?:src|href)="([^"]+)"/g), match => match[1]))

  function add(file, attributes) {
    const url = '/' + file
    if (linked.has(url)) return
    linked.add(url)
    hints.push(`<link ${attributes} href="${url}">`)
  }

  function visit(key) {
    if (visited.has(key)) return
    visited.add(key)
    const chunk = manifest[key]
    if (!chunk) throw new Error(`Missing homepage dependency in the Vite manifest: ${key}`)
    add(chunk.file, 'rel="modulepreload" crossorigin fetchpriority="low"')
    for (const file of chunk.css || []) add(file, 'rel="preload" as="style" crossorigin fetchpriority="low"')
    for (const dependency of chunk.imports || []) visit(dependency)
  }

  visit('src/layouts/PublicLayout.vue')
  visit('src/views/HomePage.vue')
  return hints.join('\n    ')
}

export function renderPage(template, page) {
  if (!/<title>[\s\S]*?<\/title>/.test(template) || !template.includes('<div id="app"></div>')) {
    throw new Error('Unexpected Vite template; refusing to emit empty public pages')
  }
  return template
    .replace(/<meta name="description"[^>]*>/g, '')
    .replace(/<title>[\s\S]*?<\/title>/, renderHead(page))
    .replace('<div id="app"></div>', `<div id="app">${renderStaticBody(page)}</div>`)
}

export async function buildPublicPages(directory) {
  const template = await readFile(resolve(directory, 'index.html'), 'utf8')
  const manifest = JSON.parse(await readFile(resolve(directory, '.vite/manifest.json'), 'utf8'))
  // The static shell has its own stylesheet. Fetch the Vue styles in parallel and
  // apply them in their original order before replacing the shell.
  const criticalStyle = await readFile(new URL('../src/seo/home-entry.css', import.meta.url), 'utf8')
  const homeTemplate = template
    .replace(/<link rel="stylesheet" href="\/seo-shell\.css"\s*\/?>/, () =>
      '<link rel="preload" as="image" type="image/webp" fetchpriority="high" href="/brand/art/gateway.webp">\n' +
      `<style>${criticalStyle}</style>`)
    .replace(/<link rel="stylesheet" crossorigin /g, '<link rel="stylesheet" media="print" fetchpriority="high" data-app-style crossorigin ')
    .replace('</head>', () => homepageResourceHints(manifest, template) + '\n  </head>')
  // The neutral SPA entry prevents private/other routes from returning homepage SEO copy.
  const shell = template.replace(/<meta name="description"[^>]*>/g, '')
  await writeFile(resolve(directory, 'app.html'), shell)
  for (const page of publicPages) {
    const folder = page.path === '/' ? directory : resolve(directory, page.path.slice(1))
    await mkdir(folder, { recursive: true })
    await writeFile(resolve(folder, 'index.html'), renderPage(page.path === '/' ? homeTemplate : template, page))
  }
  await writeFile(resolve(directory, 'sitemap.xml'), `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${publicPages.map(page => `  <url><loc>${SITE_ORIGIN}${page.path}</loc></url>`).join('\n')}\n</urlset>\n`)
}

if (process.argv[1] && resolve(process.argv[1]) === resolve(import.meta.filename)) {
  await buildPublicPages(resolve('dist'))
  console.log('Generated 3 public HTML pages, neutral SPA entry and sitemap.xml')
}
