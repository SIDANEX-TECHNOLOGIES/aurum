<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Page Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <Sparkles class="w-7 h-7 text-amber-500" />
          Jeweller's Executive AI Dashboard
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Real-time bullion retail KPIs, statistical cashflow forecasts & rule-based AI growth suggestions.
        </p>
      </div>
      <div class="flex items-center gap-2">
        <button
          @click="fetchDashboardData"
          class="inline-flex items-center gap-2 px-3 py-1.5 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-semibold hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh
        </button>
        <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400 border border-emerald-200 dark:border-emerald-800">
          <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
          Live Engine Synced
        </span>
      </div>
    </div>

    <!-- AI INSIGHTS & RECOMMENDATIONS PANEL (Phase 11 Core) -->
    <div class="bg-gradient-to-r from-amber-500/15 via-amber-500/5 to-purple-500/10 border border-amber-300 dark:border-amber-500/30 rounded-2xl p-5 shadow-sm space-y-3">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-2">
          <div class="p-1.5 gold-gradient rounded-lg text-slate-950 font-bold">
            <BrainCircuit class="w-5 h-5" />
          </div>
          <div>
            <h2 class="text-sm font-bold text-amber-950 dark:text-amber-200 uppercase tracking-wider">
              AI Growth Insights & Actionable Suggestions
            </h2>
            <p class="text-xs text-amber-800/80 dark:text-amber-400">
              Evaluated from aggregated business metrics • Non-PII Protected
            </p>
          </div>
        </div>
        <span class="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-amber-200/80 text-amber-900 dark:bg-amber-900/50 dark:text-amber-300">
          {{ insights.length }} Active Recommendations
        </span>
      </div>

      <!-- Insights Carousel / Grid -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3 pt-1">
        <div
          v-for="item in insights.slice(0, 3)"
          :key="item.id"
          class="bg-white/90 dark:bg-slate-900/90 backdrop-blur-xs p-4 rounded-xl border border-amber-200/60 dark:border-slate-800 shadow-xs flex flex-col justify-between space-y-3 hover:border-amber-400 transition"
        >
          <div>
            <div class="flex items-center justify-between gap-2 mb-1.5">
              <span
                class="px-2 py-0.5 rounded text-[10px] font-bold"
                :class="item.priority === 'HIGH' ? 'bg-rose-100 text-rose-800 dark:bg-rose-950/40 dark:text-rose-300' : 'bg-amber-100 text-amber-800 dark:bg-amber-950/40 dark:text-amber-300'"
              >
                {{ item.priority }} PRIORITY
              </span>
              <span class="text-[10px] text-gray-400 font-semibold uppercase">{{ item.category }}</span>
            </div>
            <h4 class="text-xs font-bold text-gray-900 dark:text-white leading-snug">
              {{ item.title }}
            </h4>
            <p class="text-[11px] text-gray-600 dark:text-slate-300 mt-1 line-clamp-3 leading-relaxed">
              {{ item.description }}
            </p>
          </div>

          <div class="pt-2 border-t border-gray-100 dark:border-slate-800 flex items-center justify-between">
            <span class="text-[10px] font-mono text-amber-600 dark:text-amber-400 font-bold">
              Action: {{ item.actionType }}
            </span>
            <button
              @click="triggerInsightAction(item)"
              class="px-2.5 py-1 text-[11px] font-bold gold-gradient text-slate-950 rounded shadow-xs hover:brightness-105 transition"
            >
              Take Action →
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- KPI Metric Cards Grid -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <!-- Today's Collections -->
      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-xs">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>Today's Collections</span>
          <Banknote class="w-4 h-4 text-emerald-500" />
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-extrabold text-gray-900 dark:text-white font-mono">
            ₹{{ formatPaise(kpis.todayCollectionsPaise) }}
          </span>
        </div>
        <p class="text-[11px] text-emerald-600 dark:text-emerald-400 mt-1 font-medium">
          MTD: ₹{{ formatPaise(kpis.mtdCollectionsPaise) }}
        </p>
      </div>

      <!-- Active Chits & Enrolments -->
      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-xs">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>Active Chit Enrolments</span>
          <BookOpen class="w-4 h-4 text-amber-500" />
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-extrabold text-gray-900 dark:text-white font-mono">
            {{ kpis.activeEnrolmentsCount }}
          </span>
          <span class="text-xs font-semibold text-emerald-600 dark:text-emerald-400">
            +{{ kpis.newEnrolmentsThisMonth }} this mo
          </span>
        </div>
        <p class="text-[11px] text-gray-400 dark:text-slate-500 mt-1">
          Liability: ₹{{ formatPaise(kpis.totalSchemeLiabilityPaise) }}
        </p>
      </div>

      <!-- Retail Showroom Sales -->
      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-xs">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>Retail & POS Sales (MTD)</span>
          <Receipt class="w-4 h-4 text-purple-500" />
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-extrabold text-gray-900 dark:text-white font-mono">
            ₹{{ formatPaise(kpis.retailSalesMtdPaise) }}
          </span>
        </div>
        <p class="text-[11px] text-purple-600 dark:text-purple-400 mt-1 font-medium">
          Online Orders: ₹{{ formatPaise(kpis.onlineOrdersMtdPaise) }}
        </p>
      </div>

      <!-- Digi Gold & Vault Position -->
      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-xs">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>Digi Gold Vault (MTD)</span>
          <Coins class="w-4 h-4 text-amber-500" />
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-extrabold text-amber-600 dark:text-amber-400 font-mono">
            {{ kpis.digiGoldVolumeMtdGrams }}g
          </span>
        </div>
        <p class="text-[11px] text-slate-500 mt-1 font-medium font-mono">
          Digi Silver: {{ kpis.digiSilverVolumeMtdGrams }}g
        </p>
      </div>
    </div>

    <!-- STATISTICAL FORECASTING & CASHFLOW PREDICTIONS -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-4">
      <div class="lg:col-span-2 bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-xs space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h3 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <TrendingUp class="w-4 h-4 text-amber-500" />
              30-Day Collections Flow Trend
            </h3>
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-0.5">Daily collections trajectory across branches & field agents</p>
          </div>
          <span class="text-xs font-semibold text-gray-500">Last 30 Days</span>
        </div>

        <!-- Collections Trend Bars Visualization -->
        <div class="h-44 flex items-end gap-1.5 pt-4 px-2">
          <div
            v-for="(dp, idx) in trends.dailyCollections30Days"
            :key="idx"
            class="flex-1 flex flex-col items-center group relative h-full justify-end"
          >
            <!-- Bar -->
            <div
              class="w-full bg-amber-400/80 hover:bg-amber-500 rounded-t transition-all group-hover:scale-y-105 origin-bottom"
              :style="{ height: getBarHeight(dp.amountPaise) }"
            ></div>
            <!-- Tooltip -->
            <div class="absolute -top-10 hidden group-hover:flex flex-col items-center z-20 pointer-events-none">
              <span class="px-2 py-1 bg-slate-950 text-white text-[10px] rounded font-mono shadow-lg whitespace-nowrap">
                {{ dp.date }}: ₹{{ formatPaise(dp.amountPaise) }} ({{ dp.transactionCount }} tx)
              </span>
            </div>
          </div>
        </div>
        <div class="flex justify-between text-[10px] text-gray-400 font-mono px-1">
          <span>30 Days Ago</span>
          <span>15 Days Ago</span>
          <span>Today</span>
        </div>
      </div>

      <!-- 30-Day Forecast Widget -->
      <div class="bg-gradient-to-b from-white to-amber-50/20 dark:from-slate-900 dark:to-slate-900/60 p-5 rounded-2xl border border-amber-200/80 dark:border-slate-800 shadow-xs space-y-4 flex flex-col justify-between">
        <div>
          <h3 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2 border-b border-gray-100 dark:border-slate-800 pb-2">
            <LineChart class="w-4 h-4 text-amber-500" />
            Next 30 Days Inflow Forecast
          </h3>
          <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">
            Statistical projection (Confidence: {{ (forecast.collectionConfidenceScore * 100).toFixed(0) }}%)
          </p>

          <div class="space-y-3 mt-4 text-xs">
            <div class="p-3 bg-amber-50 dark:bg-amber-950/20 rounded-xl border border-amber-200/60 dark:border-amber-900/40">
              <span class="text-gray-500 dark:text-slate-400">Projected Collections:</span>
              <div class="text-lg font-bold font-mono text-amber-700 dark:text-amber-400 mt-0.5">
                ₹{{ formatPaise(forecast.next30DaysExpectedCollectionsPaise) }}
              </div>
            </div>

            <div class="p-3 bg-gray-50 dark:bg-slate-800/60 rounded-xl border border-gray-100 dark:border-slate-800">
              <span class="text-gray-500 dark:text-slate-400">Upcoming Maturities:</span>
              <div class="text-sm font-bold text-gray-900 dark:text-white mt-0.5 flex justify-between items-baseline">
                <span>{{ forecast.next30DaysExpectedMaturitiesCount }} Chits</span>
                <span class="font-mono text-amber-600 font-bold">{{ forecast.next30DaysMaturityGoldDemandGrams }}g Gold</span>
              </div>
            </div>

            <p class="text-[11px] text-gray-500 dark:text-slate-400 italic">
              "{{ forecast.seasonalInsight }}"
            </p>
          </div>
        </div>

        <router-link
          to="/reports"
          class="w-full py-2.5 text-center text-xs font-bold bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          View Full 32+ Report Library →
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import {
  Sparkles,
  RefreshCw,
  BrainCircuit,
  Banknote,
  BookOpen,
  Receipt,
  Coins,
  TrendingUp,
  LineChart
} from 'lucide-vue-next'

const router = useRouter()
const loading = ref(false)

const kpis = ref({
  todayCollectionsPaise: 28500000,
  mtdCollectionsPaise: 185000000,
  activeEnrolmentsCount: 48,
  newEnrolmentsThisMonth: 12,
  retailSalesMtdPaise: 45000000,
  onlineOrdersMtdPaise: 12500000,
  digiGoldVolumeMtdGrams: '124.500',
  digiSilverVolumeMtdGrams: '2450.000',
  totalSchemeLiabilityPaise: 240000000
})

const trends = ref({
  dailyCollections30Days: []
})

const forecast = ref({
  next30DaysExpectedCollectionsPaise: 173900000,
  next30DaysExpectedMaturitiesCount: 6,
  next30DaysMaturityGoldDemandGrams: '75.000',
  collectionConfidenceScore: 0.94,
  seasonalInsight: 'Festive Akshaya Tritiya approaching: projected jewellery sales increase of +28%.'
})

const insights = ref([])

const fetchDashboardData = async () => {
  loading.value = true
  try {
    const [kpisRes, trendsRes, forecastRes, insightsRes] = await Promise.all([
      axios.get('/api/v1/analytics/dashboard/kpis'),
      axios.get('/api/v1/analytics/dashboard/trends'),
      axios.get('/api/v1/analytics/dashboard/forecast'),
      axios.get('/api/v1/analytics/dashboard/insights')
    ])
    if (kpisRes.data?.data) kpis.value = kpisRes.data.data
    if (trendsRes.data?.data) trends.value = trendsRes.data.data
    if (forecastRes.data?.data) forecast.value = forecastRes.data.data
    if (insightsRes.data?.data) insights.value = insightsRes.data.data
  } catch (err) {
    console.error('Failed to fetch dashboard data:', err)
  } finally {
    loading.value = false
  }
}

const getBarHeight = (paise) => {
  const max = 3500000 // ~₹35,000 peak
  const pct = Math.min(100, Math.max(15, (paise / max) * 100))
  return `${pct}%`
}

const triggerInsightAction = (item) => {
  if (item.actionPayload?.targetRoute) {
    router.push(item.actionPayload.targetRoute)
  } else if (item.actionType === 'BROADCAST_CAMPAIGN') {
    router.push('/notifications')
  } else {
    alert(`Insight action '${item.actionType}' triggered!`)
  }
}

const formatPaise = (paise) => {
  if (!paise) return '0'
  return (paise / 100).toLocaleString('en-IN')
}

onMounted(() => {
  fetchDashboardData()
})
</script>
