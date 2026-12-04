package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.MaintenanceSchedule;
import com.smartasset.model.ServiceRecord;
import com.smartasset.model.User;
import com.smartasset.repository.AssetRepository;
import com.smartasset.repository.MaintenanceScheduleRepository;
import com.smartasset.repository.ServiceRecordRepository;
import com.smartasset.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class MaintenanceService {

    private final MaintenanceScheduleRepository scheduleRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final ServiceRecordRepository serviceRecordRepository;

    public MaintenanceService(
            MaintenanceScheduleRepository scheduleRepository,
            AssetRepository assetRepository,
            UserRepository userRepository,
            ServiceRecordRepository serviceRecordRepository) {
        this.scheduleRepository = scheduleRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
        this.serviceRecordRepository = serviceRecordRepository;
    }

    public List<MaintenanceSchedule> listSchedules(Long userId, Long assetId) {
        if (assetId != null) {
            return scheduleRepository.findByAsset_IdAndUser_IdOrderByNextDueDateAsc(assetId, userId);
        }
        return scheduleRepository.findByUser_IdOrderByNextDueDateAsc(userId);
    }

    public MaintenanceSchedule createSchedule(Long userId, Long assetId, MaintenanceSchedule payload) {
        Asset asset = assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));

        if (payload.getTaskName() == null || payload.getTaskName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maintenance task name is required.");
        }

        int interval = payload.getIntervalDays() != null && payload.getIntervalDays() > 0 ? payload.getIntervalDays() : 90;
        LocalDate nextDue = payload.getNextDueDate() != null ? payload.getNextDueDate() : LocalDate.now().plusDays(interval);

        MaintenanceSchedule schedule = new MaintenanceSchedule();
        schedule.setUser(user);
        schedule.setAsset(asset);
        schedule.setTaskName(payload.getTaskName().trim());
        schedule.setIntervalDays(interval);
        schedule.setLastCompletedDate(payload.getLastCompletedDate());
        schedule.setNextDueDate(nextDue);
        schedule.setReminderDaysBefore(payload.getReminderDaysBefore() != null ? payload.getReminderDaysBefore() : 7);
        schedule.setPriority(payload.getPriority() != null && !payload.getPriority().isBlank() ? payload.getPriority() : "MEDIUM");
        schedule.setActive(payload.getActive() != null ? payload.getActive() : true);
        schedule.setNotes(payload.getNotes());

        return scheduleRepository.save(schedule);
    }

    @Transactional
    public MaintenanceSchedule completeMaintenanceTask(Long userId, Long scheduleId, String providerName, Double cost, String notes) {
        MaintenanceSchedule schedule = scheduleRepository.findByIdAndUser_Id(scheduleId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Maintenance schedule not found."));

        LocalDate today = LocalDate.now();
        schedule.setLastCompletedDate(today);
        schedule.setNextDueDate(today.plusDays(schedule.getIntervalDays()));
        scheduleRepository.save(schedule);

        // Automatically record the completed maintenance in Service History
        ServiceRecord record = new ServiceRecord();
        record.setUser(schedule.getUser());
        record.setAsset(schedule.getAsset());
        record.setServiceDate(today);
        record.setServiceType("PERIODIC_SERVICE");
        record.setProviderName(providerName != null && !providerName.isBlank() ? providerName : "Self / Routine Maintenance");
        record.setCost(cost != null ? cost : 0.0);
        record.setNotes("Completed scheduled task: " + schedule.getTaskName() + (notes != null && !notes.isBlank() ? " — " + notes : ""));
        serviceRecordRepository.save(record);

        return schedule;
    }

    public MaintenanceSchedule toggleActive(Long userId, Long scheduleId) {
        MaintenanceSchedule schedule = scheduleRepository.findByIdAndUser_Id(scheduleId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Maintenance schedule not found."));
        schedule.setActive(!Boolean.TRUE.equals(schedule.getActive()));
        return scheduleRepository.save(schedule);
    }

    public void deleteSchedule(Long userId, Long scheduleId) {
        MaintenanceSchedule schedule = scheduleRepository.findByIdAndUser_Id(scheduleId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Maintenance schedule not found."));
        scheduleRepository.delete(schedule);
    }
}

