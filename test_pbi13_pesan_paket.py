import os
import json
import time
import urllib.request
import urllib.error
from urllib.parse import urlparse
import pytest
from selenium import webdriver
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.edge.options import Options as EdgeOptions
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# ==============================================================================
# KONFIGURASI LINGKUNGAN PENGUJIAN E2E JEMARI — PBI-13 (JRI-26)
# ==============================================================================
BASE_URL = os.getenv("JEMARI_BASE_URL", "http://localhost:5173").strip()
API_BASE_URL = os.getenv("JEMARI_API_URL", "http://localhost:8080").strip()
TUNGGU = int(os.getenv("JEMARI_WAIT", "10"))

# Rute Frontend PBI-13
ROUTE_BERANDA = "/"
ROUTE_LOGIN = "/login"
ROUTE_PESANAN_UMKM = "/umkm/pesanan"

# Kredensial Akun Pengujian
EMAIL_UMKM = os.getenv("JEMARI_UMKM_EMAIL", "umkm@jemari.id").strip()
PASS_UMKM = os.getenv("JEMARI_UMKM_PASS", "password").strip()

EMAIL_FREELANCER = os.getenv("JEMARI_FREELANCER_EMAIL", "arsya.freelancer@jemari.id").strip()
PASS_FREELANCER = os.getenv("JEMARI_FREELANCER_PASS", "password").strip()


# ==============================================================================
# HELPER & FIXTURE WEBDRIVER (AUTO-DETECT CHROME / BRAVE / EDGE)
# ==============================================================================
@pytest.fixture
def driver():
    chrome_opts = Options()
    if os.getenv("HEADLESS", "0") == "1":
        chrome_opts.add_argument("--headless=new")
    chrome_opts.add_argument("--window-size=1366,768")
    chrome_opts.add_argument("--no-sandbox")
    chrome_opts.add_argument("--disable-dev-shm-usage")
    chrome_opts.add_argument("--disable-gpu")

    kandidat_binary = [
        os.getenv("CHROME_BIN", ""),
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
        os.path.expandvars(r"%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"),
        r"C:\Program Files\BraveSoftware\Brave-Browser\Application\brave.exe",
        os.path.expandvars(r"%LOCALAPPDATA%\BraveSoftware\Brave-Browser\Application\brave.exe"),
    ]

    d = None
    for path_bin in kandidat_binary:
        if path_bin and os.path.isfile(path_bin):
            chrome_opts.binary_location = path_bin
            try:
                d = webdriver.Chrome(options=chrome_opts)
                break
            except Exception:
                d = None

    if d is None:
        edge_opts = EdgeOptions()
        if os.getenv("HEADLESS", "0") == "1":
            edge_opts.add_argument("--headless=new")
        edge_opts.add_argument("--window-size=1366,768")
        d = webdriver.Edge(options=edge_opts)

    try:
        yield d
    finally:
        d.quit()


def api_login(email: str, password: str) -> dict:
    """Melakukan login ke endpoint backend untuk memperoleh JWT token asli."""
    url = f"{API_BASE_URL}/api/auth/login"
    payload = json.dumps({"email": email.strip(), "password": password.strip()}).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=payload,
        headers={"Content-Type": "application/json", "Accept": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=TUNGGU) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            data = body.get("data", body)
            token = data.get("token") or data.get("accessToken")
            role = data.get("role", "")
            return {"token": token, "email": email.strip(), "role": role}
    except Exception as exc:
        pytest.fail(
            f"Gagal login API untuk '{email.strip()}' ke {url}. "
            f"Pastikan backend Spring Boot aktif dan akun terdaftar. Detail: {exc}"
        )


def ambil_paket_aktif_id() -> int:
    """Mengambil ID paket jasa aktif pertama dari backend (fallback ke 1)."""
    url = f"{API_BASE_URL}/api/service-packages"
    req = urllib.request.Request(url, headers={"Accept": "application/json"}, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=TUNGGU) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            items = body.get("data", body)
            if isinstance(items, list) and len(items) > 0:
                return int(items[0]["id"])
    except Exception:
        pass
    return 1


def suntik_sesi_login(driver, email: str, password: str, role_fallback: str):
    """Login ke backend lalu menyuntikkan token JWT asli & objek user ke localStorage."""
    sesi = api_login(email, password)
    token = sesi["token"]
    role = (sesi["role"] or role_fallback).replace("ROLE_", "").upper()
    user_obj = json.dumps({"email": email.strip(), "role": role})

    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    script = """
    localStorage.setItem('jemari_token', arguments[0]);
    localStorage.setItem('jemari_jwt_token', arguments[0]);
    localStorage.setItem('token', arguments[0]);
    localStorage.setItem('accessToken', arguments[0]);
    localStorage.setItem('jemari_user', arguments[1]);
    localStorage.setItem('user', arguments[1]);
    """
    driver.execute_script(script, token, user_obj)


def path_sekarang(driver) -> str:
    """Mengembalikan path URL saat ini tanpa domain."""
    return urlparse(driver.current_url).path


# ==============================================================================
# SUITE 1: HALAMAN DETAIL PAKET & KONTROL AKSES ROLE (TC-PBI13-01 s.d. TC-PBI13-04)
# ==============================================================================
def test_pbi13_tamu_tidak_bisa_akses_detail_paket_umkm(driver):
    """TC-PBI13-01: Pengunjung tamu ditolak oleh endpoint rincian paket UMKM (401/403) dan tombol pesan tidak aktif."""
    paket_id = ambil_paket_aktif_id()
    driver.get(f"{BASE_URL}/paket/{paket_id}")
    wait = WebDriverWait(driver, TUNGGU)

    # Tamu ditolak oleh SecurityConfig (/api/paket/** khusus UMKM) atau diarahkan ke login
    wait.until(
        lambda d: ROUTE_LOGIN in path_sekarang(d)
        or len(d.find_elements(By.CSS_SELECTOR, ".error-title")) > 0
        or len(d.find_elements(By.XPATH, "//button[contains(.,'Login sebagai UMKM')]")) > 0
    )
    tombol_pesan_aktif = driver.find_elements(By.XPATH, "//button[contains(.,'Pesan Paket Sekarang')]")
    assert len(tombol_pesan_aktif) == 0


def test_pbi13_freelancer_tidak_bisa_pesan_paket(driver):
    """TC-PBI13-02: Akun FREELANCER tidak mendapat tombol pesan aktif pada halaman detail paket."""
    paket_id = ambil_paket_aktif_id()
    suntik_sesi_login(driver, EMAIL_FREELANCER, PASS_FREELANCER, "FREELANCER")
    driver.get(f"{BASE_URL}/paket/{paket_id}")
    wait = WebDriverWait(driver, TUNGGU)

    wait.until(
        EC.visibility_of_element_located(
            (
                By.XPATH,
                "//button[contains(.,'Login sebagai UMKM untuk Memesan Paket')] | //*[contains(@class,'error-title')]",
            )
        )
    )
    tombol_pesan_aktif = driver.find_elements(By.XPATH, "//button[contains(.,'Pesan Paket Sekarang')]")
    assert len(tombol_pesan_aktif) == 0


def test_pbi13_freelancer_diblokir_dari_halaman_pesanan_umkm(driver):
    """TC-PBI13-03: Akun FREELANCER yang mengakses /umkm/pesanan langsung dialihkan oleh router guard."""
    suntik_sesi_login(driver, EMAIL_FREELANCER, PASS_FREELANCER, "FREELANCER")
    driver.get(f"{BASE_URL}{ROUTE_PESANAN_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    wait.until(lambda d: path_sekarang(d) != ROUTE_PESANAN_UMKM)
    assert path_sekarang(driver) == ROUTE_BERANDA


def test_pbi13_umkm_diblokir_dari_kelola_varian_freelancer(driver):
    """TC-PBI13-04: Akun UMKM tidak melihat tombol mode freelancer dan diblokir dari /freelancer/paket/:id/varian."""
    paket_id = ambil_paket_aktif_id()
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}/paket/{paket_id}")
    wait = WebDriverWait(driver, TUNGGU)

    wait.until(EC.visibility_of_element_located((By.XPATH, "//button[contains(.,'Pesan Paket Sekarang')]")))
    link_freelancer = driver.find_elements(By.XPATH, "//*[contains(.,'Mode Freelancer')]")
    assert len(link_freelancer) == 0

    driver.get(f"{BASE_URL}/freelancer/paket/{paket_id}/varian")
    wait.until(lambda d: "/varian" not in path_sekarang(d))
    assert path_sekarang(driver) == ROUTE_BERANDA


# ==============================================================================
# SUITE 2: ALUR UTAMA PEMESANAN PAKET OLEH UMKM (TC-PBI13-05 s.d. TC-PBI13-09)
# ==============================================================================
def test_pbi13_umkm_buat_pesanan_paket_sukses(driver):
    """TC-PBI13-05: UMKM membuka detail paket, mengisi catatan pada modal, dan membuat pesanan baru."""
    paket_id = ambil_paket_aktif_id()
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}/paket/{paket_id}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_pesan = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Pesan Paket Sekarang')]"))
    )
    btn_pesan.click()

    catatan_unik = f"Catatan E2E PBI-13 ({int(time.time())}): Desain kemasan ramah lingkungan."
    textarea_notes = wait.until(EC.visibility_of_element_located((By.ID, "order-notes")))
    textarea_notes.clear()
    textarea_notes.send_keys(catatan_unik)

    btn_konfirmasi = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Konfirmasi Pesanan')]"))
    )
    btn_konfirmasi.click()

    wait.until(lambda d: ROUTE_PESANAN_UMKM in path_sekarang(d))
    assert ROUTE_PESANAN_UMKM in path_sekarang(driver)

    elemen_catatan = wait.until(
        EC.visibility_of_element_located((By.XPATH, f"//*[contains(.,'{catatan_unik}')]"))
    )
    assert elemen_catatan.is_displayed()


def test_pbi13_umkm_lihat_detail_pesanan_modal(driver):
    """TC-PBI13-06: UMKM dapat membuka modal detail pesanan pada halaman /umkm/pesanan."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}{ROUTE_PESANAN_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_detail = wait.until(
        EC.element_to_be_clickable((By.XPATH, "(//button[normalize-space()='Detail'])[1]"))
    )
    btn_detail.click()

    modal_title = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//h2[contains(.,'Detail Pesanan #')]"))
    )
    assert modal_title.is_displayed()


def test_pbi13_umkm_ubah_catatan_pesanan(driver):
    """TC-PBI13-07: UMKM dapat memperbarui catatan pesanan aktif melalui tombol Ubah Catatan."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}{ROUTE_PESANAN_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_edit = wait.until(
        EC.element_to_be_clickable((By.XPATH, "(//button[contains(.,'Ubah Catatan')])[1]"))
    )
    btn_edit.click()

    catatan_revisi = f"Revisi E2E ({int(time.time())}): Tambah logo halal di pojok kanan."
    textarea_edit = wait.until(
        EC.visibility_of_element_located((By.CSS_SELECTOR, ".edit-notes-box textarea"))
    )
    textarea_edit.clear()
    textarea_edit.send_keys(catatan_revisi)

    btn_simpan = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Simpan Catatan')]"))
    )
    btn_simpan.click()

    alert_sukses = wait.until(EC.visibility_of_element_located((By.CSS_SELECTOR, ".alert-success")))
    assert "berhasil diperbarui" in alert_sukses.text.lower()
    assert catatan_revisi in driver.page_source


def test_pbi13_umkm_batalkan_pesanan_dan_kunci_aksi(driver):
    """TC-PBI13-08: UMKM membatalkan pesanan (konfirmasi dialog), status berubah Dibatalkan & tombol aksi terkunci."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}{ROUTE_PESANAN_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    tombol_batal_awal = wait.until(
        EC.presence_of_all_elements_located((By.XPATH, "//button[contains(.,'Batalkan Pesanan')]"))
    )
    jumlah_awal = len(tombol_batal_awal)

    tombol_batal_awal[0].click()

    alert = wait.until(EC.alert_is_present())
    alert.accept()

    alert_sukses = wait.until(EC.visibility_of_element_located((By.CSS_SELECTOR, ".alert-success")))
    assert "berhasil dibatalkan" in alert_sukses.text.lower()

    badge_batal = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(@class,'status-dibatalkan')]"))
    )
    assert badge_batal.is_displayed()

    tombol_batal_akhir = driver.find_elements(By.XPATH, "//button[contains(.,'Batalkan Pesanan')]")
    assert len(tombol_batal_akhir) == jumlah_awal - 1


def test_pbi13_navigasi_kembali_ke_katalog_tidak_blank(driver):
    """TC-PBI13-09: Tombol '← Kembali ke Katalog' mengarahkan ke /#katalog dan menampilkan bagian katalog."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}{ROUTE_PESANAN_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_kembali = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//a[contains(.,'Kembali ke Katalog')]"))
    )
    btn_kembali.click()

    katalog_heading = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'Jelajahi Kategori Jasa')]"))
    )
    assert katalog_heading.is_displayed()


# ==============================================================================
# SUITE 3: NEGATIVE & EDGE CASES (TC-PBI13-10 s.d. TC-PBI13-11)
# ==============================================================================
def test_pbi13_paket_tidak_ditemukan_404(driver):
    """TC-PBI13-10: Membuka ID paket yang tidak tersedia (/paket/999999) menampilkan pesan Paket Tidak Tersedia."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}/paket/999999")
    wait = WebDriverWait(driver, TUNGGU)

    error_title = wait.until(
        EC.visibility_of_element_located((By.CSS_SELECTOR, ".error-title"))
    )
    assert error_title.is_displayed()
    assert "tidak tersedia" in error_title.text.lower() or "gagal" in error_title.text.lower()


def test_pbi13_navbar_menu_pesanan_saya_tampil_untuk_umkm(driver):
    """TC-PBI13-11: Navbar menampilkan tautan 'Pesanan Saya' saat login sebagai UMKM dan mengarah ke /umkm/pesanan."""
    suntik_sesi_login(driver, EMAIL_UMKM, PASS_UMKM, "UMKM")
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    menu_pesanan = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//nav//a[contains(.,'Pesanan Saya')]"))
    )
    menu_pesanan.click()

    wait.until(lambda d: ROUTE_PESANAN_UMKM in path_sekarang(d))
    assert ROUTE_PESANAN_UMKM in path_sekarang(driver)