<template>
  <header class="navbar">
    <div class="nav-container">
      <!-- Brand Logo -->
      <div class="brand-section">
        <router-link to="/" class="brand-logo">
          <span class="brand-icon">🌿</span>
          <span class="logo-text">JEMARI</span>
        </router-link>
        <span class="brand-tagline">Jembatan Ekonomi Mandiri Rakyat Indonesia</span>
      </div>

      <!-- Navigation Links -->
      <nav class="nav-links">
        <a href="/#cara-kerja" @click.prevent="handleScroll('cara-kerja')" class="nav-item">
          Cara Kerja
        </a>
        <a href="/#peran" @click.prevent="handleScroll('peran')" class="nav-item">
          Peran
        </a>
        <a href="/#katalog" @click.prevent="handleScroll('katalog')" class="nav-item">
          Katalog
        </a>

        <router-link
          v-if="userRole === 'FREELANCER'"
          to="/freelancer/requests"
          class="nav-item"
          active-class="active"
        >
          Cari Request
        </router-link>

        <router-link
          v-if="userRole === 'FREELANCER'"
          to="/freelancer/saved-requests"
          class="nav-item"
          active-class="active"
        >
          Tersimpan
        </router-link>

        <router-link
          v-if="userRole !== 'UMKM'"
          to="/freelancer/packages"
          class="nav-item"
          active-class="active"
        >
          Kelola Jasa
        </router-link>

        <!-- Menu Hasil Pekerjaan khusus Freelancer -->
        <router-link
          v-if="userRole === 'FREELANCER'"
          to="/freelancer/work-results"
          class="nav-item"
          active-class="active"
        >
          Hasil Pekerjaan
        </router-link>

        <router-link
          v-if="userRole === 'FREELANCER'"
          to="/freelancer/applications"
          class="nav-item"
          active-class="active"
        >
          Lamaran Saya
        </router-link>

        <router-link
          v-if="userRole !== 'UMKM'"
          to="/request-saya"
          class="nav-item"
          active-class="active"
        >
          Request Saya
        </router-link>

        <!-- Menu Pesanan Saya khusus UMKM (PBI-13) -->
        <router-link
          v-if="userRole === 'UMKM'"
          to="/umkm/pesanan"
          class="nav-item"
          active-class="active"
        >
          Pesanan Saya
        </router-link>

        <!-- Menu Pantau Status khusus UMKM (PBI-25) -->
        <router-link
          v-if="userRole === 'UMKM'"
          to="/monitoring-status"
          class="nav-item"
          active-class="active"
        >
          Pantau Status
        </router-link>

        <!-- Menu Shortlist khusus UMKM -->
        <router-link
          v-if="userRole === 'UMKM'"
          to="/umkm/shortlist"
          class="nav-item"
          active-class="active"
        >
          Shortlist
        </router-link>

        <router-link
          v-if="userRole === 'UMKM'"
          to="/umkm/profile"
          class="nav-item"
          active-class="active"
        >
          Profil Usaha
        </router-link>

        <!-- Menu Kesiapan Digital khusus UMKM -->
        <router-link
          v-if="userRole === 'UMKM'"
          to="/umkm/digital-readiness"
          class="nav-item"
          active-class="active"
        >
          Kesiapan Digital
        </router-link>

        <router-link
          v-if="userRole !== 'UMKM'"
          to="/portfolio"
          class="nav-item"
          active-class="active"
        >
          Portofolio
        </router-link>

        <router-link
          v-if="userRole === 'FREELANCER'"
          to="/freelancer/projects"
          class="nav-item"
          active-class="active"
        >
          Proyek Saya
        </router-link>

        <router-link
          v-if="userRole === 'UMKM'"
          to="/umkm/projects"
          class="nav-item"
          active-class="active"
        >
          Proyek Saya
        </router-link>
      </nav>

      <!-- Action Buttons & Badge -->
      <div class="nav-actions">
        <router-link
          v-if="userRole !== 'FREELANCER'"
          to="/request/buat"
          class="nav-btn-create"
        >
          + Buat Request
        </router-link>

        <!-- Tampil saat BELUM login -->
        <template v-if="!userRole">
          <router-link to="/login" class="nav-btn-login">
            Masuk
          </router-link>
          <router-link to="/register" class="nav-btn-register">
            Daftar
          </router-link>
        </template>

        <!-- Tampil saat SUDAH login -->
        <template v-else>
          <span class="role-pill" :class="roleBadgeClass">
            {{ userRole }}
          </span>
          <button type="button" @click="handleLogout" class="nav-btn-logout">
            Logout
          </button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()
const authTick = ref(0)

const refreshAuth = () => {
  authTick.value++
}

onMounted(() => {
  window.addEventListener('storage', refreshAuth)
})

onUnmounted(() => {
  window.removeEventListener('storage', refreshAuth)
})

watch(() => route.fullPath, refreshAuth)

const userRole = computed(() => {
  void authTick.value

  const rawUser = localStorage.getItem('user') || localStorage.getItem('jemari_user')
  if (rawUser) {
    try {
      const parsed = JSON.parse(rawUser)
      if (parsed?.role) {
        return String(parsed.role).replace(/^ROLE_/i, '').toUpperCase()
      }
    } catch (_) {}
  }

  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')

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
})

const roleBadgeClass = computed(() => {
  if (userRole.value === 'FREELANCER') return 'role-freelancer'
  if (userRole.value === 'UMKM') return 'role-umkm'
  if (userRole.value === 'ADMIN') return 'role-admin'
  return ''
})

const handleLogout = () => {
  localStorage.removeItem('jemari_token')
  localStorage.removeItem('token')
  localStorage.removeItem('accessToken')
  localStorage.removeItem('jemari_user')
  localStorage.removeItem('user')
  refreshAuth()
  router.push('/login')
}

const handleScroll = (id) => {
  if (route.path === '/') {
    const el = document.getElementById(id)
    if (el) el.scrollIntoView({ behavior: 'smooth' })
  } else {
    router.push({ path: '/', hash: `#${id}` })
  }
}
</script>

<style scoped>
.navbar {
  background-color: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid #E2E8F0;
  position: sticky;
  top: 0;
  z-index: 50;
  box-shadow: 0 2px 10px rgba(6, 95, 70, 0.05);
}

.nav-container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.brand-section {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  text-decoration: none;
  transition: transform 0.2s ease;
}

.brand-logo:hover {
  transform: translateY(-1px);
}

.brand-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: linear-gradient(135deg, #065f46 0%, #0d7a4e 100%);
  font-size: 15px;
  box-shadow: 0 2px 6px rgba(13, 122, 78, 0.25);
}

.logo-text {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: -0.5px;
  color: #065f46;
}

.brand-tagline {
  font-size: 11.5px;
  color: #475569;
  border-left: 1px solid #E2E8F0;
  padding-left: 12px;
  display: none;
  white-space: nowrap;
}

@media (min-width: 1240px) {
  .brand-tagline {
    display: inline;
  }
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav-links::-webkit-scrollbar {
  display: none;
}

.nav-item {
  position: relative;
  text-decoration: none;
  font-size: 13.5px;
  font-weight: 500;
  color: #4b5563;
  padding: 8px 11px;
  border-radius: 8px;
  white-space: nowrap;
  transition: color 0.2s ease, background-color 0.2s ease, transform 0.15s ease;
  cursor: pointer;
}

.nav-item:hover {
  color: #0d7a4e;
  background-color: #ecfdf5;
}

.nav-item.active {
  color: #065f46;
  background-color: #d1fae5;
  font-weight: 700;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.nav-btn-create {
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
  background: linear-gradient(135deg, #0d7a4e 0%, #065f46 100%);
  color: #ffffff;
  padding: 8px 14px;
  border-radius: 8px;
  white-space: nowrap;
  box-shadow: 0 2px 6px rgba(13, 122, 78, 0.24);
  transition: transform 0.18s ease, box-shadow 0.18s ease, filter 0.18s ease;
}

.nav-btn-create:hover {
  transform: translateY(-1.5px);
  box-shadow: 0 5px 12px rgba(13, 122, 78, 0.34);
  filter: brightness(1.05);
}

.nav-btn-create:active {
  transform: translateY(0);
}

.nav-btn-login {
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  border: 1px solid #E2E8F0;
  background-color: #ffffff;
  padding: 7px 14px;
  border-radius: 8px;
  white-space: nowrap;
  transition: all 0.18s ease;
}

.nav-btn-login:hover {
  background-color: #f9fafb;
  border-color: #0d7a4e;
  color: #0d7a4e;
  transform: translateY(-1px);
}

.nav-btn-register {
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
  color: #065f46;
  border: 1px solid #6ee7b7;
  background-color: #ecfdf5;
  padding: 7px 14px;
  border-radius: 8px;
  white-space: nowrap;
  transition: all 0.18s ease;
}

.nav-btn-register:hover {
  background-color: #d1fae5;
  border-color: #10b981;
  transform: translateY(-1px);
}

.nav-btn-logout {
  font-size: 12.5px;
  font-weight: 600;
  color: #dc2626;
  border: 1px solid #fecaca;
  background-color: #fef2f2;
  padding: 7px 12px;
  border-radius: 8px;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.18s ease;
}

.nav-btn-logout:hover {
  background-color: #fee2e2;
  border-color: #f87171;
  transform: translateY(-1px);
  box-shadow: 0 3px 8px rgba(220, 38, 38, 0.14);
}

.role-pill {
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.02em;
  background-color: #f3f4f6;
  color: #334155;
  padding: 5px 11px;
  border-radius: 9999px;
  border: 1px solid #E2E8F0;
  white-space: nowrap;
}

.role-pill.role-freelancer {
  background-color: #eff6ff;
  color: #1d4ed8;
  border-color: #bfdbfe;
}

.role-pill.role-umkm {
  background-color: #ecfdf5;
  color: #047857;
  border-color: #6ee7b7;
}

.role-pill.role-admin {
  background-color: #fef3c7;
  color: #b45309;
  border-color: #fde68a;
}

@media (max-width: 768px) {
  .nav-links {
    display: none;
  }
}
</style>