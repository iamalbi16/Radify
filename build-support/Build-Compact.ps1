# Local Radify Core build for 64-bit Windows. No upload, ADB or device installation.
[CmdletBinding()]
param([switch]$CheckOnly, [switch]$RunTests, [string]$CacheDirectory)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Set-Location -LiteralPath $project
$commit = 'c6480deedefadfeb2a8c5af103b164a5e227c58e'
$cache = if ($CacheDirectory) { [IO.Path]::GetFullPath($CacheDirectory) } else { Join-Path $env:LOCALAPPDATA 'RadifyCompact' }
$gitHome = Join-Path $cache "source-$commit"
$sdk = Join-Path $cache 'sdk'
$jdk = Join-Path $cache 'java'
$packages = @('platforms;android-36','build-tools;35.0.0','build-tools;36.0.0','ndk;29.0.13113456','cmake;3.31.6','platform-tools')
$modules = @('taglib','ffMetadataEx','innertubex')
function Confirm-Exit([string]$step) {
    if ($LASTEXITCODE -ne 0) { throw "$step failed with exit code $LASTEXITCODE." }
}
function Confirm-Hash([string]$path,[string]$digest,[string]$method='SHA256') {
    if ((Get-FileHash -LiteralPath $path -Algorithm $method).Hash -ne $digest) {
        throw "Checksum mismatch for $path. Do not run this file."
    }
}
function Get-VerifiedArchive([string]$url,[string]$name,[string]$digest,[string]$method='SHA256') {
    $dest = Join-Path $cache $name
    if (!$digest -or $digest -notmatch '^([0-9a-f]{64}|[0-9a-f]{40})$') { throw "Missing archive checksum for $name" }
    if (!(Test-Path -LiteralPath $dest) -or (Get-FileHash -LiteralPath $dest -Algorithm $method).Hash -ne $digest) {
        Write-Host "Downloading $name"
        & curl.exe --fail --location --show-error --silent --retry 3 --proto '=https' --output $dest $url
        Confirm-Exit "Download of $name"
    }
    Confirm-Hash $dest $digest $method
    return $dest
}
function Test-Java21([string]$homePath) {
    if (!$homePath -or !(Test-Path -LiteralPath "$homePath\bin\javac.exe") -or !(Test-Path -LiteralPath "$homePath\release")) { return $false }
    return [bool](Select-String -LiteralPath "$homePath\release" -Pattern '^JAVA_VERSION="21[."]' -Quiet)
}
function Find-LocalJava {
    foreach ($candidate in @($env:JAVA_HOME, "$env:ProgramFiles\Android\Android Studio\jbr")) {
        if (Test-Java21 $candidate) { return $candidate }
    }
    $javac = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($javac) {
        $candidate = Split-Path (Split-Path $javac.Source)
        if (Test-Java21 $candidate) { return $candidate }
    }
    foreach ($mask in @("$jdk\jdk-21*", "$env:USERPROFILE\.jdks\*","$env:ProgramFiles\Java\jdk-21*","$env:ProgramFiles\Eclipse Adoptium\jdk-21*")) {
        foreach ($item in Get-ChildItem -Path $mask -Directory -ErrorAction SilentlyContinue) {
            if (Test-Java21 $item.FullName) { return $item.FullName }
        }
    }
}
function Test-Module([string]$name) {
    $files = switch ($name) {
        'innertubex' { 'src\commonMain\kotlin\com\metrolist\innertubex\sabr\SabrAudioStream.kt' }
        'taglib' {
            'build.gradle.kts'
            'src\main\cpp\taglib\CMakeLists.txt'
            'src\main\cpp\taglib\3rdparty\utfcpp\source\utf8.h'
        }
        'ffMetadataEx' { 'build.gradle.kts', 'src\main\cpp\CMakeLists.txt' }
    }
    foreach ($file in $files) {
        if (!(Test-Path -LiteralPath "$project\$name\$file" -PathType Leaf)) { return $false }
    }
    return $true
}
Confirm-Hash "$project\gradle\wrapper\gradle-wrapper.jar" '76805E32C009C0CF0DD5D206BDDC9FB22EA42E84DB904B764F3047DE095493F3'
$javaHome = Find-LocalJava
$missing = @($modules | Where-Object { !(Test-Module $_) })
Write-Host "Source revision $commit. Modules needed: $(if ($missing.Count) { $missing -join ', ' } else { 'none' })"
Write-Host "Build target dev.radify.android.compact, version 0.14.0, Core release."
if ($CheckOnly) {
    Write-Host "JDK 21 detected: $([bool]$javaHome)"
    Write-Host "Required Android components: $($packages -join ', ')"
    return
}
if (!(Get-Command curl.exe -ErrorAction SilentlyContinue)) { throw 'Windows curl.exe is required.' }
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
New-Item -ItemType Directory -Path $cache -Force | Out-Null
if (!$javaHome) {
    $versions = Invoke-RestMethod -Uri 'https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse'
    $pkg = @($versions)[0].binary.package
    $zip = Get-VerifiedArchive $pkg.link 'jdk-21.zip' $pkg.checksum
    Expand-Archive -LiteralPath $zip -DestinationPath $jdk -Force
    $javaHome = Find-LocalJava
    if (!$javaHome) { throw 'JDK 21 could not be located after extraction.' }
}
$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$env:Path"
if ($missing.Count -gt 0) {
    $git = (Get-Command git.exe -ErrorAction SilentlyContinue).Source
    if (!$git) {
        $git = Join-Path $cache 'mingit\cmd\git.exe'
        if (!(Test-Path -LiteralPath $git)) {
            $release = Invoke-RestMethod -Uri 'https://api.github.com/repos/git-for-windows/git/releases/latest'
            $asset = $release.assets | Where-Object { $_.name -match '^MinGit-[0-9.]+-64-bit\.zip$' } | Select-Object -First 1
            if (!$asset.digest) { throw 'MinGit checksum unavailable. Install Git for Windows and run this again.' }
            $zip = Get-VerifiedArchive $asset.browser_download_url $asset.name ($asset.digest -replace '^sha256:','')
            Expand-Archive -LiteralPath $zip -DestinationPath "$cache\mingit" -Force
        }
    }
    if (!(Test-Path -LiteralPath "$gitHome\.git")) {
        & $git init --quiet $gitHome
        Confirm-Exit 'Create the dependency checkout'
    }
    $head = & $git -C $gitHome rev-parse --verify --quiet HEAD
    if ($head -ne $commit) {
        & $git -C $gitHome fetch --depth=1 'https://github.com/ItzSkyeYT/InterTune.git' $commit
        Confirm-Exit 'Fetch pinned InterTune commit'
        & $git -C $gitHome checkout --detach $commit
        Confirm-Exit 'Select pinned source'
    }
    & $git -C $gitHome submodule update --init --recursive --jobs 3 -- $modules
    Confirm-Exit 'Download pinned native and network dependencies'
    $status = @(& $git -C $gitHome submodule status --recursive)
    Confirm-Exit 'Check submodule revisions'
    if (!$status.Count -or ($status | Where-Object { $_ -match '^[-+U]' })) { throw 'Incomplete or mismatched submodules.' }
    foreach ($name in $missing) {
        $target = Join-Path $project $name
        if ((Test-Path -LiteralPath $target) -and (Get-ChildItem -LiteralPath $target -Force | Select-Object -First 1)) {
            throw "Existing incomplete module $target was left untouched. Extract a fresh source copy."
        }
        & robocopy.exe "$gitHome\$name" $target /E /XD .git /XF .git /R:1 /W:1 /NJH /NJS /NFL /NDL /NP
        if ($LASTEXITCODE -ge 8) { throw "Copy failed for $name." }
        if (!(Test-Module $name)) { throw "Missing files in $name." }
    }
}
if ($env:ANDROID_HOME -and (Test-Path "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat")) {
    $sdk = $env:ANDROID_HOME
} elseif (Test-Path "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat") {
    $sdk = "$env:LOCALAPPDATA\Android\Sdk"
}
$manager = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
if (!(Test-Path -LiteralPath $manager)) {
    $zip = Get-VerifiedArchive 'https://dl.google.com/android/repository/commandlinetools-win-13114758_latest.zip' 'sdk-tools-19.zip' '54a582f3bf73e04253602f2d1c80bd5868aac115' 'SHA1'
    Expand-Archive -LiteralPath $zip -DestinationPath "$cache\platform-setup" -Force
    & robocopy.exe "$cache\platform-setup\cmdline-tools" "$sdk\cmdline-tools\latest" /E /R:1 /W:1 /NJH /NJS /NFL /NDL /NP
    if ($LASTEXITCODE -ge 8) { throw 'Android command line tools extraction failed.' }
}
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
Write-Host 'Review any Android SDK license prompts in this window.'
& $manager "--sdk_root=$sdk" '--channel=3' '--install' $packages
Confirm-Exit 'Android components'
$gradleFlags = @('-PcompactLocal=true','-PreleaseAppSuffix=.compact','--no-configuration-cache','--max-workers=3','--stacktrace')
if ($RunTests) {
    & "$project\gradlew.bat" ':app:testCoreDebugUnitTest' @gradleFlags
    Confirm-Exit 'Unit tests'
}
& "$project\gradlew.bat" ':app:assembleCoreRelease' @gradleFlags
Confirm-Exit 'Compile and sign the APK'
$apk = Get-ChildItem -LiteralPath "$project\app\build\outputs\apk\core\release" -Filter '*.apk' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (!$apk) { throw 'Gradle did not produce a Core APK.' }
& "$sdk\build-tools\36.0.0\apksigner.bat" verify --verbose $apk.FullName
Confirm-Exit 'Signature verification'
$info = & "$sdk\build-tools\36.0.0\aapt.exe" dump badging $apk.FullName
Confirm-Exit 'Read APK identity'
if ($info[0] -notmatch "^package: name='dev\.radify\.android\.compact' versionCode='111' versionName='0\.14\.0'") {
    throw 'Unexpected Compact package or version.'
}
if ($info -notcontains "application-label:'Radify'" -or ($info -match '^application-debuggable')) {
    throw 'Expected a Radify release build.'
}
$out = Join-Path $project 'Radify-0.14.0-Compact.apk'
Copy-Item -LiteralPath $apk.FullName -Destination $out
Write-Host "Verified APK: $out"
Get-FileHash -LiteralPath $out -Algorithm SHA256 | Format-List
exit 0
