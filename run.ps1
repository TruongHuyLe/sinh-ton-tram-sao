[CmdletBinding(DefaultParameterSetName = 'Play')]
param(
    [Parameter(Mandatory, ParameterSetName = 'Check')][switch] $Check,
    [Parameter(Mandatory, ParameterSetName = 'Build')][switch] $BuildOnly,
    [Parameter(Mandatory, ParameterSetName = 'Package')][switch] $Package
)

$ErrorActionPreference = 'Stop'

function Find-JdkTool([string] $Name) {
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME "bin/$Name.exe"
        if (Test-Path -LiteralPath $candidate -PathType Leaf) { return $candidate }
    }
    $tool = Get-Command "$Name.exe" -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($tool) { return $tool.Source }
    throw "JDK 17 or newer required. Set JAVA_HOME or add $Name to PATH."
}

function New-AppIcon([string] $SourcePng, [string] $OutIco) {
    Add-Type -AssemblyName System.Drawing
    $src = [System.Drawing.Image]::FromFile($SourcePng)
    try {
        $size = 256
        $bmp = New-Object System.Drawing.Bitmap($size, $size)
        try {
            $g = [System.Drawing.Graphics]::FromImage($bmp)
            try {
                $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
                $minDim = [Math]::Min($src.Width, $src.Height)
                $sx = [int](($src.Width - $minDim) / 2)
                $sy = [int](($src.Height - $minDim) / 2)
                $srcRect = New-Object System.Drawing.Rectangle($sx, $sy, $minDim, $minDim)
                $dstRect = New-Object System.Drawing.Rectangle(0, 0, $size, $size)
                $g.DrawImage($src, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
            } finally {
                $g.Dispose()
            }
            $pngStream = New-Object System.IO.MemoryStream
            try {
                $bmp.Save($pngStream, [System.Drawing.Imaging.ImageFormat]::Png)
                $pngBytes = $pngStream.ToArray()
                $fs = [System.IO.File]::Open($OutIco, [System.IO.FileMode]::Create)
                $bw = New-Object System.IO.BinaryWriter($fs)
                try {
                    # ICO header + single 256x256 PNG image entry
                    $bw.Write([uint16]0)
                    $bw.Write([uint16]1)
                    $bw.Write([uint16]1)
                    $bw.Write([byte]0)
                    $bw.Write([byte]0)
                    $bw.Write([byte]0)
                    $bw.Write([byte]0)
                    $bw.Write([uint16]1)
                    $bw.Write([uint16]32)
                    $bw.Write([uint32]$pngBytes.Length)
                    $bw.Write([uint32]22)
                    $bw.Write($pngBytes)
                } finally {
                    $bw.Dispose()
                    $fs.Dispose()
                }
            } finally {
                $pngStream.Dispose()
            }
        } finally {
            $bmp.Dispose()
        }
    } finally {
        $src.Dispose()
    }
}

$javac = Find-JdkTool 'javac'
$java = Join-Path (Split-Path -Parent $javac) 'java.exe'
$jarTool = Join-Path (Split-Path -Parent $javac) 'jar.exe'
if (-not (Test-Path -LiteralPath $jarTool)) { $jarTool = Find-JdkTool 'jar' }

$build = Join-Path $PSScriptRoot 'build'
$classes = Join-Path $build 'classes'
$artifact = Join-Path $build 'SinhTonTramSao.jar'
$source = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src') -Filter '*.java' -Recurse |
    ForEach-Object FullName
$null = New-Item -ItemType Directory -Force -Path $classes
$buildFolder = Get-Item -LiteralPath $build
$classFolder = Get-Item -LiteralPath $classes
if ($classFolder.FullName -ne (Join-Path $buildFolder.FullName 'classes') -or
    $buildFolder.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) -or
    $classFolder.Attributes.HasFlag([IO.FileAttributes]::ReparsePoint)) {
    throw 'Unexpected class output directory.'
}
foreach ($oldClass in Get-ChildItem -LiteralPath $classFolder.FullName -Recurse -File -Filter '*.class') {
    Remove-Item -LiteralPath $oldClass.FullName -Force
}
& $javac --release 17 -encoding UTF-8 -Xlint:all -d $classes @source
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'src/tramsao/station-hero.png') -Destination (Join-Path $classes 'tramsao/station-hero.png')
$musicDest = Join-Path $classes 'tramsao/music'
$null = New-Item -ItemType Directory -Force -Path $musicDest
Copy-Item -Path (Join-Path $PSScriptRoot 'src/tramsao/music/*') -Destination $musicDest -Force
& $jarTool "-J-Djava.io.tmpdir=$build" --create --file $artifact --main-class tramsao.GameApp -C $classes tramsao
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Output "Built $artifact"

if ($Check) {
    $checks = Join-Path $build 'checks'
    $null = New-Item -ItemType Directory -Force -Path $checks
    $testSource = Join-Path $PSScriptRoot 'test/tramsao/GameCheck.java'
    & $javac --release 17 -encoding UTF-8 -Xlint:all -cp $classes -d $checks $testSource
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $java -cp "$classes;$checks" tramsao.GameCheck $build
    exit $LASTEXITCODE
}

if ($Package) {
    $jpackage = Join-Path (Split-Path -Parent $javac) 'jpackage.exe'
    if (-not (Test-Path -LiteralPath $jpackage)) { $jpackage = Find-JdkTool 'jpackage' }

    $stage = Join-Path $build 'package-input'
    $temp = Join-Path $build 'jpackage-temp'
    $dist = Join-Path $PSScriptRoot 'dist'
    $appDir = Join-Path $dist 'SinhTonTramSao'
    $zipPath = Join-Path $dist 'SinhTonTramSao-Windows-x64.zip'
    $iconPath = Join-Path $build 'tramsao.ico'

    if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage -Recurse -Force }
    if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp -Recurse -Force }
    if (Test-Path -LiteralPath $appDir) { Remove-Item -LiteralPath $appDir -Recurse -Force }
    if (Test-Path -LiteralPath $zipPath) { Remove-Item -LiteralPath $zipPath -Force }
    $null = New-Item -ItemType Directory -Force -Path $stage, $temp, $dist

    Copy-Item -LiteralPath $artifact -Destination $stage
    $lib = Join-Path $PSScriptRoot 'lib'
    if (Test-Path -LiteralPath $lib) {
        Copy-Item -Path (Join-Path $lib '*') -Destination $stage -Force -ErrorAction SilentlyContinue
    }
    New-AppIcon (Join-Path $PSScriptRoot 'src/tramsao/station-hero.png') $iconPath

    & $jpackage `
        --type app-image `
        --name 'SinhTonTramSao' `
        --app-version '1.0.0' `
        --description 'Sinh Ton Tram Sao - Star Station Survival' `
        --vendor 'SinhTonTramSao' `
        --input $stage `
        --main-jar 'SinhTonTramSao.jar' `
        --main-class 'tramsao.GameApp' `
        --icon $iconPath `
        --dest $dist `
        --temp $temp `
        --add-modules 'java.base,java.desktop,java.management,java.naming,java.prefs,java.security.jgss,java.sql,jdk.crypto.ec' `
        --jlink-options '--strip-debug --no-man-pages --no-header-files --compress=zip-6' `
        --java-options '-Djava.library.path=$APPDIR'
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Compress-Archive -Path $appDir -DestinationPath $zipPath -CompressionLevel Optimal -Force
    Write-Output "Packaged EXE: $(Join-Path $appDir 'SinhTonTramSao.exe')"
    Write-Output "Packaged ZIP: $zipPath"
    exit 0
}

if (-not $BuildOnly) {
    $lib = Join-Path $PSScriptRoot 'lib'
    & $java "-Djava.library.path=$lib" -cp "$artifact;$lib/*" tramsao.GameApp
    exit $LASTEXITCODE
}
