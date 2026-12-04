package com.smartasset.repository;

import com.smartasset.model.MaintenanceSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MaintenanceScheduleRepository extends JpaRepository<MaintenanceSchedule, Long> {
    List<MaintenanceSchedule> findByUser_IdOrderByNextDueDateAsc(Long userId);
    List<MaintenanceSchedule> findByAsset_IdAndUser_IdOrderByNextDueDateAsc(Long assetId, Long userId);
    Optional<MaintenanceSchedule> findByIdAndUser_Id(Long id, Long userId);
}
