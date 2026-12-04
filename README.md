# Smart Asset Warranty, Service & Maintenance Management System

A Java-based full-stack web application built with **Spring Boot 3**, **Spring Data JPA**, **MySQL** (with embedded H2 MySQL-compatibility mode for instant local startup), and a clean web frontend to centralize product tracking, warranty coverage calculations, purchase bill storage, warranty claim assistance, service history, and periodic maintenance reminders.

---

## 📋 Overview & Problem Statement

Managing warranties, purchase bills, service histories, and periodic maintenance across smartphones, laptops, home appliances, vehicles, and other equipment is error-prone when scattered across paper receipts and manual reminders. This application unifies all asset records under private user accounts so users never miss warranty claims or essential maintenance schedules.

---

## ✨ Core Modules & Objectives

1. **User Registration & Authentication**
   - Account creation (`POST /api/auth/register`) and sign-in (`POST /api/auth/login`) with BCrypt password hashing and HMAC-SHA256 JWT tokens.
   - Strict per-user data isolation: every product, bill, claim, service log, and maintenance schedule belongs privately to the authenticated user.

2. **Product & Asset Management**
   - Register and manage products across categories (*Smartphone*, *Laptop*, *Home Appliance*, *Vehicle*, *Electronics*, *Other*).
   - Store purchase date, purchase price, vendor/retailer, brand, model number, serial number/VIN, and notes.
   - Upload, view, and download **purchase bills** and **warranty cards/certificates** (`/api/documents/upload`).

3. **Warranty Management & Claim Assistance**
   - Automatically calculates and displays the **remaining warranty period** (days remaining, expiration date, progress bar, and status: `ACTIVE`, `EXPIRING_SOON`, or `EXPIRED`).
   - **Warranty Claim Assistance**: Displays product serial number, purchase date, vendor, warranty terms, and stored bill links alongside claim submission and status tracking (`SUBMITTED`, `IN_REVIEW`, `APPROVED`, `RESOLVED`, `REJECTED`).

4. **Service History Management**
   - Maintains complete service and repair records per asset (Periodic Servicing, Engine Oil Replacement, Chain Lubrication, Cleaning, Repair, Inspection, Warranty Service) including service center/technician, parts replaced, cost, and notes.

5. **Maintenance Schedules & Automated Reminders**
   - Create customized periodic maintenance schedules with configurable repeat intervals (in days), next due dates, priority levels (`HIGH`, `MEDIUM`, `LOW`), and lead-time reminder thresholds.
   - Completing a maintenance task automatically advances the next due date by the configured interval and records an entry in Service History.

6. **Dashboard & Reports**
   - Summary KPIs for registered assets, active/expiring warranties, due maintenance alerts, total asset value, and service spending.
   - Unified automated alerts feed for upcoming warranty expirations and overdue/due-soon maintenance tasks.
   - Category analytics, CSV report export, and printable report support.

---

## 🏗️ Project Structure

```
SMART-ASSET-WARRANTY-SERVICE-MAINTENANCE-MANAGEMENT-SYSTEM/
├── pom.xml                                 # Maven project & Spring Boot 3.3.5 dependencies
├── .gitignore                              # Git exclusions for target/, uploads/, data/, IDE files
├── run.bat / run.ps1                       # One-click startup scripts (Windows)
├── database/
│   └── schema.sql                          # MySQL 8 relational database schema
└── src/
    ├── main/
    │   ├── java/com/smartasset/
    │   │   ├── SmartAssetApplication.java  # Spring Boot application entry point
    │   │   ├── config/                     # JWT auth, CORS, exception handling, demo data seeder
    │   │   ├── controller/                 # REST API controllers (/api/*)
    │   │   ├── model/                      # JPA entities (User, Asset, WarrantyClaim, ServiceRecord, MaintenanceSchedule, DocumentFile)
    │   │   ├── repository/                 # Spring Data JPA repositories
    │   │   └── service/                    # Business logic & file storage services
    │   └── resources/
    │       ├── application.properties      # Default local config (H2 in MySQL compatibility mode)
    │       ├── application-mysql.properties# Live MySQL 8 database profile
    │       └── static/                     # Web frontend (index.html, css/styles.css, js/app.js)
    └── test/
        └── java/com/smartasset/
            └── SmartAssetApplicationTests.java # JUnit 5 + MockMvc integration tests
```

---

## 🚀 How to Run

### Prerequisites
- **Java 17+** (JDK 17 or 21)
- **Apache Maven 3.8+** (or Apache NetBeans bundled Maven)
- *(Optional)* **MySQL 8** if running with the `mysql` Spring profile

### 1. Run Immediately (Zero-Setup Local Mode)
Uses embedded H2 configured in MySQL compatibility mode and automatically seeds a demo account with sample assets, claims, service records, and maintenance schedules:

```powershell
# Using PowerShell script:
.\run.ps1
```
Or directly with Maven:
```powershell
mvn spring-boot:run
```

Open your browser to: **http://localhost:8080**

- **Demo Account**: `alex@smartasset.com` / `demo1234` (or click **Create Account** to register a private account).

### 2. Run with Live MySQL 8 Database
1. Load `database/schema.sql` into your MySQL server (or let Hibernate auto-create tables via `createDatabaseIfNotExist=true`).
2. Update credentials in `src/main/resources/application-mysql.properties` if your MySQL username/password differs from `root` / `root`.
3. Launch with the `mysql` profile:
```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

### 3. Run Automated Tests
```powershell
mvn test
```

---

## 🔌 REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/health` | Application health check |
| `POST` | `/api/auth/register` | Register a new private user account |
| `POST` | `/api/auth/login` | Authenticate user and receive JWT token |
| `GET` | `/api/auth/me` | Get current authenticated user profile |
| `GET` | `/api/dashboard` | Summary KPIs, automated reminders, and reports |
| `GET` | `/api/assets` | List user's assets (supports `search`, `category`, `warrantyStatus`) |
| `POST` | `/api/assets` | Register a new product/asset |
| `PUT` | `/api/assets/{id}` | Update product or warranty details |
| `DELETE` | `/api/assets/{id}` | Delete product and associated records |
| `GET` | `/api/documents` | List uploaded bills/warranty documents (`?assetId=...`) |
| `POST` | `/api/documents/upload` | Upload purchase bill, warranty card, or invoice |
| `GET` | `/api/documents/{id}/download` | Download/view uploaded document |
| `GET` | `/api/claims` | List warranty claims (`?assetId=...`) |
| `POST` | `/api/claims` | Submit a warranty claim |
| `PATCH` | `/api/claims/{id}/status` | Update warranty claim status & resolution notes |
| `GET` | `/api/services` | List service & repair history (`?assetId=...`) |
| `POST` | `/api/services` | Log a new service/repair entry |
| `GET` | `/api/maintenance` | List maintenance schedules & reminder status |
| `POST` | `/api/maintenance` | Create a customized maintenance schedule |
| `POST` | `/api/maintenance/{id}/complete` | Complete task (advances due date & logs service history) |
| `PATCH` | `/api/maintenance/{id}/toggle` | Pause or resume a maintenance schedule |
