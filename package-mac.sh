#!/usr/bin/env bash
set -euo pipefail

APP_NAME="NexaStock"
APP_VERSION="1.0.0"
MAIN_CLASS="com.gadgetgalaxy.main.Main"
JAR_NAME="nexastock-java-desktop-1.0-SNAPSHOT.jar"
ICON_PATH="src/main/resources/icons/nexastock.icns"

# Locate jpackage
if command -v jpackage >/dev/null 2>&1 && jpackage --version >/dev/null 2>&1; then
  JPACKAGE="jpackage"
elif [ -n "${JAVA_HOME:-}" ] && [ -x "${JAVA_HOME}/bin/jpackage" ]; then
  JPACKAGE="${JAVA_HOME}/bin/jpackage"
elif [ -x "/Library/Java/JavaVirtualMachines/openjdk.jdk/Contents/Home/bin/jpackage" ]; then
  JPACKAGE="/Library/Java/JavaVirtualMachines/openjdk.jdk/Contents/Home/bin/jpackage"
else
  echo "Error: jpackage not found. Install JDK 17+ and ensure JAVA_HOME is set."
  exit 1
fi

echo "Building executable fat JAR..."
mvn -B clean package

rm -rf target/jpackage-input dist/"${APP_NAME}.app" dist/"${APP_NAME}-${APP_VERSION}.dmg"
mkdir -p target/jpackage-input dist
cp "target/${JAR_NAME}" target/jpackage-input/

ICON_ARGS=()
if [ -f "${ICON_PATH}" ]; then
  ICON_ARGS=(--icon "${ICON_PATH}")
fi

echo "Creating macOS .app bundle..."
"${JPACKAGE}" \
  --type app-image \
  --name "${APP_NAME}" \
  --app-version "${APP_VERSION}" \
  --input target/jpackage-input \
  --main-jar "${JAR_NAME}" \
  --main-class "${MAIN_CLASS}" \
  --dest dist \
  --mac-package-name "${APP_NAME}" \
  ${ICON_ARGS[@]+"${ICON_ARGS[@]}"}

echo "Creating macOS .dmg installer..."
"${JPACKAGE}" \
  --type dmg \
  --name "${APP_NAME}" \
  --app-version "${APP_VERSION}" \
  --app-image "dist/${APP_NAME}.app" \
  --dest dist

echo "Done! Created:"
echo "  - dist/${APP_NAME}.app"
echo "  - dist/${APP_NAME}-${APP_VERSION}.dmg"
