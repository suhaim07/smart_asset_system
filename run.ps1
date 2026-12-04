Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host "  Starting Smart Asset Warranty, Service & Maintenance Management System" -ForegroundColor Cyan
Write-Host "============================================================================" -ForegroundColor Cyan
$mvn = "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd"
if (Test-Path $mvn) {
    & $mvn spring-boot:run "-Djava.net.preferIPv4Stack=true"
} else {
    mvn spring-boot:run "-Djava.net.preferIPv4Stack=true"
}
