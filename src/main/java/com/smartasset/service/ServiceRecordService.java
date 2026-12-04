package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.ServiceRecord;
import com.smartasset.model.User;
import com.smartasset.repository.AssetRepository;
import com.smartasset.repository.ServiceRecordRepository;
import com.smartasset.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class ServiceRecordService {

    private final ServiceRecordRepository serviceRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;

    public ServiceRecordService(ServiceRecordRepository serviceRepository, AssetRepository assetRepository, UserRepository userRepository) {
        this.serviceRepository = serviceRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
    }

    public List<ServiceRecord> listRecords(Long userId, Long assetId) {
        if (assetId != null) {
            return serviceRepository.findByAsset_IdAndUser_IdOrderByServiceDateDesc(assetId, userId);
        }
        return serviceRepository.findByUser_IdOrderByServiceDateDesc(userId);
    }

    public ServiceRecord createRecord(Long userId, Long assetId, ServiceRecord payload) {
        Asset asset = assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));

        ServiceRecord rec = new ServiceRecord();
        rec.setUser(user);
        rec.setAsset(asset);
        rec.setServiceDate(payload.getServiceDate() != null ? payload.getServiceDate() : LocalDate.now());
        rec.setServiceType(payload.getServiceType() != null && !payload.getServiceType().isBlank() ? payload.getServiceType() : "PERIODIC_SERVICE");
        rec.setProviderName(payload.getProviderName());
        rec.setCost(payload.getCost() != null ? payload.getCost() : 0.0);
        rec.setPartsReplaced(payload.getPartsReplaced());
        rec.setNotes(payload.getNotes());
        return serviceRepository.save(rec);
    }

    public void deleteRecord(Long userId, Long recordId) {
        ServiceRecord rec = serviceRepository.findByIdAndUser_Id(recordId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service record not found."));
        serviceRepository.delete(rec);
    }
}

