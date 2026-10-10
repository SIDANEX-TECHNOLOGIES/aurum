import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  const isDark = ref(localStorage.getItem('aurum-theme') === 'dark' || true)

  const applyTheme = () => {
    if (isDark.value) {
      document.documentElement.classList.add('dark')
      localStorage.setItem('aurum-theme', 'dark')
    } else {
      document.documentElement.classList.remove('dark')
      localStorage.setItem('aurum-theme', 'light')
    }
  }

  const toggleTheme = () => {
    isDark.value = !isDark.value
    applyTheme()
  }

  // Initial apply
  applyTheme()

  return {
    isDark,
    toggleTheme,
    applyTheme
  }
})
