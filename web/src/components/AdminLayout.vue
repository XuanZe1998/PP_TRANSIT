<template>
  <el-container class="admin-shell" :class="{ 'sidebar-hidden': sidebarHidden }">
    <el-aside width="260px" class="admin-aside" id="admin-aside">
      <RouterLink class="brand" to="/">
        <div class="brand-mark"><img :src="siteConfig.logoUrl" alt="" /></div>
        <div class="brand-copy">
          <div class="brand-title">{{ siteConfig.name }}</div>
          <div class="brand-subtitle">商业运营后台</div>
        </div>
      </RouterLink>

      <el-menu :default-active="activeRoute" class="admin-menu" router>
        <template v-for="item in navItems" :key="item.path">
          <el-sub-menu v-if="item.children" :index="item.path">
            <template #title><el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span></template>
            <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">{{ child.label }}</el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.path" :title="item.label">
            <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-drawer
      v-model="mobileNavigationOpen"
      class="admin-mobile-drawer"
      direction="ltr"
      size="min(340px, 90vw)"
      :show-close="false"
      append-to-body
    >
      <template #header><span class="sr-only">管理后台导航</span></template>
      <div class="workspace-mobile-menu">
        <div class="mobile-menu-head">
          <RouterLink class="brand" to="/">
            <div class="brand-mark"><img :src="siteConfig.logoUrl" alt="" /></div>
            <div class="brand-copy">
              <div class="brand-title">{{ siteConfig.name }}</div>
              <div class="brand-subtitle">商业运营后台</div>
            </div>
          </RouterLink>
          <button class="mobile-menu-close" type="button" aria-label="关闭管理后台菜单" @click="mobileNavigationOpen = false">
            <el-icon><Close /></el-icon>
          </button>
        </div>
        <el-menu :default-active="activeRoute" class="admin-menu admin-mobile-menu" router @select="mobileNavigationOpen = false">
          <template v-for="item in navItems" :key="item.path">
            <el-sub-menu v-if="item.children" :index="item.path">
              <template #title><el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span></template>
              <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">{{ child.label }}</el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span>
            </el-menu-item>
          </template>
        </el-menu>
        <div class="workspace-mobile-actions">
          <ThemeToggle />
          <el-button @click="$router.push('/market'); mobileNavigationOpen = false">前台模型市场</el-button>
          <el-button type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </div>
    </el-drawer>

    <el-container>
      <el-header class="admin-header">
        <el-button class="desktop-sidebar-toggle" :icon="sidebarHidden ? Expand : Fold" circle
            aria-label="切换侧边栏" title="切换侧边栏" aria-controls="admin-aside" :aria-expanded="!sidebarHidden"
            @click="sidebarHidden = !sidebarHidden" />
          <el-button class="admin-menu-toggle" :icon="Menu" circle aria-label="打开管理后台菜单" @click="mobileNavigationOpen = true" />
        <div class="header-copy"><img class="mobile-brand-mark" :src="siteConfig.logoUrl" alt="" />
          <strong>{{ pageTitle }}</strong>
        </div>
        <div class="header-actions">
          <ThemeToggle />
          <el-button plain @click="$router.push('/market')">前台模型市场</el-button>
          <el-button type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="admin-main">
        <el-alert v-if="verificationWarning" class="verification-warning" type="warning" :closable="false" show-icon
          title="新用户注册通道未就绪" :description="verificationWarning" />
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChatDotRound, Close, Expand, Fold, Connection, DataBoard, Grid, Lock, Menu, Monitor, Setting, User, Wallet } from '@element-plus/icons-vue'
import http from '@/utils/http'
import { clearAuth } from '@/utils/auth'
import { siteConfig } from '@/config/site'
import ThemeToggle from '@/components/ThemeToggle.vue'

const route = useRoute()
const router = useRouter()
const verificationWarning = ref('')
const ADMIN_SIDEBAR_KEY = 'linknux.admin.sidebarHidden'
const sidebarHidden = ref(typeof window !== 'undefined' && window.localStorage.getItem(ADMIN_SIDEBAR_KEY) === '1')
watch(sidebarHidden, (hidden) => {
  if (typeof window !== 'undefined') window.localStorage.setItem(ADMIN_SIDEBAR_KEY, hidden ? '1' : '0')
})
const mobileNavigationOpen = ref(false)

type NavItem = { path: string; label: string; icon?: Component; children?: Array<{ path: string; label: string }> }
const navItems: NavItem[] = [
  { path: '/admin', label: '运营总览', icon: DataBoard },
  { path: 'users-access', label: '用户与权限', icon: User, children: [
    { path: '/admin/users', label: '用户与分组' }, { path: '/admin/tokens', label: 'Token 与权限' }
  ] },
  { path: '/admin/model-gateway', label: '模型网关', icon: Connection },
  { path: 'content-services', label: '内容与服务', icon: Grid, children: [
    { path: '/admin/creative-config', label: 'AI 创作配置' }, { path: '/admin/other-services', label: 'AI订阅' }
  ] },
  { path: '/admin/contact-methods', label: '联系方式', icon: ChatDotRound },
  { path: 'finance-operations', label: '额度与财务', icon: Wallet, children: [
    { path: '/admin/finance', label: '钱包财务' }, { path: '/admin/referrals', label: '邀请与佣金' }, { path: '/admin/agents', label: '代理管理' }
  ] },
  { path: '/admin/operations', label: '运维管理', icon: Monitor },
  { path: 'audit-security', label: '审计与安全', icon: Lock, children: [
    { path: '/admin/audit-logs', label: '调用审计' }, { path: '/admin/security', label: '安全策略' }, { path: '/admin/model-probe', label: '模型鉴别' }
  ] },
  { path: '/admin/settings', label: '系统配置与报表', icon: Setting }
]

const activeRoute = computed(() => {
  if (['/admin/channels', '/admin/models', '/admin/mappings'].includes(route.path)) return '/admin/model-gateway'
  if (route.path === '/admin/reports') return '/admin/settings'
  return route.path
})

const pageTitle = computed(() => navItems.flatMap(item => item.children ?? [item])
  .find(item => item.path === activeRoute.value)?.label ?? '管理后台')

watch(() => route.fullPath, () => { mobileNavigationOpen.value = false })

onMounted(async () => {
  try {
    const { data } = await http.get('/api/admin/api/account-verification-status')
    const needsPhone = data?.mode === 'EMAIL_AND_PHONE'
    const missing = [!data?.emailConfigured ? 'SMTP 邮件' : '', needsPhone && !data?.smsConfigured ? '短信适配器' : ''].filter(Boolean)
    verificationWarning.value = !data?.registrationReady && missing.length ? `尚未配置${missing.join('、')}；生产环境将拒绝新用户注册。` : ''
  } catch { verificationWarning.value = '' }
})

const logout = async () => {
  try {
    await http.post('/api/admin/auth/logout')
  } catch {
    // Local logout should still proceed if the server is unreachable.
  }
  clearAuth()
  router.replace('/admin/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  min-height: 100svh;
  min-height: 100dvh;
}

.admin-shell > .el-container {
  min-width: 0;
}

.admin-aside {
  position: sticky;
  top: 0;
  height: 100vh;
  height: 100svh;
  height: 100dvh;
  overflow-y: auto;
  overscroll-behavior: contain;
  -webkit-overflow-scrolling: touch;
  padding: 20px 14px;
  border-right: 1px solid var(--lnx-line);
  background: var(--lnx-surface);
  color: var(--lnx-text);
  box-shadow: none;
}

.brand {
  color: inherit;
  text-decoration: none;
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding: 6px 8px;
  border-radius: var(--lnx-radius-card);
  cursor: pointer;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  display: grid;
  place-items: center;
  background: var(--lnx-surface-soft);
}

.brand-mark img { width: 30px; height: 30px; object-fit: contain; }

.brand-title {
  font-weight: 800;
  color: var(--lnx-text);
}

.brand-subtitle {
  margin-top: 2px;
  color: var(--lnx-text-muted);
  font-size: 12px;
}

.admin-menu {
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--lnx-text-muted);
  --el-menu-hover-bg-color: var(--lnx-brand-50);
  --el-menu-active-color: var(--lnx-brand-600);
}

.admin-menu :deep(.el-menu-item),
.admin-menu :deep(.el-sub-menu__title) {
  height: 42px;
  margin-bottom: 6px;
  border-radius: 8px;
  color: var(--lnx-text-muted);
  font-weight: 600;
}

.admin-menu :deep(.el-menu-item .el-icon),
.admin-menu :deep(.el-sub-menu__title .el-icon),
.admin-menu :deep(.el-sub-menu__icon-arrow) {
  color: var(--lnx-text-muted);
}

.admin-menu :deep(.el-sub-menu .el-menu-item) {
  min-width: 0;
  padding-left: 48px !important;
  color: var(--lnx-text-muted);
  font-weight: 500;
}

.admin-menu :deep(.el-menu-item.is-active),
.admin-menu :deep(.el-menu-item.is-active:hover) {
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
}

.admin-menu :deep(.el-menu-item:hover),
.admin-menu :deep(.el-sub-menu__title:hover),
.admin-menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title) {
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-600);
}

.admin-menu :deep(.el-menu-item.is-active .el-icon),
.admin-menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title .el-icon),
.admin-menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title .el-sub-menu__icon-arrow) {
  color: var(--lnx-brand-600);
}

.admin-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  min-height: 58px;
  height: auto;
  padding: 10px 24px;
  background: var(--lnx-surface);
  border-bottom: 1px solid var(--lnx-line);
}

.header-copy {
  flex: 1 1 auto;
  min-width: 0;
}

.header-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex-wrap: wrap;
}

.header-eyebrow {
  font-size: 13px;
  font-weight: 600;
  color: var(--lnx-text-muted);
}

.header-sep {
  color: var(--lnx-line-strong);
  font-size: 13px;
}

.header-copy strong {
  display: inline;
  margin: 0;
  font-size: 15px;
  line-height: 1.3;
  color: var(--lnx-text);
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.admin-main {
  min-width: 0;
  overflow-x: visible;
  padding: 24px 30px 40px;
  background: transparent;
}

.verification-warning { margin-bottom: 16px; }

@media (max-width: 900px) {
  .admin-aside {
    display: none;
  }

  .admin-header {
    flex-wrap: nowrap;
    padding: 16px 20px;
  }

  .admin-main {
    padding: 18px 16px 32px;
  }
}

@media (max-width: 680px) {
  .admin-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 14px;
  }
}

@media (max-height: 600px) {
  .admin-header {
    position: static;
  }

  .admin-aside {
    max-height: 100vh;
    max-height: 100svh;
    max-height: 100dvh;
  }
}
</style>
<style>
#app .admin-shell {
  --sp-bg: var(--lnx-surface-soft);
  --sp-glass: var(--lnx-surface);
  --sp-glass-soft: var(--lnx-surface-soft);
  --sp-canvas-image: none;
  --sp-shadow: none;
  --sp-shadow-hover: none;
  --sp-specular: transparent;
  --sp-cta-gradient: var(--lnx-brand-600);
  --sp-cta-gradient-hover: var(--lnx-brand-700);
}
#app .admin-shell .admin-main .admin-page-toolbar {
  padding: 0 0 12px !important;
  border: 0 !important;
  background: transparent !important;
  backdrop-filter: none;
}
#app .admin-shell .admin-page-toolbar::before,
#app .admin-shell .admin-metrics .metric-card::before {
  content: none;
}
#app .admin-shell .dashboard-metrics {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  background: var(--lnx-line);
  border: 1px solid var(--lnx-line);
}
#app .admin-shell .dashboard-metrics .metric-card,
#app .admin-shell .usage-kpis article {
  min-width: 0;
  min-height: 0;
  padding: 16px;
  border: 0 !important;
  border-radius: 0 !important;
  box-shadow: none !important;
  background: var(--lnx-surface) !important;
  backdrop-filter: none;
}
#app .admin-shell .dashboard-metrics .metric-card div {
  display: grid;
  justify-items: start;
  gap: 4px;
  margin-top: 8px;
}
#app .admin-shell .dashboard-metrics strong {
  font-size: clamp(20px, 1.7vw, 28px);
  line-height: 1.25;
  overflow-wrap: anywhere;
  font-weight: 600;
}
#app .admin-shell .dashboard-metrics em,
#app .admin-shell .panel-head small {
  padding: 0;
  color: var(--lnx-text-muted);
  background: transparent;
  font: inherit;
  font-size: 13px;
}
#app .admin-shell .dashboard-metrics .clickable:hover {
  transform: none;
  background: var(--lnx-surface-soft) !important;
}
#app .admin-shell :focus-visible {
  outline: 2px solid var(--lnx-brand-600);
  outline-offset: -2px;
}
#app .admin-shell .admin-main .el-button--primary:not(.is-disabled):not(.is-link):not(.is-text):not(.is-plain) {
  box-shadow: none !important;
  font-weight: 600;
}
#app .admin-shell .usage-empty {
  padding: 16px 0;
  color: var(--lnx-text-muted);
  text-align: center;
}
@media (max-width: 700px) {
  #app .admin-shell .admin-header {
    flex-flow: row nowrap;
    align-items: center;
    min-height: 52px;
    height: auto;
    padding: 8px 16px;
  }
  #app .admin-shell .admin-header .header-actions { display: none; }
  #app .admin-shell .dashboard-metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  #app .admin-shell .dashboard-metrics .metric-card { padding: 12px; }
  #app .admin-shell .gateway-workbench .admin-page-toolbar__filters,
  #app .admin-shell .gateway-workbench .admin-page-toolbar__actions {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }
  #app:has(.admin-shell) .locale-switch {
    top: 10px;
    bottom: auto;
  }
  #app .admin-shell .gateway-search { grid-column: 1 / -1; }
}
</style>
