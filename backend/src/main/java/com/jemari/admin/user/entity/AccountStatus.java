package com.jemari.admin.user.entity;

/**
 * Representasi status aktif/nonaktif akun pengguna untuk filter dan respons API Admin.
 */
public enum AccountStatus {
    ACTIVE,
    INACTIVE;

    public static AccountStatus fromActiveFlag(boolean active) {
        return active ? ACTIVE : INACTIVE;
    }
}
