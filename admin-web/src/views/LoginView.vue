<template>
  <div class="min-h-screen bg-slate-950 flex items-center justify-center p-4 relative overflow-hidden font-sans">
    <!-- Ambient Gold Glow -->
    <div class="absolute -top-40 -right-40 w-96 h-96 rounded-full bg-amber-500/10 blur-3xl pointer-events-none"></div>
    <div class="absolute -bottom-40 -left-40 w-96 h-96 rounded-full bg-amber-600/10 blur-3xl pointer-events-none"></div>

    <div class="w-full max-w-md bg-slate-900 border border-slate-800 rounded-3xl p-8 shadow-2xl relative z-10 backdrop-blur-xl">
      <!-- Store Header with Dynamic Branding -->
      <div class="text-center space-y-3 mb-8">
        <div class="w-16 h-16 rounded-2xl gold-gradient mx-auto flex items-center justify-center text-slate-950 font-black text-2xl shadow-lg shadow-amber-500/20">
          {{ tenantStore.currentTenant.displayName?.charAt(0) || 'A' }}
        </div>
        <div>
          <h2 class="text-2xl font-bold text-white tracking-tight">
            {{ tenantStore.currentTenant.displayName }}
          </h2>
          <p class="text-xs text-amber-400 font-medium tracking-wide uppercase mt-1">
            Staff & Back-Office Portal
          </p>
        </div>
      </div>

      <!-- Error Alert -->
      <div v-if="errorMessage" class="mb-5 p-3 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-400 text-xs font-medium flex items-center gap-2">
        <AlertCircle class="w-4 h-4 shrink-0" />
        <span>{{ errorMessage }}</span>
      </div>

      <!-- Login Form -->
      <form @submit.prevent="handleLogin" class="space-y-4">
        <div>
          <label class="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5">
            Store / Tenant
          </label>
          <select
            v-model="selectedTenantCode"
            @change="onTenantSelect"
            class="w-full px-3.5 py-2.5 rounded-xl bg-slate-800/80 border border-slate-700 text-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-amber-500"
          >
            <option v-for="t in tenantStore.availableTenants" :key="t.code" :value="t.code">
              {{ t.name }} ({{ t.code }})
            </option>
          </select>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5">
            Phone or Username
          </label>
          <input
            v-model="usernameOrPhone"
            type="text"
            required
            placeholder="e.g. 9876543210 or OWNER001"
            class="w-full px-3.5 py-2.5 rounded-xl bg-slate-800/80 border border-slate-700 text-white text-sm placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5">
            Password
          </label>
          <input
            v-model="password"
            type="password"
            required
            placeholder="••••••••"
            class="w-full px-3.5 py-2.5 rounded-xl bg-slate-800/80 border border-slate-700 text-white text-sm placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full mt-2 py-3 rounded-xl font-bold text-sm text-slate-950 transition-all shadow-lg shadow-amber-500/20 flex items-center justify-center gap-2"
          :style="{ backgroundColor: tenantStore.currentTenant.primaryColor || '#d4af37' }"
        >
          <Loader2 v-if="loading" class="w-4 h-4 animate-spin" />
          <span>{{ loading ? 'Signing in...' : 'Sign In to Portal' }}</span>
        </button>
      </form>

      <div class="mt-6 pt-6 border-t border-slate-800/60 text-center text-xs text-slate-500">
        Demo credentials: <span class="text-amber-400 font-mono">9876543210</span> / <span class="text-amber-400 font-mono">Password@123</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTenantStore } from '../stores/tenant'
import { useAuthStore } from '../stores/auth'
import { AlertCircle, Loader2 } from 'lucide-vue-next'
import axios from 'axios'

const router = useRouter()
const tenantStore = useTenantStore()
const authStore = useAuthStore()

const selectedTenantCode = ref(tenantStore.currentTenant.code)
const usernameOrPhone = ref('9876543210')
const password = ref('Password@123')
const loading = ref(false)
const errorMessage = ref('')

const onTenantSelect = () => {
  const found = tenantStore.availableTenants.find(t => t.code === selectedTenantCode.value)
  if (found) {
    tenantStore.switchTenant(found)
  }
}

const handleLogin = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await axios.post('/api/v1/auth/staff/login', {
      usernameOrPhone: usernameOrPhone.value,
      password: password.value,
      tenantCode: selectedTenantCode.value
    })

    if (response.data.success && response.data.data) {
      authStore.setAuth(response.data.data)
      router.push('/')
    }
  } catch (err) {
    errorMessage.value = err.response?.data?.detail || err.response?.data?.message || 'Invalid login credentials'
  } finally {
    loading.value = false
  }
}
</script>
