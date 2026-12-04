$modDir = Split-Path -Parent $PSScriptRoot
$gameDir = Split-Path -Parent (Split-Path -Parent $modDir)
$srcDir = "$modDir\src\data\scripts"
$outDir = "$modDir\build\classes"
$cp = "$gameDir\starsector-core\starfarer.api.jar;$gameDir\mods\LunaLib\jars\LunaLib.jar;$gameDir\mods\LazyLib\jars\LazyLib.jar;$gameDir\mods\LazyLib\jars\internal\Kotlin-Runtime.jar;$gameDir\mods\MagicLib\jars\MagicLib.jar;$gameDir\starsector-core\log4j-1.2.9.jar;$gameDir\starsector-core\json.jar;$gameDir\mods\NativeUI\jars\main\native_ui.jar;$gameDir\mods\NativeUI\jars\libs\RolflectionLib.jar"

$files = Get-ChildItem -Path $srcDir -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
Write-Host "Found $($files.Count) .java files"

if (Test-Path -LiteralPath $outDir) { Remove-Item -LiteralPath $outDir -Recurse -Force }
New-Item -ItemType Directory -Path $outDir -Force | Out-Null

& javac --release 8 -encoding UTF-8 -cp $cp -d $outDir $files 2>&1
if ($LASTEXITCODE -eq 0) { Write-Host "COMPILATION SUCCESS" } else { Write-Host "COMPILATION FAILED" }