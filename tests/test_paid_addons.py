
import os
import uuid
import pytest

from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait, Select
from selenium.webdriver.support import expected_conditions as EC


BASE_URL = "http://localhost:5173"
EMAIL = os.getenv("JEMARI_EMAIL")
PASSWORD = os.getenv("JEMARI_PASSWORD")


@pytest.fixture
def driver():
    options = webdriver.ChromeOptions()
    options.add_argument("--start-maximized")

    browser = webdriver.Chrome(options=options)
    yield browser
    browser.quit()


def login(driver):
    assert EMAIL, "JEMARI_EMAIL belum diisi"
    assert PASSWORD, "JEMARI_PASSWORD belum diisi"

    wait = WebDriverWait(driver, 20)
    driver.get(f"{BASE_URL}/login")

    wait.until(EC.visibility_of_element_located((By.ID, "email"))).send_keys(EMAIL)
    driver.find_element(By.ID, "password").send_keys(PASSWORD)
    driver.find_element(By.CLASS_NAME, "btn-submit").click()

    wait.until(EC.url_contains("/freelancer/packages"))

    # Buka halaman Paid Add-ons
    driver.get(f"{BASE_URL}/freelancer/paid-addons")

    wait.until(
        EC.visibility_of_element_located(
            (By.XPATH, "//h1[contains(., 'Add-ons')]")
        )
    )


def open_add_form(driver):
    wait = WebDriverWait(driver, 20)

    wait.until(
        EC.element_to_be_clickable(
            (By.XPATH, "//button[contains(., 'Tambah Add-on')]")
        )
    ).click()

    wait.until(
        EC.visibility_of_element_located(
            (By.XPATH, "//h2[contains(., 'Tambah Add-on Baru')]")
        )
    )


def fill_addon_form(driver, name, price):
    wait = WebDriverWait(driver, 20)

    package_select = wait.until(
        EC.presence_of_element_located(
            (By.CSS_SELECTOR, ".modal select")
        )
    )

    wait.until(
        lambda d: len(Select(package_select).options) > 1
    )

    package_select = driver.find_element(
        By.CSS_SELECTOR, ".modal select"
    )
    Select(package_select).select_by_index(1)

    driver.find_element(
        By.CSS_SELECTOR, ".modal input[placeholder='Contoh: Revisi Tambahan']"
    ).send_keys(name)

    driver.find_element(
        By.CSS_SELECTOR, ".modal textarea"
    ).send_keys("Pengujian otomatis Selenium Paid Add-ons")

    price_input = driver.find_element(
        By.CSS_SELECTOR, ".modal input[type='number']"
    )
    price_input.clear()
    price_input.send_keys(str(price))


def create_addon(driver, name=None, price=100000):
    name = name or f"Test Addon {uuid.uuid4().hex[:6]}"

    open_add_form(driver)
    fill_addon_form(driver, name, price)

    driver.find_element(
        By.XPATH, "//button[normalize-space()='Simpan Add-on']"
    ).click()

    WebDriverWait(driver, 15).until(
        EC.visibility_of_element_located(
            (By.XPATH, f"//article[contains(@class,'addon-card')]//h3[normalize-space()='{name}']")
        )
    )

    return name


def find_card(driver, name):
    return driver.find_element(
        By.XPATH,
        f"//article[contains(@class,'addon-card')][.//h3[normalize-space()='{name}']]"
    )


# TC-01: Login dan membuka Paid Add-ons
def test_01_login_dan_buka_paid_addons(driver):
    login(driver)

    assert "/freelancer/paid-addons" in driver.current_url
    assert driver.find_element(
        By.XPATH, "//h1[contains(., 'Add-ons')]"
    ).is_displayed()


# TC-02: Menambahkan Paid Add-on
def test_02_tambah_paid_addon(driver):
    login(driver)

    name = create_addon(driver)

    assert find_card(driver, name).is_displayed()


# TC-03: Mencari Paid Add-on
def test_03_cari_paid_addon(driver):
    login(driver)

    name = create_addon(driver)

    search = driver.find_element(
        By.CSS_SELECTOR, "input[aria-label='Cari add-on']"
    )
    search.send_keys(name)

    assert find_card(driver, name).is_displayed()


# TC-04: Mengedit Paid Add-on
def test_04_edit_paid_addon(driver):
    login(driver)

    name = create_addon(driver)

    card = find_card(driver, name)
    card.find_element(By.CLASS_NAME, "edit-btn").click()

    wait = WebDriverWait(driver, 15)
    wait.until(
        EC.visibility_of_element_located(
            (By.XPATH, "//h2[contains(., 'Edit Add-on')]")
        )
    )

    name_input = driver.find_element(
        By.CSS_SELECTOR, ".modal input[placeholder='Contoh: Revisi Tambahan']"
    )
    name_input.clear()

    updated_name = f"Edited {name}"
    name_input.send_keys(updated_name)

    driver.find_element(
        By.XPATH, "//button[normalize-space()='Simpan Perubahan']"
    ).click()

    assert find_card(driver, updated_name).is_displayed()


# TC-05: Mengaktifkan dan menonaktifkan add-on
def test_05_toggle_status_addon(driver):
    login(driver)

    name = create_addon(driver)
    card = find_card(driver, name)

    status_button = card.find_element(By.CLASS_NAME, "status")
    assert "Aktif" in status_button.text

    status_button.click()

    card = find_card(driver, name)
    status_button = card.find_element(By.CLASS_NAME, "status")

    assert "Nonaktif" in status_button.text

    status_button.click()

    card = find_card(driver, name)
    assert "Aktif" in card.find_element(By.CLASS_NAME, "status").text


# TC-06: Menghapus Paid Add-on
def test_06_hapus_paid_addon(driver):
    login(driver)

    name = create_addon(driver)

    driver.execute_script(
        "window.confirm = () => true;"
    )

    card = find_card(driver, name)
    card.find_element(By.CLASS_NAME, "delete-btn").click()

    WebDriverWait(driver, 15).until(
        EC.invisibility_of_element_located(
            (By.XPATH, f"//article[contains(@class,'addon-card')]//h3[normalize-space()='{name}']")
        )
    )

    assert name not in driver.page_source


# TC-07: Validasi harga nol
def test_07_validasi_harga_nol(driver):
    login(driver)
    open_add_form(driver)

    fill_addon_form(driver, "Test Harga Nol", 0)

    price_input = driver.find_element(
        By.CSS_SELECTOR, ".modal input[type='number']"
    )

    # Browser harus menolak nilai yang tidak memenuhi min=1
    valid = driver.execute_script(
        "return arguments[0].checkValidity();", price_input
    )

    assert valid is False


# TC-08: Validasi harga negatif
def test_08_validasi_harga_negatif(driver):
    login(driver)
    open_add_form(driver)

    fill_addon_form(driver, "Test Harga Negatif", -1000)

    price_input = driver.find_element(
        By.CSS_SELECTOR, ".modal input[type='number']"
    )

    valid = driver.execute_script(
        "return arguments[0].checkValidity();", price_input
    )

    assert valid is False
