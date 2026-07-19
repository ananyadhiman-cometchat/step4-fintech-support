#!/usr/bin/env bash
# Sets up the Gradle wrapper jar so ./gradlew works without it being committed.
set -euo pipefail

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
cd "$APP_HOME"

GRADLE_VERSION="8.13"
JAR_PATH="gradle/wrapper/gradle-wrapper.jar"

mkdir -p gradle/wrapper

if [ -f "$JAR_PATH" ] && [ -s "$JAR_PATH" ]; then
    echo "Gradle wrapper jar already present."
    exit 0
fi

echo "Gradle wrapper jar missing — setting up..."

if command -v gradle >/dev/null 2>&1; then
    INSTALLED_VERSION=$(gradle --version 2>/dev/null | grep '^Gradle ' | awk '{print $2}' || echo "")
    echo "System gradle found (${INSTALLED_VERSION}). Generating wrapper..."
    gradle wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin
    chmod +x gradlew
    echo "Done."
    exit 0
fi

echo "System gradle not found. Downloading Gradle ${GRADLE_VERSION} distribution..."
DIST_URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"
DIST_ZIP="/tmp/gradle-${GRADLE_VERSION}-bin.zip"
EXTRACT_DIR="/tmp/gradle-${GRADLE_VERSION}-extract"

if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DIST_URL" -o "$DIST_ZIP"
elif command -v wget >/dev/null 2>&1; then
    wget -q "$DIST_URL" -O "$DIST_ZIP"
else
    echo "ERROR: Neither curl nor wget available. Install Gradle manually." >&2
    exit 1
fi

rm -rf "$EXTRACT_DIR"
mkdir -p "$EXTRACT_DIR"
unzip -q "$DIST_ZIP" -d "$EXTRACT_DIR"
rm -f "$DIST_ZIP"

GRADLE_BIN=$(find "$EXTRACT_DIR" -name "gradle" -type f | head -1)
if [ -z "$GRADLE_BIN" ]; then
    echo "ERROR: Could not find gradle binary in distribution." >&2
    exit 1
fi

chmod +x "$GRADLE_BIN"
"$GRADLE_BIN" -p "$APP_HOME" wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin
chmod +x gradlew

rm -rf "$EXTRACT_DIR"
echo "Gradle wrapper setup complete."
