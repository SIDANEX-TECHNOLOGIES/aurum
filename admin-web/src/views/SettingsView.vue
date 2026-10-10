<template>
  <div class="space-y-6 max-w-4xl mx-auto">
    <div>
      <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
        Tenant Branding & Settings
      </h1>
      <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
        Customize store name, brand colors, and assets. Changes update the UI in real-time.
      </p>
    </div>

    <div class="bg-white dark:bg-slate-900 p-6 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm space-y-6">
      <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
        <div>
          <label class="block text-xs font-semibold uppercase tracking-wider text-gray-600 dark:text-slate-400 mb-2">
            Store Name
          </label>
          <input
            v-model="tenantStore.currentTenant.displayName"
            type="text"
            class="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white text-sm focus:outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>

        <div>
          <label class="block text-xs font-semibold uppercase tracking-wider text-gray-600 dark:text-slate-400 mb-2">
            Tenant Code
          </label>
          <input
            :value="tenantStore.currentTenant.code"
            disabled
            type="text"
            class="w-full px-3.5 py-2.5 rounded-xl border border-gray-200 dark:border-slate-800 bg-gray-50 dark:bg-slate-900/50 text-gray-400 text-sm cursor-not-allowed"
          />
        </div>

        <div>
          <label class="block text-xs font-semibold uppercase tracking-wider text-gray-600 dark:text-slate-400 mb-2">
            Primary Brand Color
          </label>
          <div class="flex items-center gap-3">
            <input
              v-model="tenantStore.currentTenant.primaryColor"
              @input="onColorChange"
              type="color"
              class="w-10 h-10 rounded-lg cursor-pointer border-0 bg-transparent"
            />
            <span class="text-sm font-mono text-gray-700 dark:text-slate-300">
              {{ tenantStore.currentTenant.primaryColor }}
            </span>
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold uppercase tracking-wider text-gray-600 dark:text-slate-400 mb-2">
            Accent Brand Color
          </label>
          <div class="flex items-center gap-3">
            <input
              v-model="tenantStore.currentTenant.accentColor"
              @input="onColorChange"
              type="color"
              class="w-10 h-10 rounded-lg cursor-pointer border-0 bg-transparent"
            />
            <span class="text-sm font-mono text-gray-700 dark:text-slate-300">
              {{ tenantStore.currentTenant.accentColor }}
            </span>
          </div>
        </div>
      </div>

      <!-- Live Preview Component -->
      <div class="mt-6 pt-6 border-t border-gray-100 dark:border-slate-800">
        <h3 class="text-sm font-bold text-gray-900 dark:text-white mb-3">Live Component Preview</h3>
        <div class="p-6 rounded-2xl bg-gray-50 dark:bg-slate-800/40 border border-dashed border-gray-300 dark:border-slate-700 flex flex-wrap gap-4 items-center">
          <button
            class="px-5 py-2.5 rounded-xl font-semibold text-sm shadow-sm transition-all"
            :style="{ backgroundColor: tenantStore.currentTenant.primaryColor, color: '#000' }"
          >
            Brand Button
          </button>

          <span
            class="px-3 py-1 rounded-full text-xs font-bold border"
            :style="{
              borderColor: tenantStore.currentTenant.primaryColor,
              color: tenantStore.currentTenant.primaryColor
            }"
          >
            Custom Badge
          </span>

          <span class="text-sm font-semibold" :style="{ color: tenantStore.currentTenant.primaryColor }">
            {{ tenantStore.currentTenant.displayName }} Special Offer
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useTenantStore } from '../stores/tenant'

const tenantStore = useTenantStore()

const onColorChange = () => {
  tenantStore.applyTenantColors(
    tenantStore.currentTenant.primaryColor,
    tenantStore.currentTenant.accentColor
  )
}
</script>
