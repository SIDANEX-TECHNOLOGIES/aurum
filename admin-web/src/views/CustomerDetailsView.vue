<template>
  <div class="space-y-6">
    <!-- Breadcrumb back link -->
    <div class="flex items-center gap-2 text-sm text-gray-500">
      <router-link to="/customers" class="hover:text-amber-600 flex items-center gap-1 font-medium">
        <ArrowLeft class="w-4 h-4" />
        Back to Customers
      </router-link>
    </div>

    <div v-if="loading" class="text-center py-16">
      <Loader2 class="w-8 h-8 animate-spin mx-auto text-amber-500 mb-2" />
      <span class="text-gray-400 text-sm">Loading Customer 360 profile...</span>
    </div>

    <template v-else-if="customerData">
      <!-- Profile Header Banner -->
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-6">
        <div class="flex items-center gap-4">
          <div class="w-16 h-16 rounded-2xl bg-gradient-to-tr from-amber-500 to-amber-300 text-slate-950 font-black text-2xl flex items-center justify-center shadow-lg shadow-amber-500/20 shrink-0">
            {{ customerData.customer.name.charAt(0).toUpperCase() }}
          </div>
          <div>
            <div class="flex items-center gap-2.5 flex-wrap">
              <h2 class="text-xl font-bold text-gray-900 dark:text-white">{{ customerData.customer.name }}</h2>
              <span class="font-mono text-xs px-2.5 py-0.5 rounded-lg bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-400 font-semibold">
                {{ customerData.customer.customerCode }}
              </span>
              <span
                class="px-2.5 py-0.5 rounded-full text-xs font-semibold"
                :class="getKycBadgeClass(customerData.customer.kycStatus)"
              >
                KYC: {{ customerData.customer.kycStatus }}
              </span>
            </div>
            <div class="flex items-center gap-4 mt-1.5 text-xs text-gray-500 dark:text-slate-400 flex-wrap">
              <span class="flex items-center gap-1"><Phone class="w-3.5 h-3.5 text-amber-500" /> {{ customerData.customer.phone }}</span>
              <span v-if="customerData.customer.email" class="flex items-center gap-1"><Mail class="w-3.5 h-3.5 text-amber-500" /> {{ customerData.customer.email }}</span>
              <span v-if="customerData.customer.city" class="flex items-center gap-1"><MapPin class="w-3.5 h-3.5 text-amber-500" /> {{ customerData.customer.city }}</span>
              <span class="flex items-center gap-1"><Gift class="w-3.5 h-3.5 text-amber-500" /> Ref: {{ customerData.customer.referralCode }}</span>
            </div>
          </div>
        </div>

        <!-- Quick Actions -->
        <div class="flex items-center gap-2">
          <button
            v-if="customerData.kyc?.kycStatus === 'PENDING'"
            @click="showKycModal = true"
            class="px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs flex items-center gap-1.5 shadow-md shadow-amber-500/20"
          >
            <ShieldCheck class="w-4 h-4" />
            Review KYC Documents
          </button>
        </div>
      </div>

      <!-- Metric Highlights Cards -->
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 font-medium block">Total Scheme Investment</span>
          <span class="text-xl font-bold text-emerald-600 dark:text-emerald-400 mt-1 block">
            ₹{{ (customerData.totalInvestedPaise / 100).toLocaleString('en-IN') }}
          </span>
          <span class="text-[11px] text-gray-400 mt-0.5 block">0 active scheme plans</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 font-medium block">Accumulated Gold Weight</span>
          <span class="text-xl font-bold text-amber-500 mt-1 block">
            {{ customerData.goldWeightAccumulatedGrams }} g
          </span>
          <span class="text-[11px] text-gray-400 mt-0.5 block">Weight-based chit savings</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 font-medium block">Digi Gold Vault</span>
          <span class="text-xl font-bold text-amber-600 dark:text-amber-400 mt-1 block">
            {{ customerData.digiGoldBalanceGrams }} g
          </span>
          <span class="text-[11px] text-gray-400 mt-0.5 block">Digital gold balance</span>
        </div>

        <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
          <span class="text-xs text-gray-400 font-medium block">Loyalty Points</span>
          <span class="text-xl font-bold text-purple-600 dark:text-purple-400 mt-1 block">
            {{ customerData.loyaltyPoints }} Pts
          </span>
          <span class="text-[11px] text-gray-400 mt-0.5 block">Tier: Gold Member</span>
        </div>
      </div>

      <!-- Tabs Navigation -->
      <div class="border-b border-gray-200 dark:border-slate-800">
        <nav class="flex space-x-6">
          <button
            v-for="tab in tabs"
            :key="tab.id"
            @click="activeTab = tab.id"
            class="py-3 px-1 border-b-2 font-semibold text-sm transition-colors flex items-center gap-2"
            :class="activeTab === tab.id ? 'border-amber-500 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 dark:text-slate-400 hover:text-gray-800 dark:hover:text-slate-200'"
          >
            <component :is="tab.icon" class="w-4 h-4" />
            {{ tab.name }}
          </button>
        </nav>
      </div>

      <!-- Tab 1: Timeline Stream -->
      <div v-if="activeTab === 'timeline'" class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm">
        <h3 class="text-base font-bold text-gray-900 dark:text-white mb-4">Customer Activity Stream (Append-Only)</h3>
        <div class="space-y-6 relative before:absolute before:inset-0 before:left-3.5 before:w-0.5 before:bg-gray-200 dark:before:bg-slate-800">
          <div
            v-for="ev in customerData.timeline"
            :key="ev.id"
            class="flex items-start gap-4 relative"
          >
            <div class="w-7 h-7 rounded-full bg-amber-500 text-slate-950 flex items-center justify-center font-bold text-xs ring-4 ring-white dark:ring-slate-900 shrink-0">
              ✓
            </div>
            <div class="bg-gray-50 dark:bg-slate-800/60 p-4 rounded-2xl flex-1 border border-gray-100 dark:border-slate-700/60">
              <div class="flex items-center justify-between">
                <span class="font-bold text-sm text-gray-900 dark:text-white">{{ ev.title }}</span>
                <span class="text-xs text-gray-400">{{ formatDate(ev.createdAt) }}</span>
              </div>
              <p class="text-xs text-gray-600 dark:text-slate-300 mt-1">{{ ev.description }}</p>
              <div class="mt-2 text-[10px] text-gray-400 flex items-center gap-2">
                <span>Actor: {{ ev.actorType }}</span>
                <span>•</span>
                <span>Event: {{ ev.eventType }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Tab 2: KYC Details -->
      <div v-if="activeTab === 'kyc'" class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm space-y-4">
        <h3 class="text-base font-bold text-gray-900 dark:text-white">KYC Verification Record</h3>
        <div v-if="customerData.kyc" class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div class="p-4 rounded-xl border border-gray-100 dark:border-slate-800 bg-gray-50 dark:bg-slate-800/40 space-y-1">
            <span class="text-xs text-gray-400">PAN Card (Masked)</span>
            <span class="font-mono text-base font-bold text-gray-900 dark:text-white block">{{ customerData.kyc.panMasked || 'Not provided' }}</span>
            <span v-if="customerData.kyc.panDocumentUrl" class="text-xs text-amber-500 underline cursor-pointer">View Presigned Document</span>
          </div>
          <div class="p-4 rounded-xl border border-gray-100 dark:border-slate-800 bg-gray-50 dark:bg-slate-800/40 space-y-1">
            <span class="text-xs text-gray-400">Aadhaar Card (Masked)</span>
            <span class="font-mono text-base font-bold text-gray-900 dark:text-white block">{{ customerData.kyc.aadhaarMasked || 'Not provided' }}</span>
            <span v-if="customerData.kyc.aadhaarFrontUrl" class="text-xs text-amber-500 underline cursor-pointer">View Front & Back</span>
          </div>
        </div>
        <div v-else class="text-sm text-gray-400 py-6 text-center">
          No KYC record submitted yet for this customer.
        </div>
      </div>

      <!-- Tab 3: Schemes Tab -->
      <div v-if="activeTab === 'schemes'" class="space-y-4">
        <div v-if="customerSchemes.length > 0" class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div
            v-for="s in customerSchemes"
            :key="s.id"
            class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-5 shadow-sm space-y-3"
          >
            <div class="flex items-center justify-between">
              <span class="font-mono text-xs font-bold text-amber-600 dark:text-amber-400">{{ s.enrolmentNumber }}</span>
              <span class="px-2 py-0.5 rounded-full text-[10px] font-bold" :class="s.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-600' : 'bg-amber-50 text-amber-600'">
                {{ s.status }}
              </span>
            </div>
            <div>
              <h4 class="font-bold text-sm text-gray-900 dark:text-white">{{ s.planName }}</h4>
              <p class="text-xs text-gray-400">{{ s.planType }} • {{ s.metal }}</p>
            </div>
            <div class="pt-2 border-t border-gray-100 dark:border-slate-800 grid grid-cols-3 gap-2 text-xs">
              <div>
                <span class="text-gray-400 block text-[10px]">Total Paid</span>
                <span class="font-bold text-gray-900 dark:text-white">₹{{ (s.totalPaidPaise / 100).toLocaleString('en-IN') }}</span>
              </div>
              <div>
                <span class="text-gray-400 block text-[10px]">Gold Weight</span>
                <span class="font-bold text-amber-600 dark:text-amber-400">{{ s.totalWeightGrams ? `${s.totalWeightGrams}g` : '—' }}</span>
              </div>
              <div>
                <span class="text-gray-400 block text-[10px]">Maturity</span>
                <span class="font-medium text-gray-700 dark:text-slate-300">{{ s.maturityDate }}</span>
              </div>
            </div>
            <div class="pt-2">
              <router-link
                :to="`/enrolments/${s.id}`"
                class="w-full py-2 rounded-xl bg-amber-50 hover:bg-amber-100 dark:bg-amber-500/10 text-amber-700 dark:text-amber-400 font-bold text-xs flex items-center justify-center gap-1 transition-colors"
              >
                Open Passbook Statement →
              </router-link>
            </div>
          </div>
        </div>
        <div v-else class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-8 shadow-sm text-center">
          <Layers class="w-10 h-10 text-gray-300 dark:text-slate-700 mx-auto mb-2" />
          <h4 class="text-sm font-bold text-gray-700 dark:text-slate-300">No Chit Enrolments</h4>
          <p class="text-xs text-gray-400 mt-1">This customer has not enrolled in any gold savings schemes yet.</p>
          <router-link
            to="/enrolments"
            class="mt-3 inline-block px-4 py-2 rounded-xl bg-amber-500 text-slate-950 font-bold text-xs shadow-sm"
          >
            + Enrol into Scheme
          </router-link>
        </div>
      </div>

      <!-- Tab 4: Digi Gold Placeholder (Phase 5) -->
      <div v-if="activeTab === 'digigold'" class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-8 shadow-sm text-center">
        <Coins class="w-12 h-12 text-amber-500 mx-auto mb-3 opacity-80" />
        <h4 class="text-base font-bold text-gray-900 dark:text-white">Digital Gold Vault (Phase 5)</h4>
        <p class="text-xs text-gray-500 mt-1 max-w-md mx-auto">
          Accumulated 24KT digital gold & silver transactions and SIP holdings will appear here in Phase 5.
        </p>
      </div>

      <!-- Tab 5: Orders Placeholder (Phase 8 & 9) -->
      <div v-if="activeTab === 'orders'" class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl p-8 shadow-sm text-center">
        <ShoppingBag class="w-12 h-12 text-amber-500 mx-auto mb-3 opacity-80" />
        <h4 class="text-base font-bold text-gray-900 dark:text-white">Jewellery Orders & POS (Phase 8 & 9)</h4>
        <p class="text-xs text-gray-500 mt-1 max-w-md mx-auto">
          Custom orders, jewellery catalogue purchases, and GST tax invoices will be displayed here.
        </p>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import axios from 'axios'
import {
  ArrowLeft,
  Phone,
  Mail,
  MapPin,
  Gift,
  ShieldCheck,
  History,
  Layers,
  Coins,
  ShoppingBag,
  FileText,
  Loader2
} from 'lucide-vue-next'

const route = useRoute()
const customerData = ref(null)
const customerSchemes = ref([])
const loading = ref(true)
const activeTab = ref('timeline')
const showKycModal = ref(false)

const tabs = [
  { id: 'timeline', name: 'Activity Timeline', icon: History },
  { id: 'kyc', name: 'KYC Document Details', icon: FileText },
  { id: 'schemes', name: 'Gold Schemes', icon: Layers },
  { id: 'digigold', name: 'Digi Gold Vault', icon: Coins },
  { id: 'orders', name: 'Orders & POS', icon: ShoppingBag }
]

const loadCustomer360 = async () => {
  loading.value = true
  try {
    const [res360, resSchemes] = await Promise.allSettled([
      axios.get(`/api/v1/customers/${route.params.id}/360`),
      axios.get(`/api/v1/schemes/customers/${route.params.id}/enrolments`)
    ])
    if (res360.status === 'fulfilled' && res360.value.data?.success) {
      customerData.value = res360.value.data.data
    }
    if (resSchemes.status === 'fulfilled' && resSchemes.value.data?.success) {
      customerSchemes.value = resSchemes.value.data.data || []
    }
  } catch (err) {
    console.error('Failed to load customer 360', err)
  } finally {
    loading.value = false
  }
}

const getKycBadgeClass = (status) => {
  switch (status) {
    case 'VERIFIED': return 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-400'
    case 'PENDING': return 'bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400'
    case 'REJECTED': return 'bg-rose-50 text-rose-700 dark:bg-rose-950/40 dark:text-rose-400'
    default: return 'bg-gray-100 text-gray-600 dark:bg-slate-800 dark:text-slate-400'
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return 'Just now'
  return new Date(dateStr).toLocaleString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  loadCustomer360()
})
</script>
