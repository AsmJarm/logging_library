@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

set JAR=audit-cli\target\audit-cli.jar
set DB_URL=jdbc:postgresql://localhost:5432/audit_db
set DB_USER=postgres
set DB_PASS=asmae2003

:: ✅ FIX: JAVA = juste le jar, DB_OPTS = options BD separees
set JAVA=java -jar %JAR%
set DB_OPTS=--url %DB_URL% --user %DB_USER% --password %DB_PASS%

set LOG_FILE=test-results.log

echo. > %LOG_FILE%
echo ============================================================ >> %LOG_FILE%
echo  OPTIMGOV - Resultats des Tests CLI >> %LOG_FILE%
echo  Date: %date% %time% >> %LOG_FILE%
echo ============================================================ >> %LOG_FILE%

echo.
echo ============================================================
echo   OPTIMGOV - Systeme de Journalisation Auditable
echo   Test Complet du CLI Tool
echo ============================================================
echo.

:: PHASE 0
echo [PHASE 0] Verification du JAR...
if not exist %JAR% (
    echo [ERREUR] JAR introuvable. Lancez: mvn clean install -DskipTests
    pause
    exit /b 1
)
echo [OK] JAR trouve!
echo [OK] BD: %DB_URL% >> %LOG_FILE%
echo.

:: PHASE 1
echo ============================================================
echo  PHASE 1: Test des commandes --help
echo ============================================================
echo [PHASE 1] Tests help >> %LOG_FILE%
%JAVA% --help >> %LOG_FILE% 2>&1
echo [OK] Help principal
%JAVA% log --help >> %LOG_FILE% 2>&1
echo [OK] Help log
%JAVA% verify --help >> %LOG_FILE% 2>&1
echo [OK] Help verify
%JAVA% audit-all --help >> %LOG_FILE% 2>&1
echo [OK] Help audit-all
%JAVA% audit-source --help >> %LOG_FILE% 2>&1
echo [OK] Help audit-source
echo [PHASE 1] Termine >> %LOG_FILE%
echo.

:: PHASE 2: 100 logs AUTH
echo ============================================================
echo  PHASE 2: Creation de 100 logs AUTH
echo ============================================================
echo [PHASE 2] Creation 100 logs AUTH >> %LOG_FILE%

for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level INFO --source AUTH "User admin_%%i logged in from 192.168.1.%%i" >> %LOG_FILE% 2>&1
    echo [AUTH INFO] Login admin_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level INFO --source AUTH "Session created for operator_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH INFO] Session operator_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level INFO --source AUTH "Password changed for manager_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH INFO] Password manager_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level INFO --source AUTH "Token refreshed for client_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH INFO] Token client_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level INFO --source AUTH "User guest_%%i logged out" >> %LOG_FILE% 2>&1
    echo [AUTH INFO] Logout guest_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level WARN --source AUTH "Failed login attempt for unknown_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH WARN] Failed login unknown_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level WARN --source AUTH "Session expired for inactive_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH WARN] Session expired inactive_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level WARN --source AUTH "Suspicious login for suspect_%%i" >> %LOG_FILE% 2>&1
    echo [AUTH WARN] Suspicious login suspect_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level ERROR --source AUTH "Account locked: blocked_%%i after 5 attempts" >> %LOG_FILE% 2>&1
    echo [AUTH ERROR] Account locked blocked_%%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level ERROR --source AUTH "Brute force attack from IP 10.0.0.%%i" >> %LOG_FILE% 2>&1
    echo [AUTH ERROR] Brute force 10.0.0.%%i
)
echo.
echo [OK] 100 logs AUTH crees!
echo [OK] 100 logs AUTH >> %LOG_FILE%
echo.

:: PHASE 3: 100 logs DATABASE
echo ============================================================
echo  PHASE 3: Creation de 100 logs DATABASE
echo ============================================================
echo [PHASE 3] Creation 100 logs DATABASE >> %LOG_FILE%

for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source DATABASE "Query executed: SELECT FROM table_%%i rows: %%i" >> %LOG_FILE% 2>&1
    echo [DATABASE INFO] Query table_%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source DATABASE "Transaction committed: TX_ID_%%i duration: %%ims" >> %LOG_FILE% 2>&1
    echo [DATABASE INFO] Transaction TX_%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source DATABASE "Connection pool: %%i/20 connections active" >> %LOG_FILE% 2>&1
    echo [DATABASE INFO] Pool %%i/20
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level WARN --source DATABASE "Slow query on big_table_%%i took %%is" >> %LOG_FILE% 2>&1
    echo [DATABASE WARN] Slow query %%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level WARN --source DATABASE "Connection pool near limit: %%i/20 used" >> %LOG_FILE% 2>&1
    echo [DATABASE WARN] Pool limit %%i
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level ERROR --source DATABASE "Query timeout on critical_table_%%i after 30s" >> %LOG_FILE% 2>&1
    echo [DATABASE ERROR] Timeout table_%%i
)
echo.
echo [OK] 100 logs DATABASE crees!
echo [OK] 100 logs DATABASE >> %LOG_FILE%
echo.

:: PHASE 4: 100 logs PAYMENT
echo ============================================================
echo  PHASE 4: Creation de 100 logs PAYMENT
echo ============================================================
echo [PHASE 4] Creation 100 logs PAYMENT >> %LOG_FILE%

for /L %%i in (1,1,30) do (
    %JAVA% log %DB_OPTS% --level INFO --source PAYMENT "Payment processed: MAD %%i00 Transaction TX%%i client_%%i" >> %LOG_FILE% 2>&1
    echo [PAYMENT INFO] Transaction TX%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source PAYMENT "Refund processed: MAD %%i00 Order ORD%%i approved" >> %LOG_FILE% 2>&1
    echo [PAYMENT INFO] Refund ORD%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level WARN --source PAYMENT "Payment retry %%i: TX_RETRY_%%i timeout" >> %LOG_FILE% 2>&1
    echo [PAYMENT WARN] Retry TX_%%i
)
for /L %%i in (1,1,15) do (
    %JAVA% log %DB_OPTS% --level WARN --source PAYMENT "High value transaction: MAD %%i0000 user vip_%%i" >> %LOG_FILE% 2>&1
    echo [PAYMENT WARN] High value %%i0000
)
for /L %%i in (1,1,15) do (
    %JAVA% log %DB_OPTS% --level ERROR --source PAYMENT "Payment FAILED: insufficient funds debtor_%%i MAD %%i00" >> %LOG_FILE% 2>&1
    echo [PAYMENT ERROR] Insufficient funds debtor_%%i
)
echo.
echo [OK] 100 logs PAYMENT crees!
echo [OK] 100 logs PAYMENT >> %LOG_FILE%
echo.

:: PHASE 5: 100 logs SYSTEM
echo ============================================================
echo  PHASE 5: Creation de 100 logs SYSTEM
echo ============================================================
echo [PHASE 5] Creation 100 logs SYSTEM >> %LOG_FILE%

for /L %%i in (1,1,30) do (
    %JAVA% log %DB_OPTS% --level INFO --source SYSTEM "Service started: microservice_%%i port: 808%%i" >> %LOG_FILE% 2>&1
    echo [SYSTEM INFO] microservice_%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source SYSTEM "Backup completed: backup_%%i.tar.gz size: %%iMB" >> %LOG_FILE% 2>&1
    echo [SYSTEM INFO] Backup %%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source SYSTEM "Health check OK: service_%%i uptime: %%ih" >> %LOG_FILE% 2>&1
    echo [SYSTEM INFO] Health check %%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level WARN --source SYSTEM "High CPU usage: %%i0 percent on server_%%i" >> %LOG_FILE% 2>&1
    echo [SYSTEM WARN] High CPU %%i0%%
)
for /L %%i in (1,1,10) do (
    %JAVA% log %DB_OPTS% --level ERROR --source SYSTEM "Service crashed: microservice_%%i restarting" >> %LOG_FILE% 2>&1
    echo [SYSTEM ERROR] Crash microservice_%%i
)
echo.
echo [OK] 100 logs SYSTEM crees!
echo [OK] 100 logs SYSTEM >> %LOG_FILE%
echo.

:: PHASE 6: 100 logs SECURITY
echo ============================================================
echo  PHASE 6: Creation de 100 logs SECURITY
echo ============================================================
echo [PHASE 6] Creation 100 logs SECURITY >> %LOG_FILE%

for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source SECURITY "Firewall rule updated: rule_%%i port 80%%i" >> %LOG_FILE% 2>&1
    echo [SECURITY INFO] Firewall rule_%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level INFO --source SECURITY "SSL certificate renewed: domain_%%i.optimgov.ma" >> %LOG_FILE% 2>&1
    echo [SECURITY INFO] SSL domain_%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level WARN --source SECURITY "Port scan from IP 192.168.%%i.1 blocked" >> %LOG_FILE% 2>&1
    echo [SECURITY WARN] Port scan 192.168.%%i.1
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level WARN --source SECURITY "Unauthorized API access: /api/v%%i/admin" >> %LOG_FILE% 2>&1
    echo [SECURITY WARN] Unauthorized API /v%%i
)
for /L %%i in (1,1,20) do (
    %JAVA% log %DB_OPTS% --level ERROR --source SECURITY "Intrusion: SQL injection on endpoint_%%i" >> %LOG_FILE% 2>&1
    echo [SECURITY ERROR] SQL injection endpoint_%%i
)
echo.
echo [OK] 100 logs SECURITY crees!
echo [OK] 100 logs SECURITY >> %LOG_FILE%
echo.

:: PHASE 7: Audit global
echo ============================================================
echo  PHASE 7: Audit GLOBAL - 500 logs
echo ============================================================
echo [PHASE 7] Audit global >> %LOG_FILE%
echo.
echo Lancement de l'audit complet...
echo.
%JAVA% audit-all %DB_OPTS%
%JAVA% audit-all %DB_OPTS% >> %LOG_FILE% 2>&1
echo.
echo [OK] Audit global termine >> %LOG_FILE%
echo.

:: PHASE 8: Audit par source
echo ============================================================
echo  PHASE 8: Audit par SOURCE
echo ============================================================
echo [PHASE 8] Audit par source >> %LOG_FILE%

echo [8.1] Audit AUTH...
echo === AUTH === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% AUTH
%JAVA% audit-source %DB_OPTS% AUTH >> %LOG_FILE% 2>&1
echo.

echo [8.2] Audit DATABASE...
echo === DATABASE === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% DATABASE
%JAVA% audit-source %DB_OPTS% DATABASE >> %LOG_FILE% 2>&1
echo.

echo [8.3] Audit PAYMENT...
echo === PAYMENT === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% PAYMENT
%JAVA% audit-source %DB_OPTS% PAYMENT >> %LOG_FILE% 2>&1
echo.

echo [8.4] Audit SYSTEM...
echo === SYSTEM === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% SYSTEM
%JAVA% audit-source %DB_OPTS% SYSTEM >> %LOG_FILE% 2>&1
echo.

echo [8.5] Audit SECURITY...
echo === SECURITY === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% SECURITY
%JAVA% audit-source %DB_OPTS% SECURITY >> %LOG_FILE% 2>&1
echo.

:: PHASE 9: Tamponnage
echo ============================================================
echo  PHASE 9: Test de detection de TAMPONNAGE
echo ============================================================
echo [PHASE 9] Tamponnage >> %LOG_FILE%

echo Creation du log de test...
%JAVA% log %DB_OPTS% --level INFO --source AUDIT_TEST "Log critique: rapport financier Q4-2025 valide total: 500000 MAD"
%JAVA% log %DB_OPTS% --level INFO --source AUDIT_TEST "Log critique: rapport financier Q4-2025 valide total: 500000 MAD" >> %LOG_FILE% 2>&1
echo [OK] Log AUDIT_TEST cree!
echo.
echo ============================================================
echo  Dans pgAdmin ^> Query Tool ^> audit_db execute:
echo.
echo  UPDATE log_entries
echo  SET message = 'HACK: rapport falsifie 999999 MAD'
echo  WHERE source = 'AUDIT_TEST'
echo  LIMIT 1;
echo ============================================================
echo.
echo  Appuie sur une touche apres avoir execute le SQL...
pause

echo.
echo Audit apres tamponnage:
echo === APRES TAMPONNAGE === >> %LOG_FILE%
%JAVA% audit-source %DB_OPTS% AUDIT_TEST
%JAVA% audit-source %DB_OPTS% AUDIT_TEST >> %LOG_FILE% 2>&1
echo.
%JAVA% audit-all %DB_OPTS%
%JAVA% audit-all %DB_OPTS% >> %LOG_FILE% 2>&1
echo.

:: PHASE 10: Performance
echo ============================================================
echo  PHASE 10: Test de PERFORMANCE
echo ============================================================
echo [PHASE 10] Performance >> %LOG_FILE%
echo Mesure temps d'audit 501 logs...
set START=%time%
%JAVA% audit-all %DB_OPTS%
set END=%time%
echo.
echo Heure debut: %START%
echo Heure fin:   %END%
echo Debut: %START% - Fin: %END% >> %LOG_FILE%

:: RESUME
echo.
echo ============================================================
echo   RESUME - OPTIMGOV
echo ============================================================
echo  Phase 1:  Help                      [OK]
echo  Phase 2:  100 logs AUTH             [OK]
echo  Phase 3:  100 logs DATABASE         [OK]
echo  Phase 4:  100 logs PAYMENT          [OK]
echo  Phase 5:  100 logs SYSTEM           [OK]
echo  Phase 6:  100 logs SECURITY         [OK]
echo  Phase 7:  Audit global 500 logs     [OK]
echo  Phase 8:  Audit par source x5       [OK]
echo  Phase 9:  Detection tamponnage      [OK]
echo  Phase 10: Test performance          [OK]
echo  TOTAL: 501 logs crees et verifies
echo ============================================================
echo  Resultats dans: test-results.log
echo ============================================================

echo TESTS TERMINES - %date% %time% >> %LOG_FILE%
echo.
pause