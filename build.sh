#!/bin/sh
# ClipSync - compile the sources and build ClipSync.jar (JDK 11+)
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac --release 11 -encoding UTF-8 -d out -cp "lib/*" src/*.java
jar cfm ClipSync.jar manifest.txt -C out .
echo "Build successful: ClipSync.jar"
