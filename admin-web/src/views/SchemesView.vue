<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <Layers class="w-7 h-7 text-amber-500" />
          {{ $t('nav.schemes') }}
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Configure gold savings schemes, weight accumulation chit plans, and maturity bonuses
        </p>
      </div>
      <div class="flex items-center gap-3">
        <router-link
          to="/enrolments"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-900 hover:bg-gray-50 dark:hover:bg-slate-800 text-gray-700 dark:text-slate-200 font-semibold text-sm transition-colors shadow-sm"
        >
          <BookOpen class="w-4 h-4 text-amber-500" />
          <span>View Enrolments</span>
        </router-link>
        <button
          @click="openCreateModal"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-sm transition-all shadow-md shadow-amber-500/20 active:scale-95"
        >
          <span>+ Add Scheme Plan</span>
        </button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="text-center py-20">
      <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
      <span class="text-gray-400 text-sm">Loading scheme plans...</span>
    </div>

    <!-- Scheme Cards Grid -->
    <div v-else-if="plans.length > 0" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
      <div
        v-for="plan in plans"
        :key="plan.id"
        class="bg-white dark:bg-slate-900 p-6 rounded-3xl border border-gray-200 dark:border-slate-800 shadow-sm hover:border-amber-400 dark:hover:border-amber-500/50 transition-all flex flex-col justify-between"
      >
        <div>
          <div class="flex justify-between items-start gap-2">
            <span
              class="px-2.5 py-1 rounded-full text-xs font-semibold"
              :class="getPlanTypeBadge(plan.planType)"
            >
              {{ formatPlanType(plan.planType) }}
            </span>
            <span class="text-xs font-semibold px-2 py-0.5 rounded-md bg-emerald-50 dark:bg-emerald-500/10 text-emerald-600 dark:text-emerald-400">
              {{ plan.active ? 'Active' : 'Inactive' }}
            </span>
          </div>

          <h3 class="mt-4 text-lg font-bold text-gray-900 dark:text-white flex items-center justify-between">
            <span>{{ plan.name }}</span>
            <span class="font-mono text-xs px-2 py-0.5 rounded bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300">
              {{ plan.code }}
            </span>
          </h3>
          <p class="text-xs text-gray-500 dark:text-slate-400 mt-1 line-clamp-2">
            {{ plan.description || 'No description provided.' }}
          </p>

          <div class="mt-5 pt-4 border-t border-gray-100 dark:border-slate-800 space-y-2.5 text-xs">
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Duration:</span>
              <span class="font-bold text-gray-900 dark:text-white">{{ plan.durationMonths }} Months</span>
            </div>
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Metal & Purity:</span>
              <span class="font-semibold text-amber-600 dark:text-amber-400">{{ plan.metal }} (22KT/916)</span>
            </div>
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Instalment:</span>
              <span class="font-bold text-gray-900 dark:text-white">
                {{ plan.instalmentAmountPaise ? formatInr(plan.instalmentAmountPaise) : 'Flexible' }}
              </span>
            </div>
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Due Day Rule:</span>
              <span class="font-medium text-gray-700 dark:text-slate-300">
                {{ plan.dueDayRule === 'FIXED_DAY_OF_MONTH' ? `${plan.fixedDueDay}th of month` : 'Anniversary' }} ({{ plan.graceDays }}d grace)
              </span>
            </div>
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Maturity Bonus:</span>
              <span class="font-bold text-amber-600 dark:text-amber-400">
                {{ formatBonus(plan) }}
              </span>
            </div>
          </div>
        </div>

        <div class="mt-6 pt-4 border-t border-gray-100 dark:border-slate-800 flex items-center justify-between gap-2">
          <button
            @click="openPreviewSchedule(plan)"
            class="w-full py-2 px-3 rounded-xl bg-gray-50 hover:bg-gray-100 dark:bg-slate-800 dark:hover:bg-slate-700 text-xs font-semibold text-gray-800 dark:text-slate-200 transition-colors flex items-center justify-center gap-1.5"
          >
            <Calculator class="w-3.5 h-3.5 text-amber-500" />
            <span>Schedule Preview</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Empty State -->
    <div v-else class="text-center py-16 bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-8">
      <Layers class="w-12 h-12 text-amber-500 mx-auto mb-3 opacity-60" />
      <h3 class="text-base font-bold text-gray-900 dark:text-white">No Scheme Plans Created Yet</h3>
      <p class="text-xs text-gray-500 mt-1">Configure your store's first gold savings scheme or chit plan.</p>
      <button
        @click="openCreateModal"
        class="mt-4 px-4 py-2 rounded-xl bg-amber-500 text-slate-950 font-bold text-xs shadow-md"
      >
        + Create First Scheme
      </button>
    </div>

    <!-- Create Scheme Plan Modal -->
    <div
      v-if="showCreateModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-3xl w-full my-8 shadow-2xl space-y-6">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-4">
          <div>
            <h3 class="text-lg font-bold text-gray-900 dark:text-white">Create New Gold Savings Scheme</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400">Customise chit duration, commitment limits, and jeweller bonus</p>
          </div>
          <button @click="showCreateModal = false" class="text-gray-400 hover:text-gray-600 dark:hover:text-slate-200 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitCreatePlan" class="space-y-4">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Plan Name *</label>
              <input
                v-model="form.name"
                required
                type="text"
                placeholder="e.g. Swarna Nidhi 11-Month Plan"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 focus:ring-1 focus:ring-amber-500 outline-none"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Plan Code * (Unique)</label>
              <input
                v-model="form.code"
                required
                type="text"
                placeholder="e.g. SWARNA-11M"
                class="w-full text-xs font-mono uppercase bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 focus:ring-1 focus:ring-amber-500 outline-none"
              />
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Description</label>
            <textarea
              v-model="form.description"
              rows="2"
              placeholder="Describe plan features, wastage discounts, or festival benefits..."
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 focus:ring-1 focus:ring-amber-500 outline-none"
            ></textarea>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Plan Type *</label>
              <select
                v-model="form.planType"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="AMOUNT_FIXED">Fixed Amount (e.g. ₹5,000/mo)</option>
                <option value="AMOUNT_FLEXIBLE">Flexible Amount</option>
                <option value="WEIGHT_ACCUMULATION">Weight Accumulation (Grams)</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Metal *</label>
              <select
                v-model="form.metal"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="GOLD">Gold (22KT)</option>
                <option value="SILVER">Silver</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Duration (Months) *</label>
              <input
                v-model.number="form.durationMonths"
                type="number"
                min="1"
                max="60"
                required
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div v-if="form.planType === 'AMOUNT_FIXED'">
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Instalment Amount (₹) *</label>
              <input
                v-model.number="form.instalmentAmountRupees"
                type="number"
                min="100"
                placeholder="5000"
                required
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
            <div v-else>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Min Amount (₹)</label>
              <input
                v-model.number="form.minAmountRupees"
                type="number"
                min="100"
                placeholder="1000"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Due Day Rule</label>
              <select
                v-model="form.dueDayRule"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="JOIN_DATE_ANNIVERSARY">Join Date Anniversary</option>
                <option value="FIXED_DAY_OF_MONTH">Fixed Day of Month</option>
              </select>
            </div>
            <div v-if="form.dueDayRule === 'FIXED_DAY_OF_MONTH'">
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Fixed Day (1-28)</label>
              <input
                v-model.number="form.fixedDueDay"
                type="number"
                min="1"
                max="28"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Grace Period (Days)</label>
              <input
                v-model.number="form.graceDays"
                type="number"
                min="0"
                max="30"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Maturity Bonus Rule</label>
              <select
                v-model="form.bonusRule"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="JEWELLER_PAYS_LAST_INSTALMENT">Jeweller Pays Last Instalment (100%)</option>
                <option value="PERCENTAGE">Percentage of Total Deposits</option>
                <option value="NONE">No Cash/Voucher Bonus</option>
              </select>
            </div>
            <div v-if="form.bonusRule === 'PERCENTAGE'">
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Bonus % (e.g. 5 for 5%)</label>
              <input
                v-model.number="form.bonusPercent"
                type="number"
                step="0.5"
                min="0"
                max="100"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Maturity Benefit Type</label>
              <select
                v-model="form.maturityBenefitType"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 outline-none"
              >
                <option value="VOUCHER">Purchase Voucher</option>
                <option value="GOLD_WEIGHT">Gold Weight Credit</option>
              </select>
            </div>
          </div>

          <div class="flex items-center justify-end gap-3 pt-4 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showCreateModal = false"
              class="px-4 py-2.5 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold text-gray-700 dark:text-slate-300 hover:bg-gray-50 dark:hover:bg-slate-800"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="px-5 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md shadow-amber-500/20 disabled:opacity-50"
            >
              {{ saving ? 'Saving...' : 'Save Scheme Plan' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Preview Schedule Modal -->
    <div
      v-if="showPreviewModal && previewData"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 p-6 max-w-2xl w-full my-8 shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <Calculator class="w-5 h-5 text-amber-500" />
              Schedule & Bonus Preview — {{ previewData.planName }}
            </h3>
            <p class="text-xs text-gray-500 dark:text-slate-400">Projected payment dates and estimated jeweller bonus</p>
          </div>
          <button @click="showPreviewModal = false" class="text-gray-400 hover:text-gray-600 dark:hover:text-slate-200 p-1">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="grid grid-cols-3 gap-3 p-4 rounded-2xl bg-amber-50 dark:bg-amber-500/10 border border-amber-200/50 dark:border-amber-500/20 text-center">
          <div>
            <span class="text-[10px] text-amber-800 dark:text-amber-300 uppercase tracking-wider block">Total Customer Paid</span>
            <span class="text-base font-black text-amber-950 dark:text-amber-200">{{ formatInr(previewData.totalCommitmentPaise) }}</span>
          </div>
          <div>
            <span class="text-[10px] text-amber-800 dark:text-amber-300 uppercase tracking-wider block">Jeweller Bonus</span>
            <span class="text-base font-black text-emerald-600 dark:text-emerald-400">+ {{ formatInr(previewData.estimatedBonusPaise) }}</span>
          </div>
          <div>
            <span class="text-[10px] text-amber-800 dark:text-amber-300 uppercase tracking-wider block">Redemption Value</span>
            <span class="text-base font-black text-gray-900 dark:text-white">
              {{ formatInr(previewData.totalCommitmentPaise + previewData.estimatedBonusPaise) }}
            </span>
          </div>
        </div>

        <!-- Schedule Items Table -->
        <div class="max-h-72 overflow-y-auto border border-gray-200 dark:border-slate-800 rounded-2xl">
          <table class="w-full text-xs text-left">
            <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 sticky top-0">
              <tr>
                <th class="p-3">#</th>
                <th class="p-3">Due Date</th>
                <th class="p-3">Grace Ends</th>
                <th class="p-3 text-right">Expected Amount</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
              <tr v-for="s in previewData.schedules" :key="s.instalmentNumber" class="hover:bg-gray-50 dark:hover:bg-slate-800/40">
                <td class="p-3 font-bold text-gray-700 dark:text-slate-300">Instalment {{ s.instalmentNumber }}</td>
                <td class="p-3 font-mono text-gray-900 dark:text-white">{{ s.dueDate }}</td>
                <td class="p-3 font-mono text-gray-500 dark:text-slate-400">{{ s.gracePeriodEndDate }}</td>
                <td class="p-3 text-right font-bold text-amber-600 dark:text-amber-400">
                  {{ formatInr(s.expectedAmountPaise) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="flex justify-end pt-2">
          <button
            @click="showPreviewModal = false"
            class="px-4 py-2 rounded-xl bg-gray-100 dark:bg-slate-800 text-xs font-semibold text-gray-700 dark:text-slate-300"
          >
            Close Preview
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
  Layers,
  BookOpen,
  Calculator,
  Loader2,
  X
} from 'lucide-vue-next'

const plans = ref([])
const loading = ref(true)
const showCreateModal = ref(false)
const showPreviewModal = ref(false)
const saving = ref(false)
const previewData = ref(null)

const form = ref({
  name: '',
  code: '',
  description: '',
  planType: 'AMOUNT_FIXED',
  metal: 'GOLD',
  durationMonths: 11,
  instalmentAmountRupees: 5000,
  minAmountRupees: 1000,
  dueDayRule: 'JOIN_DATE_ANNIVERSARY',
  fixedDueDay: 10,
  graceDays: 7,
  bonusRule: 'JEWELLER_PAYS_LAST_INSTALMENT',
  bonusPercent: 8,
  maturityBenefitType: 'VOUCHER'
})

const fetchPlans = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/schemes/plans')
    plans.value = res.data.data || []
  } catch (err) {
    console.error('Failed to fetch scheme plans', err)
  } finally {
    loading.value = false
  }
}

const openCreateModal = () => {
  form.value = {
    name: '',
    code: '',
    description: '',
    planType: 'AMOUNT_FIXED',
    metal: 'GOLD',
    durationMonths: 11,
    instalmentAmountRupees: 5000,
    minAmountRupees: 1000,
    dueDayRule: 'JOIN_DATE_ANNIVERSARY',
    fixedDueDay: 10,
    graceDays: 7,
    bonusRule: 'JEWELLER_PAYS_LAST_INSTALMENT',
    bonusPercent: 8,
    maturityBenefitType: 'VOUCHER'
  }
  showCreateModal.value = true
}

const submitCreatePlan = async () => {
  saving.value = true
  try {
    const payload = {
      name: form.value.name,
      code: form.value.code,
      description: form.value.description,
      planType: form.value.planType,
      metal: form.value.metal,
      durationMonths: form.value.durationMonths,
      instalmentAmountPaise: form.value.planType === 'AMOUNT_FIXED' ? form.value.instalmentAmountRupees * 100 : null,
      minAmountPaise: form.value.minAmountRupees ? form.value.minAmountRupees * 100 : null,
      dueDayRule: form.value.dueDayRule,
      fixedDueDay: form.value.fixedDueDay,
      graceDays: form.value.graceDays,
      bonusRule: form.value.bonusRule,
      bonusValue: form.value.bonusRule === 'PERCENTAGE'
        ? Math.round(form.value.bonusPercent * 100)
        : (form.value.bonusRule === 'JEWELLER_PAYS_LAST_INSTALMENT' ? (form.value.instalmentAmountRupees * 100) : 0),
      maturityBenefitType: form.value.maturityBenefitType
    }

    await axios.post('/api/v1/schemes/plans', payload)
    showCreateModal.value = false
    await fetchPlans()
  } catch (err) {
    alert(err.response?.data?.message || 'Failed to create plan')
  } finally {
    saving.value = false
  }
}

const openPreviewSchedule = async (plan) => {
  try {
    const res = await axios.get(`/api/v1/schemes/plans/${plan.id}/preview-schedule`)
    previewData.value = res.data.data
    showPreviewModal.value = true
  } catch (err) {
    alert('Failed to calculate preview schedule')
  }
}

const formatInr = (paise) => {
  if (paise == null) return '—'
  const rupees = paise / 100
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(rupees)
}

const formatPlanType = (type) => {
  if (type === 'AMOUNT_FIXED') return 'Fixed Amount'
  if (type === 'AMOUNT_FLEXIBLE') return 'Flexible Amount'
  if (type === 'WEIGHT_ACCUMULATION') return 'Weight Accumulation'
  return type
}

const getPlanTypeBadge = (type) => {
  if (type === 'AMOUNT_FIXED') return 'bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400'
  if (type === 'WEIGHT_ACCUMULATION') return 'bg-yellow-100 dark:bg-yellow-500/10 text-yellow-800 dark:text-yellow-400'
  return 'bg-blue-100 dark:bg-blue-500/10 text-blue-800 dark:text-blue-400'
}

const formatBonus = (plan) => {
  if (plan.bonusRule === 'JEWELLER_PAYS_LAST_INSTALMENT') return '1 Month Jeweller Bonus'
  if (plan.bonusRule === 'PERCENTAGE') return `${(plan.bonusValue || 0) / 100}% on Total Deposits`
  return 'No Cash Bonus'
}

onMounted(() => {
  fetchPlans()
})
</script>
