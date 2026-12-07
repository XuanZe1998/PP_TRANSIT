<template>
  <section v-if="copy" class="site-section public-page-intro">
    <p class="spatial-eyebrow">{{ pagePath === '/pricing' ? 'SPATIAL BILLING & PRICING' : 'SPATIAL DEVELOPER DOCS' }}</p>
    <h1>{{ copy.heading }}</h1>
    <p>{{ copy.summary }}</p>
    <p>{{ copy.detail }}</p>
  </section>
</template>
<script setup lang="ts">
import { computed } from 'vue'
import { isEnglish } from '@/i18n/locale'
import { getPublicPage } from '@/seo/pages.mjs'
const props = defineProps<{ pagePath: string }>()
const copy = computed(() => {
  const page = getPublicPage(props.pagePath)
  return page && (isEnglish.value ? page.en : page.zh)
})
</script>
<style scoped>
.public-page-intro {
  position: relative;
  overflow: hidden;
  width: min(1400px, calc(100% - 48px));
  margin: 24px auto 20px;
  padding: 24px 28px;
  border: 1px solid var(--sp-border, var(--lnx-line));
  border-radius: var(--sp-radius-card, 14px);
  background: var(--sp-glass, var(--lnx-surface)) !important;
  backdrop-filter: blur(16px);
  box-shadow: var(--sp-shadow, var(--lnx-shadow-card));
}

.public-page-intro::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: var(--sp-accent-gradient, linear-gradient(90deg, #06b6d4, #2563eb));
}

.public-page-intro h1 {
  margin: 0 0 10px;
  color: var(--lnx-text);
  font-size: clamp(26px, 2.8vw, 38px);
  font-weight: 800;
  letter-spacing: -0.03em;
  line-height: 1.2;
}

.public-page-intro p {
  margin: 0 0 6px;
  max-width: 820px;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.7;
}

.public-page-intro p:last-child {
  margin-bottom: 0;
}

@media (max-width: 720px) {
  .public-page-intro {
    width: calc(100% - 28px);
    padding: 18px 16px;
  }
}
</style>
