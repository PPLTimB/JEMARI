import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import RequestListView from '../views/RequestListView.vue'
import RequestForm from '../views/RequestForm.vue'
import RequestDetail from '../views/RequestDetail.vue'
import PortfolioCard from '../views/PortfolioCard.vue'
import FreelancerProfileView from '../views/FreelancerProfileView.vue'
import ServicePackagesView from '../views/freelancer/ServicePackagesView.vue'
import PaidAddonsView from '../views/freelancer/PaidAddonsView.vue'
import RevisionTermsView from '../views/RevisionTermsView.vue'
import PortfolioView from '../views/PortfolioView.vue'
import RegisterView from '../views/RegisterView.vue'
import LoginView from '../views/LoginView.vue'
import UmkmProfileView from '../views/UmkmProfileView.vue'
import PengajuanRevisiView from '../views/revisi/PengajuanRevisiView.vue'
import ShortlistView from '../views/ShortlistView.vue'
import ApplicationFormView from '../views/freelancer/ApplicationFormView.vue'
import MyApplicationsView from '../views/freelancer/MyApplicationsView.vue'
import FreelancerRequestListView from '../views/freelancer/FreelancerRequestListView.vue'
import FreelancerRequestDetailView from '../views/freelancer/FreelancerRequestDetailView.vue'
import SavedRequestsView from '../views/freelancer/SavedRequestsView.vue'
import WorkResultView from '../views/freelancer/WorkResultView.vue'
import FreelancerWalletView from '../views/freelancer/FreelancerWalletView.vue'
import UmkmProjectsView from '../views/UmkmProjectsView.vue'
import UmkmEscrowView from '../views/UmkmEscrowView.vue'
import ProjectProgressView from '../views/ProjectProgressView.vue'
import FreelancerProjectsView from '../views/freelancer/FreelancerProjectsView.vue'
import SelectApplicantView from '../views/SelectApplicantView.vue'
import AdminMonitoringView from '../views/AdminMonitoringView.vue'

// JRI-35: Penilaian Kesiapan Digital UMKM
import DigitalReadinessView from '../views/DigitalReadinessView.vue'

function getStoredToken() {
  return (
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')
  )
}

function getStoredRole() {
  const rawUser = localStorage.getItem('user') || localStorage.getItem('jemari_user')
  if (rawUser) {
    try {
      const parsed = JSON.parse(rawUser)
      if (parsed?.role) {
        return String(parsed.role).replace(/^ROLE_/i, '').toUpperCase()
      }
    } catch (_) {}
  }

  const token = getStoredToken()
  if (!token || !token.includes('.')) return null

  try {
    const base64Url = token.split('.')[1]
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
    const payload = JSON.parse(window.atob(base64))
    const rawRole =
      payload.role ||
      (Array.isArray(payload.roles) ? payload.roles[0] : null) ||
      (Array.isArray(payload.authorities) ? payload.authorities[0] : null)
    return rawRole ? String(rawRole).replace(/^ROLE_/i, '').toUpperCase() : null
  } catch (_) {
    return null
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/freelancer/dompet',
      name: 'freelancer-dompet',
      component: FreelancerWalletView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/register',
      name: 'register',
      component: RegisterView,
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
    },
    {
      path: '/request-saya',
      name: 'request-saya',
      component: RequestListView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/request/buat',
      name: 'request-buat',
      component: RequestForm,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/request/:id',
      name: 'request-detail',
      component: RequestDetail,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/request/edit/:id',
      name: 'request-edit',
      component: RequestForm,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/portfolio',
      name: 'Portfolio',
      component: PortfolioView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/profile',
      name: 'freelancer-profile',
      component: FreelancerProfileView,
    },
    {
      path: '/freelancer/packages',
      name: 'freelancer-packages',
      component: ServicePackagesView,
    },
    {
      path: '/freelancer/paid-addons',
      name: 'freelancer-paid-addons',
      component: PaidAddonsView,
    },
    {
      path: '/revision-terms',
      name: 'revision-terms',
      component: RevisionTermsView,
    },
    {
      path: '/paket/:id',
      name: 'paket-detail',
      component: () => import('../views/PaketDetailView.vue'),
    },
    {
      path: '/freelancer/paket/:id/varian',
      name: 'kelola-varian',
      component: () => import('../views/KelolaVarianView.vue'),
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/umkm/profile',
      name: 'umkm-profile',
      component: UmkmProfileView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/pesanan/:pesananId/revisi',
      name: 'pengajuan-revisi',
      component: PengajuanRevisiView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/shortlist',
      name: 'umkm-shortlist',
      component: ShortlistView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    // JRI-35: Route Penilaian Kesiapan Digital UMKM
    {
      path: '/umkm/digital-readiness',
      name: 'umkm-digital-readiness',
      component: DigitalReadinessView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },

    {
      path: '/freelancer/requests',
      name: 'freelancer-requests',
      component: FreelancerRequestListView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/requests/:id/apply',
      name: 'freelancer-application-create',
      component: ApplicationFormView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/requests/:id',
      name: 'freelancer-request-detail',
      component: FreelancerRequestDetailView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/applications',
      name: 'freelancer-applications',
      component: MyApplicationsView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/saved-requests',
      name: 'freelancer-saved-requests',
      component: SavedRequestsView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/umkm/pesanan/:projectId/ulasan',
      name: 'ulasan-proyek',
      component: () => import('../views/ulasan/UlasanProyekView.vue'),
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/freelancer/:freelancerProfileId/ulasan',
      name: 'freelancer-ulasan',
      component: () => import('../views/ulasan/FreelancerUlasanView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/katalog',
      redirect: '/#katalog',
    },
    {
      path: '/freelancer/work-results',
      name: 'freelancer-work-results',
      component: WorkResultView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/projects',
      name: 'freelancer-projects',
      component: FreelancerProjectsView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/projects/:id',
      name: 'freelancer-project-progress',
      component: ProjectProgressView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/umkm/projects',
      name: 'umkm-projects',
      component: UmkmProjectsView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/projects/:id',
      name: 'umkm-project-progress',
      component: ProjectProgressView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/pesanan',
      name: 'umkm-pesanan',
      component: UmkmProjectsView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/escrow',
      name: 'umkm-escrow',
      component: UmkmEscrowView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/admin/pengguna',
      name: 'admin-kelola-pengguna',
      component: () => import('../views/admin/KelolaPenggunaView.vue'),
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
      path: '/umkm/select-applicant/:applicationId',
      name: 'select-applicant',
      component: SelectApplicantView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/admin/monitoring',
      name: 'admin-monitoring',
      component: AdminMonitoringView,
      meta: { requiresAuth: true, role: 'ADMIN' },
    },
    {
      path: '/monitoring-status',
      name: 'monitoring-status',
      component: () => import('../views/MonitoringStatusView.vue'),
      meta: { requiresAuth: true, role: 'UMKM' },
    },
  ],
})

router.beforeEach((to, from, next) => {
  if (!to.meta?.requiresAuth) {
    next()
    return
  }

  const token = getStoredToken()
  if (!token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  if (to.meta.role) {
    const role = getStoredRole()
    if (role && role !== to.meta.role) {
      next('/')
      return
  const role = getStoredRole()
  if (!role || role !== to.meta.role) {
    next('/')
    return
    }
  }

  next()
})

export default router