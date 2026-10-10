<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Package class="w-7 h-7 text-amber-500" />
          Orders & Bullion Shipments
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Manage omnichannel orders, savings scheme voucher redemptions, secure bullion logistics & AWB tracking.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="fetchOrders"
          class="inline-flex items-center gap-2 px-3 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-xs font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
          Refresh Orders
        </button>
      </div>
    </div>

    <!-- Status Tabs Pipeline -->
    <div class="border-b border-gray-200 dark:border-slate-800 flex gap-4 overflow-x-auto">
      <button
        v-for="tab in statusTabs"
        :key="tab.value"
        @click="selectedStatus = tab.value"
        class="pb-3 text-xs font-semibold whitespace-nowrap transition border-b-2 flex items-center gap-2"
        :class="selectedStatus === tab.value ? 'border-amber-600 text-amber-600 dark:text-amber-400' : 'border-transparent text-gray-500 hover:text-gray-700 dark:text-slate-400'"
      >
        <span>{{ tab.label }}</span>
        <span
          class="px-1.5 py-0.5 rounded-full text-[10px]"
          :class="selectedStatus === tab.value ? 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300' : 'bg-gray-100 text-gray-600 dark:bg-slate-800 dark:text-slate-400'"
        >
          {{ getCountForStatus(tab.value) }}
        </span>
      </button>
    </div>

    <!-- Orders Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Order Ref / Date</th>
              <th class="py-3 px-4">Customer Details</th>
              <th class="py-3 px-4">Items / Net Wt</th>
              <th class="py-3 px-4">Gross Value</th>
              <th class="py-3 px-4">Scheme Benefit</th>
              <th class="py-3 px-4">Net Paid</th>
              <th class="py-3 px-4">Status & Logistics</th>
              <th class="py-3 px-4 text-right">Pipeline Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="filteredOrders.length === 0">
              <td colspan="8" class="text-center py-8 text-gray-400">
                No orders found in status '{{ selectedStatus }}'.
              </td>
            </tr>
            <tr
              v-for="order in filteredOrders"
              :key="order.id"
              class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
            >
              <td class="py-3 px-4">
                <div class="font-bold text-gray-900 dark:text-white font-mono">{{ order.orderNumber }}</div>
                <div class="text-[10px] text-gray-400">{{ formatDate(order.createdAt) }}</div>
              </td>
              <td class="py-3 px-4">
                <div class="font-semibold text-gray-800 dark:text-slate-200">{{ order.customerName || 'Customer' }}</div>
                <div class="text-gray-500 text-[11px]">{{ order.customerPhone }}</div>
                <div class="text-[10px] text-gray-400 truncate max-w-xs">{{ order.shippingCity }}, {{ order.shippingPincode }}</div>
              </td>
              <td class="py-3 px-4">
                <div class="font-medium text-gray-800 dark:text-slate-200">
                  {{ order.items?.length || 1 }} item(s)
                </div>
                <div class="text-[11px] text-amber-600 dark:text-amber-400 font-mono font-medium">
                  {{ totalWeightGrams(order) }}g Total Net
                </div>
              </td>
              <td class="py-3 px-4 font-mono text-gray-700 dark:text-slate-300">
                ₹{{ formatPaise(order.grossAmountPaise) }}
              </td>
              <td class="py-3 px-4">
                <span
                  v-if="order.voucherDiscountPaise > 0"
                  class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-bold bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-300"
                >
                  <Gift class="w-3 h-3" />
                  -₹{{ formatPaise(order.voucherDiscountPaise) }}
                </span>
                <span v-else class="text-gray-400">-</span>
              </td>
              <td class="py-3 px-4 font-mono font-bold text-gray-900 dark:text-white">
                ₹{{ formatPaise(order.netPayablePaise) }}
              </td>
              <td class="py-3 px-4">
                <div>
                  <span
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold inline-block"
                    :class="getStatusBadgeClass(order.orderStatus)"
                  >
                    {{ order.orderStatus }}
                  </span>
                </div>
                <div v-if="order.trackingAwb" class="mt-1 flex items-center gap-1 font-mono text-[10px] text-blue-600 dark:text-blue-400">
                  <Truck class="w-3 h-3" />
                  {{ order.trackingAwb }}
                </div>
              </td>
              <td class="py-3 px-4 text-right">
                <div class="flex items-center justify-end gap-1.5">
                  <button
                    @click="viewOrderDetails(order)"
                    class="p-1.5 text-gray-500 hover:text-amber-600 rounded hover:bg-gray-100 dark:hover:bg-slate-800"
                    title="View Breakdown & Timeline"
                  >
                    <Eye class="w-4 h-4" />
                  </button>

                  <!-- Status transitions -->
                  <button
                    v-if="order.orderStatus === 'PLACED'"
                    @click="updateStatus(order, 'CONFIRMED')"
                    class="px-2 py-1 bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold rounded text-[11px]"
                  >
                    Confirm
                  </button>

                  <button
                    v-if="order.orderStatus === 'CONFIRMED'"
                    @click="updateStatus(order, 'PACKED')"
                    class="px-2 py-1 bg-indigo-600 hover:bg-indigo-700 text-white font-bold rounded text-[11px]"
                  >
                    Mark Packed
                  </button>

                  <button
                    v-if="order.orderStatus === 'PACKED'"
                    @click="openShipModal(order)"
                    class="px-2 py-1 bg-blue-600 hover:bg-blue-700 text-white font-bold rounded text-[11px] flex items-center gap-1"
                  >
                    <Truck class="w-3 h-3" />
                    Ship & AWB
                  </button>

                  <button
                    v-if="order.orderStatus === 'SHIPPED'"
                    @click="updateStatus(order, 'DELIVERED')"
                    class="px-2 py-1 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded text-[11px]"
                  >
                    Mark Delivered
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal: Ship Order & Generate AWB -->
    <div v-if="shippingOrder" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <Truck class="w-5 h-5 text-blue-500" />
            Dispatch Jewellery Shipment
          </h3>
          <button @click="shippingOrder = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="text-xs space-y-3">
          <div class="p-3 bg-blue-50 dark:bg-blue-500/10 rounded-xl border border-blue-200/50 dark:border-blue-500/20 text-blue-800 dark:text-blue-300">
            Dispatches order <strong>{{ shippingOrder.orderNumber }}</strong> with armed/secure jewellery courier adapter. Automatically generates AWB tracking number.
          </div>

          <div>
            <label class="block font-semibold mb-1">Logistics Partner</label>
            <select v-model="shipForm.courierPartner" class="w-full p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
              <option value="BVC_LOGISTICS">BVC Secure Logistics (Armoured Jewellery Courier)</option>
              <option value="MALCA_AMIT">Malca-Amit Vault & Secure Transit</option>
              <option value="BLUE_DART_APEX">Blue Dart Apex Secure Bullion</option>
            </select>
          </div>

          <div>
            <label class="block font-semibold mb-1">Destination</label>
            <div class="p-2 bg-gray-50 dark:bg-slate-800 rounded-lg font-mono text-[11px]">
              {{ shippingOrder.shippingAddressLine1 }}, {{ shippingOrder.shippingCity }} - {{ shippingOrder.shippingPincode }}
            </div>
          </div>
        </div>

        <div class="flex justify-end gap-3 pt-2">
          <button @click="shippingOrder = null" class="px-3 py-1.5 border rounded-lg text-xs">Cancel</button>
          <button
            @click="handleDispatch"
            :disabled="dispatching"
            class="px-4 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-xs font-bold flex items-center gap-1.5"
          >
            <Loader2 v-if="dispatching" class="w-3.5 h-3.5 animate-spin" />
            <span>Generate AWB & Dispatch</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal: Order Details & Timeline -->
    <div v-if="selectedOrderDetails" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-2xl w-full p-6 shadow-xl space-y-4 my-8">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
              Order #{{ selectedOrderDetails.orderNumber }}
              <span class="px-2 py-0.5 rounded-full text-[10px] font-bold" :class="getStatusBadgeClass(selectedOrderDetails.orderStatus)">
                {{ selectedOrderDetails.orderStatus }}
              </span>
            </h3>
            <span class="text-xs text-gray-400">{{ formatDate(selectedOrderDetails.createdAt) }}</span>
          </div>
          <button @click="selectedOrderDetails = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Items Breakdown -->
        <div class="space-y-3">
          <h4 class="text-xs font-bold uppercase tracking-wider text-gray-500">Order Items & Price Snapshot</h4>
          <div class="border rounded-xl divide-y dark:divide-slate-800 dark:border-slate-800 overflow-hidden text-xs">
            <div v-for="item in selectedOrderDetails.items" :key="item.id" class="p-3 bg-gray-50/50 dark:bg-slate-800/40 space-y-1.5">
              <div class="flex justify-between font-semibold">
                <span>{{ item.productName || 'Jewellery Item' }} (Qty: {{ item.quantity }})</span>
                <span class="font-mono font-bold">₹{{ formatPaise(item.totalItemPaise) }}</span>
              </div>
              <div class="grid grid-cols-2 sm:grid-cols-4 gap-2 text-[11px] text-gray-500 font-mono">
                <div>Net Wt: <span class="text-gray-800 dark:text-slate-200">{{ item.netWeightGrams }}g</span></div>
                <div>Metal Rate: <span class="text-gray-800 dark:text-slate-200">₹{{ (item.metalRatePaisePerGram / 100).toFixed(0) }}/g</span></div>
                <div>Making Chg: <span class="text-gray-800 dark:text-slate-200">₹{{ formatPaise(item.makingChargePaise) }}</span></div>
                <div>GST (3%): <span class="text-gray-800 dark:text-slate-200">₹{{ formatPaise(item.gstPaise) }}</span></div>
              </div>
            </div>
          </div>
        </div>

        <!-- Payment Breakdown Summary -->
        <div class="p-3 bg-gray-50 dark:bg-slate-800/60 rounded-xl space-y-1.5 text-xs">
          <div class="flex justify-between">
            <span class="text-gray-500">Gross Total (incl GST):</span>
            <span class="font-mono">₹{{ formatPaise(selectedOrderDetails.grossAmountPaise) }}</span>
          </div>
          <div v-if="selectedOrderDetails.voucherDiscountPaise > 0" class="flex justify-between text-purple-600 dark:text-purple-400 font-semibold">
            <span>Pay with Savings Scheme Voucher ({{ selectedOrderDetails.redemptionVoucherCode }}):</span>
            <span class="font-mono">-₹{{ formatPaise(selectedOrderDetails.voucherDiscountPaise) }}</span>
          </div>
          <div class="flex justify-between font-bold text-sm text-gray-900 dark:text-white pt-1 border-t dark:border-slate-700">
            <span>Net Paid Amount:</span>
            <span class="font-mono text-amber-600 dark:text-amber-400">₹{{ formatPaise(selectedOrderDetails.netPayablePaise) }}</span>
          </div>
        </div>

        <!-- Logistics & Timeline -->
        <div class="space-y-3">
          <h4 class="text-xs font-bold uppercase tracking-wider text-gray-500 flex items-center justify-between">
            <span>Tracking & Timeline</span>
            <span v-if="selectedOrderDetails.trackingAwb" class="text-blue-600 font-mono">
              AWB: {{ selectedOrderDetails.trackingAwb }}
            </span>
          </h4>

          <div class="space-y-2 border-l-2 border-amber-500 ml-2 pl-4 text-xs">
            <div v-for="tl in selectedOrderDetails.timeline" :key="tl.id" class="relative">
              <div class="font-semibold text-gray-800 dark:text-slate-200 flex items-center gap-2">
                <span>{{ tl.status }}</span>
                <span class="text-[10px] text-gray-400 font-normal">{{ formatDate(tl.createdAt) }}</span>
              </div>
              <div class="text-[11px] text-gray-500">{{ tl.note }}</div>
            </div>
          </div>
        </div>

        <button
          @click="selectedOrderDetails = null"
          class="w-full py-2 bg-gray-100 dark:bg-slate-800 text-xs font-semibold rounded-lg"
        >
          Close
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'
import {
  Package,
  RefreshCw,
  Gift,
  Truck,
  Eye,
  X,
  Loader2
} from 'lucide-vue-next'

const loading = ref(false)
const orders = ref([])
const selectedStatus = ref('ALL')

const shippingOrder = ref(null)
const dispatching = ref(false)
const shipForm = ref({
  courierPartner: 'BVC_LOGISTICS'
})

const selectedOrderDetails = ref(null)

const statusTabs = [
  { label: 'All Orders', value: 'ALL' },
  { label: 'Placed', value: 'PLACED' },
  { label: 'Confirmed', value: 'CONFIRMED' },
  { label: 'Packed', value: 'PACKED' },
  { label: 'Shipped', value: 'SHIPPED' },
  { label: 'Delivered', value: 'DELIVERED' }
]

const getCountForStatus = (status) => {
  if (status === 'ALL') return orders.value.length
  return orders.value.filter(o => o.orderStatus === status).length
}

const filteredOrders = computed(() => {
  if (selectedStatus.value === 'ALL') return orders.value
  return orders.value.filter(o => o.orderStatus === selectedStatus.value)
})

const formatPaise = (paise) => {
  if (!paise) return '0'
  return (paise / 100).toLocaleString('en-IN', { maximumFractionDigits: 0 })
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('en-IN', {
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const totalWeightGrams = (order) => {
  if (!order.items || order.items.length === 0) return 0
  return order.items.reduce((sum, i) => sum + (Number(i.netWeightGrams) || 0) * (i.quantity || 1), 0).toFixed(2)
}

const getStatusBadgeClass = (status) => {
  switch (status) {
    case 'PLACED': return 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-400'
    case 'CONFIRMED': return 'bg-blue-100 text-blue-800 dark:bg-blue-500/20 dark:text-blue-400'
    case 'PACKED': return 'bg-indigo-100 text-indigo-800 dark:bg-indigo-500/20 dark:text-indigo-400'
    case 'SHIPPED': return 'bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-400'
    case 'DELIVERED': return 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-400'
    case 'CANCELLED': return 'bg-rose-100 text-rose-800 dark:bg-rose-500/20 dark:text-rose-400'
    default: return 'bg-gray-100 text-gray-800 dark:bg-gray-800 dark:text-gray-300'
  }
}

const fetchOrders = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/orders', {
      params: { size: 100 }
    })
    if (res.data?.data?.content) {
      orders.value = res.data.data.content
    }
  } catch (e) {
    console.error('Failed to fetch orders', e)
  } finally {
    loading.value = false
  }
}

const viewOrderDetails = (order) => {
  selectedOrderDetails.value = order
}

const updateStatus = async (order, newStatus) => {
  try {
    const res = await axios.patch(`/api/v1/orders/${order.id}/status`, {
      status: newStatus,
      note: `Admin marked order as ${newStatus}`
    })
    if (res.data?.data) {
      const idx = orders.value.findIndex(o => o.id === order.id)
      if (idx !== -1) {
        orders.value[idx] = res.data.data
      }
    }
  } catch (e) {
    alert(e.response?.data?.detail || 'Failed to update order status')
  }
}

const openShipModal = (order) => {
  shippingOrder.value = order
}

const handleDispatch = async () => {
  if (!shippingOrder.value) return
  dispatching.value = true
  try {
    const res = await axios.post(`/api/v1/orders/${shippingOrder.value.id}/ship`, {
      courierPartner: shipForm.value.courierPartner
    })
    if (res.data?.data) {
      const idx = orders.value.findIndex(o => o.id === shippingOrder.value.id)
      if (idx !== -1) {
        orders.value[idx] = res.data.data
      }
    }
    shippingOrder.value = null
  } catch (e) {
    alert(e.response?.data?.detail || 'Failed to dispatch shipment')
  } finally {
    dispatching.value = false
  }
}

onMounted(() => {
  fetchOrders()
})
</script>
