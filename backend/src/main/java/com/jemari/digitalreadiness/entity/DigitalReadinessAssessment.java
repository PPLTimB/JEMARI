
package com.jemari.digitalreadiness.entity;

import com.jemari.umkm.UmkmProfile;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "digital_readiness_assessments")
public class DigitalReadinessAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "umkm_profile_id", nullable = false, unique = true)
    private UmkmProfile umkmProfile;

    @Column(name = "total_score", precision = 5, scale = 2)
    private BigDecimal totalScore;

    @Column(name = "readiness_level", length = 30)
    private String readinessLevel;

    @Column(nullable = false, length = 20)
    private String status = "NOT_STARTED";

    @Column(name = "assessed_at")
    private LocalDateTime assessedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @OneToMany(
        mappedBy = "assessment",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<DigitalReadinessAnswer> answers = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public UmkmProfile getUmkmProfile() {
        return umkmProfile;
    }

    public void setUmkmProfile(UmkmProfile umkmProfile) {
        this.umkmProfile = umkmProfile;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore) {
        this.totalScore = totalScore;
    }

    public String getReadinessLevel() {
        return readinessLevel;
    }

    public void setReadinessLevel(String readinessLevel) {
        this.readinessLevel = readinessLevel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(LocalDateTime assessedAt) {
        this.assessedAt = assessedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<DigitalReadinessAnswer> getAnswers() {
        return answers;
    }

    public void addAnswer(DigitalReadinessAnswer answer) {
        answers.add(answer);
        answer.setAssessment(this);
    }

    public void clearAnswers() {
        answers.clear();
    }
}
