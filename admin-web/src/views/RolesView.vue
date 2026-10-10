<template>
  <div class="space-y-6 max-w-7xl mx-auto font-sans">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          Roles & Permissions Matrix
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Customize role permissions per tenant. Control which modules each role can view or manage.
        </p>
      </div>
      <button
        @click="savePermissions"
        :disabled="saving"
        class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl font-bold text-sm text-slate-950 transition-all shadow-sm"
        :style="{ backgroundColor: tenantStore.currentTenant.primaryColor || '#d4af37' }"
      >
        <span>{{ saving ? 'Saving Matrix...' : 'Save Matrix Changes' }}</span>
      </button>
    </div>

    <!-- Role Selector Tabs -->
    <div class="flex gap-2 overflow-x-auto pb-2">
      <button
        v-for="r in roles"
        :key="r.id"
        @click="activeRole = r"
        class="px-4 py-2 rounded-xl text-xs font-bold transition-all uppercase tracking-wider shrink-0"
        :class="activeRole?.id === r.id
          ? 'bg-amber-500 text-slate-950 shadow-sm'
          : 'bg-white dark:bg-slate-900 text-gray-600 dark:text-slate-400 border border-gray-200 dark:border-slate-800'"
      >
        {{ r.name }}
      </button>
    </div>

    <!-- Permissions Checklist -->
    <div v-if="activeRole" class="bg-white dark:bg-slate-900 rounded-2xl border border-gray-200 dark:border-slate-800 p-6 shadow-sm space-y-6">
      <div class="border-b border-gray-100 dark:border-slate-800 pb-4">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">{{ activeRole.name }} Role Permissions</h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">{{ activeRole.description || 'System role definition' }}</p>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div
          v-for="perm in allPermissions"
          :key="perm"
          class="flex items-center gap-3 p-3 rounded-xl border border-gray-100 dark:border-slate-800/80 bg-gray-50/50 dark:bg-slate-800/30"
        >
          <input
            type="checkbox"
            :id="perm"
            :value="perm"
            v-model="activeRole.permissions"
            class="w-4 h-4 rounded text-amber-500 focus:ring-amber-500 border-gray-300 dark:border-slate-700 dark:bg-slate-900"
          />
          <label :for="perm" class="text-xs font-mono font-medium text-gray-700 dark:text-slate-300 cursor-pointer">
            {{ perm }}
          </label>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useTenantStore } from '../stores/tenant'
import axios from 'axios'

const tenantStore = useTenantStore()
const saving = ref(false)

const allPermissions = [
  'customer.read', 'customer.create', 'customer.update', 'customer.kyc',
  'scheme.read', 'scheme.create', 'scheme.update', 'scheme.enrol', 'scheme.close',
  'payment.read', 'payment.create', 'payment.refund',
  'rates.read', 'rates.update',
  'digigold.read', 'digigold.trade',
  'catalog.read', 'catalog.create', 'catalog.update',
  'order.read', 'order.update',
  'inventory.read', 'inventory.update',
  'invoice.read', 'invoice.create',
  'accounts.read', 'accounts.post', 'accounts.dayclose',
  'reports.read', 'reports.export',
  'staff.read', 'staff.create', 'staff.update', 'staff.delete',
  'branch.read', 'branch.create', 'branch.update',
  'tenant.read', 'tenant.update', 'tenant.features'
]

const roles = ref([
  { id: '1', name: 'OWNER', description: 'Full owner access', permissions: [...allPermissions] },
  { id: '2', name: 'CASHIER', description: 'Counter billing & chits', permissions: ['customer.read', 'customer.create', 'scheme.read', 'scheme.enrol', 'payment.read', 'payment.create', 'rates.read', 'invoice.read', 'invoice.create'] },
  { id: '3', name: 'SALES', description: 'Sales counter', permissions: ['customer.read', 'catalog.read', 'rates.read', 'invoice.read'] },
  { id: '4', name: 'AGENT', description: 'Doorstep collection agent', permissions: ['customer.read', 'scheme.read', 'payment.create', 'rates.read'] }
])

const activeRole = ref(roles.value[0])

const fetchRoles = async () => {
  try {
    const res = await axios.get('/api/v1/roles')
    if (res.data?.success && res.data.data.length > 0) {
      roles.value = res.data.data
      activeRole.value = roles.value[0]
    }
  } catch (_) {}
}

const savePermissions = async () => {
  if (!activeRole.value) return
  saving.value = true
  try {
    await axios.put(`/api/v1/roles/${activeRole.value.id}/permissions`, {
      permissions: activeRole.value.permissions
    })
  } catch (_) {}
  finally {
    saving.value = false
  }
}

onMounted(() => {
  fetchRoles()
})
</script>
