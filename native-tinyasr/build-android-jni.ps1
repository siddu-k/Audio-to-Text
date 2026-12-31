$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$crateDir = Join-Path $scriptDir "tinyasr-jni"
$jniLibsRoot = Join-Path (Split-Path -Parent $scriptDir) "app\src\main\jniLibs"
$ndkBin = "$env:LOCALAPPDATA\Android\Sdk\ndk\28.2.13676358\toolchains\llvm\prebuilt\windows-x86_64\bin"

$targets = @(
    @{
        Triple = "aarch64-linux-android"
        Abi    = "arm64-v8a"
        Linker = "$ndkBin\aarch64-linux-android26-clang.cmd"
        EnvKey = "CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER"
        FlagsKey = "CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS"
    },
    @{
        Triple = "armv7-linux-androideabi"
        Abi    = "armeabi-v7a"
        Linker = "$ndkBin\armv7a-linux-androideabi26-clang.cmd"
        EnvKey = "CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER"
        FlagsKey = "CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_RUSTFLAGS"
        ExtraFlags = "-C target-feature=+neon"
    },
    @{
        Triple = "x86_64-linux-android"
        Abi    = "x86_64"
        Linker = "$ndkBin\x86_64-linux-android26-clang.cmd"
        EnvKey = "CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER"
        FlagsKey = "CARGO_TARGET_X86_64_LINUX_ANDROID_RUSTFLAGS"
    }
)

Push-Location $crateDir
try {
    foreach ($t in $targets) {
        Write-Host "=== Building libtinyasr_jni.so for $($t.Abi) ($($t.Triple)) ==="
        Set-Item -Path "Env:$($t.EnvKey)" -Value $t.Linker
        $flags = "-C link-arg=-Wl,-z,max-page-size=16384"
        if ($t.ExtraFlags) { $flags = "$flags $($t.ExtraFlags)" }
        Set-Item -Path "Env:$($t.FlagsKey)" -Value $flags

        & cargo build --release --target $t.Triple
        if ($LASTEXITCODE -ne 0) { throw "Cargo build failed for $($t.Triple)" }

        $outDir = Join-Path $jniLibsRoot $t.Abi
        New-Item -ItemType Directory -Force -Path $outDir | Out-Null
        Copy-Item "target\$($t.Triple)\release\libtinyasr_jni.so" -Destination "$outDir\libtinyasr_jni.so" -Force
        $sizeKB = [math]::Round((Get-Item "$outDir\libtinyasr_jni.so").Length / 1KB, 1)
        Write-Host "Built $outDir\libtinyasr_jni.so ($sizeKB KB)"
    }
} finally {
    Pop-Location
}
