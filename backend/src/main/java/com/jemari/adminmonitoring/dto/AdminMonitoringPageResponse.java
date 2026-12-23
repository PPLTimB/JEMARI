package com.jemari.adminmonitoring.dto;

import java.util.List;

/**
 * Responsi halaman (paginasi) untuk item pemantauan admin (PBI-29 / JRI-42).
 * Tidak menggunakan Lombok — getter/setter ditulis eksplisit.
 *
 * @param <T> tipe item yang dihalamankan
 */
public class AdminMonitoringPageResponse<T> {

    private List<T> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    public AdminMonitoringPageResponse() {
    }

    public AdminMonitoringPageResponse(List<T> items, int page, int size,
                                       long totalElements, int totalPages) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public void setTotalElements(long totalElements) {
        this.totalElements = totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
