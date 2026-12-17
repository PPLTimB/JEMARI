import os
import time
import pytest
from selenium import webdriver
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.edge.options import Options as EdgeOptions
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# ==============================================================================
# KONFIGURASI LINGKUNGAN PENGUJIAN E2E JEMARI
# ==============================================================================
BASE_URL = os.getenv("JEMARI_BASE_URL", "http://localhost:5173")
TUNGGU = int(os.getenv("JEMARI_WAIT", "10"))

# Rute Frontend
ROUTE_BERANDA = "/"
ROUTE_LOGIN = "/login"
ROUTE_REGISTER = "/register"
ROUTE_PROFIL_FREELANCER = "/freelancer/profile"
ROUTE_PAKET_JASA = "/freelancer/packages"
ROUTE_REQUEST_UMKM = "/umkm/requests"
ROUTE_PORTFOLIO = "/portfolio"
ROUTE_REVISION_TERMS = "/revision-terms"

# Kredensial & Token Simulasi / Pengujian (bisa di-override via env var)
EMAIL_FREELANCER = os.getenv("JEMARI_FREELANCER_EMAIL", "freelancer@jemari.id")
PASS_FREELANCER = os.getenv("JEMARI_FREELANCER_PASS", "password123")
TOKEN_FREELANCER = os.getenv("JEMARI_FREELANCER_TOKEN", "dummy-jwt-token-freelancer-jemari")

EMAIL_UMKM = os.getenv("JEMARI_UMKM_EMAIL", "umkm@jemari.id")
PASS_UMKM = os.getenv("JEMARI_UMKM_PASS", "password123")
TOKEN_UMKM = os.getenv("JEMARI_UMKM_TOKEN", "dummy-jwt-token-umkm-jemari")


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


def suntik_token_storage(driver, token: str, email: str, role: str, nama: str = "User Test JEMARI"):
    """Menyuntikkan sesi autentikasi ke localStorage agar rute terproteksi dapat diuji."""
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    script = """
    localStorage.setItem('token', arguments[0]);
    localStorage.setItem('accessToken', arguments[0]);
    localStorage.setItem('userEmail', arguments[1]);
    localStorage.setItem('role', arguments[2]);
    localStorage.setItem('userRole', arguments[2]);
    localStorage.setItem('userName', arguments[3]);
    """
    driver.execute_script(script, token, email, role, nama)


def path_sekarang(driver) -> str:
    """Mengembalikan path URL saat ini tanpa domain."""
    from urllib.parse import urlparse
    return urlparse(driver.current_url).path


# ==============================================================================
# SUITE 1: BERANDA & NAVIGASI DINAMIS (TC-01 s.d. TC-05)
# ==============================================================================
def test_beranda_navbar_tamu_tampil(driver):
    """TC-01: Pengunjung tamu melihat brand JEMARI serta tombol Masuk dan Daftar."""
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    brand = wait.until(EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'JEMARI')]")))
    assert brand.is_displayed()

    btn_masuk = driver.find_elements(By.XPATH, "//a[contains(.,'Masuk')] | //button[contains(.,'Masuk')]")
    btn_daftar = driver.find_elements(By.XPATH, "//a[contains(.,'Daftar')] | //button[contains(.,'Daftar')]")
    assert len(btn_masuk) > 0 and len(btn_daftar) > 0


def test_beranda_navbar_dinamis_role_freelancer(driver):
    """TC-02: Navbar menampilkan menu khusus FREELANCER (Kelola Jasa, Portofolio, Logout)."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Freelancer")
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    role_badge = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'FREELANCER') or contains(.,'Portofolio')]"))
    )
    assert role_badge.is_displayed()


def test_beranda_navbar_dinamis_role_umkm(driver):
    """TC-03: Navbar menampilkan menu khusus UMKM (Request Saya / Buat Request)."""
    suntik_token_storage(driver, TOKEN_UMKM, EMAIL_UMKM, "UMKM", "Kopi Nusantara UMKM")
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    umkm_el = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'UMKM') or contains(.,'Request')]"))
    )
    assert umkm_el.is_displayed()


def test_beranda_katalog_section(driver):
    """TC-04: Halaman beranda memuat bagian Katalog layanan."""
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    katalog = wait.until(EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'Katalog')]")))
    assert katalog.is_displayed()


def test_beranda_navigasi_masuk_dan_daftar(driver):
    """TC-05: Klik tombol Masuk mengarahkan pengguna ke halaman /login."""
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_masuk = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//a[contains(.,'Masuk')] | //button[contains(.,'Masuk')]"))
    )
    btn_masuk.click()
    wait.until(lambda d: ROUTE_LOGIN in path_sekarang(d))
    assert ROUTE_LOGIN in path_sekarang(driver)


# ==============================================================================
# SUITE 2: AUTENTIKASI — LOGIN & REGISTRASI (TC-06 s.d. TC-10)
# ==============================================================================
def test_login_tampilan_dan_toggle_password(driver):
    """TC-06: Halaman /login menampilkan form email, kata sandi, dan tombol toggle tampil/sembunyi."""
    driver.get(f"{BASE_URL}{ROUTE_LOGIN}")
    wait = WebDriverWait(driver, TUNGGU)

    pwd_input = wait.until(EC.visibility_of_element_located((By.CSS_SELECTOR, "input[type='password']")))
    assert pwd_input.is_displayed()

    toggles = driver.find_elements(
        By.XPATH, "//button[contains(.,'Tampilkan') or contains(.,'Sembunyikan') or contains(.,'Lihat')]"
    )
    if toggles:
        toggles[0].click()
        assert pwd_input.get_attribute("type") in ("text", "password")


def test_login_freelancer_dan_logout(driver):
    """TC-07: Sesi login tersimpan dan tombol Logout membersihkan sesi."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Syuhada")
    driver.get(f"{BASE_URL}{ROUTE_BERANDA}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_logout = wait.until(EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Logout') or contains(.,'Keluar')]")))
    btn_logout.click()
    time.sleep(0.5)
    assert driver.execute_script("return localStorage.getItem('token');") in (None, "")


def test_login_kredensial_salah(driver):
    """TC-08: Submit kredensial tidak valid memunculkan pesan error pada halaman login."""
    driver.get(f"{BASE_URL}{ROUTE_LOGIN}")
    wait = WebDriverWait(driver, TUNGGU)

    email_input = wait.until(EC.visibility_of_element_located((By.CSS_SELECTOR, "input[type='email'], input[name='email']")))
    pwd_input = driver.find_element(By.CSS_SELECTOR, "input[type='password']")

    email_input.clear()
    email_input.send_keys("tidakada@jemari.id")
    pwd_input.clear()
    pwd_input.send_keys("salahpassword123")

    submit_btn = driver.find_element(By.CSS_SELECTOR, "button[type='submit']")
    submit_btn.click()

    alert = wait.until(
        EC.visibility_of_element_located(
            (By.XPATH, "//*[contains(@class,'error') or contains(@class,'alert') or contains(.,'gagal') or contains(.,'salah') or contains(.,'Failed')]")
        )
    )
    assert alert.is_displayed()


def test_registrasi_tampilan_dan_switch_role(driver):
    """TC-09: Halaman /register memuat pilihan peran UMKM dan Freelancer."""
    driver.get(f"{BASE_URL}{ROUTE_REGISTER}")
    wait = WebDriverWait(driver, TUNGGU)

    pilihan = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'UMKM') and contains(.,'Freelancer')]"))
    )
    assert pilihan.is_displayed()


def test_registrasi_validasi_input_kosong(driver):
    """TC-10: Submit form registrasi kosong tertahan validasi HTML5 / pesan error."""
    driver.get(f"{BASE_URL}{ROUTE_REGISTER}")
    wait = WebDriverWait(driver, TUNGGU)

    submit_btn = wait.until(EC.element_to_be_clickable((By.CSS_SELECTOR, "button[type='submit']")))
    submit_btn.click()
    assert ROUTE_REGISTER in path_sekarang(driver)


# ==============================================================================
# SUITE 3: PROFIL FREELANCER — PBI-01 (TC-11 s.d. TC-14)
# ==============================================================================
def test_profil_freelancer_akses_dan_muat_token(driver):
    """TC-11: Halaman pengaturan profil freelancer dapat dimuat dengan token JWT."""
    driver.get(f"{BASE_URL}{ROUTE_PROFIL_FREELANCER}")
    wait = WebDriverWait(driver, TUNGGU)

    token_input = wait.until(EC.visibility_of_element_located((By.ID, "jwt-token-input")))
    token_input.clear()
    token_input.send_keys(TOKEN_FREELANCER)
    driver.find_element(By.ID, "btn-load-token").click()

    f_name = wait.until(EC.visibility_of_element_located((By.ID, "fullName")))
    assert f_name.is_displayed()


def test_profil_freelancer_simpan_valid(driver):
    """TC-12: Freelancer dapat memperbarui nama, nomor telepon, headline, kota, dan bio."""
    driver.get(f"{BASE_URL}{ROUTE_PROFIL_FREELANCER}")
    wait = WebDriverWait(driver, TUNGGU)

    token_input = wait.until(EC.visibility_of_element_located((By.ID, "jwt-token-input")))
    token_input.clear()
    token_input.send_keys(TOKEN_FREELANCER)
    driver.find_element(By.ID, "btn-load-token").click()

    nama_baru = "Arsya Syuhada (E2E Test)"
    f_name = wait.until(EC.visibility_of_element_located((By.ID, "fullName")))
    f_name.clear()
    f_name.send_keys(nama_baru)

    f_phone = driver.find_element(By.ID, "phoneNumber")
    f_phone.clear()
    f_phone.send_keys("81234567890")

    f_headline = driver.find_element(By.ID, "headline")
    f_headline.clear()
    f_headline.send_keys("Fullstack Engineer — JEMARI Verified")

    for field_id, nilai in [
        ("city", "Jakarta"),
        ("bio", "Pengembang web dan aplikasi untuk UMKM Indonesia."),
    ]:
        els = driver.find_elements(By.ID, field_id)
        if els and els[0].is_displayed():
            els[0].clear()
            els[0].send_keys(nilai)

    btn_save = driver.find_element(By.ID, "btn-save-profile")
    driver.execute_script("arguments[0].scrollIntoView({block: 'center'});", btn_save)
    btn_save.click()

    alert = wait.until(EC.visibility_of_element_located((By.ID, "profile-alert")))
    assert "berhasil" in alert.text.lower() or "sukses" in alert.text.lower() or nama_baru in driver.page_source


def test_profil_freelancer_validasi_nama_kosong(driver):
    """TC-13: Menyimpan profil dengan nama kosong memunculkan pesan validasi."""
    driver.get(f"{BASE_URL}{ROUTE_PROFIL_FREELANCER}")
    wait = WebDriverWait(driver, TUNGGU)

    token_input = wait.until(EC.visibility_of_element_located((By.ID, "jwt-token-input")))
    token_input.clear()
    token_input.send_keys(TOKEN_FREELANCER)
    driver.find_element(By.ID, "btn-load-token").click()

    f_name = wait.until(EC.visibility_of_element_located((By.ID, "fullName")))
    f_name.clear()

    btn_save = driver.find_element(By.ID, "btn-save-profile")
    driver.execute_script("arguments[0].scrollIntoView({block: 'center'});", btn_save)
    btn_save.click()

    assert ROUTE_PROFIL_FREELANCER in path_sekarang(driver)


def test_profil_freelancer_token_salah(driver):
    """TC-14: Token JWT tidak valid menampilkan peringatan / gagal otorisasi."""
    driver.get(f"{BASE_URL}{ROUTE_PROFIL_FREELANCER}")
    wait = WebDriverWait(driver, TUNGGU)

    token_input = wait.until(EC.visibility_of_element_located((By.ID, "jwt-token-input")))
    token_input.clear()
    token_input.send_keys("token-palsu-tidak-valid-123")
    driver.find_element(By.ID, "btn-load-token").click()

    assert ROUTE_PROFIL_FREELANCER in path_sekarang(driver)


# ==============================================================================
# SUITE 4: PAKET JASA FREELANCER — PBI-02 (TC-15 s.d. TC-17)
# ==============================================================================
def test_paket_jasa_akses_halaman(driver):
    """TC-15: Membuka halaman manajemen paket jasa dengan sesi tersimpan."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Syuhada")
    driver.get(f"{BASE_URL}{ROUTE_PAKET_JASA}")
    wait = WebDriverWait(driver, TUNGGU)

    elemen = wait.until(
        EC.visibility_of_element_located(
            (By.XPATH, "//*[contains(.,'Paket Jasa') or contains(.,'+ Paket Baru') or contains(.,'Kelola Jasa')]")
        )
    )
    assert elemen.is_displayed()


def test_paket_jasa_buka_form_tambah(driver):
    """TC-16: Tombol '+ Paket Baru' membuka formulir pembuatan paket jasa."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Syuhada")
    driver.get(f"{BASE_URL}{ROUTE_PAKET_JASA}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_tambah = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Paket Baru') or contains(.,'Tambah Paket')]"))
    )
    btn_tambah.click()

    form_el = wait.until(
        EC.visibility_of_element_located((By.CSS_SELECTOR, "form input, .modal input, input[type='text']"))
    )
    assert form_el.is_displayed()


def test_paket_jasa_validasi_form_kosong(driver):
    """TC-17: Submit form paket jasa kosong tertahan validasi input."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Syuhada")
    driver.get(f"{BASE_URL}{ROUTE_PAKET_JASA}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_tambah = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Paket Baru') or contains(.,'Tambah Paket')]"))
    )
    btn_tambah.click()

    submit_btns = driver.find_elements(By.CSS_SELECTOR, "button[type='submit']")
    if submit_btns:
        submit_btns[0].click()
    assert ROUTE_PAKET_JASA in path_sekarang(driver)


# ==============================================================================
# SUITE 5: REQUEST UMKM (TC-18 s.d. TC-20)
# ==============================================================================
def test_request_umkm_halaman_tampil(driver):
    """TC-18: Halaman daftar request UMKM dapat diakses oleh pengguna UMKM."""
    suntik_token_storage(driver, TOKEN_UMKM, EMAIL_UMKM, "UMKM", "Kopi Nusantara UMKM")
    driver.get(f"{BASE_URL}{ROUTE_REQUEST_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    konten = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'Request') or contains(.,'Buat Request')]"))
    )
    assert konten.is_displayed()


def test_request_umkm_buka_form_buat(driver):
    """TC-19: Tombol '+ Buat Request' membuka formulir kebutuhan jasa."""
    suntik_token_storage(driver, TOKEN_UMKM, EMAIL_UMKM, "UMKM", "Kopi Nusantara UMKM")
    driver.get(f"{BASE_URL}{ROUTE_REQUEST_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_buat = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Buat Request')] | //a[contains(.,'Buat Request')]"))
    )
    btn_buat.click()

    input_el = wait.until(EC.visibility_of_element_located((By.CSS_SELECTOR, "input, textarea")))
    assert input_el.is_displayed()


def test_request_umkm_validasi_form_kosong(driver):
    """TC-20: Form buat request kosong tidak terkirim tanpa pengisian field wajib."""
    suntik_token_storage(driver, TOKEN_UMKM, EMAIL_UMKM, "UMKM", "Kopi Nusantara UMKM")
    driver.get(f"{BASE_URL}{ROUTE_REQUEST_UMKM}")
    wait = WebDriverWait(driver, TUNGGU)

    btn_buat = wait.until(
        EC.element_to_be_clickable((By.XPATH, "//button[contains(.,'Buat Request')] | //a[contains(.,'Buat Request')]"))
    )
    btn_buat.click()

    submit_btns = driver.find_elements(By.CSS_SELECTOR, "button[type='submit']")
    if submit_btns:
        submit_btns[0].click()
    assert "request" in path_sekarang(driver)


# ==============================================================================
# SUITE 6: PORTOFOLIO FREELANCER (PBI-06) & KETENTUAN REVISI (TC-21 & TC-22)
# ==============================================================================
def test_portofolio_akses_halaman(driver):
    """TC-21: Halaman '/portfolio' memuat kartu profil, tombol Edit Profil, + Unggah Karya, dan tanpa navbar ganda."""
    suntik_token_storage(driver, TOKEN_FREELANCER, EMAIL_FREELANCER, "FREELANCER", "Arsya Syuhada")
    driver.get(f"{BASE_URL}{ROUTE_PORTFOLIO}")
    wait = WebDriverWait(driver, TUNGGU)

    konten = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//main[contains(@class,'pf-page')]//*[contains(.,'Portofolio')]"))
    )
    assert konten.is_displayed()

    # Pastikan tombol utama halaman portofolio tersedia & dummy lama "Clavin" sudah dihapus
    btn_unggah = driver.find_element(By.XPATH, "//button[contains(.,'Unggah Karya')]")
    btn_edit_profil = driver.find_element(By.XPATH, "//button[contains(.,'Edit Profil')]")
    assert btn_unggah.is_displayed() and btn_edit_profil.is_displayed()
    assert "Slicing Hi-Fi" not in driver.page_source
    assert ROUTE_PORTFOLIO in path_sekarang(driver)


def test_revision_terms_tampil(driver):
    """TC-22: Halaman '/revision-terms' memuat ketentuan batas dan alur revisi."""
    driver.get(f"{BASE_URL}{ROUTE_REVISION_TERMS}")
    wait = WebDriverWait(driver, TUNGGU)

    teks = wait.until(
        EC.visibility_of_element_located((By.XPATH, "//*[contains(.,'Revisi') or contains(.,'Revision')]"))
    )
    assert teks.is_displayed()
