package com.jemari.application;

import com.jemari.umkm.UmkmProfile;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "shortlists",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_shortlists_application",
            columnNames = {"application_id"}
        )
    }
)
public class Shortlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "umkm_profile_id", nullable = false)
    private UmkmProfile umkmProfile;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public Shortlist() {
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public UmkmProfile getUmkmProfile() {
        return umkmProfile;
    }

    public void setUmkmProfile(UmkmProfile umkmProfile) {
        this.umkmProfile = umkmProfile;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
