# Compatible avec Windows PowerShell 5.1 et PowerShell 7.
[CmdletBinding()]
param([string]$Jdk = $env:JAVA_HOME, [switch]$Offline)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $prism = Join-Path $env:APPDATA 'PrismLauncher\java\java-runtime-epsilon'
    if (!$Jdk -and (Test-Path "$prism/bin/javac.exe")) { $Jdk = $prism }
    if ($Jdk) { $env:Path = "$Jdk\bin;$env:Path" }
    $compiler = & javac -version
    if ($compiler -notmatch 'javac (\d+)' -or [int]$Matches[1] -lt 25) {
        throw 'JDK 25 requis. Utiliser .\build.ps1 -Jdk C:\chemin\jdk-25'
    }
    function Check-Process([string]$Step) {
        if ($LASTEXITCODE -ne 0) { throw "Echec : $Step" }
    }
    $src = 'src/main/java/fr/raccourcichat'
    $versions = Get-Content versions.json -Encoding UTF8 -Raw | ConvertFrom-Json
    $meta = Get-Content src/main/resources/fabric.mod.json -Encoding UTF8 -Raw | ConvertFrom-Json
    $lock = Get-Content dependencies.lock.json -Encoding UTF8 -Raw | ConvertFrom-Json
    $targets = @($versions.PSObject.Properties.Name)
    if (Compare-Object $targets $meta.depends.minecraft) { throw 'Liste Minecraft incoherente' }
    $cache = 'build/cache'
    $out = 'build/classes'
    $pkg = 'fr/raccourcichat'
    New-Item -ItemType Directory -Force -Path $cache,'build/tools','build/libs',"$out/$pkg" | Out-Null
    Write-Host "Verification des dependances ($compiler)"
    foreach ($dep in $lock.PSObject.Properties) {
        $file = "$cache/$($dep.Name)"
        if (!(Test-Path $file)) {
            if ($Offline) { throw "Manquant : $file" }
            Write-Host "Telechargement $($dep.Name)"
            curl.exe --fail --silent --show-error --location --retry 3 $dep.Value.url -o "$file.part"
            Check-Process $file
            if ((Get-FileHash "$file.part" -Algorithm SHA256).Hash -ne $dep.Value.sha256) { throw "SHA256 : $file" }
            Move-Item -LiteralPath "$file.part" -Destination $file
        } elseif ((Get-FileHash $file -Algorithm SHA256).Hash -ne $dep.Value.sha256) {
            throw "SHA256 incorrect : $file. Supprimer ce fichier et relancer."
        }
    }
    $libs = @(Get-ChildItem "$cache/lib-*.jar" | ForEach-Object FullName) -join ';'
    $common = "$cache/loader.jar;$libs"
    $flags = @('-proc:none','-encoding','UTF-8','--release','21','-J-XX:ActiveProcessorCount=4')
    javac -proc:none -cp "$cache/tiny.jar" -d build/tools tools/Remap.java
    Check-Process 'Tiny Remapper'
    javac @flags -d $out "$src/Messages.java"
    Check-Process 'Messages'
    $groups = @{}
    $paths = @{}
    foreach ($v in $targets) {
        $variant = $versions.$v.adapter
        $dir = "build/targets/$v"
        New-Item -ItemType Directory -Force "$dir/api" | Out-Null
        $mc = "$cache/mc-$v.jar"
        if ($v -like '1.21.*') {
            $mapped = "$cache/mapped-$v.jar"
            if (!(Test-Path $mapped)) {
                java -Xmx1G -XX:ActiveProcessorCount=4 -cp "$cache/tiny.jar;build/tools" Remap $mc "$cache/inter-$v.jar" $mapped
                Check-Process "Remap $v"
            }
            $mc = $mapped
        }
        $zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path "$cache/api-$v.jar").Path)
        try {
            $apiPaths = foreach ($entry in $zip.Entries) {
                if ($entry.Name -match '^fabric-(api-base|key-binding-api-v1|key-mapping-api-v1|lifecycle-events-v1)-.*\.jar$') {
                    $dest = Join-Path (Resolve-Path "$dir/api").Path $entry.Name
                    [IO.Compression.ZipFileExtensions]::ExtractToFile($entry,$dest,$true)
                    $dest
                }
            }
        } finally { $zip.Dispose() }
        if ($apiPaths.Count -lt 3) { throw "API incomplete $v" }
        $paths[$v] = "$common;$mc;" + ($apiPaths -join ';')
        Write-Host "Minecraft $v / Fabric API $($versions.$v.fabricApi) / $variant"
        javac @flags -cp "$out;$($paths[$v])" -d $dir "$src/$variant.java"
        Check-Process "Adaptateur $v"
        $files = @(Get-ChildItem "$dir/$pkg/$variant*.class" | Sort-Object Name)
        $signature = ($files | ForEach-Object { (Get-FileHash $_.FullName).Hash }) -join ','
        if ($groups.ContainsKey($variant) -and $signature -ne $groups[$variant]) {
            throw "Code binaire different pour $v. Separer le groupe $variant."
        }
        $groups[$variant] = $signature
        $files | Copy-Item -Destination "$out/$pkg/"
    }
    javac @flags -cp "$out;$common" -d $out "$src/RaccourciChat.java"
    Check-Process 'Point entree'
    $jar = "build/libs/RaccourciChat-$($meta.version)-fabric.jar"
    jar --create --file $jar -C $out . -C src/main/resources .
    Check-Process 'JAR'
    javac @flags -cp "$jar;$common" -d build/tests src/test/java/fr/raccourcichat/Test.java
    Check-Process 'Tests'
    foreach ($v in $targets) {
        java -ea -Xverify:all -cp "build/tests;$jar;$($paths[$v])" fr.raccourcichat.Test $versions.$v.adapter $v $versions.$v.fabricApi $versions.$v.java
        Check-Process "Test $v"
        Write-Host "OK $v"
    }
    Write-Host "Termine : $jar"
} finally { Pop-Location }

