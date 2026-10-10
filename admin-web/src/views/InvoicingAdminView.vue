<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
          <Receipt class="w-7 h-7 text-amber-500" />
          POS Billing & GST Invoicing Engine
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400">
          Gap-free sequence numbering, Intra/Inter-state GST, Old Gold trade-ins, chit voucher redemptions & PDF invoices.
        </p>
      </div>

      <div class="flex items-center gap-3">
        <button
          @click="activeTab = 'pos'"
          class="px-4 py-2 rounded-lg text-xs font-bold transition flex items-center gap-2"
          :class="activeTab === 'pos' ? 'gold-gradient text-slate-950 shadow-md shadow-amber-500/20' : 'bg-white dark:bg-slate-800 text-gray-700 dark:text-slate-200 border border-gray-200 dark:border-slate-700'"
        >
          <Plus class="w-4 h-4" />
          New GST Invoice (POS)
        </button>
        <button
          @click="activeTab = 'history'"
          class="px-4 py-2 rounded-lg text-xs font-bold transition flex items-center gap-2"
          :class="activeTab === 'history' ? 'gold-gradient text-slate-950 shadow-md shadow-amber-500/20' : 'bg-white dark:bg-slate-800 text-gray-700 dark:text-slate-200 border border-gray-200 dark:border-slate-700'"
        >
          <History class="w-4 h-4" />
          Invoice History & Returns
        </button>
      </div>
    </div>

    <!-- POS BILLING TAB -->
    <div v-if="activeTab === 'pos'" class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Billing Left Column: Customer & Items -->
      <div class="lg:col-span-2 space-y-6">
        <!-- Customer Details Card -->
        <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-100 dark:border-slate-800 shadow-xs space-y-4">
          <h2 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2 border-b border-gray-100 dark:border-slate-800 pb-2">
            <UserCheck class="w-4 h-4 text-amber-500" />
            1. Customer & GST Jurisdiction
          </h2>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Customer Name *</label>
              <input
                v-model="invoiceForm.customerName"
                required
                type="text"
                placeholder="Full Name"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Mobile Phone *</label>
              <input
                v-model="invoiceForm.customerPhone"
                required
                type="text"
                placeholder="10-digit mobile"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Customer State *</label>
              <select
                v-model="invoiceForm.customerStateCode"
                class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white focus:ring-1 focus:ring-amber-500 font-medium"
              >
                <option value="33">33 - Tamil Nadu (Intra-State: CGST+SGST)</option>
                <option value="29">29 - Karnataka (Inter-State: IGST)</option>
                <option value="27">27 - Maharashtra (Inter-State: IGST)</option>
                <option value="32">32 - Kerala (Inter-State: IGST)</option>
                <option value="36">36 - Telangana (Inter-State: IGST)</option>
                <option value="37">37 - Andhra Pradesh (Inter-State: IGST)</option>
                <option value="07">07 - Delhi (Inter-State: IGST)</option>
              </select>
            </div>
          </div>

          <div class="flex items-center justify-between text-xs px-3 py-2 bg-amber-50 dark:bg-amber-950/20 border border-amber-200 dark:border-amber-900/40 rounded-lg text-amber-800 dark:text-amber-300">
            <span class="flex items-center gap-1.5 font-medium">
              <BadgePercent class="w-4 h-4 text-amber-600" />
              Tax Regime:
              <strong v-if="invoiceForm.customerStateCode === '33'">Intra-State (CGST 1.5% + SGST 1.5% = 3.0%)</strong>
              <strong v-else>Inter-State (IGST 3.0%)</strong>
            </span>
            <span class="text-[11px] text-amber-600 dark:text-amber-400">Branch Place of Supply: 33 (TN)</span>
          </div>
        </div>

        <!-- Line Items Card -->
        <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-100 dark:border-slate-800 shadow-xs space-y-4">
          <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-2">
            <h2 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <Tag class="w-4 h-4 text-amber-500" />
              2. Jewellery Items (Scan / Add)
            </h2>
            <button
              @click="addItem"
              type="button"
              class="px-2.5 py-1 text-xs font-bold text-amber-700 bg-amber-50 dark:bg-amber-950/40 rounded border border-amber-200 dark:border-amber-800 hover:bg-amber-100"
            >
              + Add Item
            </button>
          </div>

          <!-- Items Table -->
          <div class="space-y-3">
            <div
              v-for="(item, index) in invoiceForm.items"
              :key="index"
              class="p-3 bg-gray-50 dark:bg-slate-800/60 rounded-xl border border-gray-200 dark:border-slate-700 space-y-3"
            >
              <div class="flex items-center justify-between">
                <span class="text-xs font-bold text-amber-600 dark:text-amber-400">Item #{{ index + 1 }}</span>
                <button
                  v-if="invoiceForm.items.length > 1"
                  @click="removeItem(index)"
                  class="text-rose-500 hover:text-rose-700 text-xs font-semibold"
                >
                  Remove
                </button>
              </div>

              <div class="grid grid-cols-2 sm:grid-cols-4 gap-2">
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Tag No</label>
                  <input
                    v-model="item.tagNo"
                    type="text"
                    placeholder="TAG-..."
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Description *</label>
                  <input
                    v-model="item.itemDescription"
                    required
                    type="text"
                    placeholder="e.g. Bridal Choker"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5"
                  />
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Metal / Purity</label>
                  <div class="flex gap-1">
                    <select
                      v-model="item.metal"
                      class="w-1/2 text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5"
                    >
                      <option value="GOLD">Gold</option>
                      <option value="SILVER">Silver</option>
                    </select>
                    <input
                      v-model="item.purity"
                      type="text"
                      class="w-1/2 text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5"
                    />
                  </div>
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">HSN Code</label>
                  <input
                    v-model="item.hsnCode"
                    type="text"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
              </div>

              <div class="grid grid-cols-2 sm:grid-cols-4 gap-2">
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Gross Wt (g)</label>
                  <input
                    v-model.number="item.grossWeightGrams"
                    type="number"
                    step="0.001"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Net Wt (g) *</label>
                  <input
                    v-model.number="item.netWeightGrams"
                    required
                    type="number"
                    step="0.001"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Rate /g (₹) *</label>
                  <input
                    v-model.number="item.ratePerGram"
                    required
                    type="number"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
                <div>
                  <label class="block text-[10px] font-semibold text-gray-500">Making (₹) *</label>
                  <input
                    v-model.number="item.makingCharge"
                    required
                    type="number"
                    class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                  />
                </div>
              </div>

              <div class="text-right text-xs font-semibold text-gray-700 dark:text-slate-300">
                Item Value: <span class="font-mono text-amber-600 dark:text-amber-400 font-bold">₹{{ formatNumber(getItemTotal(item)) }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Old Gold Exchange Card -->
        <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-100 dark:border-slate-800 shadow-xs space-y-4">
          <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-2">
            <h2 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2">
              <Coins class="w-4 h-4 text-amber-500" />
              3. Old Gold Trade-In / Appraisal (Deduction)
            </h2>
            <button
              @click="addOldGold"
              type="button"
              class="px-2.5 py-1 text-xs font-bold text-amber-700 bg-amber-50 dark:bg-amber-950/40 rounded border border-amber-200 dark:border-amber-800 hover:bg-amber-100"
            >
              + Add Old Gold
            </button>
          </div>

          <div v-if="invoiceForm.oldGoldItems.length === 0" class="text-center py-4 text-gray-400 text-xs">
            No old gold exchange items added. Click above to add scrap/melting gold trade-in.
          </div>

          <div
            v-for="(og, idx) in invoiceForm.oldGoldItems"
            :key="idx"
            class="p-3 bg-gray-50 dark:bg-slate-800/60 rounded-xl border border-gray-200 dark:border-slate-700 space-y-2"
          >
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold text-gray-700 dark:text-slate-300">Old Gold #{{ idx + 1 }}</span>
              <button @click="removeOldGold(idx)" class="text-rose-500 hover:text-rose-700 text-xs font-semibold">
                Remove
              </button>
            </div>
            <div class="grid grid-cols-2 sm:grid-cols-5 gap-2">
              <div class="sm:col-span-2">
                <label class="block text-[10px] font-semibold text-gray-500">Item Description</label>
                <input
                  v-model="og.itemDescription"
                  type="text"
                  placeholder="Old Gold Chain / Bangle"
                  class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5"
                />
              </div>
              <div>
                <label class="block text-[10px] font-semibold text-gray-500">Gross Wt (g)</label>
                <input
                  v-model.number="og.grossWeightGrams"
                  type="number"
                  step="0.001"
                  class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                />
              </div>
              <div>
                <label class="block text-[10px] font-semibold text-gray-500">Loss %</label>
                <input
                  v-model.number="og.meltingLossPercent"
                  type="number"
                  step="0.1"
                  class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                />
              </div>
              <div>
                <label class="block text-[10px] font-semibold text-gray-500">Buy Rate /g (₹)</label>
                <input
                  v-model.number="og.buyRatePerGram"
                  type="number"
                  class="w-full text-xs bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-700 rounded p-1.5 font-mono"
                />
              </div>
            </div>
            <div class="text-right text-xs font-semibold text-emerald-600 dark:text-emerald-400">
              Exchange Valuation: <span class="font-mono font-bold">-₹{{ formatNumber(getOldGoldValue(og)) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Billing Right Column: Discounts, Taxes & Checkout Summary -->
      <div class="space-y-6">
        <!-- Vouchers & Loyalty Card -->
        <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-100 dark:border-slate-800 shadow-xs space-y-4">
          <h2 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2 border-b border-gray-100 dark:border-slate-800 pb-2">
            <Gift class="w-4 h-4 text-purple-500" />
            4. Vouchers & Loyalty Benefits
          </h2>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Savings Scheme Voucher Code
            </label>
            <input
              v-model="invoiceForm.redemptionVoucherCode"
              type="text"
              placeholder="e.g. VOUCH-XXX"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono uppercase focus:ring-1 focus:ring-amber-500"
            />
            <p class="text-[10px] text-gray-400 mt-1">Deducted from invoice upon generation.</p>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">
              Loyalty Points to Redeem
            </label>
            <input
              v-model.number="invoiceForm.loyaltyPointsRedeemed"
              type="number"
              placeholder="0 points"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono focus:ring-1 focus:ring-amber-500"
            />
          </div>
        </div>

        <!-- Checkout Financial Breakdown Card -->
        <div class="bg-gradient-to-b from-white to-amber-50/30 dark:from-slate-900 dark:to-slate-900/60 p-5 rounded-2xl border border-amber-200/60 dark:border-slate-800 shadow-lg space-y-4">
          <h2 class="text-sm font-bold text-gray-900 dark:text-white flex items-center gap-2 border-b border-gray-200 dark:border-slate-800 pb-2">
            <FileSpreadsheet class="w-4 h-4 text-amber-500" />
            Invoice Financial Summary
          </h2>

          <div class="space-y-2 text-xs">
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Gross Metal Value:</span>
              <span class="font-mono font-medium text-gray-900 dark:text-white">₹{{ formatNumber(calcMetalValue) }}</span>
            </div>
            <div class="flex justify-between text-gray-600 dark:text-slate-400">
              <span>Making & Crafting Charges:</span>
              <span class="font-mono font-medium text-gray-900 dark:text-white">₹{{ formatNumber(calcMakingCharges) }}</span>
            </div>
            <div class="flex justify-between text-gray-800 dark:text-slate-200 font-semibold pt-1 border-t border-gray-100 dark:border-slate-800">
              <span>Taxable Value:</span>
              <span class="font-mono">₹{{ formatNumber(calcTaxableValue) }}</span>
            </div>

            <div v-if="invoiceForm.customerStateCode === '33'" class="space-y-1 pt-1 border-t border-gray-100 dark:border-slate-800 text-amber-700 dark:text-amber-400">
              <div class="flex justify-between">
                <span>CGST (1.5%):</span>
                <span class="font-mono font-medium">₹{{ formatNumber(calcCgst) }}</span>
              </div>
              <div class="flex justify-between">
                <span>SGST (1.5%):</span>
                <span class="font-mono font-medium">₹{{ formatNumber(calcSgst) }}</span>
              </div>
            </div>
            <div v-else class="flex justify-between pt-1 border-t border-gray-100 dark:border-slate-800 text-amber-700 dark:text-amber-400">
              <span>IGST (3.0%):</span>
              <span class="font-mono font-medium">₹{{ formatNumber(calcIgst) }}</span>
            </div>

            <div class="flex justify-between text-gray-900 dark:text-white font-bold pt-1 border-t border-gray-200 dark:border-slate-700">
              <span>Total Invoice Value:</span>
              <span class="font-mono">₹{{ formatNumber(calcTotalWithTax) }}</span>
            </div>

            <div v-if="calcOldGoldDeduction > 0" class="flex justify-between text-emerald-600 dark:text-emerald-400 font-semibold">
              <span>Less: Old Gold Valuation:</span>
              <span class="font-mono">-₹{{ formatNumber(calcOldGoldDeduction) }}</span>
            </div>

            <div v-if="invoiceForm.loyaltyPointsRedeemed > 0" class="flex justify-between text-purple-600 dark:text-purple-400 font-semibold">
              <span>Less: Loyalty Discount:</span>
              <span class="font-mono">-₹{{ formatNumber(invoiceForm.loyaltyPointsRedeemed) }}</span>
            </div>

            <div class="flex justify-between items-center text-sm font-extrabold text-amber-700 dark:text-amber-400 pt-3 border-t-2 border-amber-500/40">
              <span>Net Payable:</span>
              <span class="text-lg font-mono">₹{{ formatNumber(calcNetPayable) }}</span>
            </div>
          </div>

          <div class="pt-2">
            <button
              @click="generateInvoice"
              :disabled="submitting || invoiceForm.items.length === 0"
              class="w-full py-3 gold-gradient text-slate-950 font-bold rounded-xl text-xs shadow-md shadow-amber-500/30 hover:brightness-105 transition disabled:opacity-50 flex items-center justify-center gap-2"
            >
              <Printer class="w-4 h-4" />
              {{ submitting ? 'Generating Invoice...' : 'Generate Tax Invoice & Print PDF' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- INVOICE HISTORY TAB -->
    <div v-if="activeTab === 'history'" class="space-y-4">
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-xl overflow-hidden shadow-xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-gray-50 dark:bg-slate-800/60 border-b border-gray-200 dark:border-slate-800 text-gray-500 dark:text-slate-400 uppercase tracking-wider">
                <th class="py-3 px-4">Invoice No / Date</th>
                <th class="py-3 px-4">Customer Details</th>
                <th class="py-3 px-4">Jurisdiction</th>
                <th class="py-3 px-4">Taxable Value</th>
                <th class="py-3 px-4">GST Amount</th>
                <th class="py-3 px-4">Net Payable</th>
                <th class="py-3 px-4">Status</th>
                <th class="py-3 px-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-gray-100 dark:divide-slate-800">
              <tr v-if="invoices.length === 0">
                <td colspan="8" class="text-center py-8 text-gray-400">
                  No invoices issued yet.
                </td>
              </tr>
              <tr
                v-for="inv in invoices"
                :key="inv.id"
                class="hover:bg-gray-50/50 dark:hover:bg-slate-800/40 transition"
              >
                <td class="py-3 px-4">
                  <div class="font-bold text-gray-900 dark:text-white font-mono">{{ inv.invoiceNumber }}</div>
                  <div class="text-[10px] text-gray-400">{{ formatDate(inv.createdAt) }}</div>
                </td>
                <td class="py-3 px-4">
                  <div class="font-semibold text-gray-800 dark:text-slate-200">{{ inv.customerName }}</div>
                  <div class="text-gray-500 text-[11px]">{{ inv.customerPhone }}</div>
                </td>
                <td class="py-3 px-4">
                  <span
                    class="px-2 py-0.5 rounded text-[10px] font-bold"
                    :class="inv.interstate ? 'bg-purple-100 text-purple-800 dark:bg-purple-500/20 dark:text-purple-300' : 'bg-blue-100 text-blue-800 dark:bg-blue-500/20 dark:text-blue-300'"
                  >
                    {{ inv.interstate ? 'Inter-State (IGST)' : 'Intra-State (CGST+SGST)' }}
                  </span>
                </td>
                <td class="py-3 px-4 font-mono text-gray-700 dark:text-slate-300">
                  ₹{{ formatPaise(inv.taxableAmountPaise) }}
                </td>
                <td class="py-3 px-4 font-mono text-amber-600 dark:text-amber-400 font-semibold">
                  ₹{{ formatPaise(inv.totalGstPaise) }}
                </td>
                <td class="py-3 px-4 font-mono text-gray-900 dark:text-white font-bold">
                  ₹{{ formatPaise(inv.netInvoiceAmountPaise) }}
                </td>
                <td class="py-3 px-4">
                  <span
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                    :class="{
                      'bg-emerald-100 text-emerald-800 dark:bg-emerald-500/20 dark:text-emerald-300': inv.paymentStatus === 'PAID',
                      'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300': inv.paymentStatus === 'PARTIAL',
                      'bg-rose-100 text-rose-800 dark:bg-rose-500/20 dark:text-rose-300': inv.paymentStatus === 'REFUNDED'
                    }"
                  >
                    {{ inv.paymentStatus }}
                  </span>
                </td>
                <td class="py-3 px-4 text-right space-x-1">
                  <button
                    @click="downloadInvoicePdf(inv.id)"
                    class="p-1.5 text-amber-600 hover:text-amber-700 hover:bg-amber-50 dark:hover:bg-amber-950/40 rounded transition"
                    title="Download Tax Invoice PDF"
                  >
                    <Download class="w-4 h-4" />
                  </button>
                  <button
                    @click="openCreditNoteModal(inv)"
                    class="p-1.5 text-rose-600 hover:text-rose-700 hover:bg-rose-50 dark:hover:bg-rose-950/40 rounded transition"
                    title="Issue Credit Note / Return"
                  >
                    <RotateCcw class="w-4 h-4" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- Credit Note Return Modal -->
    <div
      v-if="creditNoteInvoice"
      class="fixed inset-0 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 overflow-y-auto"
    >
      <div class="bg-white dark:bg-slate-900 border border-gray-100 dark:border-slate-800 rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-gray-100 dark:border-slate-800 pb-3">
          <h3 class="text-base font-bold text-gray-900 dark:text-white flex items-center gap-2">
            <RotateCcw class="w-5 h-5 text-rose-500" />
            Issue Credit Note (Return / Refund)
          </h3>
          <button @click="creditNoteInvoice = null" class="text-gray-400 hover:text-gray-600">
            <X class="w-5 h-5" />
          </button>
        </div>

        <form @submit.prevent="submitCreditNote" class="space-y-3">
          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Original Invoice</label>
            <input
              disabled
              :value="creditNoteInvoice.invoiceNumber"
              class="w-full text-xs bg-gray-100 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono"
            />
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Return Reason *</label>
            <select
              v-model="creditNoteForm.reason"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            >
              <option value="CUSTOMER_RETURN">Customer Return / Exchange</option>
              <option value="DEFECTIVE_PRODUCT">Defective / Manufacturing Flaw</option>
              <option value="BILLING_CORRECTION">Billing Correction / Overcharge</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Refund Mode</label>
            <select
              v-model="creditNoteForm.refundMode"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 text-gray-900 dark:text-white"
            >
              <option value="STORE_CREDIT_VOUCHER">Store Credit Voucher</option>
              <option value="BANK_TRANSFER">Bank Transfer / UPI</option>
              <option value="CASH">Cash Refund</option>
            </select>
          </div>

          <div>
            <label class="block text-xs font-semibold text-gray-700 dark:text-slate-300 mb-1">Refund Amount (₹) *</label>
            <input
              v-model.number="creditNoteForm.refundAmount"
              required
              type="number"
              class="w-full text-xs bg-gray-50 dark:bg-slate-800 border border-gray-200 dark:border-slate-700 rounded-lg p-2 font-mono font-bold"
            />
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-gray-100 dark:border-slate-800">
            <button
              type="button"
              @click="creditNoteInvoice = null"
              class="px-4 py-2 border border-gray-200 dark:border-slate-700 rounded-lg text-xs font-semibold text-gray-700 dark:text-slate-300"
            >
              Cancel
            </button>
            <button
              type="submit"
              :disabled="savingCreditNote"
              class="px-4 py-2 bg-rose-600 hover:bg-rose-500 font-bold text-white rounded-lg text-xs shadow-md transition disabled:opacity-50"
            >
              {{ savingCreditNote ? 'Issuing...' : 'Issue Credit Note' }}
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
  Receipt,
  Plus,
  History,
  UserCheck,
  Tag,
  Coins,
  Gift,
  FileSpreadsheet,
  Printer,
  BadgePercent,
  Download,
  RotateCcw,
  X
} from 'lucide-vue-next'

const activeTab = ref('pos')
const submitting = ref(false)
const savingCreditNote = ref(false)
const invoices = ref([])
const creditNoteInvoice = ref(null)

const invoiceForm = ref({
  customerName: 'Kavitha Sundaram',
  customerPhone: '9840123456',
  customerAddress: '42, Cathedral Road, Chennai',
  customerStateCode: '33', // Tamil Nadu
  redemptionVoucherCode: '',
  loyaltyPointsRedeemed: 0,
  items: [
    {
      stockItemId: null,
      tagNo: 'TAG-GLD-DEMO1',
      itemDescription: '22K Traditional Gold Haram',
      metal: 'GOLD',
      purity: '22K',
      hsnCode: '7113',
      grossWeightGrams: 24.500,
      netWeightGrams: 24.500,
      ratePerGram: 7150,
      makingCharge: 14000
    }
  ],
  oldGoldItems: []
})

const creditNoteForm = ref({
  reason: 'CUSTOMER_RETURN',
  refundMode: 'STORE_CREDIT_VOUCHER',
  refundAmount: 0,
  notes: ''
})

const addItem = () => {
  invoiceForm.value.items.push({
    stockItemId: null,
    tagNo: '',
    itemDescription: '22K Gold Jewellery',
    metal: 'GOLD',
    purity: '22K',
    hsnCode: '7113',
    grossWeightGrams: 10.0,
    netWeightGrams: 10.0,
    ratePerGram: 7150,
    makingCharge: 5500
  })
}

const removeItem = (idx) => {
  invoiceForm.value.items.splice(idx, 1)
}

const addOldGold = () => {
  invoiceForm.value.oldGoldItems.push({
    itemDescription: 'Old 22K Gold Chain',
    grossWeightGrams: 5.0,
    meltingLossPercent: 2.0,
    buyRatePerGram: 6800,
    remarks: 'Scrap exchange'
  })
}

const removeOldGold = (idx) => {
  invoiceForm.value.oldGoldItems.splice(idx, 1)
}

const getItemTotal = (item) => {
  const metalVal = (item.netWeightGrams || 0) * (item.ratePerGram || 0)
  const making = item.makingCharge || 0
  return Math.round(metalVal + making)
}

const getOldGoldValue = (og) => {
  const gross = og.grossWeightGrams || 0
  const lossPct = og.meltingLossPercent || 0
  const netPure = gross * (1 - lossPct / 100)
  return Math.round(netPure * (og.buyRatePerGram || 0))
}

const calcMetalValue = computed(() => {
  return invoiceForm.value.items.reduce((acc, i) => acc + (i.netWeightGrams || 0) * (i.ratePerGram || 0), 0)
})

const calcMakingCharges = computed(() => {
  return invoiceForm.value.items.reduce((acc, i) => acc + (i.makingCharge || 0), 0)
})

const calcTaxableValue = computed(() => {
  return calcMetalValue.value + calcMakingCharges.value
})

const calcCgst = computed(() => {
  if (invoiceForm.value.customerStateCode !== '33') return 0
  return Math.round(calcTaxableValue.value * 0.015)
})

const calcSgst = computed(() => {
  if (invoiceForm.value.customerStateCode !== '33') return 0
  return Math.round(calcTaxableValue.value * 0.015)
})

const calcIgst = computed(() => {
  if (invoiceForm.value.customerStateCode === '33') return 0
  return Math.round(calcTaxableValue.value * 0.03)
})

const calcTotalWithTax = computed(() => {
  return calcTaxableValue.value + calcCgst.value + calcSgst.value + calcIgst.value
})

const calcOldGoldDeduction = computed(() => {
  return invoiceForm.value.oldGoldItems.reduce((acc, og) => acc + getOldGoldValue(og), 0)
})

const calcNetPayable = computed(() => {
  const net = calcTotalWithTax.value - calcOldGoldDeduction.value - (invoiceForm.value.loyaltyPointsRedeemed || 0)
  return Math.max(0, net)
})

const generateInvoice = async () => {
  submitting.value = true
  try {
    const payload = {
      customerName: invoiceForm.value.customerName,
      customerPhone: invoiceForm.value.customerPhone,
      customerAddress: invoiceForm.value.customerAddress,
      customerStateCode: invoiceForm.value.customerStateCode,
      redemptionVoucherCode: invoiceForm.value.redemptionVoucherCode || null,
      loyaltyPointsRedeemed: invoiceForm.value.loyaltyPointsRedeemed || 0,
      items: invoiceForm.value.items.map(i => ({
        stockItemId: i.stockItemId,
        tagNo: i.tagNo,
        itemDescription: i.itemDescription,
        hsnCode: i.hsnCode,
        metal: i.metal,
        purity: i.purity,
        grossWeightGrams: i.grossWeightGrams,
        netWeightGrams: i.netWeightGrams,
        ratePaisePerGram: Math.round(i.ratePerGram * 100),
        makingChargePaise: Math.round(i.makingCharge * 100)
      })),
      oldGoldItems: invoiceForm.value.oldGoldItems.map(og => ({
        itemDescription: og.itemDescription,
        grossWeightGrams: og.grossWeightGrams,
        purityAssessed: '22K',
        meltingLossPercent: og.meltingLossPercent,
        buyRatePaisePerGram: Math.round(og.buyRatePerGram * 100),
        remarks: og.remarks
      }))
    }

    const res = await axios.post('/api/v1/invoices', payload)
    if (res.data?.data) {
      const inv = res.data.data
      alert(`Invoice ${inv.invoiceNumber} created successfully!`)
      downloadInvoicePdf(inv.id)
      await fetchInvoices()
      activeTab.value = 'history'
    }
  } catch (err) {
    alert('Failed to generate invoice: ' + (err.response?.data?.message || err.message))
  } finally {
    submitting.value = false
  }
}

const fetchInvoices = async () => {
  try {
    const res = await axios.get('/api/v1/invoices', { params: { page: 0, size: 50 } })
    if (res.data?.data?.content) {
      invoices.value = res.data.data.content
    } else if (Array.isArray(res.data?.data)) {
      invoices.value = res.data.data
    }
  } catch (err) {
    console.error('Failed to fetch invoices:', err)
  }
}

const downloadInvoicePdf = (id) => {
  window.open(`/api/v1/invoices/${id}/pdf`, '_blank')
}

const openCreditNoteModal = (inv) => {
  creditNoteInvoice.value = inv
  creditNoteForm.value.refundAmount = inv.netInvoiceAmountPaise / 100
}

const submitCreditNote = async () => {
  savingCreditNote.value = true
  try {
    const payload = {
      reason: creditNoteForm.value.reason,
      refundMode: creditNoteForm.value.refundMode,
      refundAmountPaise: Math.round(creditNoteForm.value.refundAmount * 100),
      notes: creditNoteForm.value.notes || 'Admin credit note return'
    }
    await axios.post(`/api/v1/invoices/${creditNoteInvoice.value.id}/credit-note`, payload)
    alert('Credit Note issued successfully!')
    creditNoteInvoice.value = null
    await fetchInvoices()
  } catch (err) {
    alert('Failed to issue credit note: ' + (err.response?.data?.message || err.message))
  } finally {
    savingCreditNote.value = false
  }
}

const formatNumber = (num) => {
  if (!num) return '0'
  return Math.round(num).toLocaleString('en-IN')
}

const formatPaise = (paise) => {
  if (!paise) return '0'
  return (paise / 100).toLocaleString('en-IN')
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  fetchInvoices()
})
</script>
