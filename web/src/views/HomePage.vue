<template>
  <div class="home-page">
    <section class="site-hero">
      <div class="hero-copy">
        <p class="spatial-eyebrow">SPATIAL AI GATEWAY</p>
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
        <div class="gateway-art-frame">
          <svg class="gateway-network" viewBox="0 0 420 320" role="img" :aria-label="isEnglish ? 'One unified API core connected to many AI models' : '一个统一 API 核心连接众多 AI 模型'">
            <defs>
              <radialGradient id="hubGlow" cx="50%" cy="50%" r="50%">
                <stop offset="0%" />
                <stop offset="55%" />
                <stop offset="100%" />
              </radialGradient>
              <radialGradient id="panelTint" cx="50%" cy="46%" r="62%">
                <stop offset="0%" />
                <stop offset="70%" />
                <stop offset="100%" />
              </radialGradient>
              <linearGradient id="hubCore" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" />
                <stop offset="55%" />
                <stop offset="100%" />
              </linearGradient>
              <linearGradient id="lg1" gradientUnits="userSpaceOnUse" x1="210" y1="160" x2="210" y2="55">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="lg2" gradientUnits="userSpaceOnUse" x1="210" y1="160" x2="305" y2="129">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="lg3" gradientUnits="userSpaceOnUse" x1="210" y1="160" x2="269" y2="241">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="lg4" gradientUnits="userSpaceOnUse" x1="210" y1="160" x2="151" y2="241">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="lg5" gradientUnits="userSpaceOnUse" x1="210" y1="160" x2="115" y2="129">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="nodeQwen" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="nodeClaude" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="nodeDeepSeek" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="nodeGemini" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
              <linearGradient id="nodeGPT" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" /><stop offset="100%" />
              </linearGradient>
            </defs>

            <rect class="net-bg" x="0" y="0" width="420" height="320" />

            <circle class="net-glow" cx="210" cy="160" r="150" />

            <g class="net-ring">
              <circle cx="210" cy="160" r="108" />
              <circle cx="210" cy="160" r="140" />
            </g>

            <g class="net-pulse">
              <circle class="pulse p1" cx="210" cy="160" r="30" />
              <circle class="pulse p2" cx="210" cy="160" r="30" />
              <circle class="pulse p3" cx="210" cy="160" r="30" />
            </g>

            <g class="net-lines">
              <line class="ln" style="--g:url(#lg1)" x1="210" y1="160" x2="210" y2="55" />
              <line class="ln" style="--g:url(#lg2)" x1="210" y1="160" x2="305" y2="129" />
              <line class="ln" style="--g:url(#lg3)" x1="210" y1="160" x2="269" y2="241" />
              <line class="ln" style="--g:url(#lg4)" x1="210" y1="160" x2="151" y2="241" />
              <line class="ln" style="--g:url(#lg5)" x1="210" y1="160" x2="115" y2="129" />
            </g>

            <g class="net-sparks">
              <circle class="spark s-qwen" r="3.6" fill="url(#nodeQwen)">
                <animateMotion dur="2.6s" repeatCount="indefinite" path="M210,160 L210,55" />
              </circle>
              <circle class="spark s-claude" r="3.6" fill="url(#nodeClaude)">
                <animateMotion dur="2.6s" repeatCount="indefinite" begin="0.5s" path="M210,160 L305,129" />
              </circle>
              <circle class="spark s-deepseek" r="3.6" fill="url(#nodeDeepSeek)">
                <animateMotion dur="2.6s" repeatCount="indefinite" begin="1s" path="M210,160 L269,241" />
              </circle>
              <circle class="spark s-gemini" r="3.6" fill="url(#nodeGemini)">
                <animateMotion dur="2.6s" repeatCount="indefinite" begin="1.5s" path="M210,160 L151,241" />
              </circle>
              <circle class="spark s-gpt" r="3.6" fill="url(#nodeGPT)">
                <animateMotion dur="2.6s" repeatCount="indefinite" begin="2s" path="M210,160 L115,129" />
              </circle>
            </g>

            <g class="net-node n-qwen" style="--d:0s">
              <circle class="node-badge" cx="210" cy="55" r="15" />
              <image class="node-icon" href="/model-icons/qwen.svg" x="201" y="46" width="18" height="18" />
              <text x="210" y="32" text-anchor="middle">Qwen</text>
            </g>
            <g class="net-node n-claude" style="--d:.3s">
              <circle class="node-badge" cx="305" cy="129" r="15" />
              <image class="node-icon" href="/model-icons/anthropic.svg" x="296" y="120" width="18" height="18" />
              <text x="305" y="106" text-anchor="middle">Claude</text>
            </g>
            <g class="net-node n-deepseek" style="--d:.6s">
              <circle class="node-badge" cx="269" cy="241" r="15" />
              <image class="node-icon" href="/model-icons/deepseek.svg" x="260" y="232" width="18" height="18" />
              <text x="269" y="266" text-anchor="middle">DeepSeek</text>
            </g>
            <g class="net-node n-gemini" style="--d:.9s">
              <circle class="node-badge" cx="151" cy="241" r="15" />
              <image class="node-icon" href="/model-icons/gemini.svg" x="142" y="232" width="18" height="18" />
              <text x="151" y="266" text-anchor="middle">Gemini</text>
            </g>
            <g class="net-node n-gpt" style="--d:1.2s">
              <circle class="node-badge" cx="115" cy="129" r="15" />
              <image class="node-icon" href="/openai-icon.svg" x="106" y="120" width="18" height="18" />
              <text x="115" y="106" text-anchor="middle">GPT</text>
            </g>

            <g class="net-hub">
              <circle class="hub-outer" cx="210" cy="160" r="40" />
              <circle class="hub-core" cx="210" cy="160" r="20" />
              <text class="net-hub-label" x="210" y="164" text-anchor="middle">API</text>
            </g>
          </svg>
          <p class="gateway-art-caption">
            {{ isEnglish ? 'One core. Every model, one unified API.' : '一个核心，万般模型，统一 API。' }}
          </p>
        </div>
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
