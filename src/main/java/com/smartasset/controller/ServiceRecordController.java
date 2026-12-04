package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.model.ServiceRecord;
import com.smartasset.service.ServiceRecordService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/services")
public class ServiceRecordController {

    private final ServiceRecordService serviceRecordService;

    public ServiceRecordController(ServiceRecordService serviceRecordService) {
        this.serviceRecordService = serviceRecordService;
    }

    @GetMapping
    public List<ServiceRecord> listRecords(
            HttpServletRequest request,
            @RequestParam(required = false) Long assetId) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return serviceRecordService.listRecords(userId, assetId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceRecord createRecord(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        Long assetId = body.get("assetId") != null ? Long.valueOf(body.get("assetId").toString()) : null;
        if (assetId == null) {
            throw new IllegalArgumentException("assetId is required");
        }

        ServiceRecord payload = new ServiceRecord();
        if (body.get("serviceDate") != null && !body.get("serviceDate").toString().isBlank()) {
            payload.setServiceDate(LocalDate.parse(body.get("serviceDate").toString()));
        }
        payload.setServiceType(body.get("serviceType") != null ? body.get("serviceType").toString() : "PERIODIC_SERVICE");
        payload.setProviderName(body.get("providerName") != null ? body.get("providerName").toString() : null);
        if (body.get("cost") != null && !body.get("cost").toString().isBlank()) {
            payload.setCost(Double.valueOf(body.get("cost").toString()));
        }
        payload.setPartsReplaced(body.get("partsReplaced") != null ? body.get("partsReplaced").toString() : null);
        payload.setNotes(body.get("notes") != null ? body.get("notes").toString() : null);

        return serviceRecordService.createRecord(userId, assetId, payload);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteRecord(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        serviceRecordService.deleteRecord(userId, id);
        return Map.of("message", "Service record deleted", "id", id);
    }
}

