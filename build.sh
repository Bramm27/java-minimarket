#!/usr/bin/env bash
# Kompilasi program kasir minimarket.
set -euo pipefail
cd "$(dirname "$0")"

[ -f "lib/h2-2.3.232.jar" ] || { echo "Driver H2 tidak ada: lib/h2-2.3.232.jar"; exit 1; }

rm -rf out
mkdir -p out
javac -Xlint:-deprecation -d out -cp "lib/*" $(find src -name '*.java')
echo "Kompilasi selesai. Kelas: $(find out -name '*.class' | wc -l)"
echo "Jalankan dengan: ./jalankan.sh"
