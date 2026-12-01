import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import RequestListView from '../views/RequestListView.vue'
import RequestForm from '../views/RequestForm.vue'
import RequestDetail from '../views/RequestDetail.vue'
import PortfolioCard from '../views/PortfolioCard.vue'
import PortfolioView from '../views/PortfolioView.vue'
import FreelancerProfileView from '../views/FreelancerProfileView.vue'
import ServicePackagesView from '../views/freelancer/ServicePackagesView.vue'
import RevisionTermsView from '../views/RevisionTermsView.vue'
import RegisterView from '../views/RegisterView.vue'
import LoginView from '../views/LoginView.vue'
import ProfileView from '../views/ProfileView.vue'
import EditProfileView from '../views/EditProfileView.vue'
import UmkmProfileView from '../views/UmkmProfileView.vue'
import RequestBrowseView from '../views/freelancer/RequestBrowseView.vue'
import ApplicationFormView from '../views/freelancer/ApplicationFormView.vue'
import MyApplicationsView from '../views/freelancer/MyApplicationsView.vue'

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
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/requests/:id/apply',
      name: 'freelancer-application-form',
      component: ApplicationFormView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/freelancer/applications',
      name: 'freelancer-applications',
      component: MyApplicationsView,
      meta: { requiresAuth: true, role: 'FREELANCER' },
    },
    {
      path: '/revision-terms',
      name: 'revision-terms',
      component: RevisionTermsView,
    },
    {
      path: '/profile',
      name: 'account-profile',
      component: ProfileView,
      meta: { requiresAuth: true, role: 'UMKM' },
    },
    {
      path: '/profile/edit',
      name: 'account-profile-edit',
      component: EditProfileView,
      meta: { requiresAuth: true, role: 'UMKM' },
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
  ],
})

export default router