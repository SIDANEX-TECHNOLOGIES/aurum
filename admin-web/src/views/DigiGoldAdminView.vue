<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <Coins class="w-7 h-7 text-amber-500" />
          Digi Gold & Silver Vault Management
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Simulated insured vault reserve, customer metal balances, SIP monitor, and sell payout review queue
        </p>
      </div>
      <div class="flex items-center gap-3">
        <span class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-purple-50 dark:bg-purple-500/10 border border-purple-200 dark:border-purple-800 text-xs font-semibold text-purple-700 dark:text-purple-400">
          <ShieldCheck class="w-4 h-4 text-purple-500" />
          <span>MOCK_VAULT (₹0 Operational Cost)</span>
        </span>
      </div>
    </div>

    <!-- Metrics Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Simulated Gold Vault</span>
        <span class="text-lg font-black text-amber-600 dark:text-amber-400">50.000 kg</span>
        <span class="text-[10px] text-gray-400 block mt-1">Insured 24K bullion reserve</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Simulated Silver Vault</span>
        <span class="text-lg font-black text-slate-600 dark:text-slate-300">500.000 kg</span>
        <span class="text-[10px] text-gray-400 block mt-1">999 Fine Silver reserve</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Quote Lock Window</span>
        <span class="text-lg font-black text-emerald-600 dark:text-emerald-400">120 Seconds</span>
        <span class="text-[10px] text-emerald-500 block mt-1">Price freeze guarantee</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Pending Sell Payouts</span>
        <span class="text-lg font-black text-rose-600 dark:text-rose-400">{{ pendingPayoutsCount }}</span>
        <span class="text-[10px] text-gray-400 block mt-1">Requires cashier review</span>
      </div>
    </div>

    <!-- Payout Queue Table Section -->
    <div class="bg-white dark:bg-slate-900 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm overflow-hidden">
      <div class="p-4 border-b border-gray-100 dark:border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4">
        <div>
          <h2 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <ArrowDownRight class="w-5 h-5 text-rose-500" />
            Customer Sell & Payout Verification Queue
          </h2>
          <p class="text-xs text-gray-500">Approve or process cash/UPI dispatches when customers liquidate digital gold</p>
        </div>
        <div class="flex items-center gap-2">
          <button
            v-for="st in ['ALL', 'PENDING', 'APPROVED', 'PROCESSED', 'REJECTED']"
            :key="st"
            @click="changeStatusFilter(st)"
            class="px-3 py-1.5 rounded-xl text-xs font-semibold transition-colors"
            :class="selectedStatus === st ? 'bg-amber-500 text-slate-950 shadow-sm' : 'bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300 hover:bg-gray-200'"
          >
            {{ st }}
          </button>
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left text-xs">
          <thead>
            <tr class="border-b border-gray-100 dark:border-slate-800 bg-gray-50/50 dark:bg-slate-800/20 text-gray-400 uppercase tracking-wider">
              <th class="py-3 px-4 font-semibold">Date & Time</th>
              <th class="py-3 px-4 font-semibold">Customer / ID</th>
              <th class="py-3 px-4 font-semibold">Metal Sold</th>
              <th class="py-3 px-4 font-semibold">Rate (₹/g)</th>
              <th class="py-3 px-4 font-semibold">Total Payout</th>
              <th class="py-3 px-4 font-semibold">Disbursement Details</th>
              <th class="py-3 px-4 font-semibold">Status</th>
              <th class="py-3 px-4 font-semibold text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-for="p in payouts" :key="p.id" class="hover:bg-gray-50 dark:hover:bg-slate-800/40">
              <td class="py-3 px-4 text-gray-600 dark:text-slate-400">{{ formatDate(p.createdAt) }}</td>
              <td class="py-3 px-4 font-medium text-gray-900 dark:text-white">
                <span class="block truncate max-w-[140px]">{{ p.customerId.substring(0, 8) }}...</span>
              </td>
              <td class="py-3 px-4">
                <span class="font-bold text-amber-600 dark:text-amber-400">{{ p.grams }} g</span>
                <span class="text-[10px] text-gray-400 block">{{ p.metal }}</span>
              </td>
              <td class="py-3 px-4 text-gray-700 dark:text-slate-300">₹{{ (p.ratePaisePerGram / 100).toFixed(0) }}</td>
              <td class="py-3 px-4 font-bold text-emerald-600 dark:text-emerald-400">
                {{ formatInr(p.amountPaise) }}
              </td>
              <td class="py-3 px-4">
                <div class="flex items-center gap-1.5">
                  <span class="text-[10px] font-bold px-1.5 py-0.5 rounded bg-gray-100 dark:bg-slate-800 text-gray-700 dark:text-slate-300">{{ p.payoutChannel }}</span>
                  <span class="font-mono text-gray-600 dark:text-slate-400 text-xs truncate max-w-[140px]">{{ p.payoutDetails }}</span>
                </div>
              </td>
              <td class="py-3 px-4">
                <span
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold inline-block"
                  :class="getStatusBadge(p.status)"
                >
                  {{ p.status }}
                </span>
              </td>
              <td class="py-3 px-4 text-right">
                <div v-if="p.status === 'PENDING'" class="flex items-center justify-end gap-1.5">
                  <button
                    @click="openReviewModal(p, 'APPROVE')"
                    class="px-2.5 py-1 rounded-lg bg-emerald-500 hover:bg-emerald-600 text-slate-950 font-bold text-[10px] transition-colors"
                  >
                    Approve
                  </button>
                  <button
                    @click="openReviewModal(p, 'REJECT')"
                    class="px-2.5 py-1 rounded-lg bg-rose-50 hover:bg-rose-100 text-rose-600 dark:bg-rose-950/20 font-bold text-[10px] transition-colors"
                  >
                    Reject
                  </button>
                </div>
                <div v-else-if="p.status === 'APPROVED'" class="flex items-center justify-end">
                  <button
                    @click="openReviewModal(p, 'PROCESS')"
                    class="px-2.5 py-1 rounded-lg bg-purple-500 hover:bg-purple-600 text-white font-bold text-[10px] transition-colors"
                  >
                    Mark Paid
                  </button>
                </div>
                <span v-else class="text-gray-400 text-[10px]">—</span>
              </td>
            </tr>
            <tr v-if="payouts.length === 0">
              <td colspan="8" class="py-8 text-center text-gray-400">
                <Coins class="w-8 h-8 text-gray-300 mx-auto mb-2" />
                No sell payout requests in queue
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Review Action Dialog -->
    <div
      v-if="showReviewModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 backdrop-blur-sm p-4"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 max-w-md w-full shadow-2xl space-y-4">
        <h3 class="text-base font-bold text-gray-900 dark:text-white">
          {{ reviewAction === 'APPROVE' ? 'Approve Sell Payout' : (reviewAction === 'PROCESS' ? 'Confirm Payout Disbursement' : 'Reject Sell Request') }}
        </h3>
        <p class="text-xs text-gray-500">
          Payout of {{ formatInr(activePayout?.amountPaise) }} for {{ activePayout?.grams }}g {{ activePayout?.metal }} to {{ activePayout?.payoutDetails }} ({{ activePayout?.payoutChannel }}).
        </p>

        <div v-if="reviewAction === 'PROCESS'">
          <label class="text-[10px] text-gray-400 block mb-1">Bank Reference / UPI RRN</label>
          <input
            v-model="reviewForm.referenceId"
            type="text"
            placeholder="e.g. UPI-RR-192837465"
            class="w-full text-xs rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800 text-gray-900 dark:text-white"
          />
        </div>

        <div v-if="reviewAction === 'REJECT'">
          <label class="text-[10px] text-gray-400 block mb-1">Rejection Reason (Metal will be refunded to wallet)</label>
          <textarea
            v-model="reviewForm.rejectionReason"
            rows="2"
            placeholder="e.g. Invalid bank account or customer phone unreachable"
            class="w-full text-xs rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800 text-gray-900 dark:text-white"
          ></textarea>
        </div>

        <div class="flex items-center justify-end gap-2 pt-2 border-t border-gray-100 dark:border-slate-800">
          <button
            @click="showReviewModal = false"
            class="px-4 py-2 rounded-xl text-xs font-semibold text-gray-600 hover:bg-gray-100"
          >
            Cancel
          </button>
          <button
            @click="submitReview"
            class="px-5 py-2 rounded-xl font-bold text-xs shadow-md transition-all text-white"
            :class="reviewAction === 'REJECT' ? 'bg-rose-600 hover:bg-rose-700' : 'bg-amber-500 hover:bg-amber-600 text-slate-950'"
          >
            Confirm
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import axios from 'axios'
import {
  Coins,
  ShieldCheck,
  ArrowDownRight
} from 'lucide-vue-next'

const payouts = ref([])
const selectedStatus = ref('ALL')
const showReviewModal = ref(false)
const activePayout = ref(null)
const reviewAction = ref('APPROVE')
const reviewForm = ref({ referenceId: '', rejectionReason: '' })

const pendingPayoutsCount = computed(() => {
  return payouts.value.filter(p => p.status === 'PENDING').length
})

const fetchPayouts = async () => {
  try {
    const res = await axios.get('/api/v1/digigold/admin/payouts', {
      params: { status: selectedStatus.value }
    })
    payouts.value = res.data.data?.content || []
  } catch (e) {
    console.error('Failed to load payouts', e)
  }
}

const changeStatusFilter = (st) => {
  selectedStatus.value = st
  fetchPayouts()
}

const openReviewModal = (payout, action) => {
  activePayout.value = payout
  reviewAction.value = action
  reviewForm.value = { referenceId: '', rejectionReason: '' }
  showReviewModal.value = true
}

const submitReview = async () => {
  try {
    await axios.post(`/api/v1/digigold/admin/payouts/${activePayout.value.id}/review`, {
      action: reviewAction.value,
      referenceId: reviewForm.value.referenceId,
      rejectionReason: reviewForm.value.rejectionReason
    })
    showReviewModal.value = false
    await fetchPayouts()
  } catch (e) {
    alert(e.response?.data?.message || 'Review failed')
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(rupees)
}

const formatDate = (iso) => {
  if (!iso) return '—'
  return new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
}

const getStatusBadge = (st) => {
  if (st === 'PROCESSED') return 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400'
  if (st === 'APPROVED') return 'bg-purple-100 text-purple-800 dark:bg-purple-500/10 dark:text-purple-400'
  if (st === 'PENDING') return 'bg-amber-100 text-amber-800 dark:bg-amber-500/10 dark:text-amber-400'
  if (st === 'REJECTED') return 'bg-rose-100 text-rose-800 dark:bg-rose-500/10 dark:text-rose-400'
  return 'bg-gray-100 text-gray-700'
}

onMounted(() => {
  fetchPayouts()
})
</script>
