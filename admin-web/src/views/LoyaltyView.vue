<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Award class="w-7 h-7 text-amber-500" />
          Loyalty & Rewards Engine
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Configure tiers, reward vouchers, gamified scratch cards & track multi-level customer referrals.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="showNewTierModal = true"
          class="inline-flex items-center gap-2 px-4 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-sm font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <Plus class="w-4 h-4 text-amber-500" />
          + New Tier
        </button>
        <button
          @click="showNewRewardModal = true"
          class="inline-flex items-center gap-2 px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-lg text-sm font-medium shadow-sm transition"
        >
          <Gift class="w-4 h-4" />
          + New Reward Item
        </button>
      </div>
    </div>

    <!-- KPI Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Active Tiers</span>
          <div class="p-2 bg-amber-50 dark:bg-amber-500/10 rounded-lg text-amber-600 dark:text-amber-400">
            <Crown class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">{{ tiers.length }}</p>
        <span class="text-xs text-emerald-600 dark:text-emerald-400 flex items-center gap-1 mt-1 font-medium">
          Multipliers up to {{ maxMultiplier }}x
        </span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Catalog Rewards</span>
          <div class="p-2 bg-purple-50 dark:bg-purple-500/10 rounded-lg text-purple-600 dark:text-purple-400">
            <Gift class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">{{ catalog.length }}</p>
        <span class="text-xs text-gray-500 dark:text-slate-400 mt-1">Available for point redemption</span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">POS Voucher Scanner</span>
          <div class="p-2 bg-emerald-50 dark:bg-emerald-500/10 rounded-lg text-emerald-600 dark:text-emerald-400">
            <CheckCircle2 class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">Counter POS</p>
        <span class="text-xs text-emerald-600 dark:text-emerald-400 mt-1 font-medium">Instant voucher consumption</span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Referral Bonus</span>
          <div class="p-2 bg-blue-50 dark:bg-blue-500/10 rounded-lg text-blue-600 dark:text-blue-400">
            <Users class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">250 Pts</p>
        <span class="text-xs text-blue-600 dark:text-blue-400 mt-1 font-medium">Per qualified friend deposit</span>
      </div>
    </div>

    <!-- Navigation Tabs -->
    <div class="border-b border-gray-200 dark:border-slate-800 flex gap-6">
      <button
        @click="activeTab = 'tiers'"
        class="pb-3 text-sm font-semibold transition border-b-2 flex items-center gap-2"
        :class="activeTab === 'tiers' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <Crown class="w-4 h-4" />
        Loyalty Tiers ({{ tiers.length }})
      </button>

      <button
        @click="activeTab = 'catalog'"
        class="pb-3 text-sm font-semibold transition border-b-2 flex items-center gap-2"
        :class="activeTab === 'catalog' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <Gift class="w-4 h-4" />
        Reward Catalog ({{ catalog.length }})
      </button>

      <button
        @click="activeTab = 'pos_redemption'"
        class="pb-3 text-sm font-semibold transition border-b-2 flex items-center gap-2"
        :class="activeTab === 'pos_redemption' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <QrCode class="w-4 h-4" />
        Counter POS Voucher Consumer
      </button>

      <button
        @click="activeTab = 'adjust'"
        class="pb-3 text-sm font-semibold transition border-b-2 flex items-center gap-2"
        :class="activeTab === 'adjust' ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <Sliders class="w-4 h-4" />
        Manual Points Adjustment
      </button>
    </div>

    <!-- Tab 1: Loyalty Tiers -->
    <div v-if="activeTab === 'tiers'" class="space-y-4">
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <div
          v-for="tier in tiers"
          :key="tier.id"
          class="p-5 bg-white dark:bg-slate-900 border border-gray-200/70 dark:border-slate-800 rounded-xl relative overflow-hidden shadow-xs"
        >
          <div class="absolute top-0 right-0 w-24 h-24 -mr-6 -mt-6 rounded-full opacity-10" :style="{ backgroundColor: tier.badgeColor }"></div>
          
          <div class="flex items-center justify-between mb-3">
            <span
              class="px-2.5 py-1 text-xs font-bold rounded-md uppercase tracking-wider text-white"
              :style="{ backgroundColor: tier.badgeColor }"
            >
              {{ tier.tierCode }}
            </span>
            <span class="text-xs font-bold text-gray-500 dark:text-slate-400">
              {{ tier.pointsMultiplier }}x Multiplier
            </span>
          </div>

          <h3 class="text-lg font-bold text-gray-900 dark:text-white">{{ tier.tierName }}</h3>
          <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
            Min Points: <strong class="text-gray-800 dark:text-slate-200">{{ tier.minPointsRequired.toLocaleString() }} pts</strong>
          </p>

          <div class="mt-3 pt-3 border-t border-gray-100 dark:border-slate-800 text-xs text-gray-600 dark:text-slate-300">
            <p class="font-medium text-gray-400 uppercase tracking-wider text-[10px] mb-1">Perks & Privileges:</p>
            <p>{{ tier.perksDescription || 'Standard member benefits' }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- Tab 2: Reward Catalog -->
    <div v-if="activeTab === 'catalog'" class="space-y-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200/70 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
        <table class="w-full text-left border-collapse text-sm">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-xs text-gray-500 dark:text-slate-400 uppercase">
              <th class="p-3">Reward Code</th>
              <th class="p-3">Title & Details</th>
              <th class="p-3">Category</th>
              <th class="p-3 text-right">Points Cost</th>
              <th class="p-3 text-right">Value (₹)</th>
              <th class="p-3 text-center">Stock</th>
              <th class="p-3 text-center">Status</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800 text-gray-700 dark:text-slate-300">
            <tr v-for="item in catalog" :key="item.id" class="hover:bg-gray-50 dark:hover:bg-slate-800/40">
              <td class="p-3 font-mono text-xs font-semibold text-amber-600 dark:text-amber-400">
                {{ item.rewardCode }}
              </td>
              <td class="p-3">
                <div class="font-bold text-gray-900 dark:text-white">{{ item.title }}</div>
                <div class="text-xs text-gray-500 dark:text-slate-400">{{ item.description }}</div>
              </td>
              <td class="p-3">
                <span class="px-2 py-0.5 text-xs rounded-md font-medium bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300">
                  {{ item.category }}
                </span>
              </td>
              <td class="p-3 text-right font-bold text-gray-900 dark:text-white">
                {{ item.pointsCost }} pts
              </td>
              <td class="p-3 text-right font-semibold text-emerald-600 dark:text-emerald-400">
                ₹{{ (item.rewardValuePaise / 100).toLocaleString('en-IN') }}
              </td>
              <td class="p-3 text-center text-xs">
                <span v-if="item.stockQuantity === -1" class="text-blue-500 font-medium">Digital (Unlimited)</span>
                <span v-else class="font-semibold">{{ item.stockQuantity }} units</span>
              </td>
              <td class="p-3 text-center">
                <span class="px-2 py-0.5 text-xs rounded-full bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-400 font-medium">
                  Active
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Tab 3: Counter POS Voucher Redemption -->
    <div v-if="activeTab === 'pos_redemption'" class="max-w-2xl mx-auto space-y-4">
      <div class="p-6 bg-white dark:bg-slate-900 border border-gray-200/70 dark:border-slate-800 rounded-xl shadow-xs">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <QrCode class="w-5 h-5 text-amber-500" />
          Counter Voucher Consumer
        </h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
          Scan customer's app voucher QR or manually type voucher code to consume and apply discount to bill.
        </p>

        <form @submit.prevent="handleConsumeVoucher" class="mt-4 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Voucher Code *
            </label>
            <input
              v-model="posVoucherCode"
              placeholder="e.g. REW-1234-5678"
              required
              class="w-full text-base font-mono uppercase bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2.5 focus:ring-1 focus:ring-amber-500"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Jewellery Bill / Invoice Reference *
            </label>
            <input
              v-model="posBillRef"
              placeholder="e.g. BILL-2026-10492"
              required
              class="w-full text-sm bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2.5 focus:ring-1 focus:ring-amber-500"
            />
          </div>

          <div v-if="consumeFeedback" class="p-3 rounded-lg text-sm" :class="consumeFeedback.isError ? 'bg-red-50 text-red-700 dark:bg-red-500/10 dark:text-red-400' : 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-400'">
            {{ consumeFeedback.message }}
          </div>

          <button
            type="submit"
            :disabled="isConsuming"
            class="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-sm font-semibold transition flex items-center justify-center gap-2"
          >
            <CheckCircle2 class="w-4 h-4" />
            {{ isConsuming ? 'Validating Voucher...' : 'Consume & Apply Voucher' }}
          </button>
        </form>
      </div>
    </div>

    <!-- Tab 4: Manual Staff Points Adjustment -->
    <div v-if="activeTab === 'adjust'" class="max-w-2xl mx-auto space-y-4">
      <div class="p-6 bg-white dark:bg-slate-900 border border-gray-200/70 dark:border-slate-800 rounded-xl shadow-xs">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Sliders class="w-5 h-5 text-amber-500" />
          Staff Points Adjustment & Audit
        </h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
          Award courtesy loyalty points or adjust customer balances with mandatory audit justification.
        </p>

        <form @submit.prevent="handleAdjustPoints" class="mt-4 space-y-4">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Customer ID (UUID) *
            </label>
            <input
              v-model="adjustCustomerId"
              placeholder="e.g. 8a09b21a-45c2-..."
              required
              class="w-full text-xs font-mono bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2.5 focus:ring-1 focus:ring-amber-500"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Points to Adjust *
            </label>
            <input
              v-model.number="adjustPointsAmount"
              type="number"
              placeholder="e.g. 100"
              required
              class="w-full text-sm bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2.5 focus:ring-1 focus:ring-amber-500"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Reason & Audit Description *
            </label>
            <textarea
              v-model="adjustDescription"
              placeholder="e.g. Courtesy points awarded for anniversary store visit"
              rows="2"
              required
              class="w-full text-sm bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2.5 focus:ring-1 focus:ring-amber-500"
            ></textarea>
          </div>

          <div v-if="adjustFeedback" class="p-3 rounded-lg text-sm" :class="adjustFeedback.isError ? 'bg-red-50 text-red-700 dark:bg-red-500/10 dark:text-red-400' : 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-400'">
            {{ adjustFeedback.message }}
          </div>

          <button
            type="submit"
            class="w-full py-2.5 bg-amber-600 hover:bg-amber-700 text-white rounded-lg text-sm font-semibold transition"
          >
            Confirm Audit Points Adjustment
          </button>
        </form>
      </div>
    </div>

    <!-- Modal: New Tier -->
    <div v-if="showNewTierModal" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-lg w-full p-6 shadow-xl">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">Create Loyalty Tier</h3>
        <form @submit.prevent="handleCreateTier" class="mt-4 space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Tier Code *</label>
              <input v-model="tierForm.tierCode" placeholder="DIAMOND" required class="w-full text-xs font-mono uppercase p-2 border rounded-lg dark:bg-slate-800" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Tier Name *</label>
              <input v-model="tierForm.tierName" placeholder="Diamond Sovereign" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Min Points *</label>
              <input v-model.number="tierForm.minPointsRequired" type="number" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Multiplier *</label>
              <input v-model.number="tierForm.pointsMultiplier" type="number" step="0.05" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
            </div>
          </div>
          <div>
            <label class="block text-xs font-semibold mb-1">Perks Description</label>
            <textarea v-model="tierForm.perksDescription" rows="2" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800"></textarea>
          </div>
          <div class="flex justify-end gap-3 pt-3">
            <button type="button" @click="showNewTierModal = false" class="px-4 py-2 text-xs border rounded-lg">Cancel</button>
            <button type="submit" class="px-4 py-2 text-xs bg-amber-600 text-white font-semibold rounded-lg">Save Tier</button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal: New Reward -->
    <div v-if="showNewRewardModal" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-lg w-full p-6 shadow-xl">
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">Create Reward Catalog Item</h3>
        <form @submit.prevent="handleCreateReward" class="mt-4 space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Reward Code *</label>
              <input v-model="rewardForm.rewardCode" placeholder="REW-GOLD-COIN" required class="w-full text-xs font-mono uppercase p-2 border rounded-lg dark:bg-slate-800" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Category *</label>
              <select v-model="rewardForm.category" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800">
                <option value="VOUCHER">VOUCHER</option>
                <option value="GIFT_ITEM">GIFT_ITEM</option>
                <option value="MAKING_CHARGE_OFF">MAKING_CHARGE_OFF</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block text-xs font-semibold mb-1">Title *</label>
            <input v-model="rewardForm.title" placeholder="₹1000 Diamond Voucher" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Points Cost *</label>
              <input v-model.number="rewardForm.pointsCost" type="number" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Value (₹) *</label>
              <input v-model.number="rewardForm.valueRupees" type="number" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800" />
            </div>
          </div>
          <div class="flex justify-end gap-3 pt-3">
            <button type="button" @click="showNewRewardModal = false" class="px-4 py-2 text-xs border rounded-lg">Cancel</button>
            <button type="submit" class="px-4 py-2 text-xs bg-amber-600 text-white font-semibold rounded-lg">Save Reward</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  Award,
  Crown,
  Gift,
  QrCode,
  CheckCircle2,
  Users,
  Plus,
  Sliders
} from 'lucide-vue-next'

const activeTab = ref('tiers')
const showNewTierModal = ref(false)
const showNewRewardModal = ref(false)

const tiers = ref([])
const catalog = ref([])

const posVoucherCode = ref('')
const posBillRef = ref('')
const isConsuming = ref(false)
const consumeFeedback = ref(null)

const adjustCustomerId = ref('')
const adjustPointsAmount = ref(100)
const adjustDescription = ref('')
const adjustFeedback = ref(null)

const tierForm = ref({
  tierCode: '',
  tierName: '',
  minPointsRequired: 10000,
  pointsMultiplier: 1.75,
  perksDescription: '',
  badgeColor: '#4169E1'
})

const rewardForm = ref({
  rewardCode: '',
  title: '',
  category: 'VOUCHER',
  pointsCost: 1000,
  valueRupees: 500
})

const maxMultiplier = computed(() => {
  if (tiers.value.length === 0) return 1
  return Math.max(...tiers.value.map(t => t.pointsMultiplier || 1))
})

const fetchTiers = async () => {
  try {
    const res = await fetch('/api/v1/loyalty/tiers')
    if (res.ok) tiers.value = await res.json()
  } catch (e) {
    console.error('Error fetching tiers', e)
  }
}

const fetchCatalog = async () => {
  try {
    const res = await fetch('/api/v1/loyalty/catalog')
    if (res.ok) catalog.value = await res.json()
  } catch (e) {
    console.error('Error fetching catalog', e)
  }
}

const handleConsumeVoucher = async () => {
  if (!posVoucherCode.value || !posBillRef.value) return
  isConsuming.value = true
  consumeFeedback.value = null
  try {
    const res = await fetch('/api/v1/loyalty/vouchers/consume', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        voucherCode: posVoucherCode.value.trim(),
        billReference: posBillRef.value.trim()
      })
    })
    const data = await res.json()
    if (res.ok) {
      consumeFeedback.value = {
        isError: false,
        message: `Success! Voucher ${data.voucherCode} consumed. ₹${(data.discountAmountPaise / 100).toLocaleString('en-IN')} discount applied to ${data.redeemedBillRef}.`
      }
      posVoucherCode.value = ''
      posBillRef.value = ''
    } else {
      consumeFeedback.value = {
        isError: true,
        message: data.detail || data.message || 'Failed to consume voucher'
      }
    }
  } catch (e) {
    consumeFeedback.value = { isError: true, message: 'Network error communicating with server' }
  } finally {
    isConsuming.value = false
  }
}

const handleAdjustPoints = async () => {
  adjustFeedback.value = null
  try {
    const res = await fetch('/api/v1/loyalty/points/adjust', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        customerId: adjustCustomerId.value.trim(),
        points: adjustPointsAmount.value,
        description: adjustDescription.value.trim()
      })
    })
    const data = await res.json()
    if (res.ok) {
      adjustFeedback.value = {
        isError: false,
        message: `Success! Awarded ${data.points} points. Updated customer balance: ${data.balanceAfter} pts.`
      }
      adjustDescription.value = ''
    } else {
      adjustFeedback.value = { isError: true, message: data.detail || 'Failed to adjust points' }
    }
  } catch (e) {
    adjustFeedback.value = { isError: true, message: 'Network error adjusting points' }
  }
}

const handleCreateTier = async () => {
  try {
    const res = await fetch('/api/v1/loyalty/tiers', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(tierForm.value)
    })
    if (res.ok) {
      showNewTierModal.value = false
      await fetchTiers()
    }
  } catch (e) {
    console.error('Error creating tier', e)
  }
}

const handleCreateReward = async () => {
  try {
    const res = await fetch('/api/v1/loyalty/catalog', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        ...rewardForm.value,
        rewardValuePaise: (rewardForm.value.valueRupees || 0) * 100
      })
    })
    if (res.ok) {
      showNewRewardModal.value = false
      await fetchCatalog()
    }
  } catch (e) {
    console.error('Error creating reward', e)
  }
}

onMounted(() => {
  fetchTiers()
  fetchCatalog()
})
</script>
