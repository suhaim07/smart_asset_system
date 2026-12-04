package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.model.MaintenanceSchedule;
import com.smartasset.service.MaintenanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @GetMapping
    public List<MaintenanceSchedule> listSchedules(
            HttpServletRequest request,
            @RequestParam(required = false) Long assetId) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return maintenanceService.listSchedules(userId, assetId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceSchedule createSchedule(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        Long assetId = body.get("assetId") != null ? Long.valueOf(body.get("assetId").toString()) : null;
        if (assetId == null) {
            throw new IllegalArgumentException("assetId is required");
        }

        MaintenanceSchedule payload = new MaintenanceSchedule();
        payload.setTaskName(body.get("taskName") != null ? body.get("taskName").toString() : null);
        if (body.get("intervalDays") != null && !body.get("intervalDays").toString().isBlank()) {
            payload.setIntervalDays(Integer.valueOf(body.get("intervalDays").toString()));
        }
        if (body.get("nextDueDate") != null && !body.get("nextDueDate").toString().isBlank()) {
            payload.setNextDueDate(LocalDate.parse(body.get("nextDueDate").toString()));
        }
        if (body.get("reminderDaysBefore") != null && !body.get("reminderDaysBefore").toString().isBlank()) {
            payload.setReminderDaysBefore(Integer.valueOf(body.get("reminderDaysBefore").toString()));
        }
        payload.setPriority(body.get("priority") != null ? body.get("priority").toString() : "MEDIUM");
        payload.setNotes(body.get("notes") != null ? body.get("notes").toString() : null);

        return maintenanceService.createSchedule(userId, assetId, payload);
    }

    @PostMapping("/{id}/complete")
    public MaintenanceSchedule completeTask(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        String provider = body != null && body.get("providerName") != null ? body.get("providerName").toString() : null;
        Double cost = body != null && body.get("cost") != null && !body.get("cost").toString().isBlank()
                ? Double.valueOf(body.get("cost").toString())
                : 0.0;
        String notes = body != null && body.get("notes") != null ? body.get("notes").toString() : null;
        return maintenanceService.completeMaintenanceTask(userId, id, provider, cost, notes);
    }

    @PatchMapping("/{id}/toggle")
    public MaintenanceSchedule toggleActive(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return maintenanceService.toggleActive(userId, id);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteSchedule(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        maintenanceService.deleteSchedule(userId, id);
        return Map.of("message", "Maintenance schedule removed", "id", id);
    }
}

