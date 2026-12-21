
import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import RequestListView from '../views/RequestListView.vue'
import RequestForm from '../views/RequestForm.vue'
import RequestDetail from '../views/RequestDetail.vue'
import PortfolioCard from '../views/PortfolioCard.vue'
import FreelancerProfileView from '../views/FreelancerProfileView.vue'
import ServicePackagesView from '../views/freelancer/ServicePackagesView.vue'
import RevisionTermsView from '../views/RevisionTermsView.vue'
import PortfolioView from '../views/PortfolioView.vue'
import RegisterView from '../views/RegisterView.vue'
import LoginView from '../views/LoginView.vue'
import UmkmProfileView from '../views/UmkmProfileView.vue'
import ShortlistView from '../views/ShortlistView.vue'
import RequestBrowseView from '../views/freelancer/RequestBrowseView.vue'
import ApplicationFormView from '../views/freelancer/ApplicationFormView.vue'
import MyApplicationsView from '../views/freelancer/MyApplicationsView.vue'

const getAuthToken = () =>
  localStorage.getItem('jemari_token') ||
  localStorage.getItem('jemari_jwt_token') ||
  localStorage.getItem('token') ||
  localStorage.getItem('accessToken')

const normalizeRole = (role) =>
  String(role).replace(/^ROLE_/i, '').toUpperCase()

const getCurrentRole = () => {
  const rawUser = localStorage.getItem('user') || localStorage.getItem('jemari_user')

  if (rawUser) {
    try {
      const user = JSON.parse(rawUser)
      if (user?.role) return normalizeRole(user.role)
    } catch {
      // Fall through to the other stored role sources.
    }
  }

  const storedRole = localStorage.getItem('userRole') || localStorage.getItem('role')
  if (storedRole) return normalizeRole(storedRole)

  const token = getAuthToken()
  if (!token) return null

  try {
    const base64Url = token.split('.')[1]
    if (!base64Url) return null

    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
    const payload = JSON.parse(window.atob(base64))
    const role =
      payload.role ||
      (Array.isArray(payload.roles) ? payload.roles[0] : null) ||
      (Array.isArray(payload.authorities) ? payload.authorities[0] : null)

    return role ? normalizeRole(role) : null
  } catch {
    return null
  }
}

const requireFreelancer = (to) => {
  if (!getAuthToken()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (getCurrentRole() !== 'FREELANCER') {
    return { name: 'home' }
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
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
    },
    {
      path: '/request/buat',
      name: 'request-buat',
      component: RequestForm,
    },
    {
      path: '/request/:id',
      name: 'request-detail',
      component: RequestDetail,
    },
    {
      path: '/request/edit/:id',
      name: 'request-edit',
      component: RequestForm,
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
      path: '/freelancer/requests',
      name: 'freelancer-requests',
      component: RequestBrowseView,
      beforeEnter: requireFreelancer,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/requests/:id/apply',
      name: 'freelancer-application-create',
      component: ApplicationFormView,
      beforeEnter: requireFreelancer,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/applications',
      name: 'freelancer-applications',
      component: MyApplicationsView,
      beforeEnter: requireFreelancer,
      meta: { requiresAuth: true, role: 'FREELANCER' },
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
    },
    {
      path: '/umkm/profile',
      name: 'umkm-profile',
      component: UmkmProfileView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/shortlist',
      name: 'umkm-shortlist',
      component: ShortlistView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/freelancer/projects',
      name: 'freelancer-projects',
      component: () => import('../views/freelancer/FreelancerProjectsView.vue'),
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/projects/:id',
      name: 'freelancer-project-progress',
      component: () => import('../views/ProjectProgressView.vue'),
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/umkm/projects',
      name: 'umkm-projects',
      component: () => import('../views/UmkmProjectsView.vue'),
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/umkm/projects/:id',
      name: 'umkm-project-progress',
      component: () => import('../views/ProjectProgressView.vue'),
      meta: { requiresAuth: true, role: 'UMKM' },
    },
  ],
})

export default router
