<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Users class="w-7 h-7 text-amber-500" />
          Customer Directory & 360°
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Search customer profiles, view KYC status, and manage jewellery store patrons.
        </p>
      </div>
      <button
        @click="showCreateModal = true"
        class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 font-semibold text-slate-950 text-sm transition-all shadow-md shadow-amber-500/20 shrink-0"
      >
        <UserPlus class="w-4 h-4" />
        New Customer Registration
      </button>
    </div>

    <!-- Filters & Search Toolbar -->
    <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex flex-col sm:flex-row gap-3">
      <div class="relative flex-1">
        <Search class="w-4 h-4 text-gray-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
        <input
          v-model="searchQuery"
          @input="debounceSearch"
          type="text"
          placeholder="Search by Customer Code, Name, Phone or City..."
          class="w-full pl-10 pr-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800/50 text-sm text-gray-900 dark:text-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-amber-500"
        />
      </div>

      <div class="flex items-center gap-2">
        <select
          v-model="selectedKycFilter"
          @change="loadCustomers"
          class="px-3 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800/50 text-sm text-gray-700 dark:text-slate-200 focus:outline-none focus:ring-2 focus:ring-amber-500"
        >
          <option value="">All KYC Status</option>
          <option value="VERIFIED">KYC Verified</option>
          <option value="PENDING">KYC Pending</option>
          <option value="REJECTED">KYC Rejected</option>
          <option value="NOT_SUBMITTED">Not Submitted</option>
        </select>
      </div>
    </div>

    <!-- Customers Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse">
          <thead>
            <tr class="border-b border-gray-200 dark:border-slate-800 bg-gray-50/50 dark:bg-slate-800/30 text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3.5 px-4">Customer</th>
              <th class="py-3.5 px-4">Contact</th>
              <th class="py-3.5 px-4">Location</th>
              <th class="py-3.5 px-4">Referral Code</th>
              <th class="py-3.5 px-4">KYC Status</th>
              <th class="py-3.5 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800 text-sm">
            <tr v-if="loading" class="text-center">
              <td colspan="6" class="py-12 text-gray-400">
                <Loader2 class="w-6 h-6 animate-spin mx-auto text-amber-500 mb-2" />
                Loading customers...
              </td>
            </tr>
            <tr v-else-if="customers.length === 0" class="text-center">
              <td colspan="6" class="py-12 text-gray-400">
                No customer records found matching search criteria.
              </td>
            </tr>
            <tr
              v-for="c in customers"
              :key="c.id"
              class="hover:bg-gray-50/70 dark:hover:bg-slate-800/40 transition-colors"
            >
              <td class="py-3.5 px-4">
                <div class="flex items-center gap-3">
                  <div class="w-9 h-9 rounded-full bg-gradient-to-tr from-amber-500 to-amber-300 text-slate-950 font-bold text-xs flex items-center justify-center shrink-0">
                    {{ c.name.charAt(0).toUpperCase() }}
                  </div>
                  <div>
                    <span class="font-semibold text-gray-900 dark:text-white block">{{ c.name }}</span>
                    <span class="text-xs font-mono text-amber-600 dark:text-amber-400">{{ c.customerCode }}</span>
                  </div>
                </div>
              </td>
              <td class="py-3.5 px-4">
                <span class="font-medium text-gray-800 dark:text-slate-200 block">{{ c.phone }}</span>
                <span class="text-xs text-gray-400">{{ c.email || 'No email' }}</span>
              </td>
              <td class="py-3.5 px-4 text-gray-600 dark:text-slate-300">
                {{ c.city || '—' }}{{ c.state ? ', ' + c.state : '' }}
              </td>
              <td class="py-3.5 px-4 font-mono text-xs text-gray-500 dark:text-slate-400">
                {{ c.referralCode }}
              </td>
              <td class="py-3.5 px-4">
                <span
                  class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold"
                  :class="getKycBadgeClass(c.kycStatus)"
                >
                  <span class="w-1.5 h-1.5 rounded-full" :class="getKycDotClass(c.kycStatus)"></span>
                  {{ formatKycStatus(c.kycStatus) }}
                </span>
              </td>
              <td class="py-3.5 px-4 text-right">
                <router-link
                  :to="`/customers/${c.id}`"
                  class="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-gray-100 hover:bg-amber-100 dark:bg-slate-800 dark:hover:bg-amber-500/10 text-xs font-semibold text-gray-700 dark:text-slate-300 hover:text-amber-700 dark:hover:text-amber-400 transition-colors"
                >
                  View 360°
                  <ChevronRight class="w-3.5 h-3.5" />
                </router-link>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Create Customer Modal -->
    <div
      v-if="showCreateModal"
      class="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl max-w-lg w-full p-6 shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-lg font-bold text-gray-900 dark:text-white">Register New Customer</h3>
          <button @click="showCreateModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="handleCreateCustomer" class="space-y-3.5 text-sm">
          <div>
            <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Full Name *</label>
            <input v-model="form.name" required type="text" placeholder="e.g. Meenakshi Sundaram" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Mobile (10 digits) *</label>
              <input v-model="form.phone" required pattern="^[0-9]{10}$" type="tel" placeholder="9876543210" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Email</label>
              <input v-model="form.email" type="email" placeholder="name@example.com" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Date of Birth</label>
              <input v-model="form.dob" type="date" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Gender</label>
              <select v-model="form.gender" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white">
                <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                <option value="FEMALE">Female</option>
                <option value="MALE">Male</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">City</label>
              <input v-model="form.city" type="text" placeholder="Chennai" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
            </div>
            <div>
              <label class="block text-xs font-medium text-gray-700 dark:text-slate-300 mb-1">Pincode</label>
              <input v-model="form.pincode" type="text" placeholder="600017" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
            </div>
          </div>

          <div class="border-t border-gray-100 dark:border-slate-800 pt-3">
            <span class="block text-xs font-semibold text-gray-500 uppercase tracking-wider mb-2">Nominee Details</span>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <input v-model="form.nomineeName" type="text" placeholder="Nominee Name" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
              </div>
              <div>
                <input v-model="form.nomineeRelationship" type="text" placeholder="Relationship (e.g. Spouse)" class="w-full px-3.5 py-2 rounded-xl border border-gray-200 dark:border-slate-700 bg-gray-50 dark:bg-slate-800 text-gray-900 dark:text-white" />
              </div>
            </div>
          </div>

          <div class="flex justify-end gap-3 pt-3">
            <button
              type="button"
              @click="showCreateModal = false"
              class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 text-gray-600 dark:text-slate-300 font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="submitting"
              class="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 font-bold text-slate-950 flex items-center gap-2"
            >
              <Loader2 v-if="submitting" class="w-4 h-4 animate-spin" />
              <span>Create Customer</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import {
  Users,
  UserPlus,
  Search,
  ChevronRight,
  Loader2,
  X
} from 'lucide-vue-next'

const customers = ref([])
const loading = ref(false)
const searchQuery = ref('')
const selectedKycFilter = ref('')
const showCreateModal = ref(false)
const submitting = ref(false)

const form = ref({
  name: '',
  phone: '',
  email: '',
  dob: '',
  gender: 'PREFER_NOT_TO_SAY',
  city: '',
  pincode: '',
  nomineeName: '',
  nomineeRelationship: ''
})

let searchTimer = null
const debounceSearch = () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    loadCustomers()
  }, 300)
}

const loadCustomers = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/customers', {
      params: {
        query: searchQuery.value || undefined
      }
    })
    if (res.data?.success) {
      let list = res.data.data.items || []
      if (selectedKycFilter.value) {
        list = list.filter(c => c.kycStatus === selectedKycFilter.value)
      }
      customers.value = list
    }
  } catch (err) {
    console.error('Failed to load customers', err)
  } finally {
    loading.value = false
  }
}

const handleCreateCustomer = async () => {
  submitting.value = true
  try {
    const res = await axios.post('/api/v1/customers', form.value)
    if (res.data?.success) {
      showCreateModal.value = false
      form.value = { name: '', phone: '', email: '', dob: '', gender: 'PREFER_NOT_TO_SAY', city: '', pincode: '', nomineeName: '', nomineeRelationship: '' }
      loadCustomers()
    }
  } catch (err) {
    alert(err.response?.data?.detail || 'Failed to register customer')
  } finally {
    submitting.value = false
  }
}

const getKycBadgeClass = (status) => {
  switch (status) {
    case 'VERIFIED': return 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-400'
    case 'PENDING': return 'bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400'
    case 'REJECTED': return 'bg-rose-50 text-rose-700 dark:bg-rose-950/40 dark:text-rose-400'
    default: return 'bg-gray-100 text-gray-600 dark:bg-slate-800 dark:text-slate-400'
  }
}

const getKycDotClass = (status) => {
  switch (status) {
    case 'VERIFIED': return 'bg-emerald-500'
    case 'PENDING': return 'bg-amber-500'
    case 'REJECTED': return 'bg-rose-500'
    default: return 'bg-gray-400'
  }
}

const formatKycStatus = (status) => {
  switch (status) {
    case 'VERIFIED': return 'Verified'
    case 'PENDING': return 'Review Pending'
    case 'REJECTED': return 'Rejected'
    default: return 'Not Submitted'
  }
}

onMounted(() => {
  loadCustomers()
})
</script>
