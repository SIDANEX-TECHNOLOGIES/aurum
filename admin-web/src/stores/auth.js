import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import axios from 'axios'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('aurum-token') || null)
  const refreshToken = ref(localStorage.getItem('aurum-refresh-token') || null)
  const user = ref(JSON.parse(localStorage.getItem('aurum-user') || 'null'))

  const isAuthenticated = computed(() => !!token.value)
  const role = computed(() => user.value?.role || 'CASHIER')
  const permissions = computed(() => user.value?.permissions || [])

  const hasPermission = (permission) => {
    if (role.value === 'OWNER' || role.value === 'SUPER_ADMIN') return true
    return permissions.value.includes(permission)
  }

  const setAuth = (authData) => {
    token.value = authData.accessToken
    refreshToken.value = authData.refreshToken
    user.value = authData.staff

    localStorage.setItem('aurum-token', authData.accessToken)
    localStorage.setItem('aurum-refresh-token', authData.refreshToken)
    localStorage.setItem('aurum-user', JSON.stringify(authData.staff))

    axios.defaults.headers.common['Authorization'] = `Bearer ${authData.accessToken}`
  }

  const logout = () => {
    token.value = null
    refreshToken.value = null
    user.value = null
    localStorage.removeItem('aurum-token')
    localStorage.removeItem('aurum-refresh-token')
    localStorage.removeItem('aurum-user')
    delete axios.defaults.headers.common['Authorization']
  }

  // Initialize axios header if token exists
  if (token.value) {
    axios.defaults.headers.common['Authorization'] = `Bearer ${token.value}`
  }

  return {
    token,
    refreshToken,
    user,
    isAuthenticated,
    role,
    permissions,
    hasPermission,
    setAuth,
    logout
  }
})
