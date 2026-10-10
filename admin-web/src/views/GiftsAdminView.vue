<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Gift class="w-7 h-7 text-amber-500" />
          Gift Stock & Scheme Promotional Items
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Enrolment gift stock, festival incentives, issue tracking & printable gift issue receipts.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="fetchData"
          class="inline-flex items-center gap-2 px-3 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh
        </button>
        <button
          @click="showCreateModal = true"
          class="inline-flex items-center gap-2 px-3 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-semibold hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <Plus class="w-3.5 h-3.5" />
          + New Gift Item
        </button>
        <button
          @click="showIssueModal = true"
          class="inline-flex items-center gap-2 px-3.5 py-2 gold-gradient text-slate-950 font-bold rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 transition"
        >
          <Sparkles class="w-4 h-4" />
          Issue Gift to Customer
        </button>
      </div>
    </div>

    <!-- Stats Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">Total Gift Catalog Items</span>
          <div class="text-xl font-bold text-gray-900 dark:text-white mt-1">{{ giftItems.length }}</div>
        </div>
        <div class="p-2.5 bg-amber-50 dark:bg-amber-500/10 rounded-lg text-amber-600 dark:text-amber-400">
          <Gift class="w-5 h-5" />
        </div>
      </div>
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">Total Available Stock</span>
          <div class="text-xl font-bold text-emerald-600 dark:text-emerald-400 mt-1 font-mono">{{ totalInStockUnits }} Units</div>
        </div>
        <div class="p-2.5 bg-emerald-50 dark:bg-emerald-500/10 rounded-lg text-emerald-600 dark:text-emerald-400">
          <Boxes class="w-5 h-5" />
        </div>
      </div>
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">Total Gifts Issued</span>
          <div class="text-xl font-bold text-purple-600 dark:text-purple-400 mt-1 font-mono">{{ giftIssues.length }} Issued</div>
        </div>
        <div class="p-2.5 bg-purple-50 dark:bg-purple-500/10 rounded-lg text-purple-600 dark:text-purple-400">
          <Award class="w-5 h-5" />
        </div>
      </div>
    </div>

    <!-- Tabs -->
    <div class="border-b border-gray-200 dark:border-slate-800 flex gap-4">
      <button
        @click="activeTab = 'master'"
        class="pb-3 text-xs font-semibold transition border-b-2"
        :class="activeTab === 'master' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        Gift Master & Inventory Levels ({{ giftItems.length }})
      </button>
      <button
        @click="activeTab = 'issues'"
        class="pb-3 text-xs font-semibold transition border-b-2"
        :class="activeTab === 'issues' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        Gift Issue Log & Receipts ({{ giftIssues.length }})
      </button>
    </div>

    <!-- Master Inventory View -->
    <div v-if="activeTab === 'master'" class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Item Name / Code</th>
              <th class="py-3 px-4">Description</th>
              <th class="py-3 px-4">Cost Value</th>
              <th class="py-3 px-4">Stock In-Hand</th>
              <th class="py-3 px-4">Threshold</th>
              <th class="py-3 px-4">Status</th>
              <th class="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="giftItems.length === 0">
              <td colspan="7" class="text-center py-8 text-gray-400">
                No gift items defined in catalog.
              </td>
            </tr>
            <tr
              v-for="item in giftItems"
              :key="item.id"
              class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
            >
              <td class="py-3 px-4">
                <div class="font-bold text-gray-900 dark:text-white">{{ item.name }}</div>
                <div class="text-[10px] text-gray-400 font-mono">{{ item.itemCode }}</div>
              </td>
              <td class="py-3 px-4 text-gray-600 dark:text-slate-300 max-w-xs truncate">
                {{ item.description || '-' }}
              </td>
              <td class="py-3 px-4 font-mono text-gray-700 dark:text-slate-300">
                ₹{{ formatPaise(item.costPricePaise) }}
              </td>
              <td class="py-3 px-4">
                <span
                  class="font-mono font-bold text-sm"
                  :class="item.stockQuantity <= item.minStockThreshold ? 'text-rose-600 dark:text-rose-400' : 'text-emerald-600 dark:text-emerald-400'"
                >
                  {{ item.stockQuantity }} units
                </span>
              </td>
              <td class="py-3 px-4 font-mono text-gray-500">
                {{ item.minStockThreshold }}
              </td>
              <td class="py-3 px-4">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="item.active ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300' : 'bg-gray-100 text-gray-800 dark:bg-slate-800 dark:text-slate-400'"
                >
                  {{ item.active ? 'ACTIVE' : 'INACTIVE' }}
                </span>
              </td>
              <td class="py-3 px-4 text-right space-x-1">
                <button
                  @click="openAddStockModal(item)"
                  class="px-2.5 py-1 text-xs font-semibold text-amber-700 dark:text-amber-400 bg-amber-50 dark:bg-amber-950/40 rounded hover:bg-amber-100 transition"
                >
                  + Add Stock
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Issues Log View -->
    <div v-if="activeTab === 'issues'" class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Issued At</th>
              <th class="py-3 px-4">Gift Item</th>
              <th class="py-3 px-4">Quantity</th>
              <th class="py-3 px-4">Occasion / Reason</th>
              <th class="py-3 px-4">Staff Remarks</th>
              <th class="py-3 px-4 text-right">Receipt</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="giftIssues.length === 0">
              <td colspan="6" class="text-center py-8 text-gray-400">
                No gifts have been issued yet.
              </td>
            </tr>
            <tr
              v-for="issue in giftIssues"
              :key="issue.id"
              class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
            >
              <td class="py-3 px-4 text-gray-500 dark:text-slate-400">
                {{ formatDate(issue.issuedAt) }}
              </td>
              <td class="py-3 px-4 font-semibold text-gray-900 dark:text-white">
                {{ getGiftName(issue.giftItemId) }}
              </td>
              <td class="py-3 px-4 font-mono font-bold text-amber-600 dark:text-amber-400">
                {{ issue.quantity }} unit(s)
              </td>
              <td class="py-3 px-4">
                <span class="px-2 py-0.5 rounded text-[10px] font-bold bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-300">
                  {{ issue.occasion || 'PROMOTION' }}
                </span>
              </td>
              <td class="py-3 px-4 text-gray-500 italic max-w-xs truncate">
                {{ issue.remarks || '-' }}
              </td>
              <td class="py-3 px-4 text-right">
                <button
                  @click="downloadReceiptPdf(issue.id)"
                  class="p-1.5 text-amber-600 hover:text-amber-700 hover:bg-amber-50 dark:hover:bg-amber-950/40 rounded transition"
                  title="Download Gift Issue Receipt PDF"
                >
                  <Download class="w-4 h-4" />
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Create Gift Item Modal -->
    <div
      v-if="showCreateModal"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <Gift class="w-5 h-5 text-amber-500" />
            Create Gift Catalog Item
          </h3>
          <button @click="showCreateModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitCreateGift" class="space-y-3">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Item Code *</label>
            <input
              v-model="createForm.itemCode"
              required
              type="text"
              placeholder="e.g. GIFT-SILVER-COIN"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono uppercase"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Gift Item Name *</label>
            <input
              v-model="createForm.name"
              required
              type="text"
              placeholder="e.g. 5g Pure Silver Laxmi Coin"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Description</label>
            <textarea
              v-model="createForm.description"
              rows="2"
              placeholder="Promotional gift details..."
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2"
            ></textarea>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Cost Price (₹)</label>
              <input
                v-model.number="createForm.costPrice"
                type="number"
                placeholder="0"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Initial Stock</label>
              <input
                v-model.number="createForm.initialStock"
                type="number"
                placeholder="50"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono"
              />
            </div>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showCreateModal = false"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="px-4 py-2 gold-gradient font-bold text-slate-950 rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 disabled:opacity-50"
            >
              {{ saving ? 'Saving...' : 'Create Gift Item' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Add Stock Modal -->
    <div
      v-if="addStockItem"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-sm w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white">
            Add Stock: {{ addStockItem.name }}
          </h3>
          <button @click="addStockItem = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitAddStock" class="space-y-3">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Quantity to Add *</label>
            <input
              v-model.number="stockQuantityToAdd"
              required
              min="1"
              type="number"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono font-bold"
            />
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="addStockItem = null"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="px-4 py-2 gold-gradient font-bold text-slate-950 rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 disabled:opacity-50"
            >
              Confirm Stock
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Issue Gift Modal -->
    <div
      v-if="showIssueModal"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <Sparkles class="w-5 h-5 text-amber-500" />
            Issue Gift to Customer
          </h3>
          <button @click="showIssueModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitIssueGift" class="space-y-3">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Select Gift Item *</label>
            <select
              v-model="issueForm.giftItemId"
              required
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            >
              <option v-for="g in giftItems" :key="g.id" :value="g.id">
                {{ g.name }} (In Stock: {{ g.stockQuantity }})
              </option>
            </select>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Customer Mobile</label>
              <input
                v-model="issueForm.customerPhone"
                type="text"
                placeholder="9880112233"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Quantity *</label>
              <input
                v-model.number="issueForm.quantity"
                required
                min="1"
                type="number"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono"
              />
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Occasion / Reason *</label>
            <select
              v-model="issueForm.occasion"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2"
            >
              <option value="SCHEME_ENROLMENT">Savings Scheme Enrolment Reward</option>
              <option value="DIWALI_BONANZA">Diwali Festive Promotion</option>
              <option value="AKSHAYA_TRITIYA">Akshaya Tritiya Bonus</option>
              <option value="LOYALTY_MILESTONE">Loyalty Milestone Privilege</option>
              <option value="ANNIVERSARY_GIFT">Customer Anniversary Gift</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Remarks</label>
            <input
              v-model="issueForm.remarks"
              type="text"
              placeholder="e.g. Free silver coin handed over at counter"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2"
            />
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showIssueModal = false"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="px-4 py-2 gold-gradient font-bold text-slate-950 rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 disabled:opacity-50"
            >
              {{ saving ? 'Issuing...' : 'Issue Gift & Generate Receipt' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'
import {
  Gift,
  Boxes,
  Award,
  RefreshCw,
  Plus,
  Sparkles,
  Download,
  X
} from 'lucide-vue-next'

const activeTab = ref('master')
const loading = ref(false)
const saving = ref(false)
const giftItems = ref([])
const giftIssues = ref([])

const showCreateModal = ref(false)
const showIssueModal = ref(false)
const addStockItem = ref(null)
const stockQuantityToAdd = ref(10)

const createForm = ref({
  itemCode: '',
  name: '',
  description: '',
  costPrice: 500,
  initialStock: 25
})

const issueForm = ref({
  giftItemId: null,
  customerPhone: '',
  quantity: 1,
  occasion: 'SCHEME_ENROLMENT',
  remarks: ''
})

const fetchData = async () => {
  loading.value = true
  try {
    const [itemsRes, issuesRes] = await Promise.all([
      axios.get('/api/v1/gifts/items'),
      axios.get('/api/v1/gifts/issues')
    ])
    if (itemsRes.data?.data) giftItems.value = itemsRes.data.data
    if (issuesRes.data?.data) giftIssues.value = issuesRes.data.data
  } catch (err) {
    console.error('Failed to load gifts data:', err)
  } finally {
    loading.value = false
  }
}

const totalInStockUnits = computed(() => {
  return giftItems.value.reduce((acc, i) => acc + (i.stockQuantity || 0), 0)
})

const getGiftName = (id) => {
  const found = giftItems.value.find(g => g.id === id)
  return found ? found.name : 'Promotional Gift'
}

const submitCreateGift = async () => {
  saving.value = true
  try {
    const payload = {
      itemCode: createForm.value.itemCode,
      name: createForm.value.name,
      description: createForm.value.description,
      costPricePaise: Math.round(createForm.value.costPrice * 100),
      stockQuantity: createForm.value.initialStock,
      minStockThreshold: 5
    }
    await axios.post('/api/v1/gifts/items', payload)
    showCreateModal.value = false
    await fetchData()
  } catch (err) {
    alert('Failed to create gift item: ' + (err.response?.data?.message || err.message))
  } finally {
    saving.value = false
  }
}

const openAddStockModal = (item) => {
  addStockItem.value = item
  stockQuantityToAdd.value = 10
}

const submitAddStock = async () => {
  saving.value = true
  try {
    await axios.post(`/api/v1/gifts/items/${addStockItem.value.id}/stock`, null, {
      params: { quantity: stockQuantityToAdd.value }
    })
    addStockItem.value = null
    await fetchData()
  } catch (err) {
    alert('Failed to add stock: ' + (err.response?.data?.message || err.message))
  } finally {
    saving.value = false
  }
}

const submitIssueGift = async () => {
  saving.value = true
  try {
    const payload = {
      giftItemId: issueForm.value.giftItemId,
      quantity: issueForm.value.quantity,
      occasion: issueForm.value.occasion,
      remarks: issueForm.value.remarks
    }
    const res = await axios.post('/api/v1/gifts/issue', payload)
    if (res.data?.data) {
      downloadReceiptPdf(res.data.data.id)
    }
    showIssueModal.value = false
    await fetchData()
  } catch (err) {
    alert('Failed to issue gift: ' + (err.response?.data?.message || err.message))
  } finally {
    saving.value = false
  }
}

const downloadReceiptPdf = (id) => {
  window.open(`/api/v1/gifts/issues/${id}/receipt-pdf`, '_blank')
}

const formatPaise = (paise) => {
  if (!paise) return '0'
  return (paise / 100).toLocaleString('en-IN')
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  })
}

onMounted(() => {
  fetchData()
})
</script>
