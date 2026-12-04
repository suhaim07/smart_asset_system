package com.smartasset.config;

import com.smartasset.model.*;
import com.smartasset.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AssetRepository assetRepository;
    private final WarrantyClaimRepository claimRepository;
    private final ServiceRecordRepository serviceRepository;
    private final MaintenanceScheduleRepository maintenanceRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            AssetRepository assetRepository,
            WarrantyClaimRepository claimRepository,
            ServiceRecordRepository serviceRepository,
            MaintenanceScheduleRepository maintenanceRepository,
            BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.assetRepository = assetRepository;
        this.claimRepository = claimRepository;
        this.serviceRepository = serviceRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // Demo user account
        User demoUser = new User(
                "Alex Rivera",
                "alex@smartasset.com",
                passwordEncoder.encode("demo1234"),
                "+1 (555) 482-1930"
        );
        demoUser = userRepository.save(demoUser);

        LocalDate today = LocalDate.now();

        // 1. Laptop (Active warranty)
        Asset laptop = new Asset();
        laptop.setUser(demoUser);
        laptop.setName("ThinkPad X1 Carbon Gen 11");
        laptop.setCategory("Laptop");
        laptop.setBrand("Lenovo");
        laptop.setModelNumber("21HM000AUS");
        laptop.setSerialNumber("PF-492817X");
        laptop.setPurchaseDate(today.minusMonths(7));
        laptop.setPurchasePrice(1649.00);
        laptop.setVendor("Lenovo Direct Store");
        laptop.setWarrantyProvider("Lenovo Premier Support");
        laptop.setWarrantyDurationMonths(36);
        laptop.setWarrantyExpiryDate(today.minusMonths(7).plusMonths(36));
        laptop.setWarrantyTerms("3-Year Onsite Next-Business-Day Hardware & Battery Coverage");
        laptop.setNotes("Primary workstation laptop. Includes accidental damage protection.");
        laptop = assetRepository.save(laptop);

        // 2. Vehicle / Motorcycle (Expiring Soon warranty + Oil Change & Chain Lubrication schedules)
        Asset bike = new Asset();
        bike.setUser(demoUser);
        bike.setName("Yamaha MT-07 ABS");
        bike.setCategory("Vehicle");
        bike.setBrand("Yamaha");
        bike.setModelNumber("MT07-2024");
        bike.setSerialNumber("JYARM33E5RA004192");
        bike.setPurchaseDate(today.minusMonths(11).minusDays(15));
        bike.setPurchasePrice(8199.00);
        bike.setVendor("Metro Powersports");
        bike.setWarrantyProvider("Yamaha Motor Warranty");
        bike.setWarrantyDurationMonths(12);
        bike.setWarrantyExpiryDate(today.plusDays(15));
        bike.setWarrantyTerms("12-Month Unlimited Mileage Factory Powertrain Warranty");
        bike.setNotes("Daily commuter motorcycle. Keep chain lubricated every 500 km.");
        bike = assetRepository.save(bike);

        // 3. Smartphone (Active warranty)
        Asset phone = new Asset();
        phone.setUser(demoUser);
        phone.setName("iPhone 15 Pro");
        phone.setCategory("Smartphone");
        phone.setBrand("Apple");
        phone.setModelNumber("A2848");
        phone.setSerialNumber("F2LZN981PQ9X");
        phone.setPurchaseDate(today.minusMonths(4));
        phone.setPurchasePrice(1099.00);
        phone.setVendor("Apple Store Downtown");
        phone.setWarrantyProvider("AppleCare+");
        phone.setWarrantyDurationMonths(24);
        phone.setWarrantyExpiryDate(today.minusMonths(4).plusMonths(24));
        phone.setWarrantyTerms("24-Month Hardware + 2 Incidents of Accidental Damage per Year");
        phone.setNotes("Titanium Natural 256GB.");
        phone = assetRepository.save(phone);

        // 4. Home Appliance (Expired warranty, active maintenance)
        Asset ac = new Asset();
        ac.setUser(demoUser);
        ac.setName("LG Dual Inverter Split AC 1.5 Ton");
        ac.setCategory("Home Appliance");
        ac.setBrand("LG");
        ac.setModelNumber("LS-Q18YNZA");
        ac.setSerialNumber("402KPMQ08271");
        ac.setPurchaseDate(today.minusMonths(15));
        ac.setPurchasePrice(649.00);
        ac.setVendor("Best Buy");
        ac.setWarrantyProvider("LG Electronics");
        ac.setWarrantyDurationMonths(12);
        ac.setWarrantyExpiryDate(today.minusMonths(3));
        ac.setWarrantyTerms("1-Year Comprehensive + 10-Year Compressor Warranty");
        ac.setNotes("Living room AC unit. Compressor still covered under 10-yr extended clause.");
        ac = assetRepository.save(ac);

        // 5. Electronic Equipment (Expiring Soon)
        Asset monitor = new Asset();
        monitor.setUser(demoUser);
        monitor.setName("Dell UltraSharp 27 4K USB-C Hub");
        monitor.setCategory("Electronics");
        monitor.setBrand("Dell");
        monitor.setModelNumber("U2723QE");
        monitor.setSerialNumber("CN-0R4T2M-74261");
        monitor.setPurchaseDate(today.minusMonths(11).minusDays(8));
        monitor.setPurchasePrice(579.00);
        monitor.setVendor("Amazon");
        monitor.setWarrantyProvider("Dell Basic Hardware Service");
        monitor.setWarrantyDurationMonths(12);
        monitor.setWarrantyExpiryDate(today.plusDays(22));
        monitor.setWarrantyTerms("1-Year Advanced Exchange Service & Bright Pixel Guarantee");
        monitor.setNotes("Desk display monitor.");
        monitor = assetRepository.save(monitor);

        // Warranty Claims
        WarrantyClaim claim1 = new WarrantyClaim();
        claim1.setUser(demoUser);
        claim1.setAsset(phone);
        claim1.setClaimNumber("CLM-88241A");
        claim1.setClaimDate(today.minusDays(18));
        claim1.setIssueDescription("USB-C charging port intermittent connection when using official cable.");
        claim1.setServiceCenter("Apple Genius Bar - Downtown");
        claim1.setStatus("RESOLVED");
        claim1.setEstimatedCoverage(149.00);
        claim1.setResolutionNotes("Port assembly cleaned and module replaced free under AppleCare+.");
        claimRepository.save(claim1);

        WarrantyClaim claim2 = new WarrantyClaim();
        claim2.setUser(demoUser);
        claim2.setAsset(monitor);
        claim2.setClaimNumber("CLM-90154B");
        claim2.setClaimDate(today.minusDays(4));
        claim2.setIssueDescription("USB-C upstream power delivery drops intermittently after sleep mode.");
        claim2.setServiceCenter("Dell ProSupport Desk");
        claim2.setStatus("IN_REVIEW");
        claim2.setEstimatedCoverage(579.00);
        claim2.setResolutionNotes("Submitted purchase invoice and serial verification; awaiting replacement dispatch.");
        claimRepository.save(claim2);

        // Service History Records
        ServiceRecord s1 = new ServiceRecord();
        s1.setUser(demoUser);
        s1.setAsset(bike);
        s1.setServiceDate(today.minusDays(85));
        s1.setServiceType("OIL_CHANGE");
        s1.setProviderName("Metro Powersports Service Bay");
        s1.setCost(95.00);
        s1.setPartsReplaced("Yamalube 10W-40 Full Synthetic + OEM Oil Filter");
        s1.setNotes("1000 km break-in service completed. Torque specs verified.");
        serviceRepository.save(s1);

        ServiceRecord s2 = new ServiceRecord();
        s2.setUser(demoUser);
        s2.setAsset(ac);
        s2.setServiceDate(today.minusDays(120));
        s2.setServiceType("CLEANING");
        s2.setProviderName("CoolAir Home Technicians");
        s2.setCost(45.00);
        s2.setPartsReplaced("None");
        s2.setNotes("Jet-wash evaporator coil cleaning and refrigerant pressure check.");
        serviceRepository.save(s2);

        ServiceRecord s3 = new ServiceRecord();
        s3.setUser(demoUser);
        s3.setAsset(laptop);
        s3.setServiceDate(today.minusDays(40));
        s3.setServiceType("INSPECTION");
        s3.setProviderName("Internal IT / Self");
        s3.setCost(0.00);
        s3.setPartsReplaced("None");
        s3.setNotes("Dust removal from cooling fans and BIOS firmware update.");
        serviceRepository.save(s3);

        // Maintenance Schedules & Reminders
        MaintenanceSchedule m1 = new MaintenanceSchedule();
        m1.setUser(demoUser);
        m1.setAsset(bike);
        m1.setTaskName("Engine Oil & Filter Replacement");
        m1.setIntervalDays(90);
        m1.setLastCompletedDate(today.minusDays(85));
        m1.setNextDueDate(today.plusDays(5)); // Due soon!
        m1.setReminderDaysBefore(14);
        m1.setPriority("HIGH");
        m1.setActive(true);
        m1.setNotes("Use 10W-40 synthetic motorcycle oil and replace crush washer.");
        maintenanceRepository.save(m1);

        MaintenanceSchedule m2 = new MaintenanceSchedule();
        m2.setUser(demoUser);
        m2.setAsset(bike);
        m2.setTaskName("Chain Cleaning & Lubrication");
        m2.setIntervalDays(21);
        m2.setLastCompletedDate(today.minusDays(23));
        m2.setNextDueDate(today.minusDays(2)); // Overdue!
        m2.setReminderDaysBefore(5);
        m2.setPriority("HIGH");
        m2.setActive(true);
        m2.setNotes("Clean with kerosene/chain cleaner and apply Motul C2 chain lube.");
        maintenanceRepository.save(m2);

        MaintenanceSchedule m3 = new MaintenanceSchedule();
        m3.setUser(demoUser);
        m3.setAsset(ac);
        m3.setTaskName("Indoor Filter Wash & Coil Cleaning");
        m3.setIntervalDays(60);
        m3.setLastCompletedDate(today.minusDays(52));
        m3.setNextDueDate(today.plusDays(8)); // Due soon!
        m3.setReminderDaysBefore(10);
        m3.setPriority("MEDIUM");
        m3.setActive(true);
        m3.setNotes("Rinse mesh filters and inspect outdoor condenser fins.");
        maintenanceRepository.save(m3);

        MaintenanceSchedule m4 = new MaintenanceSchedule();
        m4.setUser(demoUser);
        m4.setAsset(laptop);
        m4.setTaskName("Thermal Fan Cleaning & Battery Health Check");
        m4.setIntervalDays(180);
        m4.setLastCompletedDate(today.minusDays(40));
        m4.setNextDueDate(today.plusDays(140)); // Upcoming
        m4.setReminderDaysBefore(14);
        m4.setPriority("LOW");
        m4.setActive(true);
        m4.setNotes("Blow compressed air through vents and verify battery wear level.");
        maintenanceRepository.save(m4);
    }
}

