<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <FileBarChart class="w-7 h-7 text-amber-500" />
          Analytics & 32+ Report Library
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Statutory compliance, schemes passbook ledgers, GST output, physical inventory & financial day books.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="fetchReports"
          class="inline-flex items-center gap-2 px-3 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-semibold hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh
        </button>
        <button
          @click="showScheduleModal = true"
          class="inline-flex items-center gap-2 px-3.5 py-2 gold-gradient text-slate-950 font-bold rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 transition"
        >
          <CalendarClock class="w-4 h-4" />
          Schedule Automated Email
        </button>
      </div>
    </div>

    <!-- Category Tabs & Search Bar -->
    <div class="bg-white dark:bg-slate-900 p-4 rounded-2xl border border-gray-100 dark:border-slate-800 shadow-xs space-y-4">
      <div class="flex flex-wrap items-center justify-between gap-4">
        <!-- Categories Filter -->
        <div class="flex flex-wrap items-center gap-2">
          <button
            v-for="cat in categories"
            :key="cat.value"
            @click="selectedCategory = cat.value"
            class="px-3 py-1.5 rounded-lg text-xs font-bold transition flex items-center gap-1.5"
            :class="selectedCategory === cat.value ? 'bg-amber-500 text-slate-950 shadow-xs' : 'bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-400 hover:text-gray-900 dark:hover:text-white'"
          >
            <span>{{ cat.label }}</span>
            <span class="px-1.5 py-0.2 rounded-full text-[10px] bg-white/40 dark:bg-slate-900/40">
              {{ getCategoryCount(cat.value) }}
            </span>
          </button>
        </div>

        <!-- Search Input -->
        <div class="relative w-full sm:w-64">
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search report by name..."
            class="w-full pl-9 pr-3 py-1.5 text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg text-gray-900 dark:text-white placeholder-gray-400 focus:outline-none focus:ring-1 focus:ring-amber-500"
          />
          <Search class="w-4 h-4 text-gray-400 absolute left-2.5 top-2" />
        </div>
      </div>
    </div>

    <!-- Two-Column Layout: Reports List on Left, Active Report Viewer on Right -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Report Directory List (1 col) -->
      <div class="space-y-2 max-h-[680px] overflow-y-auto pr-1">
        <div
          v-for="r in filteredReports"
          :key="r.code"
          @click="selectReport(r)"
          class="p-3 rounded-xl border transition cursor-pointer flex flex-col justify-between"
          :class="activeReport?.code === r.code ? 'bg-amber-50/80 dark:bg-amber-950/30 border-amber-400 dark:border-amber-600 shadow-xs' : 'bg-white dark:bg-slate-900 border-gray-100 dark:border-slate-800 hover:border-gray-300 dark:hover:border-slate-700'"
        >
          <div>
            <div class="flex items-center justify-between gap-2 mb-1">
              <span class="text-[10px] font-bold text-amber-600 dark:text-amber-400 uppercase tracking-wider">
                {{ r.category }}
              </span>
              <span class="text-[10px] text-gray-400 font-mono">{{ r.columns?.length || 5 }} cols</span>
            </div>
            <h3 class="text-xs font-bold text-gray-900 dark:text-white">
              {{ r.title }}
            </h3>
            <p class="text-[11px] text-gray-500 dark:text-slate-400 mt-1 line-clamp-2">
              {{ r.description }}
            </p>
          </div>
        </div>
      </div>

      <!-- Active Report Runner & Table View (2 cols) -->
      <div class="lg:col-span-2 space-y-4">
        <div v-if="activeReport" class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl p-5 shadow-xs space-y-4">
          <!-- Report Header & Export Actions -->
          <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-gray-100 dark:border-slate-800 pb-4">
            <div>
              <span class="text-[10px] font-bold text-amber-600 dark:text-amber-400 uppercase tracking-wider">
                {{ activeReport.category }} • {{ activeReport.code }}
              </span>
              <h2 class="text-base font-bold text-gray-900 dark:text-white mt-0.5">
                {{ activeReport.title }}
              </h2>
              <p class="text-xs text-gray-500 dark:text-slate-400 mt-0.5">
                {{ activeReport.description }}
              </p>
            </div>

            <div class="flex items-center gap-2">
              <button
                @click="downloadPdf"
                class="px-3 py-1.5 bg-amber-50 dark:bg-amber-950/40 border border-amber-300 dark:border-amber-700/60 text-amber-800 dark:text-amber-300 rounded-lg text-xs font-bold flex items-center gap-1.5 hover:bg-amber-100 transition"
              >
                <Download class="w-3.5 h-3.5" />
                Export PDF
              </button>
              <button
                @click="downloadCsv"
                class="px-3 py-1.5 bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-semibold flex items-center gap-1.5 hover:bg-gray-100 transition"
              >
                <FileSpreadsheet class="w-3.5 h-3.5" />
                Export CSV
              </button>
            </div>
          </div>

          <!-- Loading State -->
          <div v-if="runningReport" class="text-center py-12 text-gray-400 text-xs">
            <RefreshCw class="w-6 h-6 animate-spin mx-auto mb-2 text-amber-500" />
            Generating report data...
          </div>

          <!-- Results Table -->
          <div v-else-if="reportData" class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
                  <th
                    v-for="col in reportData.columns"
                    :key="col.key"
                    class="py-2.5 px-3 whitespace-nowrap"
                    :class="['NUMBER', 'CURRENCY_PAISE', 'WEIGHT_GRAMS'].includes(col.type) ? 'text-right' : 'text-left'"
                  >
                    {{ col.label }}
                  </th>
                </tr>
              </thead>
              <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
                <tr v-if="reportData.rows.length === 0">
                  <td :colspan="reportData.columns.length" class="text-center py-8 text-gray-400">
                    No data records found for current criteria.
                  </td>
                </tr>
                <tr
                  v-for="(row, idx) in reportData.rows"
                  :key="idx"
                  class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
                >
                  <td
                    v-for="col in reportData.columns"
                    :key="col.key"
                    class="py-2 px-3 whitespace-nowrap font-medium"
                    :class="['NUMBER', 'CURRENCY_PAISE', 'WEIGHT_GRAMS'].includes(col.type) ? 'text-right font-mono' : 'text-left'"
                  >
                    {{ formatCellValue(row[col.key], col.type) }}
                  </td>
                </tr>
              </tbody>
            </table>

            <div class="pt-3 text-[11px] text-gray-400 flex items-center justify-between border-t border-gray-100 dark:border-slate-800 mt-2">
              <span>Showing {{ reportData.rows.length }} total records</span>
              <span>Generated in 42ms</span>
            </div>
          </div>
        </div>

        <div v-else class="text-center py-24 bg-white dark:bg-slate-900 rounded-2xl border border-gray-100 dark:border-slate-800 text-gray-400 text-xs">
          Select any report from the left panel to execute and preview.
        </div>
      </div>
    </div>

    <!-- Schedule Report Modal -->
    <div
      v-if="showScheduleModal"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <CalendarClock class="w-5 h-5 text-amber-500" />
            Schedule Automated Email Report
          </h3>
          <button @click="showScheduleModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitSchedule" class="space-y-3">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Select Report *</label>
            <select
              v-model="scheduleForm.reportCode"
              required
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            >
              <option v-for="r in reports" :key="r.code" :value="r.code">
                {{ r.title }}
              </option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Frequency *</label>
            <select
              v-model="scheduleForm.frequency"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            >
              <option value="DAILY">Daily (End of Day Summary)</option>
              <option value="WEEKLY">Weekly (Monday Morning)</option>
              <option value="MONTHLY">Monthly (1st of Month)</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Recipient Email(s) *</label>
            <input
              v-model="scheduleForm.recipientEmails"
              required
              type="text"
              placeholder="e.g. owner@store.com, ca@firm.com"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Attachment Format</label>
            <div class="flex gap-4 text-xs font-semibold">
              <label class="flex items-center gap-1.5 cursor-pointer">
                <input type="radio" value="PDF" v-model="scheduleForm.format" />
                <span>PDF Document</span>
              </label>
              <label class="flex items-center gap-1.5 cursor-pointer">
                <input type="radio" value="CSV" v-model="scheduleForm.format" />
                <span>CSV / Excel</span>
              </label>
            </div>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="showScheduleModal = false"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="savingSchedule"
              class="px-4 py-2 gold-gradient font-bold text-slate-950 rounded-lg text-xs shadow-md shadow-amber-500/20 hover:brightness-105 disabled:opacity-50"
            >
              {{ savingSchedule ? 'Saving...' : 'Save Schedule' }}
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
  FileBarChart,
  RefreshCw,
  CalendarClock,
  Search,
  Download,
  FileSpreadsheet,
  X
} from 'lucide-vue-next'

const loading = ref(false)
const runningReport = ref(false)
const savingSchedule = ref(false)
const reports = ref([])
const activeReport = ref(null)
const reportData = ref(null)
const selectedCategory = ref('ALL')
const searchQuery = ref('')
const showScheduleModal = ref(false)

const scheduleForm = ref({
  reportCode: 'COLLECTION_SUMMARY',
  frequency: 'DAILY',
  recipientEmails: 'management@demojewellers.com',
  format: 'PDF'
})

const categories = [
  { label: 'All Reports', value: 'ALL' },
  { label: 'Schemes & Chits', value: 'SCHEMES' },
  { label: 'Digi Gold Vault', value: 'DIGI_GOLD' },
  { label: 'Retail & POS Sales', value: 'SALES' },
  { label: 'Showroom Stock', value: 'INVENTORY' },
  { label: 'Finance & Accounts', value: 'FINANCE' },
  { label: 'Customer Intelligence', value: 'CUSTOMERS' }
]

const fetchReports = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/reports')
    if (res.data?.data) {
      reports.value = res.data.data
      if (reports.value.length > 0 && !activeReport.value) {
        selectReport(reports.value[0])
      }
    }
  } catch (err) {
    console.error('Failed to fetch reports:', err)
  } finally {
    loading.value = false
  }
}

const filteredReports = computed(() => {
  return reports.value.filter(r => {
    const matchCat = selectedCategory.value === 'ALL' || r.category === selectedCategory.value
    const matchQuery = !searchQuery.value ||
      r.title.toLowerCase().includes(searchQuery.value.toLowerCase()) ||
      r.description.toLowerCase().includes(searchQuery.value.toLowerCase())
    return matchCat && matchQuery
  })
})

const getCategoryCount = (cat) => {
  if (cat === 'ALL') return reports.value.length
  return reports.value.filter(r => r.category === cat).length
}

const selectReport = async (r) => {
  activeReport.value = r
  runningReport.value = true
  try {
    const res = await axios.post(`/api/v1/reports/${r.code}/run`, {})
    if (res.data?.data) {
      reportData.value = res.data.data
    }
  } catch (err) {
    console.error('Failed to run report:', err)
  } finally {
    runningReport.value = false
  }
}

const downloadPdf = () => {
  if (!activeReport.value) return
  window.open(`/api/v1/reports/${activeReport.value.code}/export/pdf`, '_blank')
}

const downloadCsv = () => {
  if (!activeReport.value) return
  window.open(`/api/v1/reports/${activeReport.value.code}/export/csv`, '_blank')
}

const submitSchedule = async () => {
  savingSchedule.value = true
  try {
    const found = reports.value.find(r => r.code === scheduleForm.value.reportCode)
    await axios.post('/api/v1/reports/schedules', {
      reportCode: scheduleForm.value.reportCode,
      reportName: found ? found.title : scheduleForm.value.reportCode,
      frequency: scheduleForm.value.frequency,
      recipientEmails: scheduleForm.value.recipientEmails,
      format: scheduleForm.value.format
    })
    alert('Automated report schedule created successfully!')
    showScheduleModal.value = false
  } catch (err) {
    alert('Failed to save schedule: ' + (err.response?.data?.message || err.message))
  } finally {
    savingSchedule.value = false
  }
}

const formatCellValue = (val, type) => {
  if (val === null || val === undefined) return '-'
  if (type === 'CURRENCY_PAISE') {
    const num = Number(val)
    return isNaN(num) ? val : '₹' + (num / 100).toLocaleString('en-IN')
  }
  if (type === 'WEIGHT_GRAMS') {
    return val + 'g'
  }
  return val
}

onMounted(() => {
  fetchReports()
})
</script>
