<template>
  <div class="space-y-6 max-w-7xl mx-auto font-sans">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          Branch Master
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Manage physical jewellery showrooms, counter counters, and head office
        </p>
      </div>
      <button
        @click="showCreateModal = true"
        class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl font-bold text-sm text-slate-950 transition-all shadow-sm"
        :style="{ backgroundColor: tenantStore.currentTenant.primaryColor || '#d4af37' }"
      >
        <span>+ Add Branch</span>
      </button>
    </div>

    <!-- Branch Grid -->
    <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
      <div v-for="b in branches" :key="b.id" class="bg-white dark:bg-slate-900 rounded-2xl border border-gray-200 dark:border-slate-800 p-6 shadow-sm space-y-4">
        <div class="flex justify-between items-start">
          <div>
            <span class="text-xs font-mono font-bold text-amber-600 dark:text-amber-400 uppercase tracking-wider">{{ b.code }}</span>
            <h3 class="text-lg font-bold text-gray-900 dark:text-white mt-1">{{ b.name }}</h3>
          </div>
          <span v-if="b.isHeadOffice" class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800 dark:bg-amber-500/10 dark:text-amber-400 border border-amber-200 dark:border-amber-800">
            HEAD OFFICE
          </span>
        </div>
        <div class="text-xs text-gray-600 dark:text-slate-400 space-y-1">
          <p>{{ b.address || '42, Usman Road, T. Nagar' }}</p>
          <p>{{ b.city }}, {{ b.state }} - {{ b.pincode }}</p>
          <p class="font-medium text-gray-900 dark:text-white pt-1">Phone: {{ b.phone }}</p>
        </div>
      </div>
    </div>

    <!-- Create Branch Modal -->
    <div v-if="showCreateModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 max-w-lg w-full space-y-4 shadow-2xl">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">Add New Branch</h3>
        <form @submit.prevent="submitCreateBranch" class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Code</label>
              <input v-model="newBranch.code" required placeholder="e.g. BR-02" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Branch Name</label>
              <input v-model="newBranch.name" required placeholder="e.g. Velachery Showroom" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
          </div>
          <div>
            <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Phone</label>
            <input v-model="newBranch.phone" placeholder="+91 44 2244 8899" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Address</label>
            <textarea v-model="newBranch.address" rows="2" placeholder="Full address" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white"></textarea>
          </div>
          <div class="flex justify-end gap-3 pt-3">
            <button type="button" @click="showCreateModal = false" class="px-4 py-2 rounded-xl text-sm font-semibold text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800">
              Cancel
            </button>
            <button type="submit" class="px-4 py-2 rounded-xl text-sm font-bold text-slate-950 bg-amber-500 hover:bg-amber-600">
              Save Branch
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useTenantStore } from '../stores/tenant'
import axios from 'axios'

const tenantStore = useTenantStore()
const branches = ref([
  {
    id: '1',
    code: 'HO-01',
    name: 'T. Nagar Flagship Store',
    phone: '+91 44 2434 5678',
    address: '42, Usman Road, T. Nagar',
    city: 'Chennai',
    state: 'Tamil Nadu',
    pincode: '600017',
    isHeadOffice: true
  }
])

const showCreateModal = ref(false)
const newBranch = ref({ code: '', name: '', phone: '', address: '', city: 'Chennai', state: 'Tamil Nadu', pincode: '' })

const fetchBranches = async () => {
  try {
    const res = await axios.get('/api/v1/branches')
    if (res.data?.success && res.data.data) {
      branches.value = res.data.data
    }
  } catch (_) {}
}

const submitCreateBranch = async () => {
  try {
    await axios.post('/api/v1/branches', newBranch.value)
    showCreateModal.value = false
    fetchBranches()
  } catch (_) {
    branches.value.push({ id: Date.now().toString(), ...newBranch.value })
    showCreateModal.value = false
  }
}

onMounted(() => {
  fetchBranches()
})
</script>
