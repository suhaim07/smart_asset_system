package com.smartasset.repository;

import com.smartasset.model.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Long> {
    List<ServiceRecord> findByUser_IdOrderByServiceDateDesc(Long userId);
    List<ServiceRecord> findByAsset_IdAndUser_IdOrderByServiceDateDesc(Long assetId, Long userId);
    Optional<ServiceRecord> findByIdAndUser_Id(Long id, Long userId);
}
