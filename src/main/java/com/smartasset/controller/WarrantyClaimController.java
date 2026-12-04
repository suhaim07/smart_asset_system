package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.model.WarrantyClaim;
import com.smartasset.service.WarrantyClaimService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims")
public class WarrantyClaimController {

    private final WarrantyClaimService claimService;

    public WarrantyClaimController(WarrantyClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public List<WarrantyClaim> listClaims(
            HttpServletRequest request,
            @RequestParam(required = false) Long assetId) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return claimService.listClaims(userId, assetId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WarrantyClaim createClaim(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        Long assetId = body.get("assetId") != null ? Long.valueOf(body.get("assetId").toString()) : null;
        if (assetId == null) {
            throw new IllegalArgumentException("assetId is required");
        }

        WarrantyClaim payload = new WarrantyClaim();
        if (body.get("claimDate") != null && !body.get("claimDate").toString().isBlank()) {
            payload.setClaimDate(LocalDate.parse(body.get("claimDate").toString()));
        }
        payload.setIssueDescription(body.get("issueDescription") != null ? body.get("issueDescription").toString() : null);
        payload.setServiceCenter(body.get("serviceCenter") != null ? body.get("serviceCenter").toString() : null);
        payload.setStatus(body.get("status") != null ? body.get("status").toString() : "SUBMITTED");
        if (body.get("estimatedCoverage") != null && !body.get("estimatedCoverage").toString().isBlank()) {
            payload.setEstimatedCoverage(Double.valueOf(body.get("estimatedCoverage").toString()));
        }
        payload.setResolutionNotes(body.get("resolutionNotes") != null ? body.get("resolutionNotes").toString() : null);

        return claimService.createClaim(userId, assetId, payload);
    }

    @PatchMapping("/{id}/status")
    public WarrantyClaim updateStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return claimService.updateClaimStatus(userId, id, body.get("status"), body.get("resolutionNotes"));
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteClaim(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        claimService.deleteClaim(userId, id);
        return Map.of("message", "Warranty claim deleted", "id", id);
    }
}

