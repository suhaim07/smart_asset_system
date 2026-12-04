@echo off
echo ============================================================================
echo   Starting Smart Asset Warranty, Service & Maintenance Management System
echo ============================================================================
set "MVN_BIN=C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd"
if exist "%MVN_BIN%" (
    call "%MVN_BIN%" spring-boot:run -Djava.net.preferIPv4Stack=true
) else (
    mvn spring-boot:run -Djava.net.preferIPv4Stack=true
)
pause
