package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.DocumentFile;
import com.smartasset.model.User;
import com.smartasset.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final WarrantyClaimRepository claimRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;
    private final FileStorageService fileStorageService;

    public AssetService(
            AssetRepository assetRepository,
            UserRepository userRepository,
            WarrantyClaimRepository claimRepository,
            ServiceRecordRepository serviceRecordRepository,
            MaintenanceScheduleRepository maintenanceRepository,
            FileStorageService fileStorageService) {
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
        this.claimRepository = claimRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.fileStorageService = fileStorageService;
    }

    public List<Asset> listAssets(Long userId, String search, String category, String warrantyStatus) {
        List<Asset> all = assetRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return all.stream().filter(a -> {
            if (search != null && !search.isBlank()) {
                String q = search.trim().toLowerCase();
                String hay = (safe(a.getName()) + " " + safe(a.getBrand()) + " " + safe(a.getModelNumber()) + " " + safe(a.getSerialNumber()) + " " + safe(a.getVendor())).toLowerCase();
                if (!hay.contains(q)) return false;
            }
            if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
                if (!category.equalsIgnoreCase(a.getCategory())) return false;
            }
            if (warrantyStatus != null && !warrantyStatus.isBlank() && !"ALL".equalsIgnoreCase(warrantyStatus)) {
                if (!warrantyStatus.equalsIgnoreCase(a.getWarrantyStatus())) return false;
            }
            return true;
        }).toList();
    }

    public Asset getAsset(Long userId, Long assetId) {
        return assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product/asset not found."));
    }

    public Asset createAsset(Long userId, Asset payload) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));

        if (payload.getName() == null || payload.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product name is required.");
        }
        if (payload.getPurchaseDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Purchase date is required.");
        }

        int months = payload.getWarrantyDurationMonths() != null && payload.getWarrantyDurationMonths() >= 0
                ? payload.getWarrantyDurationMonths()
                : 12;

        LocalDate expiry = payload.getWarrantyExpiryDate() != null
                ? payload.getWarrantyExpiryDate()
                : payload.getPurchaseDate().plusMonths(months);

        Asset asset = new Asset();
        asset.setUser(user);
        asset.setName(payload.getName().trim());
        asset.setCategory(payload.getCategory() != null && !payload.getCategory().isBlank() ? payload.getCategory() : "Electronics");
        asset.setBrand(payload.getBrand());
        asset.setModelNumber(payload.getModelNumber());
        asset.setSerialNumber(payload.getSerialNumber());
        asset.setPurchaseDate(payload.getPurchaseDate());
        asset.setPurchasePrice(payload.getPurchasePrice() != null ? payload.getPurchasePrice() : 0.0);
        asset.setVendor(payload.getVendor());
        asset.setWarrantyProvider(payload.getWarrantyProvider());
        asset.setWarrantyDurationMonths(months);
        asset.setWarrantyExpiryDate(expiry);
        asset.setWarrantyTerms(payload.getWarrantyTerms());
        asset.setNotes(payload.getNotes());

        return assetRepository.save(asset);
    }

    public Asset updateAsset(Long userId, Long assetId, Asset payload) {
        Asset existing = getAsset(userId, assetId);

        if (payload.getName() != null && !payload.getName().isBlank()) existing.setName(payload.getName().trim());
        if (payload.getCategory() != null) existing.setCategory(payload.getCategory());
        if (payload.getBrand() != null) existing.setBrand(payload.getBrand());
        if (payload.getModelNumber() != null) existing.setModelNumber(payload.getModelNumber());
        if (payload.getSerialNumber() != null) existing.setSerialNumber(payload.getSerialNumber());
        if (payload.getPurchaseDate() != null) existing.setPurchaseDate(payload.getPurchaseDate());
        if (payload.getPurchasePrice() != null) existing.setPurchasePrice(payload.getPurchasePrice());
        if (payload.getVendor() != null) existing.setVendor(payload.getVendor());
        if (payload.getWarrantyProvider() != null) existing.setWarrantyProvider(payload.getWarrantyProvider());
        if (payload.getWarrantyDurationMonths() != null) existing.setWarrantyDurationMonths(payload.getWarrantyDurationMonths());

        if (payload.getWarrantyExpiryDate() != null) {
            existing.setWarrantyExpiryDate(payload.getWarrantyExpiryDate());
        } else if (payload.getPurchaseDate() != null || payload.getWarrantyDurationMonths() != null) {
            existing.setWarrantyExpiryDate(existing.getPurchaseDate().plusMonths(existing.getWarrantyDurationMonths()));
        }

        if (payload.getWarrantyTerms() != null) existing.setWarrantyTerms(payload.getWarrantyTerms());
        if (payload.getNotes() != null) existing.setNotes(payload.getNotes());

        return assetRepository.save(existing);
    }

    @Transactional
    public void deleteAsset(Long userId, Long assetId) {
        Asset existing = getAsset(userId, assetId);

        List<DocumentFile> docs = fileStorageService.listAssetDocuments(userId, assetId);
        for (DocumentFile doc : docs) {
            fileStorageService.deleteDocument(userId, doc.getId());
        }
        claimRepository.deleteAll(claimRepository.findByAsset_IdAndUser_IdOrderByClaimDateDesc(assetId, userId));
        serviceRecordRepository.deleteAll(serviceRecordRepository.findByAsset_IdAndUser_IdOrderByServiceDateDesc(assetId, userId));
        maintenanceRepository.deleteAll(maintenanceRepository.findByAsset_IdAndUser_IdOrderByNextDueDateAsc(assetId, userId));

        assetRepository.delete(existing);
    }

    private String safe(String val) {
        return val == null ? "" : val;
    }
}
