import { createApp } from 'vue'
import './style.css'
import './styles/tokens.css'
import './styles/foundation.css'
import './styles/components.css'
import './styles/workspaces.css'
import './styles/spatial-system.css'
import App from './App.vue'
import router from './router'
import { initInactivityGuard } from './utils/auth'
import { shouldPromptUserLogin } from './utils/authNavigation'
import { loadSiteConfig } from './config/site'
import { initLocale, installDomLocalization } from './i18n/locale'
import { captureInvite } from './utils/referralInvite'
import { initTheme } from './utils/theme'

const app = createApp(App)

initTheme()
const localeReady = initLocale()
// Vue Router installs its history listener after the first route has resolved.
const followEntryLink = (event: HashChangeEvent) => {
  const target = new URL(event.newURL)
  if (target.pathname === '/' && (target.hash === '#start-login' || target.hash === '#start-register')) {
    void router.replace(target.pathname + target.search + target.hash)
  }
}
window.addEventListener('hashchange', followEntryLink)
app.use(router)
// The homepage can paint its static copy before the larger app styles are ready.
const homeStyles = Array.from(document.querySelectorAll<HTMLLinkElement>('link[data-app-style]'), link =>
  new Promise<void>(resolve => {
    link.onload = link.onerror = () => resolve()
    link.media = 'all'
    if (link.sheet) resolve()
  })
)
void Promise.all([router.isReady(), localeReady, ...homeStyles]).then(() => {
  window.removeEventListener('hashchange', followEntryLink)
  app.mount('#app')
  installDomLocalization()
})
void loadSiteConfig()
void captureInvite(new URLSearchParams(location.search).get('aff'))

const configuredIdleTimeout = Number(import.meta.env.VITE_AUTH_IDLE_TIMEOUT_MS)
const idleTimeoutMs = Number.isFinite(configuredIdleTimeout) && configuredIdleTimeout >= 5 * 60 * 1000
  ? configuredIdleTimeout
  : 7 * 24 * 60 * 60 * 1000

initInactivityGuard(idleTimeoutMs, () => {
  const currentPath = router.currentRoute.value.fullPath
  const isAdmin = currentPath.startsWith('/admin')
  router.push({
    path: isAdmin ? '/admin/login' : '/',
    query: currentPath && !currentPath.startsWith('/login') && !currentPath.startsWith('/admin/login')
      ? (isAdmin ? { redirect: currentPath } : { auth: 'login', redirect: currentPath })
      : (isAdmin ? {} : { auth: 'login' })
  })
})

window.addEventListener('auth-timeout', async () => {
  const [{ ElMessage }] = await Promise.all([
    import('element-plus/es/components/message/index'),
    import('element-plus/theme-chalk/el-message.css'),
  ])
  ElMessage.warning('登录状态已失效，请重新登录')
})

window.addEventListener('user-auth-required', (event: Event) => {
  if (!shouldPromptUserLogin(router.currentRoute.value.path, router.currentRoute.value.query.auth)) return
  const redirect = (event as CustomEvent<{ redirect?: string }>).detail?.redirect
  router.push({ path: '/', query: { auth: 'login', ...(redirect ? { redirect } : {}) } })
})
