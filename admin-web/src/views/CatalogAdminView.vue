<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <ShoppingBag class="w-7 h-7 text-amber-500" />
          E-Commerce Product Catalog
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Manage jewellery inventory, live dynamic bullion pricing engine, AR try-on assets & delivery pincodes.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="showPincodeModal = true"
          class="inline-flex items-center gap-2 px-4 py-2 bg-white dark:bg-slate-800 border border-gray-200 dark:border-slate-700 text-gray-700 dark:text-slate-200 rounded-lg text-sm font-medium hover:bg-gray-50 dark:hover:bg-slate-700 transition"
        >
          <MapPin class="w-4 h-4 text-amber-500" />
          Pincode Serviceability
        </button>
        <button
          @click="openNewProductModal"
          class="inline-flex items-center gap-2 px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-lg text-sm font-medium shadow-sm transition"
        >
          <Plus class="w-4 h-4" />
          + Add Product
        </button>
      </div>
    </div>

    <!-- KPI Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Catalog Inventory</span>
          <div class="p-2 bg-amber-50 dark:bg-amber-500/10 rounded-lg text-amber-600 dark:text-amber-400">
            <Package class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">{{ products.length }} <span class="text-xs font-normal text-gray-400">/ 200 Max</span></p>
        <span class="text-xs text-amber-600 dark:text-amber-400 flex items-center gap-1 mt-1 font-medium">
          Quota: {{ Math.round((products.length / 200) * 100) }}% utilized
        </span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Dynamic Pricing</span>
          <div class="p-2 bg-emerald-50 dark:bg-emerald-500/10 rounded-lg text-emerald-600 dark:text-emerald-400">
            <TrendingUp class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">Active</p>
        <span class="text-xs text-emerald-600 dark:text-emerald-400 mt-1 font-medium">
          Recalculates per live bullion tick + 3% GST
        </span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">AR Virtual Try-On</span>
          <div class="p-2 bg-purple-50 dark:bg-purple-500/10 rounded-lg text-purple-600 dark:text-purple-400">
            <Sparkles class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">{{ tryonCount }}</p>
        <span class="text-xs text-purple-600 dark:text-purple-400 mt-1 font-medium">
          Face & Neck Landmark 3D Assets
        </span>
      </div>

      <div class="p-4 bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
        <div class="flex items-center justify-between">
          <span class="text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">Categories</span>
          <div class="p-2 bg-blue-50 dark:bg-blue-500/10 rounded-lg text-blue-600 dark:text-blue-400">
            <Layers class="w-5 h-5" />
          </div>
        </div>
        <p class="text-2xl font-bold text-gray-900 dark:text-white mt-2">{{ categories.length }}</p>
        <span class="text-xs text-blue-600 dark:text-blue-400 mt-1 font-medium">
          Active Store Classifications
        </span>
      </div>
    </div>

    <!-- Search & Filter Bar -->
    <div class="flex flex-col sm:flex-row gap-3 items-center justify-between bg-white dark:bg-slate-900 p-4 border border-gray-100 dark:border-slate-800 rounded-xl shadow-xs">
      <div class="flex items-center gap-3 w-full sm:w-auto flex-1">
        <div class="relative flex-1 max-w-md">
          <Search class="w-4 h-4 absolute left-3 top-3 text-gray-400" />
          <input
            v-model="searchQuery"
            placeholder="Search by product name, SKU..."
            class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg pl-9 pr-3 py-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
          />
        </div>
        <select
          v-model="selectedCategory"
          class="text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg px-3 py-2 text-gray-700 dark:text-slate-300"
        >
          <option value="">All Categories</option>
          <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select>
        <select
          v-model="selectedMetal"
          class="text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg px-3 py-2 text-gray-700 dark:text-slate-300"
        >
          <option value="">All Metals</option>
          <option value="GOLD">Gold</option>
          <option value="SILVER">Silver</option>
        </select>
      </div>

      <button
        @click="fetchProducts"
        class="text-xs text-gray-600 dark:text-slate-400 hover:text-amber-600 flex items-center gap-1.5 px-3 py-2 border rounded-lg dark:border-slate-700"
      >
        <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': loading }" />
        Refresh Prices
      </button>
    </div>

    <!-- Products Table -->
    <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
              <th class="py-3 px-4">Product / SKU</th>
              <th class="py-3 px-4">Category</th>
              <th class="py-3 px-4">Metal & Purity</th>
              <th class="py-3 px-4">Weight (Net/Gross)</th>
              <th class="py-3 px-4">Making Charge</th>
              <th class="py-3 px-4">Live Retail Price (incl GST)</th>
              <th class="py-3 px-4 text-center">Stock</th>
              <th class="py-3 px-4 text-center">Try-On</th>
              <th class="py-3 px-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
            <tr v-if="filteredProducts.length === 0">
              <td colspan="9" class="text-center py-8 text-gray-400">
                No products found matching your search.
              </td>
            </tr>
            <tr
              v-for="p in filteredProducts"
              :key="p.id"
              class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
            >
              <td class="py-3 px-4">
                <div class="font-semibold text-gray-900 dark:text-white">{{ p.name }}</div>
                <div class="font-mono text-[10px] text-gray-400">{{ p.sku }}</div>
              </td>
              <td class="py-3 px-4 text-gray-600 dark:text-slate-300">
                {{ p.category?.name || 'Jewellery' }}
              </td>
              <td class="py-3 px-4">
                <span
                  class="px-2 py-0.5 rounded text-[10px] font-semibold"
                  :class="p.metal === 'GOLD' ? 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-400' : 'bg-slate-100 text-slate-800 dark:bg-slate-500/20 dark:text-slate-300'"
                >
                  {{ p.metal }} {{ p.purity }}
                </span>
              </td>
              <td class="py-3 px-4 font-mono text-gray-700 dark:text-slate-300">
                {{ p.netWeightGrams }}g <span class="text-gray-400">/ {{ p.grossWeightGrams }}g</span>
              </td>
              <td class="py-3 px-4 text-gray-700 dark:text-slate-300">
                <span v-if="p.makingChargeType === 'PERCENTAGE'">{{ p.makingChargeValue }}%</span>
                <span v-else-if="p.makingChargeType === 'PER_GRAM'">₹{{ (p.makingChargeValue / 100).toFixed(0) }}/g</span>
                <span v-else>₹{{ (p.makingChargeValue / 100).toLocaleString('en-IN') }} Flat</span>
              </td>
              <td class="py-3 px-4">
                <button
                  @click="openPriceBreakdown(p)"
                  class="font-bold text-amber-600 dark:text-amber-400 hover:underline flex items-center gap-1 font-mono text-sm"
                >
                  ₹{{ formatPaise(p.livePrice?.totalRetailPricePaise || 0) }}
                  <Info class="w-3.5 h-3.5 text-gray-400" />
                </button>
              </td>
              <td class="py-3 px-4 text-center">
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  :class="p.stockQuantity > 0 ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-400' : 'bg-rose-100 text-rose-800 dark:bg-rose-500/20 dark:text-rose-400'"
                >
                  {{ p.stockQuantity }} in stock
                </span>
              </td>
              <td class="py-3 px-4 text-center">
                <span v-if="p.tryonAsset" class="inline-flex items-center text-purple-600 dark:text-purple-400" title="3D AR Try-On Ready">
                  <Sparkles class="w-4 h-4" />
                </span>
                <span v-else class="text-gray-300 dark:text-slate-600">-</span>
              </td>
              <td class="py-3 px-4 text-right">
                <div class="flex items-center justify-end gap-2">
                  <button
                    @click="openPriceBreakdown(p)"
                    class="p-1 text-gray-500 hover:text-amber-600"
                    title="View Price Formula Breakdown"
                  >
                    <Eye class="w-4 h-4" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal: Live Price Formula Breakdown -->
    <div v-if="selectedPriceProduct" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <div>
            <h3 class="text-base font-bold text-gray-900 dark:text-white">{{ selectedPriceProduct.name }}</h3>
            <span class="text-xs font-mono text-gray-400">{{ selectedPriceProduct.sku }}</span>
          </div>
          <button @click="selectedPriceProduct = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="p-3 bg-amber-50 dark:bg-amber-500/10 rounded-xl border border-amber-200/50 dark:border-amber-500/20 text-xs space-y-2">
          <div class="font-bold text-amber-800 dark:text-amber-300">Live Transparent Jewellery Pricing Engine</div>
          <div class="text-[11px] text-amber-700 dark:text-amber-400">
            Price = (Net Wt × Bullion Rate) + Making Charge + Stone Price + 3% GST
          </div>
        </div>

        <div v-if="selectedPriceBreakdown" class="space-y-2.5 text-xs">
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Net Metal Weight:</span>
            <span class="font-bold font-mono">{{ selectedPriceBreakdown.netWeightGrams }}g</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Live Metal Rate ({{ selectedPriceProduct.purity }}):</span>
            <span class="font-bold font-mono">₹{{ (selectedPriceBreakdown.metalRatePaisePerGram / 100).toLocaleString('en-IN') }}/g</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Metal Cost:</span>
            <span class="font-bold font-mono">₹{{ formatPaise(selectedPriceBreakdown.metalPricePaise) }}</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Making Charges:</span>
            <span class="font-bold font-mono">₹{{ formatPaise(selectedPriceBreakdown.makingChargePaise) }}</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Stone Value:</span>
            <span class="font-bold font-mono">₹{{ formatPaise(selectedPriceBreakdown.stonePricePaise) }}</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">Subtotal:</span>
            <span class="font-bold font-mono">₹{{ formatPaise(selectedPriceBreakdown.subtotalPaise) }}</span>
          </div>
          <div class="flex justify-between py-1 border-b dark:border-slate-800">
            <span class="text-gray-500">GST (3% Indian Precious Metal GST):</span>
            <span class="font-bold font-mono">₹{{ formatPaise(selectedPriceBreakdown.gstPaise) }}</span>
          </div>
          <div class="flex justify-between py-2 text-sm font-bold bg-gray-50 dark:bg-slate-800/80 px-3 rounded-lg text-amber-600 dark:text-amber-400">
            <span>Total Retail Price:</span>
            <span class="font-mono">₹{{ formatPaise(selectedPriceBreakdown.totalRetailPricePaise) }}</span>
          </div>
        </div>

        <button
          @click="selectedPriceProduct = null"
          class="w-full py-2 bg-gray-100 hover:bg-gray-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-gray-800 dark:text-slate-200 text-xs font-semibold rounded-lg"
        >
          Close
        </button>
      </div>
    </div>

    <!-- Modal: Add New Product -->
    <div v-if="showNewProductModal" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-xl w-full p-6 shadow-xl space-y-4 my-8">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <h3 class="text-lg font-bold text-gray-900 dark:text-white">Add Jewellery Product</h3>
          <button @click="showNewProductModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="handleCreateProduct" class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Product Name *</label>
              <input v-model="productForm.name" placeholder="e.g. Royal Heritage Necklace" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">SKU Code *</label>
              <input v-model="productForm.sku" placeholder="SKU-NECK-101" required class="w-full text-xs uppercase font-mono p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Category *</label>
              <select v-model="productForm.categoryId" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
                <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Metal *</label>
              <select v-model="productForm.metal" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
                <option value="GOLD">GOLD</option>
                <option value="SILVER">SILVER</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Purity *</label>
              <select v-model="productForm.purity" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
                <option value="22K">22K (916)</option>
                <option value="24K">24K (999)</option>
                <option value="18K">18K (750)</option>
                <option value="999">999 (Silver)</option>
              </select>
            </div>
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Gross Wt (g) *</label>
              <input v-model.number="productForm.grossWeightGrams" type="number" step="0.001" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Stone Wt (g)</label>
              <input v-model.number="productForm.stoneWeightGrams" type="number" step="0.001" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Net Wt (g) *</label>
              <input v-model.number="productForm.netWeightGrams" type="number" step="0.001" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Making Charge Type *</label>
              <select v-model="productForm.makingChargeType" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
                <option value="PERCENTAGE">PERCENTAGE (%)</option>
                <option value="PER_GRAM">PER_GRAM (₹/g)</option>
                <option value="FLAT_AMOUNT">FLAT_AMOUNT (₹)</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Making Charge Value *</label>
              <input v-model.number="productForm.makingChargeValue" type="number" step="0.01" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Stone Price (₹)</label>
              <input v-model.number="productForm.stonePriceRupees" type="number" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold mb-1">Stock Quantity *</label>
              <input v-model.number="productForm.stockQuantity" type="number" required class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700" />
            </div>
            <div>
              <label class="block text-xs font-semibold mb-1">Virtual Try-On Type</label>
              <select v-model="productForm.tryonType" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700">
                <option value="">None</option>
                <option value="NECKLACE">Necklace AR</option>
                <option value="EARRING">Earring AR</option>
                <option value="RING">Ring AR</option>
              </select>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold mb-1">Description</label>
            <textarea v-model="productForm.description" rows="2" class="w-full text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700"></textarea>
          </div>

          <div class="flex justify-end gap-3 pt-3">
            <button type="button" @click="showNewProductModal = false" class="px-4 py-2 text-xs border rounded-lg">Cancel</button>
            <button type="submit" class="px-5 py-2 text-xs bg-amber-600 hover:bg-amber-700 text-white font-semibold rounded-lg shadow-sm">
              Save Product
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal: Pincode Serviceability -->
    <div v-if="showPincodeModal" class="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 z-50">
      <div class="bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 rounded-2xl max-w-lg w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between pb-3 border-b border-gray-100 dark:border-slate-800">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <MapPin class="w-5 h-5 text-amber-500" />
            Pincode Delivery Serviceability
          </h3>
          <button @click="showPincodeModal = false" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="space-y-3">
          <div class="flex gap-2">
            <input
              v-model="newPincode.pincode"
              placeholder="e.g. 600001"
              maxlength="6"
              class="w-32 text-xs font-mono p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700"
            />
            <input
              v-model.number="newPincode.estimatedDeliveryDays"
              type="number"
              placeholder="Days (e.g. 3)"
              class="w-24 text-xs p-2 border rounded-lg dark:bg-slate-800 dark:border-slate-700"
            />
            <button
              @click="handleAddPincode"
              class="px-3 py-2 bg-amber-600 hover:bg-amber-700 text-white rounded-lg text-xs font-semibold"
            >
              Add Pincode
            </button>
          </div>

          <div class="max-h-60 overflow-y-auto divide-y dark:divide-slate-800 border rounded-lg dark:border-slate-800">
            <div v-for="pin in pincodes" :key="pin.pincode" class="p-2.5 flex items-center justify-between text-xs">
              <div>
                <span class="font-mono font-bold">{{ pin.pincode }}</span>
                <span class="text-gray-400 ml-2">~{{ pin.estimatedDeliveryDays }} business days delivery</span>
              </div>
              <span class="text-emerald-600 dark:text-emerald-400 font-semibold text-[11px]">Active</span>
            </div>
          </div>
        </div>

        <button
          @click="showPincodeModal = false"
          class="w-full py-2 bg-gray-100 dark:bg-slate-800 text-xs font-semibold rounded-lg"
        >
          Done
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import axios from 'axios'
import {
  ShoppingBag,
  Package,
  TrendingUp,
  Sparkles,
  Layers,
  Search,
  RefreshCw,
  Plus,
  MapPin,
  Eye,
  Info,
  X
} from 'lucide-vue-next'

const loading = ref(false)
const products = ref([])
const categories = ref([])
const pincodes = ref([
  { pincode: '600001', estimatedDeliveryDays: 2 },
  { pincode: '600017', estimatedDeliveryDays: 2 },
  { pincode: '560001', estimatedDeliveryDays: 3 },
  { pincode: '400001', estimatedDeliveryDays: 3 },
  { pincode: '110001', estimatedDeliveryDays: 4 }
])

const searchQuery = ref('')
const selectedCategory = ref('')
const selectedMetal = ref('')

const showNewProductModal = ref(false)
const showPincodeModal = ref(false)
const selectedPriceProduct = ref(null)
const selectedPriceBreakdown = ref(null)

const productForm = ref({
  name: '',
  sku: '',
  categoryId: '',
  metal: 'GOLD',
  purity: '22K',
  grossWeightGrams: 20.0,
  stoneWeightGrams: 0.0,
  netWeightGrams: 20.0,
  makingChargeType: 'PERCENTAGE',
  makingChargeValue: 12.0,
  stonePriceRupees: 0,
  stockQuantity: 5,
  tryonType: '',
  description: ''
})

const newPincode = ref({
  pincode: '',
  estimatedDeliveryDays: 3
})

const tryonCount = computed(() => products.value.filter(p => !!p.tryonAsset).length)

const filteredProducts = computed(() => {
  return products.value.filter(p => {
    const matchQuery = !searchQuery.value ||
      p.name.toLowerCase().includes(searchQuery.value.toLowerCase()) ||
      p.sku.toLowerCase().includes(searchQuery.value.toLowerCase())
    const matchCategory = !selectedCategory.value || p.category?.id === selectedCategory.value
    const matchMetal = !selectedMetal.value || p.metal === selectedMetal.value
    return matchQuery && matchCategory && matchMetal
  })
})

const formatPaise = (paise) => {
  if (!paise) return '0'
  return (paise / 100).toLocaleString('en-IN', { maximumFractionDigits: 0 })
}

const fetchCategories = async () => {
  try {
    const res = await axios.get('/api/v1/catalog/categories')
    if (res.data?.data) {
      categories.value = res.data.data
      if (categories.value.length > 0 && !productForm.value.categoryId) {
        productForm.value.categoryId = categories.value[0].id
      }
    }
  } catch (e) {
    console.error('Failed to fetch categories', e)
  }
}

const fetchProducts = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/catalog/products', {
      params: { size: 100 }
    })
    if (res.data?.data?.content) {
      products.value = res.data.data.content
    }
  } catch (e) {
    console.error('Failed to fetch products', e)
  } finally {
    loading.value = false
  }
}

const openNewProductModal = () => {
  showNewProductModal.value = true
}

const openPriceBreakdown = (product) => {
  selectedPriceProduct.value = product
  selectedPriceBreakdown.value = product.livePrice || null
}

const handleCreateProduct = async () => {
  try {
    const payload = {
      name: productForm.value.name,
      sku: productForm.value.sku,
      categoryId: productForm.value.categoryId,
      metal: productForm.value.metal,
      purity: productForm.value.purity,
      grossWeightGrams: productForm.value.grossWeightGrams,
      stoneWeightGrams: productForm.value.stoneWeightGrams || 0,
      netWeightGrams: productForm.value.netWeightGrams,
      makingChargeType: productForm.value.makingChargeType,
      makingChargeValue: productForm.value.makingChargeValue,
      stonePricePaise: (productForm.value.stonePriceRupees || 0) * 100,
      stockQuantity: productForm.value.stockQuantity,
      description: productForm.value.description
    }

    await axios.post('/api/v1/catalog/products', payload)
    showNewProductModal.value = false
    await fetchProducts()
  } catch (e) {
    alert(e.response?.data?.detail || 'Failed to save product')
  }
}

const handleAddPincode = async () => {
  if (!newPincode.value.pincode) return
  pincodes.value.unshift({
    pincode: newPincode.value.pincode,
    estimatedDeliveryDays: newPincode.value.estimatedDeliveryDays
  })
  newPincode.value.pincode = ''
}

onMounted(async () => {
  await fetchCategories()
  await fetchProducts()
})
</script>
