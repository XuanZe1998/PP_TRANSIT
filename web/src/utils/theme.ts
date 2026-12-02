import { ref } from 'vue'

export type ThemeMode = 'light' | 'dark'

const STORAGE_KEY = 'linknux-theme'

function readStoredTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'light'
  try {
    const stored = window.localStorage.getItem(STORAGE_KEY)
    if (stored === 'dark' || stored === 'light') return stored
  } catch {
    // Ignore storage restriction in private contexts.
  }
  return 'light'
}

export const themeMode = ref<ThemeMode>(readStoredTheme())

export function applyTheme(mode: ThemeMode) {
  themeMode.value = mode
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', mode)
    document.documentElement.classList.toggle('dark', mode === 'dark')
  }
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.setItem(STORAGE_KEY, mode)
    } catch {
      // Ignore storage write errors.
    }
  }
}

export function toggleTheme() {
  applyTheme(themeMode.value === 'dark' ? 'light' : 'dark')
}

export function initTheme() {
  applyTheme(readStoredTheme())
}
