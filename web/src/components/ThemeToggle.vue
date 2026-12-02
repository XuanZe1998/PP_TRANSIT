<template>
  <button
    class="lnx-theme-toggle"
    type="button"
    :aria-label="label"
    :title="label"
    @click="toggleTheme"
  >
    <el-icon><Sunny v-if="themeMode === 'dark'" /><Moon v-else /></el-icon>
  </button>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Moon, Sunny } from '@element-plus/icons-vue'
import { themeMode, toggleTheme } from '@/utils/theme'
import { isEnglish } from '@/i18n/locale'

const label = computed(() => {
  if (isEnglish.value) {
    return themeMode.value === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'
  }
  return themeMode.value === 'dark' ? '切换浅色模式' : '切换深色模式'
})
</script>

<style scoped>
.lnx-theme-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border: 1px solid var(--lnx-line);
  border-radius: 9px;
  background: var(--lnx-surface);
  color: var(--lnx-text-regular);
  cursor: pointer;
  flex-shrink: 0;
}

.lnx-theme-toggle:hover {
  border-color: var(--lnx-brand-500);
  color: var(--lnx-brand-600);
}
</style>
