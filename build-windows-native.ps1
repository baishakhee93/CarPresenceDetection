$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
cmake -S native/uvc/windows -B native/uvc/build-win -A x64
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
cmake --build native/uvc/build-win --config Release
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Copy-Item native/uvc/build-win/Release/carvision_camera.dll native/runtime/windows-x64/ -Force
Write-Host "Camera native DLL built. Run .\gradlew.bat :composeApp:run"
