#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TINYASR_DIR="${REPO_ROOT}/native/tinyasr"
LIBS_ROOT="${REPO_ROOT}/native/jni/libs"
NDK_HOME="${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME}"

HOST_TAG="linux-x86_64"
if [[ "$(uname -s)" == "Darwin" ]]; then
  HOST_TAG="darwin-x86_64"
fi
LLVM_BIN="${NDK_HOME}/toolchains/llvm/prebuilt/${HOST_TAG}/bin"

build_abi() {
  local abi="$1"
  local target="$2"
  local clang_name="$3"
  local linker_env="$4"

  echo "=== Building libtinyasr.a for ${abi} (${target}) ==="
  export "${linker_env}=${LLVM_BIN}/${clang_name}"
  export AR="${LLVM_BIN}/llvm-ar"
  if [[ "${abi}" == "armeabi-v7a" ]]; then
    export RUSTFLAGS="-C target-feature=+neon"
  else
    unset RUSTFLAGS
  fi

  (cd "${TINYASR_DIR}" && cargo build --release --features c-api --target "${target}")

  mkdir -p "${LIBS_ROOT}/${abi}"
  cp "${TINYASR_DIR}/target/${target}/release/libtinyasr.a" "${LIBS_ROOT}/${abi}/libtinyasr.a"
}

build_abi "arm64-v8a" "aarch64-linux-android" "aarch64-linux-android26-clang" "CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER"
build_abi "armeabi-v7a" "armv7-linux-androideabi" "armv7a-linux-androideabi26-clang" "CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER"
build_abi "x86_64" "x86_64-linux-android" "x86_64-linux-android26-clang" "CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER"
