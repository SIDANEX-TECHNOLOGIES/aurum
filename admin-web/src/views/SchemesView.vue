<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          {{ $t('nav.schemes') }}
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          Configure unlimited gold savings schemes, maturity bonuses, and schedules
        </p>
      </div>
      <button class="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-slate-950 font-semibold text-sm transition-colors shadow-sm shadow-amber-500/20">
        <span>+ Add New Scheme Plan</span>
      </button>
    </div>

    <!-- Scheme Cards Grid -->
    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div class="bg-white dark:bg-slate-900 p-6 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm hover:border-amber-400 dark:hover:border-amber-500/50 transition-all">
        <div class="flex justify-between items-start">
          <span class="px-2.5 py-1 rounded-full text-xs font-semibold bg-amber-100 dark:bg-amber-500/10 text-amber-800 dark:text-amber-400">
            Fixed Amount
          </span>
          <span class="text-xs text-emerald-600 dark:text-emerald-400 font-semibold">Active</span>
        </div>
        <h3 class="mt-4 text-lg font-bold text-gray-900 dark:text-white">Swarna 11-Month Plan</h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">Pay 11 instalments, 12th month jeweller bonus contribution</p>
        <div class="mt-4 pt-4 border-t border-gray-100 dark:border-slate-800 space-y-2 text-xs">
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Tenure:</span>
            <span class="font-semibold text-gray-900 dark:text-white">11 Months</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Monthly Instalment:</span>
            <span class="font-semibold text-gray-900 dark:text-white">₹1,000 to ₹50,000</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Maturity Benefit:</span>
            <span class="font-semibold text-amber-600 dark:text-amber-400">100% 12th Month Bonus</span>
          </div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 p-6 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm hover:border-amber-400 dark:hover:border-amber-500/50 transition-all">
        <div class="flex justify-between items-start">
          <span class="px-2.5 py-1 rounded-full text-xs font-semibold bg-yellow-100 dark:bg-yellow-500/10 text-yellow-800 dark:text-yellow-400">
            Weight Accumulation
          </span>
          <span class="text-xs text-emerald-600 dark:text-emerald-400 font-semibold">Active</span>
        </div>
        <h3 class="mt-4 text-lg font-bold text-gray-900 dark:text-white">Dhan Varsha Weight Plan</h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">Grams credited every month at the live rate of the day</p>
        <div class="mt-4 pt-4 border-t border-gray-100 dark:border-slate-800 space-y-2 text-xs">
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Tenure:</span>
            <span class="font-semibold text-gray-900 dark:text-white">12 Months</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Min Grams / Mo:</span>
            <span class="font-semibold text-gray-900 dark:text-white">1.000 gram (22K)</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Maturity Benefit:</span>
            <span class="font-semibold text-amber-600 dark:text-amber-400">0% Making Charges Waiver</span>
          </div>
        </div>
      </div>

      <div class="bg-white dark:bg-slate-900 p-6 rounded-2xl border border-gray-200 dark:border-slate-800 shadow-sm hover:border-amber-400 dark:hover:border-amber-500/50 transition-all">
        <div class="flex justify-between items-start">
          <span class="px-2.5 py-1 rounded-full text-xs font-semibold bg-blue-100 dark:bg-blue-500/10 text-blue-800 dark:text-blue-400">
            Flexible Amount
          </span>
          <span class="text-xs text-emerald-600 dark:text-emerald-400 font-semibold">Active</span>
        </div>
        <h3 class="mt-4 text-lg font-bold text-gray-900 dark:text-white">Flexi Gold Savings</h3>
        <p class="text-xs text-gray-500 dark:text-slate-400 mt-1">Deposit anytime from ₹500 upwards with special festival discount</p>
        <div class="mt-4 pt-4 border-t border-gray-100 dark:border-slate-800 space-y-2 text-xs">
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Tenure:</span>
            <span class="font-semibold text-gray-900 dark:text-white">Flexible (6-12 Mo)</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Min Amount:</span>
            <span class="font-semibold text-gray-900 dark:text-white">₹500 / instalment</span>
          </div>
          <div class="flex justify-between text-gray-600 dark:text-slate-400">
            <span>Maturity Benefit:</span>
            <span class="font-semibold text-amber-600 dark:text-amber-400">Making Charge Discount</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
