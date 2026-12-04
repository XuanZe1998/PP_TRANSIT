<template>
  <footer class="site-legal-footer">
    <div class="footer-inner">
      <div class="footer-identity">
        <div class="footer-brand">
          <img :src="siteConfig.logoUrl" alt="" />
          <strong>{{ siteConfig.name }}</strong>
        </div>
        <p class="footer-tagline">{{ en ? 'Unified OpenAI-compatible API gateway, model catalog, and AI workspace.' : '面向开发者与团队的统一 AI 模型聚合网关、定价目录与创作平台。' }}</p>
        <div class="footer-operator">
          <span v-if="operator">{{ operator }}</span>
          <span v-if="legal?.registration">{{ legal.registration }}</span>
          <span v-if="address">{{ address }}</span>
          <a v-if="legal?.contact_email" :href="`mailto:${legal.contact_email}`">{{ legal.contact_email }}</a>
        </div>
      </div>

      <div class="footer-columns">
        <div class="footer-col">
          <h3>{{ en ? 'Product' : '产品' }}</h3>
          <router-link to="/market">{{ en ? 'Model Market' : '模型广场' }}</router-link>
          <router-link to="/studio">{{ en ? 'AI Studio' : 'AI 创作' }}</router-link>
          <router-link to="/services">{{ en ? 'AI Subscriptions' : 'AI 订阅' }}</router-link>
          <router-link to="/pricing">{{ en ? 'Pricing' : '价格说明' }}</router-link>
        </div>
        <div class="footer-col">
          <h3>{{ en ? 'Developers' : '开发者' }}</h3>
          <router-link to="/docs">{{ en ? 'Documentation' : '开发文档' }}</router-link>
          <router-link to="/console/keys">{{ en ? 'API Keys' : 'API Key 管理' }}</router-link>
          <router-link to="/console/playground">{{ en ? 'Playground' : '在线调试' }}</router-link>
          <router-link to="/console/model-probe">{{ en ? 'Model Probe' : '模型鉴别' }}</router-link>
        </div>
        <nav class="footer-col footer-legal-col" :aria-label="en ? 'Legal and support' : '法律与支持'">
          <h3>{{ en ? 'Legal & Support' : '法律与支持' }}</h3>
          <div class="footer-legal-grid">
            <router-link v-for="item in legalLinks" :key="item.path" :to="item.path">{{ en ? item.en : item.zh }}</router-link>
            <button v-if="analyticsConfigured" type="button" @click="openCookiePreferences">{{ en ? 'Cookie preferences' : 'Cookie 偏好设置' }}</button>
          </div>
        </nav>
      </div>
    </div>
  </footer>
</template>
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import http from '@/utils/http'
import { siteConfig } from '@/config/site'
import { isEnglish } from '@/i18n/locale'
import { legalLinks } from '@/config/legal'
import { analyticsConfigured, openCookiePreferences } from '@/utils/cookieConsent'
const en = isEnglish
const legal = ref<Record<string, string> | null>(null)
const operator = computed(() => legal.value?.operator === 'LinkNux API 服务平台' ? '' : legal.value?.operator)
const address = computed(() => legal.value?.address === '请以运营主体公示信息为准' ? '' : legal.value?.address)
onMounted(async () => { try { legal.value = (await http.get('/api/public/legal')).data } catch { /* Keep links available during an API outage. */ } })
</script>
<style scoped>
.site-legal-footer {
  background: var(--lnx-surface);
  color: var(--lnx-text-muted);
  padding: 48px 0 44px;
  font-size: 13px;
}

.footer-inner {
  width: min(var(--lnx-content-width, 1248px), calc(100% - 48px));
  margin: auto;
  display: grid;
  grid-template-columns: minmax(200px, 280px) minmax(0, 1fr);
  gap: 32px;
}

.footer-identity {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.footer-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.footer-brand img {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  object-fit: contain;
}

.footer-brand strong {
  font-size: 16px;
  font-weight: 700;
  color: var(--lnx-text);
  letter-spacing: -0.02em;
}

.footer-tagline {
  margin: 0;
  line-height: 1.65;
  color: var(--lnx-text-muted);
}

.footer-operator {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
}

.footer-columns {
  display: grid;
  grid-template-columns: minmax(100px, 128px) minmax(110px, 144px) minmax(0, 1fr);
  gap: 20px;
  min-width: 0;
}

.footer-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.footer-col h3 {
  margin: 0 0 2px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--lnx-text);
}

.footer-legal-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, auto));
  gap: 10px 14px;
  min-width: 0;
}

.site-legal-footer a,
.site-legal-footer button {
  color: var(--lnx-text-muted);
  text-decoration: none;
  background: none;
  border: 0;
  padding: 0;
  text-align: left;
  cursor: pointer;
  font: inherit;
}

.site-legal-footer a:hover,
.site-legal-footer button:hover {
  color: var(--lnx-text);
  text-decoration: underline;
}

@media (max-width: 900px) {
  .footer-inner {
    grid-template-columns: minmax(0, 1fr);
    gap: 32px;
  }
  .footer-columns {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .footer-legal-col {
    grid-column: 1 / -1;
  }
}

@media (max-width: 680px) {
  .footer-inner {
    width: calc(100% - 32px);
  }
  .footer-legal-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px 14px;
  }
  .site-legal-footer a,
  .site-legal-footer button {
    overflow-wrap: anywhere;
  }
}
</style>
