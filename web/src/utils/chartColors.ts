import { computed } from 'vue'
import { themeMode } from './theme'

// Canvas charts need resolved colors when the document theme changes.
export const chartColors = computed(() => {
  const theme = themeMode.value
  const styles = getComputedStyle(document.documentElement)
  const token = (name: string) => styles.getPropertyValue('--lnx-' + name).trim()
  return {
    theme,
    palette: ['brand-600', 'success', 'violet', 'warning', 'danger', 'text-regular', 'brand-700', 'text-muted', 'line-strong'].map(token),
    text: token('text-regular'),
    line: token('line'),
    surface: token('surface'),
  }
})
