#!/bin/sh
# Starts ClipSync. Keep the "lib" folder next to ClipSync.jar.
cd "$(dirname "$0")"
java -jar ClipSync.jar
