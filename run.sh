#!/usr/bin/env sh
set -eu
mkdir -p out
find src -name '*.java' > sources.txt
javac -d out @sources.txt
rm -f sources.txt
cp src/skillgap/web/style.css out/skillgap/web/
exec java -cp out skillgap.Main "${1:-8080}"
