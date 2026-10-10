<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <ShieldAlert class="w-7 h-7 text-amber-500" />
          KYC Compliance & Verification Queue
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Review customer PAN & Aadhaar documents against compliance rules and verify accounts.
        </p>
      </div>
    </div>

    <!-- KYC Queue Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse">
          <thead>
            <tr class="border-b border-gray-200 dark:border-slate-800 bg-gray-50/50 dark:bg-slate-800/30 text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3.5 px-4">Customer ID</th>
              <th class="py-3.5 px-4">PAN (Masked)</th>
              <th class="py-3.5 px-4">Aadhaar (Masked)</th>
              <th class="py-3.5 px-4">Submission Date</th>
              <th class="py-3.5 px-4">Status</th>
              <th class="py-3.5 px-4 text-right">Review Action</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800 text-sm">
            <tr v-if="loading" class="text-center">
              <td colspan="6" class="py-12 text-gray-400">
                <Loader2 class="w-6 h-6 animate-spin mx-auto text-amber-500 mb-2" />
                Loading verification queue...
              </td>
            </tr>
            <tr v-else-if="items.length === 0" class="text-center">
              <td colspan="6" class="py-12 text-gray-400">
                No pending KYC submissions in the queue. All customer records are up-to-date!
              </td>
            </tr>
            <tr
              v-for="item in items"
              :key="item.id"
              class="hover:bg-gray-50/70 dark:hover:bg-slate-800/40 transition-colors"
            >
              <td class="py-3.5 px-4 font-mono text-xs font-semibold text-amber-600 dark:text-amber-400">
                {{ item.customerId }}
              </td>
              <td class="py-3.5 px-4 font-mono font-medium text-gray-900 dark:text-white">
                {{ item.panMasked || '—' }}
              </td>
              <td class="py-3.5 px-4 font-mono text-gray-600 dark:text-slate-300">
                {{ item.aadhaarMasked || '—' }}
              </td>
              <td class="py-3.5 px-4 text-xs text-gray-500">
                {{ formatDate(item.createdAt) }}
              </td>
              <td class="py-3.5 px-4">
                <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400">
                  <span class="w-1.5 h-1.5 rounded-full bg-amber-500"></span>
                  {{ item.kycStatus }}
                </span>
              </td>
              <td class="py-3.5 px-4 text-right">
                <button
                  @click="openReviewModal(item)"
                  class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 text-xs font-bold transition-all shadow-sm"
                >
                  <Eye class="w-3.5 h-3.5" />
                  Review & Verify
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Review Modal -->
    <div
      v-if="selectedItem"
      class="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl max-w-lg w-full p-6 shadow-2xl space-y-5">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-lg font-bold text-gray-900 dark:text-white">Review Customer KYC</h3>
          <button @click="selectedItem = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3 text-sm">
          <div class="p-4 rounded-xl bg-gray-50 dark:bg-slate-800/60 border border-gray-100 dark:border-slate-700 space-y-2">
            <div class="flex justify-between">
              <span class="text-gray-400 text-xs">Customer ID:</span>
              <span class="font-mono font-semibold">{{ selectedItem.customerId }}</span>
            </div>
            <div class="flex justify-between">
              <span class="text-gray-400 text-xs">PAN (Masked):</span>
              <span class="font-mono font-bold text-amber-500">{{ selectedItem.panMasked || 'None' }}</span>
            </div>
            <div class="flex justify-between">
              <span class="text-gray-400 text-xs">Aadhaar (Masked):</span>
              <span class="font-mono font-bold text-amber-500">{{ selectedItem.aadhaarMasked || 'None' }}</span>
            </div>
          </div>

          <!-- Document links -->
          <div class="space-y-2">
            <span class="text-xs font-semibold text-gray-400 uppercase tracking-wider block">Uploaded Documents (MinIO)</span>
            <div class="flex flex-wrap gap-2">
              <span v-if="selectedItem.panDocumentUrl" class="px-3 py-1.5 rounded-lg bg-gray-100 dark:bg-slate-800 text-xs font-medium text-amber-600">
                📄 PAN Card Attached
              </span>
              <span v-if="selectedItem.aadhaarFrontUrl" class="px-3 py-1.5 rounded-lg bg-gray-100 dark:bg-slate-800 text-xs font-medium text-amber-600">
                📄 Aadhaar Attached
              </span>
              <span v-if="selectedItem.photoUrl" class="px-3 py-1.5 rounded-lg bg-gray-100 dark:bg-slate-800 text-xs font-medium text-amber-600">
                📷 Photo Attached
              </span>
            </div>
          </div>

          <div v-if="rejecting" class="space-y-2 pt-2">
            <label class="block text-xs font-semibold text-rose-500">Rejection Reason *</label>
            <textarea
              v-model="rejectionReason"
              required
              rows="2"
              placeholder="e.g. Document image is blurry or expired..."
              class="w-full p-2.5 rounded-xl border border-rose-300 dark:border-rose-900 bg-rose-50/30 dark:bg-rose-950/20 text-xs"
            ></textarea>
          </div>
        </div>

        <div class="flex items-center justify-end gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
          <button
            v-if="!rejecting"
            @click="rejecting = true"
            class="px-4 py-2 rounded-xl border border-rose-200 dark:border-rose-900/60 text-rose-600 dark:text-rose-400 font-semibold text-xs hover:bg-rose-50 dark:hover:bg-rose-950/30"
          >
            Reject KYC
          </button>
          <button
            v-if="rejecting"
            @click="submitDecision('REJECTED')"
            :disabled="!rejectionReason"
            class="px-4 py-2 rounded-xl bg-rose-600 text-white font-bold text-xs"
          >
            Confirm Rejection
          </button>
          <button
            v-if="!rejecting"
            @click="submitDecision('VERIFIED')"
            class="px-5 py-2 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-white font-bold text-xs shadow-md shadow-emerald-500/20"
          >
            Approve & Verify
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import {
  ShieldAlert,
  Eye,
  Loader2,
  X
} from 'lucide-vue-next'

const items = ref([])
const loading = ref(false)
const selectedItem = ref(null)
const rejecting = ref(false)
const rejectionReason = ref('')

const loadQueue = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/customers/kyc/pending')
    if (res.data?.success) {
      items.value = res.data.data.items || []
    }
  } catch (err) {
    console.error('Failed to load KYC queue', err)
  } finally {
    loading.value = false
  }
}

const openReviewModal = (item) => {
  selectedItem.value = item
  rejecting.value = false
  rejectionReason.value = ''
}

const submitDecision = async (status) => {
  try {
    const res = await axios.post(`/api/v1/customers/${selectedItem.value.customerId}/kyc/review`, {
      status,
      rejectionReason: status === 'REJECTED' ? rejectionReason.value : undefined
    })
    if (res.data?.success) {
      selectedItem.value = null
      loadQueue()
    }
  } catch (err) {
    alert(err.response?.data?.detail || 'Failed to submit decision')
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return '—'
  return new Date(dateStr).toLocaleDateString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric'
  })
}

onMounted(() => {
  loadQueue()
})
</script>
