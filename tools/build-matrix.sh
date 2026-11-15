#!/bin/sh
# Build every plant_core profile plus the standalone engines.
# Each profile gets its own target dir so the binaries coexist for hashing.
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
NDK=${ANDROID_NDK_HOME:-/opt/android-sdk/ndk/28.2.13676358}
export ANDROID_NDK_HOME="$NDK"
TARGET=aarch64-linux-android
OUT="$ROOT/exploit/target/matrix"

echo "== kplant profiles"
cd "$ROOT/exploit/rust-kplant"
for feat in k61269 k61238 k61258 k61223 k66118 k66127 k61821p k61821x k61258x; do
    CARGO_TARGET_DIR="$OUT/$feat" cargo build --quiet --release --target "$TARGET" \
        --no-default-features --features "$feat"
    bin="$OUT/$feat/$TARGET/release/kplant"
    sum=$(shasum -a 256 "$bin" | cut -c1-16)
    size=$(wc -c < "$bin" | tr -d ' ')
    printf 'kplant %s %s %s\n' "$feat" "$size" "$sum"
done

echo "== standalone engines"
for crate in rust-k61821; do
    cd "$ROOT/exploit/$crate"
    CARGO_TARGET_DIR="$OUT/$crate" cargo build --quiet --release --target "$TARGET"
    bin="$OUT/$crate/$TARGET/release/${crate#rust-}"
    sum=$(shasum -a 256 "$bin" | cut -c1-16)
    size=$(wc -c < "$bin" | tr -d ' ')
    printf '%s %s %s\n' "${crate#rust-}" "$size" "$sum"
done

echo "== ok: all profiles built"
