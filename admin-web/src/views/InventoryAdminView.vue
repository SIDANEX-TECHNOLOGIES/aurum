<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <ScanBarcode class="w-7 h-7 text-amber-500" />
          Physical Inventory & Tag Printing
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Hallmark Unique ID (HUID), barcode/RFID stock inwarding, counter locations & barbell tag printing.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="fetchItems"
          class="inline-flex items-center gap-2 px-3 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh
        </button>
        <button
          @click="showInwardModal = true"
          class="inline-flex items-center gap-2 px-3.5 py-2 gold-gradient text-slate-950 font-bold rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 transition"
        >
          <Plus class="w-4 h-4" />
          + Inward New Stock
        </button>
      </div>
    </div>

    <!-- Stats Overview Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">In-Stock Pieces</span>
          <div class="text-xl font-bold text-gray-900 dark:text-white mt-1">{{ inStockCount }}</div>
        </div>
        <div class="p-2.5 bg-amber-50 dark:bg-amber-500/10 rounded-lg text-amber-600 dark:text-amber-400">
          <Boxes class="w-5 h-5" />
        </div>
      </div>
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">Total Gold Stock</span>
          <div class="text-xl font-bold text-amber-600 dark:text-amber-400 mt-1 font-mono">{{ totalGoldWeight }} g</div>
        </div>
        <div class="p-2.5 bg-amber-50 dark:bg-amber-500/10 rounded-lg text-amber-600 dark:text-amber-400">
          <Coins class="w-5 h-5" />
        </div>
      </div>
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">Total Silver Stock</span>
          <div class="text-xl font-bold text-slate-600 dark:text-slate-300 mt-1 font-mono">{{ totalSilverWeight }} g</div>
        </div>
        <div class="p-2.5 bg-slate-100 dark:bg-slate-800 rounded-lg text-slate-600 dark:text-slate-300">
          <Coins class="w-5 h-5" />
        </div>
      </div>
      <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex items-center justify-between">
        <div>
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400">HUID Hallmarked</span>
          <div class="text-xl font-bold text-emerald-600 dark:text-emerald-400 mt-1">{{ hallmarkedCount }} Items</div>
        </div>
        <div class="p-2.5 bg-emerald-50 dark:bg-emerald-500/10 rounded-lg text-emerald-600 dark:text-emerald-400">
          <ShieldCheck class="w-5 h-5" />
        </div>
      </div>
    </div>

    <!-- Filter & Scan Toolbar -->
    <div class="bg-white dark:bg-slate-900 p-4 rounded-xl border border-gray-100 dark:border-slate-800 shadow-xs flex flex-col md:flex-row items-center justify-between gap-4">
      <div class="flex flex-wrap items-center gap-3 w-full md:w-auto">
        <!-- Quick Scan Input -->
        <div class="relative flex-1 md:w-64">
          <input
            v-model="scanQuery"
            @keyup.enter="handleScan"
            type="text"
            placeholder="Scan Tag No / HUID..."
            class="w-full pl-9 pr-3 py-2 text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 focus:outline-none focus:ring-1 focus:ring-amber-500"
          />
          <ScanLine class="w-4 h-4 text-gray-400 absolute left-2.5 top-2.5" />
        </div>
        <button
          @click="handleScan"
          class="px-3 py-2 bg-amber-500 text-slate-950 font-bold rounded-lg text-xs hover:bg-amber-400 transition"
        >
          Scan
        </button>

        <!-- Metal Filter -->
        <select
          v-model="selectedMetal"
          class="text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg px-3 py-2 text-gray-800 dark:text-slate-200 focus:outline-none focus:ring-1 focus:ring-amber-500"
        >
          <option value="">All Metals</option>
          <option value="GOLD">Gold</option>
          <option value="SILVER">Silver</option>
          <option value="PLATINUM">Platinum</option>
          <option value="DIAMOND">Diamond</option>
        </select>

        <!-- Status Filter -->
        <select
          v-model="selectedStatus"
          class="text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg px-3 py-2 text-gray-800 dark:text-slate-200 focus:outline-none focus:ring-1 focus:ring-amber-500"
        >
          <option value="">All Statuses</option>
          <option value="IN_STOCK">In Stock</option>
          <option value="RESERVED">Reserved</option>
          <option value="SOLD">Sold</option>
          <option value="MELTED">Melted / Scrap</option>
        </select>
      </div>

      <div class="text-xs text-gray-500 dark:text-slate-400">
        Showing <span class="font-bold text-gray-800 dark:text-slate-200">{{ filteredItems.length }}</span> tagged pieces
      </div>
    </div>

    <!-- Scanned Item Quick Banner -->
    <div
      v-if="scannedItem"
      class="bg-amber-50 dark:bg-amber-950/30 border border-amber-300 dark:border-amber-700/50 p-4 rounded-xl flex items-center justify-between"
    >
      <div class="flex items-center gap-3">
        <div class="p-2 bg-amber-500 text-slate-950 rounded-lg font-bold">
          <Tag class="w-5 h-5" />
        </div>
        <div>
          <div class="text-xs font-semibold text-amber-900 dark:text-amber-200">
            Scanned Item: <span class="font-mono text-sm font-bold">{{ scannedItem.tagNo }}</span> (HUID: {{ scannedItem.huid || 'None' }})
          </div>
          <div class="text-xs text-amber-700 dark:text-amber-400 mt-0.5">
            {{ scannedItem.metal }} {{ scannedItem.purity }} • Net: {{ scannedItem.netWeightGrams }}g • Location: {{ scannedItem.counterLocation || 'Counter A' }} • Status: {{ scannedItem.status }}
          </div>
        </div>
      </div>
      <div class="flex items-center gap-2">
        <button
          @click="printTagPdf(scannedItem.id)"
          class="px-3 py-1.5 bg-amber-600 hover:bg-amber-500 text-white rounded text-xs font-bold flex items-center gap-1.5"
        >
          <Printer class="w-3.5 h-3.5" />
          Print Barcode Tag
        </button>
        <button
          @click="scannedItem = null"
          class="px-2 py-1.5 text-xs text-gray-500 hover:text-gray-700"
        >
          Dismiss
        </button>
      </div>
    </div>

    <!-- Inventory Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Tag No / Barcode</th>
              <th class="py-3 px-4">Metal & Purity</th>
              <th class="py-3 px-4">HUID (Hallmark)</th>
              <th class="py-3 px-4">Gross / Net Wt</th>
              <th class="py-3 px-4">Making Charge</th>
              <th class="py-3 px-4">Location</th>
              <th class="py-3 px-4">Status</th>
              <th class="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="filteredItems.length === 0">
              <td colspan="8" class="text-center py-8 text-gray-400">
                No inventory items match the selected criteria.
              </td>
            </tr>
            <tr
              v-for="item in filteredItems"
              :key="item.id"
              class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
            >
              <td class="py-3 px-4">
                <div class="font-bold text-gray-900 dark:text-white font-mono">{{ item.tagNo }}</div>
                <div class="text-[10px] text-gray-400 font-mono">{{ item.barcode || 'NO-BARCODE' }}</div>
              </td>
              <td class="py-3 px-4">
                <div class="font-semibold text-gray-800 dark:text-slate-200">{{ item.metal }}</div>
                <div class="text-amber-600 dark:text-amber-400 font-medium text-[11px]">{{ item.purity }}</div>
              </td>
              <td class="py-3 px-4">
                <span
                  v-if="item.huid"
                  class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-mono font-bold bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800"
                >
                  <ShieldCheck class="w-3 h-3" />
                  {{ item.huid }}
                </span>
                <span v-else class="text-gray-400 text-[10px]">Uncertified</span>
              </td>
              <td class="py-3 px-4 font-mono">
                <div class="text-gray-900 dark:text-white font-semibold">{{ item.netWeightGrams }}g Net</div>
                <div class="text-[10px] text-gray-400">{{ item.grossWeightGrams }}g Gross</div>
              </td>
              <td class="py-3 px-4 font-mono text-gray-700 dark:text-slate-300">
                <div v-if="item.makingChargeType === 'PERCENTAGE'">
                  {{ (item.makingChargeValuePaise / 100).toFixed(1) }}%
                </div>
                <div v-else>
                  ₹{{ formatPaise(item.makingChargeValuePaise) }}/g
                </div>
              </td>
              <td class="py-3 px-4 text-gray-600 dark:text-slate-300">
                {{ item.counterLocation || 'Main Showroom' }}
              </td>
              <td class="py-3 px-4">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="{
                    'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300': item.status === 'IN_STOCK',
                    'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300': item.status === 'RESERVED',
                    'bg-blue-100 text-blue-800 dark:bg-blue-500/20 dark:text-blue-300': item.status === 'SOLD',
                    'bg-gray-100 text-gray-800 dark:bg-slate-700 dark:text-slate-300': item.status === 'MELTED'
                  }"
                >
                  {{ item.status }}
                </span>
              </td>
              <td class="py-3 px-4 text-right space-x-1">
                <button
                  @click="printTagPdf(item.id)"
                  class="p-1.5 text-amber-600 hover:text-amber-700 hover:bg-amber-50 dark:hover:bg-amber-950/40 rounded transition"
                  title="Print Tag Barcode PDF"
                >
                  <Printer class="w-4 h-4" />
                </button>
                <button
                  @click="viewMovements(item)"
                  class="p-1.5 text-gray-500 hover:text-gray-800 hover:bg-gray-100 dark:hover:bg-slate-800 rounded transition"
                  title="View Ledger Movements"
                >
                  <History class="w-4 h-4" />
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Stock Inwarding Modal -->
    <div
      v-if="showInwardModal"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-lg w-full p-6 shadow-xl space-y-4 my-8">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <Plus class="w-5 h-5 text-amber-500" />
            Inward New Physical Stock Item
          </h3>
          <button @click="showInwardModal = false" class="text-gray-400 hover:text-gray-600 dark:hover:text-slate-200">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitInward" class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Tag Number *</label>
              <input
                v-model="inwardForm.tagNo"
                required
                type="text"
                placeholder="e.g. TAG-GLD-1001"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">HUID (Hallmark 6-digit)</label>
              <input
                v-model="inwardForm.huid"
                type="text"
                maxlength="6"
                placeholder="e.g. AB1234"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono uppercase focus:ring-1 focus:ring-amber-500"
              />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Metal *</label>
              <select
                v-model="inwardForm.metal"
                required
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              >
                <option value="GOLD">Gold</option>
                <option value="SILVER">Silver</option>
                <option value="PLATINUM">Platinum</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Purity *</label>
              <input
                v-model="inwardForm.purity"
                required
                type="text"
                placeholder="e.g. 22K or 916"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              />
            </div>
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Gross Wt (g) *</label>
              <input
                v-model.number="inwardForm.grossWeightGrams"
                required
                step="0.001"
                type="number"
                placeholder="0.000"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Stone Wt (g)</label>
              <input
                v-model.number="inwardForm.stoneWeightGrams"
                step="0.001"
                type="number"
                placeholder="0.000"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Net Wt (g) *</label>
              <input
                v-model.number="inwardForm.netWeightGrams"
                required
                step="0.001"
                type="number"
                placeholder="0.000"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Making Charge Type</label>
              <select
                v-model="inwardForm.makingChargeType"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              >
                <option value="PER_GRAM">Per Gram (₹)</option>
                <option value="PERCENTAGE">Percentage (%)</option>
                <option value="FLAT">Flat Fee (₹)</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Charge Value (₹ or %)</label>
              <input
                v-model.number="inwardForm.makingChargeValue"
                type="number"
                step="0.1"
                placeholder="e.g. 550 or 12"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Counter Location</label>
              <input
                v-model="inwardForm.counterLocation"
                type="text"
                placeholder="e.g. Counter 1 - Bridal Display"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">RFID EPC / EPC Tag</label>
              <input
                v-model="inwardForm.rfidEpc"
                type="text"
                placeholder="Optional RFID Code"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white font-mono focus:ring-1 focus:ring-amber-500"
              />
            </div>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showInwardModal = false"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300 hover:bg-gray-50 dark:hover:bg-slate-800"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="px-4 py-2 gold-gradient font-bold text-slate-950 rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 disabled:opacity-50"
            >
              {{ saving ? 'Inwarding...' : 'Confirm Stock Inwarding' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Movement History Ledger Modal -->
    <div
      v-if="activeMovementItem"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-xl w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <History class="w-5 h-5 text-amber-500" />
              Stock Movements Audit Ledger
            </h3>
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-0.5">
              Tag: {{ activeMovementItem.tagNo }} • Rule 7 Append-Only Immutability
            </p>
          </div>
          <button @click="activeMovementItem = null" class="text-gray-400 hover:text-gray-600 dark:hover:text-slate-200">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3 max-h-80 overflow-y-auto">
          <div v-if="movements.length === 0" class="text-center py-6 text-gray-400 text-xs">
            No movement ledger entries found.
          </div>
          <div
            v-for="m in movements"
            :key="m.id"
            class="p-3 bg-gray-50 dark:bg-slate-800/50 rounded-xl border border-gray-100 dark:border-slate-800 space-y-1 text-xs"
          >
            <div class="flex items-center justify-between">
              <span class="font-bold text-gray-900 dark:text-white">{{ m.movementType }}</span>
              <span class="text-[10px] text-gray-400">{{ formatDate(m.createdAt) }}</span>
            </div>
            <div class="text-gray-600 dark:text-slate-300">
              Weight: <span class="font-mono font-medium">{{ m.netWeightGrams }}g</span> • Qty: {{ m.quantity }}
            </div>
            <div v-if="m.remarks" class="text-[11px] text-gray-500 dark:text-slate-400 italic">
              "{{ m.remarks }}"
            </div>
          </div>
        </div>

        <div class="pt-3 border-t border-gray-100 dark:border-slate-800 flex justify-end">
          <button
            @click="activeMovementItem = null"
            class="px-4 py-2 bg-gray-100 dark:bg-slate-800 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
          >
            Close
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
  ScanBarcode,
  Boxes,
  Coins,
  ShieldCheck,
  RefreshCw,
  Plus,
  ScanLine,
  Tag,
  Printer,
  History,
  X
} from 'lucide-vue-next'

const items = ref([])
const loading = ref(false)
const saving = ref(false)
const scanQuery = ref('')
const selectedMetal = ref('')
const selectedStatus = ref('')
const scannedItem = ref(null)
const showInwardModal = ref(false)
const activeMovementItem = ref(null)
const movements = ref([])

const inwardForm = ref({
  tagNo: '',
  huid: '',
  metal: 'GOLD',
  purity: '22K',
  grossWeightGrams: 0,
  stoneWeightGrams: 0,
  netWeightGrams: 0,
  makingChargeType: 'PER_GRAM',
  makingChargeValue: 550,
  counterLocation: 'Counter A - Bridal Section',
  rfidEpc: ''
})

const fetchItems = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/inventory/items')
    if (res.data?.data) {
      items.value = res.data.data
    }
  } catch (err) {
    console.error('Failed to fetch inventory:', err)
  } finally {
    loading.value = false
  }
}

const filteredItems = computed(() => {
  return items.value.filter(item => {
    const matchMetal = !selectedMetal.value || item.metal === selectedMetal.value
    const matchStatus = !selectedStatus.value || item.status === selectedStatus.value
    return matchMetal && matchStatus
  })
})

const inStockCount = computed(() => {
  return items.value.filter(i => i.status === 'IN_STOCK').length
})

const totalGoldWeight = computed(() => {
  return items.value
    .filter(i => i.metal === 'GOLD' && i.status === 'IN_STOCK')
    .reduce((acc, i) => acc + Number(i.netWeightGrams || 0), 0)
    .toFixed(3)
})

const totalSilverWeight = computed(() => {
  return items.value
    .filter(i => i.metal === 'SILVER' && i.status === 'IN_STOCK')
    .reduce((acc, i) => acc + Number(i.netWeightGrams || 0), 0)
    .toFixed(3)
})

const hallmarkedCount = computed(() => {
  return items.value.filter(i => !!i.huid).length
})

const handleScan = async () => {
  if (!scanQuery.value.trim()) return
  try {
    const res = await axios.get('/api/v1/inventory/scan', {
      params: { tagNo: scanQuery.value.trim() }
    })
    if (res.data?.data) {
      scannedItem.value = res.data.data
    } else {
      alert('No item found matching: ' + scanQuery.value)
    }
  } catch (err) {
    alert('Scan lookup failed or item not found.')
  }
}

const printTagPdf = (id) => {
  window.open(`/api/v1/inventory/items/${id}/tag-pdf`, '_blank')
}

const viewMovements = async (item) => {
  activeMovementItem.value = item
  try {
    const res = await axios.get(`/api/v1/inventory/items/${item.id}/movements`)
    if (res.data?.data) {
      movements.value = res.data.data
    }
  } catch (err) {
    console.error('Failed to fetch movements:', err)
  }
}

const submitInward = async () => {
  saving.value = true
  try {
    const payload = {
      tagNo: inwardForm.value.tagNo,
      huid: inwardForm.value.huid || null,
      metal: inwardForm.value.metal,
      purity: inwardForm.value.purity,
      grossWeightGrams: inwardForm.value.grossWeightGrams,
      stoneWeightGrams: inwardForm.value.stoneWeightGrams || 0,
      netWeightGrams: inwardForm.value.netWeightGrams,
      makingChargeType: inwardForm.value.makingChargeType,
      makingChargeValuePaise: Math.round(inwardForm.value.makingChargeValue * 100),
      counterLocation: inwardForm.value.counterLocation,
      rfidEpc: inwardForm.value.rfidEpc || null,
      remarks: 'Inwarded via Admin Portal'
    }
    await axios.post('/api/v1/inventory/items', payload)
    showInwardModal.value = false
    await fetchItems()
  } catch (err) {
    alert('Failed to inward stock: ' + (err.response?.data?.message || err.message))
  } finally {
    saving.value = false
  }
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
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  fetchItems()
})
</script>
