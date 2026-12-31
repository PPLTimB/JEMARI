
<script setup>
import { ref, computed, onMounted } from 'vue'
import servicePackageService from '../services/servicePackageService'
import revisionTermService from '../services/revisionTermService'

// Data
const servicePackages = ref([])
const daftarKetentuan = ref([])

// Form
const servicePackageId = ref('')
const kuotaRevisi = ref(3)
const batasHari = ref(7)

// Status
const pesan = ref('')
const pesanTipe = ref('success')
const sedangMemuat = ref(false)
const sedangSimpan = ref(false)
const idSedangHapus = ref(null)

const sedangEdit = ref(false)
const idEdit = ref(null)

// Saat tambah, hanya tampilkan paket yang belum memiliki ketentuan.
// Saat edit, tampilkan paket yang sedang diedit saja.
const paketTersedia = computed(() => {
  if (sedangEdit.value) {
    return servicePackages.value.filter(
      (paket) => Number(paket.id) === Number(servicePackageId.value)
    )
  }

  return servicePackages.value.filter(
    (paket) =>
      !daftarKetentuan.value.some(
        (item) => Number(item.servicePackageId) === Number(paket.id)
      )
  )
})

// Ambil nama paket berdasarkan ID
function getNamaPaket(id) {
  const paket = servicePackages.value.find(
    (item) => Number(item.id) === Number(id)
  )

  return paket ? paket.title : `Paket #${id}`
}

// Ambil data paket dan ketentuan dari backend
async function ambilData() {
  const [paketResponse, ketentuanResponse] = await Promise.all([
    servicePackageService.getMyPackages(),
    revisionTermService.getMyTerms(),
  ])

  servicePackages.value = Array.isArray(paketResponse.data)
    ? paketResponse.data
    : []

  daftarKetentuan.value = Array.isArray(ketentuanResponse.data)
    ? ketentuanResponse.data
    : []
}

// Tampilkan pesan error
function ambilPesanError(error, pesanDefault) {
  const responseData = error?.response?.data

  if (typeof responseData === 'string') {
    return responseData
  }

  return responseData?.message ||
    responseData?.error ||
    pesanDefault
}

// Loading awal
async function muatData() {
  sedangMemuat.value = true
  pesan.value = ''

  try {
    await ambilData()
  } catch (error) {
    pesan.value = ambilPesanError(
      error,
      'Gagal mengambil data. Periksa koneksi dan login akun.'
    )
    pesanTipe.value = 'error'
  } finally {
    sedangMemuat.value = false
  }
}

// Simpan atau perbarui ketentuan
async function simpanKetentuan() {
  pesan.value = ''

  if (!servicePackageId.value) {
    pesan.value = 'Silakan pilih paket jasa terlebih dahulu.'
    pesanTipe.value = 'error'
    return
  }

  const quota = Number(kuotaRevisi.value)
  const deadline = Number(batasHari.value)

  if (
    kuotaRevisi.value === '' ||
    !Number.isInteger(quota) ||
    quota < 0
  ) {
    pesan.value = 'Kuota revisi harus berupa angka bulat minimal 0.'
    pesanTipe.value = 'error'
    return
  }

  if (
    batasHari.value === '' ||
    !Number.isInteger(deadline) ||
    deadline < 1
  ) {
    pesan.value = 'Batas waktu revisi harus berupa angka minimal 1 hari.'
    pesanTipe.value = 'error'
    return
  }

  const payload = {
    servicePackageId: Number(servicePackageId.value),
    revisionQuota: quota,
    revisionDeadlineDays: deadline,
  }

  sedangSimpan.value = true

  try {
    if (sedangEdit.value) {
      await revisionTermService.updateTerm(idEdit.value, payload)
    } else {
      await revisionTermService.createTerm(payload)
    }

    resetForm()

    try {
      await ambilData()
      pesan.value = sedangEdit.value
        ? 'Ketentuan berhasil diperbarui!'
        : 'Ketentuan berhasil ditambahkan!'

      // resetForm mengubah sedangEdit menjadi false,
      // jadi pesan sukses ditentukan dari alur simpan di atas.
    } catch {
      pesan.value =
        'Data berhasil disimpan, tetapi daftar gagal diperbarui. Silakan muat ulang halaman.'
    }

    pesanTipe.value = 'success'
  } catch (error) {
    pesan.value = ambilPesanError(
      error,
      'Gagal menyimpan ketentuan revisi.'
    )
    pesanTipe.value = 'error'
  } finally {
    sedangSimpan.value = false
  }
}

// Edit ketentuan
function editKetentuan(item) {
  servicePackageId.value = Number(item.servicePackageId)
  kuotaRevisi.value = Number(item.revisionQuota)
  batasHari.value = Number(item.revisionDeadlineDays)

  idEdit.value = item.id
  sedangEdit.value = true

  pesan.value = ''
}

// Hapus ketentuan
async function hapusKetentuan(id) {
  const konfirmasi = window.confirm(
    'Apakah kamu yakin ingin menghapus ketentuan revisi ini?'
  )

  if (!konfirmasi) return

  idSedangHapus.value = id
  pesan.value = ''

  try {
    await revisionTermService.deleteTerm(id)

    if (Number(idEdit.value) === Number(id)) {
      resetForm()
    }

    try {
      await ambilData()
      pesan.value = 'Ketentuan berhasil dihapus!'
    } catch {
      pesan.value =
        'Ketentuan berhasil dihapus, tetapi daftar gagal diperbarui. Silakan muat ulang halaman.'
    }

    pesanTipe.value = 'success'
  } catch (error) {
    pesan.value = ambilPesanError(
      error,
      'Gagal menghapus ketentuan revisi.'
    )
    pesanTipe.value = 'error'
  } finally {
    idSedangHapus.value = null
  }
}

// Reset form
function resetForm() {
  servicePackageId.value = ''
  kuotaRevisi.value = 3
  batasHari.value = 7

  sedangEdit.value = false
  idEdit.value = null
}

onMounted(muatData)
</script>

<template>
  <main class="container">
    <header>
      <p class="subtitle">JEMARI • FREELANCER</p>
      <h1>Ketentuan Revisi</h1>
      <p class="description">
        Atur jumlah revisi dan batas waktu revisi untuk paket freelancer.
      </p>
    </header>

    <section class="card">
      <h2>Pengaturan Revisi</h2>

      <p v-if="sedangMemuat" class="info">
        Sedang mengambil data...
      </p>

      <template v-else>
        <div class="form-group">
          <label for="namaPaket">Pilih Paket Jasa</label>

          <select
            id="namaPaket"
            v-model.number="servicePackageId"
            :disabled="sedangEdit || sedangSimpan"
          >
            <option value="" disabled>
              -- Pilih Paket --
            </option>

            <option
              v-for="paket in paketTersedia"
              :key="paket.id"
              :value="paket.id"
            >
              {{ paket.title }}
            </option>
          </select>

          <small v-if="sedangEdit">
            Paket tidak dapat diganti saat memperbarui ketentuan.
          </small>

          <small v-else-if="servicePackages.length === 0">
            Belum ada paket jasa aktif. Buat paket jasa terlebih dahulu.
          </small>

          <small v-else-if="paketTersedia.length === 0">
            Semua paket aktif sudah memiliki ketentuan revisi.
          </small>

          <small v-else>
            Pilih paket jasa yang ingin diatur ketentuan revisinya.
          </small>
        </div>

        <div class="form-group">
          <label for="kuota">Jumlah Kuota Revisi</label>

          <input
            id="kuota"
            v-model.number="kuotaRevisi"
            type="number"
            min="0"
            :disabled="sedangSimpan"
          />

          <small>Jumlah revisi yang diperbolehkan.</small>
        </div>

        <div class="form-group">
          <label for="batas">Batas Waktu Revisi (hari)</label>

          <input
            id="batas"
            v-model.number="batasHari"
            type="number"
            min="1"
            :disabled="sedangSimpan"
          />

          <small>Batas waktu untuk mengajukan revisi.</small>
        </div>

        <div class="button-group">
          <button
            type="button"
            @click="simpanKetentuan"
            :disabled="
              sedangSimpan ||
              !paketTersedia.length ||
              !servicePackageId
            "
          >
            {{
              sedangSimpan
                ? 'Menyimpan...'
                : sedangEdit
                  ? 'Perbarui Ketentuan'
                  : 'Simpan Ketentuan'
            }}
          </button>

          <button
            v-if="sedangEdit"
            type="button"
            class="cancel-button"
            @click="resetForm"
            :disabled="sedangSimpan"
          >
            Batal Edit
          </button>
        </div>
      </template>

      <p
        v-if="pesan"
        :class="pesanTipe === 'error' ? 'error' : 'success'"
      >
        {{ pesan }}
      </p>

      <div class="list-section">
        <h2>Daftar Ketentuan Revisi</h2>

        <p v-if="sedangMemuat" class="info">
          Memuat daftar ketentuan...
        </p>

        <div v-else class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Nama Paket</th>
                <th>Kuota Revisi</th>
                <th>Batas Hari</th>
                <th>Aksi</th>
              </tr>
            </thead>

            <tbody>
              <tr
                v-for="item in daftarKetentuan"
                :key="item.id"
              >
                <td>{{ getNamaPaket(item.servicePackageId) }}</td>
                <td>{{ item.revisionQuota }} kali</td>
                <td>{{ item.revisionDeadlineDays }} hari</td>

                <td>
                  <div class="action-buttons">
                    <button
                      type="button"
                      @click="editKetentuan(item)"
                      :disabled="sedangSimpan || idSedangHapus !== null"
                    >
                      Edit
                    </button>

                    <button
                      type="button"
                      class="delete-button"
                      @click="hapusKetentuan(item.id)"
                      :disabled="idSedangHapus !== null || sedangSimpan"
                    >
                      {{
                        idSedangHapus === item.id
                          ? 'Menghapus...'
                          : 'Hapus'
                      }}
                    </button>
                  </div>
                </td>
              </tr>

              <tr v-if="daftarKetentuan.length === 0">
                <td colspan="4" class="empty">
                  Belum ada ketentuan revisi.
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.container {
  max-width: 720px;
  margin: 60px auto;
  padding: 24px;
  font-family: Arial, sans-serif;
  color: #0F172A;
}

.subtitle {
  color: #047857;
  font-weight: bold;
  font-size: 13px;
  letter-spacing: 1px;
}

h1 {
  margin-bottom: 8px;
}

.description {
  color: #475569;
  margin-bottom: 32px;
}

.card {
  padding: 28px;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  background: white;
}

h2 {
  margin-top: 0;
  margin-bottom: 24px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 24px;
}

label {
  font-weight: bold;
}

input,
select {
  padding: 12px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 16px;
  background: white;
}

input:disabled,
select:disabled {
  background: #F1F5F9;
  cursor: not-allowed;
}

small {
  color: #475569;
}

button {
  padding: 12px 20px;
  background: #047857;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}

button:hover {
  background: #065F46;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.success {
  color: #15803d;
  margin-top: 20px;
}

.error {
  color: #dc2626;
  margin-top: 20px;
}

.info {
  color: #475569;
  margin: 16px 0;
}

.button-group {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.cancel-button {
  background: #475569;
}

.list-section {
  margin-top: 36px;
}

.list-section h2 {
  margin-bottom: 20px;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 16px;
}

th,
td {
  padding: 12px;
  border-bottom: 1px solid #E2E8F0;
  text-align: left;
}

th {
  background: #f9fafb;
}

.action-buttons {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.delete-button {
  background: #dc2626;
}

.delete-button:hover {
  background: #b91c1c;
}

.empty {
  text-align: center;
  color: #64748B;
  padding: 24px;
}

@media (max-width: 600px) {
  .container {
    margin: 20px auto;
    padding: 16px;
  }

  .card {
    padding: 18px;
  }
}
</style>
