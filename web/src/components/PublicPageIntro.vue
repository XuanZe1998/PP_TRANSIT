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
  padding: 36px 0 12px;
}

.public-page-intro h1 {
  margin: 0 0 12px;
  color: var(--lnx-text);
  font-size: clamp(26px, 3.4vw, 36px);
  font-weight: 800;
  letter-spacing: -0.025em;
  line-height: 1.2;
}

.public-page-intro p {
  margin: 0 0 8px;
  max-width: 820px;
  color: var(--lnx-text-muted);
  font-size: 14px;
  line-height: 1.75;
}
</style>
