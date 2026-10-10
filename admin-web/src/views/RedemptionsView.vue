<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <Gift class="w-7 h-7 text-purple-500" />
          Scheme Redemptions & Vouchers
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Approve maturity redemption requests and validate customer voucher codes at billing counters
        </p>
      </div>
    </div>

    <!-- Navigation Tabs -->
    <div class="border-b border-gray-200 dark:border-slate-800">
      <nav class="flex space-x-6">
        <button
          @click="activeTab = 'queue'"
          class="py-3 px-1 border-b-2 font-semibold text-sm transition-colors flex items-center gap-2"
          :class="activeTab === 'queue' ? 'border-amber-500 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-800 dark:hover:text-slate-200'"
        >
          <Clock class="w-4 h-4" />
          Pending Approvals Queue ({{ pendingList.length }})
        </button>
        <button
          @click="activeTab = 'counter'"
          class="py-3 px-1 border-b-2 font-semibold text-sm transition-colors flex items-center gap-2"
          :class="activeTab === 'counter' ? 'border-amber-500 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-800 dark:hover:text-slate-200'"
        >
          <QrCode class="w-4 h-4" />
          Billing Counter Voucher Redemption
        </button>
      </nav>
    </div>

    <!-- Tab 1: Approval Queue -->
    <div v-if="activeTab === 'queue'" class="space-y-4">
      <div v-if="loadingQueue" class="text-center py-16">
        <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
        <span class="text-gray-400 text-sm">Loading pending vouchers...</span>
      </div>

      <div v-else-if="pendingList.length > 0" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        <div
          v-for="v in pendingList"
          :key="v.id"
          class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 shadow-sm flex flex-col justify-between"
        >
          <div>
            <div class="flex items-center justify-between">
              <span class="font-mono text-xs font-bold px-2.5 py-1 rounded-lg bg-purple-50 dark:bg-purple-500/10 text-purple-700 dark:text-purple-400">
                {{ v.voucherCode }}
              </span>
              <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 text-amber-700">
                PENDING APPROVAL
              </span>
            </div>

            <h3 class="mt-4 text-base font-bold text-gray-900 dark:text-white">{{ v.customerName }}</h3>
            <p class="text-xs text-gray-500 font-mono mt-0.5">Chit No: {{ v.enrolmentNumber }}</p>

            <div class="mt-4 p-3 rounded-2xl bg-gray-50 dark:bg-slate-800/60 border border-gray-100 dark:border-slate-800 space-y-1.5 text-xs">
              <div class="flex justify-between">
                <span class="text-gray-500">Voucher Value:</span>
                <span class="font-bold text-gray-900 dark:text-white">{{ formatInr(v.voucherAmountPaise) }}</span>
              </div>
              <div v-if="v.goldWeightGrams && v.goldWeightGrams > 0" class="flex justify-between">
                <span class="text-gray-500">Gold Weight:</span>
                <span class="font-bold text-amber-600 dark:text-amber-400">{{ v.goldWeightGrams }} grams</span>
              </div>
              <div class="flex justify-between">
                <span class="text-gray-500">Benefit Type:</span>
                <span class="font-medium text-gray-700 dark:text-slate-300">{{ v.benefitType }}</span>
              </div>
            </div>
          </div>

          <div class="mt-6 pt-4 border-t border-gray-100 dark:border-slate-800 grid grid-cols-2 gap-3">
            <button
              @click="reviewVoucher(v.id, 'REJECTED')"
              class="py-2.5 px-3 rounded-xl border border-rose-200 dark:border-rose-900/50 text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/20 font-bold text-xs transition-colors"
            >
              Reject
            </button>
            <button
              @click="reviewVoucher(v.id, 'ACTIVE')"
              class="py-2.5 px-3 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md shadow-amber-500/20 transition-colors"
            >
              Approve Voucher
            </button>
          </div>
        </div>
      </div>

      <div v-else class="text-center py-16 bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-8">
        <CheckCircle2 class="w-12 h-12 text-emerald-500 mx-auto mb-2 opacity-70" />
        <h3 class="text-base font-bold text-gray-900 dark:text-white">All Caught Up!</h3>
        <p class="text-xs text-gray-500 mt-1">No pending redemption vouchers in the queue.</p>
      </div>
    </div>

    <!-- Tab 2: Counter Scan & Redeem -->
    <div v-if="activeTab === 'counter'" class="max-w-xl mx-auto bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 shadow-sm space-y-6">
      <div>
        <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <QrCode class="w-5 h-5 text-amber-500" />
          Counter Voucher Redemption
        </h3>
        <p class="text-xs text-gray-500 mt-1">Scan customer QR passbook or type voucher code</p>
      </div>

      <form @submit.prevent="verifyAndConsume" class="space-y-4">
        <div>
          <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
            Voucher Code or QR Token *
          </label>
          <input
            v-model="tokenInput"
            type="text"
            required
            placeholder="e.g. VOUCH-SWARNA-11M-1234 or QR hash"
            class="w-full text-sm font-mono bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-3 outline-none focus:ring-2 focus:ring-amber-500"
          />
        </div>

        <button
          type="submit"
          :disabled="consuming || !tokenInput"
          class="w-full py-3.5 px-4 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-sm shadow-lg shadow-amber-500/20 disabled:opacity-50 flex items-center justify-center gap-2"
        >
          <CheckCircle2 class="w-5 h-5" />
          <span>{{ consuming ? 'Validating...' : 'Verify & Consume Voucher' }}</span>
        </button>
      </form>

      <!-- Consumed Result Banner -->
      <div v-if="consumedResult" class="p-5 rounded-2xl bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/30 space-y-2 text-xs">
        <div class="flex items-center gap-2 text-emerald-700 dark:text-emerald-400 font-bold text-sm">
          <CheckCircle2 class="w-5 h-5" />
          <span>Voucher Successfully Consumed!</span>
        </div>
        <div class="text-gray-800 dark:text-slate-200">
          <div><strong>Customer:</strong> {{ consumedResult.customerName }}</div>
          <div><strong>Voucher Code:</strong> {{ consumedResult.voucherCode }}</div>
          <div><strong>Discount Applied:</strong> {{ formatInr(consumedResult.voucherAmountPaise) }}</div>
          <div v-if="consumedResult.goldWeightGrams > 0"><strong>Gold Credited:</strong> {{ consumedResult.goldWeightGrams }}g</div>
          <div><strong>Chit Status:</strong> Account marked as REDEEMED and closed.</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import {
  Gift,
  Clock,
  QrCode,
  CheckCircle2,
  Loader2
} from 'lucide-vue-next'

const activeTab = ref('queue')
const pendingList = ref([])
const loadingQueue = ref(true)

const tokenInput = ref('')
const consuming = ref(false)
const consumedResult = ref(null)

const fetchQueue = async () => {
  loadingQueue.value = true
  try {
    const res = await axios.get('/api/v1/schemes/vouchers/pending')
    pendingList.value = res.data.data?.content || []
  } catch (e) {
    console.error('Failed to load voucher queue', e)
  } finally {
    loadingQueue.value = false
  }
}

const reviewVoucher = async (id, status) => {
  try {
    await axios.post(`/api/v1/schemes/vouchers/${id}/review`, { status })
    alert(`Voucher ${status.toLowerCase()}!`)
    await fetchQueue()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to review voucher')
  }
}

const verifyAndConsume = async () => {
  consuming.value = true
  consumedResult.value = null
  try {
    const res = await axios.post('/api/v1/schemes/vouchers/consume', {
      tokenOrCode: tokenInput.value.trim()
    })
    consumedResult.value = res.data.data
    tokenInput.value = ''
    alert('Voucher consumed successfully!')
    await fetchQueue()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to consume voucher')
  } finally {
    consuming.value = false
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(rupees)
}

onMounted(() => {
  fetchQueue()
})
</script>
