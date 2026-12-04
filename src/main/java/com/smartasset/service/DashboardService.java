package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.MaintenanceSchedule;
import com.smartasset.model.ServiceRecord;
import com.smartasset.model.WarrantyClaim;
import com.smartasset.repository.AssetRepository;
import com.smartasset.repository.MaintenanceScheduleRepository;
import com.smartasset.repository.ServiceRecordRepository;
import com.smartasset.repository.WarrantyClaimRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DashboardService {

    private final AssetRepository assetRepository;
    private final WarrantyClaimRepository claimRepository;
    private final ServiceRecordRepository serviceRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;

    public DashboardService(
            AssetRepository assetRepository,
            WarrantyClaimRepository claimRepository,
            ServiceRecordRepository serviceRepository,
            MaintenanceScheduleRepository maintenanceRepository) {
        this.assetRepository = assetRepository;
        this.claimRepository = claimRepository;
        this.serviceRepository = serviceRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    public Map<String, Object> getDashboardSummary(Long userId) {
        List<Asset> assets = assetRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<WarrantyClaim> claims = claimRepository.findByUser_IdOrderByClaimDateDesc(userId);
        List<ServiceRecord> services = serviceRepository.findByUser_IdOrderByServiceDateDesc(userId);
        List<MaintenanceSchedule> schedules = maintenanceRepository.findByUser_IdOrderByNextDueDateAsc(userId);

        long activeWarranties = assets.stream().filter(a -> "ACTIVE".equals(a.getWarrantyStatus())).count();
        long expiringSoonWarranties = assets.stream().filter(a -> "EXPIRING_SOON".equals(a.getWarrantyStatus())).count();
        long expiredWarranties = assets.stream().filter(a -> "EXPIRED".equals(a.getWarrantyStatus())).count();
        double totalAssetValue = assets.stream().mapToDouble(a -> a.getPurchasePrice() != null ? a.getPurchasePrice() : 0.0).sum();
        double totalServiceSpend = services.stream().mapToDouble(s -> s.getCost() != null ? s.getCost() : 0.0).sum();
        long openClaims = claims.stream().filter(c -> !"RESOLVED".equals(c.getStatus()) && !"REJECTED".equals(c.getStatus())).count();

        List<MaintenanceSchedule> dueMaintenance = schedules.stream()
                .filter(m -> "OVERDUE".equals(m.getReminderStatus()) || "DUE_SOON".equals(m.getReminderStatus()))
                .toList();

        List<Asset> expiringAssets = assets.stream()
                .filter(a -> "EXPIRING_SOON".equals(a.getWarrantyStatus()))
                .sorted(Comparator.comparing(Asset::getWarrantyExpiryDate))
                .toList();

        // Category breakdown for Reports
        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        Map<String, Double> categorySpend = new LinkedHashMap<>();
        for (Asset a : assets) {
            categoryCounts.merge(a.getCategory(), 1L, Long::sum);
        }
        for (ServiceRecord s : services) {
            String cat = s.getAssetCategory() != null ? s.getAssetCategory() : "Other";
            categorySpend.merge(cat, s.getCost() != null ? s.getCost() : 0.0, Double::sum);
        }

        // Build unified reminders feed (warranty expirations + maintenance due)
        List<Map<String, Object>> alerts = new ArrayList<>();
        for (MaintenanceSchedule m : dueMaintenance) {
            Map<String, Object> alert = new HashMap<>();
            alert.put("type", "MAINTENANCE");
            alert.put("severity", "OVERDUE".equals(m.getReminderStatus()) ? "HIGH" : "MEDIUM");
            alert.put("title", m.getTaskName() + " (" + m.getAssetName() + ")");
            alert.put("dueDate", m.getNextDueDate().toString());
            alert.put("daysLeft", m.getDaysUntilDue());
            alert.put("status", m.getReminderStatus());
            alert.put("scheduleId", m.getId());
            alert.put("assetId", m.getAssetId());
            alerts.add(alert);
        }
        for (Asset a : expiringAssets) {
            Map<String, Object> alert = new HashMap<>();
            alert.put("type", "WARRANTY_EXPIRY");
            alert.put("severity", a.getRemainingWarrantyDays() <= 7 ? "HIGH" : "MEDIUM");
            alert.put("title", "Warranty expiring: " + a.getName());
            alert.put("dueDate", a.getWarrantyExpiryDate().toString());
            alert.put("daysLeft", a.getRemainingWarrantyDays());
            alert.put("status", a.getWarrantyStatus());
            alert.put("assetId", a.getId());
            alerts.add(alert);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalAssets", assets.size());
        result.put("activeWarranties", activeWarranties);
        result.put("expiringSoonWarranties", expiringSoonWarranties);
        result.put("expiredWarranties", expiredWarranties);
        result.put("totalAssetValue", totalAssetValue);
        result.put("totalServiceSpend", totalServiceSpend);
        result.put("totalServiceCount", services.size());
        result.put("openClaimsCount", openClaims);
        result.put("totalClaimsCount", claims.size());
        result.put("dueMaintenanceCount", dueMaintenance.size());
        result.put("alerts", alerts);
        result.put("recentServices", services.stream().limit(5).toList());
        result.put("recentClaims", claims.stream().limit(5).toList());
        result.put("categoryCounts", categoryCounts);
        result.put("categoryServiceSpend", categorySpend);

        return result;
    }
}

