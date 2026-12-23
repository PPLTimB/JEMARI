<script setup>
import { ref, computed, onMounted } from 'vue'
import walletService from '../../services/walletService'
import { formatRupiah } from '../../utils/rupiahPaket'

const activeTab = ref('transactions')
const loading = ref(true)
const errorMessage = ref('')
const feedbackMessage = ref('')

const summary = ref({
  walletId: null,
  freelancerProfileId: null,
  availableBalance: 0,
  totalEarned: 0,
  pendingEscrowAmount: 0,
  completedIncomeCount: 0,
  updatedAt: null,
})

const transactions = ref([])
const withdrawals = ref([])
const txTypeFilter = ref('SEMUA')
const wdStatusFilter = ref('SEMUA')

// Modal Detail Transaksi
const selectedTransaction = ref(null)
const loadingTxDetail = ref(false)

// Modal Form Ajukan / Ubah Penarikan
const showWithdrawalModal = ref(false)
const editingWithdrawalId = ref(null)
const submittingWithdrawal = ref(false)
const withdrawalFormError = ref('')
const withdrawalForm = ref({
  amount: '',
  methodName: 'BCA',
  accountNumber: '',
  accountHolder: '',
  note: '',
})

// Modal Konfirmasi Batalkan Penarikan
const withdrawalToCancel = ref(null)
const cancellingId = ref(null)
const cancelError = ref('')

const filteredTransactions = computed(() => {
  if (txTypeFilter.value === 'SEMUA') return transactions.value
  return transactions.value.filter((item) => item.type === txTypeFilter.value)
})

const filteredWithdrawals = computed(() => {
  if (wdStatusFilter.value === 'SEMUA') return withdrawals.value
  return withdrawals.value.filter((item) => item.status === wdStatusFilter.value)
})

function formatTxType(type) {
  const map = {
    PEMASUKAN_ESCROW: 'Pemasukan Escrow',
    PENARIKAN: 'Penarikan Saldo',
    PENYESUAIAN_PENARIKAN: 'Penyesuaian Penarikan',
    PENGEMBALIAN_PENARIKAN: 'Pengembalian Batal',
  }
  return map[type] || type || '-'
}

function formatWdStatus(status) {
  const map = {
    DIAJUKAN: 'Diajukan',
    DIPROSES: 'Diproses',
    SELESAI: 'Selesai',
    DIBATALKAN: 'Dibatalkan',
  }
  return map[status] || status || '-'
}

function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '-'
  return new Intl.DateTimeFormat('id-ID', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date)
}

async function loadAll() {
  loading.value = true
  errorMessage.value = ''

  const [sumRes, txRes, wdRes] = await Promise.allSettled([
    walletService.getMyWallet(),
    walletService.getMyTransactions(),
    walletService.getMyWithdrawals(),
  ])

  if (sumRes.status === 'fulfilled') {
    const data = sumRes.value.data?.data ?? sumRes.value.data
    if (data) summary.value = data
  } else {
    errorMessage.value =
      sumRes.reason?.response?.data?.message || 'Gagal memuat ringkasan dompet.'
  }

  if (txRes.status === 'fulfilled') {
    const data = txRes.value.data?.data ?? txRes.value.data
    transactions.value = Array.isArray(data) ? data : []
  } else {
    transactions.value = []
  }

  if (wdRes.status === 'fulfilled') {
    const data = wdRes.value.data?.data ?? wdRes.value.data
    withdrawals.value = Array.isArray(data) ? data : []
  } else {
    withdrawals.value = []
  }

  loading.value = false
}

async function openTransactionDetail(id) {
  loadingTxDetail.value = true
  errorMessage.value = ''
  try {
    const res = await walletService.getTransactionById(id)
    selectedTransaction.value = res.data?.data ?? res.data
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memuat detail transaksi.'
  } finally {
    loadingTxDetail.value = false
  }
}

function openCreateWithdrawal() {
  editingWithdrawalId.value = null
  withdrawalFormError.value = ''
  withdrawalForm.value = {
    amount: '',
    methodName: 'BCA',
    accountNumber: '',
    accountHolder: '',
    note: '',
  }
  showWithdrawalModal.value = true
}

function openEditWithdrawal(item) {
  editingWithdrawalId.value = item.id
  withdrawalFormError.value = ''
  withdrawalForm.value = {
    amount: item.amount,
    methodName: item.methodName || 'BCA',
    accountNumber: item.accountNumber || '',
    accountHolder: item.accountHolder || '',
    note: item.note || '',
  }
  showWithdrawalModal.value = true
}

function closeWithdrawalModal() {
  if (submittingWithdrawal.value) return
  showWithdrawalModal.value = false
  editingWithdrawalId.value = null
  withdrawalFormError.value = ''
}

async function submitWithdrawal() {
  withdrawalFormError.value = ''
  feedbackMessage.value = ''

  const numericAmount = Number(withdrawalForm.value.amount)
  if (!numericAmount || numericAmount < 10000) {
    withdrawalFormError.value = 'Minimal penarikan adalah Rp 10.000.'
    return
  }

  const payload = {
    amount: numericAmount,
    methodName: withdrawalForm.value.methodName.trim(),
    accountNumber: withdrawalForm.value.accountNumber.trim(),
    accountHolder: withdrawalForm.value.accountHolder.trim(),
    note: withdrawalForm.value.note.trim() || null,
  }

  submittingWithdrawal.value = true
  try {
    if (editingWithdrawalId.value) {
      await walletService.updateWithdrawal(editingWithdrawalId.value, payload)
      feedbackMessage.value = `Pengajuan penarikan #${editingWithdrawalId.value} berhasil diperbarui.`
    } else {
      await walletService.createWithdrawal(payload)
      feedbackMessage.value = `Pengajuan penarikan sebesar ${formatRupiah(numericAmount)} berhasil dibuat.`
    }
    showWithdrawalModal.value = false
    editingWithdrawalId.value = null
    activeTab.value = 'withdrawals'
    await loadAll()
  } catch (err) {
    withdrawalFormError.value =
      err.response?.data?.message || 'Gagal menyimpan pengajuan penarikan.'
  } finally {
    submittingWithdrawal.value = false
  }
}

function promptCancelWithdrawal(item) {
  withdrawalToCancel.value = item
  cancelError.value = ''
  feedbackMessage.value = ''
}

function closeCancelModal() {
  if (cancellingId.value !== null) return
  withdrawalToCancel.value = null
  cancelError.value = ''
}

async function confirmCancelWithdrawal() {
  if (!withdrawalToCancel.value) return
  const target = withdrawalToCancel.value
  cancellingId.value = target.id
  cancelError.value = ''

  try {
    await walletService.cancelWithdrawal(target.id)
    feedbackMessage.value = `Penarikan #${target.id} berhasil dibatalkan dan saldo ${formatRupiah(target.amount)} telah dikembalikan.`
    withdrawalToCancel.value = null
    await loadAll()
  } catch (err) {
    cancelError.value =
      err.response?.data?.message || 'Gagal membatalkan pengajuan penarikan.'
  } finally {
    cancellingId.value = null
  }
}

onMounted(() => {
  loadAll()
})
</script>

<template>
  <div class="wallet-page">
    <div class="page-container">
    <header class="page-header">
      <div>
        <h1 class="page-title">Dompet Virtual Freelancer</h1>
        <p class="page-subtitle">Pantau saldo tersedia, riwayat pemasukan escrow, dan penarikan simulasi</p>
      </div>
      <div class="header-actions">
        <button type="button" class="btn-secondary" :disabled="loading" @click="loadAll">
          Muat Ulang
        </button>
        <button
          type="button"
          class="btn-primary"
          :disabled="Number(summary.availableBalance || 0) < 10000"
          @click="openCreateWithdrawal"
        >
          + Ajukan Penarikan
        </button>
      </div>
    </header>

    <div v-if="feedbackMessage" class="alert-success">{{ feedbackMessage }}</div>
    <div v-if="errorMessage" class="alert-error">{{ errorMessage }}</div>

    <!-- Kartu Ringkasan Saldo -->
    <section class="summary-grid">
      <div class="summary-card summary-highlight">
        <span class="summary-label">Saldo Tersedia</span>
        <strong class="summary-value">{{ formatRupiah(summary.availableBalance) }}</strong>
      </div>
      <div class="summary-card">
        <span class="summary-label">Total Pendapatan</span>
        <strong class="summary-value">{{ formatRupiah(summary.totalEarned) }}</strong>
      </div>
      <div class="summary-card">
        <span class="summary-label">Menunggu Pelepasan Escrow</span>
        <strong class="summary-value">{{ formatRupiah(summary.pendingEscrowAmount) }}</strong>
      </div>
      <div class="summary-card">
        <span class="summary-label">Proyek Selesai Cair</span>
        <strong class="summary-value">{{ summary.completedIncomeCount }}</strong>
      </div>
    </section>

    <!-- Tab Utama -->
    <nav class="main-tabs">
      <button
        type="button"
        :class="['tab-btn', { active: activeTab === 'transactions' }]"
        @click="activeTab = 'transactions'"
      >
        Riwayat Mutasi
        <span class="tab-count">{{ transactions.length }}</span>
      </button>
      <button
        type="button"
        :class="['tab-btn', { active: activeTab === 'withdrawals' }]"
        @click="activeTab = 'withdrawals'"
      >
        Pengajuan Penarikan
        <span class="tab-count">{{ withdrawals.length }}</span>
      </button>
    </nav>

    <div v-if="loading" class="state-box">Memuat data dompet virtual...</div>

    <!-- TAB 1: RIWAYAT MUTASI -->
    <section v-else-if="activeTab === 'transactions'">
      <div class="filter-row">
        <select v-model="txTypeFilter" class="form-select">
          <option value="SEMUA">Semua Tipe Mutasi</option>
          <option value="PEMASUKAN_ESCROW">Pemasukan Escrow</option>
          <option value="PENARIKAN">Penarikan Saldo</option>
          <option value="PENYESUAIAN_PENARIKAN">Penyesuaian Penarikan</option>
          <option value="PENGEMBALIAN_PENARIKAN">Pengembalian Batal</option>
        </select>
      </div>

      <div v-if="filteredTransactions.length === 0" class="state-box">
        Belum ada riwayat mutasi dompet.
      </div>

      <div v-else class="item-list">
        <article v-for="tx in filteredTransactions" :key="tx.id" class="item-card">
          <div class="item-top">
            <div>
              <span class="item-id">Mutasi #{{ tx.id }} · {{ formatTxType(tx.type) }}</span>
              <h2 class="item-title">
                {{ tx.servicePackageTitle || tx.description }}
              </h2>
              <p v-if="tx.umkmBusinessName" class="item-sub">UMKM: {{ tx.umkmBusinessName }}</p>
            </div>
            <strong :class="['tx-amount', tx.direction === 'CREDIT' ? 'text-credit' : 'text-debit']">
              {{ tx.direction === 'CREDIT' ? '+' : '-' }}{{ formatRupiah(tx.amount) }}
            </strong>
          </div>

          <div class="item-meta">
            <div>
              <span class="meta-label">Saldo Sebelum</span>
              <span>{{ formatRupiah(tx.balanceBefore) }}</span>
            </div>
            <div>
              <span class="meta-label">Saldo Sesudah</span>
              <strong>{{ formatRupiah(tx.balanceAfter) }}</strong>
            </div>
            <div>
              <span class="meta-label">Waktu</span>
              <span>{{ formatDateTime(tx.createdAt) }}</span>
            </div>
          </div>

          <div class="card-actions">
            <button type="button" class="btn-secondary btn-sm" @click="openTransactionDetail(tx.id)">
              Detail
            </button>
          </div>
        </article>
      </div>
    </section>

    <!-- TAB 2: PENGAJUAN PENARIKAN -->
    <section v-else>
      <div class="filter-row">
        <select v-model="wdStatusFilter" class="form-select">
          <option value="SEMUA">Semua Status</option>
          <option value="DIAJUKAN">Diajukan</option>
          <option value="DIPROSES">Diproses</option>
          <option value="SELESAI">Selesai</option>
          <option value="DIBATALKAN">Dibatalkan</option>
        </select>
      </div>

      <div v-if="filteredWithdrawals.length === 0" class="state-box">
        Belum ada pengajuan penarikan saldo.
      </div>

      <div v-else class="item-list">
        <article v-for="wd in filteredWithdrawals" :key="wd.id" class="item-card">
          <div class="item-top">
            <div>
              <span class="item-id">Penarikan #{{ wd.id }}</span>
              <h2 class="item-title">{{ formatRupiah(wd.amount) }}</h2>
              <p class="item-sub">{{ wd.methodName }} · {{ wd.accountNumber }} ({{ wd.accountHolder }})</p>
            </div>
            <span :class="['status-badge', `status-${(wd.status || '').toLowerCase()}`]">
              {{ formatWdStatus(wd.status) }}
            </span>
          </div>

          <div class="item-meta">
            <div>
              <span class="meta-label">Tanggal Ajukan</span>
              <span>{{ formatDateTime(wd.createdAt) }}</span>
            </div>
            <div>
              <span class="meta-label">Catatan</span>
              <span>{{ wd.note || '-' }}</span>
            </div>
          </div>

          <div v-if="wd.status === 'DIAJUKAN'" class="card-actions">
            <button type="button" class="btn-secondary btn-sm" @click="openEditWithdrawal(wd)">
              Ubah
            </button>
            <button type="button" class="btn-danger btn-sm" @click="promptCancelWithdrawal(wd)">
              Batalkan
            </button>
          </div>
        </article>
      </div>
    </section>

    <!-- Modal Detail Transaksi -->
    <div
      v-if="selectedTransaction || loadingTxDetail"
      class="modal-backdrop"
      @click.self="selectedTransaction = null"
    >
      <div class="modal-card">
        <div class="modal-header">
          <h2>Detail Mutasi #{{ selectedTransaction?.id }}</h2>
          <button type="button" class="btn-close" @click="selectedTransaction = null">✕</button>
        </div>
        <div v-if="loadingTxDetail" class="modal-body">Memuat detail...</div>
        <div v-else-if="selectedTransaction" class="modal-body detail-grid">
          <p><strong>Tipe:</strong> {{ formatTxType(selectedTransaction.type) }}</p>
          <p><strong>Arah:</strong> {{ selectedTransaction.direction }}</p>
          <p><strong>Nominal:</strong> {{ formatRupiah(selectedTransaction.amount) }}</p>
          <p><strong>Saldo Sebelum:</strong> {{ formatRupiah(selectedTransaction.balanceBefore) }}</p>
          <p><strong>Saldo Sesudah:</strong> {{ formatRupiah(selectedTransaction.balanceAfter) }}</p>
          <p><strong>Paket / Proyek:</strong> {{ selectedTransaction.servicePackageTitle || '-' }}</p>
          <p><strong>UMKM:</strong> {{ selectedTransaction.umkmBusinessName || '-' }}</p>
          <p><strong>Keterangan:</strong> {{ selectedTransaction.description }}</p>
          <p><strong>Waktu:</strong> {{ formatDateTime(selectedTransaction.createdAt) }}</p>
          <div class="modal-actions">
            <button type="button" class="btn-secondary btn-sm" @click="selectedTransaction = null">
              Tutup
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Form Ajukan / Ubah Penarikan -->
    <div v-if="showWithdrawalModal" class="modal-backdrop" @click.self="closeWithdrawalModal">
      <div class="modal-card">
        <div class="modal-header">
          <h2>{{ editingWithdrawalId ? `Ubah Penarikan #${editingWithdrawalId}` : 'Ajukan Penarikan Saldo' }}</h2>
          <button type="button" class="btn-close" :disabled="submittingWithdrawal" @click="closeWithdrawalModal">
            ✕
          </button>
        </div>
        <form class="modal-body form-grid" @submit.prevent="submitWithdrawal">
          <div>
            <label class="form-label">Nominal Penarikan (Rp)</label>
            <input
              v-model="withdrawalForm.amount"
              type="number"
              min="10000"
              step="1000"
              class="form-input"
              placeholder="Minimal 10000"
              required
            />
          </div>
          <div>
            <label class="form-label">Bank / E-Wallet</label>
            <select v-model="withdrawalForm.methodName" class="form-input" required>
              <option value="BCA">BCA</option>
              <option value="BNI">BNI</option>
              <option value="BRI">BRI</option>
              <option value="Mandiri">Mandiri</option>
              <option value="DANA">DANA</option>
              <option value="GoPay">GoPay</option>
              <option value="OVO">OVO</option>
            </select>
          </div>
          <div>
            <label class="form-label">Nomor Rekening / E-Wallet</label>
            <input
              v-model="withdrawalForm.accountNumber"
              type="text"
              class="form-input"
              placeholder="Contoh: 1234567890"
              required
            />
          </div>
          <div>
            <label class="form-label">Nama Pemilik Rekening</label>
            <input
              v-model="withdrawalForm.accountHolder"
              type="text"
              class="form-input"
              placeholder="Sesuai buku tabungan / akun"
              required
            />
          </div>
          <div>
            <label class="form-label">Catatan (Opsional)</label>
            <textarea
              v-model="withdrawalForm.note"
              rows="2"
              class="form-input"
              placeholder="Tambahkan catatan jika perlu..."
            ></textarea>
          </div>

          <div v-if="withdrawalFormError" class="alert-error modal-alert">{{ withdrawalFormError }}</div>

          <div class="modal-actions">
            <button type="button" class="btn-secondary btn-sm" :disabled="submittingWithdrawal" @click="closeWithdrawalModal">
              Batal
            </button>
            <button type="submit" class="btn-primary btn-sm" :disabled="submittingWithdrawal">
              {{ submittingWithdrawal ? 'Menyimpan...' : editingWithdrawalId ? 'Simpan Perubahan' : 'Ajukan Sekarang' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal Konfirmasi Batalkan Penarikan -->
    <div v-if="withdrawalToCancel" class="modal-backdrop" @click.self="closeCancelModal">
      <div class="modal-card">
        <div class="modal-header">
          <h2>Konfirmasi Pembatalan Penarikan</h2>
          <button type="button" class="btn-close" :disabled="cancellingId !== null" @click="closeCancelModal">
            ✕
          </button>
        </div>
        <div class="modal-body">
          <p class="confirm-text">
            Batalkan pengajuan penarikan <strong>#{{ withdrawalToCancel.id }}</strong> sebesar
            <strong>{{ formatRupiah(withdrawalToCancel.amount) }}</strong>?
            Saldo akan langsung dikembalikan ke <strong>Saldo Tersedia</strong>.
          </p>
          <div v-if="cancelError" class="alert-error modal-alert">{{ cancelError }}</div>
          <div class="modal-actions">
            <button type="button" class="btn-secondary btn-sm" :disabled="cancellingId !== null" @click="closeCancelModal">
              Kembali
            </button>
            <button type="button" class="btn-danger-solid btn-sm" :disabled="cancellingId !== null" @click="confirmCancelWithdrawal">
              {{ cancellingId !== null ? 'Membatalkan...' : 'Ya, Batalkan' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
  </div>
</template>

<style scoped>
.wallet-page {
  min-height: 100vh;
  background-color: #F8FAFC;
}

.page-container {
  max-width: 960px;
  margin: 0 auto;
  padding: 28px 16px 48px;
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  color: #0F172A;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  color: #0F172A;
}

.page-subtitle {
  margin: 4px 0 0;
  font-size: 14px;
  color: #475569;
}

.alert-success {
  padding: 12px 16px;
  margin-bottom: 16px;
  background-color: #ECFDF5;
  border: 1px solid #A7F3D0;
  color: #047857;
  border-radius: 8px;
  font-size: 14px;
}

.alert-error {
  padding: 12px 16px;
  margin-bottom: 16px;
  background-color: #FEF2F2;
  border: 1px solid #FECACA;
  color: #B91C1C;
  border-radius: 8px;
  font-size: 14px;
}

.modal-alert {
  margin: 0;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.summary-card {
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.summary-highlight {
  background: #ECFDF5;
  border-color: #A7F3D0;
}

.summary-label {
  font-size: 12px;
  color: #475569;
  font-weight: 600;
}

.summary-value {
  font-size: 20px;
  font-weight: 800;
  color: #0F172A;
}

.summary-highlight .summary-value {
  color: #047857;
}

.main-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.tab-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 16px;
  border-radius: 9999px;
  border: 1px solid #E2E8F0;
  background: #FFFFFF;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.tab-btn.active {
  background: #047857;
  border-color: #047857;
  color: #FFFFFF;
}

.tab-count {
  padding: 1px 7px;
  border-radius: 9999px;
  background: #F1F5F9;
  color: #334155;
  font-size: 11px;
  font-weight: 700;
}

.tab-btn.active .tab-count {
  background: rgba(255, 255, 255, 0.25);
  color: #ffffff;
}

.filter-row {
  margin-bottom: 14px;
}

.form-select {
  padding: 8px 12px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  background: #ffffff;
  font-size: 13px;
}

.state-box {
  padding: 40px 24px;
  text-align: center;
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  color: #475569;
}

.item-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.item-card {
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 18px 20px;
}

.item-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.item-id {
  font-size: 12px;
  font-weight: 700;
  color: #047857;
}

.item-title {
  margin: 4px 0 0;
  font-size: 17px;
  font-weight: 700;
  color: #0F172A;
}

.item-sub {
  margin: 4px 0 0;
  font-size: 13px;
  color: #475569;
}

.tx-amount {
  font-size: 17px;
  font-weight: 800;
  white-space: nowrap;
}

.text-credit {
  color: #047857;
}

.text-debit {
  color: #B91C1C;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.status-diajukan {
  background: #FFFBEB;
  color: #B45309;
}

.status-diproses {
  background: #EFF6FF;
  color: #1D4ED8;
}

.status-selesai {
  background: #ECFDF5;
  color: #047857;
}

.status-dibatalkan {
  background: #FEF2F2;
  color: #B91C1C;
}

.item-meta {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  padding: 12px 0;
  border-top: 1px solid #f3f4f6;
  border-bottom: 1px solid #f3f4f6;
  font-size: 14px;
}

.meta-label {
  display: block;
  font-size: 12px;
  color: #475569;
  margin-bottom: 2px;
}

.card-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 12px;
}

.btn-primary {
  padding: 10px 16px;
  background-color: #047857;
  color: #FFFFFF;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-primary:hover:not(:disabled) {
  background-color: #065F46;
}

.btn-secondary {
  padding: 10px 16px;
  background-color: #FFFFFF;
  color: #334155;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-secondary:hover:not(:disabled) {
  background-color: #F8FAFC;
}

.btn-danger {
  padding: 10px 16px;
  background-color: #FEF2F2;
  color: #B91C1C;
  border: 1px solid #FECACA;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-danger:hover:not(:disabled) {
  background-color: #FEE2E2;
}

.btn-danger-solid {
  padding: 10px 16px;
  background-color: #B91C1C;
  color: #FFFFFF;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.btn-sm {
  padding: 7px 12px;
  font-size: 13px;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 50;
}

.modal-card {
  width: 100%;
  max-width: 480px;
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #E2E8F0;
}

.modal-header h2 {
  margin: 0;
  font-size: 18px;
}

.btn-close {
  background: transparent;
  border: none;
  font-size: 18px;
  cursor: pointer;
}

.modal-body {
  padding: 20px;
}

.form-grid {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 4px;
}

.form-input {
  width: 100%;
  padding: 9px 11px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 14px;
  box-sizing: border-box;
  font-family: inherit;
}

.detail-grid p {
  margin: 0 0 10px;
  font-size: 14px;
}

.confirm-text {
  margin: 0 0 14px;
  font-size: 14px;
  line-height: 1.5;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 12px;
}
</style>
