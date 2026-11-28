#!/usr/bin/env bash
# Jalankan aplikasi kasir minimarket (Swing GUI).
set -euo pipefail
cd "$(dirname "$0")"

JAR="lib/h2-2.3.232.jar"
[ -d out ] || { echo "Belum dikompilasi. Jalankan ./build.sh dulu."; exit 1; }

exec java -cp "$JAR:out" minimarket.Main
