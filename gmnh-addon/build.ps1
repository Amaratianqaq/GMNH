param(
    [string]$Instance = 'D:\Game\PCL\.minecraft\versions\GMNH-1.21.1',
    [string]$Libs = 'D:\Game\PCL\.minecraft\libraries',
    [switch]$Install,
    [switch]$DeployToPack
)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$build = Join-Path $root 'build'
$stubOut = Join-Path $build 'stub-classes'
$classes = Join-Path $build 'classes'
$version = '0.1.0'
$jarName = "gmnh-addon-$version.jar"
$jarPath = Join-Path $build $jarName

if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force -Path $stubOut, $classes | Out-Null

Add-Type -AssemblyName System.IO.Compression.FileSystem

# Extract ModularUI (jarjar'd inside GTCEu) for compile-time API access.
$gtJar = Get-ChildItem (Join-Path $Instance 'mods') -Filter 'gtceu-*.jar' | Select-Object -First 1
if (-not $gtJar) { throw 'GTCEu jar not found in instance mods' }
$jarjarOut = Join-Path $build 'jarjar'
New-Item -ItemType Directory -Force -Path $jarjarOut | Out-Null
$zip = [System.IO.Compression.ZipFile]::OpenRead($gtJar.FullName)
try {
    $entries = $zip.Entries | Where-Object { $_.FullName -like 'META-INF/jarjar/*.jar' }
    if (-not $entries) { throw 'jarjar entries not found in GTCEu jar' }
    foreach ($entry in $entries) {
        $target = Join-Path $jarjarOut ([System.IO.Path]::GetFileName($entry.FullName))
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
        Write-Host "extracted jarjar: $([System.IO.Path]::GetFileName($entry.FullName))"
    }
} finally {
    $zip.Dispose()
}

# Extract JourneyMap API v2 (jarjar'd inside the mod jar) for compile-time access.
$jma = @(Get-ChildItem -LiteralPath (Join-Path $Instance 'mods') | Where-Object { $_.Name -like '*journey*' })
$jmJar = $jma[0]
if ($jmJar) {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($jmJar.FullName)
    try {
        $entries = $zip.Entries | Where-Object { $_.FullName -like 'META-INF/jarjar/*.jar' }
        foreach ($entry in $entries) {
            $target = Join-Path $jarjarOut ([System.IO.Path]::GetFileName($entry.FullName))
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $target, $true)
            Write-Host "extracted journeyjar: $([System.IO.Path]::GetFileName($entry.FullName))"
        }
    } finally {
        $zip.Dispose()
    }
}

$cpParts = New-Object System.Collections.Generic.List[string]
$cpParts.Add($stubOut)
$cpParts.Add((Join-Path $Libs 'net\neoforged\neoforge\21.1.268\neoforge-21.1.268-client.jar'))
$cpParts.Add((Join-Path $Libs 'net\neoforged\neoforge\21.1.268\neoforge-21.1.268-universal.jar'))
$cpParts.Add((Join-Path $Libs 'net\minecraft\client\1.21.1-20240808.144430\client-1.21.1-20240808.144430-srg.jar'))
Get-ChildItem $jarjarOut -Filter '*.jar' | ForEach-Object { $cpParts.Add($_.FullName) }
Get-Content (Join-Path $root 'lib-classpath.txt') | Where-Object { $_.Trim() -ne '' } | ForEach-Object {
    $full = Join-Path $Libs $_.Trim()
    if (Test-Path $full) { $cpParts.Add($full) }
}
Get-ChildItem (Join-Path $Instance 'mods') -Filter '*.jar' | ForEach-Object { $cpParts.Add($_.FullName) }
$cp = (($cpParts | Select-Object -Unique) | ForEach-Object { $_.Replace('\', '/') }) -join ';'
Write-Host "classpath entries: $($cpParts.Count)"

# 1) compile the compile-only ProspectorMode stub
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$stubArgs = Join-Path $build 'stub-args.txt'
$stubLines = @(
    '-encoding', 'UTF-8', '-proc:none', '--release', '21',
    '-d', "`"$($stubOut.Replace('\', '/'))`"",
    '-cp', "`"$cp`"",
    "`"$((Join-Path $root 'src\main\java-stub\com\gregtechceu\gtceu\api\item\component\prospector\ProspectorMode.java').Replace('\', '/'))`""
)
[System.IO.File]::WriteAllLines($stubArgs, $stubLines, $utf8NoBom)
& javac '-J-Duser.language=en' '-J-Duser.country=US' "@$stubArgs"
if ($LASTEXITCODE -ne 0) { throw "stub compilation failed ($LASTEXITCODE)" }

# 2) compile the addon against the stub (stub first => widened ctor is visible)
$sources = Get-ChildItem (Join-Path $root 'src\main\java') -Recurse -Filter '*.java' | ForEach-Object { "`"$($_.FullName.Replace('\', '/'))`"" }
$compArgs = Join-Path $build 'compile-args.txt'
$compLines = @(
    '-encoding', 'UTF-8', '-proc:none', '-parameters', '--release', '21',
    '-d', "`"$($classes.Replace('\', '/'))`"",
    '-cp', "`"$cp`""
) + $sources
[System.IO.File]::WriteAllLines($compArgs, $compLines, $utf8NoBom)
& javac '-J-Duser.language=en' '-J-Duser.country=US' "@$compArgs"
if ($LASTEXITCODE -ne 0) { throw "addon compilation failed ($LASTEXITCODE)" }

# 3) resources + package
Copy-Item -Recurse -Force (Join-Path $root 'src\main\resources\*') $classes
& jar --create --file $jarPath -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed ($LASTEXITCODE)" }

$hash = (Get-FileHash -Algorithm SHA256 $jarPath).Hash
Write-Host "built: $jarPath ($((Get-Item $jarPath).Length) bytes) sha256=$hash"

if ($DeployToPack) {
    $dest = Join-Path $root '..\gmnh-modpack\addon'
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Copy-Item -Force $jarPath (Join-Path $dest $jarName)
    Write-Host "copied to $dest"
}
if ($Install) {
    $dest = Join-Path $Instance 'mods'
    Copy-Item -Force $jarPath (Join-Path $dest $jarName)
    Write-Host "installed to $dest"
}
