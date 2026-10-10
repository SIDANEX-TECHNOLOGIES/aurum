<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Breadcrumb back link -->
    <div class="flex items-center gap-2 text-sm text-gray-500">
      <router-link to="/enrolments" class="hover:text-amber-600 flex items-center gap-1 font-medium">
        <ArrowLeft class="w-4 h-4" />
        Back to Enrolments
      </router-link>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-20">
      <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
      <span class="text-gray-400 text-sm">Loading passbook & ledger...</span>
    </div>

    <template v-else-if="report">
      <!-- Profile Header Banner -->
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-6">
        <div class="flex items-center gap-4">
          <div class="w-16 h-16 rounded-2xl bg-gradient-to-tr from-amber-500 to-amber-300 text-slate-950 font-black text-2xl flex items-center justify-center shadow-lg shadow-amber-500/20 shrink-0">
            <Coins class="w-8 h-8" />
          </div>
          <div>
            <div class="flex items-center gap-2.5 flex-wrap">
              <h2 class="text-xl font-bold text-gray-900 dark:text-white">
                {{ report.enrolment.customerName }}
              </h2>
              <span class="font-mono text-xs px-2.5 py-0.5 rounded-lg bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-400 font-bold">
                {{ report.enrolment.enrolmentNumber }}
              </span>
              <span
                class="px-2.5 py-0.5 rounded-full text-xs font-bold"
                :class="getStatusBadge(report.enrolment.status)"
              >
                {{ report.enrolment.status }}
              </span>
            </div>
            <div class="flex items-center gap-4 mt-1.5 text-xs text-gray-500 dark:text-slate-400 flex-wrap">
              <span><strong>Plan:</strong> {{ report.enrolment.planName }} ({{ report.enrolment.planType }})</span>
              <span>•</span>
              <span><strong>Customer Phone:</strong> {{ report.enrolment.customerPhone }}</span>
              <span>•</span>
              <span><strong>Maturity:</strong> {{ report.enrolment.maturityDate }}</span>
            </div>
          </div>
        </div>

        <!-- Quick Actions -->
        <div class="flex items-center gap-2.5 flex-wrap">
          <button
            @click="downloadPdf"
            class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 hover:bg-gray-50 dark:hover:bg-slate-800 font-semibold text-xs flex items-center gap-1.5 text-gray-700 dark:text-slate-200 transition-colors shadow-sm"
          >
            <Download class="w-4 h-4 text-amber-500" />
            <span>Passbook PDF</span>
          </button>

          <button
            v-if="report.enrolment.status === 'ACTIVE'"
            @click="openPaymentModal"
            class="px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs flex items-center gap-1.5 shadow-md shadow-amber-500/20 active:scale-95"
          >
            <CreditCard class="w-4 h-4" />
            <span>Record Payment</span>
          </button>

          <button
            v-if="report.enrolment.status === 'MATURED' || report.enrolment.status === 'ACTIVE'"
            @click="requestRedeem"
            class="px-4 py-2 rounded-xl bg-purple-600 hover:bg-purple-700 text-white font-bold text-xs flex items-center gap-1.5 shadow-md shadow-purple-600/20 active:scale-95"
          >
            <Gift class="w-4 h-4" />
            <span>Redeem Voucher</span>
          </button>
        </div>
      </div>

      <!-- Metric Highlights Cards -->
      <div class="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 block mb-1">Total Paid</span>
          <span class="text-lg font-black text-gray-900 dark:text-white">{{ formatInr(report.totalPaidPaise) }}</span>
          <span class="text-[10px] text-gray-400 block mt-1">Expected: {{ formatInr(report.totalExpectedPaise) }}</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 block mb-1">Gold Accumulated</span>
          <span class="text-lg font-black text-amber-600 dark:text-amber-400">
            {{ report.totalWeightGrams ? `${report.totalWeightGrams} g` : '0.000 g' }}
          </span>
          <span class="text-[10px] text-gray-400 block mt-1">Pure 22KT milligram</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 block mb-1">Jeweller Bonus</span>
          <span class="text-lg font-black text-emerald-600 dark:text-emerald-400">{{ formatInr(report.bonusPaise) }}</span>
          <span class="text-[10px] text-emerald-500 block mt-1">Maturity benefit</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 block mb-1">Balance Pending</span>
          <span class="text-lg font-black text-rose-600 dark:text-rose-400">{{ formatInr(report.balancePendingPaise) }}</span>
          <span class="text-[10px] text-gray-400 block mt-1">Remaining dues</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 block mb-1">Instalments</span>
          <span class="text-lg font-black text-gray-900 dark:text-white">
            {{ report.completedInstalments }} / {{ report.totalInstalments }}
          </span>
          <div class="w-full bg-gray-100 dark:bg-slate-800 h-1.5 rounded-full mt-2 overflow-hidden">
            <div
              class="bg-amber-500 h-full rounded-full transition-all duration-300"
              :style="{ width: `${(report.completedInstalments / (report.totalInstalments || 1)) * 100}%` }"
            ></div>
          </div>
        </div>
      </div>

      <!-- Navigation Tabs -->
      <div class="border-b border-gray-200 dark:border-slate-800">
        <nav class="flex space-x-6">
          <button
            @click="activeTab = 'schedules'"
            class="py-3 px-1 border-b-2 font-semibold text-sm transition-colors flex items-center gap-2"
            :class="activeTab === 'schedules' ? 'border-amber-500 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-800 dark:hover:text-slate-200'"
          >
            <Calendar class="w-4 h-4" />
            Instalment Schedules ({{ report.schedules.length }})
          </button>
          <button
            @click="activeTab = 'ledger'"
            class="py-3 px-1 border-b-2 font-semibold text-sm transition-colors flex items-center gap-2"
            :class="activeTab === 'ledger' ? 'border-amber-500 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-800 dark:hover:text-slate-200'"
          >
            <ShieldCheck class="w-4 h-4" />
            Append-Only Audit Ledger ({{ report.ledgerEntries.length }})
          </button>
        </nav>
      </div>

      <!-- Tab 1: Instalment Schedules Table -->
      <div v-if="activeTab === 'schedules'" class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 overflow-hidden shadow-sm">
        <table class="w-full text-xs text-left">
          <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 border-b border-gray-100 dark:border-slate-800">
            <tr>
              <th class="p-4">#</th>
              <th class="p-4">Due Date</th>
              <th class="p-4">Grace Ends</th>
              <th class="p-4 text-right">Expected</th>
              <th class="p-4 text-right">Paid Amount</th>
              <th class="p-4 text-right">Gold Grams</th>
              <th class="p-4 text-center">Status</th>
              <th class="p-4">Paid At</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr
              v-for="s in report.schedules"
              :key="s.id"
              class="hover:bg-gray-50/60 dark:hover:bg-slate-800/40"
            >
              <td class="p-4 font-bold text-gray-900 dark:text-white">Instalment {{ s.instalmentNumber }}</td>
              <td class="p-4 font-mono text-gray-700 dark:text-slate-300">{{ s.dueDate }}</td>
              <td class="p-4 font-mono text-gray-400">{{ s.gracePeriodEndDate }}</td>
              <td class="p-4 text-right font-medium text-gray-700 dark:text-slate-300">{{ formatInr(s.expectedAmountPaise) }}</td>
              <td class="p-4 text-right font-bold text-gray-900 dark:text-white">{{ formatInr(s.paidAmountPaise) }}</td>
              <td class="p-4 text-right font-bold text-amber-600 dark:text-amber-400">
                {{ s.paidWeightGrams && s.paidWeightGrams > 0 ? `${s.paidWeightGrams}g` : '—' }}
              </td>
              <td class="p-4 text-center">
                <span
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold"
                  :class="s.status === 'PAID' ? 'bg-emerald-100 dark:bg-emerald-500/10 text-emerald-800 dark:text-emerald-400' : (s.status === 'OVERDUE' ? 'bg-rose-100 text-rose-800' : 'bg-gray-100 text-gray-700')"
                >
                  {{ s.status }}
                </span>
              </td>
              <td class="p-4 text-gray-500 text-[11px]">{{ s.paidAt ? formatDate(s.paidAt) : '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Tab 2: Append-Only Ledger Table -->
      <div v-if="activeTab === 'ledger'" class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 shadow-sm space-y-4">
        <div class="flex items-center justify-between">
          <div>
            <h3 class="text-sm font-bold text-gray-900 dark:text-white">Cryptographic Append-Only Ledger</h3>
            <p class="text-xs text-gray-400">Immutable ledger protected by PostgreSQL trigger (UPDATE and DELETE prohibited)</p>
          </div>
          <span class="px-2.5 py-1 rounded-full bg-emerald-50 dark:bg-emerald-500/10 text-emerald-600 text-[10px] font-bold">
            🔒 Tamper-Proof Trigger Enforced
          </span>
        </div>

        <div class="overflow-x-auto border border-gray-100 dark:border-slate-800 rounded-2xl">
          <table class="w-full text-xs text-left">
            <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400">
              <tr>
                <th class="p-3">Seq #</th>
                <th class="p-3">Entry Type</th>
                <th class="p-3 text-right">Amount (₹)</th>
                <th class="p-3 text-right">Gold Grams</th>
                <th class="p-3 text-right">Rate / g</th>
                <th class="p-3 text-right">Running Balance</th>
                <th class="p-3">Reference</th>
                <th class="p-3">Timestamp</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
              <tr v-for="e in report.ledgerEntries" :key="e.id" class="hover:bg-gray-50 dark:hover:bg-slate-800/40">
                <td class="p-3 font-mono text-gray-400">#{{ e.entryNumber }}</td>
                <td class="p-3">
                  <span
                    class="px-2 py-0.5 rounded text-[10px] font-bold"
                    :class="getLedgerBadge(e.entryType)"
                  >
                    {{ e.entryType }}
                  </span>
                </td>
                <td class="p-3 text-right font-bold text-gray-900 dark:text-white">{{ formatInr(e.amountPaise) }}</td>
                <td class="p-3 text-right font-bold text-amber-600 dark:text-amber-400">
                  {{ e.metalWeightGrams && e.metalWeightGrams > 0 ? `${e.metalWeightGrams}g` : '—' }}
                </td>
                <td class="p-3 text-right text-gray-500 font-mono">
                  {{ e.metalRatePaisePerGram > 0 ? formatInr(e.metalRatePaisePerGram) : '—' }}
                </td>
                <td class="p-3 text-right font-bold text-gray-900 dark:text-white">
                  {{ formatInr(e.runningBalancePaise) }}
                </td>
                <td class="p-3 text-gray-500 font-mono text-[11px]">{{ e.referenceId }}</td>
                <td class="p-3 text-gray-400 text-[11px]">{{ formatDate(e.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>

    <!-- Record Payment Modal -->
    <div
      v-if="showPaymentModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-md w-full my-8 shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white">Record Chit Payment</h3>
            <p class="text-xs text-gray-500">Collect counter instalment payment</p>
          </div>
          <button @click="showPaymentModal = false" class="text-gray-400 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitPayment" class="space-y-4">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Instalment Number *</label>
            <select
              v-model.number="payForm.instalmentNumber"
              required
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
            >
              <option
                v-for="s in pendingSchedules"
                :key="s.instalmentNumber"
                :value="s.instalmentNumber"
              >
                Instalment {{ s.instalmentNumber }} (Due: {{ s.dueDate }} - {{ formatInr(s.expectedAmountPaise) }})
              </option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Payment Amount (₹) *</label>
            <input
              v-model.number="payForm.amountRupees"
              type="number"
              min="1"
              required
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none font-bold"
            />
          </div>

          <div v-if="report.enrolment.planType === 'WEIGHT_ACCUMULATION'">
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Live Gold Rate / Gram (₹) *</label>
            <input
              v-model.number="payForm.metalRateRupees"
              type="number"
              min="1000"
              required
              placeholder="6850"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none font-bold"
            />
            <span class="text-[10px] text-amber-500 mt-1 block">
              Estimated Gold Credited: {{ (payForm.amountRupees / (payForm.metalRateRupees || 1)).toFixed(3) }} grams
            </span>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Payment Mode *</label>
              <select
                v-model="payForm.paymentMode"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="CASH">Cash</option>
                <option value="UPI">UPI</option>
                <option value="CARD">Debit / Credit Card</option>
                <option value="NETBANKING">Net Banking</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Reference ID</label>
              <input
                v-model="payForm.referenceId"
                type="text"
                placeholder="UPI-123456 / Receipt"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
          </div>

          <div class="flex items-center justify-end gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showPaymentModal = false"
              class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="paying"
              class="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md disabled:opacity-50"
            >
              {{ paying ? 'Recording...' : 'Accept Payment' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import axios from 'axios'
import {
  ArrowLeft,
  Coins,
  CreditCard,
  Download,
  Gift,
  Calendar,
  ShieldCheck,
  Loader2,
  X
} from 'lucide-vue-next'

const route = useRoute()
const enrolmentId = route.params.id

const report = ref(null)
const loading = ref(true)
const activeTab = ref('schedules')
const showPaymentModal = ref(false)
const paying = ref(false)

const payForm = ref({
  instalmentNumber: 1,
  amountRupees: 5000,
  metalRateRupees: 6850,
  paymentMode: 'CASH',
  referenceId: ''
})

const pendingSchedules = computed(() => {
  if (!report.value) return []
  const pend = report.value.schedules.filter(s => s.status !== 'PAID')
  return pend.length > 0 ? pend : report.value.schedules
})

const fetchReport = async () => {
  loading.value = true
  try {
    const res = await axios.get(`/api/v1/schemes/enrolments/${enrolmentId}`)
    report.value = res.data.data
  } catch (err) {
    console.error('Failed to load chit report', err)
  } finally {
    loading.value = false
  }
}

const downloadPdf = async () => {
  try {
    const res = await axios.get(`/api/v1/schemes/enrolments/${enrolmentId}/statement/pdf`, {
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `passbook-${report.value.enrolment.enrolmentNumber}.pdf`)
    document.body.appendChild(link)
    link.click()
    link.remove()
  } catch (e) {
    alert('Failed to download passbook statement')
  }
}

const openPaymentModal = () => {
  if (pendingSchedules.value.length > 0) {
    const nextInst = pendingSchedules.value[0]
    payForm.value.instalmentNumber = nextInst.instalmentNumber
    payForm.value.amountRupees = nextInst.expectedAmountPaise / 100
  }
  payForm.value.metalRateRupees = 6850
  payForm.value.paymentMode = 'CASH'
  payForm.value.referenceId = ''
  showPaymentModal.value = true
}

const submitPayment = async () => {
  paying.value = true
  try {
    const payload = {
      instalmentNumber: payForm.value.instalmentNumber,
      amountPaise: Math.round(payForm.value.amountRupees * 100),
      metalRatePaisePerGram: payForm.value.metalRateRupees ? Math.round(payForm.value.metalRateRupees * 100) : null,
      paymentMode: payForm.value.paymentMode,
      referenceId: payForm.value.referenceId || `RCP-${Date.now()}`,
      narration: `Instalment #${payForm.value.instalmentNumber} payment via ${payForm.value.paymentMode}`
    }
    const res = await axios.post(`/api/v1/schemes/enrolments/${enrolmentId}/payments`, payload)
    report.value = res.data.data
    showPaymentModal.value = false
    alert('Payment recorded successfully! Ledger appended.')
  } catch (err) {
    alert(err.response?.data?.message || 'Failed to record payment')
  } finally {
    paying.value = false
  }
}

const requestRedeem = async () => {
  if (!confirm('Generate maturity redemption voucher for this chit account?')) return
  try {
    const res = await axios.post(`/api/v1/schemes/enrolments/${enrolmentId}/redeem`, {
      requestedFulfillment: 'STORE_PICKUP'
    })
    alert(`Redemption requested! Voucher code: ${res.data.data.voucherCode}. Pending staff approval.`)
    await fetchReport()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to request redemption')
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(rupees)
}

const formatDate = (iso) => {
  if (!iso) return '—'
  return new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

const getStatusBadge = (st) => {
  if (st === 'ACTIVE') return 'bg-emerald-100 dark:bg-emerald-500/10 text-emerald-800 dark:text-emerald-400'
  if (st === 'MATURED') return 'bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400'
  if (st === 'REDEEMED') return 'bg-purple-100 dark:bg-purple-500/10 text-purple-800 dark:text-purple-400'
  return 'bg-gray-100 text-gray-700'
}

const getLedgerBadge = (type) => {
  if (type === 'PAYMENT') return 'bg-emerald-100 dark:bg-emerald-500/10 text-emerald-800 dark:text-emerald-400'
  if (type === 'BONUS') return 'bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400'
  if (type === 'REDEMPTION' || type === 'CLOSURE') return 'bg-purple-100 dark:bg-purple-500/10 text-purple-800 dark:text-purple-400'
  return 'bg-blue-100 dark:bg-blue-500/10 text-blue-800 dark:text-blue-400'
}

onMounted(() => {
  fetchReport()
})
</script>
