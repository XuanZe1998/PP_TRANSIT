<template>
  <nav v-if="utilityNavigation" class="utility-nav" :aria-label="siteConfig.name">
    <RouterLink to="/"><img :src="siteConfig.logoUrl" alt="" />{{ siteConfig.name }}</RouterLink>
    <RouterLink v-if="route.meta.role === 'user'" to="/console">返回控制台</RouterLink>
  </nav>
  <router-view />
  <SiteFooter v-if="!route.path.startsWith('/admin')" />
  <CookieConsent />
  <AuthDialog v-if="showAuthDialog" />
  <AgreementGate v-if="showAgreementGate" />
  <ContactWidget />
  <LocaleSwitch />
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent } from 'vue'
import { useRoute } from 'vue-router'
import LocaleSwitch from '@/components/LocaleSwitch.vue'
import SiteFooter from '@/components/SiteFooter.vue'
import CookieConsent from '@/components/CookieConsent.vue'

import { siteConfig } from '@/config/site'

const route = useRoute()
const utilityNavigation = computed(() => Boolean(route.meta.legalKind) || route.path === '/console/organization'
  || route.path === '/console/referrals' || route.path.startsWith('/billing/') || route.path === '/payment/result'
  || route.path.endsWith('/redeem'))
const AuthDialog = defineAsyncComponent(() => import('@/components/AuthDialog.vue'))
const AgreementGate = defineAsyncComponent(() => import('@/components/AgreementGate.vue'))
const ContactWidget = defineAsyncComponent(() => import('@/components/ContactWidget.vue'))
const showAuthDialog = computed(() => route.query.auth === 'login' || route.query.auth === 'register' || route.query.auth === 'reset')
const showAgreementGate = computed(() => route.meta.role === 'user')
</script>
