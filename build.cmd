@echo off
REM ModernWarfare build script. Needs JDK 21 or later (uses the portable JDK 25 under C:\tools).
REM NOTE: keep this file ASCII-only - cmd.exe reads it in the OEM codepage.
if not defined MW_JDK set "MW_JDK=C:\tools\jdk-25.0.4+7"
if not defined MW_MVN set "MW_MVN=C:\tools\apache-maven-3.9.16\bin\mvn.cmd"
set "JAVA_HOME=%MW_JDK%"
if not exist "%JAVA_HOME%\bin\javac.exe" ( echo [ERROR] JDK 25 not found at %JAVA_HOME% & exit /b 1 )
if not exist "%MW_MVN%" ( echo [ERROR] Maven not found at %MW_MVN% & exit /b 1 )
if not exist "%~dp0src\main\resources\ModernWarfare-ResourcePack.zip" ( echo [ERROR] Resource pack not found. Run: python tools/build.py --no-preview & exit /b 1 )
pushd "%~dp0"
call "%MW_MVN%" -q clean package %*
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%
