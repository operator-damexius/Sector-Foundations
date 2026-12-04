$modDir = Split-Path -Parent $PSScriptRoot
$gameDir = Split-Path -Parent (Split-Path -Parent $modDir)
$outDir = "$modDir\build\classes"
$jarPath = "$modDir\jars\Sector_Foundations.jar"

# Remove old jar
if (Test-Path -LiteralPath $jarPath) { Remove-Item -LiteralPath $jarPath -Force }

# Create manifest
$manifest = "$modDir\build\manifest.mf"
"Manifest-Version: 1.0`n" | Out-File -FilePath $manifest -Encoding ascii

# Create jar using jar.exe
$jar = Join-Path (Split-Path -Parent (Get-Command javac).Source) "jar.exe"
& $jar cfm $jarPath $manifest -C $outDir data 2>&1
if ($LASTEXITCODE -eq 0) { Write-Host "JAR CREATED SUCCESSFULLY" } else { Write-Host "JAR CREATION FAILED" }

# Verify
Get-Item -LiteralPath $jarPath | Select-Object Name, Length
