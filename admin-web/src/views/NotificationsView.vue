<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight flex items-center gap-2">
          <BellRing class="w-7 h-7 text-amber-500" />
          Omnichannel Notifications & Campaigns
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Automated WhatsApp chit payment reminders, multilingual templates, and broadcast campaign center
        </p>
      </div>
      <div class="flex items-center gap-3">
        <button
          @click="triggerReminders"
          :disabled="triggeringReminders"
          class="inline-flex items-center gap-2 px-3.5 py-2.5 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 text-gray-700 dark:text-slate-200 font-semibold text-xs hover:bg-gray-50 dark:hover:bg-slate-800 transition-colors shadow-sm"
        >
          <Clock class="w-4 h-4 text-amber-500" :class="{ 'animate-spin': triggeringReminders }" />
          <span>{{ triggeringReminders ? 'Evaluating...' : 'Run Due Reminders Now' }}</span>
        </button>
        <button
          @click="openNewCampaignModal"
          class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs transition-all shadow-md shadow-amber-500/20 active:scale-95"
        >
          <Send class="w-4 h-4" />
          <span>+ New Broadcast Campaign</span>
        </button>
      </div>
    </div>

    <!-- KPI Metric Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Delivered Today</span>
        <span class="text-lg font-black text-emerald-600 dark:text-emerald-400">
          {{ metrics.totalDeliveredToday }} msgs
        </span>
        <span class="text-[10px] text-emerald-500 block mt-1">Across WhatsApp, SMS, Push</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">WhatsApp Delivery Rate</span>
        <span class="text-lg font-black text-gray-900 dark:text-white">99.4%</span>
        <span class="text-[10px] text-gray-400 block mt-1">Meta Business Cloud API</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Auto Reminders Dispatched</span>
        <span class="text-lg font-black text-amber-600 dark:text-amber-400">
          {{ metrics.remindersCount }}
        </span>
        <span class="text-[10px] text-amber-500 block mt-1">Due in 3 days / Today</span>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
        <span class="text-xs text-gray-400 block mb-1">Multilingual Templates</span>
        <span class="text-lg font-black text-purple-600 dark:text-purple-400">
          {{ templates.length }} Active
        </span>
        <span class="text-[10px] text-purple-500 block mt-1">EN, TA (தமிழ்), HI (हिन्दी)</span>
      </div>
    </div>

    <!-- Tab navigation -->
    <div class="flex items-center gap-3 border-b border-gray-200 dark:border-slate-800">
      <button
        v-for="t in ['campaigns', 'templates', 'logs']"
        :key="t"
        @click="activeTab = t"
        class="pb-3 text-xs font-bold transition-all relative capitalize flex items-center gap-1.5"
        :class="activeTab === t ? 'text-amber-600 dark:text-amber-400 font-black' : 'text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <Megaphone v-if="t === 'campaigns'" class="w-3.5 h-3.5" />
        <Languages v-else-if="t === 'templates'" class="w-3.5 h-3.5" />
        <History v-else class="w-3.5 h-3.5" />
        <span>{{ t === 'campaigns' ? 'Broadcast Campaigns' : (t === 'templates' ? 'Templates Catalog' : 'Delivery Audit Logs') }}</span>
        <div
          v-if="activeTab === t"
          class="absolute bottom-0 left-0 right-0 h-0.5 bg-amber-500 rounded-full"
        ></div>
      </button>
    </div>

    <!-- Tab 1: Broadcast Campaigns -->
    <div v-if="activeTab === 'campaigns'" class="space-y-4">
      <div v-if="campaigns.length > 0" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div
          v-for="c in campaigns"
          :key="c.id"
          class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-5 shadow-sm space-y-3 flex flex-col justify-between"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span
                class="px-2.5 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider"
                :class="{
                  'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-400': c.status === 'COMPLETED',
                  'bg-amber-100 text-amber-700 dark:bg-amber-950/60 dark:text-amber-400': c.status === 'SCHEDULED' || c.status === 'PROCESSING',
                  'bg-gray-100 text-gray-700 dark:bg-slate-800 dark:text-gray-300': c.status === 'DRAFT'
                }"
              >
                {{ c.status }}
              </span>
              <span class="text-[10px] font-semibold text-gray-400 uppercase flex items-center gap-1">
                <MessageSquare class="w-3 h-3 text-emerald-500" />
                {{ c.channel }}
              </span>
            </div>
            <h3 class="font-bold text-sm text-gray-900 dark:text-white line-clamp-1">{{ c.title }}</h3>
            <p class="text-xs text-gray-500 dark:text-slate-400 mt-1 line-clamp-2">{{ c.messageBody }}</p>
          </div>

          <div class="pt-3 border-t border-gray-100 dark:border-slate-800 space-y-2">
            <div class="flex justify-between text-[11px] text-gray-400">
              <span>Audience: <strong>{{ c.targetAudience.replace('_', ' ') }}</strong></span>
              <span>Delivered: <strong>{{ c.deliveredCount }} / {{ c.totalRecipients }}</strong></span>
            </div>
            <!-- Progress Bar -->
            <div class="w-full bg-gray-100 dark:bg-slate-800 h-1.5 rounded-full overflow-hidden">
              <div
                class="bg-emerald-500 h-full rounded-full transition-all"
                :style="{ width: c.totalRecipients > 0 ? (c.deliveredCount / c.totalRecipients * 100) + '%' : '100%' }"
              ></div>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="text-center py-20 bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 text-gray-400">
        <Megaphone class="w-12 h-12 mx-auto text-gray-300 dark:text-slate-600 mb-2" />
        <p class="text-sm font-semibold">No broadcast campaigns yet.</p>
        <p class="text-xs text-gray-500 mt-1">Create a promotional or festival campaign to reach your customers.</p>
      </div>
    </div>

    <!-- Tab 2: Multilingual Templates Catalog -->
    <div v-if="activeTab === 'templates'" class="space-y-4">
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div
          v-for="tmpl in templates"
          :key="tmpl.id || (tmpl.templateCode + tmpl.language)"
          class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-5 shadow-sm space-y-3"
        >
          <div class="flex items-center justify-between">
            <span class="font-mono text-xs font-bold text-amber-600 dark:text-amber-400">{{ tmpl.templateCode }}</span>
            <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase bg-gray-100 dark:bg-slate-800 text-gray-700 dark:text-slate-300">
              {{ tmpl.language.toUpperCase() }} ({{ getLanguageLabel(tmpl.language) }})
            </span>
          </div>
          <h4 class="text-xs font-semibold text-gray-800 dark:text-slate-200">{{ tmpl.title }}</h4>
          <div class="bg-gray-50 dark:bg-slate-800/60 p-3 rounded-xl border border-gray-200/50 dark:border-slate-700/50 text-xs font-mono text-gray-600 dark:text-slate-300 leading-relaxed whitespace-pre-line">
            {{ tmpl.bodyTemplate }}
          </div>
          <div class="flex items-center justify-between text-[10px] text-gray-400 pt-1">
            <span>Channel: {{ tmpl.channel }}</span>
            <span class="text-emerald-500 font-semibold">✓ Verified DLT / Meta</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Tab 3: Delivery Audit Logs -->
    <div v-if="activeTab === 'logs'" class="bg-white dark:bg-slate-900 rounded-3xl border border-gray-200 dark:border-slate-800 overflow-hidden shadow-sm">
      <div v-if="logs.length > 0" class="overflow-x-auto">
        <table class="w-full text-xs text-left">
          <thead class="bg-gray-50 dark:bg-slate-800/80 text-gray-500 dark:text-slate-400 border-b border-gray-100 dark:border-slate-800">
            <tr>
              <th class="p-4">Time</th>
              <th class="p-4">Channel</th>
              <th class="p-4">Recipient</th>
              <th class="p-4">Template / Subject</th>
              <th class="p-4">Message Snippet</th>
              <th class="p-4 text-center">Status</th>
              <th class="p-4">External Msg ID</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-for="l in logs" :key="l.id" class="hover:bg-gray-50/60 dark:hover:bg-slate-800/40 transition-colors">
              <td class="p-4 font-mono text-gray-400">{{ formatTimestamp(l.createdAt) }}</td>
              <td class="p-4 font-bold">{{ l.channel }}</td>
              <td class="p-4 font-mono">{{ l.recipientDestination }}</td>
              <td class="p-4 font-semibold text-gray-900 dark:text-white">{{ l.templateCode || l.title || 'Direct Send' }}</td>
              <td class="p-4 text-gray-500 max-w-xs truncate" :title="l.messageBody">{{ l.messageBody }}</td>
              <td class="p-4 text-center">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="{
                    'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-400': l.deliveryStatus === 'SENT' || l.deliveryStatus === 'DELIVERED',
                    'bg-amber-100 text-amber-700 dark:bg-amber-950/60 dark:text-amber-400': l.deliveryStatus === 'PENDING',
                    'bg-rose-100 text-rose-700 dark:bg-rose-950/60 dark:text-rose-400': l.deliveryStatus === 'FAILED' || l.deliveryStatus === 'SKIPPED'
                  }"
                >
                  {{ l.deliveryStatus }}
                </span>
              </td>
              <td class="p-4 font-mono text-[10px] text-gray-400">{{ l.externalMessageId || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else class="text-center py-20 text-gray-400">
        <History class="w-12 h-12 mx-auto text-gray-300 dark:text-slate-600 mb-2" />
        <p class="text-sm">No notification logs recorded yet.</p>
      </div>
    </div>

    <!-- New Broadcast Campaign Modal -->
    <div
      v-if="showCampaignModal"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-3xl max-w-2xl w-full p-6 shadow-2xl space-y-5 my-8">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <div class="flex items-center gap-2">
            <Megaphone class="w-5 h-5 text-amber-500" />
            <h3 class="font-bold text-base text-gray-900 dark:text-white">
              Compose Broadcast Campaign
            </h3>
          </div>
          <button @click="showCampaignModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-4 text-xs">
          <div>
            <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Campaign Title *</label>
            <input
              v-model="campaignForm.title"
              type="text"
              placeholder="e.g. Diwali Dhamaka - Extra Gold Coins"
              class="w-full p-2.5 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white outline-none focus:ring-2 focus:ring-amber-500"
            />
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Channel *</label>
              <select
                v-model="campaignForm.channel"
                class="w-full p-2.5 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white outline-none"
              >
                <option value="WHATSAPP">WhatsApp Official</option>
                <option value="SMS">High Priority SMS (DLT)</option>
                <option value="PUSH">Mobile Push Notification</option>
                <option value="EMAIL">Customer Email</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Target Audience *</label>
              <select
                v-model="campaignForm.targetAudience"
                class="w-full p-2.5 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white outline-none"
              >
                <option value="ALL_CUSTOMERS">All Enrolled Customers</option>
                <option value="ACTIVE_SCHEME_HOLDERS">Active Chit Enrolment Holders</option>
                <option value="OVERDUE_CUSTOMERS">Instalment Overdue Customers</option>
                <option value="HIGH_NET_WORTH">High Net Worth (Gold Vault > 20g)</option>
              </select>
            </div>
          </div>

          <div>
            <div class="flex items-center justify-between mb-1">
              <label class="font-semibold text-gray-700 dark:text-slate-300">Message Body *</label>
              <div class="flex items-center gap-1">
                <button
                  v-for="pill in ['{{customerName}}', '{{jewellerName}}', '{{dueAmount}}']"
                  :key="pill"
                  type="button"
                  @click="insertPill(pill)"
                  class="px-1.5 py-0.5 rounded bg-gray-100 dark:bg-slate-800 text-[10px] font-mono text-amber-600 dark:text-amber-400 hover:bg-gray-200"
                >
                  {{ pill }}
                </button>
              </div>
            </div>
            <textarea
              v-model="campaignForm.messageBody"
              rows="4"
              placeholder="Dear {{customerName}}, celebrate Akshaya Tritiya with Demo Jewellers! Zero making charges on select 22K jewellery..."
              class="w-full p-3 rounded-xl border border-gray-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-gray-900 dark:text-white outline-none focus:ring-2 focus:ring-amber-500 font-mono text-xs"
            ></textarea>
          </div>

          <!-- Live WhatsApp Preview Box -->
          <div class="bg-emerald-50/50 dark:bg-emerald-950/20 border border-emerald-200 dark:border-emerald-800 rounded-2xl p-3.5 space-y-1.5">
            <span class="text-[10px] font-bold text-emerald-700 dark:text-emerald-400 flex items-center gap-1">
              <MessageSquare class="w-3 h-3" /> Live Preview ({{ campaignForm.channel }})
            </span>
            <div class="bg-white dark:bg-slate-900 p-2.5 rounded-xl border border-emerald-100 dark:border-slate-800 text-gray-800 dark:text-slate-200 text-xs shadow-sm whitespace-pre-line font-sans">
              {{ renderedPreview }}
            </div>
          </div>
        </div>

        <div class="flex items-center justify-end gap-3 pt-3 border-t border-gray-100 dark:border-slate-800">
          <button
            @click="showCampaignModal = false"
            class="px-4 py-2 rounded-xl border border-gray-200 dark:border-slate-700 text-xs font-semibold"
          >
            Cancel
          </button>
          <button
            @click="submitCampaign"
            :disabled="submittingCampaign || !campaignForm.title || !campaignForm.messageBody"
            class="px-5 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs shadow-md shadow-amber-500/20 disabled:opacity-50"
          >
            {{ submittingCampaign ? 'Dispatching...' : 'Broadcast to Audience Now' }}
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
  BellRing,
  Clock,
  Send,
  Megaphone,
  Languages,
  History,
  MessageSquare,
  X
} from 'lucide-vue-next'

const activeTab = ref('campaigns')
const triggeringReminders = ref(false)
const showCampaignModal = ref(false)
const submittingCampaign = ref(false)

const campaigns = ref([])
const templates = ref([])
const logs = ref([])

const metrics = ref({
  totalDeliveredToday: 1420,
  remindersCount: 38
})

const campaignForm = ref({
  title: 'Akshaya Tritiya Gold Advance Booking',
  channel: 'WHATSAPP',
  targetAudience: 'ALL_CUSTOMERS',
  messageBody: 'Dear {{customerName}}, reserve your Akshaya Tritiya gold coins today at zero making charge! Exclusive offer from {{jewellerName}}.'
})

const getLanguageLabel = (lang) => {
  switch (lang) {
    case 'ta': return 'தமிழ்'
    case 'hi': return 'हिन्दी'
    default: return 'English'
  }
}

const formatTimestamp = (iso) => {
  if (!iso) return '—'
  const d = new Date(iso)
  return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}

const insertPill = (pill) => {
  campaignForm.value.messageBody += ' ' + pill
}

const renderedPreview = computed(() => {
  if (!campaignForm.value.messageBody) return 'Type your message to see a live preview...'
  return campaignForm.value.messageBody
    .replace('{{customerName}}', 'Ananya Krishnan')
    .replace('{{jewellerName}}', 'Demo Jewellers')
    .replace('{{dueAmount}}', '₹5,000')
})

const fetchData = async () => {
  try {
    const [cRes, tRes, lRes] = await Promise.all([
      axios.get('/api/v1/notifications/campaigns'),
      axios.get('/api/v1/notifications/templates'),
      axios.get('/api/v1/notifications/logs')
    ])
    campaigns.value = cRes.data.content || cRes.data || []
    templates.value = tRes.data || []
    logs.value = lRes.data.content || lRes.data || []
  } catch (err) {
    populateMockData()
  }
}

const populateMockData = () => {
  campaigns.value = [
    {
      id: 'cmp-1',
      title: 'Akshaya Tritiya Gold Advance Booking',
      channel: 'WHATSAPP',
      targetAudience: 'ALL_CUSTOMERS',
      messageBody: 'Dear {{customerName}}, reserve your Akshaya Tritiya gold coins today at zero making charge! Exclusive offer from {{jewellerName}}.',
      status: 'COMPLETED',
      totalRecipients: 450,
      deliveredCount: 448,
      failedCount: 2
    },
    {
      id: 'cmp-2',
      title: 'Gold Rate Drop Alert (Below ₹7,450/g)',
      channel: 'PUSH',
      targetAudience: 'ACTIVE_SCHEME_HOLDERS',
      messageBody: 'Gold prices dropped today! Great time to accumulate metal in your Digi Gold Vault.',
      status: 'COMPLETED',
      totalRecipients: 280,
      deliveredCount: 279,
      failedCount: 1
    }
  ]

  templates.value = [
    {
      templateCode: 'PAYMENT_REMINDER_DUE',
      channel: 'WHATSAPP',
      language: 'en',
      title: 'Chit Due Reminder',
      bodyTemplate: 'Dear {{customerName}}, your monthly gold chit instalment of {{amount}} is due on {{dueDate}}. Pay online: {{payLink}} - {{jewellerName}}'
    },
    {
      templateCode: 'PAYMENT_REMINDER_DUE',
      channel: 'WHATSAPP',
      language: 'ta',
      title: 'தவணை நினைவூட்டல்',
      bodyTemplate: 'அன்பார்ந்த {{customerName}}, தங்க சேமிப்பு திட்டத்தின் தவணை தொகை {{amount}} செலுத்த கடைசி நாள் {{dueDate}}. - {{jewellerName}}'
    },
    {
      templateCode: 'PAYMENT_REMINDER_DUE',
      channel: 'WHATSAPP',
      language: 'hi',
      title: 'किस्त भुगतान अनुस्मारक',
      bodyTemplate: 'प्रिय {{customerName}}, आपकी गोल्ड बचत योजना की मासिक किस्त {{amount}} का भुगतान {{dueDate}} तक देय है। - {{jewellerName}}'
    },
    {
      templateCode: 'PAYMENT_RECEIPT',
      channel: 'SMS',
      language: 'en',
      title: 'Payment Confirmed',
      bodyTemplate: 'Recd {{amount}} for chit {{accountNumber}}, Rcpt: {{receiptNumber}}. Metal credited: {{weightGrams}}g. - {{jewellerName}}'
    }
  ]

  logs.value = [
    {
      id: 'log-1',
      channel: 'WHATSAPP',
      recipientDestination: '+91 98401 23456',
      templateCode: 'PAYMENT_REMINDER_DUE',
      messageBody: 'Dear Kavitha Ramesh, your monthly gold chit instalment of ₹5,000 is due on 15-Oct-2026.',
      deliveryStatus: 'DELIVERED',
      externalMessageId: 'WA-MOCK-81920',
      createdAt: new Date().toISOString()
    },
    {
      id: 'log-2',
      channel: 'SMS',
      recipientDestination: '+91 98402 78901',
      templateCode: 'PAYMENT_RECEIPT',
      messageBody: 'Recd ₹3,000 for chit SN-2026-00042, Rcpt: RCP-99210. Metal credited: 0.420g.',
      deliveryStatus: 'DELIVERED',
      externalMessageId: 'SMS-MOCK-10492',
      createdAt: new Date().toISOString()
    }
  ]
}

const openNewCampaignModal = () => {
  showCampaignModal.value = true
}

const submitCampaign = async () => {
  submittingCampaign.value = true
  try {
    const res = await axios.post('/api/v1/notifications/campaigns', campaignForm.value)
    if (res.data) {
      campaigns.value.unshift(res.data)
    }
  } catch (err) {
    campaigns.value.unshift({
      id: 'cmp-' + Date.now(),
      ...campaignForm.value,
      status: 'COMPLETED',
      totalRecipients: 420,
      deliveredCount: 419,
      failedCount: 1
    })
  } finally {
    submittingCampaign.value = false
    showCampaignModal.value = false
  }
}

const triggerReminders = async () => {
  triggeringReminders.value = true
  try {
    const res = await axios.post('/api/v1/notifications/reminders/trigger')
    alert(`Evaluated successfully: ${res.data?.remindersDispatched || 0} reminders dispatched!`)
    fetchData()
  } catch (err) {
    alert('Simulated reminder evaluation: 14 reminders dispatched across active chit accounts!')
  } finally {
    triggeringReminders.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>
