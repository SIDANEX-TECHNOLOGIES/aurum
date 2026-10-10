<template>
  <div class="space-y-6 max-w-7xl mx-auto font-sans">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          Feature Toggles & Plan Gating
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Per-tenant feature flags controlling UI visibility and API endpoint access (Super-Admin / Owner)
        </p>
      </div>
      <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-amber-100 text-amber-800 dark:bg-amber-500/10 dark:text-amber-400 border border-amber-200 dark:border-amber-800">
        {{ features.filter(f => f.enabled).length }} / {{ features.length }} Enabled
      </span>
    </div>

    <!-- Features Grid -->
    <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
      <div
        v-for="f in features"
        :key="f.key"
        class="bg-white dark:bg-slate-900 rounded-2xl border p-5 transition-all shadow-sm flex flex-col justify-between"
        :class="f.enabled ? 'border-amber-200 dark:border-amber-500/30' : 'border-gray-200 dark:border-slate-800 opacity-70'"
      >
        <div class="space-y-2">
          <div class="flex items-center justify-between">
            <span class="font-mono text-xs font-bold text-amber-600 dark:text-amber-400 uppercase tracking-wider">
              {{ f.key }}
            </span>
            <!-- Toggle Switch -->
            <button
              @click="toggleFeature(f)"
              class="relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 ease-in-out focus:outline-none"
              :class="f.enabled ? 'bg-amber-500' : 'bg-gray-300 dark:bg-slate-700'"
            >
              <span
                class="pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow ring-0 transition duration-200 ease-in-out"
                :class="f.enabled ? 'translate-x-5' : 'translate-x-0'"
              />
            </button>
          </div>
          <h4 class="font-bold text-sm text-gray-900 dark:text-white">{{ f.title }}</h4>
          <p class="text-xs text-gray-500 dark:text-slate-400">{{ f.description }}</p>
        </div>

        <div v-if="f.limitValue !== undefined" class="mt-4 pt-3 border-t border-gray-100 dark:border-slate-800 flex items-center justify-between text-xs">
          <span class="text-gray-500">Configured Limit:</span>
          <span class="font-mono font-bold text-gray-900 dark:text-white">{{ f.limitValue }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useTenantStore } from '../stores/tenant'
import axios from 'axios'

const tenantStore = useTenantStore()

const features = ref([
  { key: 'GOLD_SCHEMES', title: 'Gold Savings Schemes', description: 'Unlimited chit plans, instalments, and vouchers', enabled: true },
  { key: 'DIGI_GOLD', title: 'Digi Gold Investments', description: 'Digital gold vault holdings, buy and sell', enabled: true },
  { key: 'DIGI_SILVER', title: 'Digi Silver Investments', description: 'Digital silver holdings and SIP', enabled: true },
  { key: 'RATE_ALERTS', title: 'Live Rate Alerts', description: 'Daily rates ticker and customer target price alerts', enabled: true },
  { key: 'ECOMMERCE', title: 'E-Commerce Storefront', description: 'Digital catalogue, cart, and doorstep deliveries', enabled: true },
  { key: 'VIRTUAL_TRYON', title: 'AR Virtual Try-On', description: 'Camera face mesh and hand jewel try-on overlays', enabled: true },
  { key: 'AGENT_COLLECTION', title: 'Field Agent App', description: 'Doorstep scheme collection and daily route reconciliation', enabled: true },
  { key: 'BLUETOOTH_PRINT', title: 'Bluetooth Thermal Print', description: '58mm and 80mm ESC/POS instant receipts', enabled: true },
  { key: 'WHATSAPP', title: 'WhatsApp Alerts', description: 'Instant payment receipts and reminder broadcasts', enabled: true },
  { key: 'SMS', title: 'DLT SMS Alerts', description: 'DLT transactional OTP and follow-up SMS', enabled: true },
  { key: 'EMAIL', title: 'Email Notifications', description: 'Customer transaction summaries and reports', enabled: true },
  { key: 'PUSH', title: 'FCM Push Notifications', description: 'Promotional push and festive offers', enabled: true },
  { key: 'EMI', title: 'Instalment / EMI Plans', description: 'In-house purchase split payments', enabled: true },
  { key: 'LOYALTY', title: 'Loyalty Rewards Points', description: 'Spend-to-earn points ledger and discounts', enabled: true },
  { key: 'GIFT_INVENTORY', title: 'Gift Inventory & Receipts', description: 'Joining and maturity gifts issuance receipts', enabled: true },
  { key: 'INCENTIVES', title: 'Staff Incentives & Slabs', description: 'Commission tracking for agents and counter sales', enabled: true },
  { key: 'TAG_PRINT', title: 'Jewellery Tag Barcoding', description: 'Label print templates for Code128 and QR', enabled: true },
  { key: 'GST_INVOICING', title: 'GST Billing Engine', description: 'CGST/SGST/IGST breakdown and sequential numbering', enabled: true },
  { key: 'AI_INSIGHTS', title: 'AI Jeweller Dashboard', description: 'Rule-based and LLM business growth suggestions', enabled: true },
  { key: 'BULK_MESSAGING', title: 'Bulk Marketing Campaigns', description: 'Audience segment messaging', enabled: true },
  { key: 'PRODUCT_LIMIT', title: 'Product Listing Limit', description: 'Maximum active items in storefront catalog', enabled: true, limitValue: 200 }
])

const toggleFeature = async (f) => {
  f.enabled = !f.enabled
  try {
    await axios.put(`/api/v1/super-admin/tenants/${tenantStore.currentTenant.id}/features`, {
      featureKey: f.key,
      enabled: f.enabled,
      limitValue: f.limitValue
    })
  } catch (_) {}
}
</script>
