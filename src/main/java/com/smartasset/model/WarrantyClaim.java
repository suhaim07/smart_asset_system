package com.smartasset.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "warranty_claims")
public class WarrantyClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(name = "claim_number", nullable = false, length = 60)
    private String claimNumber;

    @Column(name = "claim_date", nullable = false)
    private LocalDate claimDate;

    @Column(name = "issue_description", nullable = false, columnDefinition = "TEXT")
    private String issueDescription;

    @Column(name = "service_center", length = 180)
    private String serviceCenter;

    @Column(nullable = false, length = 40)
    private String status = "SUBMITTED"; // SUBMITTED, IN_REVIEW, APPROVED, RESOLVED, REJECTED

    @Column(name = "estimated_coverage")
    private Double estimatedCoverage = 0.0;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public WarrantyClaim() {}

    @Transient
    public Long getAssetId() { return asset != null ? asset.getId() : null; }

    @Transient
    public String getAssetName() { return asset != null ? asset.getName() : null; }

    @Transient
    public String getAssetSerialNumber() { return asset != null ? asset.getSerialNumber() : null; }

    @Transient
    public LocalDate getAssetPurchaseDate() { return asset != null ? asset.getPurchaseDate() : null; }

    @Transient
    public LocalDate getAssetWarrantyExpiryDate() { return asset != null ? asset.getWarrantyExpiryDate() : null; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }

    public String getClaimNumber() { return claimNumber; }
    public void setClaimNumber(String claimNumber) { this.claimNumber = claimNumber; }

    public LocalDate getClaimDate() { return claimDate; }
    public void setClaimDate(LocalDate claimDate) { this.claimDate = claimDate; }

    public String getIssueDescription() { return issueDescription; }
    public void setIssueDescription(String issueDescription) { this.issueDescription = issueDescription; }

    public String getServiceCenter() { return serviceCenter; }
    public void setServiceCenter(String serviceCenter) { this.serviceCenter = serviceCenter; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getEstimatedCoverage() { return estimatedCoverage; }
    public void setEstimatedCoverage(Double estimatedCoverage) { this.estimatedCoverage = estimatedCoverage; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

