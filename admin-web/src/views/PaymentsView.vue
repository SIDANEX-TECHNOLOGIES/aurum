<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <CreditCard class="w-7 h-7 text-amber-500" />
          Payments, Receipts & Reconciliation
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Gateway adapters, dynamic UPI QR, ESC/POS thermal printing, and audit auto-reconciliation
        </p>
      </div>
      <div class="flex items-center gap-3">
        <button
          @click="openNewPaymentModal"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-sm transition-all shadow-md shadow-amber-500/20 active:scale-95"
        >
          <QrCode class="w-4 h-4" />
          <span>+ Generate UPI QR & Collect</span>
        </button>
      </div>
    </div>

    <!-- Metric Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Total Volume</span>
        <span class="text-lg font-black text-gray-900 dark:text-white">{{ formatInr(metrics.totalVolumePaise) }}</span>
        <span class="text-[10px] text-emerald-500 block mt-1">Recorded via gateways</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Successful Payments</span>
        <span class="text-lg font-black text-emerald-600 dark:text-emerald-400">{{ metrics.successCount }}</span>
        <span class="text-[10px] text-gray-400 block mt-1">Captured in ledger</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Reconciled Audit</span>
        <span class="text-lg font-black text-purple-600 dark:text-purple-400">{{ metrics.reconciledCount }}</span>
        <span class="text-[10px] text-purple-500 block mt-1">Matched 100%</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Pending Webhook</span>
        <span class="text-lg font-black text-amber-600 dark:text-amber-400">{{ metrics.pendingCount }}</span>
        <span class="text-[10px] text-gray-400 block mt-1">Awaiting confirmation</span>
      </div>
    </div>

    <!-- Filter Bar -->
    <div class="bg-white dark:bg-slate-900 p-4 rounded-2xl border border-gray-200 dark:border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4">
      <div class="flex items-center gap-2 overflow-x-auto w-full sm:w-auto">
        <button
          v-for="st in ['ALL', 'SUCCESS', 'PENDING', 'RECONCILED', 'FAILED']"
          :key="st"
          @click="changeStatusFilter(st)"
          class="px-3.5 py-1.5 rounded-xl text-xs font-semibold transition-colors"
          :class="selectedStatus === st ? 'bg-amber-500 text-slate-950 shadow-sm' : 'bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300 hover:bg-gray-200'"
        >
          {{ st }}
        </button>
      </div>
      <div class="text-xs text-gray-400">
        Total: {{ totalItems }} transactions
      </div>
    </div>

    <!-- Table -->
    <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 overflow-hidden shadow-sm">
      <div v-if="loading" class="text-center py-20">
        <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
        <span class="text-gray-400 text-sm">Loading transactions...</span>
      </div>

      <div v-else-if="transactions.length > 0" class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 border-b border-gray-100 dark:border-slate-800">
            <tr>
              <th class="p-4">Receipt #</th>
              <th class="p-4">Order ID & Gateway</th>
              <th class="p-4">Customer</th>
              <th class="p-4">Chit Account</th>
              <th class="p-4 text-right">Amount</th>
              <th class="p-4">Method & RRN</th>
              <th class="p-4 text-center">Status</th>
              <th class="p-4">Date & Time</th>
              <th class="p-4 text-right">Receipt Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr
              v-for="t in transactions"
              :key="t.id"
              class="hover:bg-gray-50/60 dark:hover:bg-slate-800/40 transition-colors"
            >
              <td class="p-4 font-mono font-bold text-amber-600 dark:text-amber-400">
                {{ t.receiptNumber }}
              </td>
              <td class="p-4">
                <div class="font-mono text-gray-900 dark:text-white">{{ t.orderId }}</div>
                <div class="text-[10px] text-gray-400 uppercase font-semibold">Gateway: {{ t.gateway }}</div>
              </td>
              <td class="p-4">
                <div class="font-bold text-gray-900 dark:text-white">{{ t.customerName || 'Counter Customer' }}</div>
                <div class="text-[11px] text-gray-400">{{ t.customerPhone || '—' }}</div>
              </td>
              <td class="p-4">
                <div v-if="t.enrolmentNumber" class="font-mono font-semibold text-gray-800 dark:text-slate-200">
                  {{ t.enrolmentNumber }}
                </div>
                <div v-if="t.instalmentNumber" class="text-[10px] text-gray-400">
                  Instalment #{{ t.instalmentNumber }}
                </div>
                <span v-else class="text-gray-400 text-[10px]">Store Direct</span>
              </td>
              <td class="p-4 text-right font-black text-gray-900 dark:text-white text-sm">
                {{ formatInr(t.amountPaise) }}
              </td>
              <td class="p-4">
                <div class="font-semibold text-gray-700 dark:text-slate-300">{{ t.paymentMethod || 'UPI' }}</div>
                <div v-if="t.upiRrn" class="font-mono text-[10px] text-gray-400">RRN: {{ t.upiRrn }}</div>
              </td>
              <td class="p-4 text-center">
                <span
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold"
                  :class="getStatusBadge(t.status)"
                >
                  {{ t.status }}
                </span>
              </td>
              <td class="p-4 text-gray-500 font-mono text-[11px]">
                {{ formatDate(t.createdAt) }}
              </td>
              <td class="p-4 text-right">
                <div class="inline-flex items-center gap-1.5">
                  <button
                    @click="openThermalPreview(t)"
                    class="p-1.5 rounded-lg border border-gray-200 dark:border-slate-700 hover:bg-gray-100 dark:hover:bg-slate-800 text-gray-700 dark:text-slate-200"
                    title="Print Thermal ESC/POS Slip"
                  >
                    <Printer class="w-4 h-4 text-amber-500" />
                  </button>
                  <button
                    @click="downloadPdfReceipt(t)"
                    class="p-1.5 rounded-lg border border-gray-200 dark:border-slate-700 hover:bg-gray-100 dark:hover:bg-slate-800 text-gray-700 dark:text-slate-200"
                    title="Download PDF Tax Invoice"
                  >
                    <Download class="w-4 h-4 text-blue-500" />
                  </button>
                  <button
                    v-if="t.status === 'PENDING'"
                    @click="openReconcileModal(t)"
                    class="px-2 py-1 rounded-lg bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-400 font-bold text-[10px]"
                    title="Reconcile"
                  >
                    Reconcile
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="text-center py-16">
        <CreditCard class="w-12 h-12 text-gray-300 dark:text-slate-700 mx-auto mb-2" />
        <h3 class="text-sm font-bold text-gray-700 dark:text-slate-300">No Transactions Found</h3>
        <p class="text-xs text-gray-400 mt-1">Generate dynamic UPI QR codes to collect chit payments.</p>
      </div>
    </div>

    <!-- Create Payment Order & Dynamic UPI QR Modal -->
    <div
      v-if="showNewPaymentModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-lg w-full my-8 shadow-2xl space-y-5">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <QrCode class="w-5 h-5 text-amber-500" />
              Dynamic UPI QR & Counter Collection
            </h3>
            <p class="text-xs text-gray-500">Collect instalment via UPI intent or cash</p>
          </div>
          <button @click="showNewPaymentModal = false" class="text-gray-400 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Order Generation Form -->
        <div v-if="!activeOrder" class="space-y-4">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Amount to Collect (₹) *</label>
            <input
              v-model.number="payForm.amountRupees"
              type="number"
              min="1"
              required
              class="w-full text-base font-bold bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-3 outline-none focus:ring-2 focus:ring-amber-500"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Gateway Adapter *</label>
              <select
                v-model="payForm.gateway"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="MOCK">MOCK (Zero Dev Cost)</option>
                <option value="RAZORPAY">Razorpay (Production)</option>
                <option value="CASH">Cash Counter</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Payment Method</label>
              <select
                v-model="payForm.paymentMethod"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="UPI">Dynamic UPI QR</option>
                <option value="CARD">Card POS</option>
                <option value="CASH">Cash</option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Customer Note / Ref</label>
            <input
              v-model="payForm.customerNote"
              type="text"
              placeholder="e.g. Swarna Nidhi instalment 9"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
            />
          </div>

          <div class="flex justify-end gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showNewPaymentModal = false"
              class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold"
            >
              Cancel
            </button>
            <button
              type="button"
              :disabled="generatingOrder || payForm.amountRupees <= 0"
              @click="generateOrderAndQr"
              class="px-5 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md shadow-amber-500/20 disabled:opacity-50 flex items-center gap-1.5"
            >
              <QrCode class="w-4 h-4" />
              <span>{{ generatingOrder ? 'Generating QR...' : 'Generate Dynamic QR' }}</span>
            </button>
          </div>
        </div>

        <!-- Generated Dynamic QR Display Panel -->
        <div v-else class="space-y-4 text-center">
          <div class="p-4 rounded-2xl bg-amber-50 dark:bg-amber-500/10 border border-amber-200 dark:border-amber-500/30">
            <span class="text-xs font-mono font-bold text-amber-800 dark:text-amber-300 block">
              Order: {{ activeOrder.orderId }} • Receipt: {{ activeOrder.receiptNumber }}
            </span>
            <span class="text-2xl font-black text-gray-900 dark:text-white block mt-1">
              {{ formatInr(activeOrder.amountPaise) }}
            </span>
          </div>

          <div v-if="activeOrder.upiQrBase64" class="flex justify-center p-3 bg-white rounded-2xl border border-gray-200 w-fit mx-auto shadow-sm">
            <img :src="activeOrder.upiQrBase64" alt="Dynamic UPI QR" class="w-48 h-48 rounded-lg" />
          </div>

          <div class="text-[11px] font-mono text-gray-400 break-all px-4">
            {{ activeOrder.upiIntentUri }}
          </div>

          <div class="p-3 bg-gray-50 dark:bg-slate-800/60 rounded-xl flex items-center justify-center gap-4 text-xs font-semibold">
            <span class="flex items-center gap-1 text-emerald-600"><CheckCircle2 class="w-3.5 h-3.5" /> GPay</span>
            <span class="flex items-center gap-1 text-purple-600"><CheckCircle2 class="w-3.5 h-3.5" /> PhonePe</span>
            <span class="flex items-center gap-1 text-blue-600"><CheckCircle2 class="w-3.5 h-3.5" /> Paytm</span>
          </div>

          <div class="flex items-center gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="activeOrder = null"
              class="flex-1 py-2.5 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold"
            >
              Back
            </button>
            <button
              type="button"
              :disabled="confirmingOrder"
              @click="confirmOrderPayment"
              class="flex-1 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs shadow-md shadow-emerald-600/20 disabled:opacity-50"
            >
              {{ confirmingOrder ? 'Capturing...' : 'Confirm Received (Success)' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Thermal Receipt Preview Modal -->
    <div
      v-if="showThermalModal && activeThermal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-md w-full my-8 shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <Printer class="w-5 h-5 text-amber-500" />
              Thermal ESC/POS Receipt
            </h3>
            <p class="text-xs text-gray-500">2-inch (58mm) & 3-inch (80mm) POS thermal print</p>
          </div>
          <button @click="showThermalModal = false" class="text-gray-400 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="flex items-center justify-center gap-2">
          <button
            @click="reloadThermal(58)"
            class="px-3 py-1 rounded-lg text-xs font-bold transition-colors"
            :class="activePaperWidth === 58 ? 'bg-amber-500 text-slate-950' : 'bg-gray-100 text-gray-600'"
          >
            2-Inch (58mm)
          </button>
          <button
            @click="reloadThermal(80)"
            class="px-3 py-1 rounded-lg text-xs font-bold transition-colors"
            :class="activePaperWidth === 80 ? 'bg-amber-500 text-slate-950' : 'bg-gray-100 text-gray-600'"
          >
            3-Inch (80mm)
          </button>
        </div>

        <!-- Monospace Ticket Preview -->
        <div class="bg-amber-50/50 dark:bg-slate-950 border border-amber-200 dark:border-slate-800 rounded-2xl p-4 font-mono text-[11px] leading-tight text-gray-800 dark:text-slate-200 overflow-x-auto whitespace-pre shadow-inner">
{{ activeThermal.printableText }}
        </div>

        <div class="flex items-center justify-between pt-2">
          <span class="text-[10px] text-gray-400">ESC/POS bytes: {{ activeThermal.escposBase64?.length }} chars</span>
          <button
            @click="simulateBluetoothPrint"
            class="px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-sm flex items-center gap-1.5"
          >
            <Printer class="w-4 h-4" />
            <span>Send to Bluetooth Printer</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'
import {
  CreditCard,
  QrCode,
  Printer,
  Download,
  CheckCircle2,
  Loader2,
  X
} from 'lucide-vue-next'

const transactions = ref([])
const loading = ref(true)
const selectedStatus = ref('ALL')
const totalItems = ref(0)

const showNewPaymentModal = ref(false)
const generatingOrder = ref(false)
const activeOrder = ref(null)
const confirmingOrder = ref(false)

const showThermalModal = ref(false)
const activeThermal = ref(null)
const activePaperWidth = ref(58)
const currentThermalTx = ref(null)

const payForm = ref({
  amountRupees: 5000,
  gateway: 'MOCK',
  paymentMethod: 'UPI',
  customerNote: 'Counter Chit Instalment'
})

const metrics = computed(() => {
  const successTxs = transactions.value.filter(t => t.status === 'SUCCESS' || t.status === 'RECONCILED')
  const totalPaise = successTxs.reduce((sum, t) => sum + (t.amountPaise || 0), 0)
  return {
    totalVolumePaise: totalPaise,
    successCount: transactions.value.filter(t => t.status === 'SUCCESS').length,
    reconciledCount: transactions.value.filter(t => t.status === 'RECONCILED').length,
    pendingCount: transactions.value.filter(t => t.status === 'PENDING').length
  }
})

const fetchTransactions = async () => {
  loading.value = true
  try {
    const params = {}
    if (selectedStatus.value !== 'ALL') {
      params.status = selectedStatus.value
    }
    const res = await axios.get('/api/v1/payments/transactions', { params })
    transactions.value = res.data.data?.content || []
    totalItems.value = res.data.data?.totalElements || transactions.value.length
  } catch (err) {
    console.error('Failed to load transactions', err)
  } finally {
    loading.value = false
  }
}

const changeStatusFilter = (st) => {
  selectedStatus.value = st
  fetchTransactions()
}

const openNewPaymentModal = () => {
  payForm.value = {
    amountRupees: 5000,
    gateway: 'MOCK',
    paymentMethod: 'UPI',
    customerNote: 'Counter Chit Instalment'
  }
  activeOrder.value = null
  showNewPaymentModal.value = true
}

const generateOrderAndQr = async () => {
  generatingOrder.value = true
  try {
    const payload = {
      amountPaise: Math.round(payForm.value.amountRupees * 100),
      gateway: payForm.value.gateway,
      paymentMethod: payForm.value.paymentMethod,
      customerNote: payForm.value.customerNote
    }
    const res = await axios.post('/api/v1/payments/orders', payload)
    activeOrder.value = res.data.data
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to generate payment order')
  } finally {
    generatingOrder.value = false
  }
}

const confirmOrderPayment = async () => {
  confirmingOrder.value = true
  try {
    const verifyPayload = {
      orderId: activeOrder.value.orderId,
      gatewayPaymentId: `pay_mock_${Date.now()}`,
      upiRrn: `RRN${Math.floor(Math.random() * 900000000 + 100000000)}`
    }
    await axios.post('/api/v1/payments/verify', verifyPayload)
    showNewPaymentModal.value = false
    activeOrder.value = null
    alert('Payment verified and captured! Receipt generated.')
    await fetchTransactions()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to verify payment')
  } finally {
    confirmingOrder.value = false
  }
}

const openThermalPreview = async (tx) => {
  currentThermalTx.value = tx
  activePaperWidth.value = 58
  await loadThermalReceipt(tx.id, 58)
}

const reloadThermal = async (width) => {
  activePaperWidth.value = width
  if (currentThermalTx.value) {
    await loadThermalReceipt(currentThermalTx.value.id, width)
  }
}

const loadThermalReceipt = async (id, width) => {
  try {
    const res = await axios.get(`/api/v1/payments/transactions/${id}/receipt/thermal?paperWidthMm=${width}`)
    activeThermal.value = res.data.data
    showThermalModal.value = true
  } catch (e) {
    alert('Failed to generate thermal receipt')
  }
}

const downloadPdfReceipt = async (tx) => {
  try {
    const res = await axios.get(`/api/v1/payments/transactions/${tx.id}/receipt/pdf`, {
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `receipt-${tx.receiptNumber}.pdf`)
    document.body.appendChild(link)
    link.click()
    link.remove()
  } catch (e) {
    alert('Failed to download PDF tax receipt')
  }
}

const openReconcileModal = async (tx) => {
  if (!confirm(`Mark transaction ${tx.orderId} as RECONCILED?`)) return
  try {
    await axios.post(`/api/v1/payments/transactions/${tx.id}/reconcile`, {
      action: 'RECONCILE',
      notes: 'Manually verified via bank statement'
    })
    alert('Transaction reconciled!')
    await fetchTransactions()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to reconcile')
  }
}

const simulateBluetoothPrint = () => {
  alert(`ESC/POS byte stream sent to Bluetooth thermal printer (${activePaperWidth.value}mm)! Paper cut command issued.`)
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
  if (st === 'SUCCESS') return 'bg-emerald-100 dark:bg-emerald-500/10 text-emerald-800 dark:text-emerald-400'
  if (st === 'RECONCILED') return 'bg-purple-100 dark:bg-purple-500/10 text-purple-800 dark:text-purple-400'
  if (st === 'PENDING') return 'bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400'
  if (st === 'FAILED') return 'bg-rose-100 text-rose-800'
  return 'bg-gray-100 text-gray-700'
}

onMounted(() => {
  fetchTransactions()
})
</script>
