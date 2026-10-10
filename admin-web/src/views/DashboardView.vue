<template>
  <div class="space-y-6 max-w-7xl mx-auto">
    <!-- Page Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-gray-900 dark:text-white tracking-tight">
          {{ $t('dashboard.title') }}
        </h1>
        <p class="text-sm text-gray-500 dark:text-slate-400 mt-1">
          {{ $t('dashboard.subtitle') }}
        </p>
      </div>
      <div class="flex items-center gap-2">
        <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400 border border-emerald-200 dark:border-emerald-800">
          <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
          Live Rates Active
        </span>
      </div>
    </div>

    <!-- KPI Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-sm hover:shadow-md transition-shadow">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>{{ $t('dashboard.goldRate24k') }}</span>
          <span class="text-amber-500 font-bold">24K</span>
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-bold text-gray-900 dark:text-white">₹7,420</span>
          <span class="text-xs font-semibold text-emerald-600 dark:text-emerald-400">+₹35 today</span>
        </div>
        <p class="text-[11px] text-gray-400 dark:text-slate-500 mt-1">Updated 10 mins ago</p>
      </div>

      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-sm hover:shadow-md transition-shadow">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>{{ $t('dashboard.goldRate22k') }}</span>
          <span class="text-amber-600 font-bold">22K</span>
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-bold text-gray-900 dark:text-white">₹6,805</span>
          <span class="text-xs font-semibold text-emerald-600 dark:text-emerald-400">+₹30 today</span>
        </div>
        <p class="text-[11px] text-gray-400 dark:text-slate-500 mt-1">Hallmark 916 Standard</p>
      </div>

      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-sm hover:shadow-md transition-shadow">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>{{ $t('dashboard.silverRate') }}</span>
          <span class="text-slate-400 font-bold">999</span>
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-bold text-gray-900 dark:text-white">₹96.50</span>
          <span class="text-xs font-semibold text-rose-500 dark:text-rose-400">-₹0.50</span>
        </div>
        <p class="text-[11px] text-gray-400 dark:text-slate-500 mt-1">Pure Silver Fine</p>
      </div>

      <div class="bg-white dark:bg-slate-900 p-5 rounded-2xl border border-gray-200/80 dark:border-slate-800 shadow-sm hover:shadow-md transition-shadow">
        <div class="flex items-center justify-between text-gray-500 dark:text-slate-400 text-xs font-medium uppercase tracking-wider">
          <span>{{ $t('dashboard.todayCollections') }}</span>
          <span class="text-indigo-500 font-bold">UPI/Cash</span>
        </div>
        <div class="mt-2 flex items-baseline gap-2">
          <span class="text-2xl font-bold text-gray-900 dark:text-white">₹3,45,000</span>
          <span class="text-xs font-semibold text-emerald-600 dark:text-emerald-400">42 dues</span>
        </div>
        <p class="text-[11px] text-gray-400 dark:text-slate-500 mt-1">Scheme instalments</p>
      </div>
    </div>

    <!-- Quick Actions Banner -->
    <div class="bg-gradient-to-r from-amber-500/10 via-amber-500/5 to-transparent border border-amber-200/60 dark:border-amber-500/20 rounded-2xl p-6">
      <h3 class="text-sm font-bold text-amber-900 dark:text-amber-300 uppercase tracking-wider">
        {{ $t('dashboard.quickActions') }}
      </h3>
      <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 mt-4">
        <button class="flex items-center justify-center p-3 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 hover:border-amber-400 dark:hover:border-amber-500 transition-colors shadow-sm text-sm font-semibold text-gray-800 dark:text-slate-200">
          + {{ $t('dashboard.newEnrolment') }}
        </button>
        <button class="flex items-center justify-center p-3 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 hover:border-amber-400 dark:hover:border-amber-500 transition-colors shadow-sm text-sm font-semibold text-gray-800 dark:text-slate-200">
          💳 {{ $t('dashboard.recordPayment') }}
        </button>
        <button class="flex items-center justify-center p-3 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 hover:border-amber-400 dark:hover:border-amber-500 transition-colors shadow-sm text-sm font-semibold text-gray-800 dark:text-slate-200">
          🧾 {{ $t('dashboard.counterBilling') }}
        </button>
        <button class="flex items-center justify-center p-3 rounded-xl bg-white dark:bg-slate-900 border border-gray-200 dark:border-slate-800 hover:border-amber-400 dark:hover:border-amber-500 transition-colors shadow-sm text-sm font-semibold text-gray-800 dark:text-slate-200">
          📈 {{ $t('dashboard.updateRates') }}
        </button>
      </div>
    </div>

    <!-- Overview Table -->
    <div class="bg-white dark:bg-slate-900 rounded-2xl border border-gray-200/80 dark:border-slate-800 overflow-hidden shadow-sm">
      <div class="p-5 border-b border-gray-100 dark:border-slate-800 flex items-center justify-between">
        <h3 class="font-bold text-gray-900 dark:text-white text-base">
          Recent Scheme Instalments
        </h3>
        <span class="text-xs text-gray-500 dark:text-slate-400">Showing last 4 transactions</span>
      </div>
      <div class="overflow-x-auto">
        <table class="w-full text-left text-sm">
          <thead class="bg-gray-50 dark:bg-slate-800/50 text-xs font-semibold text-gray-500 dark:text-slate-400 uppercase tracking-wider">
            <tr>
              <th class="p-4">Customer</th>
              <th class="p-4">Chit / Plan</th>
              <th class="p-4">Instalment #</th>
              <th class="p-4">Amount</th>
              <th class="p-4">Mode</th>
              <th class="p-4">Status</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-gray-100 dark:divide-slate-800 text-gray-700 dark:text-slate-300">
            <tr>
              <td class="p-4 font-medium text-gray-900 dark:text-white">Meenakshi Sundaram</td>
              <td class="p-4">Swarna 11-Month (₹5,000/mo)</td>
              <td class="p-4">6 of 11</td>
              <td class="p-4 font-semibold text-gray-900 dark:text-white">₹5,000</td>
              <td class="p-4">UPI (Auto-Pay)</td>
              <td class="p-4">
                <span class="px-2 py-1 text-xs rounded-full font-medium bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400">
                  Paid
                </span>
              </td>
            </tr>
            <tr>
              <td class="p-4 font-medium text-gray-900 dark:text-white">Ramesh Patel</td>
              <td class="p-4">Gold Weight Accumulation (2g/mo)</td>
              <td class="p-4">3 of 12</td>
              <td class="p-4 font-semibold text-gray-900 dark:text-white">₹13,610 (2.000g)</td>
              <td class="p-4">Cash (Counter)</td>
              <td class="p-4">
                <span class="px-2 py-1 text-xs rounded-full font-medium bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400">
                  Paid
                </span>
              </td>
            </tr>
            <tr>
              <td class="p-4 font-medium text-gray-900 dark:text-white">Ananya Sharma</td>
              <td class="p-4">Flexi Gold SIP</td>
              <td class="p-4">8 of 11</td>
              <td class="p-4 font-semibold text-gray-900 dark:text-white">₹2,500</td>
              <td class="p-4">Net Banking</td>
              <td class="p-4">
                <span class="px-2 py-1 text-xs rounded-full font-medium bg-emerald-100 text-emerald-800 dark:bg-emerald-500/10 dark:text-emerald-400">
                  Paid
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
