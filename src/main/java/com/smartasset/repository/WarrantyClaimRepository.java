package com.smartasset.repository;

import com.smartasset.model.WarrantyClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WarrantyClaimRepository extends JpaRepository<WarrantyClaim, Long> {
    List<WarrantyClaim> findByUser_IdOrderByClaimDateDesc(Long userId);
    List<WarrantyClaim> findByAsset_IdAndUser_IdOrderByClaimDateDesc(Long assetId, Long userId);
    Optional<WarrantyClaim> findByIdAndUser_Id(Long id, Long userId);
}
