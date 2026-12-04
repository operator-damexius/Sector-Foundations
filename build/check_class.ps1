Add-Type -AssemblyName System.IO.Compression.FileSystem
$modDir = Split-Path -Parent $PSScriptRoot
$gameDir = Split-Path -Parent (Split-Path -Parent $modDir)
$apiJar = Join-Path $gameDir 'starsector-core\starfarer.api.jar'
$z = [System.IO.Compression.ZipFile]::OpenRead($apiJar)
$matches = $z.Entries | Where-Object { $_.FullName -like '*PlanetaryShield*' } | Select-Object -ExpandProperty FullName
$matches | Sort-Object
$z.Dispose()
