import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '../layouts/AppLayout.vue'
import DashboardView from '../views/DashboardView.vue'
import SchemesView from '../views/SchemesView.vue'
import SettingsView from '../views/SettingsView.vue'

const routes = [
  {
    path: '/',
    component: AppLayout,
    children: [
      {
        path: '',
        name: 'dashboard',
        component: DashboardView,
        meta: { title: 'Dashboard', breadcrumbs: ['Home', 'Dashboard'] }
      },
      {
        path: 'schemes',
        name: 'schemes',
        component: SchemesView,
        meta: { title: 'Gold Schemes', breadcrumbs: ['Home', 'Gold Schemes'] }
      },
      {
        path: 'settings',
        name: 'settings',
        component: SettingsView,
        meta: { title: 'Tenant Settings', breadcrumbs: ['Home', 'Tenant Settings'] }
      }
    ]
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})
