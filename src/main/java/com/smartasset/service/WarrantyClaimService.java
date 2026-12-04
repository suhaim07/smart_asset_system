package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.User;
import com.smartasset.model.WarrantyClaim;
import com.smartasset.repository.AssetRepository;
import com.smartasset.repository.UserRepository;
import com.smartasset.repository.WarrantyClaimRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class WarrantyClaimService {

    private final WarrantyClaimRepository claimRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;

    public WarrantyClaimService(WarrantyClaimRepository claimRepository, AssetRepository assetRepository, UserRepository userRepository) {
        this.claimRepository = claimRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
    }

    public List<WarrantyClaim> listClaims(Long userId, Long assetId) {
        if (assetId != null) {
            return claimRepository.findByAsset_IdAndUser_IdOrderByClaimDateDesc(assetId, userId);
        }
        return claimRepository.findByUser_IdOrderByClaimDateDesc(userId);
    }

    public WarrantyClaim createClaim(Long userId, Long assetId, WarrantyClaim payload) {
        Asset asset = assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));

        if (payload.getIssueDescription() == null || payload.getIssueDescription().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Issue description is required.");
        }

        WarrantyClaim claim = new WarrantyClaim();
        claim.setUser(user);
        claim.setAsset(asset);
        claim.setClaimNumber(payload.getClaimNumber() != null && !payload.getClaimNumber().isBlank()
                ? payload.getClaimNumber()
                : "CLM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        claim.setClaimDate(payload.getClaimDate() != null ? payload.getClaimDate() : LocalDate.now());
        claim.setIssueDescription(payload.getIssueDescription().trim());
        claim.setServiceCenter(payload.getServiceCenter());
        claim.setStatus(payload.getStatus() != null && !payload.getStatus().isBlank() ? payload.getStatus() : "SUBMITTED");
        claim.setEstimatedCoverage(payload.getEstimatedCoverage() != null ? payload.getEstimatedCoverage() : 0.0);
        claim.setResolutionNotes(payload.getResolutionNotes());

        return claimRepository.save(claim);
    }

    public WarrantyClaim updateClaimStatus(Long userId, Long claimId, String status, String resolutionNotes) {
        WarrantyClaim claim = claimRepository.findByIdAndUser_Id(claimId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Warranty claim not found."));
        if (status != null && !status.isBlank()) {
            claim.setStatus(status);
        }
        if (resolutionNotes != null) {
            claim.setResolutionNotes(resolutionNotes);
        }
        return claimRepository.save(claim);
    }

    public void deleteClaim(Long userId, Long claimId) {
        WarrantyClaim claim = claimRepository.findByIdAndUser_Id(claimId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Warranty claim not found."));
        claimRepository.delete(claim);
    }
}

