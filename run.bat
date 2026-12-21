@ECHO OFF
SETLOCAL
cd /d "%~dp0"

echo Thu muc chay: "%CD%"
if not exist "Config.properties" (
    echo Khong tim thay "%CD%\Config.properties".
    echo Hay dat Config.properties cung thu muc voi run.bat.
    PAUSE
    exit /b 1
)

set "JAVAC_EXE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
if not defined JAVAC_EXE if exist "C:\Program Files\Java\jdk-27.0.1.1\bin\javac.exe" set "JAVAC_EXE=C:\Program Files\Java\jdk-27.0.1.1\bin\javac.exe"
if not defined JAVAC_EXE for %%J in (javac.exe) do set "JAVAC_EXE=%%~$PATH:J"

if not defined JAVAC_EXE (
    echo Khong tim thay javac. Hay cai JDK 27 hoac cau hinh JAVA_HOME.
    PAUSE
    exit /b 1
)

for %%J in ("%JAVAC_EXE%") do set "JAVA_EXE=%%~dpJjava.exe"
if not exist "%JAVA_EXE%" (
    echo Khong tim thay java.exe ben canh "%JAVAC_EXE%".
    PAUSE
    exit /b 1
)

echo Dang bien dich toan bo ma nguon trong thu muc src...
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0compile-src.ps1" -JavacPath "%JAVAC_EXE%"
if errorlevel 1 (
    echo.
    echo Bien dich ma nguon that bai. Khong khoi dong server.
    PAUSE
    exit /b 1
)

echo Dang khoi dong bang: "%JAVA_EXE%"
"%JAVA_EXE%" -server -Dfile.encoding=UTF-8 -cp "build\run-classes;lib\*" nro.models.server.ServerManager
if errorlevel 1 (
    echo.
    echo Game da thoat voi ma loi %errorlevel%.
)
PAUSE
