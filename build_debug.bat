@echo off
REM Windows CMD — JDK 17 or 21, Gradle 8.7, Android SDK Platform 35.
setlocal

where java >nul 2>nul || (echo ERROR: Java 17 or 21 is required.& exit /b 1)
where gradle >nul 2>nul || (echo ERROR: Gradle 8.7 is required.& exit /b 1)
if "%ANDROID_SDK_ROOT%"=="" if "%ANDROID_HOME%"=="" (
  echo ERROR: Set ANDROID_SDK_ROOT or ANDROID_HOME.
  exit /b 1
)

for /f "tokens=2" %%V in ('gradle --version ^| findstr /b /c:"Gradle "') do set GRADLE_VERSION=%%V
if not "%GRADLE_VERSION%"=="8.7" (
  echo ERROR: Expected Gradle 8.7, detected %GRADLE_VERSION%.
  exit /b 1
)

if "%ANDROID_SDK_ROOT%"=="" set ANDROID_SDK_ROOT=%ANDROID_HOME%
if not exist "%ANDROID_SDK_ROOT%\platforms\android-35\android.jar" (
  echo ERROR: Android SDK Platform 35 is missing.
  exit /b 1
)
if not exist "%ANDROID_SDK_ROOT%\build-tools\35.0.0" (
  echo ERROR: Android SDK Build Tools 35.0.0 are missing.
  exit /b 1
)

call gradle --no-daemon --max-workers=1 clean :app:assembleDebug
if errorlevel 1 exit /b %errorlevel%

if not exist "app\build\outputs\apk\debug\app-debug.apk" (
  echo ERROR: APK output not found.
  exit /b 1
)
echo APK created: app\build\outputs\apk\debug\app-debug.apk
