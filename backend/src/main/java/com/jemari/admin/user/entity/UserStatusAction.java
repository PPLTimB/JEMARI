package com.jemari.admin.user.entity;

/**
 * Jenis aksi pengelolaan akun pengguna oleh Admin yang dicatat di {@code user_status_logs}.
 */
public enum UserStatusAction {
    CREATE,
    ACTIVATE,
    DEACTIVATE,
    DELETE
}
