@echo off
rem Doble clic para compilar en Windows. Necesita Android Studio (o JDK 17 + Android SDK).
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined ANDROID_HOME if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
call gradlew.bat assembleDebug --no-daemon
if errorlevel 1 ( echo. & echo La compilacion fallo. Copia el texto de arriba. & pause & exit /b 1 )
echo.
echo Listo: app\build\outputs\apk\debug\app-debug.apk
explorer "app\build\outputs\apk\debug"
pause
