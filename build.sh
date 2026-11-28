#!/usr/bin/env bash
# Kompilasi program kasir minimarket.
set -euo pipefail
cd "$(dirname "$0")"

JAR="lib/h2-2.3.232.jar"
[ -f "$JAR" ] || { echo "Driver H2 tidak ada: $JAR"; exit 1; }

rm -rf out
mkdir -p out
javac -Xlint:-deprecation -d out -cp "$JAR" $(find src -name '*.java')
echo "Kompilasi selesai. Kelas: $(find out -name '*.class' | wc -l)"
echo "Jalankan dengan: ./jalankan.sh"
