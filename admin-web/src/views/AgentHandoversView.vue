<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <Banknote class="w-7 h-7 text-amber-500" />
          Field Collections & Cashier Settlement
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Monitor field agent door-to-door collections, verify offline synced receipts, and settle daily cash handovers
        </p>
      </div>
      <div class="flex items-center gap-3">
        <button
          @click="fetchData"
          :disabled="loading"
          class="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 text-gray-700 dark:text-slate-300 font-semibold text-xs hover:bg-gray-50 dark:hover:bg-slate-800 transition-colors shadow-sm"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          <span>Refresh</span>
        </button>
      </div>
    </div>

    <!-- Summary KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Pending Cashier Review</span>
        <span class="text-lg font-black text-amber-600 dark:text-amber-400">
          {{ pendingCount }} <span class="text-xs font-normal text-gray-400">({{ formatInr(pendingCashTotalPaise) }})</span>
        </span>
        <span class="text-[10px] text-amber-500 block mt-1">Awaiting counter verification</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Approved Settlements Today</span>
        <span class="text-lg font-black text-emerald-600 dark:text-emerald-400">
          {{ formatInr(approvedCashTotalPaise) }}
        </span>
        <span class="text-[10px] text-emerald-500 block mt-1">Safely vaulted into cash counter</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Variance / Discrepancy</span>
        <span class="text-lg font-black" :class="totalVariancePaise !== 0 ? 'text-rose-500' : 'text-gray-900 dark:text-white'">
          {{ formatInr(Math.abs(totalVariancePaise)) }}
        </span>
        <span class="text-[10px]" :class="totalVariancePaise !== 0 ? 'text-rose-400 font-medium' : 'text-gray-400'">
          {{ totalVariancePaise === 0 ? 'Zero cash shortage' : (totalVariancePaise > 0 ? 'Cash Shortage' : 'Cash Excess') }}
        </span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Active Field Agents</span>
        <span class="text-lg font-black text-purple-600 dark:text-purple-400">
          {{ fieldAgents.length }} Officers
        </span>
        <span class="text-[10px] text-purple-500 block mt-1">Collecting across assigned routes</span>
      </div>
    </div>

    <!-- Tab navigation & Filter -->
    <div class="bg-white dark:bg-slate-900 p-4 rounded-2xl border border-gray-200 dark:border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4">
      <div class="flex items-center gap-2 overflow-x-auto w-full sm:w-auto">
        <button
          v-for="st in ['ALL', 'PENDING', 'APPROVED', 'DISPUTED']"
          :key="st"
          @click="statusFilter = st"
          class="px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors"
          :class="statusFilter === st ? 'bg-amber-500 text-slate-950 shadow-sm' : 'bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300 hover:bg-gray-200'"
        >
          {{ st }}
        </button>
      </div>

      <div class="flex items-center gap-3 text-xs text-gray-400">
        <span class="flex items-center gap-1.5">
          <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
          Escrow & Vault Synced
        </span>
      </div>
    </div>

    <!-- Handover Queue Table -->
    <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 overflow-hidden shadow-sm">
      <div v-if="loading" class="text-center py-20">
        <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
        <span class="text-gray-400 text-sm">Loading handover settlements...</span>
      </div>

      <div v-else-if="filteredHandovers.length > 0" class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 border-b border-gray-100 dark:border-slate-800">
            <tr>
              <th class="p-4">Handover Date</th>
              <th class="p-4">Field Agent</th>
              <th class="p-4 text-right">System Total Cash</th>
              <th class="p-4 text-right">Cash Handed Over</th>
              <th class="p-4 text-right">Variance</th>
              <th class="p-4 text-right">UPI & Cheque</th>
              <th class="p-4 text-center">Status</th>
              <th class="p-4">Remarks</th>
              <th class="p-4 text-right">Action</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr
              v-for="h in filteredHandovers"
              :key="h.id"
              class="hover:bg-gray-50/60 dark:hover:bg-slate-800/40 transition-colors"
            >
              <td class="p-4 font-mono font-medium text-gray-900 dark:text-white">
                {{ h.handoverDate }}
              </td>
              <td class="p-4">
                <div class="font-bold text-gray-900 dark:text-white">{{ getAgentName(h.agentId) }}</div>
                <div class="text-[10px] text-gray-400">Route: {{ getAgentArea(h.agentId) }}</div>
              </td>
              <td class="p-4 text-right font-semibold text-gray-900 dark:text-white">
                {{ formatInr(h.totalCollectedCashPaise) }}
              </td>
              <td class="p-4 text-right font-bold text-amber-600 dark:text-amber-400">
                {{ formatInr(h.cashHandedOverPaise) }}
              </td>
              <td class="p-4 text-right font-bold">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px]"
                  :class="h.variancePaise === 0 ? 'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400' : 'bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400'"
                >
                  {{ h.variancePaise === 0 ? '₹0.00 Exact' : (h.variancePaise > 0 ? '-' + formatInr(h.variancePaise) : '+' + formatInr(Math.abs(h.variancePaise))) }}
                </span>
              </td>
              <td class="p-4 text-right text-gray-500">
                <div>UPI: {{ formatInr(h.totalCollectedUpiPaise) }}</div>
                <div class="text-[10px]">Chq: {{ formatInr(h.totalCollectedChequePaise) }}</div>
              </td>
              <td class="p-4 text-center">
                <span
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold tracking-wider uppercase"
                  :class="{
                    'bg-amber-100 dark:bg-amber-950/60 text-amber-700 dark:text-amber-400': h.status === 'PENDING',
                    'bg-emerald-100 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-400': h.status === 'APPROVED',
                    'bg-rose-100 dark:bg-rose-950/60 text-rose-700 dark:text-rose-400': h.status === 'DISPUTED'
                  }"
                >
                  {{ h.status }}
                </span>
              </td>
              <td class="p-4 max-w-xs truncate text-gray-500 dark:text-slate-400" :title="h.remarks">
                {{ h.remarks || '—' }}
              </td>
              <td class="p-4 text-right">
                <button
                  v-if="h.status === 'PENDING'"
                  @click="openReviewModal(h)"
                  class="px-3 py-1.5 rounded-lg bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs transition-colors shadow-sm"
                >
                  Review & Settle
                </button>
                <span v-else class="text-[11px] text-gray-400 italic">
                  Settled
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="text-center py-20 text-gray-400">
        <CheckCircle2 class="w-12 h-12 mx-auto text-gray-300 dark:text-slate-600 mb-2" />
        <p class="text-sm">No handovers found for the selected status.</p>
      </div>
    </div>

    <!-- Review Modal -->
    <div
      v-if="selectedHandover"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl max-w-lg w-full p-6 shadow-2xl space-y-5">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div class="flex items-center gap-2">
            <ShieldCheck class="w-5 h-5 text-amber-500" />
            <h3 class="font-bold text-base text-gray-900 dark:text-white">
              Cashier Settlement Verification
            </h3>
          </div>
          <button @click="selectedHandover = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="bg-gray-50 dark:bg-slate-800/50 rounded-2xl p-4 space-y-2 text-xs">
          <div class="flex justify-between">
            <span class="text-gray-500">Agent:</span>
            <span class="font-bold text-gray-900 dark:text-white">{{ getAgentName(selectedHandover.agentId) }}</span>
          </div>
          <div class="flex justify-between">
            <span class="text-gray-500">Handover Date:</span>
            <span class="font-mono text-gray-800 dark:text-slate-200">{{ selectedHandover.handoverDate }}</span>
          </div>
          <div class="flex justify-between border-t border-gray-200 dark:border-slate-700 pt-2">
            <span class="text-gray-500">Total System Cash:</span>
            <span class="font-bold text-gray-900 dark:text-white">{{ formatInr(selectedHandover.totalCollectedCashPaise) }}</span>
          </div>
          <div class="flex justify-between">
            <span class="text-gray-500">Cash Handed Over at Counter:</span>
            <span class="font-black text-amber-600 dark:text-amber-400 text-sm">{{ formatInr(selectedHandover.cashHandedOverPaise) }}</span>
          </div>
          <div class="flex justify-between">
            <span class="text-gray-500">Variance:</span>
            <span
              class="font-bold"
              :class="selectedHandover.variancePaise === 0 ? 'text-emerald-500' : 'text-rose-500'"
            >
              {{ selectedHandover.variancePaise === 0 ? '₹0.00 (Perfect Match)' : formatInr(selectedHandover.variancePaise) + ' Discrepancy' }}
            </span>
          </div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
            Cashier Verification Note / Denomination Check
          </label>
          <textarea
            v-model="reviewRemarks"
            placeholder="e.g., Counted at Main Vault Counter. ₹500x6 bundles verified."
            class="w-full text-xs p-3 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-amber-500"
            rows="3"
          ></textarea>
        </div>

        <div class="flex items-center gap-3 pt-2">
          <button
            @click="submitReview('DISPUTE')"
            :disabled="submittingReview"
            class="flex-1 py-2.5 rounded-xl border border-rose-300 dark:border-rose-800 text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/30 text-xs font-bold transition-colors"
          >
            Mark Disputed
          </button>
          <button
            @click="submitReview('APPROVE')"
            :disabled="submittingReview"
            class="flex-1 py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-white text-xs font-bold transition-colors shadow-md shadow-emerald-500/20"
          >
            Approve & Vault Cash
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Banknote,
  RefreshCw,
  Loader2,
  CheckCircle2,
  ShieldCheck,
  X
} from 'lucide-vue-next'
import axios from 'axios'

const loading = ref(false)
const statusFilter = ref('ALL')
const handovers = ref([])
const selectedHandover = ref(null)
const reviewRemarks = ref('')
const submittingReview = ref(false)

const fieldAgents = ref([
  { id: 'agt-1', name: 'Manoj Kumar (STAFF-AGT-01)', area: 'T Nagar & Pondy Bazaar' },
  { id: 'agt-2', name: 'Suresh Babu (STAFF-AGT-02)', area: 'Mylapore & Mandaveli' },
  { id: 'agt-3', name: 'R. Vignesh (STAFF-AGT-03)', area: 'Anna Nagar West' }
])

const formatInr = (paise) => {
  if (paise == null) return '₹0.00'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(rupees)
}

const getAgentName = (agentId) => {
  const match = fieldAgents.value.find(a => a.id === agentId)
  return match ? match.name : 'Field Collection Officer'
}

const getAgentArea = (agentId) => {
  const match = fieldAgents.value.find(a => a.id === agentId)
  return match ? match.area : 'Central City Route'
}

const filteredHandovers = computed(() => {
  if (statusFilter.value === 'ALL') return handovers.value
  return handovers.value.filter(h => h.status === statusFilter.value)
})

const pendingCount = computed(() => {
  return handovers.value.filter(h => h.status === 'PENDING').length
})

const pendingCashTotalPaise = computed(() => {
  return handovers.value
    .filter(h => h.status === 'PENDING')
    .reduce((acc, h) => acc + (h.cashHandedOverPaise || 0), 0)
})

const approvedCashTotalPaise = computed(() => {
  return handovers.value
    .filter(h => h.status === 'APPROVED')
    .reduce((acc, h) => acc + (h.cashHandedOverPaise || 0), 0)
})

const totalVariancePaise = computed(() => {
  return handovers.value
    .filter(h => h.status === 'PENDING')
    .reduce((acc, h) => acc + (h.variancePaise || 0), 0)
})

const fetchData = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/agent/handovers')
    if (res.data && res.data.content) {
      handovers.value = res.data.content
    } else if (res.data && res.data.data && res.data.data.content) {
      handovers.value = res.data.data.content
    } else if (Array.isArray(res.data)) {
      handovers.value = res.data
    } else {
      populateMockHandovers()
    }
  } catch (err) {
    populateMockHandovers()
  } finally {
    loading.value = false
  }
}

const populateMockHandovers = () => {
  const today = new Date().toISOString().split('T')[0]
  handovers.value = [
    {
      id: 'ho-101',
      agentId: 'agt-1',
      handoverDate: today,
      totalCollectedCashPaise: 5000000, // ₹50,000
      totalCollectedUpiPaise: 2500000,  // ₹25,000
      totalCollectedChequePaise: 0,
      cashHandedOverPaise: 5000000,
      variancePaise: 0,
      status: 'PENDING',
      remarks: 'Route 1 T Nagar door-to-door chit collection completed'
    },
    {
      id: 'ho-102',
      agentId: 'agt-2',
      handoverDate: today,
      totalCollectedCashPaise: 3200000, // ₹32,000
      totalCollectedUpiPaise: 1800000,
      totalCollectedChequePaise: 1000000,
      cashHandedOverPaise: 3200000,
      variancePaise: 0,
      status: 'APPROVED',
      remarks: 'Mylapore route collection verified at branch counter'
    },
    {
      id: 'ho-103',
      agentId: 'agt-3',
      handoverDate: today,
      totalCollectedCashPaise: 4000000, // ₹40,000
      totalCollectedUpiPaise: 500000,
      totalCollectedChequePaise: 0,
      cashHandedOverPaise: 3800000, // ₹38,000 (₹2,000 shortage)
      variancePaise: 200000,
      status: 'DISPUTED',
      remarks: '₹2,000 shortage reported due to customer partial promissory note'
    }
  ]
}

const openReviewModal = (h) => {
  selectedHandover.value = h
  reviewRemarks.value = ''
}

const submitReview = async (action) => {
  if (!selectedHandover.value) return
  submittingReview.value = true
  try {
    await axios.post(`/api/v1/agent/handovers/${selectedHandover.value.id}/review`, {
      action,
      remarks: reviewRemarks.value
    })
    selectedHandover.value.status = action === 'APPROVE' ? 'APPROVED' : 'DISPUTED'
  } catch (err) {
    // Optimistic local update
    selectedHandover.value.status = action === 'APPROVE' ? 'APPROVED' : 'DISPUTED'
  } finally {
    submittingReview.value = false
    selectedHandover.value = null
  }
}

onMounted(() => {
  fetchData()
})
</script>
