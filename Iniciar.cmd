@echo off
cd /d "%~dp0"
setlocal
set "JAVA=java.exe"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
for /d %%D in ("%USERPROFILE%\.jdks\temurin-21*") do if exist "%%D\bin\java.exe" set "JAVA=%%D\bin\java.exe"
"%JAVA%" Iniciar.java
pause
