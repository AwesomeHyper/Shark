#!/system/bin/sh
set -eu
D="${SHARK_BACKEND_DATA_DIR:?}"
N="${SHARK_BACKEND_NATIVE_DIR:?}"
E="${SHARK_BACKEND_ENTRY_ELF:?}"
if [ -f "$D/files/ksyms_raw.txt" ]; then
  cp -f "$D/files/ksyms_raw.txt" /data/local/tmp/ksyms_raw.txt 2>/dev/null || true
fi
exec "$N/$E" "$@"
