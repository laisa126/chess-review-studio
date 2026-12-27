#!/usr/bin/env bash
set -euo pipefail

# Builds Stockfish sf_19 from the pinned official source tarball with the
# Android NDK and packages the resulting arm64 executable as
# app/src/main/jniLibs/arm64-v8a/libstockfish.so. GitHub Actions runs this
# script (see .github/workflows/android.yml and release.yml); it is also the
# local-development path when ANDROID_NDK_HOME is configured.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
REF="${STOCKFISH_REF:-sf_19}"
WORK_DIR="${STOCKFISH_WORK_DIR:-$ROOT_DIR/android/build/stockfish}"
SRC_DIR="$WORK_DIR/$REF"
ARCHIVE="$ROOT_DIR/stockfish-$REF-corresponding-source.tar.gz"
DEST_DIR="$ROOT_DIR/android/app/src/main/jniLibs/arm64-v8a"
DEST="$DEST_DIR/libstockfish.so"
JOBS="${JOBS:-$(nproc 2>/dev/null || echo 2)}"

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
NDK_DIR="${ANDROID_NDK_HOME:-}"
compiler_ok() {
  [ -n "${1:-}" ] && [ -x "$1/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android29-clang++" ]
}
if ! compiler_ok "$NDK_DIR" && [ -n "$SDK_ROOT" ] && [ -d "$SDK_ROOT/ndk" ]; then
  latest_ndk="$(find "$SDK_ROOT/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1 || true)"
  if [ -n "$latest_ndk" ]; then
    NDK_DIR="$latest_ndk"
  fi
fi
if ! compiler_ok "$NDK_DIR"; then
  echo "Android NDK with aarch64-linux-android29-clang++ was not found." >&2
  echo "Set ANDROID_NDK_HOME (for example to \$ANDROID_SDK_ROOT/ndk/28.2.13676358) and retry." >&2
  exit 1
fi

LLVM_BIN="$(find "$NDK_DIR/toolchains/llvm/prebuilt" -mindepth 1 -maxdepth 1 -type d -name '*x86_64' | head -n 1)"
if [ -z "$LLVM_BIN" ]; then
  LLVM_BIN="$(find "$NDK_DIR/toolchains/llvm/prebuilt" -mindepth 1 -maxdepth 1 -type d | head -n 1)"
fi
export PATH="$LLVM_BIN:$PATH"

mkdir -p "$WORK_DIR" "$DEST_DIR"

if [ ! -s "$ARCHIVE" ]; then
  echo "Downloading Stockfish $REF corresponding source…"
  curl -fsSL "https://github.com/official-stockfish/Stockfish/archive/refs/tags/$REF.tar.gz" \
    -o "$ARCHIVE.tmp"
  mv "$ARCHIVE.tmp" "$ARCHIVE"
fi

if [ ! -f "$SRC_DIR/src/Makefile" ]; then
  echo "Extracting Stockfish $REF source…"
  rm -rf "$SRC_DIR"
  mkdir -p "$SRC_DIR"
  tar -xzf "$ARCHIVE" -C "$SRC_DIR" --strip-components=1
fi

echo "Building Stockfish $REF for Android arm64 (ARCH=armv8 COMP=ndk)…"
make -C "$SRC_DIR/src" -j"$JOBS" build \
  ARCH=armv8 \
  COMP=ndk \
  EXTRALDFLAGS="-Wl,-z,max-page-size=16384"

cp -f "$SRC_DIR/src/stockfish" "$DEST"
chmod +x "$DEST"
if [ -x "$LLVM_BIN/llvm-strip" ]; then
  "$LLVM_BIN/llvm-strip" "$DEST"
elif command -v llvm-strip >/dev/null 2>&1; then
  llvm-strip "$DEST"
fi

echo "Stockfish binary ready: $DEST"
ls -lh "$DEST" "$ARCHIVE"
if command -v file >/dev/null 2>&1; then
  file "$DEST" || true
fi
sha256sum "$DEST" "$ARCHIVE"
