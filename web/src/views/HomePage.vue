<template>
  <div class="home-page">
    <section class="site-hero">
      <div class="hero-copy">
        <h1 :aria-label="hero.title"><span v-for="(line, i) in heroLines" :key="line" :class="{ 'title-accent': i === heroLines.length - 1 }">{{ line }}</span></h1>
        <p class="hero-desc">{{ hero.description }}</p>
        <p class="hero-promise">{{ hero.promise }}</p>
        <div class="hero-actions">
          <el-button class="hero-primary" type="primary" size="large" @click="openAuth('register')">
            {{ hero.primary }} <span aria-hidden="true">→</span>
          </el-button>
          <el-button class="hero-secondary" size="large" @click="router.push('/market')">
            {{ hero.secondary }}
          </el-button>
        </div>
      </div>

      <div class="gateway-preview">
        <img class="gateway-network" src="/art/gateway-models.webp" fetchpriority="high"
          :alt="isEnglish ? 'One API connects GPT, Claude, Gemini, DeepSeek and Qwen' : '一个接口连接 GPT、Claude、Gemini、DeepSeek 和 Qwen'" />
        <svg class="gateway-signals" viewBox="0 0 724 543" aria-hidden="true" focusable="false">
          <path pathLength="1" d="M296 202 L318 202 Q331 202 337 191 L386 96 Q392 84 405 85 L451 87" />
          <path pathLength="1" d="M279 305 L347 313 Q358 314 362 325 L369 343 Q372 352 382 354 L429 360" />
        </svg>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { isEnglish } from '@/i18n/locale'
import '../styles/home.css'

const route = useRoute()
const router = useRouter()

const hero = computed(() => isEnglish.value ? {
  title: 'One API. Every AI Model.',
  description: 'Access GPT, Claude, Gemini, DeepSeek, Qwen, GLM, Kimi and more through one OpenAI-compatible API.',
  promise: 'One API key. One endpoint. One bill.',
  primary: 'Get your API key',
  secondary: 'Explore models',
} : {
  title: '一个接口，万般智能。',
  description: '通过一个 OpenAI 兼容接口，接入 GPT、Claude、Gemini 和 DeepSeek。',
  promise: '一把密钥，一个端点，一张清晰账单。',
  primary: '立即获取 API Key',
  secondary: '查看模型广场',
})

const heroLines = computed(() => isEnglish.value ? ['One API.', 'Every AI Model.'] : ['一个接口，', '万般智能。'])

const openAuth = (mode: 'login' | 'register') => router.replace({
  path: route.path,
  query: { ...route.query, auth: mode }
})
</script>
