import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'
import { siteConfig } from '@/config/site'
import { isEnglish, localizeCopy } from '@/i18n/locale'
import { updatePageMetadata } from '@/seo/metadata'

const FlowScreen=()=>import('@/views/FlowScreen.vue'),UserConsole=()=>import('@/views/UserConsole.vue')
const AdminLayout=()=>import('@/components/AdminLayout.vue'),AdminConsole=()=>import('@/views/AdminConsole.vue'),AdminLogin=()=>import('@/views/AdminLogin.vue')
const AdminOtherServices=()=>import('@/views/AdminOtherServices.vue')
const ModelGateway=()=>import('@/views/ModelGateway.vue'),AdminCreativeConfig=()=>import('@/views/AdminCreativeConfig.vue')
const LegalPage=()=>import('@/views/LegalPage.vue')
const PublicLayout=()=>import('@/layouts/PublicLayout.vue')
const HomePage=()=>import('@/views/HomePage.vue')
const ModelMarket=()=>import('@/views/ModelMarket.vue')
const ModelDetail=()=>import('@/views/ModelDetail.vue')
const OtherServices=()=>import('@/views/OtherServices.vue')
const PricingPage=()=>import('@/views/PricingPage.vue')
const DocsPage=()=>import('@/views/DocsPage.vue')
const AgentConsole=()=>import('@/views/AgentConsole.vue')
const AdminOperations=()=>import('@/views/AdminOperations.vue')
const AdminAgents=()=>import('@/views/AdminAgents.vue')
const AdminModelProbe=()=>import('@/views/AdminModelProbe.vue')
const AdminContactMethods=()=>import('@/views/AdminContactMethods.vue')

const CreativeStudio = () => import('@/views/CreativeStudio.vue')
const OrganizationConsole = () => import('@/views/OrganizationConsole.vue')
const ProductItem = () => import('@/views/ProductItem.vue')
const CardRedemptionRedirect = () => import('@/views/CardRedemptionRedirect.vue')
const PaymentResult = () => import('@/views/PaymentResult.vue')

export const shopGptEnabled = import.meta.env.VITE_ENABLE_SHOPGPT === 'true'

const adminChild = (path: string, module: string, title: string): RouteRecordRaw => ({
  path,
  component: AdminConsole,
  props: { module },
  meta: { title, role: 'admin' }
})

const routes: RouteRecordRaw[] = [
  ...(shopGptEnabled
    ? [
        { path: '/item', component: ProductItem, meta: { title: 'GPT RT Plus 成品号', role: 'user' } },
        { path: '/item/68', redirect: '/item' }
      ] as RouteRecordRaw[]
    : [
        { path: '/item', redirect: '/pricing' },
        { path: '/item/68', redirect: '/pricing' }
      ] as RouteRecordRaw[]),
  {
    path: '/',
    component: PublicLayout,
    children: [
      { path: '', component: HomePage, meta: { title: '首页', role: 'public' } },
      { path: 'market', component: ModelMarket, meta: { title: '模型市场', role: 'public' } },
      { path: 'market/:model(.*)', component: ModelDetail, meta: { title: '模型详情', role: 'public' } },
      { path: 'services', component: OtherServices, meta: { title: 'AI订阅', role: 'public' } },
      { path: 'pricing', component: PricingPage, meta: { title: '套餐价格', role: 'public' } },
      { path: 'docs', component: DocsPage, meta: { title: '开发文档', role: 'public' } }
    ]
  },
  { path: '/studio', component: CreativeStudio, meta: { title: 'AI 创作工作台', role: 'public' } },
  { path: '/services/:id/redeem', component: CardRedemptionRedirect, meta: { title: '卡密兑换', role: 'public' } },
  { path: '/billing/:type/:id', component: () => import('@/views/BillingDownloads.vue'), meta: { title: '账单与收据', role: 'user' } },
  { path: '/payment/result', component: PaymentResult, meta: { title: '支付结果', role: 'user' } },
  { path: '/terms', component: LegalPage, meta: { title: '用户协议', role: 'public', legalKind: 'terms' } },
  { path: '/privacy', component: LegalPage, meta: { title: '隐私政策', role: 'public', legalKind: 'privacy' } },
  ...(['refund', 'ai-data', 'subprocessors', 'cookies', 'rights', 'support', 'security'] as const).map(path => ({
    path: `/${path}`, component: LegalPage, meta: { title: path, role: 'public', legalKind: path.replace('-', '_') }
  })),
  { path: '/console', component: UserConsole, meta: { title: '用户总览', role: 'user' } },
  { path: '/console/keys', component: UserConsole, meta: { title: 'API Key 管理', role: 'user' } },
  { path: '/console/playground', component: UserConsole, meta: { title: '在线调试', role: 'user' } },
  { path: '/console/logs', component: UserConsole, meta: { title: '用量日志', role: 'user' } },
  { path: '/console/wallet', component: UserConsole, meta: { title: '账户余额', role: 'user' } },
  { path: '/console/profile', component: UserConsole, meta: { title: '个人中心', role: 'user' } },
  { path: '/console/docs', component: UserConsole, meta: { title: '开发文档', role: 'user' } },
  { path: '/console/model-probe', component: UserConsole, meta: { title: '模型鉴别', role: 'user' } },
  { path: '/console/organization', component: OrganizationConsole, meta: { title: '企业账户', role: 'user' } },
  { path: '/console/agent', component: AgentConsole, meta: { title: '代理中心', role: 'user' } },
  { path: '/console/referrals', component: () => import('@/views/ReferralConsole.vue'), meta: { title: '邀请有礼', role: 'user' } },
  { path: '/console/orders', redirect: { path: '/services', query: { tab: 'orders' } }, meta: { role: 'user' } },
  { path: '/admin/login', component: AdminLogin, meta: { title: '管理员登录', role: 'public' } },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { title: '管理后台', role: 'admin' },
    children: [
      adminChild('', 'dashboard', '运营总览'),
      adminChild('users', 'users', '用户与分组'),
      { path: 'model-gateway', component: ModelGateway, meta: { title: '模型网关', role: 'admin' } },
      { path: 'creative-config', component: AdminCreativeConfig, meta: { title: 'AI 创作配置', role: 'admin' } },
      { path: 'channels', redirect: { path: '/admin/model-gateway', query: { tab: 'channels' } } },
      { path: 'models', redirect: { path: '/admin/model-gateway', query: { tab: 'models' } } },
      { path: 'mappings', redirect: { path: '/admin/model-gateway', query: { tab: 'models' } } },
      adminChild('tokens', 'tokens', 'Token 与权限'),
      adminChild('audit-logs', 'audit', '调用审计'),
      adminChild('finance', 'finance', '钱包财务'),
      { path: 'agents', component: AdminAgents, meta: { title: '代理管理', role: 'admin' } },
      { path: 'referrals', component: () => import('@/views/ReferralConsole.vue'), props: { admin: true }, meta: { title: '邀请与佣金', role: 'admin' } },
      { path: 'model-probe', component: AdminModelProbe, meta: { title: '模型鉴别', role: 'admin' } },
      { path: 'other-services', component: AdminOtherServices, meta: { title: 'AI订阅与订单', role: 'admin' } },
      { path: 'contact-methods', component: AdminContactMethods, meta: { title: '联系方式', role: 'admin' } },
      { path: 'operations', component: AdminOperations, meta: { title: '运维管理', role: 'admin' } },
      adminChild('security', 'security', '安全策略'),
      adminChild('settings', 'settings', '系统配置与报表'),
      { path: 'reports', redirect: '/admin/settings' },
      { path: 'oauth', redirect: '/admin/settings' },
      { path: 'integrations', redirect: '/admin/settings' }
    ]
  },
  { path: '/login', redirect: to => ({ path: '/', query: { ...to.query, auth: 'login' } }) },
  { path: '/register', redirect: to => ({ path: '/', query: { ...to.query, auth: 'register' } }) },
  { path: '/signup', redirect: '/register' },
  {
    path: '/oauth/callback/:provider',
    component: FlowScreen,
    props: { screenKey: 'auth' },
    meta: { title: 'OAuth 登录', role: 'public' }
  },
  { path: '/admin/finished-products', redirect: '/admin/other-services' },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(to => {
  // A fragment lets a click during startup preserve the query and the current download.
  if (to.path === '/' && (to.hash === '#start-register' || to.hash === '#start-login')) {
    return { path: '/', query: { ...to.query, auth: to.hash === '#start-register' ? 'register' : 'login' }, replace: true }
  }
  if (to.path === '/' && (to.query.auth === 'login' || to.query.auth === 'register')) {
    // Load the requested form alongside the homepage on a cold navigation.
    void import('@/components/AuthDialog.vue').catch(() => { /* The component loader handles mount errors. */ })
  }
  if (to.path.startsWith('/admin') && to.path !== '/admin/login') {
    const user = getUser('admin')
    if (!getToken('admin') || user?.role !== 'ADMIN') {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
  }
  if (to.meta.role === 'user' && !getToken('user')) {
    return { path: '/', query: { auth: 'login', redirect: to.fullPath } }
  }
  return true
})

router.afterEach(to => {
  updatePageMetadata(to.path, isEnglish.value, `${localizeCopy(String(to.meta.title || siteConfig.name))} - ${siteConfig.name}`)
})

window.addEventListener('locale-changed', () => {
  const title = String(router.currentRoute.value.meta.title || siteConfig.name)
  updatePageMetadata(router.currentRoute.value.path, isEnglish.value, `${localizeCopy(title)} - ${siteConfig.name}`)
})

export default router
