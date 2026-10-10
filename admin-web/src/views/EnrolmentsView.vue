<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <BookOpen class="w-7 h-7 text-amber-500" />
          Chit Scheme Enrolments
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Customer active chit accounts, monthly commitments, and accumulated gold weight
        </p>
      </div>
      <div class="flex items-center gap-3">
        <button
          @click="openEnrolModal"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-sm transition-all shadow-md shadow-amber-500/20 active:scale-95"
        >
          <span>+ Enrol Customer</span>
        </button>
      </div>
    </div>

    <!-- Filters & Search -->
    <div class="bg-white dark:bg-slate-900 p-4 rounded-2xl border border-gray-200 dark:border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4">
      <div class="flex items-center gap-2 overflow-x-auto w-full sm:w-auto">
        <button
          v-for="st in ['ALL', 'ACTIVE', 'MATURED', 'REDEEMED']"
          :key="st"
          @click="changeStatusFilter(st)"
          class="px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors"
          :class="selectedStatus === st ? 'bg-amber-500 text-slate-950 shadow-sm' : 'bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300 hover:bg-gray-200'"
        >
          {{ st }}
        </button>
      </div>
      <div class="text-xs text-gray-400">
        Total: {{ totalItems }} enrolments
      </div>
    </div>

    <!-- Table -->
    <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 overflow-hidden shadow-sm">
      <div v-if="loading" class="text-center py-20">
        <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
        <span class="text-gray-400 text-sm">Loading enrolments...</span>
      </div>

      <div v-else-if="enrolments.length > 0" class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 border-b border-gray-100 dark:border-slate-800">
            <tr>
              <th class="p-4">Account No</th>
              <th class="p-4">Customer</th>
              <th class="p-4">Scheme Plan</th>
              <th class="p-4 text-right">Commitment / Mo</th>
              <th class="p-4 text-right">Total Paid</th>
              <th class="p-4 text-right">Gold Weight</th>
              <th class="p-4">Maturity Date</th>
              <th class="p-4 text-center">Status</th>
              <th class="p-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr
              v-for="item in enrolments"
              :key="item.id"
              class="hover:bg-gray-50/60 dark:hover:bg-slate-800/40 transition-colors"
            >
              <td class="p-4 font-mono font-bold text-amber-600 dark:text-amber-400">
                <router-link :to="`/enrolments/${item.id}`" class="hover:underline">
                  {{ item.enrolmentNumber }}
                </router-link>
              </td>
              <td class="p-4">
                <div class="font-bold text-gray-900 dark:text-white">{{ item.customerName }}</div>
                <div class="text-[11px] text-gray-400">{{ item.customerPhone }}</div>
              </td>
              <td class="p-4">
                <div class="font-semibold text-gray-800 dark:text-slate-200">{{ item.planName }}</div>
                <div class="text-[10px] text-gray-400">{{ item.planType }} • {{ item.metal }}</div>
              </td>
              <td class="p-4 text-right font-medium text-gray-700 dark:text-slate-300">
                {{ formatInr(item.monthlyCommitmentPaise) }}
              </td>
              <td class="p-4 text-right font-bold text-gray-900 dark:text-white">
                {{ formatInr(item.totalPaidPaise) }}
              </td>
              <td class="p-4 text-right font-bold text-yellow-600 dark:text-yellow-400">
                {{ item.totalWeightGrams ? `${item.totalWeightGrams}g` : '—' }}
              </td>
              <td class="p-4 font-mono text-gray-500 dark:text-slate-400">
                {{ item.maturityDate }}
              </td>
              <td class="p-4 text-center">
                <span
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold"
                  :class="getStatusBadge(item.status)"
                >
                  {{ item.status }}
                </span>
              </td>
              <td class="p-4 text-right">
                <router-link
                  :to="`/enrolments/${item.id}`"
                  class="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-gray-100 hover:bg-gray-200 dark:bg-slate-800 dark:hover:bg-slate-700 font-semibold text-gray-700 dark:text-slate-200"
                >
                  Passbook →
                </router-link>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="text-center py-16">
        <BookOpen class="w-12 h-12 text-gray-300 dark:text-slate-700 mx-auto mb-2" />
        <h3 class="text-sm font-bold text-gray-700 dark:text-slate-300">No Enrolments Found</h3>
        <p class="text-xs text-gray-400 mt-1">Enrol customers to start collecting monthly instalments.</p>
      </div>
    </div>

    <!-- Enrol Customer Modal -->
    <div
      v-if="showEnrolModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-lg w-full my-8 shadow-2xl space-y-5">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white">Enrol Customer into Scheme</h3>
            <p class="text-xs text-gray-500">Create new chit savings account</p>
          </div>
          <button @click="showEnrolModal = false" class="text-gray-400 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitEnrolment" class="space-y-4">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Select Scheme Plan *</label>
            <select
              v-model="enrolForm.schemePlanId"
              required
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
            >
              <option value="" disabled>-- Select a Plan --</option>
              <option v-for="p in availablePlans" :key="p.id" :value="p.id">
                {{ p.name }} ({{ p.code }}) - {{ p.durationMonths }}M
              </option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Customer * (Search by Phone or Name)</label>
            <div class="relative">
              <input
                v-model="customerQuery"
                @input="searchCustomers"
                type="text"
                placeholder="Type customer phone or name..."
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
              <div
                v-if="customerResults.length > 0"
                class="absolute left-0 right-0 top-full mt-1 bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-xl shadow-xl max-h-48 overflow-y-auto z-20"
              >
                <div
                  v-for="c in customerResults"
                  :key="c.id"
                  @click="selectCustomer(c)"
                  class="p-2.5 hover:bg-amber-50 dark:hover:bg-amber-500/10 cursor-pointer border-b border-gray-50 dark:border-slate-800 text-xs"
                >
                  <div class="font-bold text-gray-900 dark:text-white">{{ c.name }}</div>
                  <div class="text-[10px] text-gray-400">{{ c.phone }} • {{ c.customerCode }}</div>
                </div>
              </div>
            </div>
            <div v-if="selectedCustomer" class="mt-2 p-2 bg-emerald-50 dark:bg-emerald-500/10 rounded-lg text-xs text-emerald-700 dark:text-emerald-400 flex items-center justify-between">
              <span>Selected: <strong>{{ selectedCustomer.name }}</strong> ({{ selectedCustomer.phone }})</span>
              <button type="button" @click="selectedCustomer = null" class="text-rose-500 text-[10px]">Change</button>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Monthly Commitment (₹) *</label>
            <input
              v-model.number="enrolForm.monthlyCommitmentRupees"
              type="number"
              min="100"
              required
              placeholder="5000"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Nominee Name</label>
              <input
                v-model="enrolForm.nomineeName"
                type="text"
                placeholder="e.g. S. Lakshmi"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Relationship</label>
              <input
                v-model="enrolForm.nomineeRelationship"
                type="text"
                placeholder="Spouse / Son / Mother"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
          </div>

          <div class="flex items-center justify-end gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showEnrolModal = false"
              class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="enrolling || !selectedCustomer"
              class="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md disabled:opacity-50"
            >
              {{ enrolling ? 'Enrolling...' : 'Confirm Enrolment' }}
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
  BookOpen,
  Loader2,
  X
} from 'lucide-vue-next'

const enrolments = ref([])
const loading = ref(true)
const selectedStatus = ref('ALL')
const totalItems = ref(0)

const showEnrolModal = ref(false)
const availablePlans = ref([])
const customerQuery = ref('')
const customerResults = ref([])
const selectedCustomer = ref(null)
const enrolling = ref(false)

const enrolForm = ref({
  schemePlanId: '',
  monthlyCommitmentRupees: 5000,
  nomineeName: '',
  nomineeRelationship: ''
})

const fetchEnrolments = async () => {
  loading.value = true
  try {
    const params = {}
    if (selectedStatus.value !== 'ALL') {
      params.status = selectedStatus.value
    }
    const res = await axios.get('/api/v1/schemes/enrolments', { params })
    enrolments.value = res.data.data?.content || []
    totalItems.value = res.data.data?.totalElements || enrolments.value.length
  } catch (err) {
    console.error('Failed to load enrolments', err)
  } finally {
    loading.value = false
  }
}

const changeStatusFilter = (st) => {
  selectedStatus.value = st
  fetchEnrolments()
}

const openEnrolModal = async () => {
  try {
    const res = await axios.get('/api/v1/schemes/plans?activeOnly=true')
    availablePlans.value = res.data.data || []
    if (availablePlans.value.length > 0) {
      enrolForm.value.schemePlanId = availablePlans.value[0].id
    }
  } catch (e) {
    console.error('Failed to fetch plans', e)
  }
  customerQuery.value = ''
  customerResults.value = []
  selectedCustomer.value = null
  showEnrolModal.value = true
}

let searchTimer = null
const searchCustomers = () => {
  clearTimeout(searchTimer)
  if (!customerQuery.value || customerQuery.value.length < 2) {
    customerResults.value = []
    return
  }
  searchTimer = setTimeout(async () => {
    try {
      const res = await axios.get('/api/v1/customers', { params: { query: customerQuery.value, size: 5 } })
      customerResults.value = res.data.data?.content || []
    } catch (err) {
      console.error('Failed customer search', err)
    }
  }, 250)
}

const selectCustomer = (c) => {
  selectedCustomer.value = c
  customerResults.value = []
  customerQuery.value = ''
}

const submitEnrolment = async () => {
  if (!selectedCustomer.value) {
    alert('Please select a customer')
    return
  }
  enrolling.value = true
  try {
    const payload = {
      schemePlanId: enrolForm.value.schemePlanId,
      customerId: selectedCustomer.value.id,
      monthlyCommitmentPaise: enrolForm.value.monthlyCommitmentRupees * 100,
      nomineeName: enrolForm.value.nomineeName,
      nomineeRelationship: enrolForm.value.nomineeRelationship
    }
    await axios.post('/api/v1/schemes/enrolments', payload)
    showEnrolModal.value = false
    await fetchEnrolments()
  } catch (err) {
    alert(err.response?.data?.message || 'Failed to enrol customer')
  } finally {
    enrolling.value = false
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(rupees)
}

const getStatusBadge = (st) => {
  if (st === 'ACTIVE') return 'bg-emerald-100 dark:bg-emerald-500/10 text-emerald-800 dark:text-emerald-400'
  if (st === 'MATURED') return 'bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400'
  if (st === 'REDEEMED') return 'bg-purple-100 dark:bg-purple-500/10 text-purple-800 dark:text-purple-400'
  return 'bg-gray-100 text-gray-700'
}

onMounted(() => {
  fetchEnrolments()
})
</script>
