package com.smartasset.repository;

import com.smartasset.model.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long> {
    List<Asset> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Asset> findByIdAndUserId(Long id, Long userId);
}

