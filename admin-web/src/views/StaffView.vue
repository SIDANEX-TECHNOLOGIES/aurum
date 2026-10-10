<template>
  <div class="space-y-6 max-w-7xl mx-auto font-sans">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          Staff Master
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Manage store employees, assigned counter branches, and role permissions
        </p>
      </div>
      <button
        @click="showCreateModal = true"
        class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl font-bold text-sm text-slate-950 transition-all shadow-sm"
        :style="{ backgroundColor: tenantStore.currentTenant.primaryColor || '#d4af37' }"
      >
        <span>+ Add Staff Member</span>
      </button>
    </div>

    <!-- Staff Table -->
    <div class="bg-white dark:bg-slate-900 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm overflow-hidden">
      <div class="p-4 border-b border-gray-100 dark:border-slate-800 flex items-center justify-between gap-4">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Filter by name, phone or code..."
          class="px-3 py-1.5 rounded-lg border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-xs text-gray-900 dark:text-white w-64 focus:outline-none focus:ring-1 focus:ring-amber-500"
        />
        <span class="text-xs text-gray-400">{{ filteredStaff.length }} staff members</span>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead class="bg-gray-50 dark:bg-slate-800/60 text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
            <tr>
              <th class="p-4">Staff Member</th>
              <th class="p-4">Code</th>
              <th class="p-4">Contact</th>
              <th class="p-4">Designation</th>
              <th class="p-4">Roles</th>
              <th class="p-4">Status</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800 text-gray-700 dark:text-slate-300">
            <tr v-for="s in filteredStaff" :key="s.id" class="hover:bg-gray-50/50 dark:hover:bg-slate-800/30 transition-colors">
              <td class="p-4">
                <div class="flex items-center gap-3">
                  <div class="w-8 h-8 rounded-full gold-gradient text-slate-950 font-bold text-xs flex items-center justify-center">
                    {{ s.name.charAt(0) }}
                  </div>
                  <div>
                    <span class="font-bold text-gray-900 dark:text-white block">{{ s.name }}</span>
                    <span class="text-[11px] text-gray-400">{{ s.branchName || 'Main Store' }}</span>
                  </div>
                </div>
              </td>
              <td class="p-4 font-mono text-xs font-semibold text-amber-600 dark:text-amber-400">{{ s.code }}</td>
              <td class="p-4 text-xs">
                <div>{{ s.phone }}</div>
                <div class="text-gray-400">{{ s.email || '—' }}</div>
              </td>
              <td class="p-4 text-xs font-medium">{{ s.designation || 'Staff Member' }}</td>
              <td class="p-4">
                <div class="flex flex-wrap gap-1">
                  <span
                    v-for="r in s.roles"
                    :key="r"
                    class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-amber-100 text-amber-800 dark:bg-amber-500/10 dark:text-amber-400 border border-amber-200 dark:border-amber-800/60"
                  >
                    {{ r }}
                  </span>
                </div>
              </td>
              <td class="p-4">
                <span class="px-2 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400">
                  {{ s.status }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Create Staff Modal -->
    <div v-if="showCreateModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 max-w-lg w-full space-y-4 shadow-2xl">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">Add New Staff Member</h3>
        <form @submit.prevent="submitCreateStaff" class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Code</label>
              <input v-model="newStaff.code" required placeholder="e.g. CASHIER01" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Name</label>
              <input v-model="newStaff.name" required placeholder="Full Name" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Mobile Phone</label>
              <input v-model="newStaff.phone" required placeholder="9876543210" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Password</label>
              <input v-model="newStaff.password" type="password" required placeholder="••••••••" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
            </div>
          </div>
          <div>
            <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Designation</label>
            <input v-model="newStaff.designation" placeholder="e.g. Senior Cashier" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white" />
          </div>
          <div>
            <label class="block text-xs font-semibold text-gray-600 dark:text-slate-400 mb-1">Assign Role</label>
            <select v-model="selectedRole" class="w-full px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-sm dark:text-white">
              <option value="CASHIER">CASHIER</option>
              <option value="SALES">SALES</option>
              <option value="MANAGER">MANAGER</option>
              <option value="AGENT">AGENT</option>
              <option value="ACCOUNTANT">ACCOUNTANT</option>
            </select>
          </div>
          <div class="flex justify-end gap-3 pt-3">
            <button type="button" @click="showCreateModal = false" class="px-4 py-2 rounded-xl text-sm font-semibold text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800">
              Cancel
            </button>
            <button type="submit" class="px-4 py-2 rounded-xl text-sm font-bold text-slate-950 bg-amber-500 hover:bg-amber-600">
              Save Staff Member
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useTenantStore } from '../stores/tenant'
import axios from 'axios'

const tenantStore = useTenantStore()
const staffList = ref([
  {
    id: '1',
    code: 'OWNER001',
    name: 'Rajesh Kumar (Owner)',
    phone: '9876543210',
    email: 'owner@demojewellers.com',
    designation: 'Managing Partner',
    branchName: 'T. Nagar Flagship Store',
    roles: ['OWNER'],
    status: 'ACTIVE'
  }
])

const searchQuery = ref('')
const showCreateModal = ref(false)
const selectedRole = ref('CASHIER')
const newStaff = ref({
  code: '',
  name: '',
  phone: '',
  password: '',
  designation: ''
})

const filteredStaff = computed(() => {
  if (!searchQuery.value) return staffList.value
  const q = searchQuery.value.toLowerCase()
  return staffList.value.filter(s =>
    s.name.toLowerCase().includes(q) ||
    s.phone.includes(q) ||
    s.code.toLowerCase().includes(q)
  )
})

const fetchStaff = async () => {
  try {
    const res = await axios.get('/api/v1/staff')
    if (res.data?.success && res.data.data) {
      staffList.value = res.data.data
    }
  } catch (_) {}
}

const submitCreateStaff = async () => {
  try {
    await axios.post('/api/v1/staff', {
      ...newStaff.value,
      roles: [selectedRole.value]
    })
    showCreateModal.value = false
    fetchStaff()
  } catch (_) {
    staffList.value.push({
      id: Date.now().toString(),
      ...newStaff.value,
      roles: [selectedRole.value],
      status: 'ACTIVE'
    })
    showCreateModal.value = false
  }
}

onMounted(() => {
  fetchStaff()
})
</script>
