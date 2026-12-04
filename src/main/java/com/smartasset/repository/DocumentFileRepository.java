package com.smartasset.repository;

import com.smartasset.model.DocumentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DocumentFileRepository extends JpaRepository<DocumentFile, Long> {
    List<DocumentFile> findByAsset_IdAndUser_IdOrderByUploadedAtDesc(Long assetId, Long userId);
    List<DocumentFile> findByUser_IdOrderByUploadedAtDesc(Long userId);
    Optional<DocumentFile> findByIdAndUser_Id(Long id, Long userId);
}
