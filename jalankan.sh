#!/usr/bin/env bash
# Jalankan aplikasi kasir minimarket (Swing GUI).
set -euo pipefail
cd "$(dirname "$0")"

[ -d out ] || { echo "Belum dikompilasi. Jalankan ./build.sh dulu."; exit 1; }

exec java -cp "lib/*:out" minimarket.Main
