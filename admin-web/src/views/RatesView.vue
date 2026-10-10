<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <TrendingUp class="w-7 h-7 text-amber-500" />
          Today's Bullion Rates & Live Ticker
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Real-time 24K/22K/18K gold and 999 silver pricing, SSE feed broadcast, and audit history
        </p>
      </div>
      <div class="flex items-center gap-3">
        <div class="flex items-center gap-2 px-3 py-1.5 rounded-xl bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-800 text-xs font-semibold text-emerald-700 dark:text-emerald-400">
          <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
          <span>SSE LIVE TICKER</span>
        </div>
        <button
          @click="openUpdateModal"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-sm transition-all shadow-md shadow-amber-500/20 active:scale-95"
        >
          <Plus class="w-4 h-4" />
          <span>Update Today's Rates</span>
        </button>
      </div>
    </div>

    <!-- Live Rates Cards Grid -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
      <div
        v-for="r in currentRates"
        :key="r.metal + r.purity"
        class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm hover:border-amber-400/50 transition-all flex flex-col justify-between"
      >
        <div>
          <div class="flex items-center justify-between mb-2">
            <span class="text-xs font-bold uppercase tracking-wider text-amber-600 dark:text-amber-400">
              {{ r.metal }} {{ r.purity }}
            </span>
            <span class="text-[10px] bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-400 px-2 py-0.5 rounded-full font-medium">
              {{ r.source }}
            </span>
          </div>
          <div class="space-y-1">
            <div class="flex items-baseline justify-between">
              <span class="text-xs text-gray-400">Sell (To Customer)</span>
              <span class="text-lg font-black text-gray-900 dark:text-white">
                {{ formatInr(r.sellRatePaise) }}<span class="text-xs font-normal text-gray-400">/g</span>
              </span>
            </div>
            <div class="flex items-baseline justify-between">
              <span class="text-xs text-gray-400">Buy (From Customer)</span>
              <span class="text-sm font-semibold text-emerald-600 dark:text-emerald-400">
                {{ formatInr(r.buyRatePaise) }}<span class="text-xs font-normal text-gray-400">/g</span>
              </span>
            </div>
          </div>
        </div>
        <div class="mt-3 pt-3 border-t border-gray-100 dark:border-slate-800 flex items-center justify-between text-[10px] text-gray-400">
          <span>Spread: ₹{{ ((r.sellRatePaise - r.buyRatePaise) / 100).toFixed(0) }}/g</span>
          <span>{{ formatTime(r.effectiveAt) }}</span>
        </div>
      </div>
    </div>

    <!-- Controls & Chart Section -->
    <div class="bg-white dark:bg-slate-900 p-6 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm space-y-4">
      <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-gray-100 dark:border-slate-800">
        <div>
          <h2 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <Activity class="w-5 h-5 text-amber-500" />
            Rate Trend & Interactive Analysis
          </h2>
          <p class="text-xs text-gray-500 dark:text-slate-400">
            Historical price trajectory anchored to store rate book
          </p>
        </div>
        <div class="flex items-center gap-2">
          <!-- Metal Selector -->
          <select
            v-model="selectedMetal"
            @change="fetchHistory"
            class="bg-gray-100 dark:bg-slate-800 text-xs rounded-xl px-3 py-2 border-none font-semibold text-gray-800 dark:text-slate-200 focus:ring-2 focus:ring-amber-500"
          >
            <option value="GOLD_24K">Gold 24 Karat</option>
            <option value="GOLD_22K">Gold 22 Karat</option>
            <option value="GOLD_18K">Gold 18 Karat</option>
            <option value="SILVER_999">Silver 999 Fine</option>
          </select>

          <!-- Period Buttons -->
          <div class="flex bg-gray-100 dark:bg-slate-800 rounded-xl p-1 gap-1 text-xs font-semibold">
            <button
              v-for="p in ['1D', '1W', '1M', '1Y']"
              :key="p"
              @click="setPeriod(p)"
              class="px-2.5 py-1 rounded-lg transition-colors"
              :class="selectedPeriod === p ? 'bg-amber-500 text-slate-950 font-bold shadow-sm' : 'text-gray-500 hover:text-gray-800 dark:hover:text-slate-200'"
            >
              {{ p }}
            </button>
          </div>

          <!-- Undo Button -->
          <button
            @click="undoLastRate"
            class="px-3 py-2 rounded-xl border border-rose-200 dark:border-rose-900/50 bg-rose-50/50 dark:bg-rose-950/20 text-rose-600 dark:text-rose-400 font-semibold text-xs hover:bg-rose-100 transition-colors flex items-center gap-1.5"
            title="Revert last saved rate with audit logging"
          >
            <RotateCcw class="w-3.5 h-3.5" />
            <span>Undo Last</span>
          </button>
        </div>
      </div>

      <!-- Historical Points Table -->
      <div class="overflow-x-auto">
        <table class="w-full text-left text-xs">
          <thead>
            <tr class="border-b border-gray-100 dark:border-slate-800 text-gray-400 uppercase tracking-wider">
              <th class="py-2.5 font-semibold">Effective Timestamp</th>
              <th class="py-2.5 font-semibold">Sell Rate (paise/g)</th>
              <th class="py-2.5 font-semibold">Sell Rate (₹/g)</th>
              <th class="py-2.5 font-semibold">Buy Rate (₹/g)</th>
              <th class="py-2.5 font-semibold">22K / 24K Ratio</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-for="(pt, idx) in historyPoints" :key="idx" class="hover:bg-gray-50 dark:hover:bg-slate-800/40">
              <td class="py-2.5 text-gray-700 dark:text-slate-300">{{ formatFullDate(pt.timestamp) }}</td>
              <td class="py-2.5 font-mono text-gray-500">{{ pt.sellRatePaise }}</td>
              <td class="py-2.5 font-bold text-gray-900 dark:text-white">{{ formatInr(pt.sellRatePaise) }}</td>
              <td class="py-2.5 font-semibold text-emerald-600 dark:text-emerald-400">{{ formatInr(pt.buyRatePaise) }}</td>
              <td class="py-2.5 text-gray-400">91.6% Pure Hallmark</td>
            </tr>
            <tr v-if="historyPoints.length === 0">
              <td colspan="5" class="py-6 text-center text-gray-400">No historical ticks recorded for this timeframe</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Update Rates Modal -->
    <div
      v-if="showUpdateModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 max-w-xl w-full shadow-2xl space-y-6">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <div>
            <h3 class="text-lg font-bold text-gray-900 dark:text-white">Publish Today's Rates</h3>
            <p class="text-xs text-gray-500">Updates live customer app tickers, chit calculations and Digi Gold quotes</p>
          </div>
          <button @click="showUpdateModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-4">
          <!-- Gold 24K -->
          <div class="grid grid-cols-2 gap-3 p-3 bg-amber-50/50 dark:bg-amber-500/5 rounded-2xl border border-amber-200/50 dark:border-amber-500/10">
            <div class="col-span-2 text-xs font-bold text-amber-700 dark:text-amber-400">Gold 24K (999 Purity)</div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Sell Rate (₹/g)</label>
              <input v-model.number="form.gold24kSell" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Buy Rate (₹/g)</label>
              <input v-model.number="form.gold24kBuy" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
          </div>

          <!-- Gold 22K -->
          <div class="grid grid-cols-2 gap-3 p-3 bg-amber-50/50 dark:bg-amber-500/5 rounded-2xl border border-amber-200/50 dark:border-amber-500/10">
            <div class="col-span-2 text-xs font-bold text-amber-700 dark:text-amber-400">Gold 22K (916 Hallmark)</div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Sell Rate (₹/g)</label>
              <input v-model.number="form.gold22kSell" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Buy Rate (₹/g)</label>
              <input v-model.number="form.gold22kBuy" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
          </div>

          <!-- Gold 18K -->
          <div class="grid grid-cols-2 gap-3 p-3 bg-amber-50/50 dark:bg-amber-500/5 rounded-2xl border border-amber-200/50 dark:border-amber-500/10">
            <div class="col-span-2 text-xs font-bold text-amber-700 dark:text-amber-400">Gold 18K (750 Purity)</div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Sell Rate (₹/g)</label>
              <input v-model.number="form.gold18kSell" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Buy Rate (₹/g)</label>
              <input v-model.number="form.gold18kBuy" type="number" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
          </div>

          <!-- Silver 999 -->
          <div class="grid grid-cols-2 gap-3 p-3 bg-slate-50 dark:bg-slate-800/40 rounded-2xl border border-gray-200 dark:border-slate-700">
            <div class="col-span-2 text-xs font-bold text-gray-700 dark:text-slate-300">Silver 999 Fine</div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Sell Rate (₹/g)</label>
              <input v-model.number="form.silver999Sell" type="number" step="0.1" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
            <div>
              <label class="text-[10px] text-gray-400 block mb-1">Buy Rate (₹/g)</label>
              <input v-model.number="form.silver999Buy" type="number" step="0.1" class="w-full text-xs font-bold rounded-xl border border-gray-200 dark:border-slate-700 p-2 bg-white dark:bg-slate-800" />
            </div>
          </div>
        </div>

        <div class="flex items-center justify-end gap-3 pt-4 border-t border-gray-100 dark:border-slate-800">
          <button
            @click="showUpdateModal = false"
            class="px-4 py-2 rounded-xl text-xs font-semibold text-gray-600 hover:bg-gray-100 dark:hover:bg-slate-800"
          >
            Cancel
          </button>
          <button
            @click="submitRates"
            :disabled="savingRates"
            class="px-5 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md transition-all flex items-center gap-1.5"
          >
            <Loader2 v-if="savingRates" class="w-3.5 h-3.5 animate-spin" />
            <span>Publish & Broadcast Rates</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import axios from 'axios'
import {
  TrendingUp,
  Activity,
  Plus,
  RotateCcw,
  X,
  Loader2
} from 'lucide-vue-next'

const currentRates = ref([])
const historyPoints = ref([])
const selectedMetal = ref('GOLD_22K')
const selectedPeriod = ref('1W')
const showUpdateModal = ref(false)
const savingRates = ref(false)

const form = ref({
  gold24kSell: 7450,
  gold24kBuy: 7250,
  gold22kSell: 6850,
  gold22kBuy: 6650,
  gold18kSell: 5600,
  gold18kBuy: 5400,
  silver999Sell: 94.5,
  silver999Buy: 90.0
})

let eventSource = null

const fetchCurrentRates = async () => {
  try {
    const res = await axios.get('/api/v1/public/rates/latest')
    currentRates.value = res.data.data || []
    populateFormDefaults()
  } catch (e) {
    console.error('Failed to fetch rates', e)
  }
}

const populateFormDefaults = () => {
  currentRates.value.forEach(r => {
    if (r.metal === 'GOLD' && r.purity === '24K') {
      form.value.gold24kSell = r.sellRatePaise / 100
      form.value.gold24kBuy = r.buyRatePaise / 100
    } else if (r.metal === 'GOLD' && r.purity === '22K') {
      form.value.gold22kSell = r.sellRatePaise / 100
      form.value.gold22kBuy = r.buyRatePaise / 100
    } else if (r.metal === 'GOLD' && r.purity === '18K') {
      form.value.gold18kSell = r.sellRatePaise / 100
      form.value.gold18kBuy = r.buyRatePaise / 100
    } else if (r.metal === 'SILVER' && r.purity === '999') {
      form.value.silver999Sell = r.sellRatePaise / 100
      form.value.silver999Buy = r.buyRatePaise / 100
    }
  })
}

const fetchHistory = async () => {
  try {
    const [metal, purity] = selectedMetal.value.split('_')
    const res = await axios.get('/api/v1/public/rates/history', {
      params: {
        metal,
        purity,
        period: selectedPeriod.value
      }
    })
    historyPoints.value = res.data.data?.history || []
  } catch (e) {
    console.error('Failed to load rate history', e)
  }
}

const setPeriod = (p) => {
  selectedPeriod.value = p
  fetchHistory()
}

const openUpdateModal = () => {
  populateFormDefaults()
  showUpdateModal.value = true
}

const submitRates = async () => {
  savingRates.value = true
  try {
    const payload = {
      rates: [
        {
          metal: 'GOLD',
          purity: '24K',
          sellRatePaise: Math.round(form.value.gold24kSell * 100),
          buyRatePaise: Math.round(form.value.gold24kBuy * 100)
        },
        {
          metal: 'GOLD',
          purity: '22K',
          sellRatePaise: Math.round(form.value.gold22kSell * 100),
          buyRatePaise: Math.round(form.value.gold22kBuy * 100)
        },
        {
          metal: 'GOLD',
          purity: '18K',
          sellRatePaise: Math.round(form.value.gold18kSell * 100),
          buyRatePaise: Math.round(form.value.gold18kBuy * 100)
        },
        {
          metal: 'SILVER',
          purity: '999',
          sellRatePaise: Math.round(form.value.silver999Sell * 100),
          buyRatePaise: Math.round(form.value.silver999Buy * 100)
        }
      ]
    }
    await axios.post('/api/v1/rates', payload)
    showUpdateModal.value = false
    await fetchCurrentRates()
    await fetchHistory()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to update rates')
  } finally {
    savingRates.value = false
  }
}

const undoLastRate = async () => {
  if (!confirm('Revert the last rate change?')) return
  try {
    await axios.post('/api/v1/rates/undo')
    await fetchCurrentRates()
    await fetchHistory()
  } catch (e) {
    alert(e.response?.data?.message || 'Failed to undo rate change')
  }
}

const setupSse = () => {
  try {
    eventSource = new EventSource('/api/v1/rates/live/sse')
    eventSource.addEventListener('rate-update', (event) => {
      try {
        const data = JSON.parse(event.data)
        if (Array.isArray(data)) {
          currentRates.value = data
        }
      } catch (err) {
        console.error('SSE JSON error', err)
      }
    })
  } catch (e) {
    console.log('SSE not supported or disabled')
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 1 }).format(rupees)
}

const formatTime = (iso) => {
  if (!iso) return 'Just now'
  return new Date(iso).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
}

const formatFullDate = (iso) => {
  if (!iso) return '—'
  return new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  fetchCurrentRates()
  fetchHistory()
  setupSse()
})

onUnmounted(() => {
  if (eventSource) {
    eventSource.close()
  }
})
</script>
