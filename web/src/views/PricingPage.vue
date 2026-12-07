<template>
  <PublicPageIntro page-path="/pricing" />
  <section id="pricing" class="site-section pricing-page-section">
    <div class="pricing-header">
      <div>
        <span class="pricing-eyebrow">{{ isEnglish ? 'TRANSPARENT BILLING' : '透明计费' }}</span>
        <h2>{{ isEnglish ? 'Model Rates & Account Top-Up' : '模型价格与账户充值' }}</h2>
        <p class="pricing-lead">{{ disclosure }}</p>
      </div>
      <div class="pricing-header-actions">
        <el-button @click="router.push('/market')">{{ isEnglish ? 'Browse Models' : '浏览模型广场' }}</el-button>
        <el-button type="primary" @click="router.push('/console/wallet')">{{ isEnglish ? 'Top Up Wallet' : '前往钱包充值' }}</el-button>
      </div>
    </div>

    <div class="pricing-grid">
      <article class="pricing-card pricing-card-enhanced">
        <span class="pricing-pill">{{ isEnglish ? 'PAY AS YOU GO' : '按量计费' }}</span>
        <h3>{{ isEnglish ? 'Published Model Pricing' : '公开透明的模型单价' }}</h3>
        <p>{{ isEnglish ? 'Every model in the catalog publishes its input, output, and cached token rates before you make a request.' : '模型广场公开每个在售模型的输入、输出与缓存读取价格，无隐藏加价。' }}</p>
        <ul class="pricing-points">
          <li>{{ isEnglish ? 'Input / Output / Cache token breakdown' : '细分输入、输出与缓存命中 Token 单价' }}</li>
          <li>{{ isEnglish ? 'Server-side settlement with Trace ID audit' : '服务端实时结算，每笔请求带 Trace ID 可查' }}</li>
          <li>{{ isEnglish ? 'Multi-modality billing units (Token / Image / Task)' : '支持按 Token、图像、时长与任务多种计价单位' }}</li>
        </ul>
        <el-button @click="router.push('/market')">{{ isEnglish ? 'Explore Model Market →' : '浏览模型广场 →' }}</el-button>
      </article>

      <article class="pricing-card pricing-card-enhanced pricing-card-featured">
        <span class="pricing-pill featured">{{ isEnglish ? 'UNIFIED WALLET' : '统一钱包' }}</span>
        <h3>{{ isEnglish ? 'One-Time Wallet Recharge' : '灵活充值，无自动续费捆绑' }}</h3>
        <p>{{ isEnglish ? 'Top up your account balance via published plans, custom amounts, or redemption codes in the console.' : '支持套餐充值、自定义金额或兑换码入账，余额统一用于所有模型 API 调用。' }}</p>
        <ul class="pricing-points">
          <li>{{ isEnglish ? 'No mandatory monthly subscription or auto-renewal' : '一次性钱包充值，不隐含订阅或自动续费' }}</li>
          <li>{{ isEnglish ? 'Downloadable invoices & payment receipts' : '付款后支持自助下载账单与支付收据' }}</li>
          <li>{{ isEnglish ? 'Real-time ledger & balance history' : '余额变动流水实时落账，随时核对' }}</li>
        </ul>
        <el-button type="primary" @click="router.push('/console/wallet')">{{ isEnglish ? 'View Recharge Plans →' : '查看充值方案 →' }}</el-button>
      </article>

      <article v-if="shopGptEnabled" class="pricing-card pricing-card-enhanced product-pricing-card">
        <div class="product-pricing-cover">
          <img src="https://shopgpt.plus/assets/cache/general/image/202603191955477249694.jpg" alt="GPT RT Plus 成品号（欧洲渠道）" />
        </div>
        <h3>GPT RT Plus 成品号（欧洲渠道）</h3>
        <strong>启用后实时询价</strong>
        <p>该外部商品只有在运营方显式开启功能开关后才展示，价格以商品页服务端询价为准。</p>
        <el-button type="primary" @click="router.push('/item')">查看商品</el-button>
      </article>
    </div>

    <div class="pricing-disclosure-box">
      <p class="pricing-disclosure">{{ isEnglish ? 'The final payment currency, taxes (if applicable), credited amount and exchange rate are shown at checkout before payment. Model usage is charged separately at the published model rate. No subscription or automatic renewal is implied by a one-time wallet top-up.' : '最终支付币种、适用税费、到账额度与汇率请在付款前核对订单。模型调用另按模型价格计费；一次性钱包充值不代表自动续费。' }}</p>
      <p class="pricing-disclosure pricing-links">
        <router-link to="/refund">{{ isEnglish ? 'Refunds and cancellation' : '退款与取消' }}</router-link>
        <span>·</span>
        <router-link to="/terms">{{ isEnglish ? 'Terms' : '服务条款' }}</router-link>
        <span>·</span>
        <router-link to="/ai-data">{{ isEnglish ? 'AI data processing' : 'AI 数据处理' }}</router-link>
      </p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { isEnglish } from '@/i18n/locale'
import PublicPageIntro from '@/components/PublicPageIntro.vue'

const router = useRouter()
const shopGptEnabled = import.meta.env.VITE_ENABLE_SHOPGPT === 'true'
const disclosure = computed(() => isEnglish.value
  ? 'Published model prices may be displayed in USD; wallet plans and supported payment methods show their actual settlement currency at checkout. Do not assume that an indicative currency conversion is the final charge.'
  : '公开模型价格与钱包方案可能使用不同币种；以支付订单显示的实付币种、金额和到账额度为准。')
</script>

<style scoped>
.pricing-page-section {
  width: min(1400px, calc(100% - 48px));
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 0 0 56px;
}

.pricing-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding: 20px 24px;
  border: 1px solid var(--sp-border, var(--lnx-line));
  border-radius: var(--sp-radius-card, 14px);
  background: var(--sp-glass, var(--lnx-surface));
  backdrop-filter: blur(16px);
  box-shadow: var(--sp-shadow, var(--lnx-shadow-card));
}

.pricing-grid {
  display: grid !important;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)) !important;
  gap: 20px;
  align-items: stretch;
}

.pricing-eyebrow {
  display: inline-block;
  color: var(--lnx-brand-600);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.pricing-header h2 {
  margin: 8px 0 10px;
  font-size: clamp(26px, 2.8vw, 34px);
  color: var(--lnx-text);
}

.pricing-lead {
  margin: 0;
  max-width: 64ch;
  color: var(--lnx-text-muted);
  font-size: 15px;
  line-height: 1.7;
}

.pricing-header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.pricing-card-enhanced {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 28px;
}

.pricing-card-enhanced::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: var(--sp-accent-gradient, linear-gradient(90deg, #06b6d4, #2563eb));
}

.pricing-card-featured {
  border-color: var(--lnx-brand-500) !important;
  box-shadow: 0 0 0 1px var(--lnx-brand-500), var(--sp-shadow-hover) !important;
}

.pricing-pill {
  display: inline-block;
  width: fit-content;
  padding: 3px 10px;
  border: 1px solid var(--lnx-line);
  border-radius: 999px;
  background: var(--lnx-surface-soft);
  color: var(--lnx-text-muted);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.pricing-pill.featured {
  border-color: var(--lnx-brand-100);
  background: var(--lnx-brand-50);
  color: var(--lnx-brand-700);
}

.pricing-card-enhanced h3 {
  margin: 0;
  font-size: 20px;
  color: var(--lnx-text);
}

.pricing-card-enhanced > p {
  margin: 0;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.65;
}

.pricing-points {
  margin: 4px 0 auto;
  padding: 14px 0 6px;
  border-top: 1px solid var(--lnx-line);
  list-style: none;
  display: grid;
  gap: 8px;
}

.pricing-points li {
  position: relative;
  padding-left: 16px;
  color: var(--lnx-text-regular);
  font-size: 13px;
  line-height: 1.55;
}

.pricing-points li::before {
  content: "";
  position: absolute;
  left: 0;
  top: 7px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--lnx-brand-600);
}

.pricing-card-enhanced .el-button {
  align-self: flex-start;
  margin-top: 8px;
}

.pricing-disclosure-box {
  padding: 18px 22px;
  border: 1px solid var(--lnx-line);
  border-radius: var(--lnx-radius-card);
  background: var(--lnx-surface);
  display: grid;
  gap: 10px;
}

.pricing-disclosure-box p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--lnx-text-muted);
}

.pricing-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pricing-links a {
  color: var(--lnx-text-link);
  text-decoration: none;
  font-weight: 600;
}

.pricing-links a:hover {
  text-decoration: underline;
}
</style>
