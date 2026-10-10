import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '../layouts/AppLayout.vue'
import DashboardView from '../views/DashboardView.vue'
import SchemesView from '../views/SchemesView.vue'
import SettingsView from '../views/SettingsView.vue'
import StaffView from '../views/StaffView.vue'
import BranchesView from '../views/BranchesView.vue'
import RolesView from '../views/RolesView.vue'
import FeaturesView from '../views/FeaturesView.vue'
import LoginView from '../views/LoginView.vue'
import CustomersView from '../views/CustomersView.vue'
import CustomerDetailsView from '../views/CustomerDetailsView.vue'
import KycReviewView from '../views/KycReviewView.vue'
import EnrolmentsView from '../views/EnrolmentsView.vue'
import ChitDetailsView from '../views/ChitDetailsView.vue'
import RedemptionsView from '../views/RedemptionsView.vue'
import PaymentsView from '../views/PaymentsView.vue'
import RatesView from '../views/RatesView.vue'
import DigiGoldAdminView from '../views/DigiGoldAdminView.vue'
import AgentHandoversView from '../views/AgentHandoversView.vue'
import NotificationsView from '../views/NotificationsView.vue'
import LoyaltyView from '../views/LoyaltyView.vue'
import CatalogAdminView from '../views/CatalogAdminView.vue'
import OrdersAdminView from '../views/OrdersAdminView.vue'
import InventoryAdminView from '../views/InventoryAdminView.vue'
import InvoicingAdminView from '../views/InvoicingAdminView.vue'
import GiftsAdminView from '../views/GiftsAdminView.vue'
import ReportsView from '../views/ReportsView.vue'
import SupportAdminView from '../views/SupportAdminView.vue'
import TenantHealthAdminView from '../views/TenantHealthAdminView.vue'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { public: true, title: 'Sign In' }
  },
  {
    path: '/',
    component: AppLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'dashboard',
        component: DashboardView,
        meta: { title: 'Dashboard', breadcrumbs: ['Home', 'Dashboard'] }
      },
      {
        path: 'customers',
        name: 'customers',
        component: CustomersView,
        meta: { title: 'Customer Directory', breadcrumbs: ['Home', 'Customers'] }
      },
      {
        path: 'customers/:id',
        name: 'customer-details',
        component: CustomerDetailsView,
        meta: { title: 'Customer 360° Profile', breadcrumbs: ['Home', 'Customers', 'Profile 360°'] }
      },
      {
        path: 'kyc-reviews',
        name: 'kyc-reviews',
        component: KycReviewView,
        meta: { title: 'KYC Verification Queue', breadcrumbs: ['Home', 'Compliance', 'KYC Reviews'], requiredRole: ['OWNER', 'BRANCH_MANAGER'] }
      },
      {
        path: 'schemes',
        name: 'schemes',
        component: SchemesView,
        meta: { title: 'Gold Schemes', breadcrumbs: ['Home', 'Gold Schemes'] }
      },
      {
        path: 'enrolments',
        name: 'enrolments',
        component: EnrolmentsView,
        meta: { title: 'Chit Enrolments', breadcrumbs: ['Home', 'Gold Schemes', 'Enrolments'] }
      },
      {
        path: 'enrolments/:id',
        name: 'chit-details',
        component: ChitDetailsView,
        meta: { title: 'Chit Passbook & Ledger', breadcrumbs: ['Home', 'Gold Schemes', 'Passbook'] }
      },
      {
        path: 'redemptions',
        name: 'redemptions',
        component: RedemptionsView,
        meta: { title: 'Redemption Vouchers', breadcrumbs: ['Home', 'Gold Schemes', 'Redemptions'] }
      },
      {
        path: 'payments',
        name: 'payments',
        component: PaymentsView,
        meta: { title: 'Payments & Receipts', breadcrumbs: ['Home', 'Payments & Receipts'] }
      },
      {
        path: 'rates',
        name: 'rates',
        component: RatesView,
        meta: { title: 'Bullion Rates', breadcrumbs: ['Home', 'Bullion Rates'] }
      },
      {
        path: 'digigold',
        name: 'digigold',
        component: DigiGoldAdminView,
        meta: { title: 'Digi Gold Vault', breadcrumbs: ['Home', 'Digi Gold & Silver'] }
      },
      {
        path: 'agent-handovers',
        name: 'agent-handovers',
        component: AgentHandoversView,
        meta: { title: 'Field Collections & Settlements', breadcrumbs: ['Home', 'Field Collections'] }
      },
      {
        path: 'notifications',
        name: 'notifications',
        component: NotificationsView,
        meta: { title: 'Omnichannel Notifications', breadcrumbs: ['Home', 'Broadcasts & Campaigns'] }
      },
      {
        path: 'loyalty',
        name: 'loyalty',
        component: LoyaltyView,
        meta: { title: 'Loyalty & Rewards', breadcrumbs: ['Home', 'Loyalty & Rewards'] }
      },
      {
        path: 'catalog',
        name: 'catalog',
        component: CatalogAdminView,
        meta: { title: 'Product Catalog & Pricing', breadcrumbs: ['Home', 'E-Commerce', 'Catalog'] }
      },
      {
        path: 'orders',
        name: 'orders',
        component: OrdersAdminView,
        meta: { title: 'Orders & Logistics', breadcrumbs: ['Home', 'E-Commerce', 'Orders'] }
      },
      {
        path: 'inventory',
        name: 'inventory',
        component: InventoryAdminView,
        meta: { title: 'Physical Inventory & Tags', breadcrumbs: ['Home', 'Inventory', 'Stock & Tags'] }
      },
      {
        path: 'invoices',
        name: 'invoices',
        component: InvoicingAdminView,
        meta: { title: 'POS Billing & GST Invoices', breadcrumbs: ['Home', 'Billing', 'Invoicing'] }
      },
      {
        path: 'gifts',
        name: 'gifts',
        component: GiftsAdminView,
        meta: { title: 'Gift Stock & Promotions', breadcrumbs: ['Home', 'Inventory', 'Gifts'] }
      },
      {
        path: 'reports',
        name: 'reports',
        component: ReportsView,
        meta: { title: '32+ Reports & Analytics', breadcrumbs: ['Home', 'Analytics', 'Reports'] }
      },
      {
        path: 'staff',
        name: 'staff',
        component: StaffView,
        meta: { title: 'Staff Directory', breadcrumbs: ['Home', 'Staff & Access'], requiredRole: ['OWNER', 'BRANCH_MANAGER'] }
      },
      {
        path: 'branches',
        name: 'branches',
        component: BranchesView,
        meta: { title: 'Branch Management', breadcrumbs: ['Home', 'Branches'], requiredRole: ['OWNER'] }
      },
      {
        path: 'roles',
        name: 'roles',
        component: RolesView,
        meta: { title: 'Roles & Permissions', breadcrumbs: ['Home', 'Security', 'Roles'], requiredRole: ['OWNER'] }
      },
      {
        path: 'features',
        name: 'features',
        component: FeaturesView,
        meta: { title: 'Feature Toggles', breadcrumbs: ['Home', 'Tenant', 'Features'], requiredRole: ['OWNER'] }
      },
      {
        path: 'support',
        name: 'support',
        component: SupportAdminView,
        meta: { title: 'Support & Helpdesk', breadcrumbs: ['Home', 'Support & Helpdesk'] }
      },
      {
        path: 'tenant-health',
        name: 'tenant-health',
        component: TenantHealthAdminView,
        meta: { title: 'Platform Health', breadcrumbs: ['Home', 'Platform Health'], requiredRole: ['OWNER', 'SUPER_ADMIN'] }
      },
      {
        path: 'settings',
        name: 'settings',
        component: SettingsView,
        meta: { title: 'Tenant Settings', breadcrumbs: ['Home', 'Tenant Settings'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.public) {
    if (authStore.isAuthenticated) {
      return next('/')
    }
    return next()
  }

  // Check auth
  if (!authStore.isAuthenticated) {
    return next('/login')
  }

  // Check role restrictions
  if (to.meta.requiredRole && Array.isArray(to.meta.requiredRole)) {
    const currentRole = authStore.role
    if (!to.meta.requiredRole.includes(currentRole) && currentRole !== 'OWNER' && currentRole !== 'SUPER_ADMIN') {
      return next('/')
    }
  }

  next()
})
