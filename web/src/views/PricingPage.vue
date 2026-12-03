<template>
  <PublicPageIntro page-path="/pricing" />
  <section id="pricing" class="site-section">
    <div class="section-head">
      <div>
        <h2>模型价格与账户充值</h2>
      </div>
    </div>
    <p class="pricing-disclosure">{{ disclosure }}</p>
    <p class="pricing-disclosure">{{ isEnglish ? 'The final payment currency, taxes (if applicable), credited amount and exchange rate are shown at checkout before payment. Model usage is charged separately at the published model rate. No subscription or automatic renewal is implied by a one-time wallet top-up.' : '最终支付币种、适用税费、到账额度与汇率请在付款前核对订单。模型调用另按模型价格计费；一次性钱包充值不代表自动续费。' }}</p>
    <p class="pricing-disclosure"><router-link to="/refund">{{ isEnglish ? 'Refunds and cancellation' : '退款与取消' }}</router-link> · <router-link to="/terms">{{ isEnglish ? 'Terms' : '服务条款' }}</router-link> · <router-link to="/ai-data">{{ isEnglish ? 'AI data processing' : 'AI 数据处理' }}</router-link></p>
    <div class="pricing-grid">
      <article class="pricing-card">
        <h3>模型价格</h3>
        <p>按模型查看输入、输出与缓存价格。</p>
        <el-button @click="router.push('/market')">浏览模型广场</el-button>
      </article>
      <article class="pricing-card">
        <h3>账户充值</h3>
        <p>登录钱包查看当前可用的充值方案。</p>
        <el-button type="primary" @click="router.push('/console/wallet')">查看充值方案</el-button>
      </article>
      <article v-if="shopGptEnabled" class="pricing-card product-pricing-card">
        <div class="product-pricing-cover">
          <img src="https://shopgpt.plus/assets/cache/general/image/202603191955477249694.jpg" alt="GPT RT Plus 成品号（欧洲渠道）" />
        </div>
        <h3>GPT RT Plus 成品号（欧洲渠道）</h3>
        <strong>启用后实时询价</strong>
        <p>该外部商品只有在运营方显式开启功能开关后才展示，价格以商品页服务端询价为准。</p>
        <el-button type="primary" @click="router.push('/item')">查看商品</el-button>
      </article>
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
