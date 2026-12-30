param(
    [string]$RustHome = "D:\rust",
    [string]$NdkHome = "$env:LOCALAPPDATA\Android\Sdk\ndk\27.0.12077973",
    [string]$TargetDir = "D:\rust\target-tinyasr",
    [string[]]$Abis = @("arm64-v8a", "armeabi-v7a", "x86_64")
)

$ErrorActionPreference = "Stop"

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
$tinyasrDir = Join-Path $repoRoot "native\tinyasr"
$libsRoot = Join-Path $repoRoot "native\jni\libs"

if (Test-Path "$RustHome\cargo\bin\cargo.exe") {
    $env:RUSTUP_HOME = "$RustHome\rustup"
    $env:CARGO_HOME = "$RustHome\cargo"
    $cargo = "$RustHome\cargo\bin\cargo.exe"
} else {
    $cargo = "cargo"
}

$env:CARGO_TARGET_DIR = $TargetDir

$llvmBin = Join-Path $NdkHome "toolchains\llvm\prebuilt\windows-x86_64\bin"
if (-not (Test-Path $llvmBin)) {
    throw "Android NDK LLVM toolchain not found at: $llvmBin"
}

$abiMap = @{
    "arm64-v8a"   = @{ Target = "aarch64-linux-android";   Linker = "aarch64-linux-android26-clang.cmd";   EnvKey = "CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER";   RustFlags = "" }
    "armeabi-v7a" = @{ Target = "armv7-linux-androideabi"; Linker = "armv7a-linux-androideabi26-clang.cmd"; EnvKey = "CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER"; RustFlags = "-C target-feature=+neon" }
    "x86_64"      = @{ Target = "x86_64-linux-android";    Linker = "x86_64-linux-android26-clang.cmd";    EnvKey = "CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER";    RustFlags = "" }
}

$arPath = Join-Path $llvmBin "llvm-ar.exe"

Push-Location $tinyasrDir
try {
    foreach ($abi in $Abis) {
        $info = $abiMap[$abi]
        if (-not $info) { throw "Unsupported ABI: $abi" }

        $target = $info.Target
        $linkerPath = Join-Path $llvmBin $info.Linker
        Set-Item -Path "Env:$($info.EnvKey)" -Value $linkerPath
        $env:AR = $arPath
        if ($info.RustFlags) {
            $env:RUSTFLAGS = $info.RustFlags
        } else {
            Remove-Item Env:RUSTFLAGS -ErrorAction SilentlyContinue
        }

        Write-Host "=== Building libtinyasr.a for $abi ($target) ==="
        & $cargo build --release --features c-api --target $target
        if ($LASTEXITCODE -ne 0) {
            throw "Cargo build failed for $target"
        }

        $srcLib = Join-Path $TargetDir "$target\release\libtinyasr.a"
        if (-not (Test-Path $srcLib)) {
            throw "Expected static library missing: $srcLib"
        }

        $dstDir = Join-Path $libsRoot $abi
        New-Item -ItemType Directory -Force -Path $dstDir | Out-Null
        Copy-Item -Force $srcLib (Join-Path $dstDir "libtinyasr.a")
        $sizeMb = [math]::Round((Get-Item (Join-Path $dstDir "libtinyasr.a")).Length / 1MB, 2)
        Write-Host "Copied $abi/libtinyasr.a ($sizeMb MB)"
    }
} finally {
    Pop-Location
}
