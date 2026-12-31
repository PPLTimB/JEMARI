<script setup>
import { ref, reactive, computed, watch } from 'vue'
import {
  MAX_LENGTHS,
  ROLE_OPTIONS,
  BUSINESS_SCALE_OPTIONS,
} from './adminUserConstants'
import { validateCreateUserForm } from './adminUserValidation'

const props = defineProps({
  isOpen: {
    type: Boolean,
    default: false,
  },
  isSubmitting: {
    type: Boolean,
    default: false,
  },
  serverFieldErrors: {
    type: Object,
    default: () => ({}),
  },
  serverGeneralError: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['close', 'submit'])

function createInitialForm() {
  return {
    role: '',
    email: '',
    password: '',
    reason: '',
    // UMKM
    businessName: '',
    category: '',
    businessScale: '',
    description: '',
    phoneNumber: '',
    contactEmail: '',
    // FREELANCER
    fullName: '',
    bio: '',
    headline: '',
    city: '',
    province: '',
    avatarUrl: '',
  }
}

const form = reactive(createInitialForm())
const showPassword = ref(false)
const clientErrors = ref({})

const mergedErrors = computed(() => ({
  ...props.serverFieldErrors,
  ...clientErrors.value,
}))

watch(
  () => props.isOpen,
  (open) => {
    if (open) {
      Object.assign(form, createInitialForm())
      showPassword.value = false
      clientErrors.value = {}
    }
  }
)

function clearFieldError(field) {
  if (clientErrors.value[field]) {
    const next = { ...clientErrors.value }
    delete next[field]
    clientErrors.value = next
  }
}

function handleRoleChange() {
  clientErrors.value = {}
}

function handleSubmit() {
  const check = validateCreateUserForm(form)
  if (!check.valid) {
    clientErrors.value = check.errors
    return
  }
  clientErrors.value = {}
  emit('submit', check.payload)
}

function handleClose() {
  if (props.isSubmitting) return
  emit('close')
}
</script>

<template>
  <div v-if="isOpen" class="modal-backdrop" @click.self="handleClose">
    <div
      class="modal-dialog modal-wide"
      role="dialog"
      aria-modal="true"
      aria-labelledby="judul-tambah-pengguna"
    >
      <div class="modal-header">
        <h2 id="judul-tambah-pengguna" class="modal-title">Tambah Pengguna Baru</h2>
        <button
          type="button"
          class="btn-close-icon"
          aria-label="Tutup form"
          :disabled="isSubmitting"
          @click="handleClose"
        >
          &times;
        </button>
      </div>

      <form
        class="form-tambah-pengguna"
        data-testid="form-tambah-pengguna"
        novalidate
        @submit.prevent="handleSubmit"
      >
        <p v-if="serverGeneralError" class="alert-error" data-testid="alert-error" role="alert">
          {{ serverGeneralError }}
        </p>

        <!-- Peran -->
        <div class="form-group">
          <label for="select-peran" class="form-label">Peran Akun *</label>
          <select
            id="select-peran"
            v-model="form.role"
            class="form-control select-peran"
            :class="{ 'has-error': Boolean(mergedErrors.role) }"
            data-testid="select-peran"
            :disabled="isSubmitting"
            @change="handleRoleChange"
          >
            <option value="">-- Pilih Peran --</option>
            <option v-for="opt in ROLE_OPTIONS" :key="opt.value" :value="opt.value">
              {{ opt.label }}
            </option>
          </select>
          <p v-if="mergedErrors.role" class="field-error" data-testid="field-error-role" role="alert">
            {{ mergedErrors.role }}
          </p>
        </div>

        <!-- Kredensial Akun -->
        <div class="form-row">
          <div class="form-group">
            <label for="input-email" class="form-label">Email *</label>
            <input
              id="input-email"
              v-model="form.email"
              type="email"
              :maxlength="MAX_LENGTHS.email"
              class="form-control input-email"
              :class="{ 'has-error': Boolean(mergedErrors.email) }"
              data-testid="input-email"
              placeholder="nama@domain.com"
              autocomplete="off"
              :disabled="isSubmitting"
              @input="clearFieldError('email')"
            />
            <p v-if="mergedErrors.email" class="field-error" data-testid="field-error-email" role="alert">
              {{ mergedErrors.email }}
            </p>
          </div>

          <div class="form-group">
            <label for="input-password" class="form-label">Password Awal *</label>
            <div class="password-wrapper">
              <input
                id="input-password"
                v-model="form.password"
                :type="showPassword ? 'text' : 'password'"
                class="form-control input-password"
                :class="{ 'has-error': Boolean(mergedErrors.password) }"
                data-testid="input-password"
                placeholder="Minimal 8 karakter"
                autocomplete="new-password"
                :disabled="isSubmitting"
                @input="clearFieldError('password')"
              />
              <button
                type="button"
                class="btn-toggle-password"
                data-testid="btn-toggle-password"
                :disabled="isSubmitting"
                @click="showPassword = !showPassword"
              >
                {{ showPassword ? 'Sembunyikan' : 'Tampilkan' }}
              </button>
            </div>
            <p
              v-if="mergedErrors.password"
              class="field-error"
              data-testid="field-error-password"
              role="alert"
            >
              {{ mergedErrors.password }}
            </p>
          </div>
        </div>

        <!-- Field Kondisional UMKM -->
        <template v-if="form.role === 'UMKM'">
          <div class="section-divider">Profil Usaha UMKM</div>

          <div class="form-row">
            <div class="form-group">
              <label for="input-business-name" class="form-label">Nama Usaha *</label>
              <input
                id="input-business-name"
                v-model="form.businessName"
                type="text"
                :maxlength="MAX_LENGTHS.businessName"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.businessName) }"
                data-testid="input-business-name"
                placeholder="Masukkan nama usaha"
                :disabled="isSubmitting"
                @input="clearFieldError('businessName')"
              />
              <p
                v-if="mergedErrors.businessName"
                class="field-error"
                data-testid="field-error-businessName"
                role="alert"
              >
                {{ mergedErrors.businessName }}
              </p>
            </div>

            <div class="form-group">
              <label for="input-category" class="form-label">Kategori Usaha *</label>
              <input
                id="input-category"
                v-model="form.category"
                type="text"
                :maxlength="MAX_LENGTHS.category"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.category) }"
                data-testid="input-category"
                placeholder="Contoh: Kuliner, Fashion"
                :disabled="isSubmitting"
                @input="clearFieldError('category')"
              />
              <p
                v-if="mergedErrors.category"
                class="field-error"
                data-testid="field-error-category"
                role="alert"
              >
                {{ mergedErrors.category }}
              </p>
            </div>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label for="select-business-scale" class="form-label">Skala Usaha *</label>
              <select
                id="select-business-scale"
                v-model="form.businessScale"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.businessScale) }"
                data-testid="select-business-scale"
                :disabled="isSubmitting"
                @change="clearFieldError('businessScale')"
              >
                <option value="">-- Pilih Skala Usaha --</option>
                <option
                  v-for="opt in BUSINESS_SCALE_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
                >
                  {{ opt.label }}
                </option>
              </select>
              <p
                v-if="mergedErrors.businessScale"
                class="field-error"
                data-testid="field-error-businessScale"
                role="alert"
              >
                {{ mergedErrors.businessScale }}
              </p>
            </div>

            <div class="form-group">
              <label for="input-umkm-phone" class="form-label">Nomor Telepon</label>
              <input
                id="input-umkm-phone"
                v-model="form.phoneNumber"
                type="text"
                :maxlength="MAX_LENGTHS.phoneNumber"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.phoneNumber) }"
                data-testid="input-phone-number"
                placeholder="Opsional, maks 20 karakter"
                :disabled="isSubmitting"
                @input="clearFieldError('phoneNumber')"
              />
              <p
                v-if="mergedErrors.phoneNumber"
                class="field-error"
                data-testid="field-error-phoneNumber"
                role="alert"
              >
                {{ mergedErrors.phoneNumber }}
              </p>
            </div>
          </div>

          <div class="form-group">
            <label for="input-contact-email" class="form-label">Email Kontak</label>
            <input
              id="input-contact-email"
              v-model="form.contactEmail"
              type="email"
              :maxlength="MAX_LENGTHS.contactEmail"
              class="form-control"
              :class="{ 'has-error': Boolean(mergedErrors.contactEmail) }"
              data-testid="input-contact-email"
              placeholder="Opsional"
              :disabled="isSubmitting"
              @input="clearFieldError('contactEmail')"
            />
            <p
              v-if="mergedErrors.contactEmail"
              class="field-error"
              data-testid="field-error-contactEmail"
              role="alert"
            >
              {{ mergedErrors.contactEmail }}
            </p>
          </div>

          <div class="form-group">
            <label for="input-description" class="form-label">Deskripsi Usaha</label>
            <textarea
              id="input-description"
              v-model="form.description"
              rows="2"
              class="form-control"
              data-testid="input-description"
              placeholder="Opsional"
              :disabled="isSubmitting"
            />
          </div>
        </template>

        <!-- Field Kondisional FREELANCER -->
        <template v-else-if="form.role === 'FREELANCER'">
          <div class="section-divider">Profil Freelancer</div>

          <div class="form-row">
            <div class="form-group">
              <label for="input-full-name" class="form-label">Nama Lengkap *</label>
              <input
                id="input-full-name"
                v-model="form.fullName"
                type="text"
                :maxlength="MAX_LENGTHS.fullName"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.fullName) }"
                data-testid="input-full-name"
                placeholder="Masukkan nama lengkap"
                :disabled="isSubmitting"
                @input="clearFieldError('fullName')"
              />
              <p
                v-if="mergedErrors.fullName"
                class="field-error"
                data-testid="field-error-fullName"
                role="alert"
              >
                {{ mergedErrors.fullName }}
              </p>
            </div>

            <div class="form-group">
              <label for="input-fl-phone" class="form-label">Nomor Telepon *</label>
              <input
                id="input-fl-phone"
                v-model="form.phoneNumber"
                type="text"
                :maxlength="MAX_LENGTHS.phoneNumber"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.phoneNumber) }"
                data-testid="input-phone-number"
                placeholder="Wajib, maks 20 karakter"
                :disabled="isSubmitting"
                @input="clearFieldError('phoneNumber')"
              />
              <p
                v-if="mergedErrors.phoneNumber"
                class="field-error"
                data-testid="field-error-phoneNumber"
                role="alert"
              >
                {{ mergedErrors.phoneNumber }}
              </p>
            </div>
          </div>

          <div class="form-group">
            <label for="input-headline" class="form-label">Headline</label>
            <input
              id="input-headline"
              v-model="form.headline"
              type="text"
              :maxlength="MAX_LENGTHS.headline"
              class="form-control"
              :class="{ 'has-error': Boolean(mergedErrors.headline) }"
              data-testid="input-headline"
              placeholder="Opsional, maks 150 karakter"
              :disabled="isSubmitting"
              @input="clearFieldError('headline')"
            />
            <p
              v-if="mergedErrors.headline"
              class="field-error"
              data-testid="field-error-headline"
              role="alert"
            >
              {{ mergedErrors.headline }}
            </p>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label for="input-city" class="form-label">Kota</label>
              <input
                id="input-city"
                v-model="form.city"
                type="text"
                :maxlength="MAX_LENGTHS.city"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.city) }"
                data-testid="input-city"
                placeholder="Opsional"
                :disabled="isSubmitting"
                @input="clearFieldError('city')"
              />
              <p
                v-if="mergedErrors.city"
                class="field-error"
                data-testid="field-error-city"
                role="alert"
              >
                {{ mergedErrors.city }}
              </p>
            </div>

            <div class="form-group">
              <label for="input-province" class="form-label">Provinsi</label>
              <input
                id="input-province"
                v-model="form.province"
                type="text"
                :maxlength="MAX_LENGTHS.province"
                class="form-control"
                :class="{ 'has-error': Boolean(mergedErrors.province) }"
                data-testid="input-province"
                placeholder="Opsional"
                :disabled="isSubmitting"
                @input="clearFieldError('province')"
              />
              <p
                v-if="mergedErrors.province"
                class="field-error"
                data-testid="field-error-province"
                role="alert"
              >
                {{ mergedErrors.province }}
              </p>
            </div>
          </div>

          <div class="form-group">
            <label for="input-avatar-url" class="form-label">URL Avatar</label>
            <input
              id="input-avatar-url"
              v-model="form.avatarUrl"
              type="text"
              :maxlength="MAX_LENGTHS.avatarUrl"
              class="form-control"
              :class="{ 'has-error': Boolean(mergedErrors.avatarUrl) }"
              data-testid="input-avatar-url"
              placeholder="Opsional (URL http/https)"
              :disabled="isSubmitting"
              @input="clearFieldError('avatarUrl')"
            />
            <p
              v-if="mergedErrors.avatarUrl"
              class="field-error"
              data-testid="field-error-avatarUrl"
              role="alert"
            >
              {{ mergedErrors.avatarUrl }}
            </p>
          </div>

          <div class="form-group">
            <label for="input-bio" class="form-label">Bio</label>
            <textarea
              id="input-bio"
              v-model="form.bio"
              rows="3"
              :maxlength="MAX_LENGTHS.bio"
              class="form-control"
              :class="{ 'has-error': Boolean(mergedErrors.bio) }"
              data-testid="input-bio"
              placeholder="Opsional, maks 2000 karakter"
              :disabled="isSubmitting"
              @input="clearFieldError('bio')"
            />
            <p v-if="mergedErrors.bio" class="field-error" data-testid="field-error-bio" role="alert">
              {{ mergedErrors.bio }}
            </p>
          </div>
        </template>

        <p v-else class="role-hint">
          Pilih peran terlebih dahulu untuk menampilkan kolom profil yang sesuai.
        </p>

        <!-- Alasan opsional -->
        <div class="form-group">
          <label for="input-create-reason" class="form-label">Catatan / Alasan (opsional)</label>
          <textarea
            id="input-create-reason"
            v-model="form.reason"
            rows="2"
            :maxlength="MAX_LENGTHS.reason"
            class="form-control"
            :class="{ 'has-error': Boolean(mergedErrors.reason) }"
            data-testid="input-create-reason"
            placeholder="Dicatat pada riwayat pembuatan akun..."
            :disabled="isSubmitting"
            @input="clearFieldError('reason')"
          />
          <div class="input-meta">
            <span
              v-if="mergedErrors.reason"
              class="field-error"
              data-testid="field-error-reason"
              role="alert"
            >
              {{ mergedErrors.reason }}
            </span>
            <span v-else class="field-hint">Opsional, maks {{ MAX_LENGTHS.reason }} karakter.</span>
            <span class="char-counter" data-testid="char-counter-form">
              {{ form.reason.length }} / {{ MAX_LENGTHS.reason }}
            </span>
          </div>
        </div>

        <div class="form-actions">
          <button
            type="button"
            class="btn-batal-form"
            data-testid="btn-batal-form"
            :disabled="isSubmitting"
            @click="handleClose"
          >
            Batal
          </button>
          <button
            type="submit"
            class="btn-simpan-pengguna"
            data-testid="btn-simpan-pengguna"
            :disabled="isSubmitting"
          >
            {{ isSubmitting ? 'Menyimpan...' : 'Simpan Pengguna' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.modal-backdrop {
  position: fixed;
  inset: 0;
  background-color: rgba(15, 23, 42, 0.58);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 1000;
  overflow-y: auto;
}

.modal-dialog {
  width: 100%;
  max-width: 640px;
  max-height: 92vh;
  overflow-y: auto;
  background-color: #ffffff;
  border-radius: 14px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.14);
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #e5e7eb;
}

.modal-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.btn-close-icon {
  background: transparent;
  border: none;
  font-size: 24px;
  line-height: 1;
  color: #6b7280;
  cursor: pointer;
  padding: 2px 6px;
}

.form-tambah-pengguna {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.section-divider {
  font-size: 13px;
  font-weight: 700;
  color: #1d4ed8;
  padding-top: 8px;
  border-top: 1px solid #e5e7eb;
}

.role-hint {
  margin: 0;
  padding: 10px 12px;
  border-radius: 8px;
  background-color: #f8fafc;
  border: 1px dashed #cbd5e1;
  color: #475569;
  font-size: 13px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.form-label {
  font-size: 13.5px;
  font-weight: 600;
  color: #374151;
}

.form-control {
  width: 100%;
  box-sizing: border-box;
  padding: 9px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  color: #0f172a;
  background-color: #ffffff;
}

.form-control:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.form-control.has-error {
  border-color: #dc2626;
}

.form-control:disabled {
  background-color: #f3f4f6;
  color: #6b7280;
}

.password-wrapper {
  display: flex;
  gap: 6px;
}

.btn-toggle-password {
  flex-shrink: 0;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid #d1d5db;
  background-color: #f9fafb;
  color: #374151;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}

.input-meta {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  font-size: 12px;
}

.field-hint,
.char-counter {
  color: #6b7280;
}

.field-error {
  margin: 0;
  color: #dc2626;
  font-size: 12.5px;
  font-weight: 600;
}

.alert-error {
  margin: 0;
  padding: 11px 13px;
  border-radius: 8px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  font-size: 13.5px;
  font-weight: 500;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 8px;
  border-top: 1px solid #e5e7eb;
}

.btn-batal-form,
.btn-simpan-pengguna {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-batal-form {
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
}

.btn-simpan-pengguna {
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-simpan-pengguna:hover:not(:disabled) {
  background-color: #1d4ed8;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

@media (min-width: 640px) {
  .form-row {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
