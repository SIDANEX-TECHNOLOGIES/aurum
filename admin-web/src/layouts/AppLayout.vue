<template>
  <div class="flex h-screen bg-gray-50 dark:bg-slate-950 overflow-hidden font-sans">
    <!-- Sidebar -->
    <aside class="w-64 bg-white dark:bg-slate-900 border-r border-gray-200 dark:border-slate-800 flex flex-col transition-all duration-300 z-20">
      <!-- Store Branding Header -->
      <div class="h-16 flex items-center px-6 border-b border-gray-100 dark:border-slate-800 gap-3">
        <div class="w-9 h-9 rounded-lg gold-gradient flex items-center justify-center shadow-md shadow-amber-500/20 text-slate-950 font-bold text-lg">
          {{ tenantStore.currentTenant.name.charAt(0) }}
        </div>
        <div class="flex flex-col min-w-0">
          <span class="font-bold text-sm truncate text-gray-900 dark:text-white">
            {{ tenantStore.currentTenant.displayName }}
          </span>
          <span class="text-xs text-amber-600 dark:text-amber-400 font-medium">
            {{ $t('common.platformSubtitle') }}
          </span>
        </div>
      </div>

      <!-- Navigation Links -->
      <nav class="flex-1 overflow-y-auto px-3 py-4 space-y-1">
        <template v-for="item in visibleNavItems" :key="item.path">
          <router-link
            :to="item.path"
            class="flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all duration-150 group"
            :class="[
              $route.path === item.path
                ? 'bg-amber-50 text-amber-700 dark:bg-amber-500/10 dark:text-amber-400 font-semibold'
                : 'text-gray-600 hover:text-gray-900 dark:text-slate-400 dark:hover:text-white hover:bg-gray-100 dark:hover:bg-slate-800/60'
            ]"
          >
            <component
              :is="item.icon"
              class="w-5 h-5 transition-transform group-hover:scale-110"
              :class="$route.path === item.path ? 'text-amber-600 dark:text-amber-400' : 'text-gray-400 dark:text-slate-500'"
            />
            <span>{{ item.label }}</span>
          </router-link>
        </template>
      </nav>

      <!-- Tenant Switcher Footer -->
      <div class="p-3 border-t border-gray-100 dark:border-slate-800 space-y-2">
        <div class="bg-gray-50 dark:bg-slate-800/50 p-2.5 rounded-xl border border-gray-200/60 dark:border-slate-700/60">
          <label class="block text-xs font-semibold text-gray-500 dark:text-slate-400 mb-1">
            {{ $t('common.switchTenant') }}
          </label>
          <select
            class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded-lg p-1.5 font-medium text-gray-800 dark:text-slate-200 focus:outline-none focus:ring-1 focus:ring-amber-500"
            :value="tenantStore.currentTenant.code"
            @change="onTenantChange"
          >
            <option v-for="t in tenantStore.availableTenants" :key="t.code" :value="t.code">
              {{ t.name }}
            </option>
          </select>
        </div>
      </div>
    </aside>

    <!-- Main Content Area -->
    <div class="flex-1 flex flex-col min-w-0 overflow-hidden">
      <!-- Topbar -->
      <header class="h-16 bg-white/80 dark:bg-slate-900/80 backdrop-blur-md border-b border-gray-200 dark:border-slate-800 flex items-center justify-between px-6 z-10">
        <!-- Breadcrumbs -->
        <div class="flex items-center gap-2 text-sm text-gray-500 dark:text-slate-400">
          <span class="hover:text-gray-700 dark:hover:text-slate-200 cursor-pointer">AURUM</span>
          <span>/</span>
          <span class="font-medium text-gray-900 dark:text-white capitalize">
            {{ $route.meta.title || 'Dashboard' }}
          </span>
        </div>

        <!-- Topbar Right Controls -->
        <div class="flex items-center gap-3">
          <!-- Language Selector -->
          <div class="flex items-center bg-gray-100 dark:bg-slate-800 rounded-lg p-0.5 border border-gray-200 dark:border-slate-700 text-xs font-medium">
            <button
              v-for="lang in ['en', 'ta', 'hi']"
              :key="lang"
              @click="changeLang(lang)"
              class="px-2 py-1 rounded transition-colors"
              :class="locale === lang ? 'bg-white dark:bg-slate-900 text-amber-600 dark:text-amber-400 shadow-sm font-semibold' : 'text-gray-500 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200'"
            >
              {{ lang.toUpperCase() }}
            </button>
          </div>

          <!-- Theme Toggle Button -->
          <button
            @click="themeStore.toggleTheme()"
            class="p-2 rounded-lg text-gray-500 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800 transition-colors"
            :title="themeStore.isDark ? $t('common.light') : $t('common.dark')"
          >
            <Sun v-if="themeStore.isDark" class="w-5 h-5 text-amber-400" />
            <Moon v-else class="w-5 h-5 text-slate-700" />
          </button>

          <!-- User Profile -->
          <div class="flex items-center gap-2 pl-2 border-l border-gray-200 dark:border-slate-800">
            <div class="w-8 h-8 rounded-full bg-gradient-to-tr from-amber-500 to-amber-300 text-slate-950 font-bold text-xs flex items-center justify-center">
              {{ (authStore.user?.fullName || 'AD').substring(0, 2).toUpperCase() }}
            </div>
            <div class="hidden md:flex flex-col text-left">
              <span class="text-xs font-semibold text-gray-800 dark:text-slate-200">
                {{ authStore.user?.fullName || 'Staff User' }}
              </span>
              <span class="text-[10px] text-amber-600 dark:text-amber-400 font-medium">
                {{ authStore.role }}
              </span>
            </div>
            <!-- Logout Button -->
            <button
              @click="handleLogout"
              class="p-1.5 ml-2 rounded-lg text-gray-400 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/30 transition-colors"
              title="Sign Out"
            >
              <LogOut class="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      <!-- Scrollable Main View -->
      <main class="flex-1 overflow-y-auto p-6 bg-gray-50 dark:bg-slate-950">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useThemeStore } from '../stores/theme'
import { useTenantStore } from '../stores/tenant'
import { useAuthStore } from '../stores/auth'
import {
  LayoutDashboard,
  Layers,
  Users,
  ShieldAlert,
  Building2,
  ShieldCheck,
  ToggleRight,
  Settings,
  Sun,
  Moon,
  LogOut,
  UserCheck,
  BookOpen,
  Gift,
  CreditCard,
  TrendingUp,
  Coins,
  Banknote,
  BellRing,
  Award,
  ShoppingBag,
  Package,
  ScanBarcode,
  Receipt,
  FileBarChart,
  Headphones,
  Activity
} from 'lucide-vue-next'

const router = useRouter()
const { t, locale } = useI18n()
const themeStore = useThemeStore()
const tenantStore = useTenantStore()
const authStore = useAuthStore()

const allNavItems = [
  { path: '/', label: 'Executive AI Dashboard', icon: LayoutDashboard, roles: ['*'] },
  { path: '/reports', label: '32+ Reports & Analytics', icon: FileBarChart, roles: ['*'] },
  { path: '/invoices', label: 'POS Billing & GST', icon: Receipt, roles: ['*'] },
  { path: '/inventory', label: 'Physical Inventory', icon: ScanBarcode, roles: ['*'] },
  { path: '/gifts', label: 'Gift Stock', icon: Gift, roles: ['*'] },
  { path: '/customers', label: 'Customers', icon: UserCheck, roles: ['*'] },
  { path: '/kyc-reviews', label: 'KYC Reviews', icon: ShieldAlert, roles: ['OWNER', 'BRANCH_MANAGER'] },
  { path: '/schemes', label: 'Scheme Plans', icon: Layers, roles: ['*'] },
  { path: '/enrolments', label: 'Chit Enrolments', icon: BookOpen, roles: ['*'] },
  { path: '/redemptions', label: 'Redemptions', icon: Gift, roles: ['*'] },
  { path: '/payments', label: 'Payments & Receipts', icon: CreditCard, roles: ['*'] },
  { path: '/rates', label: 'Bullion Rates', icon: TrendingUp, roles: ['*'] },
  { path: '/digigold', label: 'Digi Gold Vault', icon: Coins, roles: ['*'] },
  { path: '/agent-handovers', label: 'Field Collections', icon: Banknote, roles: ['*'] },
  { path: '/notifications', label: 'Campaigns & Alerts', icon: BellRing, roles: ['*'] },
  { path: '/loyalty', label: 'Loyalty & Rewards', icon: Award, roles: ['*'] },
  { path: '/catalog', label: 'E-Commerce Catalog', icon: ShoppingBag, roles: ['*'] },
  { path: '/orders', label: 'Orders & Logistics', icon: Package, roles: ['*'] },
  { path: '/support', label: 'Support & Helpdesk', icon: Headphones, roles: ['*'] },
  { path: '/tenant-health', label: 'Platform Telemetry', icon: Activity, roles: ['OWNER', 'SUPER_ADMIN'] },
  { path: '/staff', label: 'Staff Directory', icon: Users, roles: ['OWNER', 'BRANCH_MANAGER'] },
  { path: '/branches', label: 'Branches', icon: Building2, roles: ['OWNER'] },
  { path: '/roles', label: 'Roles & RBAC', icon: ShieldCheck, roles: ['OWNER'] },
  { path: '/features', label: 'Feature Flags', icon: ToggleRight, roles: ['OWNER'] },
  { path: '/settings', label: 'Store Settings', icon: Settings, roles: ['*'] }
]

const visibleNavItems = computed(() => {
  const currentRole = authStore.role
  return allNavItems.filter(item => {
    if (item.roles.includes('*')) return true
    if (currentRole === 'OWNER' || currentRole === 'SUPER_ADMIN') return true
    return item.roles.includes(currentRole)
  })
})

const changeLang = (lang) => {
  locale.value = lang
}

const onTenantChange = (e) => {
  const code = e.target.value
  const found = tenantStore.availableTenants.find(t => t.code === code)
  if (found) {
    tenantStore.switchTenant(found)
  }
}

const handleLogout = () => {
  authStore.logout()
  router.push('/login')
}
</script>
