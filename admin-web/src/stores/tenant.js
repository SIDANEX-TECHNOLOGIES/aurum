import { defineStore } from 'pinia'
import { ref } from 'vue'
import axios from 'axios'

export const useTenantStore = defineStore('tenant', () => {
  const currentTenant = ref({
    code: 'demo-jewellers',
    name: 'Demo Jewellers & Co',
    displayName: 'Demo Jewellers & Co',
    primaryColor: '#d4af37',
    accentColor: '#b8860b',
    logoUrl: null
  })

  const availableTenants = ref([
    { code: 'demo-jewellers', name: 'Demo Jewellers & Co', primaryColor: '#d4af37' },
    { code: 'swarna-palace', name: 'Swarna Palace Jewellers', primaryColor: '#e11d48' },
    { code: 'kalyan-heritage', name: 'Heritage Gold & Diamonds', primaryColor: '#2563eb' }
  ])

  const applyTenantColors = (primary, accent) => {
    const root = document.documentElement
    if (primary) {
      root.style.setProperty('--brand-primary', primary)
    }
    if (accent) {
      root.style.setProperty('--brand-accent', accent)
    }
  }

  const switchTenant = (tenant) => {
    currentTenant.value = {
      ...currentTenant.value,
      ...tenant,
      displayName: tenant.name
    }
    applyTenantColors(tenant.primaryColor, tenant.accentColor || tenant.primaryColor)
  }

  const fetchTenants = async () => {
    try {
      const response = await axios.get('/api/v1/public/tenants')
      if (response.data && response.data.success && response.data.data.length > 0) {
        availableTenants.value = response.data.data
      }
    } catch (e) {
      console.warn('Backend not reachable yet, using seeded tenants fallback')
    }
  }

  // Initial colors
  applyTenantColors(currentTenant.value.primaryColor, currentTenant.value.accentColor)

  return {
    currentTenant,
    availableTenants,
    switchTenant,
    fetchTenants,
    applyTenantColors
  }
})
