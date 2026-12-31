$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
if (-not (Test-Path $chrome)) {
    $chrome = "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
}
if (-not (Test-Path $chrome)) { throw "Chrome or Edge not found." }

$slides = @(
    @{ Id = 1; File = "01_offline_speech_to_text.png" },
    @{ Id = 2; File = "02_live_recording.png" },
    @{ Id = 3; File = "03_import_audio_video.png" },
    @{ Id = 4; File = "04_search_projects.png" },
    @{ Id = 5; File = "05_edit_timestamps_export.png" },
    @{ Id = 6; File = "06_75_plus_languages.png" }
)

$renderHtml = Join-Path $scriptDir "render.html"
$fileUriBase = "file:///" + ($renderHtml -replace '\\', '/' -replace ' ', '%20')
$tmpProfile = Join-Path $env:TEMP "chrome_shot_profile_$(Get-Random)"
New-Item -ItemType Directory -Force -Path $tmpProfile | Out-Null

try {
    foreach ($s in $slides) {
        $outPath = Join-Path $scriptDir $s.File
        if (Test-Path $outPath) { Remove-Item $outPath -Force }
        $url = "${fileUriBase}?slide=$($s.Id)"
        $args = @(
            "--headless=new",
            "--disable-gpu",
            "--no-sandbox",
            "--hide-scrollbars",
            "--allow-file-access-from-files",
            "--force-device-scale-factor=1",
            "--window-size=1080,1920",
            "--user-data-dir=`"$tmpProfile`"",
            "--screenshot=`"$outPath`"",
            "`"$url`""
        )
        $proc = Start-Process -FilePath $chrome -ArgumentList $args -NoNewWindow -PassThru -Wait
        if (-not (Test-Path $outPath)) {
            throw "Failed to render $($s.File) (exit $($proc.ExitCode))"
        }
        $kb = [math]::Round((Get-Item $outPath).Length / 1KB, 1)
        Write-Host "Rendered $($s.File) ($kb KB)"
    }
} finally {
    Remove-Item -Recurse -Force -ErrorAction SilentlyContinue $tmpProfile
}
