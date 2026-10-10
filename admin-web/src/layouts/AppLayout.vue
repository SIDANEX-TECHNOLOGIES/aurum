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
        <router-link
          v-for="item in navItems"
          :key="item.path"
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
      </nav>

      <!-- Tenant Switcher Footer -->
      <div class="p-3 border-t border-gray-100 dark:border-slate-800">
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

          <!-- User Profile Mock -->
          <div class="flex items-center gap-2 pl-2 border-l border-gray-200 dark:border-slate-800">
            <div class="w-8 h-8 rounded-full bg-gradient-to-tr from-amber-500 to-amber-300 text-slate-900 font-bold text-xs flex items-center justify-center">
              AD
            </div>
            <div class="hidden md:flex flex-col text-left">
              <span class="text-xs font-semibold text-gray-800 dark:text-slate-200">Admin</span>
              <span class="text-[10px] text-gray-400 dark:text-slate-500">Super Owner</span>
            </div>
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
import { useI18n } from 'vue-i18n'
import { useThemeStore } from '../stores/theme'
import { useTenantStore } from '../stores/tenant'
import {
  LayoutDashboard,
  Layers,
  Settings,
  Sun,
  Moon
} from 'lucide-vue-next'

const { t, locale } = useI18n()
const themeStore = useThemeStore()
const tenantStore = useTenantStore()

const navItems = computed(() => [
  { path: '/', label: t('nav.dashboard'), icon: LayoutDashboard },
  { path: '/schemes', label: t('nav.schemes'), icon: Layers },
  { path: '/settings', label: t('nav.settings'), icon: Settings }
])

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
</script>
