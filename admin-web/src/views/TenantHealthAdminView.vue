<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Activity class="w-7 h-7 text-amber-500" />
          Multi-Tenant Platform Health & Oversight
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Super Admin telemetry: monitor jeweller tenant activity, quota utilization, SLA compliance, and feature adoption.
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="loadHealth"
          class="flex items-center gap-2 px-3.5 py-2 text-xs font-semibold rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 text-gray-700 dark:text-slate-300 hover:bg-gray-50 dark:hover:bg-slate-800 shadow-sm transition-colors"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh Telemetry
        </button>
      </div>
    </div>

    <!-- Observability & APM Quick-Links Banner -->
    <div class="bg-gradient-to-r from-slate-900 to-slate-800 text-white border border-slate-700/60 rounded-2xl p-4 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
      <div class="flex items-center gap-3">
        <div class="w-10 h-10 rounded-xl bg-amber-500/20 text-amber-400 flex items-center justify-center font-bold">
          <Activity class="w-5 h-5" />
        </div>
        <div>
          <h2 class="text-xs font-bold uppercase tracking-wider text-amber-400">Enterprise Observability & APM Stack</h2>
          <p class="text-xs text-slate-300">Prometheus scrapers, Grafana dashboards, Loki log aggregation, and Alertmanager active.</p>
        </div>
      </div>

      <div class="flex flex-wrap items-center gap-2">
        <a
          href="http://localhost:3000"
          target="_blank"
          rel="noopener"
          class="px-3 py-1.5 rounded-lg bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs flex items-center gap-1.5 shadow-sm transition-colors"
        >
          <span>Grafana Dashboards</span>
          <ExternalLink class="w-3 h-3" />
        </a>
        <a
          href="http://localhost:9090"
          target="_blank"
          rel="noopener"
          class="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-600 text-slate-200 font-semibold text-xs flex items-center gap-1.5 transition-colors"
        >
          <span>Prometheus Metrics</span>
          <ExternalLink class="w-3 h-3" />
        </a>
        <a
          href="http://localhost:9093"
          target="_blank"
          rel="noopener"
          class="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-600 text-slate-200 font-semibold text-xs flex items-center gap-1.5 transition-colors"
        >
          <span>Alertmanager</span>
          <ExternalLink class="w-3 h-3" />
        </a>
        <a
          href="http://localhost:8080/actuator/prometheus"
          target="_blank"
          rel="noopener"
          class="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-600 text-slate-200 font-semibold text-xs flex items-center gap-1.5 transition-colors"
        >
          <span>Raw Actuator Feed</span>
          <ExternalLink class="w-3 h-3" />
        </a>
      </div>
    </div>

    <!-- Platform Aggregates -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-amber-50 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400 flex items-center justify-center font-bold">
          <Building2 class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Onboarded Jewellers</div>
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ tenants.length }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-blue-50 dark:bg-blue-950/40 text-blue-600 dark:text-blue-400 flex items-center justify-center font-bold">
          <Users class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Platform Customers</div>
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ platformTotals.customers }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 flex items-center justify-center font-bold">
          <Receipt class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Cumulative Gross Revenue</div>
          <div class="text-xl font-bold text-emerald-600 dark:text-emerald-400">₹{{ formatInr(platformTotals.revenuePaise) }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-purple-50 dark:bg-purple-950/40 text-purple-600 dark:text-purple-400 flex items-center justify-center font-bold">
          <ShieldCheck class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Average SLA Compliance</div>
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ platformTotals.slaCompliance }}%</div>
        </div>
      </div>
    </div>

    <!-- Tenants Oversight Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
      <div class="p-4 border-b border-gray-100 dark:border-slate-800 flex items-center justify-between">
        <h2 class="text-sm font-bold text-gray-900 dark:text-white">Active Jeweller Tenant Instances</h2>
        <span class="text-xs text-gray-400">Real-time isolation monitored by PostgreSQL RLS</span>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="border-b border-gray-100 dark:border-slate-800 bg-gray-50/50 dark:bg-slate-800/30 font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Jeweller / Tenant</th>
              <th class="py-3 px-4">Tier</th>
              <th class="py-3 px-4">Customers / Chit Enrolments</th>
              <th class="py-3 px-4">Total Revenue</th>
              <th class="py-3 px-4">Support SLA</th>
              <th class="py-3 px-4">Catalog Quota</th>
              <th class="py-3 px-4">Features</th>
              <th class="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="loading" class="text-center">
              <td colspan="8" class="py-12 text-gray-400">Loading multi-tenant metrics...</td>
            </tr>
            <tr v-for="t in tenants" :key="t.id" class="hover:bg-gray-50/50 dark:hover:bg-slate-800/30 transition-colors">
              <td class="py-3.5 px-4">
                <div class="font-bold text-gray-900 dark:text-white">{{ t.tenantName }}</div>
                <div class="font-mono text-[10px] text-amber-600 dark:text-amber-400">{{ t.tenantCode }}</div>
              </td>
              <td class="py-3.5 px-4">
                <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400">
                  {{ t.plan || 'ENTERPRISE' }}
                </span>
              </td>
              <td class="py-3.5 px-4">
                <div class="font-medium text-gray-900 dark:text-white">{{ t.totalCustomers }} users</div>
                <div class="text-[10px] text-gray-400">{{ t.activeEnrolments }} active chits</div>
              </td>
              <td class="py-3.5 px-4 font-mono font-medium text-emerald-600 dark:text-emerald-400">
                ₹{{ formatInr(t.totalRevenuePaise) }}
              </td>
              <td class="py-3.5 px-4">
                <div class="flex items-center gap-1.5">
                  <span
                    class="w-2 h-2 rounded-full"
                    :class="t.slaCompliancePct >= 90 ? 'bg-emerald-500' : 'bg-rose-500'"
                  ></span>
                  <span class="font-bold">{{ t.slaCompliancePct }}%</span>
                </div>
                <div class="text-[10px] text-gray-400">{{ t.openTickets }} open ({{ t.urgentTickets }} urgent)</div>
              </td>
              <td class="py-3.5 px-4">
                <div class="w-32">
                  <div class="flex justify-between text-[10px] text-gray-400 mb-0.5">
                    <span>{{ t.catalogProductCount }} / {{ t.catalogQuotaLimit }}</span>
                    <span>{{ t.catalogQuotaUtilizationPct }}%</span>
                  </div>
                  <div class="w-full bg-gray-200 dark:bg-slate-700 rounded-full h-1.5 overflow-hidden">
                    <div
                      class="bg-amber-500 h-1.5 rounded-full"
                      :style="{ width: Math.min(t.catalogQuotaUtilizationPct, 100) + '%' }"
                    ></div>
                  </div>
                </div>
              </td>
              <td class="py-3.5 px-4">
                <span class="px-2 py-0.5 rounded-lg bg-gray-100 dark:bg-slate-800 text-gray-700 dark:text-slate-300 font-bold text-[10px]">
                  {{ t.enabledFeatures?.length || 0 }} Active Modules
                </span>
              </td>
              <td class="py-3.5 px-4 text-right">
                <button
                  @click="selectedTenant = t"
                  class="px-2.5 py-1 text-xs font-semibold rounded-lg bg-amber-500/10 hover:bg-amber-500/20 text-amber-700 dark:text-amber-400 transition-colors"
                >
                  View Details
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- TENANT DETAILS DRAWER / MODAL -->
    <div
      v-if="selectedTenant"
      class="fixed inset-0 bg-slate-950/60 backdrop-blur-sm z-50 flex items-center justify-center p-4"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-xl w-full max-w-xl p-6 space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div>
            <h2 class="text-base font-bold text-gray-900 dark:text-white">{{ selectedTenant.tenantName }}</h2>
            <p class="font-mono text-xs text-amber-600 dark:text-amber-400">{{ selectedTenant.tenantCode }} (ID: {{ selectedTenant.id }})</p>
          </div>
          <button @click="selectedTenant = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3 text-xs">
          <div class="font-bold text-gray-800 dark:text-slate-200">Enabled Feature Flags:</div>
          <div class="flex flex-wrap gap-1.5">
            <span
              v-for="feat in selectedTenant.enabledFeatures"
              :key="feat"
              class="px-2 py-1 rounded-lg bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-400 text-[10px] font-bold border border-emerald-200 dark:border-emerald-900/40"
            >
              ✓ {{ feat }}
            </span>
          </div>

          <div class="pt-2 border-t border-gray-100 dark:border-slate-800 space-y-1 text-gray-600 dark:text-slate-300">
            <div><strong>Total Invoices Issued:</strong> {{ selectedTenant.totalInvoices }}</div>
            <div><strong>Active Chit Passbooks:</strong> {{ selectedTenant.activeEnrolments }}</div>
            <div><strong>Support Tickets Resolved Rate:</strong> {{ selectedTenant.slaCompliancePct }}%</div>
            <div><strong>Last Activity Observed:</strong> {{ selectedTenant.lastActivityAt ? new Date(selectedTenant.lastActivityAt).toLocaleString('en-IN') : 'Just now' }}</div>
          </div>
        </div>

        <div class="flex justify-end pt-2">
          <button @click="selectedTenant = null" class="px-4 py-2 bg-gray-100 dark:bg-slate-800 hover:bg-gray-200 text-gray-700 dark:text-slate-300 text-xs font-bold rounded-xl">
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
  Activity,
  RefreshCw,
  Building2,
  Users,
  Receipt,
  ShieldCheck,
  ExternalLink,
  X
} from 'lucide-vue-next'

const loading = ref(false)
const tenants = ref([])
const selectedTenant = ref(null)

const platformTotals = computed(() => {
  const customers = tenants.value.reduce((acc, t) => acc + (t.totalCustomers || 0), 0)
  const revenuePaise = tenants.value.reduce((acc, t) => acc + (t.totalRevenuePaise || 0), 0)
  const avgSla = tenants.value.length
    ? Math.round(tenants.value.reduce((acc, t) => acc + (t.slaCompliancePct || 100), 0) / tenants.value.length)
    : 100
  return { customers, revenuePaise, slaCompliance: avgSla }
})

const loadHealth = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/super-admin/tenants/health')
    if (res.data?.success) {
      tenants.value = res.data.data || []
    }
  } catch (err) {
    console.error('Failed to load tenant health telemetry', err)
  } finally {
    loading.value = false
  }
}

const formatInr = (paise) => {
  if (!paise) return '0.00'
  return (paise / 100).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

onMounted(() => {
  loadHealth()
})
</script>
