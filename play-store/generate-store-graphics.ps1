$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
if (-not (Test-Path $chrome)) {
    $chrome = "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
}
if (-not (Test-Path $chrome)) { throw "Chrome or Edge not found." }

$html = Join-Path $scriptDir "store-graphics.html"
$uriBase = "file:///" + ($html -replace '\\', '/' -replace ' ', '%20')
$tmpProfile = Join-Path $env:TEMP "chrome_store_gfx_$(Get-Random)"
New-Item -ItemType Directory -Force -Path $tmpProfile | Out-Null

$jobs = @(
    @{ Mode = "icon";    W = 512;  H = 512; File = "app-icon-512x512.png" },
    @{ Mode = "feature"; W = 1024; H = 500; File = "feature-graphic-1024x500.png" }
)

try {
    foreach ($j in $jobs) {
        $outPath = Join-Path $scriptDir $j.File
        if (Test-Path $outPath) { Remove-Item $outPath -Force }
        $url = "${uriBase}?mode=$($j.Mode)"
        $args = @(
            "--headless=new",
            "--disable-gpu",
            "--no-sandbox",
            "--hide-scrollbars",
            "--force-device-scale-factor=1",
            "--window-size=$($j.W),$($j.H)",
            "--user-data-dir=`"$tmpProfile`"",
            "--screenshot=`"$outPath`"",
            "`"$url`""
        )
        $proc = Start-Process -FilePath $chrome -ArgumentList $args -NoNewWindow -PassThru -Wait
        if (-not (Test-Path $outPath)) { throw "Failed to render $($j.File) (exit $($proc.ExitCode))" }
        $kb = [math]::Round((Get-Item $outPath).Length / 1KB, 1)
        Write-Host "Rendered $($j.File) ($($j.W)x$($j.H), $kb KB)"
    }
} finally {
    Remove-Item -Recurse -Force -ErrorAction SilentlyContinue $tmpProfile
}
