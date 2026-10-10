<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Headphones class="w-7 h-7 text-amber-500" />
          Customer Support & Helpdesk
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Manage omnichannel customer inquiries, resolve scheme/billing issues within SLA, and curate in-app FAQs.
        </p>
      </div>

      <!-- Quick Stats Pill -->
      <div class="flex items-center gap-2">
        <button
          @click="loadData"
          class="flex items-center gap-2 px-3.5 py-2 text-xs font-semibold rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 text-gray-700 dark:text-slate-300 hover:bg-gray-50 dark:hover:bg-slate-800 shadow-sm transition-colors"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh
        </button>
      </div>
    </div>

    <!-- Stat Highlights -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-amber-50 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400 flex items-center justify-center font-bold">
          <Ticket class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Open Tickets</div>
          <div class="text-xl font-bold text-gray-900 dark:text-white">{{ stats.open }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400 flex items-center justify-center font-bold">
          <AlertCircle class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Urgent / High Priority</div>
          <div class="text-xl font-bold text-rose-600 dark:text-rose-400">{{ stats.urgent }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 flex items-center justify-center font-bold">
          <CheckCircle2 class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Resolved This Month</div>
          <div class="text-xl font-bold text-emerald-600 dark:text-emerald-400">{{ stats.resolved }}</div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex items-center gap-4">
        <div class="w-12 h-12 rounded-xl bg-blue-50 dark:bg-blue-950/40 text-blue-600 dark:text-blue-400 flex items-center justify-center font-bold">
          <Clock class="w-6 h-6" />
        </div>
        <div>
          <div class="text-xs text-gray-500 dark:text-slate-400 font-medium">Avg SLA Resolution</div>
          <div class="text-xl font-bold text-gray-900 dark:text-white">96.8%</div>
        </div>
      </div>
    </div>

    <!-- Navigation Tabs -->
    <div class="flex items-center gap-2 border-b border-gray-200 dark:border-slate-800 pb-2">
      <button
        @click="activeTab = 'tickets'"
        class="px-4 py-2 text-xs font-bold rounded-xl transition-colors flex items-center gap-2"
        :class="activeTab === 'tickets' ? 'bg-amber-500 text-slate-950 shadow-sm' : 'text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800'"
      >
        <Ticket class="w-4 h-4" />
        Tickets & Conversations
      </button>
      <button
        @click="activeTab = 'faqs'"
        class="px-4 py-2 text-xs font-bold rounded-xl transition-colors flex items-center gap-2"
        :class="activeTab === 'faqs' ? 'bg-amber-500 text-slate-950 shadow-sm' : 'text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800'"
      >
        <HelpCircle class="w-4 h-4" />
        In-App FAQs & Help Center
      </button>
      <button
        @click="activeTab = 'privacy'"
        class="px-4 py-2 text-xs font-bold rounded-xl transition-colors flex items-center gap-2"
        :class="activeTab === 'privacy' ? 'bg-amber-500 text-slate-950 shadow-sm' : 'text-gray-600 dark:text-slate-400 hover:bg-gray-100 dark:hover:bg-slate-800'"
      >
        <ShieldCheck class="w-4 h-4" />
        DPDP 2023 Privacy Requests
      </button>
    </div>

    <!-- TAB 1: TICKETS SPLIT PANE -->
    <div v-if="activeTab === 'tickets'" class="grid grid-cols-1 lg:grid-cols-12 gap-6 min-h-[600px]">
      <!-- Left Column: Tickets List -->
      <div class="lg:col-span-5 bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm flex flex-col gap-4">
        <!-- Search and Filter Bar -->
        <div class="flex items-center gap-2">
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search ticket #, subject, customer..."
            class="flex-1 bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl px-3 py-2 text-xs text-gray-900 dark:text-white focus:outline-none focus:ring-1 focus:ring-amber-500"
          />
          <select
            v-model="statusFilter"
            class="bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl px-2.5 py-2 text-xs font-semibold text-gray-700 dark:text-slate-300 focus:outline-none focus:ring-1 focus:ring-amber-500"
          >
            <option value="">ALL STATUS</option>
            <option value="OPEN">OPEN</option>
            <option value="IN_PROGRESS">IN PROGRESS</option>
            <option value="WAITING_ON_CUSTOMER">WAITING</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
          </select>
        </div>

        <!-- Ticket Cards List -->
        <div class="flex-1 overflow-y-auto space-y-2 pr-1 max-h-[550px]">
          <div v-if="filteredTickets.length === 0" class="py-16 text-center text-xs text-gray-400">
            No support tickets match the selected filters.
          </div>
          <div
            v-for="t in filteredTickets"
            :key="t.id"
            @click="selectTicket(t)"
            class="p-3.5 rounded-xl border transition-all cursor-pointer text-left"
            :class="[
              selectedTicket?.id === t.id
                ? 'border-amber-500 bg-amber-50/50 dark:bg-amber-950/20 shadow-sm'
                : 'border-gray-100 dark:border-slate-800 hover:border-gray-300 dark:hover:border-slate-700 bg-gray-50/30 dark:bg-slate-800/20'
            ]"
          >
            <div class="flex items-center justify-between gap-2 mb-1.5">
              <span class="font-mono text-xs font-bold text-amber-600 dark:text-amber-400">
                #{{ t.ticketNumber }}
              </span>
              <div class="flex items-center gap-1.5">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="getPriorityClass(t.priority)"
                >
                  {{ t.priority }}
                </span>
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="getStatusClass(t.status)"
                >
                  {{ t.status }}
                </span>
              </div>
            </div>

            <div class="font-semibold text-xs text-gray-900 dark:text-white line-clamp-1 mb-1">
              {{ t.subject }}
            </div>

            <div class="flex items-center justify-between text-[11px] text-gray-500 dark:text-slate-400">
              <span class="truncate max-w-[150px] font-medium">{{ t.customerName || 'Guest' }}</span>
              <span class="font-mono">{{ formatSla(t.slaDueAt) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Column: Ticket Conversation & Details -->
      <div class="lg:col-span-7 bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl p-5 shadow-sm flex flex-col justify-between">
        <div v-if="!selectedTicket" class="flex-1 flex flex-col items-center justify-center text-center p-8 text-gray-400">
          <MessageSquare class="w-12 h-12 text-gray-300 dark:text-slate-700 mb-3" />
          <p class="text-sm font-medium">Select a ticket from the left panel to inspect messages and reply.</p>
        </div>

        <div v-else class="flex-1 flex flex-col">
          <!-- Ticket Header -->
          <div class="border-b border-gray-100 dark:border-slate-800 pb-4 mb-4">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 mb-2">
              <div>
                <div class="flex items-center gap-2">
                  <span class="font-mono text-sm font-bold text-amber-600 dark:text-amber-400">#{{ selectedTicket.ticketNumber }}</span>
                  <span class="text-xs px-2 py-0.5 rounded bg-gray-100 dark:bg-slate-800 text-gray-600 dark:text-slate-300 font-semibold uppercase">
                    {{ selectedTicket.category }}
                  </span>
                </div>
                <h2 class="text-base font-bold text-gray-900 dark:text-white mt-1">
                  {{ selectedTicket.subject }}
                </h2>
              </div>

              <!-- Status Action Dropdown -->
              <div class="flex items-center gap-2">
                <select
                  v-model="selectedTicket.status"
                  @change="updateStatus"
                  class="bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl px-2.5 py-1.5 text-xs font-bold text-gray-800 dark:text-slate-200 focus:outline-none focus:ring-1 focus:ring-amber-500"
                >
                  <option value="OPEN">OPEN</option>
                  <option value="IN_PROGRESS">IN_PROGRESS</option>
                  <option value="WAITING_ON_CUSTOMER">WAITING_ON_CUSTOMER</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="CLOSED">CLOSED</option>
                </select>
              </div>
            </div>

            <!-- Customer Meta Info -->
            <div class="flex flex-wrap items-center gap-4 text-xs text-gray-500 dark:text-slate-400 pt-1">
              <span><strong>Customer:</strong> {{ selectedTicket.customerName }} ({{ selectedTicket.customerPhone || 'N/A' }})</span>
              <span><strong>SLA Target:</strong> {{ formatDate(selectedTicket.slaDueAt) }}</span>
              <span v-if="selectedTicket.satisfactionRating">
                <strong>CSAT:</strong> {{ '⭐'.repeat(selectedTicket.satisfactionRating) }}
              </span>
            </div>
          </div>

          <!-- Conversation Message Stream -->
          <div class="flex-1 overflow-y-auto space-y-3 pr-1 max-h-[360px] mb-4">
            <!-- Initial Problem Description -->
            <div class="p-3.5 rounded-xl bg-gray-50 dark:bg-slate-800/40 border border-gray-100 dark:border-slate-800 text-xs">
              <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 mb-1">
                <span class="font-bold text-gray-800 dark:text-slate-200">{{ selectedTicket.customerName }} (Initial Ticket)</span>
                <span>{{ formatDate(selectedTicket.createdAt) }}</span>
              </div>
              <p class="text-gray-700 dark:text-slate-300 leading-relaxed whitespace-pre-wrap">
                {{ selectedTicket.description }}
              </p>
            </div>

            <!-- Follow-up messages -->
            <div
              v-for="msg in selectedTicket.messages"
              :key="msg.id"
              class="p-3.5 rounded-xl text-xs"
              :class="[
                msg.senderType === 'STAFF'
                  ? 'bg-amber-50/70 dark:bg-amber-950/20 border border-amber-200/50 dark:border-amber-900/40 ml-4'
                  : 'bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 mr-4'
              ]"
            >
              <div class="flex items-center justify-between mb-1">
                <span class="font-bold" :class="msg.senderType === 'STAFF' ? 'text-amber-700 dark:text-amber-400' : 'text-gray-800 dark:text-slate-200'">
                  {{ msg.senderName || msg.senderType }}
                </span>
                <span class="text-[10px] text-gray-400">{{ formatDate(msg.createdAt) }}</span>
              </div>
              <p class="text-gray-700 dark:text-slate-300 leading-relaxed whitespace-pre-wrap">
                {{ msg.message }}
              </p>
            </div>
          </div>

          <!-- Canned Responses Quick Chips -->
          <div class="mb-3">
            <div class="text-[11px] font-semibold text-gray-500 dark:text-slate-400 mb-1.5 flex items-center gap-1">
              <Zap class="w-3.5 h-3.5 text-amber-500" />
              Canned Responses:
            </div>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="canned in cannedResponses"
                :key="canned"
                @click="replyText = canned"
                class="px-2.5 py-1 rounded-lg text-[10px] bg-gray-100 dark:bg-slate-800 hover:bg-amber-100 dark:hover:bg-amber-950/40 text-gray-700 dark:text-slate-300 hover:text-amber-700 transition-colors"
              >
                {{ canned }}
              </button>
            </div>
          </div>

          <!-- Reply Composer -->
          <div class="space-y-2 pt-2 border-t border-gray-100 dark:border-slate-800">
            <textarea
              v-model="replyText"
              rows="3"
              placeholder="Type customer reply here..."
              class="w-full bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-3 text-xs text-gray-900 dark:text-white focus:outline-none focus:ring-1 focus:ring-amber-500 resize-none"
            ></textarea>
            <div class="flex items-center justify-between">
              <span class="text-[10px] text-gray-400">Customer will be alerted via SMS & in-app inbox.</span>
              <button
                @click="sendReply"
                :disabled="!replyText.trim() || sendingReply"
                class="px-4 py-2 bg-amber-500 hover:bg-amber-600 disabled:opacity-50 text-slate-950 font-bold text-xs rounded-xl flex items-center gap-1.5 shadow-sm transition-all"
              >
                <Send class="w-3.5 h-3.5" />
                Send Reply
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- TAB 2: IN-APP FAQS MANAGEMENT -->
    <div v-else-if="activeTab === 'faqs'" class="space-y-4">
      <div class="flex items-center justify-between">
        <div class="text-xs text-gray-500 dark:text-slate-400">
          FAQs are displayed instantly in customer Flutter mobile apps and web portals.
        </div>
        <button
          @click="openAddFaqModal"
          class="px-3.5 py-2 bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold text-xs rounded-xl flex items-center gap-1.5 shadow-sm transition-all"
        >
          <Plus class="w-4 h-4" />
          Add FAQ Entry
        </button>
      </div>

      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden divide-y divide-gray-100 dark:divide-slate-800">
        <div v-if="faqs.length === 0" class="p-12 text-center text-xs text-gray-400">
          No FAQs configured yet. Click above to add customer questions.
        </div>
        <div
          v-for="faq in faqs"
          :key="faq.id"
          class="p-4 hover:bg-gray-50/50 dark:hover:bg-slate-800/30 transition-colors flex items-start justify-between gap-4"
        >
          <div class="space-y-1">
            <div class="flex items-center gap-2">
              <span class="px-2 py-0.5 rounded text-[10px] font-bold bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-400">
                {{ faq.category }}
              </span>
              <span class="text-xs font-semibold text-gray-400">Order #{{ faq.displayOrder }}</span>
            </div>
            <h3 class="font-bold text-sm text-gray-900 dark:text-white">{{ faq.question }}</h3>
            <p class="text-xs text-gray-600 dark:text-slate-300 leading-relaxed">{{ faq.answer }}</p>
          </div>
          <button
            @click="deleteFaq(faq.id)"
            class="p-2 text-gray-400 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/30 rounded-lg transition-colors"
            title="Delete FAQ"
          >
            <Trash2 class="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>

    <!-- TAB 3: DPDP ACT 2023 PRIVACY REQUESTS -->
    <div v-else-if="activeTab === 'privacy'" class="space-y-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
        <div class="p-4 border-b border-gray-100 dark:border-slate-800">
          <h2 class="text-sm font-bold text-gray-900 dark:text-white">Customer Data Rights Log (DPDP Act 2023 & GDPR)</h2>
          <p class="text-xs text-gray-500 dark:text-slate-400 mt-0.5">
            Process requests for customer ledger data exports and account erasure within statutory deadlines.
          </p>
        </div>

        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="border-b border-gray-100 dark:border-slate-800 bg-gray-50/50 dark:bg-slate-800/30 font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
                <th class="py-3 px-4">Request ID</th>
                <th class="py-3 px-4">Customer ID</th>
                <th class="py-3 px-4">Request Type</th>
                <th class="py-3 px-4">Status</th>
                <th class="py-3 px-4">Requested At</th>
                <th class="py-3 px-4 text-right">Compliance Action</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
              <tr v-if="privacyRequests.length === 0" class="text-center">
                <td colspan="6" class="py-12 text-gray-400">
                  No pending DPDP privacy or data export requests.
                </td>
              </tr>
              <tr v-for="req in privacyRequests" :key="req.id" class="hover:bg-gray-50/50 dark:hover:bg-slate-800/30">
                <td class="py-3 px-4 font-mono font-medium text-amber-600 dark:text-amber-400">
                  {{ req.id.substring(0, 8) }}...
                </td>
                <td class="py-3 px-4 font-mono">{{ req.customerId }}</td>
                <td class="py-3 px-4">
                  <span class="px-2 py-0.5 rounded-full font-bold text-[10px]" :class="req.requestType === 'EXPORT_DATA' ? 'bg-blue-50 text-blue-700' : 'bg-rose-50 text-rose-700'">
                    {{ req.requestType }}
                  </span>
                </td>
                <td class="py-3 px-4">
                  <span class="px-2 py-0.5 rounded-full font-bold text-[10px]" :class="req.status === 'COMPLETED' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'">
                    {{ req.status }}
                  </span>
                </td>
                <td class="py-3 px-4 text-gray-500">{{ formatDate(req.requestedAt) }}</td>
                <td class="py-3 px-4 text-right">
                  <button
                    v-if="req.status === 'PENDING'"
                    @click="processPrivacyRequest(req.id, true)"
                    class="px-2.5 py-1 rounded-lg bg-emerald-500 hover:bg-emerald-600 text-white font-bold text-[10px]"
                  >
                    Execute & Complete
                  </button>
                  <span v-else class="text-gray-400 text-[10px]">Processed</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ADD FAQ MODAL -->
    <div
      v-if="showFaqModal"
      class="fixed inset-0 bg-slate-950/60 backdrop-blur-sm z-50 flex items-center justify-center p-4"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl shadow-xl w-full max-w-lg p-6 space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h2 class="text-base font-bold text-gray-900 dark:text-white">Add New Knowledge Base FAQ</h2>
          <button @click="showFaqModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3 text-xs">
          <div>
            <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Category</label>
            <select v-model="newFaq.category" class="w-full bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5">
              <option value="GENERAL">GENERAL</option>
              <option value="SCHEME_PASSBOOK">SCHEME_PASSBOOK</option>
              <option value="PAYMENTS">PAYMENTS</option>
              <option value="KYC">KYC</option>
              <option value="JEWELLERY_PURCHASE">JEWELLERY_PURCHASE</option>
            </select>
          </div>

          <div>
            <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Question</label>
            <input v-model="newFaq.question" type="text" placeholder="e.g. How do I redeem my matured gold chit?" class="w-full bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 text-xs" />
          </div>

          <div>
            <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Answer</label>
            <textarea v-model="newFaq.answer" rows="4" placeholder="Provide clear instructions for customer..." class="w-full bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 text-xs resize-none"></textarea>
          </div>

          <div>
            <label class="block font-semibold text-gray-700 dark:text-slate-300 mb-1">Display Order</label>
            <input v-model.number="newFaq.displayOrder" type="number" class="w-24 bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-xl p-2.5 text-xs" />
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 pt-2">
          <button @click="showFaqModal = false" class="px-4 py-2 text-xs font-semibold text-gray-500 hover:bg-gray-100 rounded-xl">Cancel</button>
          <button @click="saveFaq" :disabled="!newFaq.question || !newFaq.answer" class="px-5 py-2 bg-amber-500 hover:bg-amber-600 disabled:opacity-50 text-slate-950 font-bold text-xs rounded-xl shadow-sm">Save FAQ</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'
import {
  Headphones,
  RefreshCw,
  Ticket,
  AlertCircle,
  CheckCircle2,
  Clock,
  HelpCircle,
  ShieldCheck,
  MessageSquare,
  Zap,
  Send,
  Plus,
  Trash2,
  X
} from 'lucide-vue-next'

const loading = ref(false)
const activeTab = ref('tickets')
const tickets = ref([])
const faqs = ref([])
const privacyRequests = ref([])
const selectedTicket = ref(null)
const searchQuery = ref('')
const statusFilter = ref('')
const replyText = ref('')
const sendingReply = ref(false)
const showFaqModal = ref(false)

const newFaq = ref({
  category: 'GENERAL',
  question: '',
  answer: '',
  displayOrder: 1
})

const cannedResponses = [
  'Payment received and verified against bank gateway.',
  'Your gold chit passbook is synced with the backend ledger.',
  'Your KYC documents have been approved.',
  'Our store manager will reach out to schedule gold delivery.'
]

const stats = computed(() => {
  const open = tickets.value.filter(t => t.status === 'OPEN' || t.status === 'IN_PROGRESS').length
  const urgent = tickets.value.filter(t => t.priority === 'URGENT' || t.priority === 'HIGH').length
  const resolved = tickets.value.filter(t => t.status === 'RESOLVED' || t.status === 'CLOSED').length
  return { open, urgent, resolved }
})

const filteredTickets = computed(() => {
  return tickets.value.filter(t => {
    const matchesStatus = !statusFilter.value || t.status === statusFilter.value
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      t.ticketNumber?.toLowerCase().includes(query) ||
      t.subject?.toLowerCase().includes(query) ||
      t.customerName?.toLowerCase().includes(query)
    return matchesStatus && matchesSearch
  })
})

const loadData = async () => {
  loading.value = true
  try {
    const [tRes, fRes, pRes] = await Promise.all([
      axios.get('/api/v1/support/tickets?page=0&size=50'),
      axios.get('/api/v1/support/faqs'),
      axios.get('/api/v1/support/privacy/requests')
    ])
    if (tRes.data?.success) {
      tickets.value = tRes.data.data?.items || []
      if (selectedTicket.value) {
        selectedTicket.value = tickets.value.find(t => t.id === selectedTicket.value.id) || null
      }
    }
    if (fRes.data?.success) {
      faqs.value = fRes.data.data || []
    }
    if (pRes.data?.success) {
      privacyRequests.value = pRes.data.data || []
    }
  } catch (err) {
    console.error('Failed to load support data', err)
  } finally {
    loading.value = false
  }
}

const selectTicket = async (t) => {
  try {
    const res = await axios.get(`/api/v1/support/tickets/${t.id}`)
    if (res.data?.success) {
      selectedTicket.value = res.data.data
    } else {
      selectedTicket.value = t
    }
  } catch {
    selectedTicket.value = t
  }
}

const sendReply = async () => {
  if (!replyText.value.trim() || !selectedTicket.value) return
  sendingReply.value = true
  try {
    const res = await axios.post(`/api/v1/support/tickets/${selectedTicket.value.id}/messages`, {
      message: replyText.value.trim()
    }, {
      params: { senderType: 'STAFF', senderName: 'Support Agent' }
    })
    if (res.data?.success) {
      selectedTicket.value = res.data.data
      replyText.value = ''
      await loadData()
    }
  } catch (err) {
    console.error('Failed to send reply', err)
  } finally {
    sendingReply.value = false
  }
}

const updateStatus = async () => {
  if (!selectedTicket.value) return
  try {
    await axios.put(`/api/v1/support/tickets/${selectedTicket.value.id}/status`, null, {
      params: { status: selectedTicket.value.status }
    })
    await loadData()
  } catch (err) {
    console.error('Failed to update ticket status', err)
  }
}

const openAddFaqModal = () => {
  newFaq.value = {
    category: 'GENERAL',
    question: '',
    answer: '',
    displayOrder: faqs.value.length + 1
  }
  showFaqModal.value = true
}

const saveFaq = async () => {
  try {
    await axios.post('/api/v1/support/faqs', newFaq.value)
    showFaqModal.value = false
    await loadData()
  } catch (err) {
    console.error('Failed to save FAQ', err)
  }
}

const deleteFaq = async (id) => {
  if (!confirm('Are you sure you want to delete this FAQ entry?')) return
  try {
    await axios.delete(`/api/v1/support/faqs/${id}`)
    await loadData()
  } catch (err) {
    console.error('Failed to delete FAQ', err)
  }
}

const processPrivacyRequest = async (id, approved) => {
  try {
    await axios.post(`/api/v1/support/privacy/requests/${id}/process`, null, {
      params: { approved }
    })
    await loadData()
  } catch (err) {
    console.error('Failed to process privacy request', err)
  }
}

const getPriorityClass = (priority) => {
  switch (priority) {
    case 'URGENT': return 'bg-rose-100 text-rose-700 dark:bg-rose-950/60 dark:text-rose-400 animate-pulse'
    case 'HIGH': return 'bg-amber-100 text-amber-800 dark:bg-amber-950/50 dark:text-amber-400'
    case 'LOW': return 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-400'
    default: return 'bg-blue-100 text-blue-800 dark:bg-blue-950/50 dark:text-blue-400'
  }
}

const getStatusClass = (status) => {
  switch (status) {
    case 'RESOLVED':
    case 'CLOSED':
      return 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/50 dark:text-emerald-400'
    case 'IN_PROGRESS':
      return 'bg-indigo-100 text-indigo-800 dark:bg-indigo-950/50 dark:text-indigo-400'
    case 'WAITING_ON_CUSTOMER':
      return 'bg-purple-100 text-purple-800 dark:bg-purple-950/50 dark:text-purple-400'
    default:
      return 'bg-amber-100 text-amber-800 dark:bg-amber-950/50 dark:text-amber-400'
  }
}

const formatSla = (iso) => {
  if (!iso) return 'No SLA'
  const diff = new Date(iso).getTime() - Date.now()
  if (diff <= 0) return '⚠️ SLA Breached'
  const hours = Math.floor(diff / (1000 * 60 * 60))
  return `${hours}h remaining`
}

const formatDate = (iso) => {
  if (!iso) return '—'
  return new Date(iso).toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  loadData()
})
</script>
