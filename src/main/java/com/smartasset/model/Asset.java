package com.smartasset.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "assets")
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(length = 100)
    private String brand;

    @Column(name = "model_number", length = 100)
    private String modelNumber;

    @Column(name = "serial_number", length = 120)
    private String serialNumber;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "purchase_price")
    private Double purchasePrice = 0.0;

    @Column(length = 150)
    private String vendor;

    @Column(name = "warranty_provider", length = 150)
    private String warrantyProvider;

    @Column(name = "warranty_duration_months", nullable = false)
    private Integer warrantyDurationMonths = 12;

    @Column(name = "warranty_expiry_date", nullable = false)
    private LocalDate warrantyExpiryDate;

    @Column(name = "warranty_terms", columnDefinition = "TEXT")
    private String warrantyTerms;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Asset() {}

    @Transient
    public long getRemainingWarrantyDays() {
        if (warrantyExpiryDate == null) return 0;
        return ChronoUnit.DAYS.between(LocalDate.now(), warrantyExpiryDate);
    }

    @Transient
    public String getWarrantyStatus() {
        long days = getRemainingWarrantyDays();
        if (days < 0) return "EXPIRED";
        if (days <= 30) return "EXPIRING_SOON";
        return "ACTIVE";
    }

    @Transient
    public int getWarrantyProgressPercent() {
        if (purchaseDate == null || warrantyExpiryDate == null) return 0;
        long totalDays = ChronoUnit.DAYS.between(purchaseDate, warrantyExpiryDate);
        if (totalDays <= 0) return 0;
        long remaining = getRemainingWarrantyDays();
        if (remaining <= 0) return 0;
        if (remaining >= totalDays) return 100;
        return (int) Math.round((remaining * 100.0) / totalDays);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModelNumber() { return modelNumber; }
    public void setModelNumber(String modelNumber) { this.modelNumber = modelNumber; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public Double getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(Double purchasePrice) { this.purchasePrice = purchasePrice; }

    public String getVendor() { return vendor; }
    public void setVendor(String vendor) { this.vendor = vendor; }

    public String getWarrantyProvider() { return warrantyProvider; }
    public void setWarrantyProvider(String warrantyProvider) { this.warrantyProvider = warrantyProvider; }

    public Integer getWarrantyDurationMonths() { return warrantyDurationMonths; }
    public void setWarrantyDurationMonths(Integer warrantyDurationMonths) { this.warrantyDurationMonths = warrantyDurationMonths; }

    public LocalDate getWarrantyExpiryDate() { return warrantyExpiryDate; }
    public void setWarrantyExpiryDate(LocalDate warrantyExpiryDate) { this.warrantyExpiryDate = warrantyExpiryDate; }

    public String getWarrantyTerms() { return warrantyTerms; }
    public void setWarrantyTerms(String warrantyTerms) { this.warrantyTerms = warrantyTerms; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

